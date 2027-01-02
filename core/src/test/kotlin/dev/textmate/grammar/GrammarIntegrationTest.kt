package dev.textmate.grammar

import dev.textmate.grammar.raw.GrammarReader
import dev.textmate.grammar.raw.RawGrammar
import dev.textmate.grammar.raw.RawRule
import dev.textmate.grammar.tokenize.StateStack
import dev.textmate.regex.JoniOnigLib
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * End-to-end integration tests verifying the tokenizer produces correct output
 * on realistic multi-token, multi-line code samples across all 3 test grammars.
 */
class GrammarIntegrationTest {

    private fun loadGrammar(resourcePath: String): Grammar {
        val rawGrammar = javaClass.classLoader.getResourceAsStream(resourcePath)
            ?.use { stream -> GrammarReader.readGrammar(stream) }
            ?: throw IllegalArgumentException("Resource not found: $resourcePath")
        return Grammar(rawGrammar.scopeName, rawGrammar, JoniOnigLib())
    }

    private fun printTokens(line: String, tokens: List<Token>) {
        println("Line: \"$line\"")
        for (token in tokens) {
            val end = token.endIndex.coerceAtMost(line.length)
            val text = line.substring(token.startIndex.coerceAtMost(line.length), end)
            println("  [${token.startIndex}..${token.endIndex}) \"$text\" → ${token.scopes.joinToString(", ")}")
        }
    }

    private fun assertTokensCoverLine(line: String, tokens: List<Token>) {
        assertTrue("Should have at least one token", tokens.isNotEmpty())
        assertEquals("First token should start at 0", 0, tokens.first().startIndex)
        for (i in 1 until tokens.size) {
            assertEquals(
                "Token $i should start where token ${i - 1} ends",
                tokens[i - 1].endIndex,
                tokens[i].startIndex
            )
        }
        assertTrue(
            "Last token should end at or past line length (got ${tokens.last().endIndex}, line length ${line.length})",
            tokens.last().endIndex >= line.length
        )
    }

    private fun tokenizeLines(grammar: Grammar, vararg lines: String): List<Pair<String, TokenizeLineResult>> {
        val results = mutableListOf<Pair<String, TokenizeLineResult>>()
        var state: StateStack? = null
        for (line in lines) {
            val result = grammar.tokenizeLine(line, state)
            results.add(line to result)
            state = result.ruleStack
        }
        return results
    }

    private fun anchoredGrammar(): Grammar {
        val block = RawRule(
            begin = "START\\n?",
            end = "END",
            name = "meta.block",
            patterns = listOf(
                RawRule(match = "\\Gfoo", name = "keyword.anchored"),
                RawRule(begin = "<", end = ">", name = "meta.inner")
            )
        )
        val raw = RawGrammar(scopeName = "source.test", patterns = listOf(block))
        return Grammar(raw.scopeName, raw, JoniOnigLib())
    }

    @Test
    fun `line states differ when only one begin match consumes the newline`() {
        val grammar = anchoredGrammar()
        val withNewline = grammar.tokenizeLine("START").ruleStack
        val withSpace = grammar.tokenizeLine("START ").ruleStack

        assertEquals("keyword.anchored", grammar.tokenizeLine("foo", withNewline).tokens.single().scopes.last())
        assertEquals("meta.block", grammar.tokenizeLine("foo", withSpace).tokens.single().scopes.last())
        assertNotEquals(withNewline, withSpace)
    }

    @Test
    fun `nested states retain the parent newline distinction until the outer block closes`() {
        val grammar = anchoredGrammar()
        val withNewline = tokenizeLines(grammar, "START", "<", ">", "foo", "END")
        val withSpace = tokenizeLines(grammar, "START ", "<", ">", "foo", "END")

        assertEquals("meta.inner", withNewline[1].second.tokens.single().scopes.last())
        assertEquals(withNewline[1].second.tokens, withSpace[1].second.tokens)
        assertNotEquals(withNewline[1].second.ruleStack, withSpace[1].second.ruleStack)
        assertEquals("keyword.anchored", withNewline[3].second.tokens.single().scopes.last())
        assertEquals("meta.block", withSpace[3].second.tokens.single().scopes.last())
        val left = withNewline.last().second.ruleStack
        val right = withSpace.last().second.ruleStack
        assertEquals(left, right)
        assertEquals(left.hashCode(), right.hashCode())
    }

    private fun capturedScopesGrammar(): Grammar {
        val block = RawRule(
            begin = "(.+)\\|(.+)",
            end = ">",
            name = "$1",
            contentName = "$2",
            patterns = listOf(RawRule(begin = "(.+)<", end = "!", name = "$1"))
        )
        val raw = RawGrammar(scopeName = "source.test", patterns = listOf(block))
        return Grammar(raw.scopeName, raw, JoniOnigLib())
    }

