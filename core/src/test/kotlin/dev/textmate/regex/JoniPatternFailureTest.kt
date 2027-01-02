package dev.textmate.regex

import dev.textmate.grammar.Grammar
import dev.textmate.grammar.raw.RawGrammar
import dev.textmate.grammar.raw.RawRule
import org.junit.Assert.assertEquals
import org.junit.Test

class JoniPatternFailureTest {
    @Test
    fun `replacing one rejected pattern preserves the next rule but changes diagnostics`() {
        for (invalid in listOf("(", "[")) {
            val lib = JoniOnigLib()
            val raw = RawGrammar(
                scopeName = "source.test",
                patterns = listOf(RawRule(match = invalid), RawRule(match = "ok", name = "keyword.test"))
            )
            repeat(2) {
                val result = Grammar(raw.scopeName, raw, lib).tokenizeLine("ok")
                assertEquals("keyword.test", result.tokens.single().scopes.last())
            }
            assertEquals(1, lib.sentinelPatternCount)
            assertEquals(setOf(invalid), lib.failedPatterns)
        }
    }

    @Test
    fun `reports each rejected anchor variant without changing earlier snapshots`() {
        val lib = JoniOnigLib()
        val invalid = RawRule(match = "\\A\\G(")
        // The zero-width begin enables \G without advancing past the start of the line.
        val block = RawRule(begin = "(?=ok)", end = ">", patterns = listOf(invalid))
        val raw = RawGrammar(scopeName = "source.test", patterns = listOf(invalid, block))
        val grammar = Grammar(raw.scopeName, raw, lib)

        val first = grammar.tokenizeLine("ok>")
        val snapshot = lib.failedPatterns
        grammar.tokenizeLine("ok>", first.ruleStack)

        val disabled = "\\\uFFFF"
        assertEquals(setOf("\\A$disabled(", "\\A\\G(", "$disabled$disabled("), snapshot)
        assertEquals(snapshot + "$disabled\\G(", lib.failedPatterns)
    }

    @Test
    fun `rejected end and while expressions containing document text stay private`() {
        val lib = JoniOnigLib()
        val raw = RawGrammar(
            scopeName = "source.test",
            patterns = listOf(
                RawRule(begin = "BEGIN_(\\w+)", end = "(\\1"),
                RawRule(begin = "WHILE_(\\w+)", whilePattern = "(\\1")
            )
        )
        val grammar = Grammar(raw.scopeName, raw, lib)

        val block = grammar.tokenizeLine("BEGIN_secret")
        assertEquals(2, grammar.tokenizeLine("secret", block.ruleStack).ruleStack.depth)
        val loop = grammar.tokenizeLine("WHILE_secret")
        assertEquals(1, grammar.tokenizeLine("secret", loop.ruleStack).ruleStack.depth)

        assertEquals(2, lib.cachedPatternCount)
        assertEquals(emptySet<String>(), lib.failedPatterns)
    }
}
