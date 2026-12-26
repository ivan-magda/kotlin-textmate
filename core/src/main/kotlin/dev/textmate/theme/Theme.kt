package dev.textmate.theme

import dev.textmate.grammar.tokenize.ScopeStack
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
public data class ParsedThemeRule(
    public val scope: String,
    public val parentScopes: List<String>?,
    public val index: Int,
    public val fontStyle: FontStyleMask?,
    public val foreground: String?,
    public val background: String?
)

/**
 * A compiled theme that resolves TextMate scope stacks to styles.
 * Port of `Theme` from vscode-textmate `theme.ts`.
 */
public class Theme internal constructor(
    public val name: String,
    private val colorMap: ColorMap,
    private val defaults: StyleAttributes,
    private val root: ThemeTrieElement
) : ThemeProvider {

    private val cachedMatchRoot = ConcurrentHashMap<String, List<ThemeTrieElementRule>>()

    /** Backwards-compatible ARGB default style derived from [getDefaults]. */
    public val defaultStyle: ResolvedStyle = ResolvedStyle(
        foreground = resolveColorId(defaults.foregroundId, defaults.foregroundId),
        background = resolveColorId(defaults.backgroundId, defaults.backgroundId),
        fontStyle = (defaults.fontStyle ?: FontStyleMask.NONE).toSet()
    )

    public companion object {
        public fun createFromRawTheme(source: RawTheme?, colorMap: List<String>? = null): Theme =
            createFromParsedTheme(parseTheme(source), colorMap, source?.name.orEmpty())

        public fun createFromParsedTheme(
            source: List<ParsedThemeRule>,
            colorMap: List<String>? = null,
            name: String = ""
        ): Theme = resolveParsedThemeRules(source, colorMap, name)
    }

    public fun getColorMap(): List<String> = colorMap.getColorMap()

    public fun getColor(colorId: Int): String? = colorMap.getColor(colorId)

    override fun getDefaults(): StyleAttributes = defaults

    override fun themeMatch(scopePath: ScopeStack): StyleAttributes? = match(scopePath)

    /**
     * Resolves the theme rule for [scopePath]. Returns defaults for a null path
     * and an attribute set with unset fields when no rule matches the leaf scope.
     */
    public fun match(scopePath: ScopeStack?): StyleAttributes? =
        if (scopePath == null) {
            defaults
        } else {
            val scopeName = scopePath.scopeName
            val matchingTrieElements = cachedMatchRoot.computeIfAbsent(scopeName) {
                root.match(scopeName)
            }
            matchingTrieElements.firstOrNull { rule ->
                scopePathMatchesParentScopes(scopePath.parent, rule.parentScopes)
            }?.let { rule ->
                StyleAttributes(
                    fontStyle = rule.fontStyle,
                    foregroundId = rule.foreground,
                    backgroundId = rule.background
                )
            }
        }

    /**
     * Compatibility resolver that returns fully resolved ARGB colors for a
     * complete scope stack, simulating sequential scope pushes like tokenization.
     */
    public fun match(scopes: List<String>): ResolvedStyle {
        if (scopes.isEmpty()) return defaultStyle

        var foregroundId = defaults.foregroundId
        var backgroundId = defaults.backgroundId
        var fontStyle = defaults.fontStyle ?: FontStyleMask.NONE
        var path: ScopeStack? = null

        for (scope in scopes) {
            path = path?.push(scope) ?: ScopeStack(null, scope)
            val style = match(path) ?: continue
            style.fontStyle?.let { fontStyle = it }
            if (style.foregroundId != 0) foregroundId = style.foregroundId
            if (style.backgroundId != 0) backgroundId = style.backgroundId
        }

        return ResolvedStyle(
            foreground = resolveColorId(foregroundId, defaults.foregroundId),
            background = resolveColorId(backgroundId, defaults.backgroundId),
            fontStyle = fontStyle.toSet()
        )
    }

    private fun resolveColorId(colorId: Int, fallbackId: Int): Long {
        val hex = colorMap.getColor(colorId)
            ?: colorMap.getColor(fallbackId)
            ?: "#000000"
        return parseHexColor(hex) ?: FALLBACK_COLOR_ARGB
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

private const val DEFAULT_THEME_RULE_INDEX = -1
private const val FALLBACK_COLOR_ARGB = 0xFF000000L

private fun resolveParsedThemeRules(
    parsedThemeRules: List<ParsedThemeRule>,
    colorMap: List<String>?,
    name: String
): Theme {
    val sortedRules = parsedThemeRules.sortedWith(::compareParsedRules)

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

    val resolvedColorMap = ColorMap(colorMap)
    val defaults = StyleAttributes(
        fontStyle = defaultFontStyle,
        foregroundId = resolvedColorMap.getId(defaultForeground),
        backgroundId = resolvedColorMap.getId(defaultBackground)
    )

    // Background IDs are stored in 8 bits, while foreground IDs get 9 bits.
    // Register backgrounds first so a large theme's backgrounds stay in range
    // even when many foreground colors are defined.
    for (index in ruleIndex until sortedRules.size) {
        sortedRules[index].background?.let { resolvedColorMap.getId(it) }
    }

    val root = ThemeTrieElement(
        ThemeTrieElementRule(
            scopeDepth = 0,
            parentScopes = emptyList(),
            fontStyle = null,
            foreground = 0,
            background = 0
        )
    )

    for (index in ruleIndex until sortedRules.size) {
        val rule = sortedRules[index]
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

/**
 * Compatibility wrapper for parent-scope matching with an outermost-to-innermost
 * stack and innermost-first patterns.
 */
internal fun matchesParentScopes(parentStack: List<String>, parentPatterns: List<String>): Boolean =
    parentPatterns.isEmpty() ||
        (ScopeStack.push(null, parentStack)?.let { scopePathMatchesParentScopes(it, parentPatterns) } == true)
