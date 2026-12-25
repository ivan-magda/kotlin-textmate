package dev.textmate.grammar

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class TokenMetadataConfigTest {

    @Test
    fun `copies maps and rejects out of range language IDs`() {
        val embedded = linkedMapOf("source.css" to 2)
        val tokenTypes = linkedMapOf("string.quoted" to StandardTokenType.STRING)
        val config = TokenMetadataConfig(
            initialLanguageId = 7,
            embeddedLanguages = embedded,
            tokenTypes = tokenTypes
        )

        embedded["source.css"] = 9
        tokenTypes["string.quoted"] = StandardTokenType.REGEX

        assertEquals(2, config.embeddedLanguages["source.css"])
        assertEquals(StandardTokenType.STRING, config.tokenTypes["string.quoted"])

        assertThrows(IllegalArgumentException::class.java) { TokenMetadataConfig(initialLanguageId = 256) }
        assertThrows(IllegalArgumentException::class.java) {
            TokenMetadataConfig(embeddedLanguages = mapOf("source.css" to -1))
        }
    }

    @Test
    fun `equality ignores embedded map order but respects token type override order`() {
        val first = TokenMetadataConfig(
            initialLanguageId = 3,
            embeddedLanguages = mapOf("source.css" to 2, "source.js" to 4),
            tokenTypes = mapOf("string" to StandardTokenType.STRING)
        )
        val same = TokenMetadataConfig(
            initialLanguageId = 3,
            embeddedLanguages = mapOf("source.js" to 4, "source.css" to 2),
            tokenTypes = mapOf("string" to StandardTokenType.STRING)
        )

        assertEquals(first, same)
        assertEquals(first.hashCode(), same.hashCode())
        val firstOrder = TokenMetadataConfig(
            initialLanguageId = 3,
            tokenTypes = linkedMapOf(
                "keyword" to StandardTokenType.REGEX,
                "string" to StandardTokenType.STRING
            )
        )
        val secondOrder = TokenMetadataConfig(
            initialLanguageId = 3,
            tokenTypes = linkedMapOf(
                "string" to StandardTokenType.STRING,
                "keyword" to StandardTokenType.REGEX
            )
        )
        assertNotEquals(firstOrder, secondOrder)
    }
}
