package dev.textmate.grammar.tokenize

import dev.textmate.grammar.EncodedTokenAttributes
import dev.textmate.grammar.rule.MatchRule
import dev.textmate.grammar.rule.RuleId
import dev.textmate.grammar.rule.TestRuleFactoryHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class StateStackTest {

    private val rootScopes = AttributedScopeStack.createRoot("source.test", EncodedTokenAttributes.EMPTY)

    private fun makeStack(
        ruleId: RuleId = RuleId(1),
        endRule: String? = null,
        parent: StateStackImpl? = StateStackImpl.NULL,
        enterPos: Int = -1,
        anchorPos: Int = -1
    ): StateStackImpl {
        return parent!!.push(ruleId, enterPos, anchorPos, false, endRule, rootScopes, rootScopes)
    }

    // --- Depth ---

    @Test
    fun `NULL has depth 1`() {
        assertEquals(1, StateStackImpl.NULL.depth)
    }

    @Test
    fun `push increases depth`() {
        val one = makeStack()
        assertEquals(2, one.depth)
        val two = makeStack(parent = one)
        assertEquals(3, two.depth)
    }

    // --- INITIAL ---

    @Test
    fun `INITIAL is NULL`() {
        assertSame(StateStackImpl.NULL, INITIAL)
    }

    // --- Push / Pop ---

    @Test
    fun `pop returns parent`() {
        val child = makeStack()
        assertSame(StateStackImpl.NULL, child.pop())
    }

    @Test
    fun `pop on NULL returns null`() {
        assertNull(StateStackImpl.NULL.pop())
    }

    @Test
    fun `safePop on NULL returns self`() {
        assertSame(StateStackImpl.NULL, StateStackImpl.NULL.safePop())
    }

    @Test
    fun `safePop on child returns parent`() {
        val child = makeStack()
        assertSame(StateStackImpl.NULL, child.safePop())
    }

    // --- beginRuleCapturedEOL ---

    @Test
    fun `beginRuleCapturedEOL is stored and retrievable`() {
        val stack = StateStackImpl.NULL.push(RuleId(1), -1, -1, true, null, null, null)
        assertTrue(stack.beginRuleCapturedEOL)

        val stack2 = StateStackImpl.NULL.push(RuleId(1), -1, -1, false, null, null, null)
        assertFalse(stack2.beginRuleCapturedEOL)
    }

    // --- Equality ---

    @Test
    fun `structural equality same ruleId and endRule chain`() {
        val a = makeStack(ruleId = RuleId(5), endRule = "end")
        val b = makeStack(ruleId = RuleId(5), endRule = "end")
        assertEquals(a, b)
    }

    @Test
    fun `different ruleId not equal`() {
        val a = makeStack(ruleId = RuleId(5))
        val b = makeStack(ruleId = RuleId(6))
        assertNotEquals(a, b)
    }

    @Test
    fun `different endRule not equal`() {
        val a = makeStack(ruleId = RuleId(5), endRule = "end1")
        val b = makeStack(ruleId = RuleId(5), endRule = "end2")
        assertNotEquals(a, b)
    }

    @Test
    fun `enterPos and anchorPos NOT part of equality`() {
        val a = StateStackImpl.NULL.push(RuleId(5), 10, 20, false, null, rootScopes, rootScopes)
        val b = StateStackImpl.NULL.push(RuleId(5), 30, 40, false, null, rootScopes, rootScopes)
        assertEquals(a, b)
    }

    @Test
    fun `contentNameScopesList IS part of equality`() {
        val scopesA = AttributedScopeStack.createRoot("source.a", EncodedTokenAttributes.EMPTY)
        val scopesB = AttributedScopeStack.createRoot("source.b", EncodedTokenAttributes.EMPTY)

        val a = StateStackImpl.NULL.push(RuleId(5), -1, -1, false, null, rootScopes, scopesA)
        val b = StateStackImpl.NULL.push(RuleId(5), -1, -1, false, null, rootScopes, scopesB)
        assertNotEquals(a, b)
    }

    @Test
    fun `deep chain equality`() {
        val a = makeStack(ruleId = RuleId(1)).let { makeStack(ruleId = RuleId(2), parent = it) }
        val b = makeStack(ruleId = RuleId(1)).let { makeStack(ruleId = RuleId(2), parent = it) }
        assertEquals(a, b)
    }

    // --- Reset ---

    @Test
    fun `resetForLine clears enterPos and anchorPos without mutating the original chain`() {
        val child = StateStackImpl.NULL.push(RuleId(1), 5, 10, false, null, null, null)
        val grandchild = child.push(RuleId(2), 15, 20, false, null, null, null)

        val reset = grandchild.resetForLine()

        assertEquals(-1, reset.getEnterPos())
        assertEquals(-1, reset.getAnchorPos())
        val resetParent = reset.parent!!
        assertEquals(-1, resetParent.getEnterPos())
        assertEquals(-1, resetParent.getAnchorPos())
        assertEquals(grandchild, reset)
        assertEquals(15, grandchild.getEnterPos())
        assertEquals(20, grandchild.getAnchorPos())
        assertEquals(5, child.getEnterPos())
        assertEquals(10, child.getAnchorPos())
    }

    @Test
    fun `resetForLine handles deep stack iteratively`() {
        var stack = StateStackImpl.NULL
        repeat(30_000) { index ->
            stack = stack.push(RuleId(index + 1), index, index, false, null, null, null)
        }

        val reset = stack.resetForLine()

        assertEquals(30_001, reset.depth)
        assertEquals(-1, reset.getEnterPos())
        assertEquals(-1, reset.getAnchorPos())
        assertEquals(29_999, stack.getEnterPos())
        assertEquals(29_999, stack.getAnchorPos())
    }

    // --- withEndRule ---

    @Test
    fun `withEndRule returns same instance if unchanged`() {
        val stack = makeStack(endRule = "end")
        assertSame(stack, stack.withEndRule("end"))
    }

    @Test
    fun `withEndRule returns new instance with different endRule`() {
        val stack = makeStack(endRule = "end1")
        val updated = stack.withEndRule("end2")
        assertNotSame(stack, updated)
        assertEquals("end2", updated.endRule)
    }

    // --- withContentNameScopesList ---

    @Test
    fun `withContentNameScopesList returns same instance if unchanged`() {
        val scopes = AttributedScopeStack.createRoot("source.test", EncodedTokenAttributes.EMPTY)
        val stack = StateStackImpl.NULL.push(RuleId(1), -1, -1, false, null, rootScopes, scopes)
        assertSame(stack, stack.withContentNameScopesList(scopes))
    }

    @Test
    fun `withContentNameScopesList returns new instance with different scopes`() {
        val scopesA = AttributedScopeStack.createRoot("source.a", EncodedTokenAttributes.EMPTY)
        val scopesB = AttributedScopeStack.createRoot("source.b", EncodedTokenAttributes.EMPTY)
        val stack = StateStackImpl.NULL.push(RuleId(1), -1, -1, false, null, rootScopes, scopesA)
        val updated = stack.withContentNameScopesList(scopesB)
        assertNotSame(stack, updated)
        assertSame(scopesB, updated.contentNameScopesList)
    }

    // --- hasSameRuleAs ---

    @Test
    fun `hasSameRuleAs detects same ruleId at same enterPos`() {
        val a = StateStackImpl.NULL.push(RuleId(5), 10, 0, false, null, null, null)
        val b = StateStackImpl.NULL.push(RuleId(5), 10, 0, false, null, null, null)
        assertTrue(a.hasSameRuleAs(b))
    }

    @Test
    fun `hasSameRuleAs returns false for different ruleId`() {
        val a = StateStackImpl.NULL.push(RuleId(5), 10, 0, false, null, null, null)
        val b = StateStackImpl.NULL.push(RuleId(6), 10, 0, false, null, null, null)
        assertFalse(a.hasSameRuleAs(b))
    }

    @Test
    fun `hasSameRuleAs walks parent chain at same enterPos`() {
        val parent = StateStackImpl.NULL.push(RuleId(5), 10, 0, false, null, null, null)
        val child = parent.push(RuleId(6), 10, 0, false, null, null, null)
        val other = StateStackImpl.NULL.push(RuleId(5), 10, 0, false, null, null, null)
        assertTrue(child.hasSameRuleAs(other))
    }

    // --- getRule ---

    @Test
    fun `getRule delegates to IRuleRegistry`() {
        val helper = TestRuleFactoryHelper()
        val rule = helper.registerRule { id ->
            MatchRule(id, "test.name", "test", emptyList())
        }
        val stack = StateStackImpl.NULL.push(rule.id, -1, -1, false, null, null, null)
        assertSame(rule, stack.getRule(helper))
    }

    // --- clone ---

    @Test
    fun `clone returns this`() {
        val stack = makeStack()
        assertSame(stack, stack.clone())
    }

    // --- withContentNameScopesList on parentless node ---

    @Test
    fun `withContentNameScopesList on NULL creates new root`() {
        val scopes = AttributedScopeStack.createRoot("source.test", EncodedTokenAttributes.EMPTY)
        val result = StateStackImpl.NULL.withContentNameScopesList(scopes)
        assertNotSame(StateStackImpl.NULL, result)
        assertSame(scopes, result.contentNameScopesList)
        assertEquals(1, result.depth)
        assertNull(result.parent)
    }

    // --- hasSameRuleAs with differing enterPos ---

    @Test
    fun `hasSameRuleAs stops walking when enterPos differs`() {
        val a = StateStackImpl.NULL.push(RuleId(5), 10, 0, false, null, null, null)
        val b = StateStackImpl.NULL.push(RuleId(5), 20, 0, false, null, null, null)
        assertFalse(a.hasSameRuleAs(b))
    }

    // --- hashCode ---

    @Test
    fun `equal objects have equal hashCodes`() {
        val a = makeStack(ruleId = RuleId(5), endRule = "end")
        val b = makeStack(ruleId = RuleId(5), endRule = "end")
        assertEquals(a, b)
        assertEquals(a.hashCode(), b.hashCode())
    }

    @Test
    fun `different ruleId produces different hashCodes`() {
        val a = makeStack(ruleId = RuleId(5))
        val b = makeStack(ruleId = RuleId(6))
        assertNotEquals(a.hashCode(), b.hashCode())
    }

    @Test
    fun `different contentNameScopesList produces different hashCodes`() {
        val scopesA = AttributedScopeStack.createRoot("source.a", EncodedTokenAttributes.EMPTY)
        val scopesB = AttributedScopeStack.createRoot("source.b", EncodedTokenAttributes.EMPTY)
        val a = StateStackImpl.NULL.push(RuleId(5), -1, -1, false, null, rootScopes, scopesA)
        val b = StateStackImpl.NULL.push(RuleId(5), -1, -1, false, null, rootScopes, scopesB)
        assertNotEquals(a.hashCode(), b.hashCode())
    }

    // --- toString ---

    @Test
    fun `toString formats stack elements`() {
        val scopes = AttributedScopeStack.createRoot("source.test", EncodedTokenAttributes.EMPTY)
        val stack = StateStackImpl.NULL.push(RuleId(7), -1, -1, false, null, scopes, scopes)
        val str = stack.toString()
        assertTrue(str.startsWith("["))
        assertTrue(str.endsWith("]"))
        // Verify format includes ruleId and scope info
        assertTrue(str.contains("(0,")) // NULL element: ruleId=0
        assertTrue(str.contains("(7,")) // Pushed element: ruleId=7
        assertTrue(str.contains("source.test"))
    }
}
