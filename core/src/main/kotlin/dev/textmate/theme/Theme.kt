package dev.textmate.theme

import dev.textmate.grammar.tokenize.ScopeStack
import java.util.Collections
import java.util.concurrent.ConcurrentHashMap

public enum class FontStyle { ITALIC, BOLD, UNDERLINE, STRIKETHROUGH }

public data class ResolvedStyle(
    public val foreground: Long,
    public val background: Long,
    public val fontStyle: Set<FontStyle>
)

/**
 * A parsed theme rule before resolution into the theme trie.
 *
 * [foreground] and [background] are raw hex color strings, or null when absent.
 * A null [fontStyle] means the rule did not specify a font style.
 */
internal data class ParsedThemeRule(
    val scope: String,
    val parentScopes: List<String>?,
    val index: Int,
    val fontStyle: FontStyleMask?,
    val foreground: String?,
    val background: String?
)

/**
 * A compiled theme that resolves TextMate scope stacks to styles.
 * Port of `Theme` from vscode-textmate `theme.ts`.
 */
public class Theme private constructor(
    public val name: String,
    colorMap: ColorMap,
    private val defaults: StyleAttributes,
    private val root: ThemeTrieElement
) {

    private val palette = Collections.unmodifiableList(colorMap.getColorMap())
    private val argb = LongArray(palette.size) { parseHexColor(palette[it]) ?: FALLBACK_COLOR_ARGB }
    private val cachedMatchRoot = ConcurrentHashMap<String, List<ThemeTrieElementRule>>()

    /** Palette index of the default editor background. */
    public val defaultBackgroundId: Int get() = defaults.backgroundId

    /** Style for an empty scope stack. */
    public val defaultStyle: ResolvedStyle = ResolvedStyle(
        foreground = argb[defaults.foregroundId],
        background = argb[defaults.backgroundId],
        fontStyle = (defaults.fontStyle ?: FontStyleMask.NONE).toSet()
    )

    internal companion object {
        @JvmSynthetic
        fun createFromRawTheme(source: RawTheme?): Theme =
            createFromParsedTheme(parseTheme(source), source?.name.orEmpty())

        @JvmSynthetic
        fun createFromParsedTheme(
            source: List<ParsedThemeRule>,
            name: String = ""
        ): Theme {
            val sortedRules = source.sortedWith(::compareParsedRules)

            var defaultFontStyle = FontStyleMask.NONE
            var defaultForeground = "#000000"
            var defaultBackground = "#FFFFFF"

            var ruleIndex = 0
            while (ruleIndex < sortedRules.size && sortedRules[ruleIndex].scope.isEmpty()) {
                val incomingDefaults = sortedRules[ruleIndex++]
                incomingDefaults.fontStyle?.let { defaultFontStyle = it }
                incomingDefaults.foreground?.let { defaultForeground = it }
                incomingDefaults.background?.let { defaultBackground = it }
            }

            val rules = sortedRules.subList(ruleIndex, sortedRules.size)
            val resolvedColorMap = ColorMap.forRules(defaultForeground, defaultBackground, rules)
            val defaults = StyleAttributes(
                fontStyle = defaultFontStyle,
                foregroundId = resolvedColorMap.getId(defaultForeground),
                backgroundId = resolvedColorMap.getId(defaultBackground)
            )

            val root = ThemeTrieElement(
                ThemeTrieElementRule(
                    scopeDepth = 0,
                    parentScopes = emptyList(),
                    style = StyleAttributes(fontStyle = null, foregroundId = 0, backgroundId = 0)
                )
            )

            for (rule in rules) {
                root.insert(
                    scopeDepth = 0,
                    scope = rule.scope,
                    parentScopes = rule.parentScopes,
                    style = StyleAttributes(
                        fontStyle = rule.fontStyle,
                        foregroundId = resolvedColorMap.getId(rule.foreground),
                        backgroundId = resolvedColorMap.getId(rule.background)
                    )
                )
            }

            return Theme(name, resolvedColorMap, defaults, root)
        }
    }

    /**
     * Read-only palette indexed by the color IDs in packed tokens. Slot zero is empty.
     * Colors keep the CSS forms #RGB, #RGBA, #RRGGBB or #RRGGBBAA, with alpha last.
     */
    public fun getColorMap(): List<String> = palette

    /** Returns a CSS color from [getColorMap], or null for the reserved ID zero and unknown IDs. */
    public fun getColor(colorId: Int): String? = palette.getOrNull(colorId)?.takeIf { it.isNotEmpty() }

    @JvmSynthetic
    internal fun getDefaults(): StyleAttributes = defaults

    /** A leaf contributes only its own attributes. Every trie node has an unconditional fallback. */
    @JvmSynthetic
    internal fun match(scopePath: ScopeStack?): StyleAttributes {
        if (scopePath == null) return defaults
        val scopeName = scopePath.scopeName
        val candidates = cachedMatchRoot[scopeName] ?: root.match(scopeName).let { resolved ->
            cachedMatchRoot.putIfAbsent(scopeName, resolved) ?: resolved
        }
        return candidates.first { rule ->
            scopePathMatchesParentScopes(scopePath.parent, rule.parentScopes)
        }.style
    }

    /** Resolves a full scope path to ARGB colors, including colors outside the packed ID range. */
    public fun match(scopes: List<String>): ResolvedStyle {
        if (scopes.isEmpty()) return defaultStyle

        var foregroundId = defaults.foregroundId
        var backgroundId = defaults.backgroundId
        var fontStyle = defaults.fontStyle ?: FontStyleMask.NONE
        var path: ScopeStack? = null

        for (scope in scopes) {
            path = path?.push(scope) ?: ScopeStack(null, scope)
            val style = match(path)
            style.fontStyle?.let { fontStyle = it }
            if (style.foregroundId != 0) foregroundId = style.foregroundId
            if (style.backgroundId != 0) backgroundId = style.backgroundId
        }

        return ResolvedStyle(
            foreground = argb[foregroundId],
            background = argb[backgroundId],
            fontStyle = fontStyle.toSet()
        )
    }
}

