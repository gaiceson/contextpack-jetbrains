package com.ohtoson.contextpack;

import com.intellij.notification.NotificationType;
import com.intellij.openapi.ide.CopyPasteManager;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.ui.DialogWrapper;
import com.intellij.ui.components.JBCheckBox;
import com.intellij.ui.components.JBLabel;
import com.intellij.ui.components.JBScrollPane;
import com.intellij.ui.components.JBTextArea;
import com.intellij.util.ui.JBUI;
import com.ohtoson.contextpack.core.Config;
import com.ohtoson.contextpack.core.Tokenizer;
import com.ohtoson.contextpack.core.Types;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import javax.swing.BoxLayout;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.datatransfer.StringSelection;

/**
 * Live preview dialog: shows the bundle, estimated Claude/GPT tokens and lets the user
 * switch output format / prompt wrapper / masking with real-time re-estimation.
 */
public class ContextPackPreviewDialog extends DialogWrapper {
    private final FileCollector.Collected collected;
    private final Project project;

    private JComboBox<Types.OutputFormat> formatCombo;
    private JComboBox<Types.PromptWrapperId> promptCombo;
    private JBCheckBox maskCheck;
    private JBLabel statsLabel;
    private JBTextArea previewArea;
    private Types.BundleResult lastResult;
    private boolean uiReady = false;

    public ContextPackPreviewDialog(@Nullable Project project, @NotNull FileCollector.Collected collected) {
        super(project, true);
        this.project = project;
        this.collected = collected;
        setTitle("ContextPack — Preview AI Context");
        setOKButtonText("Copy to Clipboard");
        initUiState();
    }

    @Override
    protected @Nullable JComponent createCenterPanel() {
        formatCombo = new JComboBox<>(Types.OutputFormat.values());
        promptCombo = new JComboBox<>(Types.PromptWrapperId.values());
        maskCheck = new JBCheckBox("Mask secrets as [REDACTED] (Pro)");
        statsLabel = new JBLabel(" ");

        previewArea = new JBTextArea();
        previewArea.setEditable(false);
        previewArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        previewArea.setLineWrap(false);
        previewArea.setRows(26);
        previewArea.setColumns(92);
        JBScrollPane scroll = new JBScrollPane(previewArea);
        scroll.setPreferredSize(new Dimension(760, 460));

        JPanel options = new JPanel();
        options.setLayout(new BoxLayout(options, BoxLayout.X_AXIS));
        options.add(new JBLabel("Format: "));
        options.add(formatCombo);
        options.add(javax.swing.Box.createHorizontalStrut(12));
        options.add(new JBLabel("Prompt wrapper: "));
        options.add(promptCombo);
        options.add(javax.swing.Box.createHorizontalStrut(12));
        options.add(maskCheck);

        JPanel panel = new JPanel(new BorderLayout(0, JBUI.scale(8)));
        panel.add(options, BorderLayout.NORTH);
        panel.add(scroll, BorderLayout.CENTER);
        panel.add(statsLabel, BorderLayout.SOUTH);
        panel.setPreferredSize(new Dimension(780, 540));
        return panel;
    }

    private void initUiState() {
        ContextPackSettingsService settings = ContextPackSettingsService.getInstance();
        if (formatCombo != null) {
            formatCombo.setSelectedItem(settings.getFormat());
            formatCombo.addActionListener(a -> updatePreview());
        }
        if (promptCombo != null) {
            promptCombo.setSelectedItem(settings.getPromptWrapper());
            promptCombo.addActionListener(a -> updatePreview());
        }
        if (maskCheck != null) {
            maskCheck.setSelected(settings.toBuildOptions().maskSecrets);
            maskCheck.addActionListener(a -> updatePreview());
        }
        uiReady = true;
        updatePreview();
    }

    private void updatePreview() {
        if (!uiReady || formatCombo == null || previewArea == null) return;
        Types.OutputFormat fmt = (Types.OutputFormat) formatCombo.getSelectedItem();
        Types.PromptWrapperId pw = (Types.PromptWrapperId) promptCombo.getSelectedItem();
        boolean mask = maskCheck.isSelected();
        Types.BuildOptions options = ContextPackActions.optionsFromSettings(fmt, pw, mask);
        Types.BundleResult result = ContextPackActions.build(collected, options, false);
        lastResult = result;
        boolean pro = ContextPackLicenseService.getInstance().isPro();

        if (result.gated != null) {
            statsLabel.setText("Pro feature required");
            previewArea.setText(result.gated.message + "\n\nFree tier: Markdown output, up to " + Config.FREE_MAX_FILES + " files per bundle.");
            previewArea.setCaretPosition(0);
            setOKActionEnabled(false);
            return;
        }
        if (result.output == null || result.output.isEmpty()) {
            statsLabel.setText("Nothing to bundle");
            String skipped = ContextPackActions.summarizeSkipped(result.skipped);
            previewArea.setText("No files matched." + (skipped.isEmpty() ? "" : "\n\nSkipped: " + skipped));
            previewArea.setCaretPosition(0);
            setOKActionEnabled(false);
            return;
        }

        StringBuilder stats = new StringBuilder();
        stats.append(result.files.size()).append(result.files.size() == 1 ? " file" : " files");
        stats.append(" · ~").append(Tokenizer.formatNumber(result.tokens.claude)).append(" tokens (Claude) / ~")
                .append(Tokenizer.formatNumber(result.tokens.gpt)).append(" (GPT)");
        if (result.secretsMasked > 0) stats.append(" · ").append(result.secretsMasked).append(" secrets masked");
        if (result.maskingSkippedForFree && result.potentialSecretsUnmasked > 0) {
            stats.append(" · ").append(result.potentialSecretsUnmasked).append(" potential secrets UNMASKED (Pro)");
        }
        String skipped = ContextPackActions.summarizeSkipped(result.skipped);
        if (!skipped.isEmpty()) stats.append(" · skipped ").append(skipped);
        stats.append(pro ? " · Pro" : " · Free");
        statsLabel.setText(stats.toString());
        previewArea.setText(result.output);
        previewArea.setCaretPosition(0);
        setOKActionEnabled(true);
    }

    @Override
    protected void doOKAction() {
        if (lastResult == null || lastResult.gated != null || lastResult.output == null || lastResult.output.isEmpty()) return;
        CopyPasteManager.getInstance().setContents(new StringSelection(lastResult.output));
        ContextPackSettingsService settings = ContextPackSettingsService.getInstance();
        if (formatCombo.getSelectedItem() != null) settings.setFormat((Types.OutputFormat) formatCombo.getSelectedItem());
        if (promptCombo.getSelectedItem() != null) settings.setPromptWrapper((Types.PromptWrapperId) promptCombo.getSelectedItem());
        settings.setMaskSecrets(maskCheck.isSelected());
        ContextPackActions.notification("ContextPack — " + lastResult.files.size()
                        + (lastResult.files.size() == 1 ? " file" : " files") + " copied to clipboard",
                "~" + Tokenizer.formatNumber(lastResult.tokens.claude) + " tokens (Claude) / ~"
                        + Tokenizer.formatNumber(lastResult.tokens.gpt) + " (GPT)"
                        + (lastResult.secretsMasked > 0 ? " · " + lastResult.secretsMasked + " secrets masked" : ""),
                NotificationType.INFORMATION, project);
        super.doOKAction();
    }

    @Override
    public @Nullable JComponent getPreferredFocusedComponent() {
        return previewArea;
    }
}
