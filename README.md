# ContextPack — AI Code Context & Secret Masker (JetBrains plugin)

Right-click any file or folder in your JetBrains IDE (or use **Tools → ContextPack**, or `Ctrl+Alt+Shift+C`) and copy an AI-ready context bundle in one click: **file tree + language-tagged code blocks + estimated Claude/GPT token count**.

- JetBrains Marketplace: https://plugins.jetbrains.com/plugin/com.ohtoson.contextpack
- GitHub Releases (offline plugin `.zip`): https://github.com/gaiceson/contextpack-jetbrains/releases
- Pro checkout ($19 one-time lifetime license): https://gaiceson.gumroad.com/l/contextpack-pro

Works in IntelliJ IDEA, PyCharm, WebStorm, PhpStorm, GoLand, Rider, RubyMine, CLion, DataGrip and other IntelliJ-based IDEs **2024.1+** (Community and Ultimate alike), because it depends only on `com.intellij.modules.platform`.

---

## Features

| Feature | Free | Pro ($19 one-time lifetime license) |
| --- | :---: | :---: |
| Right-click / Tools / shortcut: bundle selected files & folders | ✅ up to **15 files** per copy | ✅ **unlimited** files & workspaces |
| File tree + language-aware fenced code blocks (Markdown) | ✅ | ✅ |
| Estimated token count — Claude & GPT (notification + preview dialog) | ✅ | ✅ |
| Automatic `.gitignore` exclusion + always skip binary files and build output (`.git`, `build`, `target`, `node_modules`, `.idea`, `out`, `.gradle`) | ✅ | ✅ |
| **Sensitive data masking** — secrets become `[REDACTED]` before copying | — (warns how many potential secrets were left unmasked) | ✅ |
| **Output formats** — Markdown / Claude XML (`<context_pack><file path="...">`) / JSON | Markdown | ✅ all three |
| **Prompt wrappers** — Code Review / Bug Hunt / Refactor | — | ✅ |
| Live preview dialog with **real-time token re-estimation** while switching format / wrapper / masking | ✅ (Markdown preview + token estimate) | ✅ |

### ContextPack Pro — $19 one-time lifetime license

Unlock unlimited bundling, automatic secret masking, Claude XML / JSON output and prompt wrappers with one purchase — no subscription.

👉 **https://gaiceson.gumroad.com/l/contextpack-pro**

After checkout, your Gumroad receipt contains a license key. In the IDE run **Tools → ContextPack → Activate Pro License…**, paste the key, and Pro unlocks immediately. The license is verified with the Gumroad License API at most once every 24 hours and cached locally with a **7-day offline grace** period. Refunds, disputes and chargebacks lock Pro immediately.

---

## Usage

1. **Project view right-click** — select one or more files / folders → **Copy AI Context**.
2. **Editor right-click** — **Copy AI Context** (current selection in the Project view or the open file) / **Copy Active File AI Context** / **Preview AI Context…**.
3. **Tools → ContextPack** submenu:
   - Copy AI Context (`Ctrl+Alt+Shift+C`)
   - Copy Active File AI Context
   - Preview AI Context… (live preview + token estimate + copy)
   - Output Format (Markdown / Claude XML / JSON)…
   - Prompt Wrapper (Code Review / Bug Hunt / Refactor)…
   - Activate Pro License… / Verify License Now / Deactivate Pro License / License Status
   - Upgrade to ContextPack Pro ($19 one-time lifetime license)…
   - Settings… (Settings → Tools → ContextPack)
4. Paste the bundle into ChatGPT, Claude, Gemini or any other LLM.

Example output (Free, Markdown):

```markdown
# Context Pack

> **Files:** 2 · **Estimated tokens:** ~182 tokens (Claude) / ~175 (GPT)

## File Tree

```text
├── src/
│   └── index.ts
└── README.md
```

## Files

### `src/index.ts`

```typescript
export const hello = (name: string) => `hi ${name}`;
```
```

### Output formats (Pro)

- **Markdown** (Free default) — file tree + fenced code blocks.
- **Claude XML** (Pro) — `<context_pack version="1.0.0" …>` with `<file_tree>` and `<file path="…" language="…" tokens="…">` elements.
- **JSON** (Pro) — `{ generator, version, tree, files: [{ path, language, bytes, tokens:{claude,gpt}, content }], stats }`.

### Secret masking (Pro)

When **Mask secrets** is on (default), Pro bundles replace sensitive values with `[REDACTED]` before anything reaches the clipboard:

