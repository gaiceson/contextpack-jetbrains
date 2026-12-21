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

/** Opens the live preview dialog with real-time token estimation and format/prompt switches. */
public class PreviewContextAction extends AnAction implements DumbAware {
    public PreviewContextAction() {
        super("Preview AI Context...", "Preview the context bundle with live Claude/GPT token estimates before copying", AllIcons.Actions.Preview);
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
        ContextPackActions.openPreview(project, targets);
    }
}
