package com.ohtoson.contextpack.core;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import static com.ohtoson.contextpack.core.Fixtures.*;
import static org.junit.jupiter.api.Assertions.*;

class BundlerTest {
    private static Types.ContextFileInput file(String path) {
        return file(path, "// " + path + "\nexport const value = \"" + path + "\";\n");
    }

    private static Types.ContextFileInput file(String path, String content) {
        return new Types.ContextFileInput(path, content, Bundler.utf8ByteLength(content));
    }

    private static List<Types.ContextFileInput> manyFiles(int count) {
        List<Types.ContextFileInput> out = new ArrayList<>();
        for (int i = 1; i <= count; i++) out.add(file(String.format("src/file%02d.ts", i)));
        return out;
    }

    private static Types.BuildOptions baseOptions() {
        Types.BuildOptions o = new Types.BuildOptions();
        o.format = Types.OutputFormat.MARKDOWN;
        o.promptWrapper = Types.PromptWrapperId.NONE;
        o.includeTree = true;
        o.includeSummary = true;
        o.maskSecrets = false;
        o.respectGitignore = true;
        o.gitignore = "";
        o.maxFileSizeKB = 256;
        return o;
    }

    private static final Types.Entitlement FREE = Types.Entitlement.free();
    private static final Types.Entitlement PRO = Types.Entitlement.proEdition();

    // ---------- Free tier ----------

    @Test
    void bundlesSingleFileWithHeaderTreeAndCodeBlock() {
        Types.BundleResult res = Bundler.buildContextPack(List.of(file("src/a.ts")), baseOptions(), FREE);
        assertNull(res.gated);
        assertEquals(1, res.files.size());
        assertEquals("typescript", res.files.get(0).language);
        assertTrue(res.output.contains("# Context Pack"));
        assertTrue(res.output.contains("**Files:** 1"));
        assertTrue(res.output.contains("## File Tree"));
        assertTrue(res.output.contains("### `src/a.ts`"));
        assertTrue(res.output.contains("```typescript"));
        assertTrue(res.tokens.claude > 0 && res.tokens.gpt > 0);
        assertTrue(res.output.contains("~" + Tokenizer.formatNumber(res.tokens.claude) + " tokens (Claude)"));
    }

    @Test
    void allowsExactly15FilesOnFreeAndGates16th() {
        Types.BundleResult fifteen = Bundler.buildContextPack(manyFiles(15), baseOptions(), FREE);
        assertNull(fifteen.gated);
        assertEquals(15, fifteen.files.size());

        Types.BundleResult sixteen = Bundler.buildContextPack(manyFiles(16), baseOptions(), FREE);
        assertNotNull(sixteen.gated);
        assertEquals("free_file_limit", sixteen.gated.reason);
        assertEquals(16, sixteen.gated.fileCount);
        assertEquals(15, sixteen.gated.limit);
        assertEquals("", sixteen.output);
        assertEquals(0, sixteen.files.size());
    }

    @Test
    void truncatesToFirst15SortedFilesWhenRequested() {
        Types.BuildOptions opts = baseOptions();
        opts.truncateToFreeLimit = true;
        Types.BundleResult res = Bundler.buildContextPack(manyFiles(18), opts, FREE);
        assertNull(res.gated);
        assertTrue(res.truncatedToFreeLimit);
        assertEquals(15, res.files.size());
        assertFalse(res.files.stream().map(f -> f.path).collect(Collectors.toList()).contains("src/file16.ts"));
        assertEquals(3, res.skipped.stream().filter(s -> s.reason().equals("free_limit")).count());
        assertTrue(res.output.contains("Free tier limit"));
        assertTrue(res.output.contains("### `src/file01.ts`"));
    }

    @Test
    void gatesClaudeXmlAndJsonOnFree() {
        Types.BuildOptions xmlOpts = baseOptions();
        xmlOpts.format = Types.OutputFormat.CLAUDE_XML;
        Types.BundleResult xml = Bundler.buildContextPack(List.of(file("a.ts")), xmlOpts, FREE);
        assertEquals("pro_format_locked", xml.gated.reason);
        assertEquals("format", xml.gated.feature);
        assertEquals("", xml.output);

        Types.BuildOptions jsonOpts = baseOptions();
        jsonOpts.format = Types.OutputFormat.JSON;
        Types.BundleResult json = Bundler.buildContextPack(List.of(file("a.ts")), jsonOpts, FREE);
        assertEquals("pro_format_locked", json.gated.reason);
    }

