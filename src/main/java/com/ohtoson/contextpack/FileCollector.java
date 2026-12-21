package com.ohtoson.contextpack;

import com.intellij.openapi.project.Project;
import com.intellij.openapi.project.ProjectUtil;
import com.intellij.openapi.vfs.VfsUtilCore;
import com.intellij.openapi.vfs.VirtualFile;
import com.ohtoson.contextpack.core.Config;
import com.ohtoson.contextpack.core.Languages;
import com.ohtoson.contextpack.core.Types;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Walks selected VirtualFiles (files and directories) into pure core inputs. */
public final class FileCollector {
    private FileCollector() {}

    private static final Set<String> PRUNED_DIRS = new HashSet<>(Arrays.asList(Config.ALWAYS_IGNORED_DIRS));

    public static final class Collected {
        public final List<Types.ContextFileInput> inputs;
        public final String gitignore;
        public final boolean hitSafetyCap;

        Collected(List<Types.ContextFileInput> inputs, String gitignore, boolean hitSafetyCap) {
            this.inputs = inputs;
            this.gitignore = gitignore;
            this.hitSafetyCap = hitSafetyCap;
        }
    }

    public static Collected collect(@Nullable Project project, @NotNull VirtualFile[] targets, int maxFileSizeKB) {
        VirtualFile base = project != null ? ProjectUtil.guessProjectDir(project) : null;
        List<VirtualFile> files = new ArrayList<>();
        Set<String> seenPaths = new HashSet<>();
        boolean hitCap = false;

        for (VirtualFile target : targets) {
            if (target == null || !target.isValid()) continue;
            hitCap |= walk(target, files, seenPaths);
            if (files.size() >= Config.MAX_COLLECT_FILES) {
                hitCap = true;
                break;
            }
        }

        List<Types.ContextFileInput> inputs = new ArrayList<>();
        for (VirtualFile vf : files) {
            String rel = base != null ? VfsUtilCore.getRelativePath(vf, base, '/') : null;
            if (rel == null || rel.isEmpty()) rel = vf.getName();
            String name = vf.getName();
            long length = vf.getLength();
            String content;
            if (Languages.isBinaryPath(name) || length > (long) maxFileSizeKB * 1024L) {
                // Too large or binary by extension: content not read; core filters it out using `bytes`.
                inputs.add(new Types.ContextFileInput(rel, "", length));
                continue;
            }
            try {
                content = new String(vf.contentsToByteArray(false), StandardCharsets.UTF_8);
            } catch (Exception e) {
                continue;
            }
            inputs.add(new Types.ContextFileInput(rel, content, length));
        }

        String gitignore = "";
        if (base != null) {
            VirtualFile gi = base.findChild(".gitignore");
            if (gi != null && gi.isValid() && !gi.isDirectory()) {
                try {
                    gitignore = VfsUtilCore.loadText(gi);
                } catch (Exception ignored) {
                    gitignore = "";
                }
            }
        }
        return new Collected(inputs, gitignore, hitCap);
    }

    /** Returns true when the safety cap was hit. */
    private static boolean walk(VirtualFile vf, List<VirtualFile> out, Set<String> seen) {
        if (vf == null || !vf.isValid()) return false;
        if (out.size() >= Config.MAX_COLLECT_FILES) return true;
        if (vf.isDirectory()) {
            if (PRUNED_DIRS.contains(vf.getName())) return false;
            VirtualFile[] children = vf.getChildren();
            for (VirtualFile child : children) {
                if (walk(child, out, seen)) return true;
            }
            return false;
        }
        String key = vf.getPath();
        if (seen.add(key)) out.add(vf);
        return false;
    }
}
