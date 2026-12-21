package com.ohtoson.contextpack.actions;

import com.intellij.icons.AllIcons;
import com.intellij.openapi.actionSystem.ActionUpdateThread;
import com.intellij.openapi.actionSystem.AnAction;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.actionSystem.CommonDataKeys;
import com.intellij.openapi.project.DumbAware;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.vfs.VirtualFile;
import com.ohtoson.contextpack.ContextPackActions;
import org.jetbrains.annotations.NotNull;

/** Bundles the file currently open in the editor. */
public class CopyActiveFileAction extends AnAction implements DumbAware {
    public CopyActiveFileAction() {
        super("Copy Active File AI Context", "Bundle the file open in the editor with its language-tagged code block and token estimate", AllIcons.Actions.Copy);
    }

    @Override
    public @NotNull ActionUpdateThread getActionUpdateThread() {
        return ActionUpdateThread.BGT;
    }

    @Override
    public void update(@NotNull AnActionEvent e) {
        Project project = e.getProject();
        VirtualFile file = e.getData(CommonDataKeys.VIRTUAL_FILE);
        e.getPresentation().setEnabledAndVisible(project != null && file != null && !file.isDirectory());
    }

    @Override
    public void actionPerformed(@NotNull AnActionEvent e) {
        Project project = e.getProject();
        VirtualFile file = e.getData(CommonDataKeys.VIRTUAL_FILE);
        if (project == null || file == null || file.isDirectory()) return;
        ContextPackActions.copyContextAsync(project, new VirtualFile[]{file}, false);
    }
}
