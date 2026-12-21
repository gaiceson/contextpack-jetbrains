package com.ohtoson.contextpack;

import com.intellij.openapi.options.Configurable;
import com.intellij.openapi.options.ConfigurationException;
import com.intellij.ui.components.JBCheckBox;
import com.intellij.ui.components.JBLabel;
import com.intellij.ui.components.JBScrollPane;
import com.intellij.ui.components.JBTextArea;
import com.intellij.ui.components.JBTextField;
import com.intellij.util.ui.FormBuilder;
import com.intellij.util.ui.JBUI;
import com.ohtoson.contextpack.core.Config;
import com.ohtoson.contextpack.core.LicenseLogic;
import com.ohtoson.contextpack.core.Types;
import org.jetbrains.annotations.Nls;
import org.jetbrains.annotations.Nullable;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JPanel;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.util.Objects;

/** Settings -> Tools -> ContextPack. */
public class ContextPackConfigurable implements Configurable {
    private JComboBox<Types.OutputFormat> formatCombo;
    private JComboBox<Types.PromptWrapperId> promptCombo;
    private JBCheckBox treeCheck;
    private JBCheckBox summaryCheck;
    private JBCheckBox gitignoreCheck;
    private JBCheckBox maskCheck;
    private JBTextField maxKbField;
    private JBTextArea excludeArea;
    private JBLabel licenseLabel;
    private JPanel panel;

    @Override
    public @Nls(capitalization = Nls.Capitalization.Title) String getDisplayName() {
        return "ContextPack";
    }

    @Override
    public @Nullable JComponent createComponent() {
        if (panel == null) buildUi();
        reset();
        return panel;
    }

    private void buildUi() {
        formatCombo = new JComboBox<>(Types.OutputFormat.values());
        promptCombo = new JComboBox<>(Types.PromptWrapperId.values());
        treeCheck = new JBCheckBox("Include the ASCII file tree");
        summaryCheck = new JBCheckBox("Include the summary header (files, estimated tokens, masked count)");
        gitignoreCheck = new JBCheckBox("Respect .gitignore (plus always exclude .git, build, target, node_modules, .idea, out, .gradle)");
        maskCheck = new JBCheckBox("Mask secrets as [REDACTED] (Pro) — API keys, tokens, private keys, URL credentials, .env values");
        maxKbField = new JBTextField();
        maxKbField.setPreferredSize(new Dimension(120, maxKbField.getPreferredSize().height));
        excludeArea = new JBTextArea(4, 40);
        JBScrollPane excludeScroll = new JBScrollPane(excludeArea);
        excludeScroll.setPreferredSize(new Dimension(520, 84));

        licenseLabel = new JBLabel(" ");

        JButton activate = new JButton("Activate Pro License...");
        activate.addActionListener(a -> LicenseUi.promptActivate(null, this::refreshLicenseLabel));
        JButton verify = new JButton("Verify Now");
        verify.addActionListener(a -> LicenseUi.verifyNow(null, this::refreshLicenseLabel));
        JButton deactivate = new JButton("Deactivate");
        deactivate.addActionListener(a -> LicenseUi.deactivate(null, this::refreshLicenseLabel));
        JButton buy = new JButton("Buy Pro (" + Config.PRO_PRICE_LABEL + ")");
        buy.addActionListener(a -> ContextPackActions.openGumroad(null));

        JPanel buttonRow = new JPanel(new FlowLayout(FlowLayout.LEFT, JBUI.scale(6), 0));
        buttonRow.add(activate);
        buttonRow.add(verify);
        buttonRow.add(deactivate);
        buttonRow.add(buy);

        panel = FormBuilder.createFormBuilder()
                .addLabeledComponent("Output format:", formatCombo)
                .addLabeledComponent("Prompt wrapper:", promptCombo)
                .addComponent(treeCheck)
                .addComponent(summaryCheck)
                .addComponent(gitignoreCheck)
                .addComponent(maskCheck)
                .addLabeledComponent("Max per-file size (KB):", maxKbField)
                .addLabeledComponent("Extra exclude patterns (one per line, .gitignore syntax):", excludeScroll)
                .addSeparator()
                .addComponent(new JBLabel("ContextPack Pro — " + Config.PRO_PRICE_LABEL))
                .addComponent(licenseLabel)
                .addComponent(buttonRow)
                .addComponent(new JBLabel("Checkout: " + Config.GUMROAD_PRODUCT_URL))
                .addComponent(new JBLabel("No telemetry. The only network call is Gumroad license verification (with a 7-day offline grace)."))
                .getPanel();
        panel.setBorder(JBUI.Borders.empty(10));
    }

