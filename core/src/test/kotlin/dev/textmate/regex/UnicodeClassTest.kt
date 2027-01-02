package dev.textmate.regex

import org.junit.Assert.assertEquals
import org.junit.Test

class UnicodeClassTest {
    private val lib = JoniOnigLib()

    @Test
    fun `ASCII classes and explicit Unicode properties keep UTF-16 offsets`() {
        checkMatch("""\w+""", "!a_9", 1, "a_9")
        checkMatch("""\d+""", "!19", 1, "19")
        checkMatch("""\s+""", "!\r\n\t ", 1, "\r\n\t ")
        checkMatch("""\W+""", "a!", 1, "!")
        checkMatch("""\D+""", "1!", 1, "!")
        checkMatch("""\S+""", " !", 1, "!")
        checkMatch("""\p{L}+""", "🎉東京", 2, "東京")
        checkMatch("""\p{Nd}+""", "a١٢", 1, "١٢")
        checkMatch("""\p{Zs}+""", "a\u00A0", 1, "\u00A0")
    }

    @Test
    fun `word boundaries use Unicode even with ASCII shorthand`() {
        checkMatch("""\bA\b""", "!A!", 1, "A")
        checkMatch("""\bA\B""", "Aé9", 0, "A")
        checkMatch("""\bAé9\b""", "Aé9", 0, "Aé9")
        checkMatch("""\w+""", "🎉Aé9", 2, "A")
    }

    @Test
    fun `characterize ASCII shorthands and Unicode exceptions in Joni`() {
        // #83. vscode-oniguruma 2.0.1 matches each prefix and only the final ! for the negations.
        checkMatch("""\w+""", "привет!", 0, null)
        checkMatch("""\d+""", "١٢!", 0, null)
        checkMatch("""\s+""", "\u00A0!", 0, null)
        checkMatch("""\W+""", "привет!", 0, "привет!")
        checkMatch("""\D+""", "١٢!", 0, "١٢!")
        checkMatch("""\S+""", "\u00A0!", 0, "\u00A0!")

        // The reference also stops before both join controls and U+1C89. JCodings Word includes all three.
        for (character in listOf('\u200C', '\u200D', '\u1C89')) {
            val word = "a${character}b"
            checkMatch("""\w+""", word, 0, "a")
            checkMatch("""\p{Word}+""", word, 0, word)
        }
    }

    private fun checkMatch(pattern: String, input: String, expectedStart: Int, expected: String?) {
        val result = lib.createOnigScanner(listOf(pattern)).findNextMatchSync(lib.createOnigString(input), 0)
        val actual = result?.captureIndices?.first()
        val codePoints = input.codePoints().toArray().joinToString(" ") { "U+%04X".format(it) }
        val message = "$pattern on '$input' ($codePoints)"
        val expectedCapture = expected?.let { CaptureIndex(expectedStart, expectedStart + it.length, it.length) }
        assertEquals(message, expectedCapture, actual)
        assertEquals(message, expected, actual?.let { input.substring(it.start, it.end) })
    }
}