    @Test
    void gatesPromptWrappersOnFree() {
        Types.BuildOptions opts = baseOptions();
        opts.promptWrapper = Types.PromptWrapperId.BUG_HUNT;
        Types.BundleResult res = Bundler.buildContextPack(List.of(file("a.ts")), opts, FREE);
        assertEquals("pro_prompt_locked", res.gated.reason);
        assertEquals("promptWrapper", res.gated.feature);
    }

    @Test
    void freeDoesNotMaskButReportsPotentialSecrets() {
        Types.ContextFileInput secretFile = file("src/config.ts", "export const apiKey = \"" + OPENAI_CLASSIC + "\";\n");
        Types.BuildOptions opts = baseOptions();
        opts.maskSecrets = true;
        Types.BundleResult res = Bundler.buildContextPack(List.of(secretFile), opts, FREE);
        assertFalse(res.maskingApplied);
        assertTrue(res.maskingSkippedForFree);
        assertEquals(0, res.secretsMasked);
        assertTrue(res.potentialSecretsUnmasked > 0);
        assertTrue(res.output.contains(OPENAI_CLASSIC));
        assertFalse(res.output.contains("[REDACTED]"));
    }

    @Test
    void reportsZeroPotentialSecretsForCleanCode() {
        Types.BuildOptions opts = baseOptions();
        opts.maskSecrets = true;
        Types.BundleResult res = Bundler.buildContextPack(List.of(file("src/a.ts")), opts, FREE);
        assertTrue(res.maskingSkippedForFree);
        assertEquals(0, res.potentialSecretsUnmasked);
    }

    // ---------- Pro tier ----------

    @Test
    void proAllowsUnlimitedFiles() {
        Types.BundleResult res = Bundler.buildContextPack(manyFiles(18), baseOptions(), PRO);
        assertNull(res.gated);
        assertEquals(18, res.files.size());
    }

    @Test
    void proClaudeXmlOutput() {
        Types.BuildOptions opts = baseOptions();
        opts.format = Types.OutputFormat.CLAUDE_XML;
        Types.BundleResult res = Bundler.buildContextPack(List.of(file("src/a.ts"), file("README.md", "# Hi")), opts, PRO);
        assertNull(res.gated);
        assertEquals(Types.OutputFormat.CLAUDE_XML, res.format);
        assertTrue(res.output.contains("<file path=\"src/a.ts\" language=\"typescript\""));
        assertTrue(res.output.contains("<file path=\"README.md\" language=\"markdown\""));
        assertTrue(res.output.contains("</context_pack>"));
    }

    @Test
    void proJsonOutputParsesWithMiniJson() {
        Types.BuildOptions opts = baseOptions();
        opts.format = Types.OutputFormat.JSON;
        Types.BundleResult res = Bundler.buildContextPack(List.of(file("src/a.ts")), opts, PRO);
        assertNull(res.gated);
        Object parsed = MiniJson.parse(res.output);
        assertTrue(parsed instanceof java.util.Map);
        @SuppressWarnings("unchecked")
        java.util.Map<String, Object> map = (java.util.Map<String, Object>) parsed;
        @SuppressWarnings("unchecked")
        List<Object> files = (List<Object>) map.get("files");
        assertEquals(1, files.size());
        @SuppressWarnings("unchecked")
        java.util.Map<String, Object> f0 = (java.util.Map<String, Object>) files.get(0);
        assertEquals("src/a.ts", f0.get("path"));
        @SuppressWarnings("unchecked")
        java.util.Map<String, Object> tokens = (java.util.Map<String, Object>) f0.get("tokens");
        assertTrue(((Number) tokens.get("claude")).intValue() > 0);
        @SuppressWarnings("unchecked")
        java.util.Map<String, Object> stats = (java.util.Map<String, Object>) map.get("stats");
        assertEquals(1, ((Number) stats.get("fileCount")).intValue());
        @SuppressWarnings("unchecked")
        java.util.Map<String, Object> est = (java.util.Map<String, Object>) stats.get("estimatedTokens");
        assertEquals(res.tokens.claude, ((Number) est.get("claude")).intValue());
        assertEquals(res.tokens.gpt, ((Number) est.get("gpt")).intValue());
    }