    private void refreshLicenseLabel() {
        if (licenseLabel == null) return;
        ContextPackLicenseService service = ContextPackLicenseService.getInstance();
        LicenseLogic.LicenseState state = service.snapshot();
        String text = LicenseLogic.describeLicenseState(state, System.currentTimeMillis());
        if (service.isVerifying()) text += " (checking with Gumroad...)";
        licenseLabel.setText("Status: " + text);
    }

    @Override
    public boolean isModified() {
        if (panel == null) return false;
        ContextPackSettingsService.State cur = ContextPackSettingsService.getInstance().copyState();
        if (formatCombo.getSelectedItem() != Types.OutputFormat.fromId(cur.outputFormat)) return true;
        if (promptCombo.getSelectedItem() != Types.PromptWrapperId.fromId(cur.promptWrapper)) return true;
        if (treeCheck.isSelected() != cur.includeTree) return true;
        if (summaryCheck.isSelected() != cur.includeSummary) return true;
        if (gitignoreCheck.isSelected() != cur.respectGitignore) return true;
        if (maskCheck.isSelected() != cur.maskSecrets) return true;
        int kb;
        try {
            kb = Integer.parseInt(maxKbField.getText().trim());
        } catch (NumberFormatException e) {
            return true;
        }
        if (kb != cur.maxFileSizeKB) return true;
        return !Objects.equals(excludeArea.getText() == null ? "" : excludeArea.getText().trim(),
                cur.excludePatterns == null ? "" : cur.excludePatterns.trim());
    }

    @Override
    public void apply() throws ConfigurationException {
        int kb;
        try {
            kb = Integer.parseInt(maxKbField.getText().trim());
        } catch (NumberFormatException e) {
            throw new ConfigurationException("Max per-file size must be a whole number of kilobytes (1–5120).");
        }
        if (kb < 1 || kb > 5120) {
            throw new ConfigurationException("Max per-file size must be between 1 and 5120 KB.");
        }
        ContextPackSettingsService.State next = new ContextPackSettingsService.State();
        next.outputFormat = ((Types.OutputFormat) formatCombo.getSelectedItem()).id;
        next.promptWrapper = ((Types.PromptWrapperId) promptCombo.getSelectedItem()).id;
        next.includeTree = treeCheck.isSelected();
        next.includeSummary = summaryCheck.isSelected();
        next.respectGitignore = gitignoreCheck.isSelected();
        next.maskSecrets = maskCheck.isSelected();
        next.maxFileSizeKB = kb;
        next.excludePatterns = excludeArea.getText() == null ? "" : excludeArea.getText();
        ContextPackSettingsService.getInstance().replaceState(next);
    }

    @Override
    public void reset() {
        if (panel == null) return;
        ContextPackSettingsService.State cur = ContextPackSettingsService.getInstance().copyState();
        formatCombo.setSelectedItem(Types.OutputFormat.fromId(cur.outputFormat));
        promptCombo.setSelectedItem(Types.PromptWrapperId.fromId(cur.promptWrapper));
        treeCheck.setSelected(cur.includeTree);
        summaryCheck.setSelected(cur.includeSummary);
        gitignoreCheck.setSelected(cur.respectGitignore);
        maskCheck.setSelected(cur.maskSecrets);
        maxKbField.setText(String.valueOf(ContextPackSettingsService.clampMaxKb(cur.maxFileSizeKB)));
        excludeArea.setText(cur.excludePatterns == null ? "" : cur.excludePatterns);
        refreshLicenseLabel();
    }

    @Override
    public void disposeUIResources() {
        panel = null;
        formatCombo = null;
        promptCombo = null;
        treeCheck = null;
        summaryCheck = null;
        gitignoreCheck = null;
        maskCheck = null;
        maxKbField = null;
        excludeArea = null;
        licenseLabel = null;
    }
}
