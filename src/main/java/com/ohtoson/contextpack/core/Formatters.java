package com.ohtoson.contextpack.core;

import java.util.ArrayList;
import java.util.List;

/** Output formatters: Markdown (Free + Pro), Claude XML (Pro), JSON (Pro). */
public final class Formatters {
    private Formatters() {}

    public static final class FormatterFile {
        public final String path;
        public final String language;
        public final String content;
        public final long bytes;
        public final Types.DualTokens tokens;

        public FormatterFile(String path, String language, String content, long bytes, Types.DualTokens tokens) {
            this.path = path;
            this.language = language;
            this.content = content;
            this.bytes = bytes;
            this.tokens = tokens;
        }
    }

    public static final class FormatterStats {
        public final int fileCount;
        public final long totalChars;
        public final long totalBytes;
        public final Types.DualTokens tokens;
        public final int secretsMasked;
        public final List<String> maskedFiles;

        public FormatterStats(int fileCount, long totalChars, long totalBytes, Types.DualTokens tokens,
                              int secretsMasked, List<String> maskedFiles) {
            this.fileCount = fileCount;
            this.totalChars = totalChars;
            this.totalBytes = totalBytes;
            this.tokens = tokens;
            this.secretsMasked = secretsMasked;
            this.maskedFiles = maskedFiles;
        }
    }

    public static final class FormatterInput {
        public Types.OutputFormat format = Types.OutputFormat.MARKDOWN;
        public List<FormatterFile> files = new ArrayList<>();
        public String tree = "";
        public String promptText = "";
        public FormatterStats stats;
        public boolean includeTree = true;
        public boolean includeSummary = true;
        public String tokenModel = "both";
        public boolean truncatedToFreeLimit = false;
    }

    private static int longestBacktickRun(String text) {
        int max = 0;
        int cur = 0;
        for (int i = 0; i < text.length(); i++) {
            if (text.charAt(i) == '`') {
                cur++;
                if (cur > max) max = cur;
            } else {
                cur = 0;
            }
        }
        return max;
    }

    public static String fenceFor(String content) {
        int len = Math.max(3, longestBacktickRun(content) + 1);
        return "`".repeat(len);
    }

