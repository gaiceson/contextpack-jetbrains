package com.ohtoson.contextpack.core;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

/** Builds an ASCII file tree from workspace-relative POSIX paths. */
public final class TreeBuilder {
    private TreeBuilder() {}

    /** Deterministic, case-insensitive alphabetical order (ties broken case-sensitively). */
    public static final Comparator<String> PATH_ORDER =
            Comparator.comparing((String s) -> s.toLowerCase(java.util.Locale.ROOT)).thenComparing(Comparator.naturalOrder());

    private static final class TreeNode {
        final Map<String, TreeNode> dirs = new TreeMap<>(PATH_ORDER);
        final Set<String> files = new TreeSet<>(PATH_ORDER);
    }

    public static String normalizeRelativePath(String p) {
        if (p == null) return "";
        String out = p.replace('\\', '/').trim();
        while (out.startsWith("./")) out = out.substring(2);
        while (out.startsWith("/")) out = out.substring(1);
        String[] segments = out.split("/", -1);
        List<String> kept = new ArrayList<>();
        for (String seg : segments) {
            if (seg.isEmpty() || seg.equals(".")) continue;
            kept.add(seg);
        }
        return String.join("/", kept);
    }

    public static String buildFileTree(List<String> paths) {
        TreeNode root = new TreeNode();
        for (String raw : paths) {
            String p = normalizeRelativePath(raw);
            if (p.isEmpty()) continue;
            String[] parts = p.split("/");
            TreeNode node = root;
            for (int i = 0; i < parts.length - 1; i++) {
                node = node.dirs.computeIfAbsent(parts[i], k -> new TreeNode());
            }
            node.files.add(parts[parts.length - 1]);
        }

        List<String> lines = new ArrayList<>();
        walk(root, "", lines);
        return String.join("\n", lines);
    }

    private static void walk(TreeNode node, String prefix, List<String> lines) {
        List<String> dirNames = new ArrayList<>(node.dirs.keySet());
        List<String> fileNames = new ArrayList<>(node.files);
        dirNames.sort(PATH_ORDER);
        fileNames.sort(PATH_ORDER);

        List<String> names = new ArrayList<>();
        List<Boolean> isDirs = new ArrayList<>();
        for (String d : dirNames) { names.add(d); isDirs.add(true); }
        for (String f : fileNames) { names.add(f); isDirs.add(false); }

        for (int i = 0; i < names.size(); i++) {
            boolean isLast = i == names.size() - 1;
            String connector = isLast ? "└── " : "├── ";
            boolean isDir = isDirs.get(i);
            lines.add(prefix + connector + names.get(i) + (isDir ? "/" : ""));
            if (isDir) {
                walk(node.dirs.get(names.get(i)), prefix + (isLast ? "    " : "│   "), lines);
            }
        }
    }
}
