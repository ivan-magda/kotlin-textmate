package dev.textmate.theme

import dev.textmate.grammar.tokenize.ScopeStack

/**
 * Provides theme styles to the tokenizer while scopes are pushed.
 * Port of `IThemeProvider` from vscode-textmate `grammar.ts`.
 */
public interface ThemeProvider {
    public fun themeMatch(scopePath: ScopeStack): StyleAttributes?

    public fun getDefaults(): StyleAttributes
}

internal val NO_THEME_DEFAULTS: StyleAttributes = StyleAttributes(
    fontStyle = FontStyleMask.NONE,
    foregroundId = 0,
    backgroundId = 0
)

internal object NoThemeProvider : ThemeProvider {
    override fun themeMatch(scopePath: ScopeStack): StyleAttributes? = null

    override fun getDefaults(): StyleAttributes = NO_THEME_DEFAULTS
}
