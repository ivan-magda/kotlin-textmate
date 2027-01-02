package dev.textmate.compose

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import dev.textmate.grammar.Grammar
import dev.textmate.grammar.TokenizeLineResult
import dev.textmate.grammar.tokenize.StateStack
import dev.textmate.theme.FontStyle
import dev.textmate.theme.ResolvedStyle
import dev.textmate.theme.Theme
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import androidx.compose.ui.text.font.FontStyle as ComposeFontStyle

public class CodeHighlighter(
    private val grammar: Grammar,
    private val theme: Theme,
    private val timeLimit: Duration
) {
    public constructor(grammar: Grammar, theme: Theme) : this(grammar, theme, DEFAULT_TIME_LIMIT)

    public companion object {
        public val DEFAULT_TIME_LIMIT: Duration = 500.milliseconds
    }

    /**
     * Preserves [code] verbatim, leaving LF, CR and CRLF separators unstyled.
     * Android text layout may display a lone CR without a visible line break.
     */
    public fun highlight(code: String): AnnotatedString {
        val builder = AnnotatedString.Builder(code)
        var lineStart = 0
        var prevState: StateStack? = null

        for (line in code.lineSequence()) {
            val result = grammar.tokenizeLine(line, prevState, timeLimit)
            prevState = nextPrevState(prevState, result)

            for (token in result.tokens) {
                val start = token.startIndex.coerceIn(0, line.length)
                val end = token.endIndex.coerceIn(0, line.length)
                if (start >= end) continue

                val style = theme.match(token.scopes)
                builder.addStyle(toSpanStyle(style), lineStart + start, lineStart + end)
            }

            lineStart += line.length
            if (lineStart < code.length) {
                lineStart += if (code.startsWith("\r\n", lineStart)) 2 else 1
            }
        }

        return builder.toAnnotatedString()
    }

    private fun toSpanStyle(style: ResolvedStyle): SpanStyle {
        val hasUnderline = FontStyle.UNDERLINE in style.fontStyle
        val hasStrikethrough = FontStyle.STRIKETHROUGH in style.fontStyle
        val textDecoration = when {
            hasUnderline && hasStrikethrough -> TextDecoration.Underline + TextDecoration.LineThrough
            hasUnderline -> TextDecoration.Underline
            hasStrikethrough -> TextDecoration.LineThrough
            else -> null
        }

        return SpanStyle(
            color = style.foreground.toComposeColor(),
            fontWeight = if (FontStyle.BOLD in style.fontStyle) FontWeight.Bold else null,
            fontStyle = if (FontStyle.ITALIC in style.fontStyle) ComposeFontStyle.Italic else null,
            textDecoration = textDecoration
        )
    }
}

internal fun nextPrevState(
    prevState: StateStack?,
    result: TokenizeLineResult
): StateStack? = if (result.stoppedEarly) prevState else result.ruleStack
