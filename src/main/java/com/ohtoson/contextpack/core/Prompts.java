package com.ohtoson.contextpack.core;

/** Pro prompt wrappers prepended to bundled context. */
public final class Prompts {
    private Prompts() {}

    public static String getPromptText(Types.PromptWrapperId id) {
        if (id == null) return "";
        switch (id) {
            case CODE_REVIEW:
                return String.join("\n",
                        "You are a senior software engineer performing a thorough code review.",
                        "Review the code context below and report:",
                        "1. Bugs, edge cases and correctness issues (with file path and line references).",
                        "2. Security concerns (injection, auth, secrets handling, unsafe input).",
                        "3. Performance and scalability problems.",
                        "4. Readability, maintainability and test coverage gaps.",
                        "5. Concrete, minimal-diff fixes for each issue you find.",
                        "Be specific and cite the relevant file and code. If something looks correct, say so briefly.");
            case BUG_HUNT:
                return String.join("\n",
                        "You are a debugging expert. Analyze the code context below and hunt for likely bugs.",
                        "For each suspected bug: explain the trigger, the root cause, the affected file and the fix.",
                        "Prioritize runtime errors, race conditions, off-by-one mistakes, null/undefined handling,",
                        "error-handling gaps, and mismatches between the code and its intended behavior.",
                        "Finish with a prioritized checklist of fixes.");
            case REFACTOR:
                return String.join("\n",
                        "You are a software architect. Propose a focused refactoring plan for the code context below.",
                        "Focus on clearer boundaries, removing duplication, improving naming and types,",
                        "reducing complexity and making the code easier to test — without changing behavior.",
                        "For each change, show the affected file and the concrete before/after code.");
            case NONE:
            default:
                return "";
        }
    }

    public static String describe(Types.PromptWrapperId id) {
        if (id == null) return "";
        switch (id) {
            case CODE_REVIEW: return "Prepend a senior code-reviewer prompt.";
            case BUG_HUNT: return "Prepend a bug-hunting / root-cause prompt.";
            case REFACTOR: return "Prepend a refactoring prompt.";
            case NONE:
            default: return "Copy just the file tree and code context with no instructions.";
        }
    }
}
