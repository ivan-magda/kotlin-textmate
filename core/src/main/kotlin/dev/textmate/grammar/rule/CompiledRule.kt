package dev.textmate.grammar.rule

import dev.textmate.grammar.Grammar
import dev.textmate.regex.CaptureIndex
import dev.textmate.regex.IOnigLib
import dev.textmate.regex.JoniOnigLib
import dev.textmate.regex.JoniOnigScanner
import dev.textmate.regex.OnigScanner
import dev.textmate.regex.OnigString

public class CompiledRule internal constructor(
    onigLib: IOnigLib,
    private val regExps: List<String>,
    private val rules: List<RuleId>,
    cacheablePatterns: List<Boolean>
) {
    public constructor(
        onigLib: IOnigLib,
        regExps: List<String>,
        rules: List<RuleId>
    ) : this(onigLib, regExps, rules, List(regExps.size) { true })

    private val scanner: OnigScanner = when (onigLib) {
        is JoniOnigLib -> onigLib.createOnigScanner(regExps, cacheablePatterns)
        is Grammar -> onigLib.createOnigScanner(regExps, cacheablePatterns)
        else -> onigLib.createOnigScanner(regExps)
    }

    public fun findNextMatchSync(string: OnigString, startPosition: Int): FindNextMatchResult? =
        findNextMatchSync(string, startPosition, null)

    internal fun findNextMatchSync(string: OnigString, startPosition: Int, endNanos: Long?): FindNextMatchResult? {
        val result = if (scanner is JoniOnigScanner && endNanos != null) {
            scanner.findNextMatchSync(string, startPosition, endNanos)
        } else {
            scanner.findNextMatchSync(string, startPosition)
        } ?: return null
        return FindNextMatchResult(
            ruleId = rules[result.index],
            captureIndices = result.captureIndices
        )
    }

    override fun toString(): String =
        rules.indices.joinToString("\n") { i ->
            "   - ${rules[i]}: ${regExps[i]}"
        }
}

public data class FindNextMatchResult(
    public val ruleId: RuleId,
    public val captureIndices: List<CaptureIndex>
)
