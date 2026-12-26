package dev.textmate.conformance

import dev.textmate.grammar.Grammar
import dev.textmate.grammar.TokenMetadataConfig
import dev.textmate.regex.JoniOnigLib
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test

class ThemedBinaryGoldenTest {
    @Test
    fun themedTokensAndPalettesMatchVSCodeTextMate() {
        for (variant in listOf("dark", "light")) {
            val theme = plusTheme(variant)
            val reference = binarySnapshot(variant)
            val config = TokenMetadataConfig(initialLanguageId = reference.languageId)
            assertEquals("$variant palette", reference.colorMap, theme.getColorMap())
            reference.checkLines(variant, { raw ->
                Grammar(raw.scopeName, raw, JoniOnigLib(), metadataConfig = config, themeProvider = theme)
            }) { grammar, line, state, pairs, where ->
                val result = grammar.tokenizeLine2(line, state)
                assertArrayEquals(where, pairs, result.tokens)
                result.ruleStack
            }
        }
    }
}
