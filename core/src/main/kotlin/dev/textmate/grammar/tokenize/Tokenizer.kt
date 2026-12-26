@file:Suppress("MatchingDeclarationName")

package dev.textmate.grammar.tokenize

import dev.textmate.grammar.Grammar
import dev.textmate.grammar.InjectionPriority
import dev.textmate.grammar.InjectionRule
import dev.textmate.grammar.rule.BeginEndRule
import dev.textmate.grammar.rule.BeginWhileRule
import dev.textmate.grammar.rule.CaptureRule
import dev.textmate.grammar.rule.FindNextMatchResult
import dev.textmate.grammar.rule.MatchRule
import dev.textmate.grammar.rule.Rule
import dev.textmate.grammar.rule.RuleId
import dev.textmate.regex.CaptureIndex
import dev.textmate.regex.OnigString
import dev.textmate.regex.SearchTimeoutException

/**
 * Result of tokenizing a line or line fragment.
 * [stoppedEarly] is true when [Deadline] expired before tokenization completed.
 */
internal data class TokenizeStringResult(
    val stack: StateStackImpl,
    val stoppedEarly: Boolean
)

/**
 * Core tokenization loop — port of `_tokenizeString` from vscode-textmate `tokenizeString.ts`.
 * Injection grammars supported via [Grammar.matchRuleOrInjections].
 */
