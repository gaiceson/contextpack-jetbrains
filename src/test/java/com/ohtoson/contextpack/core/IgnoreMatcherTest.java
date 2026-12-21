package com.ohtoson.contextpack.core;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class IgnoreMatcherTest {

    @Test
    void ignoresCommentsBlankLinesAndSimpleNames() {
        IgnoreMatcher m = IgnoreMatcher.fromTexts("# comment\n\n*.log\nsecret.txt\n");
        assertTrue(m.ignores("debug.log"));
        assertTrue(m.ignores("logs/error.log"));
        assertTrue(m.ignores("secret.txt"));
        assertTrue(m.ignores("sub/secret.txt"));
        assertFalse(m.ignores("src/main.ts"));
    }

    @Test
    void directoryPatternsIgnoreEverythingBelow() {
        IgnoreMatcher m = IgnoreMatcher.fromTexts("dist/\nnode_modules/\n");
        assertTrue(m.ignores("dist/bundle.js"));
        assertTrue(m.ignores("node_modules/x/index.js"));
        assertTrue(m.ignoresDirectory("dist"));
        assertFalse(m.ignores("src/distribution.ts"));
    }

    @Test
    void anchoredPatterns() {
        IgnoreMatcher m = IgnoreMatcher.fromTexts("/dist\nsrc/*.ts\n");
        assertTrue(m.ignores("dist/bundle.js"));
        assertTrue(m.ignores("src/a.ts"));
        assertFalse(m.ignores("src/nested/a.ts"), "src/*.ts should not match nested dirs");
    }

    @Test
    void doubleStarAndQuestionMark() {
        IgnoreMatcher m = IgnoreMatcher.fromTexts("**/tmp\nsrc/**/gen\na?.txt\n");
        assertTrue(m.ignores("tmp/x.txt"));
        assertTrue(m.ignores("a/b/tmp/x.txt"));
        assertTrue(m.ignores("src/x/y/gen/z.ts"));
        assertTrue(m.ignores("ab.txt"));
        assertFalse(m.ignores("abc.txt"));
    }

    @Test
    void negationReIncludes() {
        IgnoreMatcher m = IgnoreMatcher.fromTexts("*.log\n!important.log\n");
        assertTrue(m.ignores("debug.log"));
        assertFalse(m.ignores("important.log"));
    }

    @Test
    void characterClass() {
        IgnoreMatcher m = IgnoreMatcher.fromTexts("file[0-9].txt\n");
        assertTrue(m.ignores("file1.txt"));
        assertFalse(m.ignores("filea.txt"));
    }

    @Test
    void alwaysIgnoredPatternsAndMultipleSources() {
        IgnoreMatcher m = IgnoreMatcher.fromSources(
                List.of(Config.ALWAYS_IGNORED_PATTERNS),
                List.of("dist/", "*.log"));
        assertTrue(m.ignores(".git/HEAD"));
        assertTrue(m.ignores("node_modules/a/b.js"));
        assertTrue(m.ignores("build/out.jar"));
        assertTrue(m.ignores("target/classes/A.class"));
        assertTrue(m.ignores(".idea/workspace.xml"));
        assertTrue(m.ignores("dist/bundle.js"));
        assertTrue(m.ignores("x.log"));
        assertFalse(m.ignores("src/app.java"));
        assertFalse(m.ignores("build.gradle.kts"));
    }
}
