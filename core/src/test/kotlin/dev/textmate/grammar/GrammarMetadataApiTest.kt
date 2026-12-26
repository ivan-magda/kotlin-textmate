package dev.textmate.grammar

import dev.textmate.grammar.raw.RawGrammar
import dev.textmate.regex.JoniOnigLib
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GrammarMetadataApiTest {

    @Test
    fun `grammar exposes raw metadata before tokenization`() {
        val raw = RawGrammar(
            scopeName = "source.metadata",
            name = "Metadata Grammar",
            fileTypes = listOf("meta", "mta")
        )
        val grammar = Grammar(raw.scopeName, raw, JoniOnigLib())

        assertEquals("source.metadata", grammar.scopeName)
        assertEquals("Metadata Grammar", grammar.name)
        assertEquals(listOf("meta", "mta"), grammar.fileTypes)
    }

    @Test
    fun `missing optional metadata is null or empty`() {
        val raw = RawGrammar(scopeName = "source.plain")
        val grammar = Grammar(raw.scopeName, raw, JoniOnigLib())

        assertEquals("source.plain", grammar.scopeName)
        assertNull(grammar.name)
        assertTrue(grammar.fileTypes.isEmpty())
    }

    @Test
    fun `fileTypes are snapshotted from the raw grammar`() {
        val sourceFileTypes = mutableListOf("meta")
        val raw = RawGrammar(
            scopeName = "source.metadata",
            fileTypes = sourceFileTypes
        )
        val grammar = Grammar(raw.scopeName, raw, JoniOnigLib())

        sourceFileTypes.add("mta")

        assertEquals(listOf("meta"), grammar.fileTypes)
    }
}
