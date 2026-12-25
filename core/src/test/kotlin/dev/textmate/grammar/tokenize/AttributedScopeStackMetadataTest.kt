package dev.textmate.grammar.tokenize

import dev.textmate.grammar.EncodedTokenAttributes
import dev.textmate.grammar.StandardTokenType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class AttributedScopeStackMetadataTest {

    @Test
    fun `pushing scopes merges metadata without overwriting absent fields`() {
        val root = AttributedScopeStack.createRoot(
            "source.test",
            EncodedTokenAttributes.EMPTY.with(languageId = 7)
        )

        val string = root.pushAttributed("string.quoted") {
            BasicScopeAttributes(languageId = 0, tokenType = StandardTokenType.STRING)
        }
        assertEquals(7, string.tokenAttributes.languageId)
        assertEquals(StandardTokenType.STRING, string.tokenAttributes.tokenType)

        val identifier = string.pushAttributed("identifier") {
            BasicScopeAttributes(languageId = 0, tokenType = null)
        }
        assertEquals(7, identifier.tokenAttributes.languageId)
        assertEquals(StandardTokenType.STRING, identifier.tokenAttributes.tokenType)

        val embedded = identifier.pushAttributed("meta.embedded") {
            BasicScopeAttributes(languageId = 3, tokenType = StandardTokenType.OTHER)
        }
        assertEquals(3, embedded.tokenAttributes.languageId)
        assertEquals(StandardTokenType.OTHER, embedded.tokenAttributes.tokenType)

        val comment = embedded.pushAttributed("comment.block") {
            BasicScopeAttributes(languageId = 0, tokenType = StandardTokenType.COMMENT)
        }
        assertEquals(3, comment.tokenAttributes.languageId)
        assertEquals(StandardTokenType.COMMENT, comment.tokenAttributes.tokenType)
    }

    @Test
    fun `space separated scopes are merged in order`() {
        val root = AttributedScopeStack.createRoot("source.test", EncodedTokenAttributes.EMPTY)

        val pushed = root.pushAttributed("string.quoted meta.embedded") { scope ->
            when (scope) {
                "string.quoted" -> BasicScopeAttributes(languageId = 2, tokenType = StandardTokenType.STRING)
                "meta.embedded" -> BasicScopeAttributes(languageId = 4, tokenType = StandardTokenType.OTHER)
                else -> BasicScopeAttributes(languageId = 0, tokenType = null)
            }
        }

        assertEquals(listOf("source.test", "string.quoted", "meta.embedded"), pushed.getScopeNames())
        assertEquals(4, pushed.tokenAttributes.languageId)
        assertEquals(StandardTokenType.OTHER, pushed.tokenAttributes.tokenType)
        assertEquals(2, pushed.parent!!.tokenAttributes.languageId)
        assertEquals(StandardTokenType.STRING, pushed.parent!!.tokenAttributes.tokenType)
    }

    @Test
    fun `metadata changes make equal scope chains unequal`() {
        val first = AttributedScopeStack.createRoot("source.test", EncodedTokenAttributes.EMPTY)
            .pushAttributed("string.quoted") {
                BasicScopeAttributes(languageId = 0, tokenType = StandardTokenType.STRING)
            }
        val second = AttributedScopeStack.createRoot("source.test", EncodedTokenAttributes.EMPTY)
            .pushAttributed("string.quoted") {
                BasicScopeAttributes(languageId = 0, tokenType = StandardTokenType.COMMENT)
            }

        assertNotEquals(first, second)
    }
}
