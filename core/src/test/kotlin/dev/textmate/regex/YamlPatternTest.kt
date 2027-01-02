package dev.textmate.regex

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

// Portable spellings of YAML rules from #77. Expected offsets use the original
// expressions in vscode-oniguruma 2.0.1. The library does not rewrite grammars.
class YamlPatternTest {
    private val lib = JoniOnigLib()

    @Test
    fun `line breaks exclude the literal characters in the code point list`() {
        val pattern = """[\x{85}\x{2028}\x{2029}\r\n]++"""
        val scanner = lib.createOnigScanner(listOf(pattern))
        val line = lib.createOnigString("x85 2029\u0085\u2028\u2029\r\n")
        assertEquals(CaptureIndex(8, 13, 5), scanner.findNextMatchSync(line, 0)?.captureIndices?.single())
    }

    @Test
    fun `plain key starts allow F and x but exclude the three listed code points`() {
        val pattern = """\G[\x{85}[^-?:,\[\]{}#&*!|>'"%@` \p{Cntrl}\p{Surrogate}\x{FEFF}\x{FFFE}\x{FFFF}]]"""
        val scanner = lib.createOnigScanner(listOf(pattern))
        val line = lib.createOnigString("Foo x сервис 👋\uFEFF\uFFFE\uFFFF")
        fun matchAt(offset: Int) = scanner.findNextMatchSync(line, offset)?.captureIndices?.single()

        assertEquals(CaptureIndex(0, 1, 1), matchAt(0))
        assertEquals(CaptureIndex(4, 5, 1), matchAt(4))
        assertEquals(CaptureIndex(6, 7, 1), matchAt(6))
        assertEquals(CaptureIndex(13, 15, 2), matchAt(13))
        // Retry from an earlier offset on the same input. \G must follow the new start offset.
        assertEquals(CaptureIndex(4, 5, 1), matchAt(4))
        for (offset in 15..17) assertNull(matchAt(offset))
    }

    @Test
    fun `descending repeats keep their input even if the next atom needs it`() {
        // Oniguruma a{2,0}a consumes up to two letters without backtracking.
        val scanner = lib.createOnigScanner(listOf("""(?>a{0,2})a"""))
        assertNull(scanner.findNextMatchSync(lib.createOnigString("aa"), 0))
        val match = scanner.findNextMatchSync(lib.createOnigString("aaa"), 0)
        assertEquals(CaptureIndex(0, 3, 3), match?.captureIndices?.single())

        // The legacy front matter while condition uses a descending space repeat.
        val condition = lib.createOnigScanner(listOf("""^(?!(?> {0,3})-{3,}[ \t]*+$|[ \t]*+\.{3}$)"""))
        assertNull(condition.findNextMatchSync(lib.createOnigString("   ---\n"), 0))
        val keep = condition.findNextMatchSync(lib.createOnigString("    ---\n"), 0)
        assertEquals(CaptureIndex(0, 0, 0), keep?.captureIndices?.single())
    }
}
