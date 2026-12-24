# Changelog

All notable changes to this project will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

## [1.0.2] - 2026-12-24 (RC)

### Changed
- Set `android.software.leanback` to `android:required="true"` in `AndroidManifest.xml` to satisfy Google Play's Android TV distribution track requirement (`versionCode = 10002`).

## [1.0.1] - 2026-12-24 (RC)

### Added
- `PRIVACY.md`, `CHANGELOG.md`, and GitHub issue templates (`.github/ISSUE_TEMPLATE/`).
- Keep Android Open notice and voluntary EU standards summary (`CRA`, `UNE-EN 301 549` / `EAA`, `DMA` + F-Droid) in `README.md` / `README.es-ES.md`.

### Changed
- Updated `compileSdk` and `targetSdk` to API 36 (Android 16) with AGP `8.9.1` and Gradle `8.11.1` to meet Google Play requirements (`versionCode = 10001`).
- Standardized Spanish README filename from `README.es.md` to `README.es-ES.md` with English precedence notice.

### Removed
- Removed deprecated `Configuration.TOUCHSCREEN_STYLUS` reference from `BezelDebugLogger` and unit tests.

## [1.0.0] - 2026-12-16 (RC)

### Added
- Initial public Release Candidate of **BezelTV** (`versionCode = 10000`).
- Pure-Dark OLED minimalist TV launcher built in Kotlin + Jetpack Compose for TV + Material 3 Expressive UI.
- Zero-permission `AndroidManifest.xml` (no `INTERNET` permission, 100% offline).
- Grid / Carousel Home layout (`16:9`), minimalist Top Bar, App Vault, physical TV Inputs (`TvInputManager` / `TvView`), local `CustomArt` & `.zip` packs (`icons/` + `wallpapers/` + `bezeltv-pack.json`), OLED burn-in-safe screensaver (`DreamService`), English (`en`) and Spanish (`es-ES`) hot language switching, and opt-in Developer Mode (`.txt`) with Privacy Mode.
- Passive `SHA-256` verified integration with optional **BezelTV Helper**.
