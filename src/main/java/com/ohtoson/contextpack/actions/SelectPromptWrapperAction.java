package com.ohtoson.contextpack.actions;

import com.intellij.notification.NotificationType;
import com.intellij.openapi.actionSystem.ActionUpdateThread;
import com.intellij.openapi.actionSystem.AnAction;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.project.DumbAware;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.ui.Messages;
import com.ohtoson.contextpack.ContextPackActions;
import com.ohtoson.contextpack.ContextPackLicenseService;
import com.ohtoson.contextpack.ContextPackSettingsService;
import com.ohtoson.contextpack.core.Prompts;
import com.ohtoson.contextpack.core.Types;
import org.jetbrains.annotations.NotNull;

/** Tools -> ContextPack -> Prompt Wrapper (Code Review / Bug Hunt / Refactor). */
public class SelectPromptWrapperAction extends AnAction implements DumbAware {
    public SelectPromptWrapperAction() {
        super("Prompt Wrapper (Code Review / Bug Hunt / Refactor)...", "Choose an instruction prompt to prepend to bundled context (Pro feature)", null);
    }

    @Override
    public @NotNull ActionUpdateThread getActionUpdateThread() {
        return ActionUpdateThread.BGT;
    }

    @Override
    public void actionPerformed(@NotNull AnActionEvent e) {
        Project project = e.getProject();
        ContextPackSettingsService settings = ContextPackSettingsService.getInstance();
        Types.PromptWrapperId[] values = Types.PromptWrapperId.values();
        String[] labels = new String[values.length];
        int current = 0;
        for (int i = 0; i < values.length; i++) {
            boolean proOnly = values[i] != Types.PromptWrapperId.NONE;
            labels[i] = values[i].label + (proOnly ? " (Pro)" : "");
            if (values[i] == settings.getPromptWrapper()) current = i;
        }
        int choice = Messages.showChooseDialog(project,
                "Select a prompt wrapper to prepend to the context bundle:",
                "ContextPack — Prompt Wrapper",
                Messages.getQuestionIcon(), labels, labels[current]);
        if (choice < 0 || choice >= values.length) return;
        settings.setPromptWrapper(values[choice]);
        boolean locked = values[choice] != Types.PromptWrapperId.NONE && !ContextPackLicenseService.getInstance().isPro();
        ContextPackActions.notification("ContextPack — prompt wrapper",
                "Prompt wrapper set to " + values[choice].label + " — " + Prompts.describe(values[choice])
                        + (locked ? " (Pro feature — bundles will ask you to upgrade until a license is activated.)" : ""),
                NotificationType.INFORMATION, project);
    }
}
