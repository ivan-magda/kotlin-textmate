package dev.textmate.grammar.tokenize

import dev.textmate.grammar.EncodedTokenAttributes
import dev.textmate.grammar.Token
import dev.textmate.grammar.TokenTypeMatcher

/**
 * Accumulates tokens during tokenization.
 * Port of `LineTokens` from vscode-textmate `grammar.ts`.
 *
 * In binary mode, tokens are stored as `(startIndex, metadata)` pairs and
 * adjacent tokens with equal metadata are merged unless the line contains RTL
 * characters.
 */
internal class LineTokens(
    private val emitBinaryTokens: Boolean,
    lineText: String,
    private val tokenTypeMatchers: List<TokenTypeMatcher> = emptyList()
) {

    private val _tokens = mutableListOf<Token>()
    private val _binaryTokens = mutableListOf<Int>()
    private val mergeConsecutiveTokensWithEqualMetadata = !containsRtl(lineText)
    private var _lastTokenEndIndex = 0

    fun produce(stack: StateStackImpl, endIndex: Int) {
        produceFromScopes(stack.contentNameScopesList, endIndex)
    }

    fun produceFromScopes(scopesList: AttributedScopeStack?, endIndex: Int) {
        if (_lastTokenEndIndex >= endIndex) {
            return
        }

        val scopes = scopesIfNeeded(scopesList)
        val metadata = resolveMetadata(scopesList?.tokenAttributes ?: EncodedTokenAttributes.EMPTY, scopes)

        if (emitBinaryTokens) {
            if (mergeConsecutiveTokensWithEqualMetadata &&
                _binaryTokens.isNotEmpty() &&
                _binaryTokens.last() == metadata.bits
            ) {
                _lastTokenEndIndex = endIndex
                return
            }

            _binaryTokens.add(_lastTokenEndIndex)
            _binaryTokens.add(metadata.bits)
        } else {
            _tokens.add(
                Token(
                    startIndex = _lastTokenEndIndex,
                    endIndex = endIndex,
                    scopes = scopes.orEmpty(),
                    metadata = metadata
                )
            )
        }

        _lastTokenEndIndex = endIndex
    }

    fun getResult(stack: StateStackImpl, lineLength: Int): List<Token> {
        // Pop produced a token for a newline
        if (_tokens.isNotEmpty() && _tokens.last().startIndex == lineLength - 1) {
            _tokens.removeAt(_tokens.lastIndex)
        }

        if (_tokens.isEmpty()) {
            _lastTokenEndIndex = -1
            produce(stack, lineLength)
            // Fix start index to 0
            val last = _tokens.last()
            _tokens[_tokens.lastIndex] = last.copy(startIndex = 0)
        }

        return _tokens.toList()
    }

    fun getBinaryResult(stack: StateStackImpl, lineLength: Int): IntArray {
        // A token starting at the synthetic newline holds no characters from the original line.
        if (_binaryTokens.size >= 2 && _binaryTokens[_binaryTokens.size - 2] == lineLength - 1) {
            _binaryTokens.removeAt(_binaryTokens.lastIndex)
            _binaryTokens.removeAt(_binaryTokens.lastIndex)
        }

        if (_binaryTokens.isEmpty()) {
            val scopesList = stack.contentNameScopesList
            val metadata = resolveMetadata(
                scopesList?.tokenAttributes ?: EncodedTokenAttributes.EMPTY,
                scopesIfNeeded(scopesList)
            )
            _binaryTokens.add(0)
            _binaryTokens.add(metadata.bits)
        }

        return _binaryTokens.toIntArray()
    }

    /**
     * Binary output only needs scope names when token type overrides are configured.
     * Normal output always includes scopes in its [Token] objects.
     */
    private fun scopesIfNeeded(scopesList: AttributedScopeStack?): List<String>? {
        if (emitBinaryTokens && tokenTypeMatchers.isEmpty()) {
            return null
        }
        return scopesList?.getScopeNames().orEmpty()
    }

    private fun resolveMetadata(
        baseMetadata: EncodedTokenAttributes,
        scopes: List<String>?
    ): EncodedTokenAttributes {
        var metadata = baseMetadata
        if (scopes != null) {
            for (tokenTypeMatcher in tokenTypeMatchers) {
                if (tokenTypeMatcher.matcher(scopes)) {
                    metadata = metadata.with(tokenType = tokenTypeMatcher.type)
                }
            }
        }
        return metadata
    }
}
