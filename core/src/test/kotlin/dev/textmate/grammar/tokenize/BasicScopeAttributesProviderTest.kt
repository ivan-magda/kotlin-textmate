package dev.textmate.grammar.tokenize

import dev.textmate.grammar.StandardTokenType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BasicScopeAttributesProviderTest {

    @Test
    fun `default attributes carry initial language and no token type`() {
        val provider = BasicScopeAttributesProvider(initialLanguageId = 7, embeddedLanguages = emptyMap())

        assertEquals(BasicScopeAttributes(7, null), provider.getDefaultAttributes())
    }

    @Test
    fun `null scope resolves to other with no language`() {
        val provider = BasicScopeAttributesProvider(
            initialLanguageId = 7,
            embeddedLanguages = mapOf("source.test" to 2)
        )

        assertEquals(BasicScopeAttributes(0, StandardTokenType.OTHER), provider.getBasicScopeAttributes(null))
    }

    @Test
    fun `standard scopes map to token types`() {
        val provider = BasicScopeAttributesProvider(initialLanguageId = 0, embeddedLanguages = emptyMap())

        assertEquals(StandardTokenType.COMMENT, provider.getBasicScopeAttributes("comment.line.test").tokenType)
        assertEquals(StandardTokenType.STRING, provider.getBasicScopeAttributes("string.quoted.test").tokenType)
        assertEquals(StandardTokenType.REGEX, provider.getBasicScopeAttributes("regex.test").tokenType)
        assertEquals(StandardTokenType.OTHER, provider.getBasicScopeAttributes("meta.embedded.block").tokenType)
        assertNull(provider.getBasicScopeAttributes("keyword.control.test").tokenType)
    }

    @Test
    fun `standard token type requires word boundaries and uses the first match`() {
        val provider = BasicScopeAttributesProvider(initialLanguageId = 0, embeddedLanguages = emptyMap())

        assertNull(provider.getBasicScopeAttributes("notcomment").tokenType)
        assertNull(provider.getBasicScopeAttributes("commentary").tokenType)
        assertNull(provider.getBasicScopeAttributes("stringify").tokenType)
        assertEquals(StandardTokenType.COMMENT, provider.getBasicScopeAttributes("comment.string.test").tokenType)
        assertEquals(StandardTokenType.STRING, provider.getBasicScopeAttributes("string.comment.test").tokenType)
    }

    @Test
    fun `embedded languages match the longest dotted prefix`() {
        val provider = BasicScopeAttributesProvider(
            initialLanguageId = 0,
            embeddedLanguages = mapOf(
                "source" to 1,
                "source.css" to 2,
                "source.css.embedded" to 3
            )
        )

        assertEquals(3, provider.getBasicScopeAttributes("source.css.embedded.html").languageId)
        assertEquals(2, provider.getBasicScopeAttributes("source.css").languageId)
        assertEquals(1, provider.getBasicScopeAttributes("source.js").languageId)
        assertEquals(0, provider.getBasicScopeAttributes("sourcecss.embedded").languageId)
        assertEquals(0, provider.getBasicScopeAttributes("text.html").languageId)
    }

    @Test
    fun `language and token type are resolved independently`() {
        val provider = BasicScopeAttributesProvider(
            initialLanguageId = 0,
            embeddedLanguages = mapOf("string.quoted" to 4)
        )

        assertEquals(
            BasicScopeAttributes(4, StandardTokenType.STRING),
            provider.getBasicScopeAttributes("string.quoted.double")
        )
    }
}
