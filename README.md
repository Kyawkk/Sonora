# Sonora 🎵

Sonora is a modern, high-performance music streaming application for Android built with **Jetpack Compose**, **Material 3**, and **Jetpack Media3**.

Designed with clean architecture and modern Android development best practices, Sonora offers seamless music discovery, live radio streaming, synchronized lyrics, custom equalizer controls, and offline playback.

---

## ✨ Features

- **Streaming & Discovery**: Search and stream tracks, artists, albums, playlists, and live radio stations powered by YouTube Music integration.
- **Immersive Player**: Full-screen player with dynamic album art color themes, interactive queue management, playback speed controls, and a sleep timer.
- **Synchronized Lyrics**: Live scrolling LRC lyrics display with single-tap line seeking and lyric card sharing.
- **Local & Offline Playback**: Automatic offline caching for liked songs and local audio scanning with Room database persistence.
- **Built-in Audio Equalizer**: Multi-band equalizer with custom presets, volume normalization, and crossfade settings.
- **Spotify Library Import**: Easily import saved playlists from Spotify CSV exports.
- **Fluid UI & Frosted Glass**: Edge-to-edge layout, shared element transitions, responsive multi-pane support, predictive back gestures, and glassmorphism blur overlays.

---

## 🛠️ Tech Stack & Architecture

- **Language**: 100% Kotlin
- **UI Framework**: [Jetpack Compose](https://developer.android.com/jetpack/compose) with Material 3 design tokens
- **Audio Engine**: [Jetpack Media3 (ExoPlayer)](https://developer.android.com/guide/topics/media/media3) & MediaSession
- **Dependency Injection**: [Hilt](https://dagger.dev/hilt/)
- **Database & Storage**: [Room](https://developer.android.com/training/data-storage/room) & [Jetpack DataStore](https://developer.android.com/topic/libraries/architecture/datastore)
- **Image Loading**: [Coil 3](https://coil-kt.github.io/coil/)
- **Blur & Glass Effects**: [Haze](https://github.com/chrisbanes/haze)
- **Background Tasks**: [WorkManager](https://developer.android.com/topic/libraries/architecture/workmanager)
- **Async & Reactive**: Kotlin Coroutines & `StateFlow`
- **Modularization**:
  - `:app`: Application entry point, UI screens, ViewModels, and navigation logic.
  - `:playback`: Audio engine, Media3 service, playback controller, and equalizer.
  - `:core:designsystem`: Material 3 components, theme tokens, and custom UI primitives.

---

## 🚀 Getting Started

### Prerequisites
- Android Studio Ladybug or newer
- JDK 17 or higher
- Android SDK 35+ (Minimum supported SDK 24 / Android 7.0)

### Building from Source

1. **Clone the repository**:
   ```bash
   git clone https://github.com/Kyawkk/Sonora.git
   cd Sonora
   ```

2. **Open in Android Studio** and sync Gradle project files.

3. **Build and run**:
   ```bash
   ./gradlew assembleDebug
   ```

---

## 📄 License

```text
Copyright (C) 2026 Kyaw Zin Linn

Licensed under the Apache License, Version 2.0 (the "License");
you may not use this file except in compliance with the License.
You may obtain a copy of the License at

    http://www.apache.org/licenses/LICENSE-2.0
```
