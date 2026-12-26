package dev.textmate.grammar

import dev.textmate.grammar.tokenize.StateStack

public data class Token(
    public val startIndex: Int,
    public val endIndex: Int,
    public val scopes: List<String>
)

/**
 * Result of text tokenization.
 *
 * [stoppedEarly] is true when tokenization hit its time limit. The returned
 * rule stack then reflects the state at the cutoff, not the state after
 * processing the whole line. Tokens still cover the whole line: the remaining
 * text uses the scope at the cutoff.
 */
public data class TokenizeLineResult @JvmOverloads constructor(
    public val tokens: List<Token>,
    public val ruleStack: StateStack,
    public val stoppedEarly: Boolean = false
) {
    // Keep the JVM copy and copy$default signatures used by clients compiled before stoppedEarly.
    @PublishedApi
    @JvmName("copy")
    internal fun legacyCopy(
        tokens: List<Token> = this.tokens,
        ruleStack: StateStack = this.ruleStack
    ): TokenizeLineResult = copy(tokens, ruleStack, stoppedEarly)
}

/**
 * Result of binary tokenization.
 *
 * [tokens] stores pairs of `(startIndex, encoded metadata)` using the layout of
 * [EncodedTokenAttributes]. The array always has an even length. Token ends are
 * implicit: each token ends at the next token's start index, or at the original
 * line length for the last token.
 *
 * The caller owns the array. [stoppedEarly] means that [ruleStack] represents the cutoff.
 * The remaining text uses the scope at that point, just as in [TokenizeLineResult].
 */
public class TokenizeLineResult2(
    public val tokens: IntArray,
    public val ruleStack: StateStack,
    public val stoppedEarly: Boolean
)
