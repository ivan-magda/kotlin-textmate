package dev.textmate.grammar

import dev.textmate.grammar.raw.RawGrammar
import dev.textmate.grammar.raw.RawRule
import dev.textmate.grammar.tokenize.Deadline
import dev.textmate.grammar.tokenize.StateStackImpl
import dev.textmate.regex.IOnigLib
import dev.textmate.regex.JoniOnigLib
import dev.textmate.regex.OnigString
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.CancellationException
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TestTimeSource

class TimeLimitTest {

    private val simplePatterns = listOf(
        RawRule(match = "a", name = "first.test"),
        RawRule(match = "b", name = "second.test")
    )

    private fun grammar(patterns: List<RawRule> = simplePatterns): Grammar {
        val rawGrammar = RawGrammar(
            scopeName = "source.timelimit",
            patterns = patterns
        )
        return Grammar(
            rootScopeName = rawGrammar.scopeName,
            rawGrammar = rawGrammar,
            onigLib = JoniOnigLib()
        )
    }

    @Test
    fun `default time limit completes full text result`() {
        val tokenizer = grammar()

        val text = tokenizer.tokenizeLine("ab")
        assertFalse(text.stoppedEarly)
        assertEquals(listOf("first.test", "second.test"), text.tokens.map { it.scopes.last() })
        assertEquals(listOf(0, 1), text.tokens.map { it.startIndex })
    }

    @Test
    fun `finite limit that is not reached completes normally`() {
        val tokenizer = grammar()

        val text = tokenizer.tokenizeLine("ab", null, 10.seconds)
        assertFalse(text.stoppedEarly)
        assertEquals(2, text.tokens.size)
    }

    @Test
    fun `cold preparation and encoding do not consume the matching budget`() {
        val clock = TestTimeSource()
        val onig = object : IOnigLib by JoniOnigLib() {
            override fun createOnigString(str: String): OnigString {
                clock += 1.seconds
                return OnigString(str)
            }
        }
        val raw = RawGrammar(scopeName = "source.host", patterns = listOf(RawRule(include = "source.ext")))
        val tokenizer = Grammar(
            raw.scopeName,
            raw,
            onig,
            grammarLookup = {
                clock += 1.seconds
                RawGrammar(scopeName = it, patterns = simplePatterns)
            },
            injectionLookup = {
                clock += 1.seconds
                emptyList()
            }
        )

        val result = tokenizer.tokenizeLineWithDeadline("ab", null) {
            val start = clock.markNow()
            Deadline { start.elapsedNow() >= 1.seconds }
        }
        assertFalse(result.stoppedEarly)
        assertEquals(listOf("first.test", "second.test"), result.tokens.map { it.scopes.last() })
    }

    @Test
    fun `zero time limit stops immediately and still covers the line`() {
        val line = "ab"
        val tokenizer = grammar()

        val text = tokenizer.tokenizeLine(line, null, Duration.ZERO)
        assertTrue(text.stoppedEarly)
        assertEquals(1, text.tokens.size)
        val token = text.tokens.single()
        assertEquals(0, token.startIndex)
        assertTrue(token.endIndex >= line.length)
        assertEquals(listOf("source.timelimit"), token.scopes)
    }

    @Test
    fun `deadline between matches emits partial tokens and completes tail under cutoff scope`() {
        val line = "ab"
        val tokenizer = grammar()

        val deadline = ExpireAfterChecks(2)
        val text = tokenizer.tokenizeLineWithDeadline(line, null) { deadline }
        assertTrue(text.stoppedEarly)
        assertEquals(3, deadline.checks)
        assertEquals(listOf(0, 1), text.tokens.map { it.startIndex })
        assertEquals(listOf(1, 3), text.tokens.map { it.endIndex })
        assertEquals(
            listOf("first.test", "source.timelimit"),
            text.tokens.map { it.scopes.last() }
        )
    }

