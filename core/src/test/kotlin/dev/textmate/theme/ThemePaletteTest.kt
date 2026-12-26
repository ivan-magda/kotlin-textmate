package dev.textmate.theme

import dev.textmate.grammar.tokenize.ScopeStack
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test

class ThemePaletteTest {

    @Test
    fun `CSS shorthand keeps its palette slot and expands alpha last for ARGB`() {
        val json = """{
            "colors": {"editor.foreground": "#fff"},
            "tokenColors": [{"scope":"comment", "settings":{"foreground":"#cfA8", "background":"#10203080"}}]
        }"""
        val theme = ThemeReader.readTheme(json.byteInputStream())
        assertEquals(listOf("", "#FFF", "#FFFFFF", "#CFA8", "#10203080"), theme.getColorMap())
        assertEquals(0xFFFFFFFFL, theme.defaultStyle.foreground)
        assertEquals(ResolvedStyle(0x88CCFFAAL, 0x80102030L, emptySet()), theme.match(listOf("comment.line")))
    }

    @Test
    fun `ordinary themes allocate foreground then background in upstream order`() {
        val theme = Theme.createFromParsedTheme(
            listOf(ParsedThemeRule("string", null, 0, null, "#112233", "#445566"))
        )

        assertEquals(listOf("", "#000000", "#FFFFFF", "#112233", "#445566"), theme.getColorMap())
        assertNull(theme.getColor(0))
        assertNull(theme.getColor(5))
        assertThrows(UnsupportedOperationException::class.java) {
            (theme.getColorMap() as MutableList).clear()
        }
    }

    @Test
    fun `all 255 backgrounds fit when the default foreground has to move`() {
        val rules = (1..254).map { index ->
            ParsedThemeRule("scope.$index", null, index, null, null, "#%06X".format(index))
        }
        val theme = Theme.createFromParsedTheme(rules)

        val backgrounds = rules.map { theme.match(ScopeStack(null, it.scope)).backgroundId }
        assertEquals((1..255).toSet(), (backgrounds + theme.defaultBackgroundId).toSet())
        assertEquals(256, theme.getDefaults().foregroundId)
        assertEquals("#000000", theme.getColor(theme.getDefaults().foregroundId))
    }

    @Test
    fun `text resolution retains full colors beyond packed foreground capacity`() {
        val rules = (1..510).map { index ->
            val scope = "scope.${index.toString().padStart(3, '0')}"
            ParsedThemeRule(scope, null, index, null, "#%06X".format(index), null)
        }
        val theme = Theme.createFromParsedTheme(rules)

        assertEquals(511, theme.match(ScopeStack(null, "scope.509")).foregroundId)
        assertEquals(512, theme.match(ScopeStack(null, "scope.510")).foregroundId)
        assertEquals(0xFF0001FE, theme.match(listOf("scope.510")).foreground)
    }
}
