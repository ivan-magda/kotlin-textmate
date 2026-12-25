package dev.textmate.theme

/**
 * Theme style resolved for a scope path.
 *
 * A null [fontStyle] means the matched rule did not set a font style, so an
 * enclosing style is retained. [FontStyleMask.NONE] explicitly clears it.
 * Color IDs of 0 likewise mean "not set" and refer to [ColorMap].
 */
public data class StyleAttributes(
    public val fontStyle: FontStyleMask?,
    public val foregroundId: Int,
    public val backgroundId: Int
)
