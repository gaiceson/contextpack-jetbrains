package com.ohtoson.contextpack.core;

/**
 * ContextPack — AI Code Context & Secret Masker
 * Central product / licensing / network configuration.
 */
public final class Config {
    private Config() {}

    public static final String PLUGIN_ID = "com.ohtoson.contextpack";
    public static final String PRODUCT_NAME = "ContextPack";
    public static final String PRODUCT_VERSION = "1.0.0";
    public static final String VENDOR = "Ohtoson";
    public static final String AUTHOR_URL = "https://github.com/gaiceson";
    public static final String REPOSITORY_URL = "https://github.com/gaiceson/contextpack-jetbrains";

    /** Free tier: bundle at most this many files per copy. */
    public static final int FREE_MAX_FILES = 15;

    /** Default per-file size limit (KB) — files bigger than this are skipped. */
    public static final int DEFAULT_MAX_FILE_SIZE_KB = 256;

    /** Safety cap on the number of files collected in one bundle (even for Pro). */
    public static final int MAX_COLLECT_FILES = 4000;

    /** Gumroad product (Pro, $19 one-time lifetime license) — shared with the VS Code edition. */
    public static final String GUMROAD_PRODUCT_PERMALINK = "contextpack-pro";
    public static final String GUMROAD_PRODUCT_URL = "https://gaiceson.gumroad.com/l/" + GUMROAD_PRODUCT_PERMALINK;
    public static final String GUMROAD_PRODUCT_ID = "xmHGcTbch9NrY0tLiu_tFw==";
    public static final String GUMROAD_VERIFY_URL = "https://api.gumroad.com/v2/licenses/verify";
    public static final String PRO_PRICE_LABEL = "$19 one-time lifetime license";

    /** 7-day offline grace cache for a previously verified Pro license. */
    public static final long OFFLINE_GRACE_MS = 7L * 24 * 60 * 60 * 1000;
    /** Re-check a stored license with Gumroad at most once every 24 hours. */
    public static final long REVERIFY_INTERVAL_MS = 24L * 60 * 60 * 1000;
    /** License HTTP request timeout. */
    public static final int LICENSE_REQUEST_TIMEOUT_MS = 15000;

    /** Directories that are always pruned while walking folders (build outputs, VCS, IDE metadata). */
    public static final String[] ALWAYS_IGNORED_DIRS = {
            ".git", "node_modules", "build", "target", ".idea", "out", ".gradle"
    };

    /** Standard patterns that are always excluded from bundles. */
    public static final String[] ALWAYS_IGNORED_PATTERNS = {
            ".git/", "node_modules/", "build/", "target/", ".idea/", "out/", ".gradle/", ".DS_Store", ".gitignore"
    };
}
