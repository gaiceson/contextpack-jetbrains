# Verification record — ContextPack JetBrains plugin 1.0.0

Date: 2026-12-21 (KST) · Project: `digital-products/jetbrains-contextpack/`

## Toolchain

| Item | Value |
| --- | --- |
| JDK | Temurin 17.0.21.1+2 (Gradle daemon/toolchain), Temurin 21 available |
| Gradle | 9.9.4 (wrapper generated: `./gradlew`) |
| IntelliJ Platform Gradle Plugin | `org.jetbrains.intellij.platform` 2.20.1 |
| Base IDE | Local IntelliJ IDEA Community 2024.1.7 — `IC-241.19416.15` (`/workspace/.local/opt/idea`, override with `-PidePath=...`) |
| IntelliJ Plugin Verifier | 1.411 |

## Commands and results

| Command | Result |
| --- | --- |
| `gradle test` | **BUILD SUCCESSFUL — 76 tests, 76 passed, 0 failed, 0 skipped** |
| `gradle buildPlugin` | **BUILD SUCCESSFUL** → `build/distributions/contextpack-jetbrains-1.0.0.zip` (115,178 bytes) |
| `gradle verifyPluginStructure` | **BUILD SUCCESSFUL** (plugin.xml name/ID/vendor/description/change-notes/idea-version/actions/extensions and zip layout valid) |
| `gradle verifyPlugin` | **Compatible** against `IC-241.19416.15`; 2 usages of deprecated API (`Messages.showChooseDialog(Project,String,String,Icon,String[],String)` in SelectOutputFormatAction / SelectPromptWrapperAction — informational, non-blocking). Dynamic plugin eligible. |

Artifact SHA-256 (identical after a rebuild from the final commit, and identical to the GitHub release asset and Marketplace upload):
`89275b8c0c68d95827833cee50ffabb871f042e50592d47c00499cde3f92e9cc`

Zip layout:
```
contextpack-jetbrains/
└── lib/contextpack-jetbrains-1.0.0.jar   (70 entries: classes + META-INF/plugin.xml + META-INF/pluginIcon.svg)
```
Patched `plugin.xml` inside the jar: `<version>1.0.0</version>`, `<id>com.ohtoson.contextpack</id>`, `<idea-version since-build="241" />` (no `until-build` → open-ended), `<name>ContextPack - AI Code Context &amp; Secret Masker</name>`.

## Test coverage (JUnit 5)

- `TokenizerTest` — Claude/GPT heuristic estimator, CJK, surrogate pairs, monotonicity, formatting helpers.
- `TreeAndLanguagesTest` — path normalization, ASCII tree, extension/basename language detection (incl. Dockerfile, .env, Gemfile, build.gradle), binary path/text detection.
- `IgnoreMatcherTest` — comments/blank lines, globs, `dir/`, anchored `/dist`, `src/*.ts`, `**`, `?`, `[...]`, negation `!`, always-ignored patterns (`.git`, `node_modules`, `build`, `target`, `.idea`, `out`, `.gradle`), `build.gradle.kts` NOT ignored.
- `SecretsTest` — OpenAI/Anthropic/GitHub/AWS/Google/Slack/Stripe/HF/npm/JWT/Bearer tokens, URL credentials, multi-line PEM private keys (line number), sensitive assignments (quoted/unquoted/JSON/camelCase), non-sensitive names untouched (`tokenCount`, `maxTokens`, `PUBLIC_KEY`, `tokenizer`), code references untouched (`process.env`, function calls), `.env*` values all masked, idempotent on `[REDACTED]`.
- `BundlerTest` — Free 1-file bundle format, 15 files allowed / 16 gated, truncate-to-15, Claude XML & JSON gated on Free, prompt wrappers gated on Free, Free never masks but counts `potentialSecretsUnmasked`; Pro unlimited (18 files), Claude XML `<file path="...">`, JSON (parsed with `MiniJson`, per-file tokens, stats), prompt wrappers (Code Review/Bug Hunt/Refactor, `<prompt>` in XML), automatic masking (3 secrets), `.env` masking, `maskSecrets=false`, gitignore skipping, build-output exclusion, binary/too-large/empty skipping, custom exclude patterns, dedupe/sort, tree/summary toggles, dynamic code fence for backtick content.
- `LicenseLogicTest` — key normalization, verify body, valid purchase → active, product mismatch, refunded/disputed/chargebacked → revoked, subscription ended/failed/cancelled (past vs future `endsAt`), HTTP 404/400/429/500/0/invalid JSON handling, 7-day offline grace (active 3 days after, expired at 8 days), grace requires same key, revocation locks immediately, 24 h re-verify schedule, status descriptions.
- `PluginDescriptorTest` — parses `META-INF/plugin.xml`: id, name, vendor (Ohtoson + URL), description (>500 chars, Free/Pro/$19/REDACTED), change-notes, `since-build=241`, no `until-build`, dependency `com.intellij.modules.platform`, notificationGroup `ContextPack`, 2 applicationServices, applicationConfigurable `ContextPack`, all 11 action IDs with classes, `<group ContextPack.ToolsGroup>` references, `ProjectViewPopupMenu` / `EditorPopupMenu` / `ToolsMenu` registrations, shortcut `ctrl alt shift C`, `pluginIcon.svg` 40×40.

## Not verified in this environment

- **Live IDE GUI run**: the sandbox has no display server (headless Linux, 4 GB RAM), so the plugin was not loaded into a running IntelliJ IDEA window. Runtime wiring (right-click action, notification balloon, Swing preview dialog, settings page, clipboard copy) is compiled against the 2024.1.7 platform and passes the Plugin Verifier's binary compatibility check, but was not exercised interactively here.
- **Live Gumroad license activation with a real purchase key**: the verification code path is covered by unit tests; a live API call with a dummy key was verified in the sibling VS Code project against the same product (`HTTP 404 "That license does not exist for the provided product."`).
- **Marketplace-side compatibility verification** (JetBrains' scheduled verifier runs against 2024.1.7 … 2026.3.2) was still queued at submission time; only our local 2024.1.7 verifier run is recorded here.
