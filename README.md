# 🎧 HikeMusic (Android & Windows Desktop)

> **Official Website & Direct Downloads:** [https://hikkemusic.dpdns.org](https://hikkemusic.dpdns.org)  
> **GitHub Repository:** [https://github.com/pedeniakhil2012/HikeMusic](https://github.com/pedeniakhil2012/HikeMusic)

**HikeMusic** is a high-performance, open-source Android & Windows Desktop music streaming and offline player app with an integrated real-time **3D Spatial Audio & Dolby-style soundstage virtualizer**.

Search, stream, and download tracks for free directly on the Android device with **zero laptop or external server dependencies**.

---

## ✨ Key Highlights

- **100% Kotlin & Jetpack Compose:** Declarative UI built with Clean Architecture, MVVM/MVI, and Unidirectional Data Flow (UDF).
- **Integrated Real-time 3D Spatial Audio Virtualizer:**
  - Emulates multi-channel Dolby Atmos soundstage widening over any headphones.
  - Native Android `AudioEffect` pipeline: `Virtualizer` (headphone binaural stage widening), `EnvironmentalReverb` / `PresetReverb` (acoustic room/hall space emulation), and `BassBoost` (sub-bass punch).
  - One-tap toggle button `[ 3D SPATIAL ]` / `[ ATMOS FX ]` with haptic feedback and dynamic soundstage expansion animations.
  - Switchable presets: *Dolby-style Spatial*, *Wide Soundstage*, *Concert Hall 3D*, and *Intimate Studio*.
- **YouTube Music Extractor & Stream Selection:**
  - Multi-instance Piped API backend with automatic failover.
  - High-bitrate audio stream extraction: OPUS ~160kbps / AAC 256kbps.
  - Real-time search query suggestions.
  - Curated spatial audio demonstration catalog for instant out-of-the-box playback.
- **Offline Vault & Strict Manual Downloads:**
  - Strict manual downloads: audio is only downloaded when explicitly requested.
  - Multi-threaded OkHttp downloader with `Range` header resume support.
  - Scoped storage directory for offline tracks.
  - Zero-network/airplane mode playback directly from local storage.
  - Storage cleaner displaying megabytes consumed with single-tap cache purge.
- **Background Playback & Lock Screen:**
  - Android Jetpack Media3 (`MediaSessionService` & `ExoPlayer`).
  - Lock screen and notification media controls with dynamic artwork.
  - Persistent queue and playback position saved across app restarts.
- **Two Sleek Switchable Themes:**
  - **OLED True Black Theme:** Pure `#000000` pitch background, vibrant dynamic accent colors extracted from album art via Android Palette API, high contrast, battery-efficient.
  - **Frosted Glassmorphism Theme:** Translucent blurry panels (`backdrop-filter: blur`), subtle border highlights (`rgba(255, 255, 255, 0.08)`), glowing radial gradients behind album artwork.

---

## 🏗️ Architecture & Package Layout

```
com.hikemusic.app/
├── HikeMusicApplication.kt          # Application initialization & persistent state restoration
├── MainActivity.kt                  # Root Activity, Scaffold, NavHost & player transitions
│
├── audio/
│   ├── HikeAudioService.kt          # Media3 MediaSessionService with foreground playback
│   ├── SpatialAudioEngine.kt        # Virtualizer, Reverb, & BassBoost audio effect pipeline
│   └── AudioPlayerManager.kt        # MediaController manager, StateFlow reactive streams
│
├── data/
│   ├── api/
│   │   ├── PipedApiClient.kt        # Failover Piped API client for search, streams, & suggestions
│   │   └── CuratedCatalog.kt        # Curated Dolby 3D demos & trending tracks catalog
│   ├── local/
│   │   ├── HikeMusicDatabase.kt     # Room database
│   │   ├── dao/                     # TrackDao, PlaylistDao, DownloadDao, PlaybackStateDao
│   │   └── entities/                # TrackEntity, PlaylistEntity, DownloadEntity, PlaybackStateEntity
│   └── repository/
│       └── MusicRepository.kt       # Repository bridging remote API, Room DB, & offline audio
│
├── download/
│   └── TrackDownloadManager.kt      # Resumable OkHttp background downloader & vault manager
│
├── model/
│   ├── Track.kt                     # Audio track domain model
│   ├── Playlist.kt                  # Playlist model
│   ├── SpatialAudioSettings.kt      # Presets, soundstage width, bass boost
│   ├── DownloadItem.kt              # Download states & byte progress
│   └── ThemeMode.kt                 # OLED True Black & Frosted Glassmorphism modes
│
└── ui/
    ├── components/
    │   ├── GlassmorphicCard.kt      # Frosted glassmorphism card
    │   ├── SpatialAudioBadge.kt     # Glowing [ 3D SPATIAL ] / [ ATMOS FX ] button
    │   ├── SpatialAudioVisualizer.kt # Real-time soundstage expansion canvas visualizer
    │   ├── SpatialSettingsSheet.kt  # Soundstage width, reverb, and bass punch bottom sheet
    │   ├── DownloadStateButton.kt   # Animated download button (Idle -> Spinner -> Checkmark)
    │   ├── TrackListItem.kt         # Track item with audio format badges
    │   └── MiniPlayerBar.kt         # Persistent floating mini player
    ├── navigation/
    │   └── Screen.kt                # Explore, Vault, Settings routes
    ├── screens/
    │   ├── home/HomeScreen.kt       # Search with live suggestions, 3D hero banner, carousels
    │   ├── player/NowPlayingScreen.kt # Fullscreen player with glowing dynamic radial halo
    │   ├── vault/VaultScreen.kt     # Offline vault grouped by Songs/Artists/Playlists & storage cleaner
    │   └── settings/SettingsScreen.kt # Theme picker, bitrate selector, default presets
    └── theme/
        ├── Color.kt                 # OLED black, neon cyan, Dolby purple tokens
        ├── PaletteExtractor.kt      # AndroidX Palette color extraction for artwork
        ├── Theme.kt                 # Theme wrapper supporting OLED and Glassmorphism
        └── Type.kt                  # Typography scale
```

---

## 🛠️ Build & Run

### Prerequisites
- JDK 17 (e.g. Microsoft OpenJDK 17 or Eclipse Adoptium)
- Android SDK (API 34)

### Building Debug APK
```powershell
# Build debug APK
.\gradlew.bat assembleDebug

# Output APK location:
# app/build/outputs/apk/debug/app-debug.apk
```

### Installing on Device / Emulator
```powershell
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

---

## 📜 License
Licensed under the Apache License, Version 2.0.
