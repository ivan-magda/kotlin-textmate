package dev.textmate.compose

import dev.textmate.grammar.TokenizeLineResult
import dev.textmate.grammar.tokenize.StateStack
import dev.textmate.grammar.tokenize.StateStackImpl
import org.junit.Assert.assertSame
import org.junit.Test

class CodeHighlighterTest {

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
