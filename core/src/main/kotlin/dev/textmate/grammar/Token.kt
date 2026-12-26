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
)
