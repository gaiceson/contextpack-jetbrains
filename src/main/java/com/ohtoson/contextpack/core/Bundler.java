package com.ohtoson.contextpack.core;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Pure core: filters, gates, masks and formats a context bundle.
 * Contains no IDE imports so it can be exhaustively unit tested.
 */
public final class Bundler {
    private Bundler() {}

    public static long utf8ByteLength(String text) {
        return text.getBytes(StandardCharsets.UTF_8).length;
    }

    public static String makeGateMessage(String reason, int fileCount, String feature, String format) {
        switch (reason) {
            case "free_file_limit":
                return "This selection has " + fileCount + " files, but the Free tier bundles up to "
                        + Config.FREE_MAX_FILES + " files at a time. Upgrade to ContextPack Pro ($19 lifetime) for unlimited files, or copy the first "
                        + Config.FREE_MAX_FILES + ".";
            case "pro_format_locked":
                return "The \"" + (format != null ? format : "advanced")
                        + "\" output format is a Pro feature. The Free tier outputs Markdown. Upgrade to ContextPack Pro ($19 lifetime) to unlock Claude XML and JSON output.";
            case "pro_prompt_locked":
                return "Prompt wrappers (Code Review / Bug Hunt / Refactor) are a Pro feature. Upgrade to ContextPack Pro ($19 lifetime) to unlock them.";
            default:
                return "This feature requires ContextPack Pro ($19 lifetime).";
        }
    }

    private static Types.BundleResult gatedResult(Types.GateInfo gate, List<Types.SkippedFile> skipped,
                                                   Types.OutputFormat format, boolean maskingSkippedForFree) {
        Types.BundleResult r = new Types.BundleResult();
        r.output = "";
        r.format = format;
        r.skipped = skipped;
        r.maskingSkippedForFree = maskingSkippedForFree;
        r.gated = gate;
        return r;
    }

