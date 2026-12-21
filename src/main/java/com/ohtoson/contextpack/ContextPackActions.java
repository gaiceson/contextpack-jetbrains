package com.ohtoson.contextpack;

import com.intellij.ide.BrowserUtil;
import com.intellij.notification.Notification;
import com.intellij.notification.NotificationAction;
import com.intellij.notification.NotificationGroupManager;
import com.intellij.notification.NotificationType;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.actionSystem.CommonDataKeys;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.ide.CopyPasteManager;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.vfs.VirtualFile;
import com.ohtoson.contextpack.core.Bundler;
import com.ohtoson.contextpack.core.Config;
import com.ohtoson.contextpack.core.LicenseLogic;
import com.ohtoson.contextpack.core.Tokenizer;
import com.ohtoson.contextpack.core.Types;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.awt.datatransfer.StringSelection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/** Shared orchestration for ContextPack actions: collect -> bundle -> clipboard / preview / notifications. */
public final class ContextPackActions {
    private ContextPackActions() {}

    public static final String NOTIFICATION_GROUP = "ContextPack";

    @Nullable
    public static VirtualFile[] targets(@NotNull AnActionEvent e) {
        VirtualFile[] files = e.getData(CommonDataKeys.VIRTUAL_FILE_ARRAY);
        if (files != null && files.length > 0) return files;
        VirtualFile single = e.getData(CommonDataKeys.VIRTUAL_FILE);
        if (single != null) return new VirtualFile[]{single};
        return null;
    }

    public static Types.BuildOptions optionsFromSettings(@Nullable Types.OutputFormat formatOverride,
                                                        @Nullable Types.PromptWrapperId promptOverride,
                                                        @Nullable Boolean maskOverride) {
        ContextPackSettingsService settings = ContextPackSettingsService.getInstance();
        Types.BuildOptions options = settings.toBuildOptions();
        if (formatOverride != null) options.format = formatOverride;
        if (promptOverride != null) options.promptWrapper = promptOverride;
        if (maskOverride != null) options.maskSecrets = maskOverride;
        return options;
    }

    public static Types.BundleResult build(FileCollector.Collected collected, Types.BuildOptions options, boolean truncateToFree) {
        options.gitignore = collected.gitignore;
        options.truncateToFreeLimit = truncateToFree;
        ContextPackLicenseService license = ContextPackLicenseService.getInstance();
        return Bundler.buildContextPack(collected.inputs, options, new Types.Entitlement(license.isPro()));
    }

    /** Collect + bundle in a background thread, then show the notification and copy on the EDT. */
    public static void copyContextAsync(@NotNull Project project, @NotNull VirtualFile[] targets, boolean truncateToFree) {
        ContextPackLicenseService.getInstance().refreshIfDue();
        Types.BuildOptions options = optionsFromSettings(null, null, null);
        int maxKb = options.maxFileSizeKB;
        ApplicationManager.getApplication().executeOnPooledThread(() -> {
            FileCollector.Collected collected = FileCollector.collect(project, targets, maxKb);
            Types.BundleResult result = build(collected, options, truncateToFree);
            ApplicationManager.getApplication().invokeLater(() -> deliverCopy(project, targets, collected, result));
        });
    }

    static void deliverCopy(Project project, VirtualFile[] targets, FileCollector.Collected collected, Types.BundleResult result) {
        if (result.gated != null) {
            notifyGated(project, targets, collected, result);
            return;
        }
        if (result.output == null || result.output.isEmpty()) {
            notifyNothing(project, result);
            return;
        }
        boolean copied;
        try {
            CopyPasteManager.getInstance().setContents(new StringSelection(result.output));
            copied = true;
        } catch (Exception ex) {
            copied = false;
        }
        int n = result.files.size();
        String title = copied
                ? "ContextPack — " + n + (n == 1 ? " file" : " files") + " copied to clipboard"
                : "ContextPack — could not access the clipboard";

        StringBuilder content = new StringBuilder();
        content.append("~").append(Tokenizer.formatNumber(result.tokens.claude)).append(" tokens (Claude) / ~")
                .append(Tokenizer.formatNumber(result.tokens.gpt)).append(" (GPT)");
        if (result.secretsMasked > 0) content.append(" · ").append(result.secretsMasked).append(" secrets masked");
        if (result.truncatedToFreeLimit) content.append(" · Free tier: first ").append(Config.FREE_MAX_FILES).append(" files copied");
        String skippedSummary = summarizeSkipped(result.skipped);
        if (!skippedSummary.isEmpty()) content.append(" · skipped ").append(skippedSummary);
        if (result.maskingSkippedForFree && result.potentialSecretsUnmasked > 0) {
            content.append("\n").append(result.potentialSecretsUnmasked)
                    .append(" potential secret(s) were left UNMASKED because secret masking is a Pro feature.");
        }
        notification(title, content.toString(), NotificationType.INFORMATION, project, upgradeAction());
    }

