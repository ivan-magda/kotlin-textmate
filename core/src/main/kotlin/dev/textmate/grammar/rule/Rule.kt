package dev.textmate.grammar.rule

import dev.textmate.regex.CaptureIndex

public sealed class Rule(
    public val id: RuleId,
    private val _name: String?,
    private val _contentName: String?
) {
    private val _nameIsCapturing: Boolean =
        hasCaptures(_name)
    private val _contentNameIsCapturing: Boolean =
        hasCaptures(_contentName)

    public fun getName(lineText: String?, captureIndices: List<CaptureIndex>?): String? =
        if (!_nameIsCapturing || _name == null || lineText == null || captureIndices == null) {
            _name
        } else {
            replaceCaptures(_name, lineText, captureIndices)
        }

    public fun getContentName(lineText: String, captureIndices: List<CaptureIndex>): String? =
        if (!_contentNameIsCapturing || _contentName == null) {
            _contentName
        } else {
            replaceCaptures(_contentName, lineText, captureIndices)
        }

    internal open val dependsOnRecursiveInclude: Boolean get() = false

    internal abstract fun collectPatterns(grammar: IRuleRegistry, out: RegExpSourceList)
    public abstract fun compile(grammar: IRuleRegistryOnigLib, endRegexSource: String?): CompiledRule
    public abstract fun compileAG(
        grammar: IRuleRegistryOnigLib,
        endRegexSource: String?,
        allowA: Boolean,
        allowG: Boolean
    ): CompiledRule
}

public class CaptureRule internal constructor(
    id: RuleId,
    name: String?,
    contentName: String?,
    public val retokenizeCapturedWithRuleId: RuleId
) : Rule(id, name, contentName) {

    override fun collectPatterns(grammar: IRuleRegistry, out: RegExpSourceList) {
        throw UnsupportedOperationException("Not supported!")
    }

    override fun compile(grammar: IRuleRegistryOnigLib, endRegexSource: String?): CompiledRule {
        throw UnsupportedOperationException("Not supported!")
    }

    override fun compileAG(
        grammar: IRuleRegistryOnigLib,
        endRegexSource: String?,
        allowA: Boolean,
        allowG: Boolean
    ): CompiledRule {
        throw UnsupportedOperationException("Not supported!")
    }
}

public class MatchRule internal constructor(
    id: RuleId,
    name: String?,
    match: String,
    public val captures: List<CaptureRule?>
) : Rule(id, name, null) {

    private val _match = RegExpSource(match, id)

    @Volatile
    private var _cachedCompiledPatterns: RegExpSourceList? = null

    override fun collectPatterns(grammar: IRuleRegistry, out: RegExpSourceList) {
        out.push(_match)
    }

    override fun compile(grammar: IRuleRegistryOnigLib, endRegexSource: String?): CompiledRule {
        return getCachedCompiledPatterns(grammar).compile(grammar)
    }

    override fun compileAG(
        grammar: IRuleRegistryOnigLib,
        endRegexSource: String?,
        allowA: Boolean,
        allowG: Boolean
    ): CompiledRule {
        return getCachedCompiledPatterns(grammar).compileAG(grammar, allowA, allowG)
    }

    private fun getCachedCompiledPatterns(grammar: IRuleRegistryOnigLib): RegExpSourceList {
        val cached = _cachedCompiledPatterns
        if (cached != null) return cached
        return synchronized(this) {
            val doubleChecked = _cachedCompiledPatterns
            if (doubleChecked != null) {
                doubleChecked
            } else {
                val result = RegExpSourceList()
                collectPatterns(grammar, result)
                _cachedCompiledPatterns = result
                result
            }
        }
    }
}

