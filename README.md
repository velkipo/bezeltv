<p align="center">
  <img src="fastlane/metadata/android/en-US/images/tvBanner.png" alt="BezelTV" width="460" />
</p>

# BezelTV

[English](README.md) · [Español](README.es-ES.md)

**BezelTV** (`dev.velkipo.bezeltv`) is a lightweight, Pure-Dark OLED minimalist launcher built **100% from scratch** in Kotlin and Jetpack Compose for TV + Material 3 Expressive UI for **Android TV, Google TV, and Android-based Fire TV (Fire OS)** (`minSdk = 24`, `targetSdk = 35`).

- **Official Website:** [bezeltv.app](https://bezeltv.app/)
- **Artwork & Packs Gallery:** [bezeltv.app/gallery](https://bezeltv.app/gallery)
- **Companion (`BezelTV Helper`):** [bezeltv.app/helper](https://bezeltv.app/helper)
- **Bug Reports & Suggestions:** [bezeltv.app/report](https://bezeltv.app/report)
- **Privacy Policy:** [bezeltv.app/privacy](https://bezeltv.app/privacy)
- **License:** [GNU GPLv3](LICENSE) · [bezeltv.app/license](https://bezeltv.app/license) (`GPL-3.0-or-later`)
- **Studio:** [velkipo_](https://velkipo.dev/) · `hello@velkipo.dev`

---

## Platform Compatibility

- **Android TV & Google TV:** Android 7.0+ (`API 24+`).
- **Amazon Fire TV (Android-based Fire OS only):** Compatible with Fire TV devices running **Android-based Fire OS 6+**. **Not compatible with Amazon Vega OS** (newer Fire TV devices running Amazon's non-Android Linux-based OS).

---

## Core Principles

- **100% Offline & Zero `INTERNET` Permission:** BezelTV never declares `android.permission.INTERNET` and includes zero telemetry, analytics, ads, or proprietary SDKs ([Privacy details](https://bezeltv.app/privacy)).
- **Zero-Permission Baseline:** Built with **0 `<uses-permission>` entries** in `AndroidManifest.xml`.
- **Single APK + Local Artwork:** Installed app icons (`1:1`) and TV banners (`16:9`) are read directly from your device via `PackageManager`. Custom icons, wallpapers, and `.zip` art packs are imported locally (no third-party trademarks bundled).

---

## Screenshots

<details>
<summary>View TV screenshots (1080p)</summary>

| Home | App Vault |
|---|---|
| ![Home](fastlane/metadata/android/en-US/images/tvScreenshots/1.png) | ![App Vault](fastlane/metadata/android/en-US/images/tvScreenshots/2.png) |
| **TV Inputs** | **CustomArt & Packs** |
| ![TV Inputs](fastlane/metadata/android/en-US/images/tvScreenshots/3.png) | ![CustomArt](fastlane/metadata/android/en-US/images/tvScreenshots/4.png) |
| **Settings** | **OLED Screensaver / Carousel** |
| ![Settings](fastlane/metadata/android/en-US/images/tvScreenshots/5.png) | ![Screensaver](fastlane/metadata/android/en-US/images/tvScreenshots/6.png) |

</details>

---

## Features

- **Home Grid / Carousel (`16:9`):** Configurable **Grid** or **Carousel** layout (**3–5 columns** or `Auto`, default `4` Grid), smooth D-pad focus scaling (`1.22×`), deterministic long-press detection, optional initial focus on the first app, contextual menu (`Hold OK` / `Menu`), and free mixed reordering of apps and TV inputs.
- **Minimalist Top Bar:** Live clock (`System` / `12-hour` / `24-hour`), optional opt-in RAM/Storage pill, and icon-only shortcuts for **Apps** (default), **TV Inputs**, **Bluetooth**, **Network**, and **BezelTV Settings** (long-press Settings for the quick menu: *BezelTV Settings*, *BezelTV Helper Settings*, *System Settings*).
- **App Vault:** Asynchronous catalog via `PackageManager` with `4–7` columns (`Auto 4–6`), alphabetical sorting by custom label, configurable filters (`All`, `On Home`, `Not on Home`, `Hidden`), **Add/Remove on Home**, customization, and **App info**.
- **OLED Burn-In-Safe Screensaver:** Built-in `#000000` moving clock screensaver (off by default, `1–30 min` presets or custom `1–120 min`) plus standard `DreamService` support on compatible Android TV / Google TV devices.
- **Standard TV Inputs (`TvInputManager`):** Auto-discovery of physical inputs (HDMI, Tuner DTV/ATV/Cable/Satellite, Composite, Component, SCART, S-Video, Audio/AUX, VGA, DVI, DisplayPort) filtering out virtual/HDMI-CEC duplicates, native passthrough playback (`TvView`), direct Fire OS Live TV launch, optional Home tiles, and custom banners.
- **Local `CustomArt` & `.zip` Packs:**
  - Rename or hide apps and TV inputs.
  - Import unified `16:9` icons (normalized to `960×540` lossless WebP on Android 11+ / PNG on Android 7–10; `1:1` icons accepted with interactive confirmation centered on a transparent `960×540` canvas) and wallpapers (`centerCrop` to `1920×1080`, custom dark-gradient debanding + `1×1` fine dithering, plus configurable `0% / 25% / 50% / 75%` dimming for custom wallpapers).
  - Import local `.zip` art packs (`icons/`, `wallpapers/`, optional `bezeltv-pack.json`) — browse community-ready packs and wallpapers in the [official Gallery](https://bezeltv.app/gallery).
- **Multilingual & Offline Diagnostics:** English (`en`) default and Spanish (`es-ES`) built in with hot in-app language switching (`API 24–35+`, Weblate-ready), plus opt-in **Developer Mode (`.txt`)** (`4 MB` rotating log) with **Privacy Mode** anonymization.

---

### Creating `.zip` Art Packs & Wallpapers (Fast Import Standard)

BezelTV supports official and community `.zip` packs (also featured on [bezeltv.app/gallery](https://bezeltv.app/gallery)) with optional fast-import metadata:

```text
my-pack.zip
├── bezeltv-pack.json     # Optional; enables fast-import when "preoptimized": true
├── icons/                # 16:9 icons (package_name.webp auto-assigns; others go to Gallery)
└── wallpapers/           # Horizontal wallpapers (min 1280×720, aspect 1.45–2.40, max 33 MB)
```

```json
{
  "format": "bezeltv-pack",
  "version": 1,
  "name": "My OLED Pack",
  "author": "Creator",
  "preoptimized": true
}
```

- **Limits:** max `11 MB` per icon (`320×180` min `16:9`, `192×192` min `1:1`), `33 MB` per wallpaper (`1280×720` min), up to `200` entries / `500 MB` uncompressed per `.zip`. Flat `.zip` files with root images prompt whether to import them as icons or wallpapers.
- **Fast-import (`"preoptimized": true` or `bezeltv:preoptimized="true"` in WebP `XMP`/`EXIF` or PNG `tEXt`):** clean lossless PNG / WebP Lossless (`VP8L`) `960×540` icons copy directly without re-encoding, and clean lossless wallpapers skip slow CPU debanding.
- **Wallpaper Home Safe Band (BezelTV TV Layout):** between the Top Bar (`y ≈ 161 px` in `1080p`) and the first tile row (`y ≈ 568 px` idle, `~540 px` with `1.22×` focus zoom), the unobstructed upper-middle band spans **`y ≈ 180–540 px` (`1080p`)** / **`y ≈ 360–1080 px` (`4K`)** (~`17%–50%` of screen height).

---

## Optional Companion: `BezelTV Helper`

To keep **BezelTV** strictly at **0 permissions**, optional accessibility features — physical remote button remapping, window redirections, and Android-based Fire OS Home redirection — live in the separate companion app **BezelTV Helper** (`dev.velkipo.bezeltv.helper`). BezelTV detects it passively via `SHA-256` signature verification and integrates its settings automatically when installed.

- **Helper Website & Setup Guide:** [bezeltv.app/helper](https://bezeltv.app/helper)
- **Helper Source & Releases:** [github.com/velkipo/bezeltv-helper](https://github.com/velkipo/bezeltv-helper)

---

## Translations & Contributions

[![Translation status](https://hosted.weblate.org/widget/bezeltv/app/svg-badge.svg)](https://hosted.weblate.org/engage/bezeltv/)

- BezelTV uses `res/values/strings.xml` (`en`) as its base language and ships with `es-ES` (`res/values-es-rES/strings.xml`) (`generateLocaleConfig = true`).
- **Translate on Hosted Weblate:** [hosted.weblate.org/projects/bezeltv](https://hosted.weblate.org/projects/bezeltv/) ([App component](https://hosted.weblate.org/projects/bezeltv/app/))
- **Translation guideline:** *When translating, please keep wording gender-neutral and inclusive without assuming the user's gender.*
- **Feedback & Bug Reports:** Share issues, suggestions, or diagnostic logs (enable **Privacy Mode** if desired) at [bezeltv.app/report](https://bezeltv.app/report) or via GitHub Issues.

---

## Building from Source

```bash
./gradlew testDebugUnitTest assembleDebug assembleRelease
```

- Release builds enable **R8** and resource shrinking, omit Google `dependenciesInfo` for reproducible builds, and read optional release signing configuration from a local `keystore.properties` (excluded from Git).
- **Official Release Signing Certificate (`SHA-256`):**
  ```text
  94:46:5B:7D:90:CA:E1:D4:5B:BB:FF:F8:59:0C:56:E6:BF:BE:73:5E:87:CB:EA:EA:A8:A5:5C:6C:6F:21:B0:8C
  ```
- **Verify Release Downloads:** Each GitHub Release includes a matching `.apk.sha256` checksum file (`sha256sum -c bezeltv-*.apk.sha256`).

---

## Open Android & Voluntary EU Standards

- **Keep Android Open:** We support [Keep Android Open](https://keepandroidopen.org/) — users should keep the freedom to install open-source software directly on devices they own without mandatory developer gatekeeping.
- **European standards (voluntary FOSS alignment):** Even where exempt as non-commercial free and open-source software, `velkipo_` voluntarily aligns BezelTV with **EU Cyber Resilience Act (CRA)** security practices, **UNE-EN 301 549 / EAA** accessibility standards, and open distribution principles (**DMA** + **F-Droid** Reproducible Builds).

---

## Links

- [Official Website](https://bezeltv.app/) · [Gallery](https://bezeltv.app/gallery) · [Helper](https://bezeltv.app/helper) · [Privacy](PRIVACY.md) · [Changelog](CHANGELOG.md) · [Report](https://bezeltv.app/report) · [License](https://bezeltv.app/license)