internal fun parseTheme(source: RawTheme?): List<ParsedThemeRule> {
    if (source == null) return emptyList()

    val result = mutableListOf<ParsedThemeRule>()
    val editorForeground = source.colors?.get("editor.foreground")?.takeIf(::isValidHexColor)
    val editorBackground = source.colors?.get("editor.background")?.takeIf(::isValidHexColor)
    if (editorForeground != null || editorBackground != null) {
        result.add(
            ParsedThemeRule(
                scope = "",
                parentScopes = null,
                index = DEFAULT_THEME_RULE_INDEX,
                fontStyle = null,
                foreground = editorForeground,
                background = editorBackground
            )
        )
    }

    val settings = source.tokenColors ?: source.settings
    if (settings != null) {
        for ((index, entry) in settings.withIndex()) {
            appendSettingRules(entry, index, result)
        }
    }
    return result
}

private fun appendSettingRules(
    entry: RawThemeSetting,
    index: Int,
    result: MutableList<ParsedThemeRule>
) {
    val style = entry.settings ?: return
    val fontStyle = parseFontStyleMask(style.fontStyle)
    val foreground = style.foreground?.takeIf(::isValidHexColor)
    val background = style.background?.takeIf(::isValidHexColor)

    for (scopeStr in parseScopeField(entry.scope)) {
        val parts = scopeStr.trim().split(" ")
        val leaf = parts.last()
        val parents = if (parts.size > 1) parts.dropLast(1).reversed() else null

        result.add(
            ParsedThemeRule(
                scope = leaf,
                parentScopes = parents,
                index = index,
                fontStyle = fontStyle,
                foreground = foreground,
                background = background
            )
        )
    }
}

internal const val DEFAULT_THEME_RULE_INDEX = -1
private const val FALLBACK_COLOR_ARGB = 0xFF000000L

private fun compareParsedRules(a: ParsedThemeRule, b: ParsedThemeRule): Int {
    val scopeComparison = a.scope.compareTo(b.scope)
    return if (scopeComparison != 0) {
        scopeComparison
    } else {
        compareStringLists(a.parentScopes, b.parentScopes)
            .takeIf { it != 0 }
            ?: (a.index - b.index)
    }
}

private fun compareStringLists(a: List<String>?, b: List<String>?): Int = when {
    a == null && b == null -> 0
    a == null -> -1
    b == null -> 1
    a.size != b.size -> a.size - b.size
    else -> {
        var comparison = 0
        for (index in a.indices) {
            comparison = a[index].compareTo(b[index])
            if (comparison != 0) break
        }
        comparison
    }
}

/**
 * Returns true if [scopeName] matches [pattern]: either exact match
 * or [scopeName] starts with [pattern] followed by a dot.
 */
internal fun matchesScope(scopeName: String, pattern: String): Boolean {
    if (scopeName == pattern) return true
    return scopeName.startsWith(pattern) &&
        scopeName.length > pattern.length &&
        scopeName[pattern.length] == '.'
}

/**
 * Port of `_scopePathMatchesParentScopes` from vscode-textmate `theme.ts`.
 * [parentScopes] are ordered innermost first and may contain `>` child combinators.
 */
internal fun scopePathMatchesParentScopes(
    scopePath: ScopeStack?,
    parentScopes: List<String>
): Boolean {
    if (parentScopes.isEmpty()) return true

    var path = scopePath
    var index = 0
    var valid = true
    while (valid && index < parentScopes.size) {
        var pattern = parentScopes[index]
        var scopeMustMatch = false

        if (pattern == ">") {
            if (index == parentScopes.lastIndex) {
                valid = false
                continue
            }
            pattern = parentScopes[++index]
            scopeMustMatch = true
        }

        while (path != null && !matchesScope(path.scopeName, pattern)) {
            if (scopeMustMatch) {
                valid = false
                break
            }
            path = path.parent
        }

        if (!valid || path == null) {
            valid = false
        } else {
            path = path.parent
            index++
        }
    }
    return valid
}
