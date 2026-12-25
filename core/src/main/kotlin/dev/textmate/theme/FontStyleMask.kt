package dev.textmate.theme

/**
 * Bitmask form of [FontStyle], used by encoded token metadata.
 *
 * Bit positions and values match vscode-textmate's `FontStyle` constants.
 * This type is separate from the [FontStyle] enum so the existing theme and
 * Compose APIs keep their set-based representation.
 */
@JvmInline
public value class FontStyleMask(public val bits: Int) {
    init {
        require(bits and INV_MASK == 0) { "FontStyleMask must fit in 4 bits, was $bits" }
    }

    /** Returns true if [style] is present in this mask. */
    public fun contains(style: FontStyle): Boolean = (bits and style.bit) != 0

    /** Converts this mask to the set representation used by [ResolvedStyle]. */
    public fun toSet(): Set<FontStyle> {
        val mask = this
        return buildSet {
            for (style in FontStyle.entries) {
                if (mask.contains(style)) add(style)
            }
        }
    }

    public companion object {
        public val NONE: FontStyleMask = FontStyleMask(0)
        public val ITALIC: FontStyleMask = FontStyleMask(1)
        public val BOLD: FontStyleMask = FontStyleMask(2)
        public val UNDERLINE: FontStyleMask = FontStyleMask(4)
        public val STRIKETHROUGH: FontStyleMask = FontStyleMask(8)

        private const val INV_MASK = 0xF.inv()

        /** Converts the set representation used by the theme API to a mask. */
        public fun fromSet(styles: Set<FontStyle>): FontStyleMask {
            var result = 0
            for (style in styles) {
                result = result or style.bit
            }
            return FontStyleMask(result)
        }
    }
}

private val FontStyle.bit: Int
    get() = when (this) {
        FontStyle.ITALIC -> FontStyleMask.ITALIC.bits
        FontStyle.BOLD -> FontStyleMask.BOLD.bits
        FontStyle.UNDERLINE -> FontStyleMask.UNDERLINE.bits
        FontStyle.STRIKETHROUGH -> FontStyleMask.STRIKETHROUGH.bits
    }
