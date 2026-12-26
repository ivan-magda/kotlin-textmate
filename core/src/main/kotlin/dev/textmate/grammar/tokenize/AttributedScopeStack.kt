package dev.textmate.grammar.tokenize

import dev.textmate.grammar.BACKGROUND_COLOR_ID_MAX
import dev.textmate.grammar.EncodedTokenAttributes
import dev.textmate.grammar.FOREGROUND_COLOR_ID_MAX
import dev.textmate.grammar.Grammar
import dev.textmate.theme.StyleAttributes

/**
 * Linked list of scope names with token attributes.
 * Port of `AttributedScopeStack` from vscode-textmate `grammar.ts`.
 *
 * Carries language, token-type, and theme-derived metadata resolved while
 * scopes are pushed.
 */
public class AttributedScopeStack private constructor(
    public val parent: AttributedScopeStack?,
    public val scopePath: ScopeStack,
    public val tokenAttributes: EncodedTokenAttributes
) {
    public val scopeName: String get() = scopePath.scopeName

    public companion object {
        public fun createRoot(scopeName: String, tokenAttributes: EncodedTokenAttributes): AttributedScopeStack {
            return AttributedScopeStack(null, ScopeStack(null, scopeName), tokenAttributes)
        }

        public fun createRootAndLookUpScopeName(
            scopeName: String,
            tokenAttributes: EncodedTokenAttributes,
            grammar: Grammar
        ): AttributedScopeStack {
            val scopePath = ScopeStack(null, scopeName)
            val styleAttributes = grammar.themeProvider.themeMatch(scopePath)
            val resolved = mergeAttributes(
                tokenAttributes,
                grammar.getBasicScopeAttributes(scopeName),
                styleAttributes
            )
            return AttributedScopeStack(null, scopePath, resolved)
        }

        internal fun mergeAttributes(
            existingTokenAttributes: EncodedTokenAttributes,
            basicScopeAttributes: BasicScopeAttributes,
            styleAttributes: StyleAttributes? = null
        ): EncodedTokenAttributes {
            return existingTokenAttributes.with(
                languageId = basicScopeAttributes.languageId.takeIf { it != 0 },
                tokenType = basicScopeAttributes.tokenType,
                fontStyle = styleAttributes?.fontStyle,
                foreground = styleAttributes?.foregroundId?.takeIf { it in 1..FOREGROUND_COLOR_ID_MAX },
                background = styleAttributes?.backgroundId?.takeIf { it in 1..BACKGROUND_COLOR_ID_MAX }
            )
        }

        public fun equals(a: AttributedScopeStack?, b: AttributedScopeStack?): Boolean {
            var x = a
            var y = b
            while (true) {
                if (x === y) return true
                if (x == null && y == null) return true
                if (x == null || y == null) return false
                if (x.scopeName != y.scopeName || x.tokenAttributes != y.tokenAttributes) return false
                x = x.parent
                y = y.parent
            }
        }

        internal fun fromExtension(
            namesScopeList: AttributedScopeStack?,
            contentNameScopesList: List<AttributedScopeStackFrame>
        ): AttributedScopeStack? {
            var current = namesScopeList
            var scopeNames = namesScopeList?.scopePath

            for (frame in contentNameScopesList) {
                val pushed = ScopeStack.push(scopeNames, frame.scopeNames)
                requireNotNull(pushed) { "fromExtension: frame scopeNames must not be empty" }
                scopeNames = pushed
                current = AttributedScopeStack(current, pushed, frame.encodedTokenAttributes)
            }

            return current
        }
    }

    /**
     * Pushes a scope path onto this stack, resolving metadata and theme styles through [grammar].
     * [scopePath] may be null (returns this), a single scope, or space-separated scopes.
     */
    public fun pushAttributed(scopePath: String?, grammar: Grammar): AttributedScopeStack {
        return pushAttributed(
            scopePath,
            getBasicScopeAttributes = { grammar.getBasicScopeAttributes(it) },
            themeMatch = { grammar.themeProvider.themeMatch(it) }
        )
    }

    internal fun pushAttributed(
        scopePath: String?,
        getBasicScopeAttributes: (String) -> BasicScopeAttributes
    ): AttributedScopeStack {
        return pushAttributed(scopePath, getBasicScopeAttributes) { null }
    }

    private fun pushAttributed(
        scopePath: String?,
        getBasicScopeAttributes: (String) -> BasicScopeAttributes,
        themeMatch: (ScopeStack) -> StyleAttributes?
    ): AttributedScopeStack {
        return when {
            scopePath == null -> this
            !scopePath.contains(' ') -> pushSingle(scopePath, getBasicScopeAttributes, themeMatch)
            else -> {
                var result = this
                for (scope in scopePath.split(' ')) {
                    result = result.pushSingle(scope, getBasicScopeAttributes, themeMatch)
                }
                result
            }
        }
    }

    private fun pushSingle(
        scopeName: String,
        getBasicScopeAttributes: (String) -> BasicScopeAttributes,
        themeMatch: (ScopeStack) -> StyleAttributes?
    ): AttributedScopeStack {
        val newPath = this.scopePath.push(scopeName)
        val metadata = mergeAttributes(
            tokenAttributes,
            getBasicScopeAttributes(scopeName),
            themeMatch(newPath)
        )
        return AttributedScopeStack(this, newPath, metadata)
    }

    public fun getScopeNames(): List<String> {
        return scopePath.getSegments()
    }

    internal fun getExtensionIfDefined(base: AttributedScopeStack?): List<AttributedScopeStackFrame>? {
        val result = mutableListOf<AttributedScopeStackFrame>()
        var self: AttributedScopeStack? = this

        while (self != null && self !== base) {
            val scopeNames = self.scopePath.getExtensionIfDefined(self.parent?.scopePath)
                ?: return null
            result.add(AttributedScopeStackFrame(self.tokenAttributes, scopeNames))
            self = self.parent
        }

        return if (self === base) result.reversed() else null
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is AttributedScopeStack) return false
        return equals(this, other)
    }

    override fun hashCode(): Int {
        var hash = 0
        var item: AttributedScopeStack? = this
        while (item != null) {
            hash = 31 * hash + item.scopeName.hashCode()
            hash = 31 * hash + item.tokenAttributes.bits
            item = item.parent
        }
        return hash
    }

    override fun toString(): String {
        return getScopeNames().joinToString(" ")
    }
}

internal data class AttributedScopeStackFrame(
    val encodedTokenAttributes: EncodedTokenAttributes,
    val scopeNames: List<String>
)