internal fun tokenizeString(
    grammar: Grammar,
    lineText: OnigString,
    isFirstLine: Boolean,
    linePos: Int,
    stack: StateStackImpl,
    lineTokens: LineTokens,
    checkWhile: Boolean = false,
    deadline: Deadline? = null
): TokenizeStringResult {
    val lineLength = lineText.content.length

    var currentStack = stack
    var currentLinePos = linePos
    var currentIsFirstLine = isFirstLine
    var anchorPosition = -1
    var stoppedEarly = false

    if (deadline?.isExpired() == true) {
        lineTokens.produce(currentStack, lineLength)
        return TokenizeStringResult(currentStack, stoppedEarly = true)
    }

    if (checkWhile) {
        val r = checkWhileConditions(
            grammar,
            lineText,
            currentIsFirstLine,
            currentLinePos,
            currentStack,
            lineTokens,
            deadline
        )
        currentStack = r.stack
        currentLinePos = r.linePos
        currentIsFirstLine = r.isFirstLine
        anchorPosition = r.anchorPosition
        if (r.stoppedEarly) {
            lineTokens.produce(currentStack, lineLength)
            return TokenizeStringResult(currentStack, stoppedEarly = true)
        }
    }

    while (true) {
        if (deadline?.isExpired() == true) {
            // Complete the line under the scope at the cutoff for graceful degradation.
            lineTokens.produce(currentStack, lineLength)
            stoppedEarly = true
            break
        }

        val r = try {
            grammar.matchRuleOrInjections(currentStack, currentLinePos) { rule, endRule ->
                val scanner = rule.compileAG(grammar, endRule, currentIsFirstLine, currentLinePos == anchorPosition)
                scanner.findNextMatchSync(lineText, currentLinePos, deadline?.endNanos)
            }
        } catch (_: SearchTimeoutException) {
            stoppedEarly = true
            null
        }

        if (r == null) {
            // A failed or timed out search leaves the rest of this line in the current scope.
            lineTokens.produce(currentStack, lineLength)
            break
        }

        val captureIndices = r.captureIndices
        val matchedRuleId = r.ruleId

        if (captureIndices.isEmpty()) {
            // Defensive: OnigScanner should always return capture group 0 for a match
            lineTokens.produce(currentStack, lineLength)
            break
        }

        val hasAdvanced = captureIndices[0].end > currentLinePos

        if (matchedRuleId == RuleId.END_RULE) {
            // We matched the `end` for this rule => pop it
            val poppedRule = currentStack.getRule(grammar) as? BeginEndRule
                ?: error("END_RULE matched but current rule is not a BeginEndRule")

            lineTokens.produce(currentStack, captureIndices[0].start)

            currentStack = currentStack.withContentNameScopesList(currentStack.nameScopesList)

            stoppedEarly = handleCaptures(
                grammar,
                lineText,
                currentIsFirstLine,
                currentStack,
                lineTokens,
                poppedRule.endCaptures,
                captureIndices,
                deadline
            )
            lineTokens.produce(currentStack, captureIndices[0].end)

            // pop
            val popped = currentStack
            currentStack = currentStack.pop() ?: currentStack
            anchorPosition = popped.getAnchorPos()

            if (!hasAdvanced && popped.getEnterPos() == currentLinePos) {
                // [1] Grammar pushed & popped a rule without advancing
                currentStack = popped
                lineTokens.produce(currentStack, lineLength)
                break
            }
        } else {
            // We matched a rule
            val rule = grammar.getRule(matchedRuleId)
            if (rule == null) {
                // Should not happen, but be safe
                lineTokens.produce(currentStack, lineLength)
                break
            }

            lineTokens.produce(currentStack, captureIndices[0].start)

            val beforePush = currentStack

            val scopeName = rule.getName(lineText.content, captureIndices)
            val parentContentScopesList = checkNotNull(currentStack.contentNameScopesList) {
                "contentNameScopesList must not be null during tokenization"
            }
            val nameScopesList = parentContentScopesList.pushAttributed(scopeName, grammar)

            currentStack = currentStack.push(
                ruleId = matchedRuleId,
                enterPos = currentLinePos,
                anchorPos = anchorPosition,
                beginRuleCapturedEOL = captureIndices[0].end == lineLength,
                endRule = null,
                nameScopesList = nameScopesList,
                contentNameScopesList = nameScopesList
            )

            val captures = when (rule) {
                is BeginEndRule -> rule.beginCaptures
                is BeginWhileRule -> rule.beginCaptures
                is MatchRule -> rule.captures
                else -> emptyList()
            }
            stoppedEarly = handleCaptures(
                grammar,
                lineText,
                currentIsFirstLine,
                currentStack,
                lineTokens,
                captures,
                captureIndices,
                deadline
            )
            lineTokens.produce(currentStack, captureIndices[0].end)

            when (rule) {
                is BeginEndRule -> {
                    anchorPosition = captureIndices[0].end

                    val contentName = rule.getContentName(lineText.content, captureIndices)
                    val contentNameScopesList = nameScopesList.pushAttributed(contentName, grammar)
                    currentStack = currentStack.withContentNameScopesList(contentNameScopesList)

                    if (rule.endHasBackReferences) {
                        currentStack = currentStack.withEndRule(
                            rule.getEndWithResolvedBackReferences(lineText.content, captureIndices)
                        )
                    }

                    if (!hasAdvanced && beforePush.hasSameRuleAs(currentStack)) {
                        // [2] Grammar pushed the same rule without advancing
                        currentStack = currentStack.pop() ?: currentStack
                        lineTokens.produce(currentStack, lineLength)
                        break
                    }
                }

                is BeginWhileRule -> {
                    anchorPosition = captureIndices[0].end

                    val contentName = rule.getContentName(lineText.content, captureIndices)
                    val contentNameScopesList = nameScopesList.pushAttributed(contentName, grammar)
                    currentStack = currentStack.withContentNameScopesList(contentNameScopesList)

                    if (rule.whileHasBackReferences) {
                        currentStack = currentStack.withEndRule(
                            rule.getWhileWithResolvedBackReferences(lineText.content, captureIndices)
                        )
                    }

                    if (!hasAdvanced && beforePush.hasSameRuleAs(currentStack)) {
                        // [3] Grammar pushed the same rule without advancing
                        currentStack = currentStack.pop() ?: currentStack
                        lineTokens.produce(currentStack, lineLength)
                        break
                    }
                }

                is MatchRule -> {
                    // pop rule immediately since it is a MatchRule
                    currentStack = currentStack.pop() ?: currentStack

                    if (!hasAdvanced) {
                        // [4] Grammar is not advancing, nor is it pushing/popping
                        currentStack = currentStack.safePop()
                        lineTokens.produce(currentStack, lineLength)
                        break
                    }
                }

                else -> Unit
            }
        }

        // Finish the outer match before stopping so the next line gets a complete stack frame.
        if (stoppedEarly) {
            lineTokens.produce(currentStack, lineLength)
            break
        }

        if (captureIndices[0].end > currentLinePos) {
            currentLinePos = captureIndices[0].end
            currentIsFirstLine = false
        }
    }

    return TokenizeStringResult(currentStack, stoppedEarly)
}