    public static Types.BundleResult buildContextPack(List<Types.ContextFileInput> inputFiles,
                                                      Types.BuildOptions options,
                                                      Types.Entitlement entitlement) {
        Types.BuildOptions opts = options == null ? new Types.BuildOptions() : options.copy();
        boolean pro = entitlement != null && entitlement.pro();
        List<Types.SkippedFile> skipped = new ArrayList<>();

        // 1) Normalize, dedupe and sort paths deterministically.
        Map<String, Types.ContextFileInput> byPath = new LinkedHashMap<>();
        if (inputFiles != null) {
            for (Types.ContextFileInput file : inputFiles) {
                if (file == null) continue;
                String path = TreeBuilder.normalizeRelativePath(file.path());
                if (path.isEmpty()) continue;
                if (!byPath.containsKey(path)) {
                    byPath.put(path, new Types.ContextFileInput(path, file.content() == null ? "" : file.content(), file.bytes()));
                }
            }
        }
        List<Types.ContextFileInput> sortedInputs = new ArrayList<>(byPath.values());
        sortedInputs.sort(Comparator.comparing(Types.ContextFileInput::path, TreeBuilder.PATH_ORDER));

        // 2) Filter: binary, ignored, too large, empty.
        List<String> excl = new ArrayList<>();
        if (opts.excludePatterns != null) excl.addAll(opts.excludePatterns);
        IgnoreMatcher matcher = IgnoreMatcher.fromSources(
                Types.listOf(Config.ALWAYS_IGNORED_PATTERNS),
                Types.listOf((opts.respectGitignore && opts.gitignore != null ? opts.gitignore : "").split("\r?\n", -1)),
                Types.listOf(String.join("\n", excl).split("\r?\n", -1))
        );
        List<Types.ContextFileInput> accepted = new ArrayList<>();
        for (Types.ContextFileInput file : sortedInputs) {
            String content = file.content() == null ? "" : file.content();
            if (Languages.isBinaryPath(file.path()) || Languages.looksBinaryText(content)) {
                skipped.add(new Types.SkippedFile(file.path(), "binary"));
                continue;
            }
            if (matcher.ignores(file.path())) {
                skipped.add(new Types.SkippedFile(file.path(), "ignored"));
                continue;
            }
            long bytes = file.bytes() != null && file.bytes() >= 0 ? file.bytes() : utf8ByteLength(content);
            if (bytes / 1024.0 > opts.maxFileSizeKB) {
                skipped.add(new Types.SkippedFile(file.path(), "too_large"));
                continue;
            }
            if (content.isEmpty()) {
                skipped.add(new Types.SkippedFile(file.path(), "empty"));
                continue;
            }
            accepted.add(new Types.ContextFileInput(file.path(), content, bytes));
        }

        boolean maskingSkippedForFree = !pro && opts.maskSecrets;

        // 3) Tier gates for Pro-only output options.
        if (!pro && opts.format != Types.OutputFormat.MARKDOWN) {
            return gatedResult(
                    new Types.GateInfo("pro_format_locked",
                            makeGateMessage("pro_format_locked", accepted.size(), "format", opts.format.id),
                            accepted.size(), Config.FREE_MAX_FILES, "format"),
                    skipped, Types.OutputFormat.MARKDOWN, maskingSkippedForFree);
        }
        if (!pro && opts.promptWrapper != Types.PromptWrapperId.NONE) {
            return gatedResult(
                    new Types.GateInfo("pro_prompt_locked",
                            makeGateMessage("pro_prompt_locked", accepted.size(), "promptWrapper", null),
                            accepted.size(), Config.FREE_MAX_FILES, "promptWrapper"),
                    skipped, opts.format, maskingSkippedForFree);
        }

        // 4) Free file-count limit.
        List<Types.ContextFileInput> effectiveFiles = accepted;
        boolean truncatedToFreeLimit = false;
        if (!pro && accepted.size() > Config.FREE_MAX_FILES) {
            if (opts.truncateToFreeLimit) {
                effectiveFiles = new ArrayList<>(accepted.subList(0, Config.FREE_MAX_FILES));
                for (Types.ContextFileInput extra : accepted.subList(Config.FREE_MAX_FILES, accepted.size())) {
                    skipped.add(new Types.SkippedFile(extra.path(), "free_limit"));
                }
                truncatedToFreeLimit = true;
            } else {
                return gatedResult(
                        new Types.GateInfo("free_file_limit", makeGateMessage("free_file_limit", accepted.size(), null, null),
                                accepted.size(), Config.FREE_MAX_FILES, null),
                        skipped, opts.format, maskingSkippedForFree);
            }
        }

        // 5) Build bundled files (Pro masking applies here).
        boolean maskingApplied = pro && opts.maskSecrets;
        int secretsMasked = 0;
        int potentialSecretsUnmasked = 0;
        List<String> maskedFiles = new ArrayList<>();
        List<Types.BundledFile> bundled = new ArrayList<>();
        for (Types.ContextFileInput file : effectiveFiles) {
            String content = file.content();
            int fileFindings = 0;
            if (maskingApplied) {
                Secrets.MaskResult masked = Secrets.maskSecrets(content, file.path());
                content = masked.text;
                fileFindings = masked.findings.size();
                if (fileFindings > 0) maskedFiles.add(file.path());
                secretsMasked += fileFindings;
            } else if (maskingSkippedForFree) {
                potentialSecretsUnmasked += Secrets.maskSecrets(content, file.path()).findings.size();
            }
            Types.DualTokens tokens = Tokenizer.estimateTokensBoth(content);
            long bytes = file.bytes() != null ? file.bytes() : utf8ByteLength(content);
            bundled.add(new Types.BundledFile(file.path(), Languages.detectLanguage(file.path()), content, bytes, tokens, fileFindings));
        }

        // 6) Nothing left to bundle.
        Types.BundleResult result = new Types.BundleResult();
        result.format = opts.format;
        result.skipped = skipped;
        result.maskingApplied = maskingApplied;
        result.maskingSkippedForFree = maskingSkippedForFree;
        result.potentialSecretsUnmasked = potentialSecretsUnmasked;
        result.truncatedToFreeLimit = truncatedToFreeLimit;
        if (bundled.isEmpty()) {
            return result;
        }

        // 7) Tree + prompt + stats.
        List<String> bundledPaths = new ArrayList<>();
        for (Types.BundledFile f : bundled) bundledPaths.add(f.path);
        String tree = opts.includeTree ? TreeBuilder.buildFileTree(bundledPaths) : "";
        String promptText = pro ? Prompts.getPromptText(opts.promptWrapper) : "";
        long totalChars = 0, totalBytes = 0;
        int sumClaude = 0, sumGpt = 0;
        List<Formatters.FormatterFile> formatterFiles = new ArrayList<>();
        for (Types.BundledFile f : bundled) {
            totalChars += f.content.length();
            totalBytes += f.bytes;
            sumClaude += f.tokens.claude();
            sumGpt += f.tokens.gpt();
            formatterFiles.add(new Formatters.FormatterFile(f.path, f.language, f.content, f.bytes, f.tokens));
        }
        String extraText = joinNonEmpty("\n", promptText, tree);
        Types.DualTokens extraTokens = extraText.isEmpty() ? new Types.DualTokens(0, 0) : Tokenizer.estimateTokensBoth(extraText);
        Types.DualTokens payloadTokens = new Types.DualTokens(sumClaude + extraTokens.claude(), sumGpt + extraTokens.gpt());

        Formatters.FormatterInput formatterInput = new Formatters.FormatterInput();
        formatterInput.format = opts.format;
        formatterInput.files = formatterFiles;
        formatterInput.tree = tree;
        formatterInput.promptText = promptText;
        formatterInput.includeTree = opts.includeTree;
        formatterInput.includeSummary = opts.includeSummary;
        formatterInput.tokenModel = opts.tokenModel == null ? "both" : opts.tokenModel;
        formatterInput.truncatedToFreeLimit = truncatedToFreeLimit;

        String output;
        Types.DualTokens finalTokens = payloadTokens;
        int totalMasked = secretsMasked;
        if (opts.format == Types.OutputFormat.JSON) {
            formatterInput.stats = new Formatters.FormatterStats(bundled.size(), totalChars, totalBytes, payloadTokens, secretsMasked, maskedFiles);
            output = Formatters.formatBundle(formatterInput);
        } else {
            // Two-pass: measure the real output (including the header) and refresh the header.
            formatterInput.stats = new Formatters.FormatterStats(bundled.size(), totalChars, totalBytes, payloadTokens, secretsMasked, maskedFiles);
            String firstPass = Formatters.formatBundle(formatterInput);
            finalTokens = Tokenizer.estimateTokensBoth(firstPass);
            formatterInput.stats = new Formatters.FormatterStats(bundled.size(), totalChars, totalBytes, finalTokens, secretsMasked, maskedFiles);
            output = Formatters.formatBundle(formatterInput);
        }

        result.output = output;
        result.files = bundled;
        result.tree = tree;
        result.tokens = new Types.TokenStats(finalTokens.claude(), finalTokens.gpt(), totalChars, totalBytes);
        result.secretsMasked = totalMasked;
        result.gated = null;
        return result;
    }

    private static String joinNonEmpty(String sep, String a, String b) {
        boolean hasA = a != null && !a.isEmpty();
        boolean hasB = b != null && !b.isEmpty();
        if (hasA && hasB) return a + sep + b;
        if (hasA) return a;
        if (hasB) return b;
        return "";
    }
}
