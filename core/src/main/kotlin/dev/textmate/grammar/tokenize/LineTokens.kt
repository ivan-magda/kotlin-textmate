package dev.textmate.grammar.tokenize

import dev.textmate.grammar.Token
import dev.textmate.grammar.TokenMetadataConfig

/** One accumulator per line, shared by the main loop and nested captures. */
internal sealed class LineTokens {
    private var lastEnd = 0

    fun produce(stack: StateStackImpl, endIndex: Int) {
        produceFromScopes(stack.contentNameScopesList, endIndex)
    }

    fun produceFromScopes(scopesList: AttributedScopeStack?, endIndex: Int) {
        if (endIndex <= lastEnd) return
        append(scopesList?.scopePath, lastEnd, endIndex)
        lastEnd = endIndex
    }

    protected abstract fun append(scopes: ScopeStack?, startIndex: Int, endIndex: Int)
}

internal class TextLineTokens : LineTokens() {
    private val tokens = mutableListOf<Token>()

    override fun append(scopes: ScopeStack?, startIndex: Int, endIndex: Int) {
        tokens.add(Token(startIndex, endIndex, scopes?.getSegments().orEmpty()))
    }

    fun getResult(stack: StateStackImpl, lineLength: Int): List<Token> {
        // Drop a token covering only the synthetic newline.
        if (tokens.lastOrNull()?.startIndex == lineLength - 1) tokens.removeAt(tokens.lastIndex)
        if (tokens.isEmpty()) append(stack.contentNameScopesList?.scopePath, 0, lineLength)
        return tokens.toList()
    }
}

internal class BinaryLineTokens(lineText: String, config: TokenMetadataConfig) : LineTokens() {
    private val metadata = LineMetadata(config)
    private val lineLength = lineText.length
    private val mergeAdjacent = !containsRtl(lineText)
    private var pairs = IntArray(INITIAL_CAPACITY)
    private var size = 0

    override fun append(scopes: ScopeStack?, startIndex: Int, endIndex: Int) {
        if (startIndex == lineLength) return // Only the synthetic newline remains.
        val word = metadata.resolve(scopes).bits
        if (mergeAdjacent && size != 0 && pairs[size - 1] == word) return
        if (size == pairs.size) pairs = pairs.copyOf(size * 2)
        pairs[size++] = startIndex
        pairs[size++] = word
    }

    fun getResult(stack: StateStackImpl): IntArray = when {
        size == 0 -> intArrayOf(0, metadata.resolve(stack.contentNameScopesList?.scopePath).bits)
        size == pairs.size -> pairs
        else -> pairs.copyOf(size)
    }

    private companion object {
        const val INITIAL_CAPACITY = 16
    }
}