    public static String escapeXmlText(String text) {
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    public static String escapeXmlAttr(String text) {
        return escapeXmlText(text).replace("\"", "&quot;");
    }

    public static String escapeJson(String text) {
        StringBuilder sb = new StringBuilder(text.length() + 16);
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            switch (c) {
                case '"': sb.append("\\\""); break;
                case '\\': sb.append("\\\\"); break;
                case '\b': sb.append("\\b"); break;
                case '\f': sb.append("\\f"); break;
                case '\n': sb.append("\\n"); break;
                case '\r': sb.append("\\r"); break;
                case '\t': sb.append("\\t"); break;
                default:
                    if (c < 0x20) {
                        sb.append(String.format("\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
            }
        }
        return sb.toString();
    }

    public static String tokenSummaryText(Types.DualTokens tokens, String model) {
        if ("claude".equals(model)) return "~" + Tokenizer.formatNumber(tokens.claude()) + " tokens (Claude)";
        if ("gpt".equals(model)) return "~" + Tokenizer.formatNumber(tokens.gpt()) + " tokens (GPT)";
        return "~" + Tokenizer.formatNumber(tokens.claude()) + " tokens (Claude) / ~" + Tokenizer.formatNumber(tokens.gpt()) + " (GPT)";
    }

    public static String formatMarkdown(FormatterInput input) {
        List<String> sections = new ArrayList<>();

        if (input.includeSummary) {
            List<String> bits = new ArrayList<>();
            bits.add("**Files:** " + input.stats.fileCount);
            bits.add("**Estimated tokens:** " + tokenSummaryText(input.stats.tokens, input.tokenModel));
            if (input.stats.secretsMasked > 0) bits.add("**Secrets masked:** " + input.stats.secretsMasked);
            if (input.truncatedToFreeLimit) bits.add("**Free tier limit:** first " + input.stats.fileCount + " files copied");
            sections.add("# Context Pack\n\n> " + String.join(" · ", bits));
        } else {
            sections.add("# Context Pack");
        }

        if (input.promptText != null && !input.promptText.isEmpty()) {
            sections.add(input.promptText);
        }

        if (input.includeTree && input.tree != null && !input.tree.isEmpty()) {
            sections.add("## File Tree\n\n```text\n" + input.tree + "\n```");
        }

        List<String> fileBlocks = new ArrayList<>();
        for (FormatterFile file : input.files) {
            String fence = fenceFor(file.content);
            String body = file.content.endsWith("\n") ? file.content.substring(0, file.content.length() - 1) : file.content;
            fileBlocks.add("### `" + file.path + "`\n\n" + fence + file.language + "\n" + body + "\n" + fence);
        }
        if (!fileBlocks.isEmpty()) {
            sections.add("## Files\n\n" + String.join("\n\n", fileBlocks));
        }

        return String.join("\n\n", sections) + "\n";
    }

    public static String formatClaudeXml(FormatterInput input) {
        List<String> parts = new ArrayList<>();
        if (input.promptText != null && !input.promptText.isEmpty()) {
            parts.add("<prompt>\n" + escapeXmlText(input.promptText) + "\n</prompt>");
        }
        StringBuilder attrs = new StringBuilder();
        attrs.append("version=\"").append(escapeXmlAttr(Config.PRODUCT_VERSION)).append("\"");
        attrs.append(" files=\"").append(input.stats.fileCount).append("\"");
        attrs.append(" estimated_tokens_claude=\"").append(input.stats.tokens.claude()).append("\"");
        attrs.append(" estimated_tokens_gpt=\"").append(input.stats.tokens.gpt()).append("\"");
        if (input.stats.secretsMasked > 0) attrs.append(" secrets_masked=\"").append(input.stats.secretsMasked).append("\"");
        if (input.truncatedToFreeLimit) attrs.append(" truncated=\"true\"");

        List<String> inner = new ArrayList<>();
        if (input.includeTree && input.tree != null && !input.tree.isEmpty()) {
            inner.add("<file_tree>\n" + escapeXmlText(input.tree) + "\n</file_tree>");
        }
        for (FormatterFile file : input.files) {
            inner.add("<file path=\"" + escapeXmlAttr(file.path) + "\" language=\"" + escapeXmlAttr(file.language)
                    + "\" tokens=\"" + file.tokens.claude() + "\">\n" + escapeXmlText(file.content) + "</file>");
        }
        parts.add("<context_pack " + attrs + ">\n" + String.join("\n", inner) + "\n</context_pack>");
        return String.join("\n\n", parts) + "\n";
    }

    public static String formatJson(FormatterInput input) {
        StringBuilder sb = new StringBuilder();
        sb.append("{\n");
        sb.append("  \"generator\": \"ContextPack\",\n");
        sb.append("  \"version\": \"").append(escapeJson(Config.PRODUCT_VERSION)).append("\",\n");
        sb.append("  \"format\": \"json\",\n");
        if (input.promptText != null && !input.promptText.isEmpty()) {
            sb.append("  \"prompt\": \"").append(escapeJson(input.promptText)).append("\",\n");
        }
        if (input.includeTree && input.tree != null && !input.tree.isEmpty()) {
            sb.append("  \"tree\": \"").append(escapeJson(input.tree)).append("\",\n");
        }
        sb.append("  \"files\": [");
        if (!input.files.isEmpty()) sb.append("\n");
        for (int i = 0; i < input.files.size(); i++) {
            FormatterFile file = input.files.get(i);
            sb.append("    {\n");
            sb.append("      \"path\": \"").append(escapeJson(file.path)).append("\",\n");
            sb.append("      \"language\": \"").append(escapeJson(file.language)).append("\",\n");
            sb.append("      \"bytes\": ").append(file.bytes).append(",\n");
            sb.append("      \"tokens\": { \"claude\": ").append(file.tokens.claude())
                    .append(", \"gpt\": ").append(file.tokens.gpt()).append(" },\n");
            sb.append("      \"content\": \"").append(escapeJson(file.content)).append("\"\n");
            sb.append("    }").append(i < input.files.size() - 1 ? "," : "").append("\n");
        }
        sb.append(input.files.isEmpty() ? "],\n" : "  ],\n");
        sb.append("  \"stats\": {\n");
        sb.append("    \"fileCount\": ").append(input.stats.fileCount).append(",\n");
        sb.append("    \"totalChars\": ").append(input.stats.totalChars).append(",\n");
        sb.append("    \"totalBytes\": ").append(input.stats.totalBytes).append(",\n");
        sb.append("    \"estimatedTokens\": { \"claude\": ").append(input.stats.tokens.claude())
                .append(", \"gpt\": ").append(input.stats.tokens.gpt()).append(" },\n");
        sb.append("    \"secretsMasked\": ").append(input.stats.secretsMasked).append(",\n");
        sb.append("    \"maskedFiles\": [");
        for (int i = 0; i < input.stats.maskedFiles.size(); i++) {
            if (i > 0) sb.append(", ");
            sb.append("\"").append(escapeJson(input.stats.maskedFiles.get(i))).append("\"");
        }
        sb.append("],\n");
        sb.append("    \"truncatedToFreeLimit\": ").append(input.truncatedToFreeLimit).append("\n");
        sb.append("  }\n");
        sb.append("}\n");
        return sb.toString();
    }

    public static String formatBundle(FormatterInput input) {
        if (input.format == Types.OutputFormat.CLAUDE_XML) return formatClaudeXml(input);
        if (input.format == Types.OutputFormat.JSON) return formatJson(input);
        return formatMarkdown(input);
    }
}
