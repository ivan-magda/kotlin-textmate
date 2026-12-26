package dev.textmate;

import dev.textmate.grammar.EncodedTokenAttributes;
import dev.textmate.grammar.Grammar;
import dev.textmate.grammar.StandardTokenType;
import dev.textmate.grammar.TokenMetadataConfig;
import dev.textmate.grammar.TokenizeLineResult2;
import dev.textmate.grammar.Token;
import dev.textmate.grammar.TokenizeLineResult;
import dev.textmate.grammar.raw.GrammarReader;
import dev.textmate.grammar.raw.RawGrammar;
import dev.textmate.grammar.tokenize.StateStackImpl;
import dev.textmate.grammar.raw.RawRule;
import dev.textmate.regex.JoniOnigLib;
import dev.textmate.registry.Registry;
import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

public class JavaApiSurfaceTest {

    private static RawGrammar sampleGrammar() {
        return new RawGrammar(
            "source.javadoc",
            "JavaDoc Sample",
            Collections.singletonList(
                new RawRule(
                    null,
                    "keyword.sample",
                    null,
                    "\\bword\\b",
                    null,
                    null,
                    null,
                    null,
                    null,
                    null,
                    null,
                    null,
                    null,
                    null,
                    null
                )
            ),
            null,
            null,
            null,
            Arrays.asList("jd", "javadoc"),
            null
        );
    }

    @Test
    public void javaCanUseRegistryOverloads() {
        RawGrammar raw = sampleGrammar();
        Registry defaultOnig = new Registry(scope -> scope.equals(raw.getScopeName()) ? raw : null);
        Registry explicitOnig = new Registry(
            scope -> scope.equals(raw.getScopeName()) ? raw : null,
            new JoniOnigLib()
        );

        assertNotNull(defaultOnig.loadGrammar(raw.getScopeName()));
        assertNotNull(explicitOnig.loadGrammar(raw.getScopeName()));
    }

    @Test
    public void javaCanUseGrammarTokenizeOverloads() {
        RawGrammar raw = sampleGrammar();
        Grammar grammar = new Grammar(raw.getScopeName(), raw, new JoniOnigLib());

        TokenizeLineResult line = grammar.tokenizeLine("word");
        TokenizeLineResult lineWithState = grammar.tokenizeLine("word", null);

        List<Token> tokens = line.getTokens();
        assertEquals(tokens, lineWithState.getTokens());
        assertEquals(1, tokens.size());
        assertTrue(tokens.get(0).getScopes().contains("keyword.sample"));
    }

    @Test
    public void javaCanConstructGrammarWithOptionalArguments() {
        RawGrammar raw = sampleGrammar();
        Grammar minimal = new Grammar(raw.getScopeName(), raw, new JoniOnigLib());
        Grammar withLookup = new Grammar(
            raw.getScopeName(),
            raw,
            new JoniOnigLib(),
            scope -> scope.equals(raw.getScopeName()) ? raw : null
        );
        Grammar withInjection = new Grammar(
            raw.getScopeName(),
            raw,
            new JoniOnigLib(),
            null,
            Collections::emptyList
        );

        assertNotNull(minimal.tokenizeLine("word").getRuleStack());
        assertNotNull(withLookup.tokenizeLine("word").getRuleStack());
        assertNotNull(withInjection.tokenizeLine("word").getRuleStack());
    }

    @Test
    public void javaCanReadGrammarMetadata() {
        RawGrammar raw = sampleGrammar();
        Grammar grammar = new Grammar(raw.getScopeName(), raw, new JoniOnigLib());

        assertEquals("source.javadoc", grammar.getScopeName());
        assertEquals("JavaDoc Sample", grammar.getName());
        assertEquals(Arrays.asList("jd", "javadoc"), grammar.getFileTypes());
        assertNotNull(grammar.tokenizeLine("word").getRuleStack());
    }

    @Test
    public void javaCannotMutateGrammarFileTypes() {
        RawGrammar raw = sampleGrammar();
        Grammar grammar = new Grammar(raw.getScopeName(), raw, new JoniOnigLib());

        try {
            grammar.getFileTypes().add("mutated");
            fail("fileTypes must be an unmodifiable list");
        } catch (UnsupportedOperationException expected) {
            // expected
        }
        assertEquals(Arrays.asList("jd", "javadoc"), grammar.getFileTypes());
    }

    @Test
    public void javaSeesNullNameAndEmptyFileTypesWhenAbsent() {
        RawGrammar raw = new RawGrammar(
            "source.plain",
            null,
            Collections.emptyList(),
            null,
            null,
            null,
            null,
            null
        );
        Grammar grammar = new Grammar(raw.getScopeName(), raw, new JoniOnigLib());

        assertNull(grammar.getName());
        assertTrue(grammar.getFileTypes().isEmpty());
    }

    @Test
    public void binaryOffsetsAreUtf16AndJavaCanLimitTheNextLine() {
        RawGrammar raw = GrammarReader.INSTANCE.readGrammar(
            "{\"scopeName\":\"test\",\"patterns\":[{\"begin\":\"#\\\\n\",\"end\":\"!\",\"name\":\"comment.test\"}]}"
        );
        Grammar grammar = new Grammar(raw.getScopeName(), raw, new JoniOnigLib());
        TokenMetadataConfig config = new TokenMetadataConfig(7);
        TokenizeLineResult2 first = grammar.tokenizeLine2("😀#", null, config, 2000L);
        assertFalse(first.getStoppedEarly());
        assertEquals(2, first.getTokens()[2]);
        assertEquals(7, EncodedTokenAttributes.getLanguageId(first.getTokens()[3]));
        assertTrue(((StateStackImpl) first.getRuleStack()).getBeginRuleCapturedEOL());

        TokenizeLineResult2 partial = grammar.tokenizeLine2("!", first.getRuleStack(), 0L);
        assertTrue(partial.getStoppedEarly());
        assertEquals(StandardTokenType.COMMENT, EncodedTokenAttributes.getTokenType(partial.getTokens()[1]));
        assertEquals(first.getRuleStack(), partial.getRuleStack());
        assertEquals(1, grammar.tokenizeLine2("!", first.getRuleStack()).getRuleStack().getDepth());
        assertFalse(grammar.tokenizeLine2("").getStoppedEarly());
    }
}
