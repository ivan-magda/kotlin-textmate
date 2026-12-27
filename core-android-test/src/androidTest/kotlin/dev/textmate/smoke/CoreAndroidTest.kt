package dev.textmate.smoke

import dev.textmate.grammar.EncodedTokenAttributes
import dev.textmate.grammar.TokenMetadataConfig
import dev.textmate.grammar.raw.GrammarReader
import dev.textmate.registry.Registry
import dev.textmate.theme.ThemeReader
import org.junit.Assert.assertEquals
import org.junit.Test

class CoreAndroidTest {
    @Test
    fun loadsGrammarAndHighlightsTextAndPackedTokens() {
        val raw = GrammarReader.readGrammar(
            """{"scopeName":"source.test","patterns":[{"match":"val","name":"keyword.test"}]}"""
        )
        val grammar = requireNotNull(Registry({ raw }).loadGrammar("source.test"))
        val themeJson = """{"tokenColors":[{"scope":"keyword","settings":{"foreground":"#123456"}}]}"""
        val theme = themeJson.byteInputStream().use { ThemeReader.readTheme(it) }

        val token = grammar.tokenizeLine("val").tokens.single()
        assertEquals(listOf("source.test", "keyword.test"), token.scopes)
        assertEquals(0xFF123456L, theme.match(token.scopes).foreground)

        val config = TokenMetadataConfig().withTheme(theme)
        val packed = grammar.tokenizeLine2("val", config = config).tokens
        val metadata = EncodedTokenAttributes(packed[1])
        assertEquals("#123456", theme.getColor(metadata.foreground))
    }
}