public class IncludeOnlyRule internal constructor(
    id: RuleId,
    name: String?,
    contentName: String?,
    patterns: CompilePatternsResult
) : Rule(id, name, contentName) {

    public val patterns: List<RuleId> = patterns.patterns
    public val hasMissingPatterns: Boolean = patterns.hasMissingPatterns
    internal val contributesPatterns: Boolean = patterns.contributesPatterns
    internal override val dependsOnRecursiveInclude: Boolean = patterns.dependsOnRecursiveInclude

    @Volatile
    private var _cachedCompiledPatterns: RegExpSourceList? = null

    override fun collectPatterns(grammar: IRuleRegistry, out: RegExpSourceList) {
        PatternCollector(grammar, out).expand(this)
    }

    override fun compile(grammar: IRuleRegistryOnigLib, endRegexSource: String?): CompiledRule {
        return getCachedCompiledPatterns(grammar).compile(grammar)
    }

    override fun compileAG(
        grammar: IRuleRegistryOnigLib,
        endRegexSource: String?,
        allowA: Boolean,
        allowG: Boolean
    ): CompiledRule {
        return getCachedCompiledPatterns(grammar).compileAG(grammar, allowA, allowG)
    }

    private fun getCachedCompiledPatterns(grammar: IRuleRegistryOnigLib): RegExpSourceList {
        val cached = _cachedCompiledPatterns
        if (cached != null) return cached
        return synchronized(this) {
            val doubleChecked = _cachedCompiledPatterns
            if (doubleChecked != null) {
                doubleChecked
            } else {
                val result = RegExpSourceList()
                collectPatterns(grammar, result)
                _cachedCompiledPatterns = result
                result
            }
        }
    }
}

public class BeginEndRule internal constructor(
    id: RuleId,
    name: String?,
    contentName: String?,
    begin: String,
    public val beginCaptures: List<CaptureRule?>,
    end: String?,
    public val endCaptures: List<CaptureRule?>,
    public val applyEndPatternLast: Boolean,
    patterns: CompilePatternsResult
) : Rule(id, name, contentName) {

    private val _begin = RegExpSource(begin, id)
    private val _end = RegExpSource(end ?: "\uFFFF", RuleId.END_RULE)
    public val endHasBackReferences: Boolean = _end.hasBackReferences
    public val patterns: List<RuleId> = patterns.patterns
    public val hasMissingPatterns: Boolean = patterns.hasMissingPatterns
    internal override val dependsOnRecursiveInclude: Boolean = patterns.dependsOnRecursiveInclude

    @Volatile
    private var _cachedCompiledPatterns: RegExpSourceList? = null

    public fun getEndWithResolvedBackReferences(lineText: String, captureIndices: List<CaptureIndex>): String {
        return _end.resolveBackReferences(lineText, captureIndices)
    }

    override fun collectPatterns(grammar: IRuleRegistry, out: RegExpSourceList) {
        out.push(_begin)
    }

    override fun compile(grammar: IRuleRegistryOnigLib, endRegexSource: String?): CompiledRule {
        val compiledPatterns = getCachedCompiledPatterns(grammar)
        return if (_end.hasBackReferences && endRegexSource != null) {
            compiledPatterns.compileWithSource(
                onigLib = grammar,
                index = endPatternIndex(compiledPatterns),
                newSource = endRegexSource
            )
        } else {
            compiledPatterns.compile(grammar)
        }
    }

    override fun compileAG(
        grammar: IRuleRegistryOnigLib,
        endRegexSource: String?,
        allowA: Boolean,
        allowG: Boolean
    ): CompiledRule {
        val compiledPatterns = getCachedCompiledPatterns(grammar)
        return if (_end.hasBackReferences && endRegexSource != null) {
            compiledPatterns.compileAGWithSource(
                onigLib = grammar,
                index = endPatternIndex(compiledPatterns),
                newSource = endRegexSource,
                allowA = allowA,
                allowG = allowG
            )
        } else {
            compiledPatterns.compileAG(grammar, allowA, allowG)
        }
    }

    private fun endPatternIndex(compiledPatterns: RegExpSourceList): Int =
        if (applyEndPatternLast) compiledPatterns.length() - 1 else 0

    private fun getCachedCompiledPatterns(grammar: IRuleRegistryOnigLib): RegExpSourceList {
        val cached = _cachedCompiledPatterns
        if (cached != null) return cached
        return synchronized(this) {
            val doubleChecked = _cachedCompiledPatterns
            if (doubleChecked != null) {
                doubleChecked
            } else {
                val list = RegExpSourceList(isDynamic = _end.hasBackReferences)
                PatternCollector(grammar, list).collect(patterns)
                val endPattern = if (_end.hasBackReferences) _end.clone(isDynamic = true) else _end
                if (applyEndPatternLast) list.push(endPattern) else list.unshift(endPattern)
                _cachedCompiledPatterns = list
                list
            }
        }
    }
}

