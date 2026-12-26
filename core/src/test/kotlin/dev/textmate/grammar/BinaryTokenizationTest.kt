package dev.textmate.grammar

import dev.textmate.conformance.ConformanceTestSupport
import dev.textmate.grammar.raw.RawGrammar
import dev.textmate.grammar.raw.RawRule
import dev.textmate.grammar.tokenize.StateStack
import dev.textmate.regex.JoniOnigLib
import dev.textmate.registry.Registry
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class BinaryTokenizationTest {

    private val quoted = RawRule(match = "\"[^\"]*\"", name = "string.quoted.test")
    private val rawGrammar = RawGrammar(
        scopeName = "source.test",
        patterns = listOf(
            RawRule(
                begin = "/\\*",
                end = "\\*/",
                name = "comment.block.test",
                patterns = listOf(quoted, RawRule(match = "code", name = "meta.embedded.test"))
            ),
            quoted,
            RawRule(match = "\\bregex\\b", name = "regex.test"),
            RawRule(match = "\\bword\\b", name = "keyword.test"),
            RawRule(match = "\\bother\\b", name = "identifier.test"),
            RawRule(match = "א+", name = "identifier.rtl"),
            RawRule(match = "ב+", name = "keyword.rtl")
        )
    )
    private val grammar = Grammar(rawGrammar.scopeName, rawGrammar, JoniOnigLib())

    private fun IntArray.entries(): List<Pair<Int, EncodedTokenAttributes>> {
        assertEquals("Expected start/metadata pairs", 0, size % 2)
        return (indices step 2).map { index -> this[index] to EncodedTokenAttributes(this[index + 1]) }
    }

    @Test
    fun `binary pairs use UTF-16 starts and carry the initial language`() {
        val config = TokenMetadataConfig(initialLanguageId = 7)
        val entries = grammar.tokenizeLine2("\"😀\"regex", config = config).tokens.entries()

        assertEquals(listOf(0, 4), entries.map { it.first })
        assertEquals(listOf(StandardTokenType.STRING, StandardTokenType.REGEX), entries.map { it.second.tokenType })
        assertEquals(listOf(7, 7), entries.map { it.second.languageId })
    }

    @Test
    fun `equal metadata merges adjacent spans without merging the text scopes`() {
        val line = "word other"
        val normal = grammar.tokenizeLine(line)
        val binary = grammar.tokenizeLine2(line)
        assertEquals(listOf("keyword.test", "source.test", "identifier.test"), normal.tokens.map { it.scopes.last() })
        assertArrayEquals(intArrayOf(0, 0), binary.tokens)
    }

    @Test
    fun `type overrides can both split and merge adjacent spans`() {
        val split = TokenMetadataConfig(tokenTypes = mapOf("keyword.test" to StandardTokenType.STRING))
        val entries = grammar.tokenizeLine2("word other", config = split).tokens.entries()
        assertEquals(listOf(0, 4), entries.map { it.first })
        assertEquals(listOf(StandardTokenType.STRING, StandardTokenType.OTHER), entries.map { it.second.tokenType })

        val merge = TokenMetadataConfig(tokenTypes = mapOf("source.test" to StandardTokenType.STRING))
        val merged = grammar.tokenizeLine2("word regex", config = merge).tokens.entries().single()
        assertEquals(0, merged.first)
        assertEquals(StandardTokenType.STRING, merged.second.tokenType)
    }

    @Test
    fun `last matching selector wins and partial scope segments do not match`() {
        val ancestor = "source.test string.quoted" to StandardTokenType.REGEX
        val general = "source.test" to StandardTokenType.COMMENT
        val partial = "string.quote" to StandardTokenType.OTHER
        val specificLast = TokenMetadataConfig(tokenTypes = linkedMapOf(general, ancestor, partial))
        val generalLast = TokenMetadataConfig(tokenTypes = linkedMapOf(ancestor, general, partial))

        val first = grammar.tokenizeLine2("\"x\"", config = specificLast).tokens.entries().single()
        val second = grammar.tokenizeLine2("\"x\"", config = generalLast).tokens.entries().single()
        assertEquals(StandardTokenType.REGEX, first.second.tokenType)
        assertEquals(StandardTokenType.COMMENT, second.second.tokenType)
    }

    @Test
    fun `empty lines use the active scopes with the current output settings`() {
        val initial = TokenMetadataConfig(initialLanguageId = 7)
        val override = TokenMetadataConfig(
            initialLanguageId = 9,
            tokenTypes = mapOf("comment.block" to StandardTokenType.STRING)
        )
        assertArrayEquals(intArrayOf(0, 7), grammar.tokenizeLine2("", config = initial).tokens)

        val open = grammar.tokenizeLine2("/*", config = override)
        val retyped = grammar.tokenizeLine2("", open.ruleStack, override).tokens.entries().single()
        val plain = grammar.tokenizeLine2("", open.ruleStack, initial).tokens.entries().single()
        assertEquals(0, retyped.first)
        assertEquals(StandardTokenType.STRING, retyped.second.tokenType)
        assertEquals(9, retyped.second.languageId)
        assertEquals(0, plain.first)
        assertEquals(StandardTokenType.COMMENT, plain.second.tokenType)
        assertEquals(7, plain.second.languageId)
    }

    @Test
    fun `synthetic newline is removed only when it starts a separate span`() {
        val config = TokenMetadataConfig(tokenTypes = mapOf("keyword.test" to StandardTokenType.STRING))
        val distinct = grammar.tokenizeLine2("word", config = config).tokens.entries().single()
        assertEquals(0, distinct.first)
        assertEquals(StandardTokenType.STRING, distinct.second.tokenType)
        assertArrayEquals(intArrayOf(0, 0), grammar.tokenizeLine2("other").tokens)
    }

    @Test
    fun `RTL lines keep adjacent spans with equal metadata`() {
        assertArrayEquals(intArrayOf(0, 0, 1, 0), grammar.tokenizeLine2("אב").tokens)
    }

    @Test
    fun `text and binary modes share multiline state without leaking embedded attributes`() {
        val config = TokenMetadataConfig(initialLanguageId = 7, embeddedLanguages = mapOf("meta.embedded" to 4))
        val open = grammar.tokenizeLine("/*")
        assertEquals(open.ruleStack, grammar.tokenizeLine2("/*", config = config).ruleStack)

        val line = "a code \"x\""
        val binary = grammar.tokenizeLine2(line, open.ruleStack, config)
        val entries = binary.tokens.entries()
        assertEquals(listOf(0, 2, 6, 7), entries.map { it.first })
        assertEquals(listOf(7, 4, 7, 7), entries.map { it.second.languageId })
        assertEquals(
            listOf(
                StandardTokenType.COMMENT,
                StandardTokenType.OTHER,
                StandardTokenType.COMMENT,
                StandardTokenType.STRING
            ),
            entries.map { it.second.tokenType }
        )
        assertEquals(grammar.tokenizeLine(line, open.ruleStack).ruleStack, binary.ruleStack)

        val close = grammar.tokenizeLine("*/ word", binary.ruleStack)
        assertEquals(listOf("source.test", "keyword.test"), close.tokens.last().scopes)
        assertEquals(1, close.ruleStack.depth)
    }

    @Test
    fun `JSON in Markdown inherits the longest language prefix until the closing fence`() {
        val markdown = ConformanceTestSupport.loadRawGrammar("grammars/markdown.tmLanguage.json")
        val json = ConformanceTestSupport.loadRawGrammar("grammars/JSON.tmLanguage.json")
        val registry = Registry({ null })
        registry.addGrammar(json)
        registry.addGrammar(markdown)
        val tokenizer = requireNotNull(registry.loadGrammar(markdown.scopeName))
        val config = TokenMetadataConfig(
            initialLanguageId = 7,
            embeddedLanguages = mapOf("meta.embedded" to 8, "meta.embedded.block.json" to 9)
        )

        var textState: StateStack? = null
        var binaryState: StateStack? = null
        val lines = listOf("~~~json", "{", "\"key\":\"value\"", "}", "~~~", "plain")
        val rows = lines.map { line ->
            val text = tokenizer.tokenizeLine(line, textState)
            val binary = tokenizer.tokenizeLine2(line, binaryState, config)
            assertFalse(binary.stoppedEarly)
            assertEquals(line, text.ruleStack, binary.ruleStack)
            textState = text.ruleStack
            binaryState = binary.ruleStack
            binary.tokens.entries()
        }

        assertEquals(listOf(7, 9, 9, 9, 7, 7), rows.map { it.first().second.languageId })
        val property = rows[2]
        assertEquals(listOf(0, 5, 6), property.map { it.first })
        assertEquals(listOf(9, 9, 9), property.map { it.second.languageId })
        assertEquals(
            listOf(StandardTokenType.STRING, StandardTokenType.OTHER, StandardTokenType.STRING),
            property.map { it.second.tokenType }
        )
    }
}