/**
 * Normal and injected rules share the same search position, anchors and remaining budget.
 * The earliest match wins. A high-priority injection wins a tie with the normal rule.
 */
private inline fun Grammar.matchRuleOrInjections(
    stack: StateStackImpl,
    linePos: Int,
    search: (Rule, String?) -> FindNextMatchResult?
): FindNextMatchResult? {
    val normal = stack.getRule(this)?.let { search(it, stack.endRule) }
    val injections = getInjections()
    val scopeList = stack.contentNameScopesList
    if (injections.isEmpty() || scopeList == null) return normal

    val injection = matchInjections(injections, scopeList.getScopeNames(), linePos) { injection ->
        getRule(injection.ruleId)?.let { search(it, null) }
    }
    return when {
        injection == null -> normal
        normal == null -> injection.match
        else -> injection.preferredTo(normal)
    }
}

private class MatchInjectionsResult(
    val priorityMatch: Boolean,
    val match: FindNextMatchResult
) {
    fun preferredTo(normal: FindNextMatchResult): FindNextMatchResult {
        val normalStart = normal.captureIndices[0].start
        val start = match.captureIndices[0].start
        return if (start < normalStart || (priorityMatch && start == normalStart)) match else normal
    }
}

/** Injections are in priority order, so the first match at a position wins ties. */
private inline fun matchInjections(
    injections: List<InjectionRule>,
    scopes: List<String>,
    linePos: Int,
    search: (InjectionRule) -> FindNextMatchResult?
): MatchInjectionsResult? {
    var bestMatchStart = Int.MAX_VALUE
    var bestResult: MatchInjectionsResult? = null

    for (injection in injections) {
        if (!injection.matcher(scopes)) continue
        val matchResult = search(injection) ?: continue
        if (matchResult.captureIndices.isEmpty()) continue

        val matchStart = matchResult.captureIndices[0].start
        if (matchStart >= bestMatchStart) continue

        bestMatchStart = matchStart
        bestResult = MatchInjectionsResult(injection.priority == InjectionPriority.HIGH, matchResult)

        if (bestMatchStart == linePos) break
    }
    return bestResult
}

/**
 * Handle capture rules for a match.
 */
internal fun handleCaptures(
    grammar: Grammar,
    lineText: OnigString,
    isFirstLine: Boolean,
    stack: StateStackImpl,
    lineTokens: LineTokens,
    captures: List<CaptureRule?>,
    captureIndices: List<CaptureIndex>,
    deadline: Deadline? = null
): Boolean {
    if (captures.isEmpty()) return false

    val lineTextContent = lineText.content
    val len = minOf(captures.size, captureIndices.size)
    val localStack = mutableListOf<LocalStackElement>()
    val maxEnd = captureIndices[0].end

    for (i in 0 until len) {
        val captureRule = captures[i] ?: continue

        val captureIndex = captureIndices[i]

        if (captureIndex.length == 0) continue
        if (captureIndex.start > maxEnd) break

        // Pop captures whose endPos <= captureIndex.start
        while (localStack.isNotEmpty() && localStack.last().endPos <= captureIndex.start) {
            val top = localStack.removeAt(localStack.lastIndex)
            lineTokens.produceFromScopes(top.scopes, top.endPos)
        }

        if (localStack.isNotEmpty()) {
            lineTokens.produceFromScopes(localStack.last().scopes, captureIndex.start)
        } else {
            lineTokens.produce(stack, captureIndex.start)
        }

        if (captureRule.retokenizeCapturedWithRuleId != RuleId.NO_RULE) {
            val scopeName = captureRule.getName(lineTextContent, captureIndices)
            val nameScopesList = checkNotNull(stack.contentNameScopesList) {
                "contentNameScopesList must not be null during capture retokenization"
            }.pushAttributed(scopeName, grammar)
            val contentName = captureRule.getContentName(lineTextContent, captureIndices)
            val contentNameScopesList = nameScopesList.pushAttributed(contentName, grammar)

            val stackClone = stack.push(
                ruleId = captureRule.retokenizeCapturedWithRuleId,
                enterPos = captureIndex.start,
                anchorPos = -1,
                beginRuleCapturedEOL = false,
                endRule = null,
                nameScopesList = nameScopesList,
                contentNameScopesList = contentNameScopesList
            )
            val onigSubStr = grammar.createOnigString(
                lineTextContent.substring(0, captureIndex.end)
            )
            val nestedResult = tokenizeString(
                grammar = grammar,
                lineText = onigSubStr,
                isFirstLine = isFirstLine && captureIndex.start == 0,
                linePos = captureIndex.start,
                stack = stackClone,
                lineTokens = lineTokens,
                deadline = deadline
            )
            if (nestedResult.stoppedEarly) return true
            continue
        }

        val captureRuleScopeName = captureRule.getName(lineTextContent, captureIndices)
        if (captureRuleScopeName != null) {
            val base = if (localStack.isNotEmpty()) localStack.last().scopes else stack.contentNameScopesList
            val captureRuleScopesList = base?.pushAttributed(captureRuleScopeName, grammar)
            if (captureRuleScopesList != null) {
                localStack.add(LocalStackElement(captureRuleScopesList, captureIndex.end))
            }
        }
    }

    // Pop remaining local stack elements
    while (localStack.isNotEmpty()) {
        val top = localStack.removeAt(localStack.lastIndex)
        lineTokens.produceFromScopes(top.scopes, top.endPos)
    }
    return false
}

