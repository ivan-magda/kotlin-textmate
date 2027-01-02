package dev.textmate.grammar.rule

import dev.textmate.grammar.raw.RawGrammar
import dev.textmate.grammar.raw.RawRule

internal data class CompilePatternsResult(
    val patterns: List<RuleId>,
    val hasMissingPatterns: Boolean,
    val contributesPatterns: Boolean,
    val dependsOnRecursiveInclude: Boolean
)

internal object RuleFactory {

    fun getCompiledRuleId(
        desc: RawRule,
        helper: IRuleFactoryHelper,
        repository: MutableMap<String, RawRule>
    ): RuleId {
        helper.getCachedRuleId(desc)?.let { return it }

        val rule = helper.registerRule { id ->
            helper.setCachedRuleId(desc, id)

            if (desc.match != null) {
                return@registerRule MatchRule(
                    id = id,
                    name = desc.name,
                    match = desc.match,
                    captures = compileCaptures(desc.captures, helper, repository)
                )
            }

            if (desc.begin == null) {
                val repo = if (desc.repository != null) {
                    val merged = LinkedHashMap(repository)
                    merged.putAll(desc.repository)
                    merged
                } else {
                    repository
                }
                val patterns = desc.patterns ?: desc.include?.let { listOf(RawRule(include = it)) }
                return@registerRule IncludeOnlyRule(
                    id = id,
                    name = desc.name,
                    contentName = desc.contentName,
                    patterns = compilePatterns(patterns, helper, repo)
                )
            }

            if (desc.whilePattern != null) {
                return@registerRule BeginWhileRule(
                    id = id,
                    name = desc.name,
                    contentName = desc.contentName,
                    begin = desc.begin,
                    beginCaptures = compileCaptures(desc.beginCaptures ?: desc.captures, helper, repository),
                    whilePattern = desc.whilePattern,
                    whileCaptures = compileCaptures(desc.whileCaptures ?: desc.captures, helper, repository),
                    patterns = compilePatterns(desc.patterns, helper, repository)
                )
            }

            return@registerRule BeginEndRule(
                id = id,
                name = desc.name,
                contentName = desc.contentName,
                begin = desc.begin,
                beginCaptures = compileCaptures(desc.beginCaptures ?: desc.captures, helper, repository),
                end = desc.end,
                endCaptures = compileCaptures(desc.endCaptures ?: desc.captures, helper, repository),
                applyEndPatternLast = (desc.applyEndPatternLast ?: 0) == 1,
                patterns = compilePatterns(desc.patterns, helper, repository)
            )
        }

        return rule.id
    }

    fun compileCaptures(
        captures: Map<String, RawRule>?,
        helper: IRuleFactoryHelper,
        repository: MutableMap<String, RawRule>
    ): List<CaptureRule?> {
        if (captures == null) {
            return emptyList()
        }

        var maximumCaptureId = 0
        for (captureId in captures.keys) {
            val numericCaptureId = captureId.toIntOrNull() ?: continue
            if (numericCaptureId > maximumCaptureId) {
                maximumCaptureId = numericCaptureId
            }
        }

        val result = MutableList<CaptureRule?>(maximumCaptureId + 1) { null }

        for ((captureId, captureRule) in captures) {
            val numericCaptureId = captureId.toIntOrNull() ?: continue
            var retokenizeCapturedWithRuleId = RuleId.NO_RULE

            if (captureRule.patterns != null) {
                retokenizeCapturedWithRuleId = getCompiledRuleId(captureRule, helper, repository)
            }

            result[numericCaptureId] = helper.registerRule { id ->
                CaptureRule(
                    id = id,
                    name = captureRule.name,
                    contentName = captureRule.contentName,
                    retokenizeCapturedWithRuleId = retokenizeCapturedWithRuleId
                )
            }
        }

        return result
    }

    fun compilePatterns(
        patterns: List<RawRule>?,
        helper: IRuleFactoryHelper,
        repository: MutableMap<String, RawRule>
    ): CompilePatternsResult {
        val ruleIds = mutableListOf<RuleId>()
        var hasRecursiveInclude = false
        var hasIndependentPattern = false

        for (pattern in patterns.orEmpty()) {
            val reference = pattern.include?.let(::parseInclude)
            val ruleId = when (reference) {
                null -> getCompiledRuleId(pattern, helper, repository)
                is IncludeReference.BaseReference,
                is IncludeReference.SelfReference ->
                    repository[pattern.include]?.let { getCompiledRuleId(it, helper, repository) }

                is IncludeReference.RelativeReference ->
                    repository[reference.ruleName]?.let { getCompiledRuleId(it, helper, repository) }

                is IncludeReference.TopLevelReference ->
                    compileExternal(reference.scopeName, "\$self", helper, repository)

                is IncludeReference.TopLevelRepositoryReference ->
                    compileExternal(reference.scopeName, reference.ruleName, helper, repository)
            } ?: continue

            val rule = helper.getRule(ruleId)
            val skipRule = when (rule) {
                is IncludeOnlyRule -> rule.hasMissingPatterns && rule.patterns.isEmpty()
                is BeginEndRule -> rule.hasMissingPatterns && rule.patterns.isEmpty()
                is BeginWhileRule -> rule.hasMissingPatterns && rule.patterns.isEmpty()
                else -> false
            }
            if (!skipRule) {
                ruleIds.add(ruleId)
                // An empty group emits nothing. A begin rule emits its opener even without children.
                if (dependsOnNamedRecursion(rule, reference)) {
                    hasRecursiveInclude = true
                } else if (rule !is IncludeOnlyRule || rule.contributesPatterns) {
                    hasIndependentPattern = true
                }
            }
        }

        return CompilePatternsResult(
            patterns = ruleIds,
            hasMissingPatterns = (patterns?.size ?: 0) != ruleIds.size,
            contributesPatterns = hasRecursiveInclude || hasIndependentPattern,
            dependsOnRecursiveInclude = hasRecursiveInclude && !hasIndependentPattern
        )
    }

    // Named includes can point to reserved IDs before the target rule is built.
    // Carry that dependency across scanner boundaries only for branches that
    // would emit no patterns without those references.
    private fun dependsOnNamedRecursion(rule: Rule?, reference: IncludeReference?): Boolean {
        if (rule != null) return rule.dependsOnRecursiveInclude
        return reference is IncludeReference.TopLevelReference ||
            reference is IncludeReference.TopLevelRepositoryReference
    }

    private fun compileExternal(
        scopeName: String,
        ruleName: String,
        helper: IRuleFactoryHelper,
        repository: MutableMap<String, RawRule>
    ): RuleId? {
        val external = helper.getExternalGrammarRepository(scopeName, repository) ?: return null
        return external[ruleName]?.let { getCompiledRuleId(it, helper, external) }
    }

    fun initGrammarRepository(grammar: RawGrammar, base: RawRule? = null): MutableMap<String, RawRule> {
        val repository = LinkedHashMap<String, RawRule>()

        // Copy the grammar's own repository
        grammar.repository?.let { repository.putAll(it) }

        // Add $self and $base entries pointing to a synthetic root rule
        val selfRule = RawRule(
            patterns = grammar.patterns,
            name = grammar.scopeName
        )
        repository["\$self"] = selfRule
        repository["\$base"] = base ?: selfRule

        return repository
    }
}