- API keys and access tokens in common formats (OpenAI / Anthropic, GitHub, AWS, Google, Slack, Stripe, Hugging Face, npm, SendGrid, JWTs)
- `Bearer` tokens and credentials embedded in connection URLs (`scheme://user:password@host`)
- PEM private key blocks
- Sensitive `key = value` / `"key": "value"` assignments (`apiKey`, `clientSecret`, `accessToken`, `dbPassword`, `SECRET_KEY`, …)
- **every value inside `.env` / `.env.*` files**

The Free tier never modifies file contents, so secrets are **not** masked on Free; when a potential secret is found the notification says how many were left unmasked.

### Presets & prompt wrappers (Pro)

- `Prompts`: Code Review, Bug Hunt, Refactor — prepended as an instruction block before the file tree.

---

## Settings (Settings → Tools → ContextPack)

| Setting | Default | Description |
| --- | --- | --- |
| Output format | `Markdown` | `Markdown` (Free), `Claude XML`, `JSON` (Pro) |
| Prompt wrapper | `None` | `None`, `Code Review`, `Bug Hunt`, `Refactor` (Pro) |
| Include the ASCII file tree | `true` | Include the file tree section |
| Include summary header | `true` | `**Files:** N · **Estimated tokens:** …` line |
| Respect `.gitignore` | `true` | Plus always-excluded `.git`, `build`, `target`, `node_modules`, `.idea`, `out`, `.gradle` |
| Max per-file size (KB) | `256` | Files larger than this are skipped (`too_large`) |
| Extra exclude patterns | empty | One per line, `.gitignore` syntax (e.g. `dist/`, `*.min.js`) |
| Mask secrets | `true` | Pro: replace secrets with `[REDACTED]` |

---

## Privacy

ContextPack runs entirely locally. **No telemetry, no analytics, no accounts.** The only network request is the Gumroad license verification (`POST https://api.gumroad.com/v2/licenses/verify`), made only after you enter a license key and at most once every 24 hours. Your code never leaves your machine except into your own clipboard.

## Build from source

Requirements: JDK 17+ (JDK 17 or 21), internet access for Gradle dependencies, an IntelliJ IDEA installation (2024.1+) for the compile SDK.

```bash
# In build.gradle.kts the local IDE path defaults to /workspace/.local/opt/idea;
# change `local("...")` to your IntelliJ IDEA Community 2024.1+ install directory.
./gradlew test                 # 76 JUnit 5 tests (core logic + plugin descriptor)
./gradlew buildPlugin          # -> build/distributions/contextpack-jetbrains-1.0.0.zip
./gradlew verifyPluginStructure
./gradlew verifyPlugin         # IntelliJ Plugin Verifier: Compatible with IC-241.19416.15
```

### Install the built zip manually

`Settings → Plugins → ⚙ → Install Plugin from Disk…` → pick `contextpack-jetbrains-1.0.0.zip`.

## Project layout

```
src/main/java/com/ohtoson/contextpack/
  core/                # pure Java, no IDE imports (unit-tested)
    Bundler.java       # filters, tier gates, masking, tree, token stats
    Tokenizer.java     # Claude / GPT heuristic token estimator
    Secrets.java       # secret masking -> [REDACTED]
    IgnoreMatcher.java # .gitignore matcher (globs, **, !, dir/)
    TreeBuilder.java   # ASCII file tree
    Languages.java     # extension -> fence language, binary detection
    Formatters.java    # Markdown / Claude XML / JSON
    Prompts.java       # Code Review / Bug Hunt / Refactor wrappers
    LicenseLogic.java  # Gumroad verify + 7-day offline grace state machine
    MiniJson.java      # tiny JSON parser for the Gumroad response
  FileCollector.java   # VirtualFile walk -> core inputs
  ContextPackSettingsService.java  # persisted settings
  ContextPackLicenseService.java   # persisted license state + async verify
  ContextPackActions.java          # collect -> bundle -> clipboard / notifications
  ContextPackPreviewDialog.java    # live preview dialog
  ContextPackConfigurable.java     # Settings -> Tools -> ContextPack
  LicenseUi.java                   # activate / verify / deactivate dialogs
  actions/                         # AnAction implementations
src/main/resources/META-INF/plugin.xml, pluginIcon.svg
src/test/java/...                  # JUnit 5 tests
```

## License

MIT — see [LICENSE](LICENSE).
