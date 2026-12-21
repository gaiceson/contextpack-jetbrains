package com.ohtoson.contextpack.core;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Data types shared by the ContextPack core. */
public final class Types {
    private Types() {}

    public enum OutputFormat {
        MARKDOWN("markdown", "Markdown"),
        CLAUDE_XML("claude-xml", "Claude XML"),
        JSON("json", "JSON");

        public final String id;
        public final String label;

        OutputFormat(String id, String label) {
            this.id = id;
            this.label = label;
        }

        public static OutputFormat fromId(String id) {
            if (id != null) {
                for (OutputFormat f : values()) {
                    if (f.id.equalsIgnoreCase(id.trim())) return f;
                }
            }
            return MARKDOWN;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    public enum PromptWrapperId {
        NONE("none", "None — context only"),
        CODE_REVIEW("code-review", "Code Review"),
        BUG_HUNT("bug-hunt", "Bug Hunt"),
        REFACTOR("refactor", "Refactor");

        public final String id;
        public final String label;

        PromptWrapperId(String id, String label) {
            this.id = id;
            this.label = label;
        }

        public static PromptWrapperId fromId(String id) {
            if (id != null) {
                for (PromptWrapperId w : values()) {
                    if (w.id.equalsIgnoreCase(id.trim())) return w;
                }
            }
            return NONE;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    public record ContextFileInput(String path, String content, Long bytes) {}

    public record SkippedFile(String path, String reason) {}

    public record DualTokens(int claude, int gpt) {}

    public static final class BundledFile {
        public final String path;
        public final String language;
        public final String content;
        public final long bytes;
        public final DualTokens tokens;
        public final int secretsMasked;

        public BundledFile(String path, String language, String content, long bytes, DualTokens tokens, int secretsMasked) {
            this.path = path;
            this.language = language;
            this.content = content;
            this.bytes = bytes;
            this.tokens = tokens;
            this.secretsMasked = secretsMasked;
        }
    }

    public static final class TokenStats {
        public int claude;
        public int gpt;
        public long totalChars;
        public long totalBytes;

        public TokenStats() {}

        public TokenStats(int claude, int gpt, long totalChars, long totalBytes) {
            this.claude = claude;
            this.gpt = gpt;
            this.totalChars = totalChars;
            this.totalBytes = totalBytes;
        }
    }

    public static final class BuildOptions {
        public OutputFormat format = OutputFormat.MARKDOWN;
        public PromptWrapperId promptWrapper = PromptWrapperId.NONE;
        public boolean includeTree = true;
        public boolean includeSummary = true;
        public boolean maskSecrets = true;
        public boolean respectGitignore = true;
        public String gitignore = "";
        public List<String> excludePatterns = new ArrayList<>();
        public int maxFileSizeKB = Config.DEFAULT_MAX_FILE_SIZE_KB;
        /** When true, Free builds keep the first FREE_MAX_FILES files instead of gating. */
        public boolean truncateToFreeLimit = false;
        /** "both" | "claude" | "gpt" */
        public String tokenModel = "both";

        public BuildOptions copy() {
            BuildOptions o = new BuildOptions();
            o.format = format;
            o.promptWrapper = promptWrapper;
            o.includeTree = includeTree;
            o.includeSummary = includeSummary;
            o.maskSecrets = maskSecrets;
            o.respectGitignore = respectGitignore;
            o.gitignore = gitignore;
            o.excludePatterns = excludePatterns == null ? new ArrayList<>() : new ArrayList<>(excludePatterns);
            o.maxFileSizeKB = maxFileSizeKB;
            o.truncateToFreeLimit = truncateToFreeLimit;
            o.tokenModel = tokenModel;
            return o;
        }
    }

    public record Entitlement(boolean pro) {
        public static Entitlement free() { return new Entitlement(false); }
        public static Entitlement proEdition() { return new Entitlement(true); }
    }

    public static final class GateInfo {
        public final String reason; // free_file_limit | pro_format_locked | pro_prompt_locked
        public final String message;
        public final int fileCount;
        public final int limit;
        public final String feature; // "format" | "promptWrapper" | null

        public GateInfo(String reason, String message, int fileCount, int limit, String feature) {
            this.reason = reason;
            this.message = message;
            this.fileCount = fileCount;
            this.limit = limit;
            this.feature = feature;
        }
    }

    public static final class BundleResult {
        public String output = "";
        public OutputFormat format = OutputFormat.MARKDOWN;
        public List<BundledFile> files = new ArrayList<>();
        public List<SkippedFile> skipped = new ArrayList<>();
        public String tree = "";
        public TokenStats tokens = new TokenStats();
        public int secretsMasked = 0;
        public boolean maskingApplied = false;
        public boolean maskingSkippedForFree = false;
        public int potentialSecretsUnmasked = 0;
        public boolean truncatedToFreeLimit = false;
        public GateInfo gated = null;

        public String formatId() {
            return format.id;
        }
    }

    public static List<String> listOf(String... values) {
        return new ArrayList<>(Arrays.asList(values));
    }
}
