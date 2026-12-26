package dev.textmate;

import dev.textmate.grammar.EncodedTokenAttributes;
import dev.textmate.grammar.StandardTokenType;
import dev.textmate.theme.FontStyle;
import dev.textmate.grammar.TokenMetadataConfig;
import org.junit.Test;

import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.assertThrows;

public class TokenMetadataJavaTest {
    @Test
    public void javaCannotMutateLanguageAndSelectorMappings() {
        TokenMetadataConfig config = new TokenMetadataConfig(
            7, Map.of("source.js", 3, "source.css", 4),
            Map.of("keyword", StandardTokenType.STRING, "text", StandardTokenType.OTHER)
        );

        assertThrows(UnsupportedOperationException.class, () -> config.getEmbeddedLanguages().put("source.js", 300));
        assertThrows(UnsupportedOperationException.class, () -> config.getTokenTypes().clear());
    }

    @Test
    public void javaCanReadSignedMetadataWords() {
        int word = 0xff019507;
        assertEquals(7, EncodedTokenAttributes.getLanguageId(word));
        assertEquals(StandardTokenType.COMMENT, EncodedTokenAttributes.getTokenType(word));
        assertTrue(EncodedTokenAttributes.containsBalancedBrackets(word));
        assertEquals(2, EncodedTokenAttributes.getFontStyle(word));
        assertTrue(EncodedTokenAttributes.hasFontStyle(word, FontStyle.BOLD));
        assertEquals(3, EncodedTokenAttributes.getForeground(word));
        assertEquals(255, EncodedTokenAttributes.getBackground(word));
    }
}