public class BeginWhileRule internal constructor(
    id: RuleId,
    name: String?,
    contentName: String?,
    begin: String,
    public val beginCaptures: List<CaptureRule?>,
    whilePattern: String,
    public val whileCaptures: List<CaptureRule?>,
    patterns: CompilePatternsResult
) : Rule(id, name, contentName) {

    private val _begin = RegExpSource(begin, id)
    private val _while = RegExpSource(whilePattern, RuleId.WHILE_RULE)
    public val whileHasBackReferences: Boolean = _while.hasBackReferences
    public val patterns: List<RuleId> = patterns.patterns
    public val hasMissingPatterns: Boolean = patterns.hasMissingPatterns
    internal override val dependsOnRecursiveInclude: Boolean = patterns.dependsOnRecursiveInclude

    @Volatile
    private var _cachedCompiledPatterns: RegExpSourceList? = null

    @Volatile
    private var _cachedCompiledWhilePatterns: RegExpSourceList? = null

    public fun getWhileWithResolvedBackReferences(lineText: String, captureIndices: List<CaptureIndex>): String {
        return _while.resolveBackReferences(lineText, captureIndices)
    }

    override fun collectPatterns(grammar: IRuleRegistry, out: RegExpSourceList) {
        out.push(_begin)
    }

    override fun compile(grammar: IRuleRegistryOnigLib, endRegexSource: String?): CompiledRule {
        return getCachedCompiledPatterns(grammar).compile(grammar)
    }

    override fun compileAG(
        grammar: IRuleRegistryOnigLib,
        endRegexSource: String?,
        allowA: Boolean,
        allowG: Boolean
    ): CompiledRule {
        return getCachedCompiledPatterns(grammar).compileAG(grammar, allowA, allowG)
    }

    private fun getCachedCompiledPatterns(grammar: IRuleRegistryOnigLib): RegExpSourceList {
        val cached = _cachedCompiledPatterns
        if (cached != null) return cached
        return synchronized(this) {
            val doubleChecked = _cachedCompiledPatterns
            if (doubleChecked != null) {
                doubleChecked
            } else {
                val result = RegExpSourceList()
                PatternCollector(grammar, result).collect(patterns)
                _cachedCompiledPatterns = result
                result
            }
        }
    }

    public fun compileWhileAG(
        grammar: IRuleRegistryOnigLib,
        endRegexSource: String?,
        allowA: Boolean,
        allowG: Boolean
    ): CompiledRule {
        val compiledPatterns = getCachedCompiledWhilePatterns()
        return if (_while.hasBackReferences) {
            compiledPatterns.compileAGWithSource(
                onigLib = grammar,
                index = 0,
                newSource = endRegexSource ?: "\uFFFF",
                allowA = allowA,
                allowG = allowG
            )
        } else {
            compiledPatterns.compileAG(grammar, allowA, allowG)
        }
    }

    private fun getCachedCompiledWhilePatterns(): RegExpSourceList {
        val cached = _cachedCompiledWhilePatterns
        if (cached != null) return cached
        return synchronized(this) {
            val doubleChecked = _cachedCompiledWhilePatterns
            if (doubleChecked != null) {
                doubleChecked
            } else {
                val list = RegExpSourceList(isDynamic = _while.hasBackReferences)
                list.push(if (_while.hasBackReferences) _while.clone(isDynamic = true) else _while)
                _cachedCompiledWhilePatterns = list
                list
            }
        }
    }
}

/** Flattens include-only rules in grammar order for one scanner. */
private class PatternCollector(
    private val grammar: IRuleRegistry,
    private val out: RegExpSourceList
) {
    private val visited = HashSet<IncludeOnlyRule>()

    // A second visit either closes a cycle or reaches a branch already known to
    // contain one. Replaying those branches can enumerate exponentially many paths.
    fun expand(rule: IncludeOnlyRule): Boolean {
        if (!visited.add(rule)) return true
        val reachesCycle = collect(rule.patterns) || rule.dependsOnRecursiveInclude
        // Acyclic siblings may deliberately include the same patterns more than once.
        if (!reachesCycle) visited.remove(rule)
        return reachesCycle
    }

    fun collect(patterns: List<RuleId>): Boolean {
        var reachesCycle = false
        for (id in patterns) {
            val rule = grammar.getRule(id) ?: continue
            if (rule is IncludeOnlyRule) {
                if (expand(rule)) reachesCycle = true
            } else {
                rule.collectPatterns(grammar, out)
            }
        }
        return reachesCycle
    }
}
