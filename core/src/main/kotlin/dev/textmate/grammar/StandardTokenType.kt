package dev.textmate.grammar

/**
 * The broad syntactic category of a token.
 *
 * Stored in two bits of [EncodedTokenAttributes]. The values match
 * vscode-textmate's `StandardTokenType`.
 */
public enum class StandardTokenType(internal val bits: Int) {
    OTHER(OTHER_BITS),
    COMMENT(COMMENT_BITS),
    STRING(STRING_BITS),
    REGEX(REGEX_BITS);

    internal companion object {
        fun fromBits(bits: Int): StandardTokenType = when (bits and TOKEN_TYPE_MASK) {
            OTHER_BITS -> OTHER
            COMMENT_BITS -> COMMENT
            STRING_BITS -> STRING
            else -> REGEX
        }
    }
}

private const val OTHER_BITS = 0
private const val COMMENT_BITS = 1
private const val STRING_BITS = 2
private const val REGEX_BITS = 3
private const val TOKEN_TYPE_MASK = 0x3
