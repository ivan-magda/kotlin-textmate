package dev.textmate.theme

/**
 * Top-level VS Code color theme, as loaded from a JSON theme file.
 */
public data class RawTheme(
    public val name: String? = null,
    public val include: String? = null,
    public val tokenColors: List<RawThemeSetting>? = null,
    public val settings: List<RawThemeSetting>? = null,
    public val colors: Map<String, String>? = null
)

/**
 * A single token color rule in a theme.
 *
 * [scope] is polymorphic in JSON: it can be a [String], a [List] of strings, or absent (`null`).
 * Gson deserializes a JSON string as [String] and a JSON array as [ArrayList].
 */
public data class RawThemeSetting(
    public val name: String? = null,
    public val scope: Any? = null,
    public val settings: RawThemeStyle? = null
)

public data class RawThemeStyle(
    public val foreground: String? = null,
    public val background: String? = null,
    public val fontStyle: String? = null
)