    @Test
    void proPrependsPromptWrappers() {
        Types.BuildOptions review = baseOptions();
        review.promptWrapper = Types.PromptWrapperId.CODE_REVIEW;
        Types.BundleResult res = Bundler.buildContextPack(List.of(file("src/a.ts")), review, PRO);
        assertNull(res.gated);
        assertTrue(res.output.contains("senior software engineer performing a thorough code review"));
        assertTrue(res.output.indexOf("senior software engineer") < res.output.indexOf("## File Tree"));

        Types.BuildOptions refactor = baseOptions();
        refactor.promptWrapper = Types.PromptWrapperId.REFACTOR;
        Types.BundleResult ref = Bundler.buildContextPack(List.of(file("src/a.ts")), refactor, PRO);
        assertTrue(ref.output.toLowerCase().contains("refactoring plan"));

        Types.BuildOptions xml = baseOptions();
        xml.format = Types.OutputFormat.CLAUDE_XML;
        xml.promptWrapper = Types.PromptWrapperId.BUG_HUNT;
        Types.BundleResult xmlRes = Bundler.buildContextPack(List.of(file("src/a.ts")), xml, PRO);
        assertTrue(xmlRes.output.contains("<prompt>"));
        assertTrue(xmlRes.output.toLowerCase().contains("debugging expert"));
    }

    @Test
    void proMasksSecretsAutomatically() {
        String content = String.join("\n",
                "export const openai = \"" + OPENAI_CLASSIC + "\";",
                "const gh = '" + GITHUB_CLASSIC + "';",
                "const aws = '" + AWS + "';");
        Types.BuildOptions opts = baseOptions();
        opts.maskSecrets = true;
        Types.BundleResult res = Bundler.buildContextPack(List.of(file("src/config.ts", content)), opts, PRO);
        assertTrue(res.maskingApplied);
        assertEquals(3, res.secretsMasked);
        assertFalse(res.output.contains("sk-abc"));
        assertFalse(res.output.contains("ghp_abc"));
        assertFalse(res.output.contains(AWS));
        assertTrue(res.output.contains("[REDACTED]"));
        assertTrue(res.output.contains("**Secrets masked:** 3"));
        assertEquals(3, res.files.get(0).secretsMasked);
    }

    @Test
    void proMasksEnvFilesAndRecordsMaskedFile() {
        Types.BuildOptions opts = baseOptions();
        opts.maskSecrets = true;
        Types.BundleResult res = Bundler.buildContextPack(
                List.of(file(".env.local", "NODE_ENV=production\nPORT=3000\nAPI_KEY=abc123456\n")), opts, PRO);
        assertEquals(3, res.secretsMasked);
        assertFalse(res.output.contains("production"));
        assertFalse(res.output.contains("3000"));
        assertTrue(res.output.contains("API_KEY=[REDACTED]"));
        assertTrue(res.output.contains(".env.local"));
    }

    @Test
    void proRespectsMaskSecretsFalse() {
        Types.ContextFileInput secretFile = file("src/a.ts", "const k = \"" + OPENAI_CLASSIC + "\";");
        Types.BuildOptions opts = baseOptions();
        opts.maskSecrets = false;
        Types.BundleResult res = Bundler.buildContextPack(List.of(secretFile), opts, PRO);
        assertFalse(res.maskingApplied);
        assertEquals(0, res.secretsMasked);
        assertTrue(res.output.contains(OPENAI_CLASSIC));
    }

    // ---------- Filtering ----------

