package dev.textmate.registry

import dev.textmate.grammar.Token
import dev.textmate.grammar.raw.RawGrammar
import dev.textmate.grammar.raw.RawRule
import dev.textmate.grammar.tokenize.StateStack
import dev.textmate.regex.IOnigLib
import dev.textmate.regex.JoniOnigLib
import dev.textmate.regex.OnigScanner
import org.junit.Assert.assertEquals
import org.junit.Test

class RecursiveIncludeTest {

    @Test
    fun `recursive includes keep both delimiters regardless of sibling order`() {
        val block = Token(0, 1, listOf("source.r", "meta.block.r"))
        val nested = Token(0, 1, listOf("source.r", "meta.block.r", "meta.paren.r"))
        for (include in listOf("source.r", "source.r#both", "\$self", "\$base")) {
            val children = listOf(RawRule(include = include))
            val parens = RawRule(begin = "\\(", end = "\\)", name = "meta.paren.r", patterns = children)
            val braces = RawRule(begin = "\\{", end = "\\}", name = "meta.block.r", patterns = children)
            for (order in listOf(listOf(parens, braces), listOf(braces, parens))) {
                val raw = RawGrammar(
                    scopeName = "source.r",
                    patterns = order,
                    repository = mapOf("both" to RawRule(patterns = order))
                )
                val registry = Registry(grammarSource = { scope -> raw.takeIf { it.scopeName == scope } })
                val grammar = requireNotNull(registry.loadGrammar("source.r"))
                repeat(2) { _ ->
                    var state: StateStack? = null
                    val results = listOf("{", "(", ")", "}").map { line ->
                        grammar.tokenizeLine(line, state).also { state = it.ruleStack }
                    }
                    assertEquals(include, listOf(block, nested, nested, block), results.flatMap { it.tokens })
                    assertEquals(include, listOf(2, 3, 2, 1), results.map { it.ruleStack.depth })
                }
            }
        }
    }

    @Test
    fun `cyclic repository includes still expand shared patterns in sibling branches`() {
        val shared = RawRule(include = "#shared")
        val raw = RawGrammar(
            scopeName = "source.test",
            patterns = listOf(RawRule(include = "#left"), RawRule(include = "#right")),
            repository = mapOf(
                "left" to RawRule(patterns = listOf(shared, RawRule(include = "#left"), RawRule(match = "a"))),
                "right" to RawRule(patterns = listOf(shared, RawRule(match = "b", name = "letter.b"))),
                "shared" to RawRule(patterns = listOf(RawRule(match = "s")))
            )
        )
        // The second copy of "s" is observable by a scanner even though the first wins a tie.
        val joni = JoniOnigLib()
        val lib = object : IOnigLib by joni {
            override fun createOnigScanner(patterns: List<String>): OnigScanner {
                assertEquals(listOf("s", "a", "s", "b"), patterns)
                return joni.createOnigScanner(patterns)
            }
        }
        val grammar = requireNotNull(Registry({ raw }, lib).loadGrammar(raw.scopeName))
        assertEquals(Token(0, 1, listOf("source.test", "letter.b")), grammar.tokenizeLine("b").tokens.single())
    }
}
