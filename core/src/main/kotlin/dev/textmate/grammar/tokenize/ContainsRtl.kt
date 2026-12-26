package dev.textmate.grammar.tokenize

/**
 * Returns true when [text] contains a Unicode character with bidirectional
 * class R (right-to-left) or AL (right-to-left Arabic).
 *
 * Mirrors vscode-textmate's `containsRTL` guard, which disables merging
 * consecutive binary tokens with equal metadata on RTL lines.
 */
internal fun containsRtl(text: String): Boolean {
    var index = 0
    while (index < text.length) {
        val codePoint = text.codePointAt(index)
        when (Character.getDirectionality(codePoint)) {
            Character.DIRECTIONALITY_RIGHT_TO_LEFT,
            Character.DIRECTIONALITY_RIGHT_TO_LEFT_ARABIC -> return true
        }
        index += Character.charCount(codePoint)
    }
    return false
}
