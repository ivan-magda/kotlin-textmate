package dev.textmate.theme

/**
 * A resolved rule stored in the theme trie.
 * Port of `ThemeTrieElementRule` from vscode-textmate `theme.ts`.
 */
internal class ThemeTrieElementRule(
    var scopeDepth: Int,
    val parentScopes: List<String>,
    var fontStyle: FontStyleMask?,
    var foreground: Int,
    var background: Int
) {
    fun clone(): ThemeTrieElementRule = ThemeTrieElementRule(
        scopeDepth = scopeDepth,
        parentScopes = parentScopes,
        fontStyle = fontStyle,
        foreground = foreground,
        background = background
    )

    fun acceptOverwrite(scopeDepth: Int, style: StyleAttributes) {
        if (this.scopeDepth <= scopeDepth) {
            this.scopeDepth = scopeDepth
        }
        if (style.fontStyle != null) {
            this.fontStyle = style.fontStyle
        }
        if (style.foregroundId != 0) {
            this.foreground = style.foregroundId
        }
        if (style.backgroundId != 0) {
            this.background = style.backgroundId
        }
    }
}

/**
 * Trie node matching dotted scope names and retaining parent-scoped rules.
 * Port of `ThemeTrieElement` from vscode-textmate `theme.ts`.
 */
internal class ThemeTrieElement(
    private val mainRule: ThemeTrieElementRule,
    private val rulesWithParentScopes: MutableList<ThemeTrieElementRule> = mutableListOf(),
    private val children: MutableMap<String, ThemeTrieElement> = mutableMapOf()
) {
    fun match(scope: String): List<ThemeTrieElementRule> {
        if (scope.isNotEmpty()) {
            val dotIndex = scope.indexOf('.')
            val head: String
            val tail: String
            if (dotIndex == -1) {
                head = scope
                tail = ""
            } else {
                head = scope.substring(0, dotIndex)
                tail = scope.substring(dotIndex + 1)
            }

            children[head]?.let { return it.match(tail) }
        }

        val rules = mutableListOf<ThemeTrieElementRule>()
        rules.addAll(rulesWithParentScopes)
        rules.add(mainRule)
        rules.sortWith(::compareSpecificity)
        return rules
    }

    fun insert(
        scopeDepth: Int,
        scope: String,
        parentScopes: List<String>?,
        style: StyleAttributes
    ) {
        if (scope.isEmpty()) {
            doInsertHere(scopeDepth, parentScopes, style)
            return
        }

        val dotIndex = scope.indexOf('.')
        val head: String
        val tail: String
        if (dotIndex == -1) {
            head = scope
            tail = ""
        } else {
            head = scope.substring(0, dotIndex)
            tail = scope.substring(dotIndex + 1)
        }

        val child = children.getOrPut(head) {
            ThemeTrieElement(
                mainRule = mainRule.clone(),
                rulesWithParentScopes = rulesWithParentScopes.mapTo(mutableListOf()) { it.clone() }
            )
        }
        child.insert(scopeDepth + 1, tail, parentScopes, style)
    }

    private fun doInsertHere(
        scopeDepth: Int,
        parentScopes: List<String>?,
        style: StyleAttributes
    ) {
        if (parentScopes == null) {
            mainRule.acceptOverwrite(scopeDepth, style)
            return
        }

        for (rule in rulesWithParentScopes) {
            if (rule.parentScopes == parentScopes) {
                rule.acceptOverwrite(scopeDepth, style)
                return
            }
        }

        rulesWithParentScopes.add(
            ThemeTrieElementRule(
                scopeDepth = scopeDepth,
                parentScopes = parentScopes,
                fontStyle = style.fontStyle ?: mainRule.fontStyle,
                foreground = if (style.foregroundId != 0) style.foregroundId else mainRule.foreground,
                background = if (style.backgroundId != 0) style.backgroundId else mainRule.background
            )
        )
    }

    private companion object {
        /**
         * Sorts rules from most to least specific, matching TextMate's scope
         * selector ranking and vscode-textmate's `_cmpBySpecificity`.
         */
        fun compareSpecificity(a: ThemeTrieElementRule, b: ThemeTrieElementRule): Int {
            val depthDiff = b.scopeDepth - a.scopeDepth
            if (depthDiff != 0) {
                return depthDiff
            }

            var aParentIndex = 0
            var bParentIndex = 0
            var parentDiff: Int? = null
            while (parentDiff == null) {
                if (aParentIndex < a.parentScopes.size && a.parentScopes[aParentIndex] == ">") {
                    aParentIndex++
                }
                if (bParentIndex < b.parentScopes.size && b.parentScopes[bParentIndex] == ">") {
                    bParentIndex++
                }

                if (aParentIndex >= a.parentScopes.size || bParentIndex >= b.parentScopes.size) {
                    break
                }

                val parentScopeLengthDiff =
                    b.parentScopes[bParentIndex].length - a.parentScopes[aParentIndex].length
                if (parentScopeLengthDiff != 0) {
                    parentDiff = parentScopeLengthDiff
                } else {
                    aParentIndex++
                    bParentIndex++
                }
            }

            return parentDiff ?: (b.parentScopes.size - a.parentScopes.size)
        }
    }
}
