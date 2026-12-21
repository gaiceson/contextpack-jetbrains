package com.ohtoson.contextpack.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Secret masking for Pro bundles.
 *
 * Replaces known API key / token formats, private key blocks, URL credentials,
 * sensitive key=value assignments and every value inside `.env*` files with
 * `[REDACTED]`. Values themselves are never returned in findings.
 */
public final class Secrets {
    private Secrets() {}

    public static final String REDACTED = "[REDACTED]";

    public record SecretFinding(String kind, int line) {}

    public static final class MaskResult {
        public final String text;
        public final List<SecretFinding> findings;

        public MaskResult(String text, List<SecretFinding> findings) {
            this.text = text;
            this.findings = findings;
        }
    }

    private interface Replacer {
        String replace(Matcher m);
    }

    private static final class TokenPattern {
        final String kind;
        final Pattern regex;
        final Replacer replacer;

        TokenPattern(String kind, String regex, Replacer replacer) {
            this.kind = kind;
            this.regex = Pattern.compile(regex);
            this.replacer = replacer;
        }
    }

    private static final List<TokenPattern> TOKEN_PATTERNS = new ArrayList<>();

    static {
        TOKEN_PATTERNS.add(new TokenPattern("anthropic_api_key", "\\bsk-ant-(?:api\\d+-)?[A-Za-z0-9_-]{20,}\\b", null));
        TOKEN_PATTERNS.add(new TokenPattern("openai_api_key", "\\bsk-(?:proj-|svcacct-|admin-)?[A-Za-z0-9_-]{20,}\\b", null));
        TOKEN_PATTERNS.add(new TokenPattern("github_token", "\\b(?:gh[pousr]_[A-Za-z0-9]{20,}|github_pat_[A-Za-z0-9_]{20,})\\b", null));
        TOKEN_PATTERNS.add(new TokenPattern("aws_access_key", "\\b(?:AKIA|ASIA|AGPA|AIDA|AROA|AIPA|ANPA|ANVA)[0-9A-Z]{16}\\b", null));
        TOKEN_PATTERNS.add(new TokenPattern("google_api_key", "\\bAIza[0-9A-Za-z_-]{35}\\b", null));
        TOKEN_PATTERNS.add(new TokenPattern("slack_token", "\\bxox[baprs]-[0-9A-Za-z-]{10,}\\b", null));
        TOKEN_PATTERNS.add(new TokenPattern("stripe_key", "\\b(?:sk|rk)_(?:live|test)_[0-9A-Za-z]{16,}\\b", null));
        TOKEN_PATTERNS.add(new TokenPattern("huggingface_token", "\\bhf_[A-Za-z0-9]{20,}\\b", null));
        TOKEN_PATTERNS.add(new TokenPattern("npm_token", "\\bnpm_[A-Za-z0-9]{30,}\\b", null));
        TOKEN_PATTERNS.add(new TokenPattern("sendgrid_key", "\\bSG\\.[A-Za-z0-9_-]{16,}\\.[A-Za-z0-9_-]{16,}\\b", null));
        TOKEN_PATTERNS.add(new TokenPattern("jwt", "\\beyJ[A-Za-z0-9_-]{8,}\\.[A-Za-z0-9_-]{8,}\\.[A-Za-z0-9_-]{8,}\\b", null));
        TOKEN_PATTERNS.add(new TokenPattern("bearer_token", "\\b(Bearer\\s+)[A-Za-z0-9._~+/-]{16,}=*",
                m -> Matcher.quoteReplacement(m.group(1) + REDACTED)));
        TOKEN_PATTERNS.add(new TokenPattern("url_credentials", "\\b([a-z][a-z0-9+.-]*://[^:\\s/@]+:)([^@\\s/]+)(@)",
                m -> Matcher.quoteReplacement(m.group(1) + REDACTED + "@")));
    }

    private static final Pattern PRIVATE_KEY_BLOCK = Pattern.compile(
            "-----BEGIN [A-Z0-9 ]*PRIVATE KEY-----[\\s\\S]*?-----END [A-Z0-9 ]*PRIVATE KEY-----");

