package dev.textmate.grammar.tokenize

import dev.textmate.grammar.StandardTokenType
import java.util.concurrent.ConcurrentHashMap

/**
 * Metadata contributed by a single scope name.
 *
 * A null [tokenType] means the scope does not specify a type, so an enclosing
 * type must be retained. [StandardTokenType.OTHER] is different: it explicitly
 * ends inheritance from an enclosing comment or string.
 */
internal data class BasicScopeAttributes(
    val languageId: Int,
    val tokenType: StandardTokenType?
)

/**
 * Resolves language IDs and standard token types from TextMate scope names.
 * Port of `BasicScopeAttributesProvider` from vscode-textmate.
 */
internal class BasicScopeAttributesProvider(
    initialLanguageId: Int,
    embeddedLanguages: Map<String, Int>
) {
    private val defaultAttributes = BasicScopeAttributes(initialLanguageId, tokenType = null)
    private val embeddedLanguageScopes: List<Map.Entry<String, Int>> =
        embeddedLanguages.entries.sortedByDescending { it.key.length }
    private val cache = ConcurrentHashMap<String, BasicScopeAttributes>()

    fun getDefaultAttributes(): BasicScopeAttributes = defaultAttributes

    fun getBasicScopeAttributes(scopeName: String?): BasicScopeAttributes {
        if (scopeName == null) {
            return BasicScopeAttributes(languageId = 0, tokenType = StandardTokenType.OTHER)
        }
        return cache.computeIfAbsent(scopeName) {
            BasicScopeAttributes(
                languageId = scopeToLanguage(scopeName),
                tokenType = toStandardTokenType(scopeName)
            )
        }
    }

    private fun scopeToLanguage(scopeName: String): Int {
        for ((embeddedScope, languageId) in embeddedLanguageScopes) {
            if (scopeName == embeddedScope || scopeName.startsWith("$embeddedScope.")) {
                return languageId
            }
        }
        return 0
    }

    private fun toStandardTokenType(scopeName: String): StandardTokenType? {
        val match = STANDARD_TOKEN_TYPE_REGEXP.find(scopeName) ?: return null
        return when (match.groupValues[1]) {
            "comment" -> StandardTokenType.COMMENT
            "string" -> StandardTokenType.STRING
            "regex" -> StandardTokenType.REGEX
            "meta.embedded" -> StandardTokenType.OTHER
            else -> error("Unexpected match for standard token type: ${match.value}")
        }
    }

    private companion object {
        val STANDARD_TOKEN_TYPE_REGEXP = Regex("""\b(comment|string|regex|meta\.embedded)\b""")
    }
}
