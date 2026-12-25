package dev.textmate.theme

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class FontStyleMaskTest {

    @Test
    fun `bit values match vscode-textmate`() {
        assertEquals(0, FontStyleMask.NONE.bits)
        assertEquals(1, FontStyleMask.ITALIC.bits)
        assertEquals(2, FontStyleMask.BOLD.bits)
        assertEquals(4, FontStyleMask.UNDERLINE.bits)
        assertEquals(8, FontStyleMask.STRIKETHROUGH.bits)
    }

    @Test
    fun `contains reports individual styles`() {
        val mask = FontStyleMask.fromSet(setOf(FontStyle.BOLD, FontStyle.UNDERLINE))

        assertTrue(mask.contains(FontStyle.BOLD))
        assertTrue(mask.contains(FontStyle.UNDERLINE))
        assertFalse(mask.contains(FontStyle.ITALIC))
        assertFalse(mask.contains(FontStyle.STRIKETHROUGH))
    }

    @Test
    fun `mask must fit in four bits`() {
        assertThrows(IllegalArgumentException::class.java) { FontStyleMask(0x10) }
    }

    @Test
    fun `conversion to and from sets preserves all styles`() {
        val styles = FontStyle.entries.toSet()
        val mask = FontStyleMask.fromSet(styles)

        assertEquals(0xF, mask.bits)
        assertEquals(styles, mask.toSet())
        assertEquals(emptySet<FontStyle>(), FontStyleMask.NONE.toSet())
    }
}