private class LocalStackElement(
    val scopes: AttributedScopeStack,
    val endPos: Int
)

private data class WhileCheckResult(
    val stack: StateStackImpl,
    val linePos: Int,
    val anchorPosition: Int,
    val isFirstLine: Boolean,
    val stoppedEarly: Boolean
)

private class WhileStackEntry(val stack: StateStackImpl, val rule: BeginWhileRule)

private fun collectWhileRules(grammar: Grammar, stack: StateStackImpl): MutableList<WhileStackEntry> {
    val rules = mutableListOf<WhileStackEntry>()
    var node: StateStackImpl? = stack
    while (node != null) {
        val rule = node.getRule(grammar)
        if (rule is BeginWhileRule) rules.add(WhileStackEntry(node, rule))
        node = node.pop()
    }
    return rules
}

/**
 * Check while conditions for BeginWhileRule frames on the stack.
 * Port of `_checkWhileConditions` from vscode-textmate `tokenizeString.ts`.
 */
private fun checkWhileConditions(
    grammar: Grammar,
    lineText: OnigString,
    isFirstLine: Boolean,
    linePos: Int,
    stack: StateStackImpl,
    lineTokens: LineTokens,
    deadline: Deadline? = null
): WhileCheckResult {
    var anchorPosition = if (stack.beginRuleCapturedEOL) 0 else -1
    var currentStack: StateStackImpl = stack
    var currentLinePos = linePos
    var currentIsFirstLine = isFirstLine
    var stoppedEarly = false

    val whileRules = collectWhileRules(grammar, stack)
    // Process in reverse (outermost BeginWhileRule first)
    while (whileRules.isNotEmpty()) {
        if (deadline?.isExpired() == true) {
            stoppedEarly = true
            break
        }
        val entry = whileRules.removeAt(whileRules.lastIndex)
        val ruleScanner = entry.rule.compileWhileAG(
            grammar,
            entry.stack.endRule,
            allowA = currentIsFirstLine,
            allowG = currentLinePos == anchorPosition
        )
        val r = try {
            ruleScanner.findNextMatchSync(lineText, currentLinePos, deadline?.endNanos)
        } catch (_: SearchTimeoutException) {
            stoppedEarly = true
            break
        }

        if (r?.ruleId != RuleId.WHILE_RULE) {
            currentStack = checkNotNull(entry.stack.pop()) {
                "BeginWhileRule must have a parent stack frame"
            }
            break
        }
        if (r.captureIndices.isNotEmpty()) {
            lineTokens.produce(entry.stack, r.captureIndices[0].start)
            if (handleCaptures(
                    grammar,
                    lineText,
                    currentIsFirstLine,
                    entry.stack,
                    lineTokens,
                    entry.rule.whileCaptures,
                    r.captureIndices,
                    deadline
                )
            ) {
                stoppedEarly = true
                break
            }
            lineTokens.produce(entry.stack, r.captureIndices[0].end)
            anchorPosition = r.captureIndices[0].end
            if (r.captureIndices[0].end > currentLinePos) {
                currentLinePos = r.captureIndices[0].end
                currentIsFirstLine = false
            }
        }
    }

    return WhileCheckResult(currentStack, currentLinePos, anchorPosition, currentIsFirstLine, stoppedEarly)
}
