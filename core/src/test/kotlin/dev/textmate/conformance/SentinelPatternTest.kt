package dev.textmate.conformance

import dev.textmate.grammar.Grammar
import dev.textmate.grammar.tokenize.StateStack
import dev.textmate.regex.JoniOnigLib
import org.junit.Assert.assertEquals
import org.junit.Test

class SentinelPatternTest {

    @Test
    fun `JSON grammar has no sentinel patterns`() {
        assertFailedPatterns("grammars/JSON.tmLanguage.json", emptySet())
    }

    @Test
    fun `Kotlin grammar has no sentinel patterns`() {
        assertFailedPatterns("grammars/kotlin.tmLanguage.json", emptySet())
    }

    @Test
    fun `JavaScript grammar has no sentinel patterns`() {
        assertFailedPatterns("grammars/JavaScript.tmLanguage.json", emptySet())
    }

    @Test
    fun `only Markdown strikethrough falls back`() {
        val strikethrough = """(?<!\\)(~{2,})(?!(?<=\w~~)_)((?:[^~]|(?!(?<![~\\])\1(?!~))~)*+)(\1)(?!(?<=_\1)\w)"""
        assertFailedPatterns("grammars/markdown.tmLanguage.json", setOf(strikethrough))
    }

    private fun assertFailedPatterns(resourcePath: String, expected: Set<String>) {
        val onigLib = JoniOnigLib()
        val raw = ConformanceTestSupport.loadRawGrammar(resourcePath)
        val grammar = Grammar(raw.scopeName, raw, onigLib)
        // Lazy compilation only covers the rules reached by these lines.
        val lines = listOf(
            "# heading",
            "some **bold** and ~~strike~~ text",
            "{ \"key\": true }",
            "fun main() { val x = 1 }"
        )
        var state: StateStack? = null
        for (line in lines) {
            state = grammar.tokenizeLine(line, state).ruleStack
        }
        val actual = onigLib.failedPatterns
        assertEquals("$resourcePath added ${actual - expected}, removed ${expected - actual}", expected, actual)
    }
}
