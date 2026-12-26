package dev.textmate.grammar

import dev.textmate.grammar.raw.GrammarReader
import dev.textmate.grammar.raw.RawGrammar
import dev.textmate.grammar.raw.RawRule
import dev.textmate.grammar.tokenize.StateStack
import dev.textmate.grammar.tokenize.StateStackImpl
import dev.textmate.regex.JoniOnigLib
import dev.textmate.registry.Registry
import dev.textmate.runConcurrently
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GrammarConcurrencyTest {

    private val scopeToResource = mapOf(
        "source.json" to "grammars/JSON.tmLanguage.json",
        "text.html.markdown" to "grammars/markdown.tmLanguage.json"
    )

    private fun loadRaw(resourcePath: String): RawGrammar {
        val stream = javaClass.classLoader.getResourceAsStream(resourcePath)
            ?: error("Resource not found: $resourcePath")
        return stream.use { GrammarReader.readGrammar(it) }
    }

    private fun markdownGrammar(): Grammar {
        val registry = Registry(
            grammarSource = { scope -> scopeToResource[scope]?.let(::loadRaw) },
            onigLib = JoniOnigLib()
        )
        return requireNotNull(registry.loadGrammar("text.html.markdown"))
    }

    private fun jsonGrammar(): Grammar {
        val raw = loadRaw("grammars/JSON.tmLanguage.json")
        return Grammar(raw.scopeName, raw, JoniOnigLib())
    }

    private fun tokenizeDocument(grammar: Grammar, lines: List<String>): List<List<Token>> {
        var state: StateStack? = null
        return lines.map { line ->
            val result = grammar.tokenizeLine(line, state)
            state = result.ruleStack
            result.tokens
        }
    }

    private fun stackPositions(stack: StateStack): List<Pair<Int, Int>> {
        val result = mutableListOf<Pair<Int, Int>>()
        var current = stack as? StateStackImpl
        while (current != null) {
            result.add(current.getEnterPos() to current.getAnchorPos())
            current = current.parent
        }
        return result
    }

    @Test
    fun `shared grammar tokenizes concurrently from cold state`() {
        val lines = listOf(
            "# Heading",
            "Text with **bold** and *italic* and `code`.",
            "[link](https://example.com)",
            "```json",
            "{\"key\": true, \"value\": 42}",
            "```",
            "~~~kotlin",
            "fun main() { println(\"hi\") }",
            "~~~",
            "> quote line",
            "- item one",
            "1. ordered"
        )
        val expectedGrammar = markdownGrammar()
        val expectedTokens = tokenizeDocument(expectedGrammar, lines)

        val sharedGrammar = markdownGrammar()
        val results = runConcurrently(threads = 8) {
            tokenizeDocument(sharedGrammar, lines)
        }

        results.forEach { actual ->
            assertEquals(expectedTokens, actual)
        }
    }

    @Test
    fun `same prevState can be reused concurrently without mutation`() {
        val sharedGrammar = jsonGrammar()
        val first = sharedGrammar.tokenizeLine("{")
        val state = first.ruleStack
        val stateBefore = state.clone()
        val positionsBefore = stackPositions(state)

        val expectedGrammar = jsonGrammar()
        val expectedState = expectedGrammar.tokenizeLine("{").ruleStack
        val nextLine = "\"key\": true"
        val expectedTokens = expectedGrammar.tokenizeLine(nextLine, expectedState).tokens

        val sequential = sharedGrammar.tokenizeLine(nextLine, state)
        assertEquals(expectedTokens, sequential.tokens)

        val results = runConcurrently(threads = 8) {
            repeat(20) {
                val result = sharedGrammar.tokenizeLine(nextLine, state)
                assertEquals(expectedTokens, result.tokens)
            }
            true
        }

        assertTrue(results.all { it })
        assertEquals(stateBefore, state)
        assertEquals(positionsBefore, stackPositions(state))
    }

    @Test
    fun `concurrent backreference rules do not clobber each other`() {
        val raw = RawGrammar(
            scopeName = "source.backref",
            patterns = listOf(
                RawRule(
                    begin = "<(\\w+)>",
                    end = "</\\1>",
                    name = "meta.tag.test"
                )
            )
        )
        val grammar = Grammar(raw.scopeName, raw, JoniOnigLib())
        val tags = listOf("div", "span", "section", "article")
        val linesByThread = tags.map { tag -> listOf("<$tag>", "body", "</$tag>", "outside") }

        val expected = linesByThread.map { lines ->
            tokenizeDocument(grammar, lines).map { tokens -> tokens.map { it.scopes } }
        }

        val results = runConcurrently(threads = 8) { index ->
            val lines = linesByThread[index % tags.size]
            repeat(25) {
                val actual = tokenizeDocument(grammar, lines)
                    .map { tokens -> tokens.map { it.scopes } }
                assertEquals(expected[index % tags.size], actual)
            }
            true
        }

        assertTrue(results.all { it })
    }

    @Test
    fun `concurrent first tokenization collects injections once`() {
        val hostRaw = RawGrammar(
            scopeName = "source.host",
            patterns = listOf(
                RawRule(begin = "//", end = "$", name = "comment.line.host")
            )
        )
        val injectorRaw = RawGrammar(
            scopeName = "text.injector",
            injectionSelector = "comment",
            patterns = listOf(
                RawRule(match = "TODO", name = "keyword.todo.injected")
            )
        )

        fun hostGrammar(): Grammar = Grammar(
            rootScopeName = hostRaw.scopeName,
            rawGrammar = hostRaw,
            onigLib = JoniOnigLib(),
            injectionLookup = { listOf(injectorRaw) }
        )

        val line = "// TODO fix"
        val expectedTokens = hostGrammar().tokenizeLine(line).tokens
        assertTrue(expectedTokens.any { token -> "keyword.todo.injected" in token.scopes })

        val sharedGrammar = hostGrammar()
        val results = runConcurrently(threads = 8) {
            val tokens = sharedGrammar.tokenizeLine(line).tokens
            assertTrue(tokens.any { token -> "keyword.todo.injected" in token.scopes })
            assertFalse(sharedGrammar.getInjections().isEmpty())
            tokens
        }

        results.forEach { tokens -> assertEquals(expectedTokens, tokens) }
    }

    @Test
    fun `deeply nested input survives resetForLine without stack overflow`() {
        val grammar = jsonGrammar()
        val state = grammar.tokenizeLine("[".repeat(5_000)).ruleStack
        val result = grammar.tokenizeLine("1", state)

        assertTrue(result.tokens.isNotEmpty())
    }

    @Test
    fun `failed preparation rolls back compiler state before retry`() {
        var lookupAttempts = 0
        val raw = RawGrammar(
            scopeName = "source.a",
            patterns = listOf(
                RawRule(patterns = listOf(RawRule(include = "source.b"))),
                RawRule(match = "a", name = "token.a")
            )
        )
        val grammar = Grammar(
            rootScopeName = raw.scopeName,
            rawGrammar = raw,
            onigLib = JoniOnigLib(),
            grammarLookup = { scope ->
                if (scope == "source.b") {
                    lookupAttempts++
                    if (lookupAttempts == 1) {
                        error("simulated interrupted include load")
                    }
                    RawGrammar(
                        scopeName = "source.b",
                        patterns = listOf(RawRule(match = "b", name = "token.b"))
                    )
                } else {
                    null
                }
            }
        )

        var failed = false
        try {
            grammar.tokenizeLine("ab")
        } catch (_: IllegalStateException) {
            failed = true
        }
        assertTrue("first preparation should fail", failed)

        val result = grammar.tokenizeLine("ab")

        assertTrue(result.tokens.any { "token.a" in it.scopes })
        assertTrue(result.tokens.any { "token.b" in it.scopes })
    }
}
