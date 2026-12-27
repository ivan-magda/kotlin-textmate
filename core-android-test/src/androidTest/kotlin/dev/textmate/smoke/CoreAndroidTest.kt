package dev.textmate.smoke

import dev.textmate.grammar.EncodedTokenAttributes
import dev.textmate.grammar.Grammar
import dev.textmate.grammar.StandardTokenType
import dev.textmate.grammar.TokenMetadataConfig
import dev.textmate.grammar.raw.GrammarReader
import dev.textmate.regex.IOnigLib
import dev.textmate.regex.JoniOnigLib
import dev.textmate.registry.Registry
import dev.textmate.theme.ThemeReader
import org.junit.Assert.assertArrayEquals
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

    @Test
    fun plistAndJsonAgreeOnDynamicQuoteDelimiters() {
        val json = GrammarReader.readGrammar(
            """
            {"scopeName":"source.test","patterns":[
                {"begin":"(['\"])","end":"\\1","name":"string.quoted.test"}
            ]}
            """.trimIndent()
        )
        val xml = """
            <plist version="1.0"><dict>
                <key>scopeName</key><string>source.test</string>
                <key>patterns</key><array><dict>
                    <key>begin</key><string>(['&quot;])</string>
                    <key>end</key><string>\1</string>
                    <key>name</key><string>string.quoted.test</string>
                </dict></array>
            </dict></plist>
        """.trimIndent()
        val plist = xml.byteInputStream().use { GrammarReader.readGrammarFromPlist(it) }
        val direct = Grammar(json.scopeName, json, JoniOnigLib())
        val delegated = Grammar(plist.scopeName, plist, object : IOnigLib by JoniOnigLib() {})

        val line = "\"é\" '😀' tail"
        val tokens = direct.tokenizeLine(line).tokens
        assertEquals(listOf("source.test", "string.quoted.test"), tokens.first().scopes)
        assertEquals(listOf("source.test"), tokens.last().scopes)
        assertEquals(tokens, delegated.tokenizeLine(line).tokens)

        val packed = direct.tokenizeLine2(line).tokens
        val string = EncodedTokenAttributes.EMPTY.with(tokenType = StandardTokenType.STRING).bits
        assertArrayEquals(intArrayOf(0, string, 3, 0, 4, string, 8, 0), packed)
        assertArrayEquals(packed, delegated.tokenizeLine2(line).tokens)
    }
}
