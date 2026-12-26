package dev.textmate.theme

import dev.textmate.grammar.tokenize.ScopeStack
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ThemeResolutionTest {

    private fun rawTheme(
        colors: Map<String, String> = mapOf(
            "editor.foreground" to "#112233",
            "editor.background" to "#445566"
        ),
        vararg settings: RawThemeSetting
    ): RawTheme = RawTheme(
        name = "Test",
        colors = colors,
        tokenColors = settings.toList()
    )

    private fun rule(scope: String, foreground: String? = null, fontStyle: String? = null): RawThemeSetting =
        RawThemeSetting(
            scope = scope,
            settings = RawThemeStyle(foreground = foreground, fontStyle = fontStyle)
        )

    @Test
    fun `theme exposes color map colors and defaults`() {
        val theme = Theme.createFromRawTheme(
            rawTheme(
                settings = arrayOf(rule("keyword", foreground = "#AABBCC", fontStyle = "bold italic"))
            )
        )

        val defaults = theme.getDefaults()
        assertEquals(FontStyleMask.NONE, defaults.fontStyle)
        assertEquals("#112233", theme.getColor(defaults.foregroundId))
        assertEquals("#445566", theme.getColor(defaults.backgroundId))

        val matched = theme.match(ScopeStack.from("source", "keyword"))
        assertEquals((FontStyleMask.BOLD.bits or FontStyleMask.ITALIC.bits), matched.fontStyle?.bits)
        assertEquals("#AABBCC", theme.getColor(matched.foregroundId))
        assertEquals("", theme.getColorMap()[0])
        assertEquals("#AABBCC", theme.getColorMap()[matched.foregroundId])

        val unmatched = theme.match(ScopeStack.from("source", "unknown"))
        assertNull(unmatched.fontStyle)
        assertEquals(0, unmatched.foregroundId)
        assertEquals(0, unmatched.backgroundId)
    }

    @Test
    fun `empty fontStyle explicitly clears an inherited font style`() {
        val theme = Theme.createFromRawTheme(
            rawTheme(
                settings = arrayOf(
                    rule("outer", foreground = "#FF0000", fontStyle = "bold"),
                    rule("inner", fontStyle = "")
                )
            )
        )

        val direct = theme.match(ScopeStack.from("outer", "inner"))
        assertEquals(FontStyleMask.NONE, direct.fontStyle)

        val resolved = theme.match(listOf("outer", "inner"))
        assertEquals(FontStyleMask.NONE, FontStyleMask.fromSet(resolved.fontStyle))
        assertEquals(0xFFFF0000, resolved.foreground)
    }

    @Test
    fun `child combinator requires the immediate parent scope`() {
        val theme = Theme.createFromRawTheme(
            rawTheme(
                settings = arrayOf(
                    rule("keyword", foreground = "#0000FF"),
                    rule("source > keyword", foreground = "#FF0000")
                )
            )
        )

        assertEquals("#FF0000", theme.getColor(theme.match(ScopeStack.from("source", "keyword")).foregroundId))
        assertEquals(
            "#0000FF",
            theme.getColor(theme.match(ScopeStack.from("source", "meta", "keyword")).foregroundId)
        )
    }

    @Test
    fun `more specific parent wins over a later less specific parent`() {
        val theme = Theme.createFromRawTheme(
            rawTheme(
                settings = arrayOf(
                    rule("meta.function string", foreground = "#FF0000"),
                    rule("meta string", foreground = "#0000FF")
                )
            )
        )

        assertEquals(0xFFFF0000, theme.match(listOf("source.a", "meta.function.k", "string.q")).foreground)
    }

    @Test
    fun `one matching parent rule supplies the style at a given depth`() {
        val theme = Theme.createFromParsedTheme(
            listOf(
                ParsedThemeRule("string", listOf("source"), 0, null, "#112233", null),
                ParsedThemeRule("string", listOf("meta.x"), 1, null, null, "#445566")
            )
        )

        // In 9.3.2 meta.x wins. Its missing foreground inherits the default, not the competing rule.
        val style = theme.match(listOf("source.a", "meta.x", "string.q"))
        assertEquals(ResolvedStyle(0xFF000000, 0xFF445566, emptySet()), style)
    }

    @Test
    fun `mutating the input parent list cannot broaden the compiled selector`() {
        val parents = mutableListOf("source.a")
        val theme = Theme.createFromParsedTheme(
            listOf(ParsedThemeRule("string", parents, 0, null, "#112233", null))
        )
        parents.clear()

        assertEquals(theme.defaultStyle, theme.match(listOf("source.b", "string")))
    }
}
