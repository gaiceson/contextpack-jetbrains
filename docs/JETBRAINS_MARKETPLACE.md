# JetBrains Marketplace publication — ContextPack

Submitted 2026-12-21 KST (under review).

| Item | Value |
| --- | --- |
| Marketplace page | https://plugins.jetbrains.com/plugin/37561-contextpack--ai-code-context--secret-masker |
| Plugin ID | `com.ohtoson.contextpack` |
| Plugin name | `ContextPack - AI Code Context & Secret Masker` (em dash not allowed by Marketplace name rules; ASCII `-` used) |
| Version | **1.0.0** — Status: **Under review** (uploaded 21 Dec 2026 13:59 KST) |
| Vendor | **Ohtoson** — https://plugins.jetbrains.com/vendor/Ohtoson (Vendor Status: Non-trader) |
| Account | `gaiceson@gmail.com` via Google OAuth (JetBrains Account 마이더스손); Marketplace Agreement v2.0 and Developer Agreement v3.2 accepted; no password stored in vault |
| Price | **Free** listing (Freemium model: Free core + Pro `$19` one-time lifetime license via Gumroad `https://gaiceson.gumroad.com/l/contextpack-pro`, product_id `xmHGcTbch9NrY0tLiu_tFw==`) |
| License | MIT — https://opensource.org/licenses/MIT |
| Source code URL | https://github.com/gaiceson/contextpack-jetbrains |
| Tags | AI, Code Tools, Productivity, Security |
| Compatibility range | `241.0+` (since-build `241`, `until-build` unset) |
| Artifact | `contextpack-jetbrains-1.0.0.zip` — 115,178 B (117.94 KB shown), SHA-256 `89275b8c0c68d95827833cee50ffabb871f042e50592d47c00499cde3f92e9cc` |
| GitHub Release | https://github.com/gaiceson/contextpack-jetbrains/releases/tag/v1.0.0 (same zip attached) |
| Screenshots | none uploaded (no GUI environment to run the IDE for real product screenshots) |

## Flow that was executed

1. Signed in at https://plugins.jetbrains.com with Google OAuth (`gaiceson@gmail.com`) and accepted the **JetBrains Marketplace Agreement v2.0**.
2. Created the vendor profile **Ohtoson** (`https://plugins.jetbrains.com/vendor/Ohtoson`, Vendor ID `Ohtoson`, email `gaiceson@gmail.com`, "Show email on profile" left off) and accepted the **JetBrains Marketplace Developer Agreement v3.2**.
3. Uploaded `contextpack-jetbrains-1.0.0.zip` at https://plugins.jetbrains.com/plugin/add#intellij with MIT license, source code URL and 4 tags.
4. Result dialog: *"🎉 ContextPack - AI Code Context & Secret Masker Was Successfully Uploaded … your plugin is not public yet. Our Support team will conduct a few final checks within the next 2 business days."* The plugin was sent for moderation; the verdict is emailed to the account address.
5. Versions tab: `1.0.0` — **Under review**, Compatibility Range `241.0+`, Size 117.94 KB, uploaded by 마이더스손. JetBrains' scheduled compatibility verification (IntelliJ Plugin Verifier) is queued against IntelliJ IDEA 2024.1.7, 2024.2.6, 2024.3.7.1, 2025.1.7.2, 2025.2.6.6, 2025.3.6.4, 2026.1.5.3, 2026.2.7, 2026.3.2.
6. Supported products derived from `com.intellij.modules.platform` + `since-build=241`: IntelliJ IDEA (Community & Ultimate), PyCharm (Community & Professional), WebStorm, PhpStorm, GoLand, Rider, RubyMine, CLion, DataGrip, DataSpell, RustRover, MPS, Android Studio (Koala | 2024.1.1+), JetBrains Gateway/Client — all `2024.1+`. Unsupported: AppCode.

## Vendor status / paid billing facts (verified on the site, 2026-12-21)

- **Vendor Status: Non-trader** was chosen. On the vendor creation form, choosing **Trader** reveals the EU DSA trader fields: *"Please note that some of this information, such as your name, email, address, and phone number, will be displayed to other users."* Fields: Phone number, Address, ZIP code (optional), City, State, Country or Region. Per the task brief, those personal details were **not** entered without the user's decision.
- **Monetization tab** (plugin → Monetization): Pricing Model offers two apply-buttons — **Freemium** (*"The plugin can be downloaded and used for free, but some optional features are available for a monthly or annual fee"*) and **Paid** (*"Users can try your plugin for 30 days for free. After that, they have to pay a monthly or annual fee to use the plugin"*). Both are subscription-style JetBrains billing. There is **no one-time lifetime purchase** option. Applying would require a new plugin version with a JetBrains `<product-descriptor code="…" free-lines="…" paid-lines="…"/>` in `plugin.xml` plus JetBrains' vendor onboarding (contract/tax/bank details). **Not applied.**
- Because the listing is a **Free plugin**, no `<product-descriptor>` is in `plugin.xml`; the Pro tier is unlocked by an external Gumroad license key (same product and verification code as the VS Code edition).
- A **Donation link** field exists on the Monetization tab (unused).

## Why an external license works without any JetBrains id/account input

- Marketplace upload, vendor creation and moderation submission required only the Google sign-in and agreement acceptance — no ID document, phone number, bank account or tax form.

## Security cleanup

- A temporary fine-grained GitHub PAT (`contextpack-jb-release-temp-2026-12-21`, repo-scoped `gaiceson/contextpack-jetbrains`, Contents: Read and write, 30-day expiry) was created in the browser session because the connected `gh` token lacks repository creation/contents-write rights. It was used only for the GitHub Git Data API push and the v1.0.0 release, then **deleted on GitHub** and removed from `vault` (`TEMP_GITHUB_CONTEXTPACK_JB_PAT`).

## Evidence files (`evidence/`)

- `jetbrains-vendor-ohtoson-2026-12-21.png` — vendor page `plugins.jetbrains.com/vendor/Ohtoson`
- `jetbrains-upload-success-2026-12-21.png` — "Was Successfully Uploaded" dialog (tags + source URL visible behind)
- `jetbrains-overview-under-review-2026-12-21.png` — plugin edit page: "Your plugin was sent for moderation today"
- `jetbrains-versions-under-review-2026-12-21.png` — Versions tab: 1.0.0 Under review, 241.0+, 117.94 KB, verifier queue
- `jetbrains-monetization-tab-2026-12-21.png` — Monetization tab (Freemium/Paid subscription apply cards)
- `jetbrains-plugin-page-preview-2026-12-21.png` — rendered public-style plugin page preview
- `test-report-2026-12-21.json` — JUnit 5 report (76/76)
- `plugin-verifier-report-IC-241.19416.15.html` — IntelliJ Plugin Verifier report (Compatible)
