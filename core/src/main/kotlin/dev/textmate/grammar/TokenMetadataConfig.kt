package dev.textmate.grammar

import dev.textmate.grammar.tokenize.BasicScopeAttributesProvider
import dev.textmate.grammar.tokenize.ScopeStack
import dev.textmate.theme.Theme
import java.util.Collections

/**
 * Reusable settings for binary output. Language IDs fit in eight bits.
 * A value of zero in [embeddedLanguages] keeps the enclosing language.
 * The last matching selector in [tokenTypes] wins. Use an ordered map when order matters.
 *
 * The maps are copied on construction and preserve iteration order, so later
 * changes to the caller's maps cannot alter [tokenTypes] precedence.
 */
public class TokenMetadataConfig private constructor(
    public val initialLanguageId: Int,
    embeddedLanguages: Map<String, Int>,
    tokenTypes: Map<String, StandardTokenType>,
    public val theme: Theme?
) {
    @JvmOverloads
    public constructor(
        initialLanguageId: Int = 0,
        embeddedLanguages: Map<String, Int> = emptyMap(),
        tokenTypes: Map<String, StandardTokenType> = emptyMap()
    ) : this(initialLanguageId, embeddedLanguages, tokenTypes, null)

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

    /**
     * Returns settings that resolve colors against [theme]. Pass null to omit colors.
     * Keep each line's packed output with its palette. After a theme change, regenerate
     * styled output even for lines whose syntax state has not changed.
     */
    public fun withTheme(theme: Theme?): TokenMetadataConfig =
        TokenMetadataConfig(initialLanguageId, embeddedLanguages, tokenTypes, theme)

    internal val defaults: EncodedTokenAttributes = EncodedTokenAttributes.EMPTY.with(
        languageId = initialLanguageId,
        fontStyle = theme?.getDefaults()?.fontStyle,
        foreground = theme?.getDefaults()?.foregroundId?.takeIf { it in 1..FOREGROUND_COLOR_ID_MAX },
        background = theme?.getDefaults()?.backgroundId?.takeIf { it in 1..BACKGROUND_COLOR_ID_MAX }
    )

    internal fun merge(parent: EncodedTokenAttributes, path: ScopeStack): EncodedTokenAttributes {
        val basic = attributes.getBasicScopeAttributes(path.scopeName)
        val style = theme?.match(path)
        // A palette may contain more colors than the packed fields can represent.
        // Leave the inherited color in place for both missing and out-of-range IDs.
        return parent.with(
            languageId = basic.languageId.takeIf { it != 0 },
            tokenType = basic.tokenType,
            fontStyle = style?.fontStyle,
            foreground = style?.foregroundId?.takeIf { it in 1..FOREGROUND_COLOR_ID_MAX },
            background = style?.backgroundId?.takeIf { it in 1..BACKGROUND_COLOR_ID_MAX }
        )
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
        return theme === other.theme &&
            initialLanguageId == other.initialLanguageId &&
            embeddedLanguages == other.embeddedLanguages &&
            tokenTypes.entries.toList() == other.tokenTypes.entries.toList()
    }

    override fun hashCode(): Int {
        var result = initialLanguageId
        result = 31 * result + embeddedLanguages.hashCode()
        result = 31 * result + tokenTypes.hashCode()
        return 31 * result + theme.hashCode()
    }

    override fun toString(): String =
        "TokenMetadataConfig(initialLanguageId=$initialLanguageId, " +
            "embeddedLanguages=$embeddedLanguages, tokenTypes=$tokenTypes, theme=${theme?.name})"
}

private const val MAX_LANGUAGE_ID = 0xFF