    private static final Pattern QUOTED_ASSIGNMENT = Pattern.compile(
            "([A-Za-z_][A-Za-z0-9_.-]*)(\\s*[:=]\\s*)([\"'])([^\"'\\n]{4,})\\3");
    private static final Pattern UNQUOTED_ASSIGNMENT = Pattern.compile(
            "([A-Za-z_][A-Za-z0-9_.-]*)(\\s*[:=]\\s*)([^\"'\\s#]{6,})");
    private static final Pattern JSON_ASSIGNMENT = Pattern.compile(
            "(\"([A-Za-z0-9_.-]+)\"\\s*:\\s*\")([^\"\\n]{4,})(\")");
    private static final Pattern ENV_LINE = Pattern.compile(
            "^(\\s*(?:export\\s+)?[A-Za-z_][A-Za-z0-9_.-]*\\s*=\\s*)(.*)$");

    private static final Pattern NON_SECRET_NAME = Pattern.compile(
            "(public|publish|pubkey|pub_key|max_?tokens?|token_?count|tokenizer|token_?limit|token_?estimate|token_?usage|count)",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern SENSITIVE_NAME_END = Pattern.compile(
            "(^|[_-])(api[_-]?key|apikey|secret|secrets|secret[_-]?key|token|password|passwd|pwd|private[_-]?key|access[_-]?key|client[_-]?secret|credentials?|auth[_-]?token|authorization|license[_-]?key|encryption[_-]?key|signing[_-]?key|session[_-]?id)$",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern SENSITIVE_CAMEL_END = Pattern.compile(
            "(apikey|secret|token|password|passwd|credential|privatekey|accesskey|clientsecret|secretkey)$",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern CODE_REF_VALUE = Pattern.compile("^(process\\.env|\\$|import\\.|require\\(|\\{|\\(|\\[|new\\s)");
    private static final Pattern AUTH_SCHEME = Pattern.compile("^(Bearer|Basic|Digest|Token|Apikey|ApiKey)$", Pattern.CASE_INSENSITIVE);
    private static final Pattern CODE_PUNCT = Pattern.compile("[(){}\\[\\];]");

    public static boolean isEnvFilePath(String filePath) {
        if (filePath == null) return false;
        String base = Languages.basenameOf(filePath).toLowerCase(Locale.ROOT);
        return base.equals(".env") || base.startsWith(".env.") || base.endsWith(".env") || base.equals("env.local");
    }

    public static boolean isSensitiveKeyName(String name) {
        if (name == null) return false;
        String cleaned = name.replace("\"", "").replace("'", "").trim();
        if (cleaned.isEmpty()) return false;
        if (NON_SECRET_NAME.matcher(cleaned).find()) return false;
        String lower = cleaned.toLowerCase(Locale.ROOT);
        if (SENSITIVE_NAME_END.matcher(lower).find()) return true;
        if (SENSITIVE_CAMEL_END.matcher(lower).find()) return true;
        return false;
    }

    private static boolean alreadyRedacted(String s) {
        return s != null && s.contains(REDACTED);
    }

    private static String maskTokenPatternsInLine(String line, int lineNo, List<SecretFinding> findings) {
        String current = line;
        for (TokenPattern pattern : TOKEN_PATTERNS) {
            Matcher m = pattern.regex.matcher(current);
            StringBuilder sb = new StringBuilder();
            boolean any = false;
            int last = 0;
            while (m.find()) {
                any = true;
                String match = m.group();
                sb.append(current, last, m.start());
                if (match.contains(REDACTED)) {
                    sb.append(match);
                } else {
                    findings.add(new SecretFinding(pattern.kind, lineNo));
                    if (pattern.replacer != null) {
                        sb.append(pattern.replacer.replace(m));
                    } else {
                        sb.append(REDACTED);
                    }
                }
                last = m.end();
            }
            if (any) {
                sb.append(current, last, current.length());
                current = sb.toString();
            }
        }
        return current;
    }

    private static String maskEnvLine(String line, SecretFindingSink sink, int lineNo) {
        String trimmed = line.trim();
        if (trimmed.isEmpty() || trimmed.startsWith("#")) return line;
        Matcher m = ENV_LINE.matcher(line);
        if (!m.matches()) return line;
        String prefix = m.group(1);
        String value = m.group(2);
        if (value == null || value.trim().isEmpty()) return line;
        if (value.trim().equals(REDACTED) || alreadyRedacted(value)) return line;
        sink.add(new SecretFinding("env_value", lineNo));
        return prefix + REDACTED;
    }

    private static final class SecretFindingSink {
        final List<SecretFinding> findings = new ArrayList<>();
        void add(SecretFinding f) { findings.add(f); }
    }

    private static String replaceAllWith(String input, Pattern pattern, java.util.function.Function<Matcher, String> fn) {
        Matcher m = pattern.matcher(input);
        StringBuilder sb = new StringBuilder();
        boolean any = false;
        int last = 0;
        while (m.find()) {
            any = true;
            sb.append(input, last, m.start());
            sb.append(fn.apply(m));
            last = m.end();
        }
        if (!any) return input;
        sb.append(input, last, input.length());
        return sb.toString();
    }

    private static String maskAssignmentsInLine(String line, int lineNo, List<SecretFinding> findings) {
        String current = line;

        current = replaceAllWith(current, QUOTED_ASSIGNMENT, m -> {
            String key = m.group(1);
            String sep = m.group(2);
            String quote = m.group(3);
            String value = m.group(4);
            if (value.contains(REDACTED) || !isSensitiveKeyName(key)) return Matcher.quoteReplacement(m.group());
            findings.add(new SecretFinding("sensitive_assignment", lineNo));
            return Matcher.quoteReplacement(key + sep + quote + REDACTED + quote);
        });

        current = replaceAllWith(current, JSON_ASSIGNMENT, m -> {
            String prefix = m.group(1);
            String key = m.group(2);
            String value = m.group(3);
            String quote = m.group(4);
            if (value.contains(REDACTED) || !isSensitiveKeyName(key)) return Matcher.quoteReplacement(m.group());
            findings.add(new SecretFinding("sensitive_assignment", lineNo));
            return Matcher.quoteReplacement(prefix + REDACTED + quote);
        });

        current = replaceAllWith(current, UNQUOTED_ASSIGNMENT, m -> {
            String key = m.group(1);
            String sep = m.group(2);
            String value = m.group(3);
            if (value.contains(REDACTED) || !isSensitiveKeyName(key)) return Matcher.quoteReplacement(m.group());
            if (CODE_REF_VALUE.matcher(value).find()) return Matcher.quoteReplacement(m.group());
            if (AUTH_SCHEME.matcher(value).matches()) return Matcher.quoteReplacement(m.group());
            if (CODE_PUNCT.matcher(value).find()) return Matcher.quoteReplacement(m.group());
            findings.add(new SecretFinding("sensitive_assignment", lineNo));
            return Matcher.quoteReplacement(key + sep + REDACTED);
        });

        return current;
    }

    /** Masks secrets in `text`. Deterministic and synchronous. */
    public static MaskResult maskSecrets(String text, String path) {
        if (text == null || text.isEmpty()) return new MaskResult(text, new ArrayList<>());
        List<SecretFinding> findings = new ArrayList<>();

        // 1) Private key blocks (may span multiple lines).
        StringBuilder working = new StringBuilder();
        Matcher pk = PRIVATE_KEY_BLOCK.matcher(text);
        int last = 0;
        while (pk.find()) {
            working.append(text, last, pk.start());
            int line = 1;
            for (int i = 0; i < pk.start(); i++) if (text.charAt(i) == '\n') line++;
            findings.add(new SecretFinding("private_key", line));
            working.append(REDACTED);
            last = pk.end();
        }
        working.append(text, last, text.length());

        // 2) Token patterns + assignments, line by line.
        boolean envFile = isEnvFilePath(path);
        String[] lines = working.toString().split("\n", -1);
        String[] out = new String[lines.length];
        SecretFindingSink sink = new SecretFindingSink();
        for (int i = 0; i < lines.length; i++) {
            int lineNo = i + 1;
            String line = lines[i];
            if (line.trim().isEmpty()) {
                out[i] = line;
                continue;
            }
            if (envFile) {
                out[i] = maskEnvLine(line, sink, lineNo);
            } else {
                line = maskTokenPatternsInLine(line, lineNo, findings);
                line = maskAssignmentsInLine(line, lineNo, findings);
                out[i] = line;
            }
        }
        findings.addAll(sink.findings);
        return new MaskResult(String.join("\n", out), findings);
    }
}
