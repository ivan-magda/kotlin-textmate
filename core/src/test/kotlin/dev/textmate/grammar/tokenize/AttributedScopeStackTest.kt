package dev.textmate.grammar.tokenize

import dev.textmate.grammar.EncodedTokenAttributes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class AttributedScopeStackTest {

    private companion object {
        val NO_METADATA = BasicScopeAttributes(languageId = 0, tokenType = null)
    }

    private fun AttributedScopeStack.pushNoMetadata(scopePath: String?): AttributedScopeStack =
        pushAttributed(scopePath) { NO_METADATA }

    @Test
    fun `createRoot creates single scope`() {
        val root = AttributedScopeStack.createRoot("source.kotlin", EncodedTokenAttributes.EMPTY)
        assertEquals("source.kotlin", root.scopeName)
        assertNull(root.parent)
        assertEquals(listOf("source.kotlin"), root.getScopeNames())
    }

    @Test
    fun `createRoot preserves tokenAttributes`() {
        val root = AttributedScopeStack.createRoot("source.kotlin", EncodedTokenAttributes(42))
        assertEquals(EncodedTokenAttributes(42), root.tokenAttributes)
    }

    @Test
    fun `pushAttributed adds single scope`() {
        val root = AttributedScopeStack.createRoot("source.kotlin", EncodedTokenAttributes.EMPTY)
        val pushed = root.pushNoMetadata("meta.class")
        assertEquals(listOf("source.kotlin", "meta.class"), pushed.getScopeNames())
        assertEquals("meta.class", pushed.scopeName)
    }

    @Test
    fun `pushAttributed with null returns same instance`() {
        val root = AttributedScopeStack.createRoot("source.kotlin", EncodedTokenAttributes.EMPTY)
        val result = root.pushNoMetadata(null)
        assertSame(root, result)
    }

    @Test
    fun `pushAttributed handles space-separated scopes`() {
        val root = AttributedScopeStack.createRoot("source.kotlin", EncodedTokenAttributes.EMPTY)
        val pushed = root.pushNoMetadata("meta.class entity.name.type")
        assertEquals(listOf("source.kotlin", "meta.class", "entity.name.type"), pushed.getScopeNames())
    }

    @Test
    fun `equals checks scope names and attributes`() {
        val a = AttributedScopeStack.createRoot("source.kotlin", EncodedTokenAttributes.EMPTY)
            .pushNoMetadata("meta.class")
        val b = AttributedScopeStack.createRoot("source.kotlin", EncodedTokenAttributes.EMPTY)
            .pushNoMetadata("meta.class")
        assertTrue(AttributedScopeStack.equals(a, b))
        assertTrue(a == b)
    }

    @Test
    fun `equals detects different scope names`() {
        val a = AttributedScopeStack.createRoot("source.kotlin", EncodedTokenAttributes.EMPTY)
        val b = AttributedScopeStack.createRoot("source.json", EncodedTokenAttributes.EMPTY)
        assertFalse(AttributedScopeStack.equals(a, b))
    }

    @Test
    fun `equals detects different attributes`() {
        val a = AttributedScopeStack.createRoot("source.kotlin", EncodedTokenAttributes(1))
        val b = AttributedScopeStack.createRoot("source.kotlin", EncodedTokenAttributes(2))
        assertFalse(AttributedScopeStack.equals(a, b))
    }

    @Test
    fun `equals with both null returns true`() {
        assertTrue(AttributedScopeStack.equals(null, null))
    }

    @Test
    fun `equals with one null returns false`() {
        val a = AttributedScopeStack.createRoot("source.kotlin", EncodedTokenAttributes.EMPTY)
        assertFalse(AttributedScopeStack.equals(a, null))
        assertFalse(AttributedScopeStack.equals(null, a))
    }

    @Test
    fun `equals checks full chain`() {
        val a = AttributedScopeStack.createRoot("source.kotlin", EncodedTokenAttributes.EMPTY)
            .pushNoMetadata("meta.class")
            .pushNoMetadata("entity.name")
        val b = AttributedScopeStack.createRoot("source.kotlin", EncodedTokenAttributes.EMPTY)
            .pushNoMetadata("meta.class")
            .pushNoMetadata("entity.name")
        assertTrue(a == b)

        val c = AttributedScopeStack.createRoot("source.kotlin", EncodedTokenAttributes.EMPTY)
            .pushNoMetadata("meta.function")
            .pushNoMetadata("entity.name")
        assertFalse(a == c)
    }

    @Test
    fun `toString returns space-separated scope names`() {
        val stack = AttributedScopeStack.createRoot("source.kotlin", EncodedTokenAttributes.EMPTY)
            .pushNoMetadata("meta.class")
        assertEquals("source.kotlin meta.class", stack.toString())
    }

    @Test
    fun `fromExtension rebuilds from frames`() {
        val root = AttributedScopeStack.createRoot("source.kotlin", EncodedTokenAttributes.EMPTY)
        val frames = listOf(
            AttributedScopeStackFrame(EncodedTokenAttributes.EMPTY, listOf("meta.class")),
            AttributedScopeStackFrame(EncodedTokenAttributes.EMPTY, listOf("entity.name"))
        )
        val result = AttributedScopeStack.fromExtension(root, frames)
        assertNotNull(result)
        assertEquals(listOf("source.kotlin", "meta.class", "entity.name"), result!!.getScopeNames())
    }

    @Test
    fun `fromExtension with empty frames returns same instance`() {
        val root = AttributedScopeStack.createRoot("source.kotlin", EncodedTokenAttributes.EMPTY)
        val result = AttributedScopeStack.fromExtension(root, emptyList())
        assertSame(root, result)
    }

    @Test
    fun `fromExtension on null base`() {
        val frames = listOf(
            AttributedScopeStackFrame(EncodedTokenAttributes.EMPTY, listOf("source.kotlin")),
            AttributedScopeStackFrame(EncodedTokenAttributes.EMPTY, listOf("meta.class"))
        )
        val result = AttributedScopeStack.fromExtension(null, frames)
        assertNotNull(result)
        assertEquals(listOf("source.kotlin", "meta.class"), result!!.getScopeNames())
    }

    @Test
    fun `getExtensionIfDefined returns frames relative to base`() {
        val root = AttributedScopeStack.createRoot("source.kotlin", EncodedTokenAttributes.EMPTY)
        val child = root.pushNoMetadata("meta.class")
            .pushNoMetadata("entity.name")

        val ext = child.getExtensionIfDefined(root)
        assertNotNull(ext)
        assertEquals(2, ext!!.size)
        assertEquals(listOf("meta.class"), ext[0].scopeNames)
        assertEquals(listOf("entity.name"), ext[1].scopeNames)
    }

    @Test
    fun `getExtensionIfDefined returns null when base is not ancestor`() {
        val a = AttributedScopeStack.createRoot("source.kotlin", EncodedTokenAttributes.EMPTY)
            .pushNoMetadata("meta.class")
        val b = AttributedScopeStack.createRoot("source.json", EncodedTokenAttributes.EMPTY)
        assertNull(a.getExtensionIfDefined(b))
    }

    @Test
    fun `getExtensionIfDefined with self returns empty list`() {
        val stack = AttributedScopeStack.createRoot("source.kotlin", EncodedTokenAttributes.EMPTY)
        val ext = stack.getExtensionIfDefined(stack)
        assertNotNull(ext)
        assertEquals(emptyList<AttributedScopeStackFrame>(), ext)
    }

    // --- hashCode ---

    @Test
    fun `equal objects have equal hashCodes`() {
        val a = AttributedScopeStack.createRoot("source.kotlin", EncodedTokenAttributes.EMPTY)
            .pushNoMetadata("meta.class")
        val b = AttributedScopeStack.createRoot("source.kotlin", EncodedTokenAttributes.EMPTY)
            .pushNoMetadata("meta.class")
        assertEquals(a, b)
        assertEquals(a.hashCode(), b.hashCode())
    }

    @Test
    fun `different scope names produce different hashCodes`() {
        val a = AttributedScopeStack.createRoot("source.kotlin", EncodedTokenAttributes.EMPTY)
        val b = AttributedScopeStack.createRoot("source.json", EncodedTokenAttributes.EMPTY)
        assertNotEquals(a.hashCode(), b.hashCode())
    }

    @Test
    fun `different tokenAttributes produce different hashCodes`() {
        val a = AttributedScopeStack.createRoot("source.kotlin", EncodedTokenAttributes(1))
        val b = AttributedScopeStack.createRoot("source.kotlin", EncodedTokenAttributes(2))
        assertNotEquals(a.hashCode(), b.hashCode())
    }

    @Test
    fun `fromExtension preserves non-zero tokenAttributes`() {
        val root = AttributedScopeStack.createRoot("source.kotlin", EncodedTokenAttributes.EMPTY)
        val frames = listOf(
            AttributedScopeStackFrame(EncodedTokenAttributes(42), listOf("meta.class")),
            AttributedScopeStackFrame(EncodedTokenAttributes(99), listOf("entity.name"))
        )
        val result = AttributedScopeStack.fromExtension(root, frames)
        assertNotNull(result)
        assertEquals(EncodedTokenAttributes(99), result!!.tokenAttributes)
        assertEquals(EncodedTokenAttributes(42), result.parent!!.tokenAttributes)
    }
}