    @Test
    fun `stopped result returns rule stack at the cutoff`() {
        val tokenizer = grammar(
            patterns = listOf(
                RawRule(
                    begin = "/\\*",
                    end = "\\*/",
                    name = "comment.block.test"
                )
            )
        )

        val complete = tokenizer.tokenizeLine("/*x*/")
        assertFalse(complete.stoppedEarly)
        assertEquals(1, complete.ruleStack.depth)

        val stopped = tokenizer.tokenizeLineWithDeadline("/*x*/", null) { ExpireAfterChecks(2) }
        assertTrue(stopped.stoppedEarly)
        assertEquals(2, stopped.ruleStack.depth)
        assertTrue(stopped.ruleStack is StateStackImpl)
        assertEquals(2, stopped.tokens.size)
        assertTrue(stopped.tokens.all { it.scopes.contains("comment.block.test") })
        assertEquals(6, stopped.tokens.last().endIndex)
    }

    @Test
    fun `deadline propagates into capture retokenization`() {
        val tokenizer = grammar(
            patterns = listOf(
                RawRule(
                    match = "ab",
                    name = "capture.outer",
                    captures = mapOf(
                        "0" to RawRule(
                            patterns = listOf(
                                RawRule(match = "a", name = "capture.a"),
                                RawRule(match = "b", name = "capture.b")
                            )
                        )
                    )
                ),
                RawRule(match = "val", name = "keyword.test")
            )
        )

        val deadline = ExpireAfterChecks(2)
        val result = tokenizer.tokenizeLineWithDeadline("ab", null) { deadline }

        assertTrue(result.stoppedEarly)
        assertEquals(3, deadline.checks)
        assertTrue(result.tokens.isNotEmpty())
        val binary = tokenizer.tokenizeLine2WithDeadline("ab", null, TokenMetadataConfig(7)) {
            ExpireAfterChecks(2)
        }
        assertTrue(binary.stoppedEarly)
        assertArrayEquals(intArrayOf(0, 7), binary.tokens)
        assertEquals(result.ruleStack, binary.ruleStack)
        val next = tokenizer.tokenizeLine("val", binary.ruleStack)
        assertEquals(listOf("source.timelimit", "keyword.test"), next.tokens.single().scopes)
    }

    @Test
    fun `timeout in delimiter captures preserves the matched block transition`() {
        val captures = mapOf("0" to RawRule(patterns = listOf(RawRule(match = "tag"))))
        val tokenizer = grammar(
            listOf(
                RawRule(
                    begin = "<(\\w+)>",
                    end = "</\\1>",
                    contentName = "inside.test",
                    beginCaptures = captures,
                    endCaptures = captures
                )
            )
        )

        val opened = tokenizer.tokenizeLineWithDeadline("<tag>", null) { ExpireAfterChecks(2) }
        assertTrue(opened.stoppedEarly)
        val body = tokenizer.tokenizeLine("text", opened.ruleStack)
        assertEquals("inside.test", body.tokens.single().scopes.last())

        val closed = tokenizer.tokenizeLineWithDeadline("</tag>", body.ruleStack) { ExpireAfterChecks(2) }
        assertTrue(closed.stoppedEarly)
        assertEquals(1, closed.ruleStack.depth)
    }

    @Test
    fun `timeout in begin captures preserves the while pattern for the next line`() {
        val tokenizer = grammar(
            listOf(
                RawRule(
                    begin = "^(>) start",
                    whilePattern = "^\\1",
                    name = "quote.test",
                    beginCaptures = mapOf("0" to RawRule(patterns = listOf(RawRule(match = ">"))))
                )
            )
        )

        val first = tokenizer.tokenizeLineWithDeadline("> start", null) { ExpireAfterChecks(2) }
        assertTrue(first.stoppedEarly)
        val next = tokenizer.tokenizeLine("> text", first.ruleStack)
        assertEquals("quote.test", next.tokens.last().scopes.last())
    }

