package dev.textmate.conformance

import dev.textmate.grammar.Grammar
import dev.textmate.grammar.Token
import dev.textmate.regex.JoniOnigLib
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

// Reference ranges from vscode-textmate 9.3.2 and vscode-oniguruma 2.0.1 with the bundled rule.
// The candidate is for tests only. Its Unicode gaps and long failed searches still block #9.
class MarkdownStrikethroughTest {
    private val raw = ConformanceTestSupport.loadRawGrammar("grammars/markdown.tmLanguage.json")
    private val lib = JoniOnigLib()
    private val paragraph = listOf("text.html.markdown", "meta.paragraph.markdown")
    private val strike = paragraph + "markup.strikethrough.markdown"
    private val punctuation = strike + "punctuation.definition.strikethrough.markdown"

    private fun candidateGrammar(): Grammar {
        val repository = requireNotNull(raw.repository)
        val rule = repository.getValue("strikethrough").copy(match = CANDIDATE)
        val modified = raw.copy(repository = repository + ("strikethrough" to rule))
        return Grammar(raw.scopeName, modified, lib)
    }

    @Test
    fun `candidate preserves punctuation body and the next paragraph line`() {
        val grammar = candidateGrammar()
        val result = grammar.tokenizeLine("~~text~~")
        assertEquals(
            listOf(Token(0, 2, punctuation), Token(2, 6, strike), Token(6, 8, punctuation)),
            result.tokens
        )
        assertEquals(listOf(Token(0, 6, paragraph)), grammar.tokenizeLine("after", result.ruleStack).tokens)
    }

    @Test
    fun `candidate keeps the reference capture boundaries in UTF-16`() {
        val scanner = lib.createOnigScanner(listOf(CANDIDATE))
        fun captures(line: String, start: Int = 0) =
            scanner.findNextMatchSync(lib.createOnigString(line), start)?.captureIndices?.map { it.start to it.end }

        assertEquals(listOf(0 to 8, 0 to 2, 2 to 6, 6 to 8), captures("~~text~~"))
        assertEquals(listOf(0 to 6, 0 to 2, 2 to 4, 4 to 6), captures("~~🎉~~"))
        assertEquals(listOf(2 to 11, 2 to 5, 5 to 8, 8 to 11), captures("a ~~~abc~~~ inline"))
        assertEquals(listOf(10 to 15, 10 to 12, 12 to 13, 13 to 15), captures("~~a~~ and ~~b~~", 5))
        assertEquals(listOf(0 to 8, 0 to 2, 2 to 6, 6 to 8), captures("~~foo_~~!"))
        for (line in listOf("\\~~text~~", "abc~~_~~x", "~~foo_~~bar", "~~foo_~~ё", "ж~~_x~~", "~~unfinished")) {
            assertNull(line, captures(line))
        }
    }

    @Test
    fun `candidate allows emphasis within a strike and leaves fenced code alone`() {
        val grammar = candidateGrammar()
        val nested = grammar.tokenizeLine("~~*bold*~~")
        val emphasizedText = nested.tokens.singleOrNull { it.startIndex == 3 }
        assertEquals(Token(3, 7, strike + "markup.italic.markdown"), emphasizedText)

        val open = grammar.tokenizeLine("```")
        val code = grammar.tokenizeLine("~~text~~", open.ruleStack)
        assertEquals(
            listOf(Token(0, 9, listOf("text.html.markdown", "markup.fenced_code.block.markdown"))),
            code.tokens
        )
        val close = grammar.tokenizeLine("```", code.ruleStack)
        assertEquals(listOf(Token(0, 6, paragraph)), grammar.tokenizeLine("after", close.ruleStack).tokens)
    }

    private companion object {
        const val CANDIDATE =
            """(?<!\\)(~{2,})(?!(?<=(?u:\w)~~)_)((?:[^~]|(?!(?<![~\\])\1(?!~))~)*+)(?!(?<=_)\1(?u:\w))(\1)"""
    }
}
