package dev.textmate.grammar.raw

/**
 * Thrown when a TextMate XML property list grammar cannot be parsed.
 *
 * @property offset zero-based character offset in the input where parsing failed
 */
public class PlistParseException(
    message: String,
    public val offset: Int
) : RuntimeException("$message (offset $offset)")
