package dev.textmate.conformance

import dev.textmate.theme.FontStyle
import dev.textmate.theme.ResolvedStyle
import dev.textmate.theme.parseHexColor
import org.junit.Assert.assertEquals
import org.junit.Test

class BinaryStyleTest {
    @Test
    fun `scope based highlighting matches the styles in upstream binary tokens`() {
        for (variant in listOf("dark", "light")) {
            val theme = plusTheme(variant)
            val reference = binarySnapshot(variant)
            reference.checkLines(variant, ConformanceTestSupport::createGrammar) { grammar, line, state, pairs, where ->
                val result = grammar.tokenizeLine(line, state)
                // One binary span may cover several text tokens with the same style.
                assertEquals("$where: first start index", 0, pairs.first())
                var offset = 0
                for (token in result.tokens) {
                    if (offset + 2 < pairs.size && pairs[offset + 2] == token.startIndex) offset += 2
                    val expected = decodeStyle(pairs[offset + 1], reference.colorMap)
                    assertEquals("$where at ${token.startIndex}", expected, theme.match(token.scopes))
                }
                assertEquals("$where: unmatched binary span", pairs.size, offset + 2)
                result.ruleStack
            }
        }
    }

    // vscode-textmate's encodedTokenAttributes.ts: font flags at 11, foreground at 15, background at 24.
    @Suppress("MagicNumber")
    private fun decodeStyle(word: Int, palette: List<String>): ResolvedStyle {
        val flags = word ushr 11
        return ResolvedStyle(
            foreground = requireNotNull(parseHexColor(palette[(word ushr 15) and 0x1ff])),
            background = requireNotNull(parseHexColor(palette[word ushr 24])),
            fontStyle = buildSet {
                if (flags and 1 != 0) add(FontStyle.ITALIC)
                if (flags and 2 != 0) add(FontStyle.BOLD)
                if (flags and 4 != 0) add(FontStyle.UNDERLINE)
                if (flags and 8 != 0) add(FontStyle.STRIKETHROUGH)
            }
        )
    }
}
