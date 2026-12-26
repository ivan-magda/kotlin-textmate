package dev.textmate.grammar.tokenize

import dev.textmate.grammar.StandardTokenType
import dev.textmate.grammar.TokenMetadataConfig
import org.junit.Assert.assertEquals
import org.junit.Test

class LineMetadataTest {
    @Test
    fun `language and type inherit independently and recover after a sibling scope`() {
        val config = TokenMetadataConfig(7, mapOf("meta" to 2, "meta.embedded" to 4))
        val line = LineMetadata(config)
        val root = ScopeStack(null, "source.test")
        val string = root.push("string.quoted")
        val embedded = string.push("meta.embedded.js").push("identifier")

        assertEquals(0x0207, line.resolve(string).bits)
        assertEquals(4, line.resolve(embedded).bits)
        assertEquals(0x0104, line.resolve(embedded.push("comment")).bits)
        assertEquals(0x0207, line.resolve(string.push("punctuation")).bits)
        assertEquals(7, line.resolve(root).bits)
        assertEquals(4, line.resolve(embedded).bits)
    }

    @Test
    fun `a selector applied to a parent does not change the word inherited by its child`() {
        val config = TokenMetadataConfig(
            tokenTypes = linkedMapOf(
                "source.test comment -punctuation" to StandardTokenType.REGEX,
                "comment -punctuation" to StandardTokenType.STRING
            )
        )
        val line = LineMetadata(config)
        val comment = ScopeStack(null, "source.test").push("comment.block")
        assertEquals(StandardTokenType.STRING, line.resolve(comment).tokenType)
        assertEquals(StandardTokenType.COMMENT, line.resolve(comment.push("punctuation")).tokenType)
        assertEquals(StandardTokenType.STRING, line.resolve(comment).tokenType)
    }

    @Test
    fun `deep paths grow without recursion and share no attributes across roots`() {
        val line = LineMetadata(TokenMetadataConfig(7, mapOf("source.other" to 9)))
        var path = ScopeStack(null, "source.other").push("string")
        repeat(20_000) { path = path.push("inner") }
        assertEquals(0x0209, line.resolve(path).bits)
        assertEquals(7, line.resolve(ScopeStack(null, "source.test")).bits)
    }
}
