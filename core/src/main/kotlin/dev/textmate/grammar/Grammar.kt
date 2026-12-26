package dev.textmate.grammar

import dev.textmate.grammar.raw.RawGrammar
import dev.textmate.grammar.raw.RawRule
import dev.textmate.grammar.rule.IRuleFactoryHelper
import dev.textmate.grammar.rule.IRuleRegistryOnigLib
import dev.textmate.grammar.rule.Rule
import dev.textmate.grammar.rule.RuleFactory
import dev.textmate.grammar.rule.RuleId
import dev.textmate.grammar.tokenize.AttributedScopeStack
import dev.textmate.grammar.tokenize.Deadline
import dev.textmate.grammar.tokenize.INITIAL
import dev.textmate.grammar.tokenize.LineTokens
import dev.textmate.grammar.tokenize.StateStack
import dev.textmate.grammar.tokenize.StateStackImpl
import dev.textmate.grammar.tokenize.deadlineFor
import dev.textmate.grammar.tokenize.tokenizeString
import dev.textmate.grammar.tokenize.validateTimeLimit
import dev.textmate.regex.IOnigLib
import dev.textmate.regex.OnigScanner
import dev.textmate.regex.OnigString
import java.util.*
import kotlin.time.Duration

/**
 * Main Grammar class — compiles a [RawGrammar] into rules and tokenizes lines.
 * Port of `Grammar` from vscode-textmate `grammar.ts`.
 *
 * Supports cross-grammar `include` resolution via [grammarLookup].
 * Supports injection grammars (both inline [RawGrammar.injections] and external [injectionLookup]).
 */
