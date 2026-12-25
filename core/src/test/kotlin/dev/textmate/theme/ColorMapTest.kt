package dev.textmate.theme

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test

class ColorMapTest {

    @Test
    fun `null color maps to reserved id zero`() {
        assertEquals(0, ColorMap().getId(null))
    }

    @Test
    fun `allocates ids from one and normalizes colors to uppercase`() {
        val map = ColorMap()

        assertEquals(1, map.getId("#ff0000"))
        assertEquals(1, map.getId("#FF0000"))
        assertEquals(2, map.getId("#00ff00"))

        assertEquals("#FF0000", map.getColor(1))
        assertEquals("#00FF00", map.getColor(2))
        assertNull(map.getColor(0))
        assertNull(map.getColor(3))
        assertEquals(listOf("", "#FF0000", "#00FF00"), map.getColorMap())
    }

    @Test
    fun `frozen map reuses ids and rejects missing colors`() {
        val map = ColorMap(listOf("", "#FF0000"))

        assertEquals(1, map.getId("#ff0000"))
        assertThrows(IllegalArgumentException::class.java) {
            map.getId("#00FF00")
        }
    }

    @Test
    fun `color map snapshot is a copy`() {
        val map = ColorMap()
        map.getId("#AABBCC")
        val snapshot = map.getColorMap()
        map.getId("#DDEEFF")

        assertEquals(listOf("", "#AABBCC"), snapshot)
        assertEquals(listOf("", "#AABBCC", "#DDEEFF"), map.getColorMap())
    }
}
