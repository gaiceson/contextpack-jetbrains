package com.ohtoson.contextpack.core;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class TreeAndLanguagesTest {

    @Test
    void normalizesPaths() {
        assertEquals("src/a.ts", TreeBuilder.normalizeRelativePath("./src\\a.ts"));
        assertEquals("a/b", TreeBuilder.normalizeRelativePath("/a//b/"));
        assertEquals("", TreeBuilder.normalizeRelativePath("  "));
    }

    @Test
    void buildsAsciiTreeWithDirsAndFiles() {
        List<String> paths = new ArrayList<>();
        paths.add("README.md");
        paths.add("src/index.ts");
        paths.add("src/utils/helpers.ts");
        paths.add("src/utils/math.ts");
        paths.add("test/index.test.ts");
        String tree = TreeBuilder.buildFileTree(paths);
        String expected = String.join("\n",
                "├── src/",
                "│   ├── utils/",
                "│   │   ├── helpers.ts",
                "│   │   └── math.ts",
                "│   └── index.ts",
                "├── test/",
                "│   └── index.test.ts",
                "└── README.md");
        assertEquals(expected, tree);
    }

    @Test
    void singleFileTree() {
        assertEquals("└── a.ts", TreeBuilder.buildFileTree(List.of("a.ts")));
    }

    @Test
    void detectsLanguages() {
        assertEquals("typescript", Languages.detectLanguage("src/a.ts"));
        assertEquals("tsx", Languages.detectLanguage("src/App.tsx"));
        assertEquals("python", Languages.detectLanguage("app.py"));
        assertEquals("kotlin", Languages.detectLanguage("Main.kt"));
        assertEquals("java", Languages.detectLanguage("Main.java"));
        assertEquals("go", Languages.detectLanguage("main.go"));
        assertEquals("ruby", Languages.detectLanguage("Gemfile"));
        assertEquals("dockerfile", Languages.detectLanguage("Dockerfile"));
        assertEquals("dockerfile", Languages.detectLanguage("Dockerfile.dev"));
        assertEquals("makefile", Languages.detectLanguage("Makefile"));
        assertEquals("dotenv", Languages.detectLanguage(".env"));
        assertEquals("dotenv", Languages.detectLanguage(".env.local"));
        assertEquals("yaml", Languages.detectLanguage("ci.yml"));
        assertEquals("markdown", Languages.detectLanguage("README.md"));
        assertEquals("groovy", Languages.detectLanguage("build.gradle"));
        assertEquals("plaintext", Languages.detectLanguage("LICENSE"));
        assertEquals("plaintext", Languages.detectLanguage("file.unknownext"));
    }

    @Test
    void binaryDetection() {
        assertTrue(Languages.isBinaryPath("logo.png"));
        assertTrue(Languages.isBinaryPath("archive.ZIP"));
        assertTrue(Languages.isBinaryPath("lib.jar"));
        assertFalse(Languages.isBinaryPath("src/a.ts"));
        assertFalse(Languages.isBinaryPath("Dockerfile"));
        assertFalse(Languages.looksBinaryText("hello world"));
        assertTrue(Languages.looksBinaryText("abc\u0000def"));
        assertFalse(Languages.looksBinaryText(""));
    }
}
