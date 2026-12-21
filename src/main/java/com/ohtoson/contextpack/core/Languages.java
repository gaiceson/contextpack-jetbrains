package com.ohtoson.contextpack.core;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** File extension / basename -> Markdown fence language and binary detection. */
public final class Languages {
    private Languages() {}

    private static final Map<String, String> EXTENSION_LANGUAGE = new HashMap<>();
    private static final Map<String, String> BASENAME_LANGUAGE = new HashMap<>();
    private static final Set<String> BINARY_EXTENSIONS = new HashSet<>();

    static {
        String[][] ext = {
                {"ts", "typescript"}, {"tsx", "tsx"}, {"mts", "typescript"}, {"cts", "typescript"},
                {"js", "javascript"}, {"jsx", "jsx"}, {"mjs", "javascript"}, {"cjs", "javascript"},
                {"json", "json"}, {"jsonc", "jsonc"}, {"json5", "json5"},
                {"md", "markdown"}, {"mdx", "mdx"}, {"txt", "text"},
                {"py", "python"}, {"pyi", "python"}, {"ipynb", "json"},
                {"java", "java"}, {"kt", "kotlin"}, {"kts", "kotlin"}, {"scala", "scala"}, {"groovy", "groovy"},
                {"go", "go"}, {"rs", "rust"}, {"rb", "ruby"}, {"php", "php"}, {"cs", "csharp"}, {"fs", "fsharp"},
                {"c", "c"}, {"h", "c"}, {"cc", "cpp"}, {"cpp", "cpp"}, {"cxx", "cpp"}, {"hpp", "cpp"}, {"hh", "cpp"},
                {"m", "objectivec"}, {"mm", "objectivec"}, {"swift", "swift"}, {"dart", "dart"}, {"lua", "lua"},
                {"pl", "perl"}, {"r", "r"}, {"sql", "sql"},
                {"html", "html"}, {"htm", "html"}, {"xml", "xml"}, {"svg", "xml"},
                {"css", "css"}, {"scss", "scss"}, {"sass", "sass"}, {"less", "less"},
                {"vue", "vue"}, {"svelte", "svelte"}, {"astro", "astro"},
                {"sh", "bash"}, {"bash", "bash"}, {"zsh", "bash"}, {"fish", "fish"},
                {"bat", "bat"}, {"cmd", "bat"}, {"ps1", "powershell"},
                {"yml", "yaml"}, {"yaml", "yaml"}, {"toml", "toml"}, {"ini", "ini"}, {"cfg", "ini"}, {"conf", "ini"},
                {"env", "dotenv"}, {"properties", "properties"},
                {"graphql", "graphql"}, {"gql", "graphql"}, {"proto", "protobuf"}, {"prisma", "prisma"},
                {"tf", "hcl"}, {"tfvars", "hcl"}, {"hcl", "hcl"},
                {"dockerfile", "dockerfile"}, {"gradle", "groovy"}, {"makefile", "makefile"}, {"cmake", "cmake"},
                {"tex", "latex"}, {"sol", "solidity"}, {"zig", "zig"},
                {"ex", "elixir"}, {"exs", "elixir"}, {"erl", "erlang"}, {"clj", "clojure"}, {"hs", "haskell"}, {"ml", "ocaml"},
                {"diff", "diff"}, {"patch", "diff"}, {"csv", "csv"}, {"tsv", "tsv"}
        };
        for (String[] e : ext) EXTENSION_LANGUAGE.put(e[0], e[1]);

        String[][] base = {
                {"dockerfile", "dockerfile"}, {"makefile", "makefile"}, {"gnumakefile", "makefile"},
                {"cmakelists.txt", "cmake"}, {"rakefile", "ruby"}, {"gemfile", "ruby"},
                {".bashrc", "bash"}, {".zshrc", "bash"}, {".env", "dotenv"}
        };
        for (String[] b : base) BASENAME_LANGUAGE.put(b[0], b[1]);

        String[] binary = {
                "png", "jpg", "jpeg", "gif", "bmp", "webp", "ico", "tif", "tiff", "psd", "heic", "avif",
                "pdf", "zip", "gz", "tgz", "tar", "7z", "rar", "jar", "war", "ear", "bz2", "xz", "zst",
                "exe", "dll", "so", "dylib", "o", "obj", "lib", "a", "bin", "class", "wasm", "node", "pyc", "pyo", "pyd",
                "mp3", "mp4", "mov", "avi", "mkv", "webm", "wav", "flac", "ogg", "m4a", "aac", "3gp",
                "woff", "woff2", "ttf", "otf", "eot",
                "fig", "sketch", "xd", "blend", "fbx", "glb", "gltf",
                "db", "sqlite", "sqlite3", "realm", "pak", "dmg", "iso", "msi", "apk", "ipa", "deb", "rpm", "lockb"
        };
        for (String b : binary) BINARY_EXTENSIONS.add(b);
    }

    public static String basenameOf(String filePath) {
        if (filePath == null) return "";
        String normalized = filePath.replace('\\', '/');
        int idx = normalized.lastIndexOf('/');
        return idx >= 0 ? normalized.substring(idx + 1) : normalized;
    }

    public static String getExtensionLower(String filePath) {
        String base = basenameOf(filePath).toLowerCase(Locale.ROOT);
        if (base.isEmpty()) return "";
        int dot = base.lastIndexOf('.');
        if (dot <= 0) return "";
        return base.substring(dot + 1);
    }

    public static String detectLanguage(String filePath) {
        String base = basenameOf(filePath).toLowerCase(Locale.ROOT);
        if (BASENAME_LANGUAGE.containsKey(base)) return BASENAME_LANGUAGE.get(base);
        if (base.equals(".env") || base.startsWith(".env.")) return "dotenv";
        if (base.startsWith("dockerfile.")) return "dockerfile";
        if (base.startsWith("makefile.")) return "makefile";
        String ext = getExtensionLower(base);
        if (!ext.isEmpty() && EXTENSION_LANGUAGE.containsKey(ext)) return EXTENSION_LANGUAGE.get(ext);
        return "plaintext";
    }

    public static boolean isBinaryPath(String filePath) {
        String ext = getExtensionLower(filePath);
        return !ext.isEmpty() && BINARY_EXTENSIONS.contains(ext);
    }

    /** NUL byte / replacement-character check for content decoded as UTF-8. */
    public static boolean looksBinaryText(String content) {
        if (content == null || content.isEmpty()) return false;
        String sample = content.length() > 8192 ? content.substring(0, 8192) : content;
        if (sample.indexOf('\u0000') >= 0) return true;
        int replacement = 0;
        for (int i = 0; i < sample.length(); i++) {
            if (sample.charAt(i) == 0xfffd) replacement++;
        }
        return (double) replacement / sample.length() > 0.1;
    }
}