    @Test
    fun `equal content scopes can give the closing delimiter different name scopes`() {
        val grammar = capturedScopesGrammar()
        val left = grammar.tokenizeLine("meta.a|meta.b meta.c").ruleStack
        val right = grammar.tokenizeLine("meta.a meta.b|meta.c").ruleStack

        assertEquals(grammar.tokenizeLine("body", left).tokens, grammar.tokenizeLine("body", right).tokens)
        assertEquals(Token(0, 1, listOf("source.test", "meta.a")), grammar.tokenizeLine(">", left).tokens.single())
        assertEquals(
            Token(0, 1, listOf("source.test", "meta.a", "meta.b")),
            grammar.tokenizeLine(">", right).tokens.single()
        )
        assertNotEquals(left, right)
    }

    @Test
    fun `identical child scopes do not hide a change to a parent's name or content scopes`() {
        val grammar = capturedScopesGrammar()
        fun nested(outer: String, inner: String) = tokenizeLines(grammar, outer, inner).last().second.ruleStack

        val original = nested("meta.a|meta.b meta.c", "meta.child<")
        val changedName = nested("meta.a meta.b|meta.c", "meta.child<")
        val changedContent = nested("meta.a|meta.b", "meta.c meta.child<")
        val rebuilt = nested("meta.a|meta.b meta.c", "meta.child<")
        assertEquals(original, rebuilt)
        assertEquals(original.hashCode(), rebuilt.hashCode())

        val before = grammar.tokenizeLine("!x>", original).tokens
        val afterName = grammar.tokenizeLine("!x>", changedName).tokens
        val afterContent = grammar.tokenizeLine("!x>", changedContent).tokens
        assertEquals(before.first(), afterName.first())
        assertEquals(before.first(), afterContent.first())
        assertEquals(Token(1, 2, listOf("source.test", "meta.a", "meta.b", "meta.c")), before[1])
        assertEquals(Token(1, 2, listOf("source.test", "meta.a", "meta.b")), afterContent[1])
        assertEquals(Token(2, 3, listOf("source.test", "meta.a")), before.last())
        assertEquals(Token(2, 3, listOf("source.test", "meta.a", "meta.b")), afterName.last())
        assertNotEquals(original, changedContent)
        assertNotEquals(original, changedName)
    }

    // --- JSON integration tests ---

    @Test
    fun `JSON single-line object with mixed value types`() {
        val grammar = loadGrammar("grammars/JSON.tmLanguage.json")
        val line = """{"name": "test", "count": 42, "active": true}"""
        val result = grammar.tokenizeLine(line)
        val tokens = result.tokens

        printTokens(line, tokens)
        assertTokensCoverLine(line, tokens)

        assertTrue(
            "Should have property-name scope",
            tokens.any { it.scopes.contains("support.type.property-name.json") }
        )
        assertTrue(
            "Should have string scope",
            tokens.any { it.scopes.contains("string.quoted.double.json") }
        )
        assertTrue(
            "Should have numeric scope",
            tokens.any { it.scopes.contains("constant.numeric.json") }
        )
        assertTrue(
            "Should have boolean scope",
            tokens.any { it.scopes.contains("constant.language.json") }
        )
        assertTrue(
            "Should have dictionary begin",
            tokens.any { it.scopes.contains("punctuation.definition.dictionary.begin.json") }
        )
        assertTrue(
            "Should have dictionary end",
            tokens.any { it.scopes.contains("punctuation.definition.dictionary.end.json") }
        )
        assertTrue(
            "Should have key-value separator",
            tokens.any { it.scopes.contains("punctuation.separator.dictionary.key-value.json") }
        )
        assertTrue(
            "Should have pair separator",
            tokens.any { it.scopes.contains("punctuation.separator.dictionary.pair.json") }
        )
    }

    @Test
    fun `JSON multiline nested object`() {
        val grammar = loadGrammar("grammars/JSON.tmLanguage.json")
        val results = tokenizeLines(
            grammar,
            "{",
            """  "person": {""",
            """    "age": 30""",
            "  }",
            "}"
        )

        for ((line, result) in results) {
            printTokens(line, result.tokens)
            assertTokensCoverLine(line, result.tokens)
        }

        // Line 3: nested value has numeric scope and property-name scope
        val line3Tokens = results[2].second.tokens
        assertTrue(
            "Nested value should have numeric scope",
            line3Tokens.any { it.scopes.contains("constant.numeric.json") }
        )
        assertTrue(
            "Nested key should have property-name scope",
            line3Tokens.any { it.scopes.contains("support.type.property-name.json") }
        )

        // Line 5: final } has dictionary end punctuation
        val line5Tokens = results[4].second.tokens
        assertTrue(
            "Final brace should have dictionary end scope",
            line5Tokens.any { it.scopes.contains("punctuation.definition.dictionary.end.json") }
        )
    }

