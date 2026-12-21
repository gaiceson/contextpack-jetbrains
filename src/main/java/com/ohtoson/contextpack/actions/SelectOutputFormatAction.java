package com.ohtoson.contextpack.actions;

import com.intellij.openapi.actionSystem.ActionUpdateThread;
import com.intellij.openapi.actionSystem.AnAction;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.project.DumbAware;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.ui.Messages;
import com.ohtoson.contextpack.ContextPackActions;
import com.ohtoson.contextpack.ContextPackSettingsService;
import com.ohtoson.contextpack.core.Types;
import org.jetbrains.annotations.NotNull;

/** Tools -> ContextPack -> Output Format (Markdown / Claude XML / JSON). */
public class SelectOutputFormatAction extends AnAction implements DumbAware {
    public SelectOutputFormatAction() {
        super("Output Format (Markdown / Claude XML / JSON)...", "Choose the output format for bundled context (Claude XML and JSON are Pro features)", null);
    }

    @Override
    public @NotNull ActionUpdateThread getActionUpdateThread() {
        return ActionUpdateThread.BGT;
    }

    @Override
    public void actionPerformed(@NotNull AnActionEvent e) {
        Project project = e.getProject();
        ContextPackSettingsService settings = ContextPackSettingsService.getInstance();
        Types.OutputFormat[] values = Types.OutputFormat.values();
        String[] labels = new String[values.length];
        int current = 0;
        for (int i = 0; i < values.length; i++) {
            boolean proOnly = values[i] != Types.OutputFormat.MARKDOWN;
            labels[i] = values[i].label + (proOnly ? " (Pro)" : " (Free)");
            if (values[i] == settings.getFormat()) current = i;
        }
        int choice = Messages.showChooseDialog(project,
                "Select the output format for ContextPack bundles:",
                "ContextPack — Output Format",
                Messages.getQuestionIcon(), labels, labels[current]);
        if (choice < 0 || choice >= values.length) return;
        settings.setFormat(values[choice]);
        ContextPackActions.notification("ContextPack — output format",
                "Output format set to " + values[choice].label
                        + (values[choice] != Types.OutputFormat.MARKDOWN && !com.ohtoson.contextpack.ContextPackLicenseService.getInstance().isPro()
                        ? " (Pro feature — bundles will ask you to upgrade until a license is activated)." : "."),
                com.intellij.notification.NotificationType.INFORMATION, project);
    }
}
