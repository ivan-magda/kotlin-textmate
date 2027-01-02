package dev.textmate.registry

import dev.textmate.grammar.Grammar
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
        val grammar = loadGrammar(raw) { patterns ->
            assertEquals(listOf("s", "a", "s", "b"), patterns)
        }
        assertEquals(Token(0, 1, listOf("source.test", "letter.b")), grammar.tokenizeLine("b").tokens.single())
    }

    @Test
    fun `overlapping include cycles expand each recursive rule once in first match order`() {
        val indices = 0..11
        fun include(index: Int) = RawRule(include = "source.test#r$index")

        // Enter the chain from both ends. Walking every simple path emits 1,442 patterns.
        val repository = indices.associate { index ->
            val match = RawRule(match = "x$index!", name = "keyword.r$index")
            val neighbors = listOf(index + 1, index - 1, index - 2).filter { it in indices }
            "r$index" to RawRule(patterns = listOf(match) + neighbors.map(::include))
        }
        val raw = RawGrammar(
            scopeName = "source.test",
            patterns = listOf(include(indices.first), include(indices.last)),
            repository = repository
        )
        val grammar = loadGrammar(raw) { patterns ->
            assertEquals(indices.count(), patterns.size)
            assertEquals(indices.map { "x$it!" }, patterns)
        }
        assertEquals(Token(0, 4, listOf("source.test", "keyword.r11")), grammar.tokenizeLine("x11!").tokens.single())
    }

    @Test
    fun `nested scanners expand their own cycles and keep matches after a back edge`() {
        val a = RawRule(include = "source.test#a")
        val b = RawRule(include = "source.test#b")
        val raw = RawGrammar(
            scopeName = "source.test",
            patterns = listOf(
                RawRule(begin = "<", end = ">", patterns = listOf(a, b)),
                RawRule(begin = ":", whilePattern = "x", patterns = listOf(b, a))
            ),
            repository = mapOf(
                "a" to RawRule(patterns = listOf(b, RawRule(match = "a", name = "letter.a"))),
                "b" to RawRule(patterns = listOf(a, RawRule(match = "b", name = "letter.b")))
            )
        )
        val scanners = mutableListOf<List<String>>()
        val grammar = loadGrammar(raw) { scanners.add(it) }
        val tokens = grammar.tokenizeLine("<b>:a").tokens
        assertEquals("letter.b", tokens.single { it.startIndex == 1 }.scopes.last())
        assertEquals("letter.a", tokens.single { it.startIndex == 4 }.scopes.last())
        assertEquals(listOf(listOf("<", ":"), listOf(">", "b", "a"), listOf("a", "b")), scanners)
    }

    @Test
    fun `paths back to a named begin rule share its opening pattern`() {
        fun include(name: String) = RawRule(include = "source.test#$name")

        val paths = listOf(include("left"), include("right"))
        val repository = mapOf(
            "block" to RawRule(begin = "<", end = ">", patterns = paths),
            "left" to RawRule(patterns = listOf(include("nested"))),
            "right" to RawRule(patterns = listOf(include("nested"))),
            // An empty group contributes no pattern that could make this path independent.
            "nested" to RawRule(patterns = listOf(include("block"), include("empty"))),
            "empty" to RawRule(patterns = emptyList())
        )
        // Enter from either side. The recursive reference can be inside the block
        // or inside the include-only rules that lead to it.
        for (root in listOf(paths, listOf(include("block")))) {
            val raw = RawGrammar(scopeName = "source.test", patterns = root, repository = repository)
            val scanners = mutableListOf<List<String>>()
            val grammar = loadGrammar(raw) { scanners.add(it) }
            val open = grammar.tokenizeLine("<<")
            assertEquals(3, open.ruleStack.depth)
            assertEquals(1, grammar.tokenizeLine(">>", open.ruleStack).ruleStack.depth)
            assertEquals(listOf(listOf("<"), listOf(">", "<")), scanners)
        }
    }

    @Test
    fun `an ordinary child keeps a shared block independent of its recursive include`() {
        val block = RawRule(include = "source.test#block")
        val shared = RawRule(include = "#shared")
        val raw = RawGrammar(
            scopeName = "source.test",
            patterns = listOf(shared, shared),
            repository = mapOf(
                "shared" to RawRule(patterns = listOf(block)),
                "block" to RawRule(begin = "<", end = ">", patterns = listOf(block, RawRule(match = "x")))
            )
        )
        // The block already had a usable child before its self-reference was resolved.
        val grammar = loadGrammar(raw) { patterns -> assertEquals(listOf("<", "<"), patterns) }
        grammar.tokenizeLine("plain")
    }

    private fun loadGrammar(raw: RawGrammar, onScanner: (List<String>) -> Unit): Grammar {
        val joni = JoniOnigLib()
        val lib = object : IOnigLib by joni {
            override fun createOnigScanner(patterns: List<String>): OnigScanner {
                onScanner(patterns)
                return joni.createOnigScanner(patterns)
            }
        }
        val registry = Registry({ scope -> raw.takeIf { it.scopeName == scope } }, lib)
        return requireNotNull(registry.loadGrammar(raw.scopeName))
    }
}
