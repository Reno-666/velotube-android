# VeloTube — Custom YouTube WebView for Android

Lightweight (~5 MB) Android YouTube client built on **Android WebView + Jetpack Compose (Material 3)** with a custom OLED frosted-glass cinematic interface, **uBlock Origin / AdGuard** ad-blocking engine, playback speed control, background audio playback, and Picture-in-Picture (PiP).

## Features

- **uBlock Origin + AdGuard Ad-Blocking Engine**
  - **Network-level blocking (`AdblockEngine`)**: Lock-free ABP/AdGuard/uBlock parser (`||domain^`, `@@||exception^`, YouTube ad path rules) with built-in offline baseline (`assets/filters_builtin.txt`) and 1-tap live updates from official **uBlock Origin (`uAssets`)**, **AdGuard Mobile**, and **AdGuard DNS** filter lists.
  - **Document-Start JSON Pruning (`youtube_adblock.js`)**: Uses `WebViewCompat.addDocumentStartJavaScript` to prune `adPlacements`, `playerAds`, `adSlots`, and feed `adSlotRenderer` nodes from `ytInitialPlayerResponse`, `ytInitialData`, `fetch`, and `XMLHttpRequest` (`/youtubei/v1/player`, `get_watch`, `next`, `browse`, `search`) before YouTube's player reads them.
  - **Cosmetic Ad Hiding + Fallback Auto-Skipper**: Injects extracted YouTube cosmetic CSS selectors and instantly mutes/skips fallback player ads.
  - **Google Sign-In Safe**: Keeps `accounts.google.com`, `gstatic.com`, `i.ytimg.com`, and core playback endpoints protected so standard Google Sign-In works smoothly.
- **Custom Cinematic Glass WebView UI**
  - OLED `#000000` canvas, frosted-glass sticky headers & filter chips (`backdrop-filter: blur`), crimson `#E11D48` player scrubber, and rounded video thumbnails.
  - Live toggles (no page reload needed) for **OLED Frosted Glass Theme**, **Hide Shorts**, and **Hide Banners & Upsells**.
  - Compact native frosted-glass bottom dock with Back, Home, Speed, 1-tap PiP, and AdBlock Shield counter.
- **Playback Speed, Fullscreen, PiP & Background Audio**
  - Persistent playback speed selector (`0.5x` – `2.5x`) locked across YouTube SPA navigations.
  - Landscape immersive HTML5 fullscreen video support.
  - Full-bleed **Picture-in-Picture** mode with Play/Pause remote action + optional Auto-PiP on leave.
  - **Background Audio Playback** via Page Visibility shim + `MediaPlaybackService` foreground notification controls.

## Architecture (Minimal & Modular)

| File | Responsibility |
|---|---|
| `app/src/main/java/com/velotube/app/AdblockEngine.kt` | Pure JVM uBlock/AdGuard ABP filter parser, lock-free matcher, cosmetic extractor & live updater |
| `app/src/main/java/com/velotube/app/VeloWebView.kt` | Custom `WebView` subclass with document-start JS injection, request interception, login cookie/UA handling & JS bridge |
| `app/src/main/java/com/velotube/app/MediaPlaybackService.kt` | Foreground service keeping audio alive in background with Play/Pause/Stop notification |
| `app/src/main/java/com/velotube/app/AppSettings.kt` | `SharedPreferences` persistence and filter list presets |
| `app/src/main/java/com/velotube/app/ui/Theme.kt` | OLED dark + frosted-glass Material 3 tokens (WCAG AA verified) |
| `app/src/main/java/com/velotube/app/ui/Icons.kt` | Uniform 2dp-stroke custom vector icons |
| `app/src/main/java/com/velotube/app/ui/ControlSheet.kt` | Frosted-glass bottom dock, Control Sheet & offline recovery overlay |
| `app/src/main/java/com/velotube/app/MainActivity.kt` | Edge-to-edge host Activity handling fullscreen, PiP, predictive back & lifecycle |
| `app/src/main/assets/filters_builtin.txt` | Bundled offline uBlock Origin + AdGuard baseline rules |
| `app/src/main/assets/youtube_adblock.js` | Document-start JSON pruner, fallback ad-skipper, visibility shim & speed lock |
| `app/src/main/assets/youtube_cinematic.js` | Live OLED glass CSS, Hide Shorts, Hide Banners & PiP player mode |

## Build & Test

Requires JDK 17+ and Android SDK (API 35).

```bash
# Run unit tests (AdGuard / uBlock filter engine)
./gradlew testDebugUnitTest

# Build debug APK
./gradlew assembleDebug

# Build minified release APK (signed with debug key for easy sideloading)
./gradlew assembleRelease
```

APK output paths:
- Debug: `app/build/outputs/apk/debug/app-debug.apk`
- Release: `app/build/outputs/apk/release/app-release.apk`
