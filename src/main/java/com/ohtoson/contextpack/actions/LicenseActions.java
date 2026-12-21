package com.ohtoson.contextpack.actions;

import com.intellij.notification.NotificationType;
import com.intellij.openapi.actionSystem.ActionUpdateThread;
import com.intellij.openapi.actionSystem.AnAction;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.actionSystem.CommonDataKeys;
import com.intellij.openapi.options.ShowSettingsUtil;
import com.intellij.openapi.project.DumbAware;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.ui.Messages;
import com.ohtoson.contextpack.ContextPackActions;
import com.ohtoson.contextpack.ContextPackConfigurable;
import com.ohtoson.contextpack.ContextPackLicenseService;
import com.ohtoson.contextpack.LicenseUi;
import com.ohtoson.contextpack.core.Config;
import com.ohtoson.contextpack.core.LicenseLogic;
import org.jetbrains.annotations.NotNull;

/** License + settings actions registered under Tools -> ContextPack. */
public final class LicenseActions {
    private LicenseActions() {}

    public static class ActivateLicenseAction extends AnAction implements DumbAware {
        public ActivateLicenseAction() {
            super("Activate Pro License...", "Enter your Gumroad license key to unlock ContextPack Pro", null);
        }
        @Override public @NotNull ActionUpdateThread getActionUpdateThread() { return ActionUpdateThread.BGT; }
        @Override public void actionPerformed(@NotNull AnActionEvent e) {
            LicenseUi.promptActivate(e.getProject(), null);
        }
    }

    public static class VerifyLicenseAction extends AnAction implements DumbAware {
        public VerifyLicenseAction() {
            super("Verify License Now", "Re-check the saved license key with Gumroad", null);
        }
        @Override public @NotNull ActionUpdateThread getActionUpdateThread() { return ActionUpdateThread.BGT; }
        @Override public void actionPerformed(@NotNull AnActionEvent e) { LicenseUi.verifyNow(e.getProject(), null); }
    }

    public static class DeactivateLicenseAction extends AnAction implements DumbAware {
        public DeactivateLicenseAction() {
            super("Deactivate Pro License", "Remove the saved license key from this IDE", null);
        }
        @Override public @NotNull ActionUpdateThread getActionUpdateThread() { return ActionUpdateThread.BGT; }
        @Override public void update(@NotNull AnActionEvent e) {
            e.getPresentation().setEnabledAndVisible(ContextPackLicenseService.getInstance().hasKey());
        }
        @Override public void actionPerformed(@NotNull AnActionEvent e) { LicenseUi.deactivate(e.getProject(), null); }
    }

    public static class UpgradeAction extends AnAction implements DumbAware {
        public UpgradeAction() {
            super("Upgrade to ContextPack Pro (" + Config.PRO_PRICE_LABEL + ")...", "Open the ContextPack Pro checkout page on Gumroad", null);
        }
        @Override public @NotNull ActionUpdateThread getActionUpdateThread() { return ActionUpdateThread.BGT; }
        @Override public void actionPerformed(@NotNull AnActionEvent e) {
            Project project = e.getProject();
            ContextPackActions.notification("ContextPack Pro — " + Config.PRO_PRICE_LABEL,
                    "Opening " + Config.GUMROAD_PRODUCT_URL + "\nAfter checkout, your Gumroad receipt contains a license key. Activate it with Tools -> ContextPack -> Activate Pro License...",
                    NotificationType.INFORMATION, project);
            ContextPackActions.openGumroad(project);
        }
    }

    public static class OpenSettingsAction extends AnAction implements DumbAware {
        public OpenSettingsAction() {
            super("Settings...", "Open the ContextPack settings page", null);
        }
        @Override public @NotNull ActionUpdateThread getActionUpdateThread() { return ActionUpdateThread.BGT; }
        @Override public void actionPerformed(@NotNull AnActionEvent e) {
            Project project = e.getProject();
            ShowSettingsUtil.getInstance().showSettingsDialog(project, ContextPackConfigurable.class);
        }
    }

    public static class LicenseStatusAction extends AnAction implements DumbAware {
        public LicenseStatusAction() {
            super("License Status", "Show the current ContextPack Pro license status", null);
        }
        @Override public @NotNull ActionUpdateThread getActionUpdateThread() { return ActionUpdateThread.BGT; }
        @Override public void actionPerformed(@NotNull AnActionEvent e) {
            Project project = e.getProject();
            LicenseLogic.LicenseState state = ContextPackLicenseService.getInstance().snapshot();
            String text = LicenseLogic.describeLicenseState(state, System.currentTimeMillis())
                    + "\n\nPro: " + Config.PRO_PRICE_LABEL + " — " + Config.GUMROAD_PRODUCT_URL;
            Messages.showInfoMessage(project, text, "ContextPack Pro — License Status");
        }
    }
}
