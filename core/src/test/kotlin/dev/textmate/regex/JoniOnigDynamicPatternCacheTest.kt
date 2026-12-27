package dev.textmate.regex

import dev.textmate.grammar.Grammar
import dev.textmate.grammar.raw.RawGrammar
import dev.textmate.grammar.raw.RawRule
import org.junit.Assert.assertEquals
import org.junit.Test

class JoniOnigDynamicPatternCacheTest {

    @Test
    fun `does not retain dynamically resolved end patterns in caches`() {
        val lib = JoniOnigLib()
        val grammar = grammar(
            lib,
            RawRule(begin = "BEGIN_(\\w+)", end = "\\1", name = "block.test")
        )

        for (delimiter in listOf("EOF", "END", "DONE", "STOP")) {
            val opened = grammar.tokenizeLine("BEGIN_$delimiter", null)
            assertEquals("block.test", opened.tokens.last().scopes.last())

            val closed = grammar.tokenizeLine(delimiter, opened.ruleStack)
            assertEquals(1, closed.ruleStack.depth)
        }

        assertEquals(1, lib.cachedPatternCount)
        assertEquals(1, lib.currentThreadCacheSlotCount)
    }

    @Test
    fun `does not retain dynamically resolved while patterns in caches`() {
        val lib = JoniOnigLib()
        val grammar = grammar(
            lib,
            RawRule(begin = "^(>+) start", whilePattern = "^\\1", name = "quote.test")
        )

        for (marker in listOf(">", ">>", ">>>", ">>>>")) {
            val opened = grammar.tokenizeLine("$marker start", null)
            assertEquals("quote.test", opened.tokens.last().scopes.last())

            val continued = grammar.tokenizeLine("$marker text", opened.ruleStack)
            assertEquals("quote.test", continued.tokens.last().scopes.last())
        }

        assertEquals(1, lib.cachedPatternCount)
        assertEquals(1, lib.currentThreadCacheSlotCount)
    }

    private fun grammar(lib: JoniOnigLib, rule: RawRule): Grammar {
        val raw = RawGrammar(scopeName = "source.dynamic", patterns = listOf(rule))
        return Grammar(raw.scopeName, raw, lib)
    }
}
