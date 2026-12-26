package dev.textmate.grammar

import dev.textmate.grammar.tokenize.BasicScopeAttributesProvider
import dev.textmate.grammar.tokenize.ScopeStack
import java.util.Collections

/**
 * Reusable settings for binary output. Language IDs fit in eight bits.
 * A value of zero in [embeddedLanguages] keeps the enclosing language.
 * The last matching selector in [tokenTypes] wins. Use an ordered map when order matters.
 *
 * The maps are copied on construction and preserve iteration order, so later
 * changes to the caller's maps cannot alter [tokenTypes] precedence.
 */
public class TokenMetadataConfig @JvmOverloads constructor(
    initialLanguageId: Int = 0,
    embeddedLanguages: Map<String, Int> = emptyMap(),
    tokenTypes: Map<String, StandardTokenType> = emptyMap()
) {
    public val initialLanguageId: Int = initialLanguageId
    public val embeddedLanguages: Map<String, Int> =
        Collections.unmodifiableMap(LinkedHashMap(embeddedLanguages))
    public val tokenTypes: Map<String, StandardTokenType> =
        Collections.unmodifiableMap(LinkedHashMap(tokenTypes))

    init {
        require(initialLanguageId in 0..MAX_LANGUAGE_ID) {
            "initialLanguageId must be in 0..255, was $initialLanguageId"
        }
        for ((scope, languageId) in this.embeddedLanguages) {
            require(languageId in 0..MAX_LANGUAGE_ID) {
                "Language ID for scope '$scope' must be in 0..255, was $languageId"
            }
        }
    }

    private val attributes = BasicScopeAttributesProvider(this.embeddedLanguages)
    private val overrides = this.tokenTypes.flatMap { (selector, type) ->
        InjectionSelectorParser.createMatchers(selector).map { TokenTypeMatcher(it.matcher, type) }
    }

    internal val defaults: EncodedTokenAttributes =
        EncodedTokenAttributes.EMPTY.with(languageId = initialLanguageId)

    internal fun merge(parent: EncodedTokenAttributes, path: ScopeStack): EncodedTokenAttributes {
        val basic = attributes.getBasicScopeAttributes(path.scopeName)
        return parent.with(languageId = basic.languageId.takeIf { it != 0 }, tokenType = basic.tokenType)
    }

    internal fun applyOverrides(base: EncodedTokenAttributes, path: ScopeStack?): EncodedTokenAttributes {
        if (overrides.isEmpty()) return base
        val scopes = path?.getSegments().orEmpty()
        val match = overrides.lastOrNull { it.matcher(scopes) }
        return if (match == null) base else base.with(tokenType = match.type)
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is TokenMetadataConfig) return false
        return initialLanguageId == other.initialLanguageId &&
            embeddedLanguages == other.embeddedLanguages &&
            tokenTypes.entries.toList() == other.tokenTypes.entries.toList()
    }

    override fun hashCode(): Int {
        var result = initialLanguageId
        result = 31 * result + embeddedLanguages.hashCode()
        result = 31 * result + tokenTypes.hashCode()
        return result
    }

    override fun toString(): String =
        "TokenMetadataConfig(initialLanguageId=$initialLanguageId, " +
            "embeddedLanguages=$embeddedLanguages, tokenTypes=$tokenTypes)"
}

private const val MAX_LANGUAGE_ID = 0xFF
