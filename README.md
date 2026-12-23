# Sonora

A modern, offline-first music streaming application for **Android, iPhone and iPad, macOS, Windows and Linux**, built with **Kotlin Multiplatform**, **Compose Multiplatform** and **Material 3**, with **Jetpack Media3** powering playback on Android.

Designed around clean modular architecture, smooth motion choreography, and responsive phone, foldable, tablet and desktop layouts, Sonora pairs YouTube Music InnerTube discovery with live radio, synchronized lyrics, chunked offline downloads, and a customizable audio engine.

**Website & download:** https://sonora-landing.vercel.app · [Latest release](https://github.com/Kyawkk/Sonora/releases/latest) · [Sponsor on Ko-fi](https://ko-fi.com/kyawzinlinn)

[![Latest Release](https://img.shields.io/github/v/release/Kyawkk/Sonora?style=flat-square&label=Release)](https://github.com/Kyawkk/Sonora/releases/latest)
[![Sponsor on Ko-fi](https://img.shields.io/badge/Ko--fi-Sponsor%20Sonora-FF5E5B?style=flat-square&logo=ko-fi&logoColor=white)](https://ko-fi.com/kyawzinlinn)
[![License](https://img.shields.io/badge/License-Apache%202.0-blue.svg?style=flat-square)](LICENSE)

> [!WARNING]
> **Unofficial project, for educational purposes.** Sonora is not affiliated with, endorsed by, or sponsored by YouTube or Google. It plays music from YouTube Music without an official API, so using it may go against the [YouTube Terms of Service](https://www.youtube.com/t/terms) and the rights of the artists and labels who own the music. You are responsible for how you use it. If you can, please also support the artists you love through a paid service.
>
> The **Free music** section is different: it comes from the [Internet Archive](https://archive.org/details/netlabels) and is shared by its artists under Creative Commons licences. Each release shows its artist and licence; please follow the licence terms.

## Platforms & downloads

One shared codebase, the same design and features on every platform. Grab the file for your device from the [latest release](https://github.com/Kyawkk/Sonora/releases/latest).

| Platform | File | Notes |
| --- | --- | --- |
| Android | `.apk` | Android 7.0 or newer |
| iPhone / iPad | `.ipa` | Not signed by Apple. Sideload with [Sideloadly](https://sideloadly.io) or [AltStore](https://altstore.io) |
| macOS | `.dmg` (Apple Silicon or Intel) | Not signed yet. See below |
| Windows | `.msi` | SmartScreen may warn: More info, then Run anyway |
| Linux | `.deb` | `sudo apt install ./Sonora-*.deb` |

**macOS:** the app is not signed or notarized, so macOS blocks it the first time. Click **Done**, then open *System Settings > Privacy & Security* and click **Open Anyway**. If it is still blocked, run `sudo xattr -cr /Applications/Sonora.app`.

**iPhone:** open the IPA with Sideloadly or AltStore, which sign it with your own Apple ID. Turn on *Developer Mode* in Settings > Privacy & Security first. With a free Apple ID the app lasts 7 days before it needs refreshing. Installers that work from a link will not accept the unsigned file.

---

## Screenshots

### Phone

<p align="center">
  <img src="screenshots/phone-home.png" width="18%" alt="Phone Home & MiniPlayer" />
  <img src="screenshots/phone-now-playing.png" width="18%" alt="Phone Now Playing" />
  <img src="screenshots/phone-lyrics.png" width="18%" alt="Phone Synced Lyrics" />
  <img src="screenshots/phone-queue.png" width="18%" alt="Phone Queue" />
  <img src="screenshots/phone-search.png" width="18%" alt="Phone Search" />
</p>
<p align="center">
  <img src="screenshots/phone-library.png" width="18%" alt="Phone Library" />
  <img src="screenshots/phone-playlist.png" width="18%" alt="Phone Playlist Detail" />
  <img src="screenshots/phone-settings.png" width="18%" alt="Phone Settings" />
  <img src="screenshots/floating-lyrics.webp" width="18%" alt="Floating Lyrics Overlay" />
</p>

### Tablet

<p align="center">
  <img src="screenshots/tablet-home.png" width="48%" alt="Tablet Home & Live Radio" />
  <img src="screenshots/tablet-search.png" width="48%" alt="Tablet Search & Moods" />
</p>
<p align="center">
  <img src="screenshots/tablet-now-playing.png" width="48%" alt="Tablet Two-Pane Now Playing" />
  <img src="screenshots/tablet-lyrics.png" width="48%" alt="Tablet Synced Lyrics" />
</p>
<p align="center">
  <img src="screenshots/tablet-library.png" width="48%" alt="Tablet Library & Smart Mixes" />
  <img src="screenshots/tablet-settings.png" width="48%" alt="Tablet Two-Pane Settings" />
</p>

### Desktop (macOS / Windows / Linux)

<p align="center">
  <img src="screenshots/desktop/desktop-home.png" width="48%" alt="Desktop Home & Live Radio" />
  <img src="screenshots/desktop/desktop-now-playing.png" width="48%" alt="Desktop Now Playing & Queue" />
</p>
<p align="center">
  <img src="screenshots/desktop/desktop-lyrics.png" width="48%" alt="Desktop Synced Lyrics" />
  <img src="screenshots/desktop/desktop-audio-path.png" width="48%" alt="Desktop Audio Quality, Speed & Sleep Timer" />
</p>
<p align="center">
  <img src="screenshots/desktop/desktop-handoff.png" width="48%" alt="Continue on Another Device Wi-Fi Radar" />
  <img src="screenshots/desktop/desktop-wifi-share.png" width="48%" alt="Wi-Fi Playlist Share Radar" />
</p>

---

## Features

### Discovery, Home & Search
- **Rich Home Feed**: Aggregates Home, Explore, Charts, and New Releases shelves alongside **Recently Played**, **Your Favorite Artists**, **"Because you listened to..."** recommendations, **Browse by Genre**, and **Live Radio Stations**.
- **Mood & Genre Filtering**: Instant mood filter chips (*All*, *Focus*, *Workout*, *Chill*, *Party*, *Romance*, *Pop*, *Hip-Hop*, *R&B*, *Rock*, *Lo-Fi*, *Jazz*, *Sleep*, *Throwback*).
- **Paginated Search**: Debounced autocomplete suggestions, search history, category filter chips (*All*, *Songs*, *Videos*, *Artists*, *Albums*, *Playlists*), and **See all** continuation pagination.
- **Browse Moods & Genres**: Dedicated category detail pages with endless scroll pagination.
- **Free Music**: A "Free music" shelf on Home and a **Free music** search filter, backed by the Internet Archive's Creative Commons netlabels collection. No account or key needed, and each release shows its artist and licence.
- **Live Radio**: A curated station grid with genre chips, favorite stations, a "Now on air" card, shimmer loading skeletons, and staggered tile entrances.
- **Shared Links & TikTok Playback**: Open `music.youtube.com`, `youtu.be`, and shared **TikTok** video or creator channel links directly in Sonora. A shared song appears in a sheet to **Play now** (with a related-track radio queue) or **Add to queue**, and a shared playlist or TikTok creator opens its detail page. Nothing plays until you choose.

### Playback & Audio Engine
- **Background Media3 Service**: Lifecycle-independent playback via `MediaLibraryService` and `MediaController` with Android Auto / media browse support and lock-screen / notification controls.
- **Reliable Chunked Streaming**: Custom `ChunkedRangeDataSource` fetches `googlevideo.com` streams in bounded 512 KB byte-range chunks with `C.WAKE_MODE_NETWORK` to prevent mid-track stalls and CDN 403 errors.
- **Audio Quality & Path Details**: Selectable **Low**, **Medium**, and **High** streaming & download quality in Settings, a live stream bitrate badge (`kbps`) in Now Playing (hidden when unavailable), and an **Audio Path** summary showing active source, bitrate, and speed.
- **Seamless Gapless, Crossfade, Volume & Equalizer**: Apple Music-style `2.2s` equal-power S-curve mixing in **Gapless** mode plus `3s`, `5s`, or `8s` crossfade with user-volume preservation, a capsule-style **Volume Slider** in Now Playing and the Desktop bar, **SponsorBlock** auto-skip for non-music segments, volume normalization, playback speed (`0.5x`–`2.0x`), sleep timer with gentle fade-out, an Android studio equalizer (Preamp, Bass Boost, Surround Virtualizer, presets), and a Desktop 5-band equalizer (`BiquadEqualizer`).
- **Interactive Queue & LAN Jam**: Drag-to-reorder and swipe-to-remove queue management, quick mood-steering pills (*More like this*, *Chill*, *Upbeat*), YouTube Music's real "Up next" list, lookahead pre-resolution, automatic related-track radio continuation, and **LAN Jam** (`Add to queue` from connected devices).
- **Share & Song Details**: Share a song as a Sonora link that opens and offers it in the app, copy the link, or open a **Song details** page from any track's ⋮ menu.
- **Streaming Cache & Start Radio**: An on-disk stream cache for replays and "Start radio" from any song.
- **Notification Controls**: Media notification with Like and Shuffle actions that opens Now Playing when tapped.

### Now Playing & Synchronized Lyrics
- **Dynamic Palette & Animated Atmospheric Blur**: Extracts dominant/vibrant colors via `androidx.palette:palette-ktx` to tint play controls, seekbar, and equalizer bars over a fluid, counter-drifting blurred artwork backdrop while playing (toggleable in **Settings → Appearance**), alongside smooth `2×2` mixed playlist collages.
- **Lyrics Motion Layout & Artwork Swipe**: In compact Now Playing, toggling Lyrics smoothly shrinks and docks the album art beside the title, artist, and Like button while synced lyrics glide into view. Swipe left/right on the Now Playing artwork or MiniPlayer to skip tracks.
- **Synced & Romanized Lyrics**: Time-synced scrolling lyrics from YouTube Music, LRCLIB and lrcmux, with offline Hangul/Kana **Romanize** toggle, **Sync** timing offset adjustment, a **Back to current line** jump pill, plain-text fallbacks, offline caching, progressive line blur, single-tap line seeking, adjustable text size, and a full-screen view.
- **Floating Lyrics Overlay**: Optional synced lyrics bar shown over other apps while music plays in the background (needs the "Display over other apps" permission), with animated line changes and the app's artwork-tinted design.
- **Share Lyric Card**: Export selected lyric lines as a high-resolution (1440×1800) image card with blurred artwork, cover and the app font.

### Offline Downloads, Account Sync & Cross-Device Control
- **Google / YouTube Music Sign-In**: Securely sign in (AndroidKeyStore, iOS Keychain, Desktop AES-GCM) to sync your YouTube Music playlists, liked songs, artists, albums, and history across Home and Library, create/update YouTube Music playlists, and sync your account to nearby devices over Wi-Fi.
- **Continue Playback & Live Remote Control**: Hand off your full queue and exact timestamp to nearby Android, iOS, or Desktop devices over Wi-Fi radar, or switch to **Remote Control** mode to view live artwork, progress, and control Play/Pause/Previous/Next on another device.
- **Offline-First Resolution & Caching**: Automatically prefers local device audio and completed `.m4a` downloads before making remote stream requests, and caches synced/plain lyrics (`OfflineLyricsStore`) and artwork (`OfflineArtworkStore`) locally across Android, Desktop, and iOS.
- **Chunked WorkManager Downloads**: Single-track and batch playlist downloads respect the selected audio quality and use bounded `Range` requests with live progress tracking.
- **Storage Manager**: Inspect downloaded tracks, per-track file sizes, and active download progress in Settings, remove individual items, or clear downloads/cache.
- **Auto-Download Liked Songs**: Optionally keep every liked song (both local and synced from YouTube Music) available offline, with download retry and cancel.
- **Library, Multi-Source Import & Sharing**: Auto-generated *Most Played*, *Recently Added*, and *Offline Ready* smart mixes, custom playlists, batch multi-select in playlists, Listening Recap stats, playlist sharing via Wi-Fi radar or `.sonora` export, multi-source import (Spotify, Deezer, `.sonora`, CSV, and Wi-Fi transfer), JSON backup/restore, and local audio scanning.

### Adaptive UI, Desktop Chrome & Motion
- **Phone, Foldable, Tablet & Desktop Layouts**: Uses `WindowSizeClass` to switch smoothly between a frosted `Haze` bottom navigation bar, a transparent blurred `NavigationRail` (with **Live Radio**), and a native Desktop sidebar (`240dp`), full-width frosted `DesktopPlayerBar`, toggleable `320dp` Queue & Lyrics side drawer, Desktop System Tray / Menu Bar mini-player, and keyboard shortcuts (`Space`, `Esc`, `←/→` ±10s, `⌘/Ctrl+←/→`, `⌘/Ctrl+F`, `⌘/Ctrl+L`, `?`).
- **Motion, Custom Icons & Tactile Polish**: Bespoke `SonoraIcons` across navigation and Settings, capsule-style volume & seek sliders, progressive frosted-glass collapsing headers across Home, Library, Search, Import, and detail screens, a scroll-morphing floating `MiniPlayer`, unified `SonoraGlassSheet` bottom sheets and `SonoraAnimatedListItem` entrance animations, shimmer loading skeletons, predictive back gestures, and subtle haptic feedback.
- **Home Screen Widget**: Resizable widget with a blurred artwork backdrop, thumbnail, and Like / Play-Pause / Next buttons that stay in sync with playback.
- **Eight Languages**: English, Burmese, Vietnamese, Korean, Japanese, Thai, and Chinese (Simplified & Traditional), with in-app language switching and no restart.
- **Themes & Settings**: Light, dark and pure-black themes, artwork-tinted backgrounds, and a redesigned Settings page that also links to the Xiaomi / HyperOS background-running permissions.

### In-App Updates
- **Update Checks**: Checks GitHub releases on launch and shows a glass sheet with styled release notes. Download the APK in-app with live progress, verification and install, or skip a version. Settings > Updates lists every release.

---

## Architecture & Modules

```text
Sonora/
├── app/                   # Android app: navigation shell, Hilt DI, widget, Settings, updater, LAN sync
├── shared/                # Kotlin Multiplatform: models, InnerTube/lyrics/SponsorBlock, Room, DataStore,
│                          #   ViewModels, playback queue (Android, Desktop, iOS)
├── core/
│   └── designsystem/      # Compose Multiplatform: theme, typography, shared components, string resources
├── ui/                    # Compose Multiplatform screens: Home, Search, Library, Radio, detail pages,
│                          #   MiniPlayer, Now Playing, lyrics, shared SonoraApp shell
├── playback/              # Android only: Media3PlaybackService, Media3PlaybackController, Equalizer
├── desktopApp/            # Desktop (macOS / Windows / Linux) window
├── iosApp/                # iOS app (Swift entry point + XcodeGen project spec)
└── benchmark/             # Macrobenchmark startup & frame-timing performance tests
```

- **Multiplatform**: Android, iOS and Desktop run the same shared screens and logic, including downloads,
  synced lyrics, Google/YouTube Music account sync, Wi-Fi playback handoff & remote control,
  multi-source playlist import/export, share links, equalizer, and in-app language switching. A few platform-specific
  extras are Android-only for now: Android Auto, the home screen widget, floating lyrics,
  and local audio scanning.

- **State & UDF**: Feature `ViewModel`s expose immutable `StateFlow` UI states collected lifecycle-safely via `collectAsStateWithLifecycle()`.
- **Data Layer**: `Room` for library/playlists/downloads/history, `DataStore` for preferences & search history, `OkHttp` + `kotlinx.serialization` for InnerTube/Lyrics/SponsorBlock, and `WorkManager` (`HiltWorkerFactory`) for background downloads.

---

## Tech Stack

| Layer | Technology |
| --- | --- |
| Language | 100% Kotlin (plus a thin Swift entry point on iOS) |
| UI | Compose Multiplatform, Material 3, MotionLayout, Haze (`dev.chrisbanes.haze`), `RemoteViews` widget (Android) |
| Audio | Jetpack Media3 on Android, FFmpeg-based playback on Desktop, AVFoundation on iOS |
| DI | Hilt on Android, Koin in shared code |
| Persistence | Room (multiplatform), Jetpack DataStore |
| Networking & Parsing | OkHttp and Ktor, Kotlinx Serialization |
| Images & Color | Coil 3, AndroidX Palette |
| Background Work | WorkManager, Kotlin Coroutines & Flow |

---

## Getting Started

### Prerequisites
- **Android Studio** Ladybug or newer
- **JDK 17** or higher (the Gradle daemon is configured for JDK 25 and downloads it automatically)
- **Android SDK** (`compileSdk = 37`, `targetSdk = 37`, `minSdk = 24`)

### Build & Verify

1. **Clone the repository**:
   ```bash
   git clone https://github.com/Kyawkk/Sonora.git
   cd Sonora
   ```

2. **Build Debug APK**:
   ```bash
   ./gradlew assembleDebug
   ```

3. **Run Unit Tests & Lint**:
   ```bash
   ./gradlew testDebugUnitTest lintDebug
   ```

4. **Build Minified Release APK (R8)**:
   ```bash
   ./gradlew assembleRelease
   ```
   The release build is minified and resource-shrunk, targets `arm64-v8a` and `armeabi-v7a`, and is signed with the keystore described below.

### Run on Desktop

```bash
./gradlew :desktopApp:run
```

Playback uses a bundled FFmpeg decoder, so nothing else needs installing. The first build downloads it.

### Run on iOS

Needs Xcode and [XcodeGen](https://github.com/yonaskolb/XcodeGen) (`brew install xcodegen`):

```bash
cd iosApp && xcodegen generate && open Sonora.xcodeproj
```

Pick a simulator and press Run. The first build compiles the shared Kotlin code through Gradle.

### Signing

Release signing reads `SONORA_STORE_FILE`, `SONORA_STORE_PASSWORD`, `SONORA_KEY_ALIAS` and `SONORA_KEY_PASSWORD` from `local.properties` or environment variables. Never commit a keystore.

---

## Sponsor & Support

Sonora is free and open-source, with no ads and no paywalls, and it will stay that way. Every feature works without paying.

If Sonora saves you time or brings joy to your daily listening, consider supporting ongoing development and multiplatform releases:

<p>
  <a href="https://ko-fi.com/kyawzinlinn">
    <img src="https://img.shields.io/badge/Support%20on%20Ko--fi-Buy%20me%20a%20coffee-FF5E5B?style=for-the-badge&logo=ko-fi&logoColor=white" alt="Sponsor on Ko-fi" />
  </a>
</p>

- **Sponsor:** [ko-fi.com/kyawzinlinn](https://ko-fi.com/kyawzinlinn)
- **Contribute:** Star the repo, open issues, or submit pull requests for Android, iOS, or Desktop.
- **Support Artists:** Sonora is not a replacement for supporting the artists you love—please support them directly when you can.

---

## License

```text
Copyright (C) 2026 Kyaw Zin Linn

Licensed under the Apache License, Version 2.0 (the "License");
you may not use this file except in compliance with the License.
You may obtain a copy of the License at

    http://www.apache.org/licenses/LICENSE-2.0
```
