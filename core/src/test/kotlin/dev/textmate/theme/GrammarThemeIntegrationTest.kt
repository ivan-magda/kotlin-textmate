package dev.textmate.theme

import dev.textmate.grammar.EncodedTokenAttributes
import dev.textmate.grammar.Grammar
import dev.textmate.grammar.StandardTokenType
import dev.textmate.grammar.TokenMetadataConfig
import dev.textmate.grammar.raw.RawGrammar
import dev.textmate.grammar.raw.RawRule
import dev.textmate.regex.JoniOnigLib
import dev.textmate.registry.Registry
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.concurrent.Callable
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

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

    @Test
    fun `one grammar can reuse the same state for different palettes`() {
        val grammar = requireNotNull(Registry({ rawGrammar() }).loadGrammar("source.test"))
        val first = theme()
        val second = Theme.createFromRawTheme(
            RawTheme(colors = mapOf("editor.foreground" to "#112233", "editor.background" to "#445566"))
        )
        val config = TokenMetadataConfig(7).withTheme(first)
        val other = config.withTheme(second)
        val open = grammar.tokenizeLine2("/*", config = config)
        val plain = grammar.tokenizeLine("word", open.ruleStack)
        val text = grammar.tokenizeLine2("word", open.ruleStack, other)
        val word = EncodedTokenAttributes(text.tokens[1])

        assertEquals(plain.ruleStack, text.ruleStack)
        assertEquals(7, word.languageId)
        assertEquals(StandardTokenType.COMMENT, word.tokenType)
        assertEquals(FontStyleMask.NONE, word.fontStyle)
        assertEquals("#112233", second.getColor(word.foreground))
        assertEquals("#445566", second.getColor(word.background))

        val restored = grammar.tokenizeLine2("word", text.ruleStack, config)
        assertEquals("#999999", first.getColor(EncodedTokenAttributes(restored.tokens[1]).foreground))
        assertEquals(1, grammar.tokenizeLine("*/", restored.ruleStack).ruleStack.depth)
    }

    @Test
    fun `parent selectors update the foreground and can clear an inherited font style`() {
        val grammar = Grammar("source.test", rawGrammar(), JoniOnigLib())
        val theme = theme()
        val config = TokenMetadataConfig().withTheme(theme)
        val word = EncodedTokenAttributes(grammar.tokenizeLine2("word", config = config).tokens[1])
        assertEquals(FontStyleMask.BOLD, word.fontStyle)
        assertEquals("#FF0000", theme.getColor(word.foreground))
        assertEquals(theme.defaultBackgroundId, word.background)

        val inside = grammar.tokenizeLine("/*").ruleStack
        val inner = EncodedTokenAttributes(grammar.tokenizeLine2("plain", inside, config).tokens[1])
        assertEquals("#00FF00", theme.getColor(inner.foreground))
        assertEquals(FontStyleMask.NONE, inner.fontStyle)
        assertEquals("#222222", theme.getColor(inner.background))
    }

    @Test
    fun `concurrent configurations share a grammar without sharing colors or language IDs`() {
        val grammar = Grammar("source.test", rawGrammar(), JoniOnigLib())
        val state = grammar.tokenizeLine("/*").ruleStack
        val red = theme()
        val blue = Theme.createFromRawTheme(
            RawTheme(settings = listOf(RawThemeSetting(scope = "comment", settings = RawThemeStyle("#0000FF"))))
        )
        val configs = listOf(TokenMetadataConfig(1).withTheme(red), TokenMetadataConfig(2).withTheme(blue))
        val pool = Executors.newFixedThreadPool(4)
        try {
            val tasks = List(40) { index ->
                Callable {
                    val config = configs[index % 2]
                    val result = grammar.tokenizeLine2("plain x", state, config)
                    assertEquals(state, result.ruleStack)
                    result.tokens.indices.step(2).map { pos ->
                        val word = EncodedTokenAttributes(result.tokens[pos + 1])
                        word.languageId to requireNotNull(config.theme).getColor(word.foreground)
                    }
                }
            }
            val results = pool.invokeAll(tasks, 10, TimeUnit.SECONDS)
            results.forEachIndexed { index, result ->
                val expected = if (index % 2 == 0) listOf(1 to "#00FF00", 1 to "#999999") else listOf(2 to "#0000FF")
                assertEquals(expected, result.get())
            }
        } finally {
            pool.shutdownNow()
        }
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
        val grammar = Grammar(raw.scopeName, raw, JoniOnigLib())
        val result = grammar.tokenizeLine2("zzz", config = TokenMetadataConfig().withTheme(theme))
        val token = EncodedTokenAttributes(result.tokens[1])

        assertEquals("#ABCDEF", theme.getColor(token.background))
        assertEquals("#111111", theme.getColor(token.foreground))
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
        val grammar = Grammar(raw.scopeName, raw, JoniOnigLib())
        val result = grammar.tokenizeLine2("zzz", config = TokenMetadataConfig().withTheme(theme))
        val token = EncodedTokenAttributes(result.tokens[1])

        assertEquals("#222222", theme.getColor(token.background))
    }

    @Test
    fun `an unrepresentable foreground inherits the closest representable color`() {
        val rules = (1..510).map { n ->
            ParsedThemeRule("color.${n.toString().padStart(3, '0')}", null, n, null, "#%06X".format(n), null)
        }
        val theme = Theme.createFromParsedTheme(rules)
        val raw = RawGrammar("source", patterns = listOf(RawRule(match = "x", name = "color.509 color.510")))
        val grammar = Grammar(raw.scopeName, raw, JoniOnigLib())
        val result = grammar.tokenizeLine2("x", config = TokenMetadataConfig().withTheme(theme))
        assertEquals(511, EncodedTokenAttributes(result.tokens[1]).foreground)
        assertEquals(0xFF0001FE, theme.match(grammar.tokenizeLine("x").tokens.first().scopes).foreground)
    }
}
