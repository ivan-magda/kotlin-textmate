package dev.textmate.regex

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class OnigStringTest {

    @Test
    fun `ascii offsets are identity`() {
        val string = OnigString("abc")

        assertEquals(3, string.length)
        assertEquals(3, string.utf8Bytes.size)
        for (offset in 0..string.length) {
            assertEquals(offset, string.charToByteOffset(offset))
            assertEquals(offset, string.byteToCharOffset(offset))
        }
    }

    @Test
    fun `multi byte offsets map every character boundary`() {
        val string = OnigString("a\u00e9\u4e2dz") // a, é (2 bytes), 中 (3 bytes), z
        val charOffsets = intArrayOf(0, 1, 2, 3, 4)
        val byteOffsets = intArrayOf(0, 1, 3, 6, 7)

        assertEquals(7, string.utf8Bytes.size)
        for (i in charOffsets.indices) {
            assertEquals(byteOffsets[i], string.charToByteOffset(charOffsets[i]))
            assertEquals(charOffsets[i], string.byteToCharOffset(byteOffsets[i]))
        }

        assertEquals(1, string.byteToCharOffset(2))
        assertEquals(2, string.byteToCharOffset(4))
        assertEquals(2, string.byteToCharOffset(5))
    }

    @Test
    fun `surrogate pairs map char and byte boundaries`() {
        val string = OnigString("a\uD83D\uDE00\u4e2db") // a, 😀 (4 bytes), 中 (3 bytes), b
        val charOffsets = intArrayOf(0, 1, 3, 4, 5)
        val byteOffsets = intArrayOf(0, 1, 5, 8, 9)

        assertEquals(5, string.length)
        assertEquals(9, string.utf8Bytes.size)
        for (i in charOffsets.indices) {
            assertEquals(byteOffsets[i], string.charToByteOffset(charOffsets[i]))
            assertEquals(charOffsets[i], string.byteToCharOffset(byteOffsets[i]))
        }

        for (byteOffset in 2..4) {
            assertEquals(1, string.byteToCharOffset(byteOffset))
        }
    }

    @Test
    fun `multiple surrogate pairs map offsets`() {
        val string = OnigString("\uD83D\uDE00\uD83D\uDE03\uD83D\uDE04")
        val charOffsets = intArrayOf(0, 2, 4, 6)
        val byteOffsets = intArrayOf(0, 4, 8, 12)

        assertEquals(6, string.length)
        assertEquals(12, string.utf8Bytes.size)
        for (i in charOffsets.indices) {
            assertEquals(byteOffsets[i], string.charToByteOffset(charOffsets[i]))
            assertEquals(charOffsets[i], string.byteToCharOffset(byteOffsets[i]))
        }
    }

    @Test
    fun `offset lookups clamp out of range positions`() {
        val string = OnigString("a\u00e9\u4e2d")

        assertEquals(0, string.charToByteOffset(-1))
        assertEquals(6, string.charToByteOffset(string.length))
        assertEquals(6, string.charToByteOffset(string.length + 10))
        assertEquals(0, string.byteToCharOffset(-1))
        assertEquals(3, string.byteToCharOffset(string.utf8Bytes.size))
        assertEquals(3, string.byteToCharOffset(string.utf8Bytes.size + 10))
    }

    @Test
    fun `empty string maps offsets to zero`() {
        val string = OnigString("")

        assertEquals(0, string.length)
        assertEquals(0, string.utf8Bytes.size)
        assertEquals(0, string.charToByteOffset(0))
        assertEquals(0, string.byteToCharOffset(0))
        assertEquals(0, string.charToByteOffset(-1))
        assertEquals(0, string.byteToCharOffset(-1))
    }

    @Test
    fun `ids are stable and unique per instance`() {
        val first = OnigString("same")
        val second = OnigString("same")

        assertEquals(first.id, first.id)
        assertNotEquals(first.id, second.id)
    }
}
