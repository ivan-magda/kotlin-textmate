package dev.textmate.theme

import dev.textmate.grammar.EncodedTokenAttributes
import dev.textmate.grammar.Grammar
import dev.textmate.grammar.raw.RawGrammar
import dev.textmate.grammar.raw.RawRule
import dev.textmate.regex.JoniOnigLib
import dev.textmate.registry.GrammarSource
import dev.textmate.registry.Registry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GrammarThemeIntegrationTest {

    private fun rawGrammar(): RawGrammar = RawGrammar(
        scopeName = "source.test",
        patterns = listOf(
            RawRule(match = "\\bword\\b", name = "keyword.test"),
            RawRule(
                begin = "/\\*",
                end = "\\*/",
                name = "comment.test",
                patterns = listOf(
                    RawRule(match = "\\bplain\\b", name = "keyword.inner.test")
                )
            )
        )
    )

    private fun theme(): Theme = Theme.createFromRawTheme(
        RawTheme(
            name = "Integration",
            colors = mapOf(
                "editor.foreground" to "#111111",
                "editor.background" to "#222222"
            ),
            tokenColors = listOf(
                RawThemeSetting(
                    scope = "source.test",
                    settings = RawThemeStyle(foreground = "#999999", fontStyle = "italic")
                ),
                RawThemeSetting(
                    scope = "source.test keyword.test",
                    settings = RawThemeStyle(foreground = "#FF0000", fontStyle = "bold")
                ),
                RawThemeSetting(
                    scope = "source.test comment.test keyword.inner.test",
                    settings = RawThemeStyle(foreground = "#00FF00", fontStyle = "")
                )
            )
        )
    )

    private fun grammarWithTheme(theme: Theme): Grammar {
        val registry = Registry(GrammarSource { null }, JoniOnigLib(), theme)
        registry.addGrammar(rawGrammar())
        return registry.loadGrammar("source.test")
            ?: error("Grammar not found")
    }

    @Test
    fun `token metadata receives theme defaults when no rule matches scopes`() {
        val theme = Theme.createFromRawTheme(
            RawTheme(colors = mapOf("editor.foreground" to "#112233", "editor.background" to "#445566"))
        )
        val grammar = Grammar(
            rootScopeName = "source.test",
            rawGrammar = RawGrammar(scopeName = "source.test", patterns = emptyList()),
            onigLib = JoniOnigLib(),
            themeProvider = theme
        )

        val token = grammar.tokenizeLine("plain").tokens.single()
        assertEquals(FontStyleMask.NONE, token.metadata.fontStyle)
        assertEquals("#112233", theme.getColor(token.metadata.foreground))
        assertEquals("#445566", theme.getColor(token.metadata.background))
    }

    @Test
    fun `pushing scopes applies and inherits theme styles in text and binary metadata`() {
        val theme = theme()
        val grammar = grammarWithTheme(theme)

        val textToken = grammar.tokenizeLine("word").tokens.single()
        assertEquals(FontStyleMask.BOLD, textToken.metadata.fontStyle)
        assertEquals("#FF0000", theme.getColor(textToken.metadata.foreground))
        assertEquals("#222222", theme.getColor(textToken.metadata.background))

        val binary = grammar.tokenizeLine2("word").tokens
        assertEquals(0, binary.size % 2)
        val binaryMetadata = EncodedTokenAttributes(binary[1])
        assertEquals(textToken.metadata, binaryMetadata)

        val inner = grammar.tokenizeLine("/*plain*/").tokens.single {
            it.scopes.contains("keyword.inner.test")
        }
        assertEquals("#00FF00", theme.getColor(inner.metadata.foreground))
        assertEquals(FontStyleMask.NONE, inner.metadata.fontStyle)
        assertEquals("#222222", theme.getColor(inner.metadata.background))
    }

    @Test
    fun `registry theme changes affect already loaded grammars`() {
        val registry = Registry(GrammarSource { null })
        registry.addGrammar(rawGrammar())
        val grammar = registry.loadGrammar("source.test") ?: error("Grammar not found")

        val before = grammar.tokenizeLine("word").tokens.single()
        assertEquals(0, before.metadata.foreground)
        assertTrue(registry.getColorMap().isEmpty())

        val theme = theme()
        registry.setTheme(theme)

        val after = grammar.tokenizeLine("word").tokens.single()
        assertEquals("#FF0000", theme.getColor(after.metadata.foreground))
        assertEquals(theme.getColorMap(), registry.getColorMap())
    }
}

class ManyColorThemeTest {

    @Test
    fun `theme with 303 colors and a late background tokenizes within metadata range`() {
        val rules = (1..300).map { index ->
            RawThemeSetting(
                scope = "color.${index.toString().padStart(3, '0')}",
                settings = RawThemeStyle(foreground = "#%06X".format(0x100000 + index))
            )
        } + RawThemeSetting(
            scope = "overflow",
            settings = RawThemeStyle(background = "#ABCDEF")
        )
        val theme = Theme.createFromRawTheme(
            RawTheme(
                name = "ManyColors",
                colors = mapOf(
                    "editor.foreground" to "#111111",
                    "editor.background" to "#222222"
                ),
                tokenColors = rules
            )
        )
        val raw = RawGrammar(
            scopeName = "source.many",
            patterns = listOf(RawRule(match = "zzz", name = "overflow"))
        )
        val grammar = Grammar(
            rootScopeName = raw.scopeName,
            rawGrammar = raw,
            onigLib = JoniOnigLib(),
            themeProvider = theme
        )

        val token = grammar.tokenizeLine("zzz").tokens.single()

        assertEquals("#ABCDEF", theme.getColor(token.metadata.background))
        assertEquals("#111111", theme.getColor(token.metadata.foreground))
    }

    @Test
    fun `more than 255 distinct backgrounds fall back instead of failing tokenization`() {
        val rules = (1..260).map { index ->
            RawThemeSetting(
                scope = "bg.${index.toString().padStart(3, '0')}",
                settings = RawThemeStyle(background = "#%06X".format(0x200000 + index))
            )
        }
        val theme = Theme.createFromRawTheme(
            RawTheme(
                name = "TooManyBackgrounds",
                colors = mapOf(
                    "editor.foreground" to "#111111",
                    "editor.background" to "#222222"
                ),
                tokenColors = rules
            )
        )
        val raw = RawGrammar(
            scopeName = "source.many",
            patterns = listOf(RawRule(match = "zzz", name = "bg.260"))
        )
        val grammar = Grammar(
            rootScopeName = raw.scopeName,
            rawGrammar = raw,
            onigLib = JoniOnigLib(),
            themeProvider = theme
        )

        val token = grammar.tokenizeLine("zzz").tokens.single()

        assertEquals("#222222", theme.getColor(token.metadata.background))
    }
}
