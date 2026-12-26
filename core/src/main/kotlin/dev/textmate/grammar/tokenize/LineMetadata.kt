package dev.textmate.grammar.tokenize

import dev.textmate.grammar.EncodedTokenAttributes
import dev.textmate.grammar.TokenMetadataConfig

/**
 * Resolves one line's binary output without storing presentation data in the parser state.
 * At each depth keep the last scope and its inherited word before selector overrides.
 */
internal class LineMetadata(private val config: TokenMetadataConfig) {
    private var path = arrayOfNulls<ScopeStack>(INITIAL_CAPACITY)
    private var words = IntArray(INITIAL_CAPACITY).apply { this[0] = config.defaults.bits }
    private var lastDepth = 0

    fun resolve(leaf: ScopeStack?): EncodedTokenAttributes {
        val depth = leaf?.depth ?: 0
        if (depth >= path.size) {
            val capacity = maxOf(depth + 1, path.size * 2)
            path = path.copyOf(capacity)
            words = words.copyOf(capacity)
        }
        if (lastDepth > depth) path.fill(null, depth + 1, lastDepth + 1)
        lastDepth = depth

        // Identity of an immutable node also identifies its entire parent chain.
        var scope = leaf
        while (scope != null && path[scope.depth] !== scope) {
            path[scope.depth] = scope
            scope = scope.parent
        }
        val sharedDepth = scope?.depth ?: 0
        var word = EncodedTokenAttributes(words[sharedDepth])
        for (index in sharedDepth + 1..depth) {
            word = config.merge(word, checkNotNull(path[index]))
            words[index] = word.bits
        }
        return config.applyOverrides(word, leaf)
    }

    private companion object {
        const val INITIAL_CAPACITY = 8
    }
}
