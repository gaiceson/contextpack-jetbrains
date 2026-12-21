package com.ohtoson.contextpack.core;

/**
 * Test-only synthetic tokens, assembled at runtime from parts so the repository stays
 * free of token-shaped string literals (secret scanners would otherwise flag dummy fixtures).
 */
final class Fixtures {
    private Fixtures() {}

    private static String j(String... parts) {
        return String.join("", parts);
    }

    static final String OPENAI_CLASSIC = j("sk-", "abcdefghijklmnopqrstuvwxyz", "123456");
    static final String OPENAI_PROJ = j("sk-proj-", "abcDEF1234567890_", "xyzXYZ1234567890");
    static final String ANTHROPIC = j("sk-ant-", "api03-", "abcdefghijklmnopqrstuvwxyz0123456789");
    static final String GITHUB_CLASSIC = j("ghp_", "abcdefghijklmnopqrstuvwxyz", "1234567890");
    static final String GITHUB_PAT = j("github_pat_", "11ABCDEFG0123456789_", "abcdefghijklmnopqrstuvwxyz");
    static final String AWS = j("AKIA", "IOSFODNN7EXAMPLE");
    static final String GOOGLE = j("AIza", "SyA1234567890", "abcdefghijklmnopqrstuv");
    static final String SLACK = j("xoxb-", "123456789012-", "abcdefghijklmnop");
    static final String STRIPE = j("sk_live_", "51H", "abcdefghijklmnopqrstuv");
    static final String HF = j("hf_", "abcdefghijklmnopqrstuvwxyz", "1234");
    static final String NPM = j("npm_", "abcdefghijklmnopqrstuvwxyz", "1234567890");
    static final String JWT = j("eyJhbGciOiJIUzI1NiJ9.", "eyJzdWIiOiIxMjM0NTY3ODkwIn0.", "abcdefghijklmnopqrstuv");
    static final String BEARER = j("abcdefghijklmnopqrstuvwxyz", "123456");
}
