package com.ohtoson.contextpack.core;

import java.text.NumberFormat;
import java.util.Locale;

/**
 * Heuristic, dependency-free token estimator for Claude / GPT style tokenizers.
 *
 * Deterministic and local (no tokenizer model, no network):
 *  - English/code words: ~4 chars per token (GPT), ~3.8 chars per token (Claude)
 *  - CJK characters: ~1 token per character (Claude slightly denser)
 *  - newlines / indentation / punctuation: fractional tokens
 */
public final class Tokenizer {
    private Tokenizer() {}

    private static final int[][] CJK_RANGES = {
            {0x1100, 0x11ff}, // Hangul Jamo
            {0x2e80, 0x2fdf}, // CJK radicals
            {0x3040, 0x30ff}, // Hiragana / Katakana
            {0x3130, 0x318f}, // Hangul compatibility Jamo
            {0x3400, 0x4dbf}, // CJK Ext A
            {0x4e00, 0x9fff}, // CJK Unified
            {0xa960, 0xa97f}, // Hangul Jamo Ext A
            {0xac00, 0xd7af}, // Hangul Syllables
            {0xf900, 0xfaff}, // CJK compatibility
            {0x20000, 0x2fa1f} // CJK Ext B-F
    };

    public static boolean isCjkCodePoint(int code) {
        for (int[] range : CJK_RANGES) {
            if (code >= range[0] && code <= range[1]) return true;
        }
        return false;
    }

    private static boolean isWordChar(char c) {
        return (c >= '0' && c <= '9') || (c >= 'A' && c <= 'Z') || (c >= 'a' && c <= 'z') || c == '_';
    }

    public static int estimateTokens(String text, boolean claude) {
        if (text == null || text.isEmpty()) return 0;
        double wordDivisor = claude ? 3.8 : 4.0;
        double spaceDivisor = claude ? 5 : 4;
        double spaceWeight = claude ? 0.55 : 0.5;
        double newlineWeight = claude ? 0.65 : 0.6;
        double punctWeight = claude ? 0.55 : 0.6;
        double cjkWeight = claude ? 0.9 : 1.0;

        double score = 0;
        int i = 0;
        int n = text.length();
        while (i < n) {
            char ch = text.charAt(i);
            if (ch == '\n') {
                score += newlineWeight;
                i++;
                continue;
            }
            if (ch == ' ' || ch == '\t' || ch == '\r') {
                int j = i;
                while (j < n && (text.charAt(j) == ' ' || text.charAt(j) == '\t' || text.charAt(j) == '\r')) j++;
                score += Math.ceil((j - i) / spaceDivisor) * spaceWeight;
                i = j;
                continue;
            }
            int code = text.codePointAt(i);
            if (code > 0xffff) {
                score += claude ? 1.2 : 1.5;
                i += 2;
                continue;
            }
            if (isCjkCodePoint(code)) {
                score += cjkWeight;
                i++;
                continue;
            }
            if (isWordChar(ch)) {
                int j = i;
                while (j < n && isWordChar(text.charAt(j))) j++;
                int len = j - i;
                score += Math.max(1, len / wordDivisor);
                i = j;
                continue;
            }
            score += punctWeight;
            i++;
        }
        return Math.max(1, (int) Math.round(score));
    }

    public static Types.DualTokens estimateTokensBoth(String text) {
        return new Types.DualTokens(estimateTokens(text, true), estimateTokens(text, false));
    }

    /** 1234 -> "1,234" */
    public static String formatNumber(long n) {
        return NumberFormat.getIntegerInstance(Locale.US).format(n);
    }

    /** 1234 -> "1.2k" */
    public static String formatCompact(long n) {
        if (n < 1000) return String.valueOf(n);
        if (n < 100000) return String.format(Locale.US, "%.1fk", n / 1000.0);
        return String.format(Locale.US, "%dk", Math.round(n / 1000.0));
    }

    public static String describeTokenSummary(Types.DualTokens tokens, String model) {
        if ("claude".equals(model)) return "~" + formatNumber(tokens.claude()) + " tokens (Claude)";
        if ("gpt".equals(model)) return "~" + formatNumber(tokens.gpt()) + " tokens (GPT)";
        return "~" + formatNumber(tokens.claude()) + " tokens (Claude) / ~" + formatNumber(tokens.gpt()) + " (GPT)";
    }
}