    @Test
    fun `zero time limit stops before while conditions can pop the incoming state`() {
        val tokenizer = grammar(
            patterns = listOf(
                RawRule(
                    begin = "^>",
                    whilePattern = "^>",
                    name = "quote.test"
                )
            )
        )
        val state = tokenizer.tokenizeLine("> a").ruleStack
        assertEquals(2, state.depth)

        val stopped = tokenizer.tokenizeLine("b", state, Duration.ZERO)

        assertTrue(stopped.stoppedEarly)
        assertEquals(2, stopped.ruleStack.depth)
        val binary = tokenizer.tokenizeLine2("b", state, timeLimit = Duration.ZERO)
        assertTrue(binary.stoppedEarly)
        assertEquals(stopped.ruleStack, binary.ruleStack)
    }

    @Test
    fun `a single backtracking search can exhaust the line budget`() {
        val tokenizer = grammar(listOf(RawRule(match = BACKTRACKING_PATTERN)))
        tokenizer.tokenizeLine("a")

        val result = tokenizer.tokenizeLine(SLOW_INPUT, null, 20.milliseconds)

        assertTrue(result.stoppedEarly)
        assertEquals(listOf("source.timelimit"), result.tokens.single().scopes)
        assertFalse(Thread.currentThread().isInterrupted)
    }

    @Test
    fun `many short attempts can expire the budget without a native timeout`() {
        val tokenizer = grammar(listOf(RawRule(match = "\\w+\\s*\\(")))
        tokenizer.tokenizeLine("a".repeat(300) + ";=(")

        // Joni can skip its periodic checks when a search tries many start positions.
        val result = tokenizer.tokenizeLine("a".repeat(2_500) + ";=(", null, 20.milliseconds)

        assertTrue(result.stoppedEarly)
        assertEquals(listOf("source.timelimit"), result.tokens.single().scopes)
    }

    @Test
    fun `a timed out injection discards a pending lower priority match`() {
        val raw = RawGrammar(
            scopeName = "source.timelimit",
            patterns = simplePatterns,
            injections = mapOf("L:source.timelimit" to RawRule(match = BACKTRACKING_PATTERN))
        )
        val tokenizer = Grammar(raw.scopeName, raw, JoniOnigLib())

        val result = tokenizer.tokenizeLine(SLOW_INPUT, null, 20.milliseconds)

        assertTrue(result.stoppedEarly)
        assertEquals(listOf("source.timelimit"), result.tokens.single().scopes)
    }

    @Test
    fun `a timed out while search preserves its frame`() {
        val tokenizer = grammar(listOf(RawRule(begin = ">", whilePattern = BACKTRACKING_PATTERN, name = "quote.test")))
        val state = tokenizer.tokenizeLine(">").ruleStack

        val result = tokenizer.tokenizeLine(SLOW_INPUT, state, 20.milliseconds)

        assertTrue(result.stoppedEarly)
        assertEquals(state, result.ruleStack)
        assertEquals("quote.test", result.tokens.single().scopes.last())
    }

    @Test
    fun `thread interruption cancels a timed search and preserves the interrupt flag`() {
        val tokenizer = grammar(listOf(RawRule(match = BACKTRACKING_PATTERN)))
        tokenizer.tokenizeLine("a")
        val thread = Thread.currentThread()
        try {
            thread.interrupt()
            assertThrows(CancellationException::class.java) {
                tokenizer.tokenizeLine(SLOW_INPUT, null, 10.seconds)
            }
            assertTrue(thread.isInterrupted)
        } finally {
            Thread.interrupted()
        }
    }

    private companion object {
        // Joni backtracks through the partitions of the run of 'a's before finding no match.
        const val BACKTRACKING_PATTERN = "(a+)+\$x"
        val SLOW_INPUT = "a".repeat(24) + "c"
    }

    @Test
    fun `negative time limit is rejected`() {
        val tokenizer = grammar()
        val negative = (-1).milliseconds

        assertThrows(IllegalArgumentException::class.java) {
            tokenizer.tokenizeLine("ab", null, negative)
        }
        assertThrows(IllegalArgumentException::class.java) {
            tokenizer.tokenizeLine2("ab", timeLimit = negative)
        }
    }

    private class ExpireAfterChecks(private val checksBeforeExpiry: Int) : Deadline {
        var checks: Int = 0
            private set

        override fun isExpired(): Boolean {
            checks++
            return checks > checksBeforeExpiry
        }
    }
}
