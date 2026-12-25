package dev.textmate.grammar

import dev.textmate.grammar.raw.RawGrammar
import dev.textmate.grammar.raw.RawRule
import dev.textmate.grammar.tokenize.StateStackImpl
import dev.textmate.regex.JoniOnigLib
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TokenMetadataIntegrationTest {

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
                RawRule(match = "\\bword\\b", name = "keyword.test")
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

    private fun Token.textAt(line: String): String = line.substring(startIndex, endIndex)

    @Test
    fun `tokens receive inherited language and scope token types`() {
        val line = "\"x\" regex word"
        val result = grammar(initialLanguageId = 7).tokenizeLine(line)

        val string = result.tokens.single { it.scopes.contains("string.quoted.test") }
        val regex = result.tokens.single { it.scopes.contains("regex.test") }
        val keyword = result.tokens.single { it.scopes.contains("keyword.test") }

        assertEquals("\"x\"", string.textAt(line))
        assertEquals(7, string.metadata.languageId)
        assertEquals(StandardTokenType.STRING, string.metadata.tokenType)
        assertEquals(StandardTokenType.REGEX, regex.metadata.tokenType)
        assertEquals(StandardTokenType.OTHER, keyword.metadata.tokenType)
        assertEquals(7, keyword.metadata.languageId)
    }

    @Test
    fun `metadata is retained in multiline block comment state`() {
        val tokenizer = grammar(initialLanguageId = 7)
        val first = tokenizer.tokenizeLine("/*")
        val firstToken = first.tokens.single { it.scopes.contains("comment.block.test") }
        assertEquals(StandardTokenType.COMMENT, firstToken.metadata.tokenType)

        val line = "plain \"x\""
        val second = tokenizer.tokenizeLine(line, first.ruleStack)
        val plain = second.tokens.first { it.textAt(line).contains("plain") }
        val string = second.tokens.single { it.scopes.contains("string.quoted.test") }

        assertEquals(StandardTokenType.COMMENT, plain.metadata.tokenType)
        assertEquals(7, plain.metadata.languageId)
        assertEquals(StandardTokenType.STRING, string.metadata.tokenType)
        assertEquals(7, string.metadata.languageId)
    }

    @Test
    fun `embedded languages use the longest matching scope and are inherited`() {
        val line = "\"x\" word"
        val result = grammar(
            initialLanguageId = 7,
            embeddedLanguages = linkedMapOf(
                "source.test" to 2,
                "string.quoted.test" to 5
            )
        ).tokenizeLine(line)

        val string = result.tokens.single { it.scopes.contains("string.quoted.test") }
        val keyword = result.tokens.single { it.scopes.contains("keyword.test") }

        assertEquals(5, string.metadata.languageId)
        assertEquals(2, keyword.metadata.languageId)
    }

    @Test
    fun `meta embedded scope ends inherited token type`() {
        val rawGrammar = RawGrammar(
            scopeName = "source.test",
            patterns = listOf(
                RawRule(
                    match = "\\bword\\b",
                    name = "string.quoted.test meta.embedded.test"
                )
            )
        )
        val tokenizer = Grammar(
            rootScopeName = rawGrammar.scopeName,
            rawGrammar = rawGrammar,
            onigLib = JoniOnigLib(),
            metadataConfig = TokenMetadataConfig(embeddedLanguages = mapOf("meta.embedded.test" to 4))
        )

        val token = tokenizer.tokenizeLine("word").tokens.single()
        assertEquals(listOf("source.test", "string.quoted.test", "meta.embedded.test"), token.scopes)
        assertEquals(StandardTokenType.OTHER, token.metadata.tokenType)
        assertEquals(4, token.metadata.languageId)
    }

    @Test
    fun `token type override changes output metadata but keeps scopes`() {
        val line = "\"x\" word"
        val result = grammar(
            tokenTypes = mapOf("string.quoted.test" to StandardTokenType.COMMENT)
        ).tokenizeLine(line)

        val string = result.tokens.single { it.scopes.contains("string.quoted.test") }
        val keyword = result.tokens.single { it.scopes.contains("keyword.test") }

        assertEquals(StandardTokenType.COMMENT, string.metadata.tokenType)
        assertTrue(string.scopes.contains("string.quoted.test"))
        assertEquals(StandardTokenType.OTHER, keyword.metadata.tokenType)
    }

    @Test
    fun `later token type overrides win in map iteration order`() {
        val line = "\"x\""
        val specificLast = grammar(
            tokenTypes = linkedMapOf(
                "source.test" to StandardTokenType.COMMENT,
                "string.quoted.test" to StandardTokenType.REGEX
            )
        ).tokenizeLine(line)
        val generalLast = grammar(
            tokenTypes = linkedMapOf(
                "string.quoted.test" to StandardTokenType.REGEX,
                "source.test" to StandardTokenType.COMMENT
            )
        ).tokenizeLine(line)

        assertEquals(StandardTokenType.REGEX, specificLast.tokens.single().metadata.tokenType)
        assertEquals(StandardTokenType.COMMENT, generalLast.tokens.single().metadata.tokenType)
    }

    @Test
    fun `token type override does not modify metadata stored in the rule stack`() {
        val tokenizer = grammar(
            tokenTypes = mapOf("comment.block.test" to StandardTokenType.STRING)
        )
        val result = tokenizer.tokenizeLine("/*")
        val token = result.tokens.single { it.scopes.contains("comment.block.test") }
        val stack = result.ruleStack as StateStackImpl

        assertEquals(StandardTokenType.STRING, token.metadata.tokenType)
        assertEquals(
            StandardTokenType.COMMENT,
            stack.contentNameScopesList?.tokenAttributes?.tokenType
        )
    }

    @Test
    fun `selector matching uses scope boundaries and ancestor scopes`() {
        val line = "\"x\" word"
        val result = grammar(
            tokenTypes = linkedMapOf(
                "source.test string.quoted" to StandardTokenType.COMMENT,
                "string.quote" to StandardTokenType.OTHER
            )
        ).tokenizeLine(line)

        val string = result.tokens.single { it.scopes.contains("string.quoted.test") }
        val keyword = result.tokens.single { it.scopes.contains("keyword.test") }

        assertEquals(StandardTokenType.COMMENT, string.metadata.tokenType)
        assertEquals(StandardTokenType.OTHER, keyword.metadata.tokenType)
    }
}
