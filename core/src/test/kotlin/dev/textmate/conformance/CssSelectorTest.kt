package dev.textmate.conformance

import dev.textmate.grammar.Grammar
import dev.textmate.grammar.Token
import dev.textmate.grammar.raw.RawGrammar
import dev.textmate.grammar.raw.RawRule
import dev.textmate.regex.JoniOnigLib
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

// Reduced from vscode-css de9e6be. The two shared-names rules use the same prefix without the semicolon.
// The reference uses the original expression. Only the Joni grammar in this test splits the alternatives.
class CssSelectorTest {
    private val lib = JoniOnigLib()
    private val prefix = """(?xi)
        (?<= ^ | ^\s | ([^\:])\s | ; | [{}] | \*/
          | \\. | \\[0-9a-fA-F]{2} | \\[0-9a-fA-F]{3}
          | \\[0-9a-fA-F]{4} | \\[0-9a-fA-F]{5} | \\[0-9a-fA-F]{6}
        )"""

    @Test
    fun `selector keeps the capture before the search offset`() {
        val scanner = lib.createOnigScanner(listOf(prefix + "(?=button)"))
        fun search(line: String, offset: Int) = scanner.findNextMatchSync(lib.createOnigString(line), offset)
            ?.captureIndices?.map { it.start to it.end }

        assertEquals(listOf(2 to 2, 0 to 1), search("a button {", 1))
        assertEquals(listOf(3 to 3, 0 to 2), search("🎉 button {", 2))
        assertEquals(listOf(1 to 1, 0 to 0), search(" button {", 1))
        assertNull(search("a: button {", 1))
        assertEquals(4 to 4, search("/**/button {", 0)?.first())
        for (digits in 1..6) {
            val escape = "\\" + "1".repeat(digits)
            assertEquals(escape.length to escape.length, search(escape + "button {", 0)?.first())
        }
        assertNull(search("\\1234567button {", 0))
    }

    @Test
    fun `the same CSS rule works alone and across a style boundary`() {
        val selector = RawRule(match = prefix + "body", name = "entity.name.tag.css")
        val css = RawGrammar("source.css", patterns = listOf(selector))
        val standalone = Grammar(css.scopeName, css, lib)
        val line = "body { color: red; }"
        val tag = listOf(css.scopeName, "entity.name.tag.css")
        assertEquals(Token(0, 4, tag), standalone.tokenizeLine(line).tokens.first())

        val style = RawRule(
            begin = "<style>",
            end = "</style>",
            contentName = css.scopeName,
            patterns = listOf(RawRule(include = css.scopeName))
        )
        val host = RawGrammar("text.html.basic", patterns = listOf(style))
        val php = RawGrammar("text.html.php", patterns = listOf(RawRule(include = host.scopeName)))
        val pool = listOf(css, host, php).associateBy { it.scopeName }
        for (raw in listOf(host, php)) {
            val grammar = Grammar(raw.scopeName, raw, lib, grammarLookup = pool::get)
            val scopes = listOf(raw.scopeName) + tag
            val spaced = grammar.tokenizeLine("<style> $line</style>")
            assertEquals(Token(8, 12, scopes), spaced.tokens.firstOrNull { it.startIndex == 8 })

            val open = grammar.tokenizeLine("<style>")
            val next = grammar.tokenizeLine("$line</style>", open.ruleStack)
            assertEquals(Token(0, 4, scopes), next.tokens.first())
            assertEquals(1, next.ruleStack.depth)
            val adjacent = grammar.tokenizeLine("<style>$line</style>")
            assertEquals(listOf(grammar.scopeName, css.scopeName), adjacent.tokens.first { it.startIndex == 7 }.scopes)
        }
    }
}
