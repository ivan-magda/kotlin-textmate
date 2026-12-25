package dev.textmate.grammar

import dev.textmate.grammar.raw.GrammarReader
import dev.textmate.grammar.raw.RawGrammar
import dev.textmate.grammar.raw.RawRule
import dev.textmate.regex.JoniOnigLib
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BinaryTokenizationTest {

    private fun grammar(
        initialLanguageId: Int = 0,
        embeddedLanguages: Map<String, Int> = emptyMap(),
        tokenTypes: Map<String, StandardTokenType> = emptyMap()
    ): Grammar {
        val rawGrammar = RawGrammar(
            scopeName = "source.test",
            patterns = listOf(
                RawRule(
                    begin = "/\\*",
                    end = "\\*/",
                    name = "comment.block.test",
                    patterns = listOf(
                        RawRule(match = "\"[^\"]*\"", name = "string.quoted.test")
                    )
                ),
                RawRule(match = "\"[^\"]*\"", name = "string.quoted.test"),
                RawRule(match = "\\bregex\\b", name = "regex.test"),
                RawRule(match = "\\bword\\b", name = "keyword.test"),
                RawRule(match = "\\bother\\b", name = "identifier.test"),
                RawRule(match = "א+", name = "identifier.rtl"),
                RawRule(match = "ב+", name = "keyword.rtl")
            )
        )
        return Grammar(
            rootScopeName = rawGrammar.scopeName,
            rawGrammar = rawGrammar,
            onigLib = JoniOnigLib(),
            metadataConfig = TokenMetadataConfig(
                initialLanguageId = initialLanguageId,
                embeddedLanguages = embeddedLanguages,
                tokenTypes = tokenTypes
            )
        )
    }

    private fun IntArray.entries(): List<Pair<Int, EncodedTokenAttributes>> {
        assertEquals("Binary token array must contain start/metadata pairs", 0, size % 2)
        return (indices step 2).map { index ->
            this[index] to EncodedTokenAttributes(this[index + 1])
        }
    }

    @Test
    fun `binary result stores start and metadata pairs in ascending order`() {
        val line = "\"x\"regex"
        val entries = grammar(initialLanguageId = 7).tokenizeLine2(line).tokens.entries()

        assertEquals(listOf(0, 3), entries.map { it.first })
        assertEquals(StandardTokenType.STRING, entries[0].second.tokenType)
        assertEquals(StandardTokenType.REGEX, entries[1].second.tokenType)
        assertEquals(7, entries[0].second.languageId)
        assertTrue(entries.all { it.first < line.length })
    }

    @Test
    fun `merges adjacent tokens with equal metadata while normal result keeps scope boundaries`() {
        val tokenizer = grammar()
        val line = "word other"
        val normal = tokenizer.tokenizeLine(line).tokens
        val binary = tokenizer.tokenizeLine2(line).tokens.entries()

        assertTrue(normal.any { it.scopes.contains("keyword.test") })
        assertTrue(normal.any { it.scopes.contains("identifier.test") })
        assertTrue(normal.size > 1)
        assertEquals(1, binary.size)
        assertEquals(0, binary.single().first)
        assertEquals(StandardTokenType.OTHER, binary.single().second.tokenType)
    }

    @Test
    fun `token type overrides affect merge decisions`() {
        val line = "word other"
        val plain = grammar().tokenizeLine2(line).tokens.entries()
        val overridden = grammar(
            tokenTypes = mapOf("keyword.test" to StandardTokenType.STRING)
        ).tokenizeLine2(line).tokens.entries()

        assertEquals(1, plain.size)
        assertEquals(listOf(0, 4), overridden.map { it.first })
        assertEquals(StandardTokenType.STRING, overridden[0].second.tokenType)
        assertEquals(StandardTokenType.OTHER, overridden[1].second.tokenType)
    }

    @Test
    fun `overrides that give every token the same type merge into one entry`() {
        val entries = grammar(
            tokenTypes = mapOf("source.test" to StandardTokenType.STRING)
        ).tokenizeLine2("word other").tokens.entries()

        assertEquals(1, entries.size)
        assertEquals(0, entries.single().first)
        assertEquals(StandardTokenType.STRING, entries.single().second.tokenType)
    }

    @Test
    fun `empty line returns one token at zero with initial metadata`() {
        val entries = grammar(initialLanguageId = 7).tokenizeLine2("").tokens.entries()

        assertEquals(1, entries.size)
        assertEquals(0, entries.single().first)
        assertEquals(7, entries.single().second.languageId)
        assertEquals(StandardTokenType.OTHER, entries.single().second.tokenType)
    }

    @Test
    fun `empty line inside block comment uses final stack metadata`() {
        val tokenizer = grammar(initialLanguageId = 7)
        val first = tokenizer.tokenizeLine2("/*")
        val second = tokenizer.tokenizeLine2("", first.ruleStack).tokens.entries()

        assertEquals(1, second.size)
        assertEquals(0, second.single().first)
        assertEquals(7, second.single().second.languageId)
        assertEquals(StandardTokenType.COMMENT, second.single().second.tokenType)
    }

    @Test
    fun `empty line fallback applies token type overrides`() {
        val tokenizer = grammar(
            tokenTypes = mapOf("comment.block.test" to StandardTokenType.STRING)
        )
        val first = tokenizer.tokenizeLine2("/*")
        val second = tokenizer.tokenizeLine2("", first.ruleStack).tokens.entries()

        assertEquals(1, second.size)
        assertEquals(0, second.single().first)
        assertEquals(StandardTokenType.STRING, second.single().second.tokenType)
    }

    @Test
    fun `synthetic newline token is removed when it was not merged with content`() {
        val line = "word"
        val entries = grammar(
            tokenTypes = mapOf("keyword.test" to StandardTokenType.STRING)
        ).tokenizeLine2(line).tokens.entries()

        assertEquals(1, entries.size)
        assertEquals(0, entries.single().first)
        assertEquals(StandardTokenType.STRING, entries.single().second.tokenType)
        assertFalse(entries.any { it.first == line.length })
    }

    @Test
    fun `token merged with the newline is kept at its content start`() {
        val line = "word"
        val entries = grammar().tokenizeLine2(line).tokens.entries()

        assertEquals(1, entries.size)
        assertEquals(0, entries.single().first)
        assertEquals(StandardTokenType.OTHER, entries.single().second.tokenType)
    }

    @Test
    fun `RTL lines do not merge adjacent tokens with equal metadata`() {
        val tokenizer = grammar()
        val line = "אב"
        val normal = tokenizer.tokenizeLine(line).tokens
        val entries = tokenizer.tokenizeLine2(line).tokens.entries()

        assertEquals(2, normal.size)
        assertEquals(listOf(0, 1), entries.map { it.first })
        assertEquals(entries[0].second, entries[1].second)
    }

    @Test
    fun `normal and binary tokenization produce equal rule stacks across lines`() {
        val tokenizer = grammar(initialLanguageId = 7)

        val normalFirst = tokenizer.tokenizeLine("/*")
        val binaryFirst = tokenizer.tokenizeLine2("/*")
        assertEquals(normalFirst.ruleStack, binaryFirst.ruleStack)

        val line = "plain \"x\" */"
        val normalSecond = tokenizer.tokenizeLine(line, normalFirst.ruleStack)
        val binarySecond = tokenizer.tokenizeLine2(line, binaryFirst.ruleStack)
        assertEquals(normalSecond.ruleStack, binarySecond.ruleStack)
    }

    @Test
    fun `binary metadata matches normal tokens for a real grammar`() {
        val rawGrammar = javaClass.classLoader.getResourceAsStream("grammars/JSON.tmLanguage.json")
            ?.use { GrammarReader.readGrammar(it) }
            ?: error("JSON grammar resource not found")
        val tokenizer = Grammar(rawGrammar.scopeName, rawGrammar, JoniOnigLib())
        val line = "{\"key\": \"value\"}"

        val normal = tokenizer.tokenizeLine(line).tokens.filter { it.startIndex < line.length }
        val decoded = tokenizer.tokenizeLine2(line).tokens.entries()

        for (token in normal) {
            val binaryToken = decoded.lastOrNull { it.first <= token.startIndex }
                ?: error("No binary token covers index ${token.startIndex}")
            assertEquals(token.metadata, binaryToken.second)
        }
        assertTrue(decoded.all { it.first < line.length })
    }
}
