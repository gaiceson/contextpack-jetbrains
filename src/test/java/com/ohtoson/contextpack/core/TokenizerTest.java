package com.ohtoson.contextpack.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class TokenizerTest {
    @Test
    void emptyTextIsZero() {
        assertEquals(0, Tokenizer.estimateTokens("", false));
        assertEquals(0, Tokenizer.estimateTokens("", true));
        assertEquals(0, Tokenizer.estimateTokens(null, true));
    }

    @Test
    void nonEmptyIsAtLeastOne() {
        assertEquals(1, Tokenizer.estimateTokens("a", false));
        assertEquals(1, Tokenizer.estimateTokens("x", true));
    }

    @Test
    void shortEnglishSentence() {
        int gpt = Tokenizer.estimateTokens("Hello world", false);
        int claude = Tokenizer.estimateTokens("Hello world", true);
        assertEquals(3, gpt, "Hello(5/4=1.25)+space(0.5)+world(5/4=1.25)=3.0 -> 3");
        assertTrue(claude >= 3 && claude <= 4, "claude=" + claude);
    }

    @Test
    void monotonicAsTextGrows() {
        String base = "const value = computeSomething(input);\n";
        int prev = 0;
        String text = "";
        for (int i = 1; i <= 10; i++) {
            text += base;
            int n = Tokenizer.estimateTokens(text, false);
            assertTrue(n > prev, "not monotonic at " + i);
            prev = n;
        }
    }

    @Test
    void cjkCharactersAreRoughlyOneTokenEach() {
        assertEquals(5, Tokenizer.estimateTokens("안녕하세요", false));
        assertEquals(5, Tokenizer.estimateTokens("안녕하세요", true));
        assertEquals(6, Tokenizer.estimateTokens("中文测试文本", false));
        assertTrue(Tokenizer.isCjkCodePoint('한'));
        assertFalse(Tokenizer.isCjkCodePoint('A'));
    }

    @Test
    void typescriptSnippetInReasonableRange() {
        String sample = String.join("\n",
                "export function add(a: number, b: number): number {",
                "  // sum two numbers",
                "  return a + b;",
                "}",
                "export const VERSION = '1.0.0';");
        int gpt = Tokenizer.estimateTokens(sample, false);
        int claude = Tokenizer.estimateTokens(sample, true);
        assertTrue(gpt > 25 && gpt < 90, "gpt=" + gpt);
        assertTrue(claude > 25 && claude < 90, "claude=" + claude);
    }

    @Test
    void surrogatePairsDoNotCrash() {
        String text = "emoji 🚀🚀 and 한글 mixed with code() {}";
        assertTrue(Tokenizer.estimateTokens(text, false) > 5);
        assertTrue(Tokenizer.estimateTokens(text, true) > 5);
    }

    @Test
    void formattingHelpers() {
        assertEquals("1,234", Tokenizer.formatNumber(1234));
        assertEquals("12.3k", Tokenizer.formatCompact(12345));
        assertEquals("999", Tokenizer.formatCompact(999));
        Types.DualTokens t = new Types.DualTokens(1234, 1100);
        assertEquals("~1,234 tokens (Claude) / ~1,100 (GPT)", Tokenizer.describeTokenSummary(t, "both"));
        assertEquals("~1,234 tokens (Claude)", Tokenizer.describeTokenSummary(t, "claude"));
        assertEquals("~1,100 tokens (GPT)", Tokenizer.describeTokenSummary(t, "gpt"));
    }
}
