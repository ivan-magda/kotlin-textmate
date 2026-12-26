package dev.textmate.grammar

import dev.textmate.grammar.raw.RawGrammar
import dev.textmate.grammar.raw.RawRule
import dev.textmate.grammar.rule.IRuleFactoryHelper
import dev.textmate.grammar.rule.IRuleRegistryOnigLib
import dev.textmate.grammar.rule.Rule
import dev.textmate.grammar.rule.RuleFactory
import dev.textmate.grammar.rule.RuleId
import dev.textmate.grammar.tokenize.AttributedScopeStack
import dev.textmate.grammar.tokenize.BasicScopeAttributes
import dev.textmate.grammar.tokenize.BasicScopeAttributesProvider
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
import dev.textmate.registry.PendingLoad
import dev.textmate.theme.NoThemeProvider
import dev.textmate.theme.ThemeProvider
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
public class Grammar @JvmOverloads constructor(
    private val rootScopeName: String,
    private val rawGrammar: RawGrammar,
    private val onigLib: IOnigLib,
    private val grammarLookup: ((String) -> RawGrammar?)? = null,
    private val injectionLookup: (() -> List<RawGrammar>)? = null,
    metadataConfig: TokenMetadataConfig = TokenMetadataConfig(),
    themeProvider: ThemeProvider? = null
) : IRuleFactoryHelper, IRuleRegistryOnigLib {

    /** Root scope name of this grammar, matching its registry lookup key. */
    public val scopeName: String = rootScopeName

    /** Human-readable grammar name from the raw grammar, if present. */
    public val name: String? = rawGrammar.name

    /** File extensions associated with this grammar; empty when the raw grammar has none. */
    public val fileTypes: List<String> = rawGrammar.fileTypes?.let { types ->
        java.util.Collections.unmodifiableList(types.toList())
    }.orEmpty()

    internal val themeProvider: ThemeProvider = themeProvider ?: NoThemeProvider

    private val basicScopeAttributesProvider = BasicScopeAttributesProvider(
        metadataConfig.initialLanguageId,
        metadataConfig.embeddedLanguages
    )
    private val tokenTypeMatchers: List<TokenTypeMatcher> = compileTokenTypeMatchers(metadataConfig.tokenTypes)

    private val _includedGrammars = mutableMapOf<String, RawGrammar>()
    private val _includedRepositories = mutableMapOf<String, MutableMap<String, RawRule>>()
    private var _lastRuleId = 0
    private val _ruleId2desc = mutableListOf<Rule?>(null) // index 0 unused

    // IdentityHashMap: structurally equal RawRule objects at different positions must get independent rule IDs.
    private val _rawRuleIdCache = IdentityHashMap<RawRule, RuleId>()

    private val preparationLock = Any()
    private val pendingLock = Any()
    private var preparing: PendingLoad<PreparedGrammar>? = null

    @Volatile
    private var preparedGrammar: PreparedGrammar? = null

    internal fun getInjections(): List<InjectionRule> = ensurePrepared().injections

    private fun collectInjections(repository: MutableMap<String, RawRule>): List<InjectionRule> {
        val result = mutableListOf<InjectionRule>()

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
        val prepared = preparedGrammar
        return if (prepared != null) {
            prepared.rules.getOrNull(ruleId.id)
        } else {
            _ruleId2desc.getOrNull(ruleId.id)
        }
    }

    override fun <T : Rule> registerRule(factory: (RuleId) -> T): T = synchronized(preparationLock) {
        val id = RuleId(++_lastRuleId)
        while (_ruleId2desc.size <= id.id) {
            _ruleId2desc.add(null)
        }
        val rule = factory(id)
        _ruleId2desc[id.id] = rule
        rule
    }

    // --- IRuleFactoryHelper cache ---

    override fun getCachedRuleId(rawRule: RawRule): RuleId? = synchronized(preparationLock) {
        _rawRuleIdCache[rawRule]
    }

    override fun setCachedRuleId(rawRule: RawRule, id: RuleId) {
        synchronized(preparationLock) {
            _rawRuleIdCache[rawRule] = id
        }
    }

    // --- IGrammarRegistry ---

    override fun getExternalGrammar(
        scopeName: String,
        repository: MutableMap<String, RawRule>
    ): RawGrammar? = synchronized(preparationLock) {
        _includedGrammars[scopeName]?.let { return@synchronized it }
        val raw = grammarLookup?.invoke(scopeName) ?: return@synchronized null
        _includedGrammars[scopeName] = raw
        raw
    }

    override fun getExternalGrammarRepository(
        scopeName: String,
        repository: MutableMap<String, RawRule>
    ): MutableMap<String, RawRule>? = synchronized(preparationLock) {
        _includedRepositories[scopeName]?.let { return@synchronized it }
        val externalGrammar = getExternalGrammar(scopeName, repository) ?: return@synchronized null
        val initialized = RuleFactory.initGrammarRepository(externalGrammar, base = repository["\$base"])
        _includedRepositories[scopeName] = initialized
        initialized
    }

    // --- IOnigLib (delegate) ---

    override fun createOnigScanner(patterns: List<String>): OnigScanner {
        return onigLib.createOnigScanner(patterns)
    }

    override fun createOnigString(str: String): OnigString {
        return onigLib.createOnigString(str)
    }

    // --- Tokenization ---

    private fun ensurePrepared(): PreparedGrammar = preparedGrammar ?: prepareOnce()

    @Suppress("ReturnCount")
    private fun prepareOnce(): PreparedGrammar {
        while (true) {
            val mine = PendingLoad<PreparedGrammar>(rootScopeName)
            // Waiters join the load before trying to acquire the compiler lock.
            val pending = synchronized(pendingLock) {
                preparedGrammar?.let { return it }
                preparing ?: mine.also { preparing = it }
            }
            if (pending === mine) {
                return mine.run(::prepareGrammar) {
                    synchronized(pendingLock) { preparing = null }
                }
            }
            pending.await()?.let { return it.getOrThrow() }
        }
    }

    @Suppress("TooGenericExceptionCaught")
    private fun prepareGrammar(): PreparedGrammar = synchronized(preparationLock) {
        try {
            val (rootId, repository) = compileRoot()
            val injections = collectInjections(repository)
            val snapshot = PreparedGrammar(
                rootId = rootId,
                rules = _ruleId2desc.toList(),
                injections = injections
            )
            preparedGrammar = snapshot
            snapshot
        } catch (t: Throwable) {
            resetCompilerState()
            throw t
        }
    }

    private fun resetCompilerState() {
        _lastRuleId = 0
        _ruleId2desc.clear()
        _ruleId2desc.add(null)
        _rawRuleIdCache.clear()
        _includedGrammars.clear()
        _includedRepositories.clear()
    }

    private fun compileRoot(): Pair<RuleId, MutableMap<String, RawRule>> {
        val repository = RuleFactory.initGrammarRepository(rawGrammar)
        val selfRule = repository["\$self"] ?: error("Grammar repository missing \$self")
        val rootId = RuleFactory.getCompiledRuleId(selfRule, this, repository)
        return rootId to repository
    }

    internal fun getBasicScopeAttributes(scopeName: String?): BasicScopeAttributes =
        basicScopeAttributesProvider.getBasicScopeAttributes(scopeName)

    private fun compileTokenTypeMatchers(
        tokenTypes: Map<String, StandardTokenType>
    ): List<TokenTypeMatcher> {
        val result = mutableListOf<TokenTypeMatcher>()
        for ((selector, tokenType) in tokenTypes) {
            for (matcher in InjectionSelectorParser.createMatchers(selector)) {
                result.add(TokenTypeMatcher(matcher.matcher, tokenType))
            }
        }
        return result
    }

    @JvmOverloads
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
        val run = tokenize(lineText, prevState, emitBinaryTokens = false, startDeadline = startDeadline)
        return TokenizeLineResult(
            tokens = run.lineTokens.getResult(run.ruleStack, run.lineLength),
            ruleStack = run.ruleStack,
            stoppedEarly = run.stoppedEarly
        )
    }

    @JvmOverloads
    public fun tokenizeLine2(lineText: String, prevState: StateStack? = null): TokenizeLineResult2 {
        val run = tokenize(lineText, prevState, emitBinaryTokens = true, startDeadline = { null })
        return TokenizeLineResult2(
            tokens = run.lineTokens.getBinaryResult(run.ruleStack, run.lineLength),
            ruleStack = run.ruleStack
        )
    }

    private fun createInitialState(rootId: RuleId): StateStackImpl {
        val rootRule = getRule(rootId)
        val rootScopeName = rootRule?.getName(null, null) ?: rootScopeName

        val defaultAttributes = basicScopeAttributesProvider.getDefaultAttributes()
        val defaultStyle = themeProvider.getDefaults()
        val initialMetadata = EncodedTokenAttributes.EMPTY.with(
            languageId = defaultAttributes.languageId,
            tokenType = defaultAttributes.tokenType,
            fontStyle = defaultStyle.fontStyle,
            foreground = defaultStyle.foregroundId.takeIf { it in 1..FOREGROUND_COLOR_ID_MAX },
            background = defaultStyle.backgroundId.takeIf { it in 1..BACKGROUND_COLOR_ID_MAX }
        )
        val scopeList = AttributedScopeStack.createRootAndLookUpScopeName(
            rootScopeName,
            initialMetadata,
            this
        )
        return StateStackImpl(
            parent = null,
            ruleId = rootId,
            enterPos = -1,
            anchorPos = -1,
            beginRuleCapturedEOL = false,
            endRule = null,
            nameScopesList = scopeList,
            contentNameScopesList = scopeList
        )
    }

    private fun tokenize(
        lineText: String,
        prevState: StateStack?,
        emitBinaryTokens: Boolean,
        startDeadline: () -> Deadline?
    ): TokenizationRun {
        val prepared = ensurePrepared()
        val rootId = prepared.rootId

        val isFirstLine: Boolean
        val state: StateStackImpl

        if (prevState == null || prevState === INITIAL) {
            isFirstLine = true
            state = createInitialState(rootId)
        } else {
            isFirstLine = false
            val prevStack = prevState as? StateStackImpl
                ?: error("prevState must be a StateStack returned by a previous tokenizeLine call")
            state = prevStack.resetForLine()
        }

        val lineWithNewline = lineText + "\n"
        val onigLineText = createOnigString(lineWithNewline)
        val lineLength = onigLineText.content.length

        val lineTokens = LineTokens(emitBinaryTokens, lineText, tokenTypeMatchers)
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

        return TokenizationRun(
            lineTokens = lineTokens,
            ruleStack = result.stack,
            lineLength = lineLength,
            stoppedEarly = result.stoppedEarly
        )
    }

    private data class TokenizationRun(
        val lineTokens: LineTokens,
        val ruleStack: StateStackImpl,
        val lineLength: Int,
        val stoppedEarly: Boolean
    )

    private class PreparedGrammar(
        val rootId: RuleId,
        val rules: List<Rule?>,
        val injections: List<InjectionRule>
    )
}
