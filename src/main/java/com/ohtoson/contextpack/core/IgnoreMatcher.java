package com.ohtoson.contextpack.core;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

/**
 * A compact, dependency-free .gitignore matcher.
 *
 * Supported syntax: comments, blank lines, negation (`!`), directory-only
 * patterns (`build/`), anchored patterns (`/dist`, `src/*.ts`), `*`, `?`,
 * `**`, and simple `[...]` character classes.
 */
public final class IgnoreMatcher {

    public static final class Rule {
        public final String raw;
        public final boolean negated;
        public final boolean dirOnly;
        public final boolean anchored;
        public final Pattern regex;

        Rule(String raw, boolean negated, boolean dirOnly, boolean anchored, Pattern regex) {
            this.raw = raw;
            this.negated = negated;
            this.dirOnly = dirOnly;
            this.anchored = anchored;
            this.regex = regex;
        }
    }

    private final List<Rule> rules;

    private IgnoreMatcher(List<Rule> rules) {
        this.rules = rules;
    }

    public int ruleCount() {
        return rules.size();
    }

    private static String escapeRegex(char ch) {
        if (".*+?^$()|[]\\{}".indexOf(ch) >= 0) return "\\" + ch;
        return String.valueOf(ch);
    }

    static String globToRegexSource(String glob, boolean anchored) {
        StringBuilder out = new StringBuilder();
        int i = 0;
        int n = glob.length();
        while (i < n) {
            char ch = glob.charAt(i);
            if (ch == '*') {
                if (i + 1 < n && glob.charAt(i + 1) == '*') {
                    if (i + 2 < n && glob.charAt(i + 2) == '/') {
                        out.append("(?:.*/)?");
                        i += 3;
                        continue;
                    }
                    out.append(".*");
                    i += 2;
                    continue;
                }
                out.append("[^/]*");
                i++;
                continue;
            }
            if (ch == '?') {
                out.append("[^/]");
                i++;
                continue;
            }
            if (ch == '[') {
                int end = glob.indexOf(']', i + 1);
                if (end > i + 1) {
                    String body = glob.substring(i + 1, end);
                    if (body.startsWith("!")) body = "^" + body.substring(1);
                    body = body.replace("\\", "\\\\");
                    out.append('[').append(body).append(']');
                    i = end + 1;
                    continue;
                }
            }
            out.append(escapeRegex(ch));
            i++;
        }
        String prefix = anchored ? "^" : "(?:^|/)";
        return prefix + out + "$";
    }

    public static List<Rule> parseIgnoreLines(String text) {
        List<String> lines = new ArrayList<>();
        if (text != null && !text.isEmpty()) {
            for (String l : text.split("\r?\n", -1)) lines.add(l);
        }
        return parseIgnoreLines(lines);
    }

    public static List<Rule> parseIgnoreLines(Collection<String> source) {
        List<Rule> rules = new ArrayList<>();
        if (source == null) return rules;
        for (String rawLine : source) {
            if (rawLine == null) continue;
            String line = rawLine;
            if (line.isEmpty()) continue;
            if (line.endsWith("\r")) line = line.substring(0, line.length() - 1);
            while (line.endsWith(" ") && !line.endsWith("\\ ")) line = line.substring(0, line.length() - 1);
            if (line.trim().isEmpty()) continue;
            if (line.startsWith("#")) continue;

            boolean negated = false;
            if (line.startsWith("!")) {
                negated = true;
                line = line.substring(1);
            } else if (line.startsWith("\\#") || line.startsWith("\\!")) {
                line = line.substring(1);
            }
            if (line.isEmpty()) continue;

            line = line.replace('\\', '/');

            boolean dirOnly = false;
            if (line.endsWith("/")) {
                dirOnly = true;
                line = line.replaceAll("/+$", "");
            }
            if (line.isEmpty()) continue;

            boolean anchored = false;
            if (line.startsWith("/")) {
                anchored = true;
                line = line.replaceAll("^/+", "");
            } else if (line.contains("/")) {
                anchored = true;
            }
            if (line.isEmpty()) continue;

            Pattern regex;
            try {
                regex = Pattern.compile(globToRegexSource(line, anchored));
            } catch (PatternSyntaxException e) {
                continue;
            }
            rules.add(new Rule(rawLine.trim(), negated, dirOnly, anchored, regex));
        }
        return rules;
    }

    @SafeVarargs
    public static IgnoreMatcher fromSources(Collection<String>... sources) {
        List<Rule> all = new ArrayList<>();
        if (sources != null) {
            for (Collection<String> source : sources) {
                if (source != null) all.addAll(parseIgnoreLines(source));
            }
        }
        return new IgnoreMatcher(all);
    }

    public static IgnoreMatcher fromTexts(String... sources) {
        List<Rule> all = new ArrayList<>();
        if (sources != null) {
            for (String source : sources) {
                if (source != null) all.addAll(parseIgnoreLines(source));
            }
        }
        return new IgnoreMatcher(all);
    }

    private static List<String> ancestorsOf(String path) {
        String[] parts = path.split("/");
        List<String> out = new ArrayList<>();
        for (int i = 1; i < parts.length; i++) {
            out.add(String.join("/", java.util.Arrays.copyOfRange(parts, 0, i)));
        }
        return out;
    }

    /**
     * Returns true when `relativePath` is ignored by the rules.
     * A rule that matches a parent directory also ignores everything below it.
     */
    public boolean ignores(String relativePath) {
        String path = TreeBuilder.normalizeRelativePath(relativePath);
        if (path.isEmpty()) return false;
        List<String> ancestors = ancestorsOf(path);
        boolean ignored = false;
        for (Rule rule : rules) {
            boolean direct = rule.regex.matcher(path).find();
            boolean parentMatch = false;
            if (!direct) {
                for (String dir : ancestors) {
                    if (rule.regex.matcher(dir).find()) {
                        parentMatch = true;
                        break;
                    }
                }
            }
            if (direct) {
                ignored = !rule.negated;
            } else if (parentMatch && !rule.negated) {
                ignored = true;
            }
        }
        return ignored;
    }

    /** True when a directory path itself is ignored (used to prune folder walks). */
    public boolean ignoresDirectory(String relativePath) {
        String path = TreeBuilder.normalizeRelativePath(relativePath);
        if (path.isEmpty()) return false;
        boolean ignored = false;
        for (Rule rule : rules) {
            if (rule.regex.matcher(path).find()) {
                ignored = !rule.negated;
            }
        }
        return ignored;
    }
}
