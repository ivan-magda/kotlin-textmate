package dev.textmate.grammar

import dev.textmate.theme.FontStyle
import dev.textmate.theme.FontStyleMask

/**
 * Compact token metadata matching vscode-textmate's 32-bit layout:
 *
 * - bits 0..7: language ID (8 bits)
 * - bits 8..9: [StandardTokenType] (2 bits)
 * - bit 10: balanced brackets marker (1 bit)
 * - bits 11..14: [FontStyleMask] (4 bits)
 * - bits 15..23: foreground color index (9 bits)
 * - bits 24..31: background color index (8 bits)
 *
 * The upstream source comments describe the background as 9 bits, but its
 * mask (`0xFF000000`) only provides 8. The constants, and therefore 255 as
 * the maximum background index, are authoritative.
 */
@JvmInline
public value class EncodedTokenAttributes(public val bits: Int) {

    public val languageId: Int
        get() = (bits ushr LANGUAGE_ID_OFFSET) and LANGUAGE_ID_MAX

    public val tokenType: StandardTokenType
        get() = StandardTokenType.fromBits((bits ushr TOKEN_TYPE_OFFSET) and TOKEN_TYPE_MAX)

    public val containsBalancedBrackets: Boolean
        get() = (bits and BALANCED_BRACKETS_MASK) != 0

    public val fontStyle: FontStyleMask
        get() = FontStyleMask((bits ushr FONT_STYLE_OFFSET) and FONT_STYLE_MAX)

    public val foreground: Int
        get() = (bits ushr FOREGROUND_OFFSET) and FOREGROUND_MAX

    public val background: Int
        get() = (bits ushr BACKGROUND_OFFSET) and BACKGROUND_MAX

    /**
     * Returns a copy with the non-null fields replaced.
     *
     * A `null` argument leaves that field unchanged. An explicit zero (or
     * [FontStyleMask.NONE]) clears it. Fields that are not supplied keep their
     * current value.
     */
    public fun with(
        languageId: Int? = null,
        tokenType: StandardTokenType? = null,
        containsBalancedBrackets: Boolean? = null,
        fontStyle: FontStyleMask? = null,
        foreground: Int? = null,
        background: Int? = null
    ): EncodedTokenAttributes {
        var result = bits

        if (languageId != null) {
            require(languageId in 0..LANGUAGE_ID_MAX) {
                "languageId must be in 0..$LANGUAGE_ID_MAX, was $languageId"
            }
            result = replaceField(result, LANGUAGE_ID_MASK, languageId, LANGUAGE_ID_OFFSET)
        }
        if (tokenType != null) {
            result = replaceField(result, TOKEN_TYPE_MASK, tokenType.bits, TOKEN_TYPE_OFFSET)
        }
        if (containsBalancedBrackets != null) {
            result = if (containsBalancedBrackets) {
                result or BALANCED_BRACKETS_MASK
            } else {
                result and BALANCED_BRACKETS_MASK.inv()
            }
        }
        if (fontStyle != null) {
            result = replaceField(result, FONT_STYLE_MASK, fontStyle.bits, FONT_STYLE_OFFSET)
        }
        if (foreground != null) {
            require(foreground in 0..FOREGROUND_MAX) {
                "foreground must be in 0..$FOREGROUND_MAX, was $foreground"
            }
            result = replaceField(result, FOREGROUND_MASK, foreground, FOREGROUND_OFFSET)
        }
        if (background != null) {
            require(background in 0..BACKGROUND_MAX) {
                "background must be in 0..$BACKGROUND_MAX, was $background"
            }
            result = replaceField(result, BACKGROUND_MASK, background, BACKGROUND_OFFSET)
        }

        return EncodedTokenAttributes(result)
    }

    public companion object {
        public val EMPTY: EncodedTokenAttributes = EncodedTokenAttributes(0)

        // Kotlin value class getters have mangled JVM names. Java callers hold the raw word.
        @JvmStatic
        public fun getLanguageId(word: Int): Int = EncodedTokenAttributes(word).languageId

        @JvmStatic
        public fun getTokenType(word: Int): StandardTokenType = EncodedTokenAttributes(word).tokenType

        @JvmStatic
        public fun containsBalancedBrackets(word: Int): Boolean = EncodedTokenAttributes(word).containsBalancedBrackets

        @JvmStatic
        public fun getFontStyle(word: Int): Int = EncodedTokenAttributes(word).fontStyle.bits

        @JvmStatic
        public fun hasFontStyle(word: Int, style: FontStyle): Boolean =
            EncodedTokenAttributes(word).fontStyle.contains(style)

        @JvmStatic
        public fun getForeground(word: Int): Int = EncodedTokenAttributes(word).foreground

        @JvmStatic
        public fun getBackground(word: Int): Int = EncodedTokenAttributes(word).background

        private const val LANGUAGE_ID_OFFSET = 0
        private const val TOKEN_TYPE_OFFSET = 8
        private const val FONT_STYLE_OFFSET = 11
        private const val FOREGROUND_OFFSET = 15
        private const val BACKGROUND_OFFSET = 24

        private const val LANGUAGE_ID_MAX = 0xFF
        private const val TOKEN_TYPE_MAX = 0x3
        private const val FONT_STYLE_MAX = 0xF
        private const val FOREGROUND_MAX = FOREGROUND_COLOR_ID_MAX
        private const val BACKGROUND_MAX = BACKGROUND_COLOR_ID_MAX

        private const val LANGUAGE_ID_MASK = 0x000000FF
        private const val TOKEN_TYPE_MASK = 0x00000300
        private const val BALANCED_BRACKETS_MASK = 0x00000400
        private const val FONT_STYLE_MASK = 0x00007800
        private const val FOREGROUND_MASK = 0x00FF8000
        private const val BACKGROUND_MASK = -0x01000000
    }
}

internal const val FOREGROUND_COLOR_ID_MAX = 0x1FF
internal const val BACKGROUND_COLOR_ID_MAX = 0xFF

private fun replaceField(bits: Int, mask: Int, value: Int, offset: Int): Int =
    (bits and mask.inv()) or ((value shl offset) and mask)
