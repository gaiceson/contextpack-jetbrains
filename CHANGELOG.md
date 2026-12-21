# Changelog

## 1.0.0 — 2026-12-21

Initial release on JetBrains Marketplace.

- **Free**
  - Project view / editor right-click and **Tools → ContextPack** actions: Copy AI Context, Copy Active File AI Context, Preview AI Context... (`Ctrl+Alt+Shift+C`).
  - Markdown bundle: summary header, ASCII file tree, language-tagged fenced code blocks, estimated Claude & GPT token counts.
  - Automatic `.gitignore` exclusion plus always-excluded build output (`.git`, `build`, `target`, `node_modules`, `.idea`, `out`, `.gradle`) and binary files.
  - Up to 15 files per bundle.
  - Live preview dialog with real-time token re-estimation.
  - Settings page (Settings → Tools → ContextPack) and license status/activation UI.
- **Pro** ($19 one-time lifetime license via Gumroad, `https://gaiceson.gumroad.com/l/contextpack-pro`)
  - Unlimited files and whole-workspace bundles.
  - Automatic secret masking (`[REDACTED]`): API keys/tokens (OpenAI, Anthropic, GitHub, AWS, Google, Slack, Stripe, Hugging Face, npm, SendGrid, JWT), Bearer tokens, URL credentials, PEM private keys, sensitive `key = value` / JSON assignments, and every value in `.env*` files.
  - Claude XML and JSON output formats.
  - Prompt wrappers: Code Review, Bug Hunt, Refactor.
  - License verified via Gumroad License API, re-checked at most once every 24 h, 7-day offline grace; refunds/disputes/chargebacks lock immediately.
- Compatible with IntelliJ IDEA, PyCharm, WebStorm, PhpStorm, GoLand, Rider, RubyMine, CLion, DataGrip 2024.1+ (Community and Ultimate), `since-build=241`, open-ended `until-build`.
- No telemetry; the only network call is Gumroad license verification.
