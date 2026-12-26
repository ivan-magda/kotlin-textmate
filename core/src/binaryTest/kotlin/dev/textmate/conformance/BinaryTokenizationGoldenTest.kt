package dev.textmate.conformance

import dev.textmate.grammar.Grammar
import dev.textmate.grammar.TokenMetadataConfig
import dev.textmate.regex.JoniOnigLib
import org.junit.Assert.assertArrayEquals
import org.junit.Test

class BinaryTokenizationGoldenTest {
    @Test
    fun unthemedTokensMatchVSCodeTextMate() {
        val reference = binarySnapshot("plain")
        val config = TokenMetadataConfig(initialLanguageId = reference.languageId)
        reference.checkLines("plain", { raw ->
            Grammar(raw.scopeName, raw, JoniOnigLib(), metadataConfig = config)
        }) { grammar, line, state, pairs, where ->
            val result = grammar.tokenizeLine2(line, state)
            // Upstream assigns default black and white IDs. Without a theme the port leaves both unset.
            val expected = pairs.copyOf()
            for (index in 1 until expected.size step 2) {
                expected[index] = expected[index] and NON_COLOR_BITS
            }
            assertArrayEquals(where, expected, result.tokens)
            result.ruleStack
        }
    }

    private companion object {
        const val NON_COLOR_BITS = 0x7fff
    }
}
