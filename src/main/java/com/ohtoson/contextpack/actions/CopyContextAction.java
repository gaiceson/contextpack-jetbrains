package com.ohtoson.contextpack.actions;

import com.intellij.icons.AllIcons;
import com.intellij.openapi.actionSystem.ActionUpdateThread;
import com.intellij.openapi.actionSystem.AnAction;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.project.DumbAware;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.vfs.VirtualFile;
import com.ohtoson.contextpack.ContextPackActions;
import org.jetbrains.annotations.NotNull;

/** Right-click (Project view / Editor) or Tools -> Copy AI Context. */
public class CopyContextAction extends AnAction implements DumbAware {
    public CopyContextAction() {
        super("Copy AI Context", "Bundle the selected file(s) or folder(s) with a file tree, code blocks and estimated Claude/GPT token counts", AllIcons.Actions.Copy);
    }

    @Override
    public @NotNull ActionUpdateThread getActionUpdateThread() {
        return ActionUpdateThread.BGT;
    }

    @Override
    public void update(@NotNull AnActionEvent e) {
        Project project = e.getProject();
        VirtualFile[] targets = ContextPackActions.targets(e);
        e.getPresentation().setEnabledAndVisible(project != null && targets != null && targets.length > 0);
    }

    @Override
    public void actionPerformed(@NotNull AnActionEvent e) {
        Project project = e.getProject();
        VirtualFile[] targets = ContextPackActions.targets(e);
        if (project == null || targets == null || targets.length == 0) return;
        ContextPackActions.copyContextAsync(project, targets, false);
    }
}
