package dev.textmate.conformance

import dev.textmate.grammar.Token
import dev.textmate.grammar.raw.RawGrammar
import dev.textmate.grammar.raw.RawRule
import dev.textmate.regex.JoniOnigLib
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class UsingDeclarationTest {
    // The semicolon and end-of-line alternatives of VS Code's var-expr rule.
    // Joni skips the entire end rule if it rejects the lookbehind. See docs/UPSTREAM.md.
    private val end = """(?=;)|(?<!^using|[^\._$[:alnum:]]using)(?=\s*$)"""

    @Test
    fun `using and await using close before the semicolon and leave const in a fresh declaration`() {
        val declaration = RawRule(
            name = "meta.var.expr.js",
            begin = """(?:(?:await\s+)?using|const)\b""",
            beginCaptures = mapOf("0" to RawRule(name = "storage.type.js")),
            end = end
        )
        val terminator = RawRule(match = ";", name = "punctuation.terminator.statement.js")
        val grammar = ConformanceTestSupport.createGrammar(
            RawGrammar(scopeName = "source.js", patterns = listOf(declaration, terminator))
        )
        val keyword = listOf("source.js", "meta.var.expr.js", "storage.type.js")
        val punctuation = listOf("source.js", "punctuation.terminator.statement.js")
        for (prefix in listOf("using", "await using")) {
            val line = "$prefix x = foo();"
            val first = grammar.tokenizeLine(line)
            val next = grammar.tokenizeLine("const y = 1;", first.ruleStack)

            assertEquals(line, Token(0, prefix.length, keyword), first.tokens.first())
            assertEquals(line, Token(line.lastIndex, line.length, punctuation), first.tokens.last())
            assertEquals(line, 1, first.ruleStack.depth)
            assertEquals(line, Token(0, 5, keyword), next.tokens.first())
            assertEquals(line, 1, next.ruleStack.depth)
        }
    }

    @Test
    fun `end of line after using stays protected except in a property name`() {
        val lib = JoniOnigLib()
        val scanner = lib.createOnigScanner(listOf(end))
        fun atEnd(line: String) = scanner.findNextMatchSync(lib.createOnigString(line), line.length)

        assertNull(atEnd("using"))
        assertNull(atEnd("await\tusing"))
        assertNotNull(atEnd("obj.using"))
    }
}
