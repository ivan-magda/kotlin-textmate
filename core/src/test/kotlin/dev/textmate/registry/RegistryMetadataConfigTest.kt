package dev.textmate.registry

import dev.textmate.grammar.StandardTokenType
import dev.textmate.grammar.TokenMetadataConfig
import dev.textmate.grammar.raw.RawGrammar
import dev.textmate.grammar.raw.RawRule
import dev.textmate.regex.JoniOnigLib
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertSame
import org.junit.Test

class RegistryMetadataConfigTest {

    private val rawGrammar = RawGrammar(
        scopeName = "source.test",
        patterns = listOf(RawRule(match = "\\bword\\b", name = "keyword.test"))
    )

    private fun registry(): Registry = Registry(
        grammarSource = { scope -> if (scope == "source.test") rawGrammar else null },
        onigLib = JoniOnigLib()
    )

    @Test
    fun `grammar cache distinguishes metadata configs`() {
        val registry = registry()
        val firstConfig = TokenMetadataConfig(initialLanguageId = 1)
        val secondConfig = TokenMetadataConfig(initialLanguageId = 2)

        val first = requireNotNull(registry.loadGrammar("source.test", firstConfig))
        val firstAgain = registry.loadGrammar("source.test", firstConfig)
        val second = requireNotNull(registry.loadGrammar("source.test", secondConfig))

        assertSame(first, firstAgain)
        assertFalse(first === second)
        assertEquals(1, first.tokenizeLine("word").tokens.single().metadata.languageId)
        assertEquals(2, second.tokenizeLine("word").tokens.single().metadata.languageId)
    }

    @Test
    fun `metadata config controls token type overrides and embedded languages`() {
        val config = TokenMetadataConfig(
            embeddedLanguages = mapOf("keyword.test" to 5),
            tokenTypes = mapOf("keyword.test" to StandardTokenType.STRING)
        )
        val token = requireNotNull(registry().loadGrammar("source.test", config))
            .tokenizeLine("word")
            .tokens
            .single()

        assertEquals(5, token.metadata.languageId)
        assertEquals(StandardTokenType.STRING, token.metadata.tokenType)
    }

    @Test
    fun `grammar cache distinguishes token type precedence order`() {
        val registry = registry()
        val stringLast = TokenMetadataConfig(
            tokenTypes = linkedMapOf(
                "keyword.test" to StandardTokenType.COMMENT,
                "source.test" to StandardTokenType.STRING
            )
        )
        val commentLast = TokenMetadataConfig(
            tokenTypes = linkedMapOf(
                "source.test" to StandardTokenType.STRING,
                "keyword.test" to StandardTokenType.COMMENT
            )
        )

        val first = requireNotNull(registry.loadGrammar("source.test", stringLast))
        val second = requireNotNull(registry.loadGrammar("source.test", commentLast))

        assertFalse(first === second)
        assertEquals(StandardTokenType.STRING, first.tokenizeLine("word").tokens.single().metadata.tokenType)
        assertEquals(StandardTokenType.COMMENT, second.tokenizeLine("word").tokens.single().metadata.tokenType)
    }

    @Test
    fun `addGrammar invalidates all cached configs for the scope`() {
        val registry = registry()
        val firstConfig = TokenMetadataConfig(initialLanguageId = 1)
        val secondConfig = TokenMetadataConfig(initialLanguageId = 2)
        val first = registry.loadGrammar("source.test", firstConfig)
        val second = registry.loadGrammar("source.test", secondConfig)

        registry.addGrammar(rawGrammar.copy(name = "replacement"))

        val firstReloaded = registry.loadGrammar("source.test", firstConfig)
        val secondReloaded = registry.loadGrammar("source.test", secondConfig)
        assertNotNull(firstReloaded)
        assertNotNull(secondReloaded)
        assertFalse(first === firstReloaded)
        assertFalse(second === secondReloaded)
    }
}