    private static void notifyGated(Project project, VirtualFile[] targets, FileCollector.Collected collected, Types.BundleResult result) {
        String title;
        if ("free_file_limit".equals(result.gated.reason)) {
            title = "ContextPack — " + result.gated.fileCount + " files selected (Free limit: " + Config.FREE_MAX_FILES + ")";
        } else if ("pro_format_locked".equals(result.gated.reason)) {
            title = "ContextPack — Claude XML / JSON output is a Pro feature";
        } else {
            title = "ContextPack — Prompt wrappers are a Pro feature";
        }
        NotificationAction copyFirst = "free_file_limit".equals(result.gated.reason) ? truncateAction(project, targets) : null;
        notification(title, result.gated.message, NotificationType.WARNING, project, upgradeAction(), copyFirst);
    }

    private static void notifyNothing(Project project, Types.BundleResult result) {
        String summary = summarizeSkipped(result.skipped);
        String content = summary.isEmpty()
                ? "No files were found in the selection."
                : "No files matched (" + summary + ").";
        notification("ContextPack — nothing to copy", content, NotificationType.INFORMATION, project);
    }

    private static NotificationAction truncateAction(Project project, VirtualFile[] targets) {
        return new NotificationAction("Copy first " + Config.FREE_MAX_FILES + " files") {
            @Override
            public void actionPerformed(@NotNull AnActionEvent e, @NotNull Notification notification) {
                if (project != null && !project.isDisposed() && targets != null) {
                    copyContextAsync(project, targets, true);
                }
                notification.expire();
            }
        };
    }

    private static NotificationAction upgradeAction() {
        return new NotificationAction("Upgrade to Pro (" + Config.PRO_PRICE_LABEL + ")") {
            @Override
            public void actionPerformed(@NotNull AnActionEvent e, @NotNull Notification notification) {
                BrowserUtil.browse(Config.GUMROAD_PRODUCT_URL);
            }
        };
    }

    public static String summarizeSkipped(List<Types.SkippedFile> skipped) {
        if (skipped == null || skipped.isEmpty()) return "";
        Map<String, Integer> counts = new LinkedHashMap<>();
        for (Types.SkippedFile s : skipped) {
            String label = switch (s.reason()) {
                case "ignored" -> "ignored";
                case "binary" -> "binary";
                case "too_large" -> "too large";
                case "empty" -> "empty";
                case "free_limit" -> "over Free limit";
                default -> s.reason();
            };
            counts.merge(label, 1, Integer::sum);
        }
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, Integer> en : counts.entrySet()) {
            if (sb.length() > 0) sb.append(", ");
            sb.append(en.getValue()).append(' ').append(en.getKey());
        }
        return sb.toString();
    }

    public static Notification notification(String title, String content, NotificationType type, @Nullable Project project,
                                            NotificationAction... actions) {
        Notification notification = NotificationGroupManager.getInstance()
                .getNotificationGroup(NOTIFICATION_GROUP)
                .createNotification(title, content, type);
        for (NotificationAction action : actions) {
            if (action != null) notification.addAction(action);
        }
        notification.notify(project);
        return notification;
    }

    /** Collects + opens the live preview dialog (EDT). */
    public static void openPreview(@NotNull Project project, @NotNull VirtualFile[] targets) {
        ContextPackLicenseService.getInstance().refreshIfDue();
        Types.BuildOptions options = optionsFromSettings(null, null, null);
        int maxKb = options.maxFileSizeKB;
        ApplicationManager.getApplication().executeOnPooledThread(() -> {
            FileCollector.Collected collected = FileCollector.collect(project, targets, maxKb);
            ApplicationManager.getApplication().invokeLater(() -> {
                if (project.isDisposed()) return;
                new ContextPackPreviewDialog(project, collected).show();
            });
        });
    }

    public static void openGumroad(Project project) {
        BrowserUtil.browse(Config.GUMROAD_PRODUCT_URL);
    }
}
