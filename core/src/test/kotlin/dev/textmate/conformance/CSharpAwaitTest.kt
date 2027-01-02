package dev.textmate.conformance

import dev.textmate.grammar.Grammar
import dev.textmate.grammar.Token
import dev.textmate.grammar.raw.RawGrammar
import dev.textmate.grammar.raw.RawRule
import dev.textmate.regex.CaptureIndex
import dev.textmate.regex.JoniOnigLib
import dev.textmate.regex.MatchResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

// VS Code 2b340e8, csharp.tmLanguage.json, await-statement and await-expression.
// Ranges checked with vscode-textmate 9.3.2 and vscode-oniguruma 2.0.1.
class CSharpAwaitTest {
    private val lib = JoniOnigLib()

    @Test
    fun `rejected member leaves a later await visible with both captures`() {
        val scanner = lib.createOnigScanner(listOf(AWAIT))
        val line = lib.createOnigString("obj. await(); await Work();")
        val keyword = CaptureIndex(14, 19, 5)
        val expected = MatchResult(0, listOf(keyword, keyword))
        for (start in listOf(0, 5, 14)) {
            assertEquals(expected, scanner.findNextMatchSync(line, start))
        }
        assertNull(scanner.findNextMatchSync(line, 15))
        assertEquals(expected, scanner.findNextMatchSync(line, 5))

        for (input in listOf("obj.await", "obj.\tawait", "obj.\u00A0await", "awaiting", "preawait")) {
            assertNull(input, scanner.findNextMatchSync(lib.createOnigString(input), 0))
        }
        val emoji = lib.createOnigString("🎉. await(); await")
        assertEquals(13, scanner.findNextMatchSync(emoji, 4)?.captureIndices?.get(1)?.start)
        // The raw pattern accepts @await. Other C# rules handle escaped identifiers.
        val escaped = lib.createOnigString("obj.@await")
        assertEquals(5, scanner.findNextMatchSync(escaped, 0)?.captureIndices?.first()?.start)
    }

    @Test
    fun `skipping a member does not change the search start of another rule`() {
        val scanner = lib.createOnigScanner(listOf(AWAIT, """\G\("""))
        val line = lib.createOnigString("obj. await(); await Work();")
        assertEquals(0, scanner.findNextMatchSync(line, 5)?.index)
        assertEquals(1, scanner.findNextMatchSync(line, 10)?.index)
    }

    @Test
    fun `statement begin capture and expression match both highlight await`() {
        val statement = RawRule(
            begin = AWAIT,
            beginCaptures = mapOf("1" to RawRule(name = SCOPE)),
            end = """(?<=})|(?=;|})"""
        )
        val expression = RawRule(match = AWAIT, name = SCOPE)
        val scopes = listOf("source.cs", SCOPE)

        fun assertAwait(rule: RawRule, line: String, expected: Token) {
            val raw = RawGrammar("source.cs", patterns = listOf(rule))
            val grammar = Grammar(raw.scopeName, raw, lib)
            val result = grammar.tokenizeLine(line)
            assertEquals(line, expected, result.tokens.singleOrNull { it.scopes == scopes })
            assertEquals(line, 1, result.ruleStack.depth)
        }

        assertAwait(statement, "class C { async Task M() { await Work(); } }", Token(27, 32, scopes))
        assertAwait(expression, "var result = await Work();", Token(13, 18, scopes))
    }

    private companion object {
        const val AWAIT = """(?<!\.\s*)\b(await)\b"""
        const val SCOPE = "keyword.operator.expression.await.cs"
    }
}