    // --- Kotlin integration tests ---

    @Test
    fun `Kotlin multiline function with string interpolation`() {
        val grammar = loadGrammar("grammars/kotlin.tmLanguage.json")
        val results = tokenizeLines(
            grammar,
            "fun main() {",
            "    val message = \"Hello, \${name}!\"",
            "    println(message)",
            "}"
        )

        for ((line, result) in results) {
            printTokens(line, result.tokens)
            assertTokensCoverLine(line, result.tokens)
        }

        // L1: fun keyword and function name
        val l1 = results[0].second.tokens
        assertTrue(
            "L1 should have fun keyword",
            l1.any { it.scopes.contains("keyword.hard.fun.kotlin") }
        )
        assertTrue(
            "L1 should have function name",
            l1.any { it.scopes.contains("entity.name.function.declaration.kotlin") }
        )

        // L2: val keyword, string, template expression
        val l2 = results[1].second.tokens
        assertTrue(
            "L2 should have val keyword",
            l2.any { it.scopes.contains("keyword.hard.kotlin") }
        )
        assertTrue(
            "L2 should have string scope",
            l2.any { it.scopes.contains("string.quoted.double.kotlin") }
        )
        assertTrue(
            "L2 should have template expression",
            l2.any { it.scopes.contains("meta.template.expression.kotlin") }
        )

        // L3: function call
        val l3 = results[2].second.tokens
        assertTrue(
            "L3 should have function call scope",
            l3.any { it.scopes.contains("entity.name.function.call.kotlin") }
        )

        // L4: all tokens have source.kotlin
        val l4 = results[3].second.tokens
        assertTrue(
            "L4 all tokens should have source.kotlin",
            l4.all { it.scopes.contains("source.kotlin") }
        )
    }

    @Test
    fun `Kotlin simple dollar interpolation`() {
        val grammar = loadGrammar("grammars/kotlin.tmLanguage.json")
        val line = "val greeting = \"Hello, \$name!\""
        val result = grammar.tokenizeLine(line)

        printTokens(line, result.tokens)
        assertTokensCoverLine(line, result.tokens)

        assertTrue(
            "Should have variable string-escape scope for \$name",
            result.tokens.any { it.scopes.contains("variable.string-escape.kotlin") }
        )
    }

    // --- Markdown integration tests ---

    @Test
    fun `Markdown safe patterns across multiple block types`() {
        val grammar = loadGrammar("grammars/markdown.tmLanguage.json")
        val results = tokenizeLines(
            grammar,
            "---",
            "```",
            "val x = 1",
            "```",
            "",
            "    indented code",
            "    more code"
        )

        for ((line, result) in results) {
            printTokens(line, result.tokens)
            assertTokensCoverLine(line, result.tokens)
        }

        // L1: separator
        assertTrue(
            "L1 should have separator scope",
            results[0].second.tokens.any { it.scopes.contains("meta.separator.markdown") }
        )

        // L2: fenced code begin
        val l2 = results[1].second.tokens
        assertTrue(
            "L2 should have fenced_code scope",
            l2.any { it.scopes.contains("markup.fenced_code.block.markdown") }
        )
        assertTrue(
            "L2 should have punctuation scope",
            l2.any { it.scopes.contains("punctuation.definition.markdown") }
        )

        // L3: inside fenced code
        assertTrue(
            "L3 should still have fenced_code scope",
            results[2].second.tokens.any { it.scopes.contains("markup.fenced_code.block.markdown") }
        )

        // L4: closing fence
        assertTrue(
            "L4 should have fenced_code scope",
            results[3].second.tokens.any { it.scopes.contains("markup.fenced_code.block.markdown") }
        )

        // L5: empty line after close — NOT fenced_code
        assertFalse(
            "L5 should NOT have fenced_code scope",
            results[4].second.tokens.any { it.scopes.contains("markup.fenced_code.block.markdown") }
        )

        // L6-L7: raw block
        assertTrue(
            "L6 should have raw block scope",
            results[5].second.tokens.any { it.scopes.contains("markup.raw.block.markdown") }
        )
        assertTrue(
            "L7 should have raw block scope",
            results[6].second.tokens.any { it.scopes.contains("markup.raw.block.markdown") }
        )
    }

