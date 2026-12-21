package com.ohtoson.contextpack.core;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;
import java.util.stream.Collectors;

import static com.ohtoson.contextpack.core.Fixtures.*;
import static org.junit.jupiter.api.Assertions.*;

class SecretsTest {
    private static final String R = Secrets.REDACTED;

    @Test
    void masksOpenAiKeys() {
        Secrets.MaskResult res = Secrets.maskSecrets("const key = \"" + OPENAI_CLASSIC + "\";", null);
        assertTrue(res.text.contains(R));
        assertFalse(res.text.contains("sk-abc"));
        assertEquals("openai_api_key", res.findings.get(0).kind());

        Secrets.MaskResult proj = Secrets.maskSecrets("OPENAI=\"" + OPENAI_PROJ + "\"", null);
        assertEquals("OPENAI=\"" + R + "\"", proj.text);
    }

    @Test
    void masksAnthropicKeys() {
        Secrets.MaskResult res = Secrets.maskSecrets("ANTHROPIC_API_KEY=" + ANTHROPIC, null);
        assertEquals("ANTHROPIC_API_KEY=" + R, res.text);
        assertTrue(res.findings.stream().anyMatch(f -> f.kind().equals("anthropic_api_key")));
    }

    @Test
    void masksGitHubTokens() {
        String text = "token: " + GITHUB_CLASSIC + "\nfine: " + GITHUB_PAT;
        Secrets.MaskResult res = Secrets.maskSecrets(text, null);
        assertFalse(res.text.contains("ghp_abc"));
        assertFalse(res.text.contains("github_pat_11"));
        assertEquals(2, res.findings.stream().filter(f -> f.kind().equals("github_token")).count());
    }

    @Test
    void masksAwsKeyIds() {
        Secrets.MaskResult res = Secrets.maskSecrets("aws_access_key_id = " + AWS, null);
        assertEquals("aws_access_key_id = " + R, res.text);
        assertEquals("aws_access_key", res.findings.get(0).kind());
    }

    @Test
    void masksGoogleSlackStripeHfNpm() {
        String text = String.join("\n",
                "google=" + GOOGLE,
                "slack=" + SLACK,
                "stripe=" + STRIPE,
                "hf=" + HF,
                "npm=" + NPM);
        Secrets.MaskResult res = Secrets.maskSecrets(text, null);
        assertFalse(res.text.contains("AIzaSy"));
        assertFalse(res.text.contains("xoxb-"));
        assertFalse(res.text.contains("sk_live_"));
        assertFalse(res.text.contains("hf_"));
        assertFalse(res.text.contains("npm_"));
        Set<String> kinds = res.findings.stream().map(Secrets.SecretFinding::kind).collect(Collectors.toCollection(HashSet::new));
        assertTrue(kinds.containsAll(Set.of("google_api_key", "slack_token", "stripe_key", "huggingface_token", "npm_token")), kinds.toString());
    }

    @Test
    void masksJwtAndBearer() {
        Secrets.MaskResult res = Secrets.maskSecrets("Authorization: Bearer " + JWT, null);
        assertEquals("Authorization: Bearer " + R, res.text);
        assertTrue(res.findings.stream().anyMatch(f -> f.kind().equals("jwt")));

        Secrets.MaskResult res2 = Secrets.maskSecrets("headers: { Authorization: \"Bearer " + BEARER + "\" }", null);
        assertTrue(res2.text.contains("Bearer " + R));
        assertTrue(res2.findings.stream().anyMatch(f -> f.kind().equals("bearer_token")));
    }

    @Test
    void masksCredentialsInUrls() {
        Secrets.MaskResult res = Secrets.maskSecrets("postgres://admin:supersecretpassword@db.example.com:5432/app", null);
        assertEquals("postgres://admin:" + R + "@db.example.com:5432/app", res.text);
        assertEquals("url_credentials", res.findings.get(0).kind());
    }

    @Test
    void masksMultiLinePrivateKeyBlocksAndKeepsLineNumber() {
        String text = String.join("\n",
                "before",
                "-----BEGIN RSA PRIVATE KEY-----",
                "MIIEowIBAAKCAQEA1234567890",
                "abcdefg",
                "-----END RSA PRIVATE KEY-----",
                "after");
        Secrets.MaskResult res = Secrets.maskSecrets(text, null);
        assertEquals(String.join("\n", "before", R, "after"), res.text);
        assertEquals(1, res.findings.size());
        assertEquals("private_key", res.findings.get(0).kind());
        assertEquals(2, res.findings.get(0).line());
    }

