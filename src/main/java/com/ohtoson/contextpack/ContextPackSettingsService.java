package com.ohtoson.contextpack;

import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.components.PersistentStateComponent;
import com.intellij.openapi.components.State;
import com.intellij.openapi.components.Storage;
import com.ohtoson.contextpack.core.Config;
import com.ohtoson.contextpack.core.Types;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/** Application-level ContextPack settings (persisted in contextpack-settings.xml). */
@State(name = "ContextPackSettings", storages = @Storage("contextpack-settings.xml"))
public final class ContextPackSettingsService implements PersistentStateComponent<ContextPackSettingsService.State> {

    public static class State {
        public String outputFormat = Types.OutputFormat.MARKDOWN.id;
        public String promptWrapper = Types.PromptWrapperId.NONE.id;
        public boolean includeTree = true;
        public boolean includeSummary = true;
        public boolean maskSecrets = true;
        public boolean respectGitignore = true;
        public int maxFileSizeKB = Config.DEFAULT_MAX_FILE_SIZE_KB;
        public String excludePatterns = "";
    }

    private State state = new State();

    public static ContextPackSettingsService getInstance() {
        return ApplicationManager.getApplication().getService(ContextPackSettingsService.class);
    }

    @Override
    public @Nullable State getState() {
        return state;
    }

    @Override
    public void loadState(@NotNull State state) {
        this.state = state;
    }

    public synchronized Types.BuildOptions toBuildOptions() {
        Types.BuildOptions o = new Types.BuildOptions();
        o.format = Types.OutputFormat.fromId(state.outputFormat);
        o.promptWrapper = Types.PromptWrapperId.fromId(state.promptWrapper);
        o.includeTree = state.includeTree;
        o.includeSummary = state.includeSummary;
        o.maskSecrets = state.maskSecrets;
        o.respectGitignore = state.respectGitignore;
        o.maxFileSizeKB = clampMaxKb(state.maxFileSizeKB);
        o.excludePatterns = parsePatterns(state.excludePatterns);
        o.tokenModel = "both";
        return o;
    }

    public static int clampMaxKb(int kb) {
        if (kb < 1) return 1;
        return Math.min(kb, 5120);
    }

    public static List<String> parsePatterns(String text) {
        List<String> out = new ArrayList<>();
        if (text == null) return out;
        for (String line : text.split("\r?\n")) {
            String trimmed = line.trim();
            if (!trimmed.isEmpty()) out.add(trimmed);
        }
        return out;
    }

    public synchronized void setFormat(Types.OutputFormat format) {
        state.outputFormat = format.id;
    }

    public synchronized void setPromptWrapper(Types.PromptWrapperId wrapper) {
        state.promptWrapper = wrapper.id;
    }

    public synchronized void setMaskSecrets(boolean mask) {
        state.maskSecrets = mask;
    }

    public synchronized Types.OutputFormat getFormat() {
        return Types.OutputFormat.fromId(state.outputFormat);
    }

    public synchronized Types.PromptWrapperId getPromptWrapper() {
        return Types.PromptWrapperId.fromId(state.promptWrapper);
    }

    public synchronized State copyState() {
        State s = new State();
        s.outputFormat = state.outputFormat;
        s.promptWrapper = state.promptWrapper;
        s.includeTree = state.includeTree;
        s.includeSummary = state.includeSummary;
        s.maskSecrets = state.maskSecrets;
        s.respectGitignore = state.respectGitignore;
        s.maxFileSizeKB = state.maxFileSizeKB;
        s.excludePatterns = state.excludePatterns;
        return s;
    }

    public synchronized void replaceState(State newState) {
        this.state = newState;
    }
}