    @Test
    fun `Markdown state isolation between blocks`() {
        val grammar = loadGrammar("grammars/markdown.tmLanguage.json")
        val results = tokenizeLines(
            grammar,
            "```",
            "code inside",
            "```",
            "---",
            "    raw block",
            "    more raw"
        )

        for ((line, result) in results) {
            printTokens(line, result.tokens)
            assertTokensCoverLine(line, result.tokens)
        }

        // Fenced block lines
        assertTrue(
            "L1 should have fenced_code scope",
            results[0].second.tokens.any { it.scopes.contains("markup.fenced_code.block.markdown") }
        )
        assertTrue(
            "L2 should have fenced_code scope",
            results[1].second.tokens.any { it.scopes.contains("markup.fenced_code.block.markdown") }
        )
        assertTrue(
            "L3 should have fenced_code scope",
            results[2].second.tokens.any { it.scopes.contains("markup.fenced_code.block.markdown") }
        )

        // Separator: no fenced scope leak
        val l4 = results[3].second.tokens
        assertTrue(
            "L4 should have separator scope",
            l4.any { it.scopes.contains("meta.separator.markdown") }
        )
        assertFalse(
            "L4 should NOT have fenced_code scope",
            l4.any { it.scopes.contains("markup.fenced_code.block.markdown") }
        )

        // Raw block: no fenced scope leak
        val l5 = results[4].second.tokens
        assertTrue(
            "L5 should have raw block scope",
            l5.any { it.scopes.contains("markup.raw.block.markdown") }
        )
        assertFalse(
            "L5 should NOT have fenced_code scope",
            l5.any { it.scopes.contains("markup.fenced_code.block.markdown") }
        )

        val l6 = results[5].second.tokens
        assertTrue(
            "L6 should have raw block scope",
            l6.any { it.scopes.contains("markup.raw.block.markdown") }
        )
        assertFalse(
            "L6 should NOT have fenced_code scope",
            l6.any { it.scopes.contains("markup.fenced_code.block.markdown") }
        )
    }

    @Test
    fun `Markdown inline patterns with graceful degradation`() {
        // Joni doesn't support backreferences inside lookbehinds (strikethrough pattern).
        // Graceful degradation in JoniOnigLib replaces unsupported patterns with a
        // never-matching sentinel, so tokenization succeeds without crash.
        val grammar = loadGrammar("grammars/markdown.tmLanguage.json")

        val r1 = grammar.tokenizeLine("# Title")
        val r2 = grammar.tokenizeLine("Some **bold** and `inline code`", r1.ruleStack)

        printTokens("# Title", r1.tokens)
        printTokens("Some **bold** and `inline code`", r2.tokens)

        // Heading should get markup.heading scope
        assertTrue(
            "Heading should have markup.heading scope",
            r1.tokens.any { it.scopes.any { s -> s.startsWith("markup.heading") } }
        )

        // Bold should get markup.bold scope
        assertTrue(
            "Bold should have markup.bold scope",
            r2.tokens.any { it.scopes.any { s -> s.startsWith("markup.bold") } }
        )

        // Inline code should get markup.inline.raw scope
        assertTrue(
            "Inline code should have markup.inline.raw scope",
            r2.tokens.any { it.scopes.any { s -> s.startsWith("markup.inline.raw") } }
        )
    }

    @Test
    fun `Markdown headings and inline formatting`() {
        val grammar = loadGrammar("grammars/markdown.tmLanguage.json")
        val results = tokenizeLines(
            grammar,
            "# Hello World",
            "",
            "Some **bold** and *italic* text.",
            "",
            "> Blockquote text",
            "",
            "- List item"
        )

        for ((line, result) in results) {
            printTokens(line, result.tokens)
            assertTokensCoverLine(line, result.tokens)
        }

        // Heading
        assertTrue(
            "Should have heading scope",
            results[0].second.tokens.any { it.scopes.any { s -> s.startsWith("markup.heading") } }
        )

        // Bold
        assertTrue(
            "Should have bold scope",
            results[2].second.tokens.any { it.scopes.any { s -> s.startsWith("markup.bold") } }
        )

        // Italic
        assertTrue(
            "Should have italic scope",
            results[2].second.tokens.any { it.scopes.any { s -> s.startsWith("markup.italic") } }
        )

        // Blockquote
        assertTrue(
            "Should have quote scope",
            results[4].second.tokens.any { it.scopes.any { s -> s.startsWith("markup.quote") } }
        )

        // List item
        assertTrue(
            "Should have list scope",
            results[6].second.tokens.any { it.scopes.any { s -> s.startsWith("markup.list") } }
        )
    }
}