    @Test
    void excludesGitignoreMatchesAndReportsSkipped() {
        List<Types.ContextFileInput> files = List.of(
                file("src/a.ts"), file("dist/bundle.js"), file("debug.log"), file("node_modules/x/index.js"));
        Types.BuildOptions opts = baseOptions();
        opts.gitignore = "dist/\n*.log\nnode_modules/\n";
        Types.BundleResult res = Bundler.buildContextPack(files, opts, FREE);
        assertEquals(List.of("src/a.ts"), res.files.stream().map(f -> f.path).collect(Collectors.toList()));
        assertTrue(res.skipped.contains(new Types.SkippedFile("dist/bundle.js", "ignored")));
        assertTrue(res.skipped.contains(new Types.SkippedFile("debug.log", "ignored")));
        assertTrue(res.skipped.contains(new Types.SkippedFile("node_modules/x/index.js", "ignored")));
    }

    @Test
    void excludesBuildOutputsEvenWithoutGitignore() {
        List<Types.ContextFileInput> files = List.of(
                file("src/a.ts"), file("build/out.js"), file("target/classes/A.java"), file(".idea/workspace.xml"), file(".git/HEAD"));
        Types.BundleResult res = Bundler.buildContextPack(files, baseOptions(), FREE);
        assertEquals(List.of("src/a.ts"), res.files.stream().map(f -> f.path).collect(Collectors.toList()));
        assertEquals(4, res.skipped.stream().filter(s -> s.reason().equals("ignored")).count());
    }

    @Test
    void excludesBinaryTooLargeEmpty() {
        List<Types.ContextFileInput> files = List.of(
                file("src/a.ts"),
                file("logo.png", "binarydata"),
                file("big.txt", "x".repeat(300 * 1024)),
                file("empty.txt", ""));
        Types.BundleResult res = Bundler.buildContextPack(files, baseOptions(), FREE);
        assertEquals(List.of("src/a.ts"), res.files.stream().map(f -> f.path).collect(Collectors.toList()));
        assertTrue(res.skipped.contains(new Types.SkippedFile("logo.png", "binary")));
        assertTrue(res.skipped.contains(new Types.SkippedFile("big.txt", "too_large")));
        assertTrue(res.skipped.contains(new Types.SkippedFile("empty.txt", "empty")));
    }

    @Test
    void respectsExcludePatterns() {
        Types.BuildOptions opts = baseOptions();
        opts.excludePatterns = List.of("*.min.js", "generated/");
        List<Types.ContextFileInput> files = List.of(file("src/a.ts"), file("src/app.min.js"), file("generated/x.java"));
        Types.BundleResult res = Bundler.buildContextPack(files, opts, FREE);
        assertEquals(List.of("src/a.ts"), res.files.stream().map(f -> f.path).collect(Collectors.toList()));
    }

    @Test
    void dedupesAndSortsPathsDeterministically() {
        List<Types.ContextFileInput> files = List.of(file("b.ts"), file("a.ts"), file("./a.ts"), file("c.ts"));
        Types.BundleResult res = Bundler.buildContextPack(files, baseOptions(), FREE);
        assertEquals(List.of("a.ts", "b.ts", "c.ts"), res.files.stream().map(f -> f.path).collect(Collectors.toList()));
    }

    @Test
    void emptyBundleReturnsEmptyOutput() {
        Types.BundleResult res = Bundler.buildContextPack(List.of(file("logo.png", "x")), baseOptions(), FREE);
        assertNull(res.gated);
        assertEquals("", res.output);
        assertEquals(0, res.files.size());
    }

    @Test
    void includeTreeAndSummaryCanBeDisabled() {
        Types.BuildOptions opts = baseOptions();
        opts.includeTree = false;
        opts.includeSummary = false;
        Types.BundleResult res = Bundler.buildContextPack(List.of(file("src/a.ts")), opts, FREE);
        assertTrue(res.output.startsWith("# Context Pack\n"));
        assertFalse(res.output.contains("## File Tree"));
        assertTrue(res.output.contains("### `src/a.ts`"));
    }

    @Test
    void codeFenceGrowsWhenContentContainsBackticks() {
        Types.ContextFileInput md = file("doc.md", "before\n````\ncode\n````\nafter");
        Types.BundleResult res = Bundler.buildContextPack(List.of(md), baseOptions(), FREE);
        assertTrue(res.output.contains("`````markdown"), "fence should be longer than the longest backtick run");
    }
}
