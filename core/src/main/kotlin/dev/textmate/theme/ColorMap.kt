package dev.textmate.theme

import dev.textmate.grammar.BACKGROUND_COLOR_ID_MAX

/** Assign one-based IDs as colors enter the theme. Slot zero represents an unset color. */
internal class ColorMap {
    private val colors = mutableListOf("")
    private val ids = mutableMapOf<String, Int>()

    fun getId(color: String?): Int {
        if (color == null) return 0
        val normalized = color.uppercase()
        return ids.getOrPut(normalized) {
            colors.add(normalized)
            colors.lastIndex
        }
    }

    fun getColorMap(): List<String> = colors.toList()

    companion object {
        /** Follow vscode-textmate's allocation order unless a background would overflow its eight bits. */
        fun forRules(foreground: String, background: String, rules: List<ParsedThemeRule>): ColorMap {
            val colors = ColorMap()
            colors.getId(foreground)
            colors.getId(background)
            for (rule in rules) {
                colors.getId(rule.foreground)
                if (colors.getId(rule.background) > BACKGROUND_COLOR_ID_MAX) {
                    return reserveBackgrounds(foreground, background, rules)
                }
            }
            return colors
        }

        private fun reserveBackgrounds(foreground: String, background: String, rules: List<ParsedThemeRule>): ColorMap {
            val colors = ColorMap()
            colors.getId(background)
            for (rule in rules) {
                if (colors.ids.size == BACKGROUND_COLOR_ID_MAX) break
                colors.getId(rule.background)
            }
            // Keep the rest of the nine-bit range for text. Allocate excess backgrounds
            // during trie insertion, so they remain available to the full ARGB resolver.
            colors.getId(foreground)
            for (rule in rules) colors.getId(rule.foreground)
            return colors
        }
    }
}
