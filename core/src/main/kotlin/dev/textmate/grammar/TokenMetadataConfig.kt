package dev.textmate.grammar

/**
 * Per-grammar configuration for metadata that is resolved while tokenizing.
 *
 * The maps are copied on construction and preserve iteration order, so later
 * changes to the caller's maps cannot alter [tokenTypes] precedence.
 */
public class TokenMetadataConfig(
    initialLanguageId: Int = 0,
    embeddedLanguages: Map<String, Int> = emptyMap(),
    tokenTypes: Map<String, StandardTokenType> = emptyMap()
) {
    public val initialLanguageId: Int = initialLanguageId
    public val embeddedLanguages: Map<String, Int> = embeddedLanguages.toMap()
    public val tokenTypes: Map<String, StandardTokenType> = tokenTypes.toMap()

    // Map equality ignores iteration order, but tokenTypes precedence depends on it.
    private val orderedTokenTypes: List<Pair<String, StandardTokenType>> =
        this.tokenTypes.entries.map { it.key to it.value }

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

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is TokenMetadataConfig) return false
        return initialLanguageId == other.initialLanguageId &&
            embeddedLanguages == other.embeddedLanguages &&
            orderedTokenTypes == other.orderedTokenTypes
    }

    override fun hashCode(): Int {
        var result = initialLanguageId
        result = 31 * result + embeddedLanguages.hashCode()
        result = 31 * result + orderedTokenTypes.hashCode()
        return result
    }

    override fun toString(): String =
        "TokenMetadataConfig(initialLanguageId=$initialLanguageId, " +
            "embeddedLanguages=$embeddedLanguages, tokenTypes=$tokenTypes)"
}

private const val MAX_LANGUAGE_ID = 0xFF