@Suppress("TooManyFunctions")
public class Grammar(
    private val rootScopeName: String,
    private val rawGrammar: RawGrammar,
    private val onigLib: IOnigLib,
    private val grammarLookup: ((String) -> RawGrammar?)? = null,
    private val injectionLookup: (() -> List<RawGrammar>)? = null
) : IRuleFactoryHelper, IRuleRegistryOnigLib {

    private val _includedGrammars = mutableMapOf<String, RawGrammar>()
    private val _includedRepositories = mutableMapOf<String, MutableMap<String, RawRule>>()
    private var _rootId: RuleId? = null
    private var _lastRuleId = 0
    private val _ruleId2desc = mutableListOf<Rule?>(null) // index 0 unused

    // IdentityHashMap: structurally equal RawRule objects at different tree positions must get independent rule IDs.
    private val _rawRuleIdCache = IdentityHashMap<RawRule, RuleId>()

    @Suppress("DoubleMutabilityForCollection")
    private var _repository: MutableMap<String, RawRule>? = null
    private var _injections: List<InjectionRule>? = null

    internal fun getInjections(): List<InjectionRule> {
        val cached = _injections
        if (cached != null) return cached
        val result = collectInjections()
        _injections = result
        return result
    }

    private fun collectInjections(): List<InjectionRule> {
        val result = mutableListOf<InjectionRule>()
        val (_, repository) = ensureCompiled()

        // Inline injections from the rawGrammar.injections map
        rawGrammar.injections?.forEach { (selector, rawRule) ->
            val matchers = InjectionSelectorParser.createMatchers(selector)
            if (matchers.isEmpty()) return@forEach
            val ruleId = RuleFactory.getCompiledRuleId(rawRule, this, repository)
            for (mwp in matchers) {
                result.add(InjectionRule(selector, mwp.matcher, mwp.priority, ruleId))
            }
        }

        // External injection grammars with injectionSelector
        injectionLookup?.invoke()?.forEach { injectorRaw ->
            if (injectorRaw.scopeName == rootScopeName) {
                return@forEach
            }

            val selector = injectorRaw.injectionSelector ?: return@forEach
            val matchers = InjectionSelectorParser.createMatchers(selector)
            if (matchers.isEmpty()) {
                return@forEach
            }

            val injectorRepo = RuleFactory.initGrammarRepository(injectorRaw)
            val injectorRule = RawRule(patterns = injectorRaw.patterns)
            val ruleId = RuleFactory.getCompiledRuleId(injectorRule, this, injectorRepo)

            for (mwp in matchers) {
                result.add(InjectionRule(selector, mwp.matcher, mwp.priority, ruleId))
            }
        }

        result.sortBy { it.priority.value }
        return result
    }

    // --- IRuleRegistry ---

    override fun getRule(ruleId: RuleId): Rule? {
        return _ruleId2desc.getOrNull(ruleId.id)
    }

    override fun <T : Rule> registerRule(factory: (RuleId) -> T): T {
        val id = RuleId(++_lastRuleId)
        while (_ruleId2desc.size <= id.id) {
            _ruleId2desc.add(null)
        }
        val rule = factory(id)
        _ruleId2desc[id.id] = rule
        return rule
    }

    // --- IRuleFactoryHelper cache ---

    override fun getCachedRuleId(rawRule: RawRule): RuleId? =
        _rawRuleIdCache[rawRule]

    override fun setCachedRuleId(rawRule: RawRule, id: RuleId) {
        _rawRuleIdCache[rawRule] = id
    }

    // --- IGrammarRegistry ---

    override fun getExternalGrammar(
        scopeName: String,
        repository: MutableMap<String, RawRule>
    ): RawGrammar? {
        _includedGrammars[scopeName]?.let { return it }
        val raw = grammarLookup?.invoke(scopeName) ?: return null
        _includedGrammars[scopeName] = raw
        return raw
    }

    override fun getExternalGrammarRepository(
        scopeName: String,
        repository: MutableMap<String, RawRule>
    ): MutableMap<String, RawRule>? {
        _includedRepositories[scopeName]?.let { return it }
        val externalGrammar = getExternalGrammar(scopeName, repository) ?: return null
        val initialized = RuleFactory.initGrammarRepository(externalGrammar, base = repository["\$base"])
        _includedRepositories[scopeName] = initialized
        return initialized
    }

    // --- IOnigLib (delegate) ---

    override fun createOnigScanner(patterns: List<String>): OnigScanner {
        return onigLib.createOnigScanner(patterns)
    }

    override fun createOnigString(str: String): OnigString {
        return onigLib.createOnigString(str)
    }

    // --- Tokenization ---

    private fun ensureCompiled(): Pair<RuleId, MutableMap<String, RawRule>> {
        val rootId = _rootId
        val repo = _repository

        if (rootId != null && repo != null) {
            return rootId to repo
        }

        val newRepo = RuleFactory.initGrammarRepository(rawGrammar)
        val selfRule = newRepo["\$self"] ?: error("Grammar repository missing \$self")
        val newRootId = RuleFactory.getCompiledRuleId(selfRule, this, newRepo)

        _rootId = newRootId
        _repository = newRepo

        return newRootId to newRepo
    }

    public fun tokenizeLine(lineText: String, prevState: StateStack? = null): TokenizeLineResult =
        tokenizeLineWithDeadline(lineText, prevState) { null }

    /**
     * Tokenizes [lineText] with a cooperative [timeLimit]. The budget starts after
     * preparing the grammar, injections and encoded input. Checks run between
     * match iterations and cannot interrupt an individual regex search.
     * [Duration.INFINITE] disables the limit. [Duration.ZERO] skips matching.
     */
    public fun tokenizeLine(
        lineText: String,
        prevState: StateStack?,
        timeLimit: Duration
    ): TokenizeLineResult {
        validateTimeLimit(timeLimit)
        return tokenizeLineWithDeadline(lineText, prevState) { deadlineFor(timeLimit) }
    }

    internal fun tokenizeLineWithDeadline(
        lineText: String,
        prevState: StateStack?,
        startDeadline: () -> Deadline?
    ): TokenizeLineResult {
        val (rootId, _) = ensureCompiled()
        getInjections()

        val isFirstLine: Boolean
        val state: StateStackImpl

        if (prevState == null || prevState === INITIAL) {
            isFirstLine = true

            val rootRule = getRule(rootId)
            val rootScopeName = rootRule?.getName(null, null) ?: rootScopeName

            val scopeList = AttributedScopeStack.createRoot(rootScopeName, 0)
            state = StateStackImpl(
                parent = null,
                ruleId = rootId,
                enterPos = -1,
                anchorPos = -1,
                beginRuleCapturedEOL = false,
                endRule = null,
                nameScopesList = scopeList,
                contentNameScopesList = scopeList
            )
        } else {
            isFirstLine = false
            state = prevState as? StateStackImpl
                ?: error("prevState must be a StateStack returned by a previous tokenizeLine call")
            state.reset()
        }

        val lineWithNewline = lineText + "\n"
        val onigLineText = createOnigString(lineWithNewline)
        val lineLength = onigLineText.content.length

        val lineTokens = LineTokens()
        val result = tokenizeString(
            grammar = this,
            lineText = onigLineText,
            isFirstLine = isFirstLine,
            linePos = 0,
            stack = state,
            lineTokens = lineTokens,
            checkWhile = true,
            deadline = startDeadline()
        )

        val tokens = lineTokens.getResult(result.stack, lineLength)

        return TokenizeLineResult(
            tokens = tokens,
            ruleStack = result.stack,
            stoppedEarly = result.stoppedEarly
        )
    }
}
