# Sonora

A modern, offline-first music streaming application for Android built with **Kotlin**, **Jetpack Compose**, **Material 3**, and **Jetpack Media3**.

Designed around clean modular architecture, smooth motion choreography, and responsive phone, foldable, and ultra-wide tablet layouts, Sonora pairs YouTube Music InnerTube discovery with live radio, synchronized lyrics, chunked offline downloads, and a customizable audio engine.

---

## Features

### Discovery, Home & Search
- **Rich Home Feed**: Aggregates Home, Explore, Charts, and New Releases shelves alongside **Recently Played**, **Your Favorite Artists**, **"Because you listened to..."** recommendations, **Browse by Genre**, and **Live Radio Stations**.
- **Mood & Genre Filtering**: Instant mood filter chips (*All*, *Focus*, *Workout*, *Chill*, *Party*, *Romance*, *Pop*, *Hip-Hop*, *R&B*, *Rock*, *Lo-Fi*, *Jazz*, *Sleep*, *Throwback*).
- **Paginated Search**: Debounced autocomplete suggestions, search history, category filter chips (*All*, *Songs*, *Videos*, *Artists*, *Albums*, *Playlists*), and **See all** continuation pagination.
- **Browse Moods & Genres**: Dedicated category detail pages with endless scroll pagination.

### Playback & Audio Engine
- **Background Media3 Service**: Lifecycle-independent playback via `MediaLibraryService` and `MediaController` with Android Auto / media browse support and lock-screen / notification controls.
- **Reliable Chunked Streaming**: Custom `ChunkedRangeDataSource` fetches `googlevideo.com` streams in bounded 512 KB byte-range chunks with `C.WAKE_MODE_NETWORK` to prevent mid-track stalls and CDN 403 errors.
- **Audio Quality & Badge**: Selectable **Low**, **Medium**, and **High** streaming & download quality in Settings, plus an optional quality badge (`LOW` / `MED` / `HIGH` / `LOCAL`) in Now Playing.
- **Crossfade, Gapless & Equalizer**: Configurable `0s` (Gapless), `3s`, `5s`, or `8s` crossfade, volume normalization, playback speed (`0.5x`–`2.0x`), sleep timer (timed or end-of-song), and multi-band equalizer with presets.
- **Interactive Queue**: Drag-to-reorder and swipe-to-remove queue management with lookahead pre-resolution and automatic related-track radio continuation.

### Now Playing & Synchronized Lyrics
- **Dynamic Palette & Atmospheric Blur**: Extracts dominant/vibrant colors via `androidx.palette:palette-ktx` to tint play controls, seekbar, and equalizer bars over a smoothly crossfading blurred artwork backdrop.
- **Synced LRC Lyrics**: Time-synced scrolling lyrics with progressive line blur, single-tap line seeking, and **Share Lyric Card** social image export.

### Offline Downloads, Library & Sync
- **Offline-First Resolution**: Automatically prefers local device audio and completed `.m4a` downloads before making remote stream requests.
- **Chunked WorkManager Downloads**: Single-track and batch playlist downloads respect the selected audio quality and use bounded `Range` requests with live progress tracking.
- **Storage Manager**: Inspect downloaded tracks, per-track file sizes, and active download progress in Settings, remove individual items, or clear downloads/cache.
- **Library & Smart Mixes**: Auto-generated *Most Played*, *Recently Added*, and *Offline Ready* smart mixes, custom playlists, favorite artists, Spotify CSV import, JSON backup/restore, local audio scanning, and LAN peer sync.

### Adaptive UI, Motion & Widget
- **Phone, Foldable & Tablet Layouts**: Uses `WindowSizeClass` to switch smoothly between a frosted `Haze` bottom navigation bar and a `NavigationRail` (both smoothly hidden on secondary detail screens), plus a two-pane Now Playing + Queue/Lyrics layout on expanded screens.
- **Motion & Tactile Polish**: `MotionLayout` collapsing headers on Artist, Playlist, and Category detail screens, unified `SonoraAnimatedListItem` entrance animations, shimmer loading skeletons, predictive back gestures, and subtle haptic feedback.
- **Home Screen Widget**: Compact Jetpack Glance widget for quick play/pause and track status.

---

## Architecture & Modules

```text
Sonora/
├── app/                   # UI screens, ViewModels, Navigation, DI, Room, DataStore, WorkManager
├── playback/              # Media3PlaybackService, Media3PlaybackController, ChunkedRangeDataSource, Equalizer
├── core/
│   └── designsystem/      # Material 3 theme tokens, Typography, Shapes, Haze/Shimmer/AnimatedListItem primitives
└── benchmark/             # Macrobenchmark startup & frame-timing performance tests
```

- **State & UDF**: Feature `ViewModel`s expose immutable `StateFlow` UI states collected lifecycle-safely via `collectAsStateWithLifecycle()`.
- **Data Layer**: `Room` for library/playlists/downloads/history, `DataStore` for preferences & search history, `OkHttp` + `kotlinx.serialization` for InnerTube/Lyrics/SponsorBlock, and `WorkManager` (`HiltWorkerFactory`) for background downloads.

---

## Tech Stack

| Layer | Technology |
| --- | --- |
| Language | 100% Kotlin |
| UI | Jetpack Compose, Material 3, MotionLayout, Haze (`dev.chrisbanes.haze`), Glance |
| Audio | Jetpack Media3 (`ExoPlayer`, `MediaSession`, `MediaLibraryService`) |
| DI | Hilt (`@HiltAndroidApp`, `@HiltViewModel`, `@HiltWorker`) |
| Persistence | Room, Jetpack DataStore |
| Networking & Parsing | OkHttp, Kotlinx Serialization |
| Images & Color | Coil 3, AndroidX Palette |
| Background Work | WorkManager, Kotlin Coroutines & Flow |

---

## Getting Started

### Prerequisites
- **Android Studio** Ladybug or newer
- **JDK 17** or higher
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

---

## Related

- **Landing Page**: [sonora-landing](https://github.com/Kyawkk/sonora-landing) — Showcase website built with React, TypeScript, Vite, and Framer Motion featuring real emulator screenshots.

---

## License

```text
Copyright (C) 2026 Kyaw Zin Linn

Licensed under the Apache License, Version 2.0 (the "License");
you may not use this file except in compliance with the License.
You may obtain a copy of the License at

    http://www.apache.org/licenses/LICENSE-2.0
```
