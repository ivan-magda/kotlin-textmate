package dev.textmate.grammar

import dev.textmate.theme.FontStyleMask
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class EncodedTokenAttributesTest {

    @Test
    fun `empty attributes decode to defaults`() {
        val attrs = EncodedTokenAttributes.EMPTY
        assertEquals(0, attrs.languageId)
        assertEquals(StandardTokenType.OTHER, attrs.tokenType)
        assertFalse(attrs.containsBalancedBrackets)
        assertEquals(FontStyleMask.NONE, attrs.fontStyle)
        assertEquals(0, attrs.foreground)
        assertEquals(0, attrs.background)
    }

    @Test
    fun `each field occupies its upstream bit range`() {
        assertEquals(0x00000001, EncodedTokenAttributes.EMPTY.with(languageId = 1).bits)
        assertEquals(0x00000100, EncodedTokenAttributes.EMPTY.with(tokenType = StandardTokenType.COMMENT).bits)
        assertEquals(0x00000400, EncodedTokenAttributes.EMPTY.with(containsBalancedBrackets = true).bits)
        assertEquals(0x00001000, EncodedTokenAttributes.EMPTY.with(fontStyle = FontStyleMask.BOLD).bits)
        assertEquals(0x00008000, EncodedTokenAttributes.EMPTY.with(foreground = 1).bits)
        assertEquals(0x01000000, EncodedTokenAttributes.EMPTY.with(background = 1).bits)
    }

    @Test
    fun `all fields round trip at maximum values`() {
        val attrs = EncodedTokenAttributes.EMPTY.with(
            languageId = 0xFF,
            tokenType = StandardTokenType.REGEX,
            containsBalancedBrackets = true,
            fontStyle = FontStyleMask(0xF),
            foreground = 0x1FF,
            background = 0xFF
        )

        assertEquals(-1, attrs.bits)
        assertEquals(0xFF, attrs.languageId)
        assertEquals(StandardTokenType.REGEX, attrs.tokenType)
        assertTrue(attrs.containsBalancedBrackets)
        assertEquals(FontStyleMask(0xF), attrs.fontStyle)
        assertEquals(0x1FF, attrs.foreground)
        assertEquals(0xFF, attrs.background)
    }

    @Test
    fun `null fields are preserved and explicit zero clears them`() {
        val initial = EncodedTokenAttributes.EMPTY.with(
            languageId = 7,
            tokenType = StandardTokenType.STRING,
            containsBalancedBrackets = true,
            fontStyle = FontStyleMask.BOLD,
            foreground = 12,
            background = 13
        )

        val unchanged = initial.with(tokenType = StandardTokenType.COMMENT)
        assertEquals(7, unchanged.languageId)
        assertEquals(StandardTokenType.COMMENT, unchanged.tokenType)
        assertTrue(unchanged.containsBalancedBrackets)
        assertEquals(FontStyleMask.BOLD, unchanged.fontStyle)
        assertEquals(12, unchanged.foreground)
        assertEquals(13, unchanged.background)

        val cleared = initial.with(
            languageId = 0,
            tokenType = StandardTokenType.OTHER,
            containsBalancedBrackets = false,
            fontStyle = FontStyleMask.NONE,
            foreground = 0,
            background = 0
        )
        assertEquals(EncodedTokenAttributes.EMPTY, cleared)
    }

    @Test
    fun `out of range fields are rejected`() {
        assertThrows(IllegalArgumentException::class.java) { EncodedTokenAttributes.EMPTY.with(languageId = -1) }
        assertThrows(IllegalArgumentException::class.java) { EncodedTokenAttributes.EMPTY.with(languageId = 256) }
        assertThrows(IllegalArgumentException::class.java) { EncodedTokenAttributes.EMPTY.with(foreground = -1) }
        assertThrows(IllegalArgumentException::class.java) { EncodedTokenAttributes.EMPTY.with(foreground = 512) }
        assertThrows(IllegalArgumentException::class.java) { EncodedTokenAttributes.EMPTY.with(background = -1) }
        assertThrows(IllegalArgumentException::class.java) { EncodedTokenAttributes.EMPTY.with(background = 256) }
    }
}