    @Test
    void masksSensitiveKeyValueAssignments() {
        String text = "API_KEY=abcdef123456\nSECRET_KEY=mysecretvalue123\nDB_PASSWORD=hunter2hunter2";
        Secrets.MaskResult res = Secrets.maskSecrets(text, null);
        assertEquals("API_KEY=" + R + "\nSECRET_KEY=" + R + "\nDB_PASSWORD=" + R, res.text);
        assertEquals(3, res.findings.size());
    }

    @Test
    void masksQuotedValuesWithSpacesAndCamelCase() {
        Secrets.MaskResult res = Secrets.maskSecrets("const clientSecret = \"my secret value with spaces\";", null);
        assertEquals("const clientSecret = \"" + R + "\";", res.text);
        assertEquals("sensitive_assignment", res.findings.get(0).kind());

        Secrets.MaskResult res2 = Secrets.maskSecrets("const accessToken = \"tok_abcdef1234567890\";", null);
        assertEquals("const accessToken = \"" + R + "\";", res2.text);
    }

    @Test
    void masksJsonSensitiveFields() {
        String json = "{\n  \"apiKey\": \"abcd1234efgh5678\",\n  \"name\": \"demo\"\n}";
        Secrets.MaskResult res = Secrets.maskSecrets(json, null);
        assertTrue(res.text.contains("\"apiKey\": \"" + R + "\""), res.text);
        assertTrue(res.text.contains("\"name\": \"demo\""));
    }

    @Test
    void leavesNonSensitiveNamesAndCodeReferencesAlone() {
        String text = String.join("\n",
                "const tokenCount = tokens.length;",
                "const maxTokens = 4096;",
                "const PUBLIC_KEY = \"public-value-123\";",
                "name=John",
                "tokenizer = 'cl100k_base'");
        Secrets.MaskResult res = Secrets.maskSecrets(text, null);
        assertEquals(text, res.text);
        assertEquals(0, res.findings.size());

        String code = "const apiKey = process.env.OPENAI_API_KEY;\nconst secret = getSecretFromVault();";
        Secrets.MaskResult res2 = Secrets.maskSecrets(code, null);
        assertEquals(code, res2.text);
    }

    @Test
    void envFilesMaskEveryValue() {
        String env = "NODE_ENV=production\n# comment\nPORT=3000\nAPI_KEY=abc123456\n";
        Secrets.MaskResult res = Secrets.maskSecrets(env, ".env.local");
        assertEquals("NODE_ENV=" + R + "\n# comment\nPORT=" + R + "\nAPI_KEY=" + R + "\n", res.text);
        assertEquals(3, res.findings.size());
        assertEquals("env_value", res.findings.get(0).kind());
    }

    @Test
    void helpers() {
        assertTrue(Secrets.isEnvFilePath(".env"));
        assertTrue(Secrets.isEnvFilePath("config/.env.production"));
        assertTrue(Secrets.isEnvFilePath("prod.env"));
        assertFalse(Secrets.isEnvFilePath("src/env.ts"));
        assertTrue(Secrets.isSensitiveKeyName("api_key"));
        assertTrue(Secrets.isSensitiveKeyName("dbPassword"));
        assertTrue(Secrets.isSensitiveKeyName("clientSecret"));
        assertFalse(Secrets.isSensitiveKeyName("tokenCount"));
        assertFalse(Secrets.isSensitiveKeyName("maxTokens"));
        assertFalse(Secrets.isSensitiveKeyName("publicKey"));
        assertFalse(Secrets.isSensitiveKeyName("name"));
        assertFalse(Secrets.isSensitiveKeyName(""));
    }

    @Test
    void idempotentOnAlreadyRedactedText() {
        String text = "API_KEY=" + R + "\nconst secret = \"" + R + "\";";
        Secrets.MaskResult res = Secrets.maskSecrets(text, null);
        assertEquals(text, res.text);
    }
}
