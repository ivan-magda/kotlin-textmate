package dev.textmate.compose

import androidx.compose.ui.text.font.FontWeight
import dev.textmate.grammar.Grammar
import dev.textmate.grammar.TokenizeLineResult
import dev.textmate.grammar.raw.RawGrammar
import dev.textmate.grammar.raw.RawRule
import dev.textmate.grammar.tokenize.StateStack
import dev.textmate.grammar.tokenize.StateStackImpl
import dev.textmate.regex.JoniOnigLib
import dev.textmate.theme.ThemeReader
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test
import kotlin.time.Duration

class CodeHighlighterTest {

    private val raw = RawGrammar(
        scopeName = "source.test",
        patterns = listOf(
            RawRule(match = "b", name = "keyword"),
            RawRule(begin = "<\\n", whilePattern = "^b", name = "string")
        )
    )
    private val grammar = Grammar(raw.scopeName, raw, JoniOnigLib())
    private val theme = ThemeReader.readTheme(
        """{"tokenColors":[{"scope":"keyword","settings":{"fontStyle":"bold"}}]}""".byteInputStream()
    )

    @Test
    fun `highlight preserves source text and UTF-16 offsets across line endings`() {
        val highlighter = CodeHighlighter(grammar, theme)
        val examples = listOf(
            "" to emptyList(),
            "a\nb" to listOf(2 to 3),
            "a\r\n🎉b" to listOf(5 to 6),
            "a\rb\r" to listOf(2 to 3),
            "a\r\n\r\n🎉b" to listOf(7 to 8),
            "\uFEFFb\r\nb\rb\nb\r\n" to listOf(1 to 2, 4 to 5, 6 to 7, 8 to 9)
        )
        for ((input, expected) in examples) {
            val result = highlighter.highlight(input)
            val bold = result.spanStyles.filter { it.item.fontWeight == FontWeight.Bold }
            assertEquals(expected, bold.map { it.start to it.end })
            assertEquals(input, result.text)
        }
    }

    @Test
    fun `CRLF advances a multiline scope once and separators stay unstyled`() {
        // An extra blank line would end the while rule and make the first b bold.
        val input = "<\r\nb\r\n\r\nb"
        val result = CodeHighlighter(grammar, theme).highlight(input)
        assertEquals(input, result.text)
        assertEquals(listOf(0 to 1, 3 to 4, 8 to 9), result.spanStyles.map { it.start to it.end })
        assertEquals(listOf(null, null, FontWeight.Bold), result.spanStyles.map { it.item.fontWeight })
    }

    @Test
    fun `highlight keeps all text when tokenization stops early`() {
        val input = "b\r\n🎉b\rb"
        val result = CodeHighlighter(grammar, theme, Duration.ZERO).highlight(input)
        assertEquals(input, result.text)
        assertEquals(listOf(null, null, null), result.spanStyles.map { it.item.fontWeight })
    }

    @Test
    fun `stopped early keeps incoming state for next line`() {
        val incoming: StateStack = StateStackImpl.NULL
        val cutoff: StateStack = StateStackImpl.NULL.push(
            ruleId = dev.textmate.grammar.rule.RuleId(1),
            enterPos = 0,
            anchorPos = 0,
            beginRuleCapturedEOL = false,
            endRule = null,
            nameScopesList = null,
            contentNameScopesList = null
        )
        val stopped = TokenizeLineResult(tokens = emptyList(), ruleStack = cutoff, stoppedEarly = true)

        assertSame(incoming, nextPrevState(incoming, stopped))
    }

    @Test
    fun `empty incoming state stays null when stopped early`() {
        val cutoff: StateStack = StateStackImpl.NULL.push(
            ruleId = dev.textmate.grammar.rule.RuleId(1),
            enterPos = 0,
            anchorPos = 0,
            beginRuleCapturedEOL = false,
            endRule = null,
            nameScopesList = null,
            contentNameScopesList = null
        )
        val stopped = TokenizeLineResult(tokens = emptyList(), ruleStack = cutoff, stoppedEarly = true)

        assertSame(null, nextPrevState(null, stopped))
    }

    @Test
    fun `completed tokenization uses result state for next line`() {
        val incoming: StateStack = StateStackImpl.NULL
        val outgoing: StateStack = StateStackImpl.NULL.push(
            ruleId = dev.textmate.grammar.rule.RuleId(1),
            enterPos = 0,
            anchorPos = 0,
            beginRuleCapturedEOL = false,
            endRule = null,
            nameScopesList = null,
            contentNameScopesList = null
        )
        val completed = TokenizeLineResult(tokens = emptyList(), ruleStack = outgoing, stoppedEarly = false)

        assertSame(outgoing, nextPrevState(incoming, completed))
    }
}
