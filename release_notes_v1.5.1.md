# HikeMusic v1.5.1 - YouTube Playlist Import, Android Hardware Equalizer & Audio Pipeline Components

**App Name:** HikeMusic  
**Version:** 1.5.1 (versionCode: 14)  
**Developer:** Pedeni Akhil ([@pedeniakhil](https://instagram.com/pedeniakhil), [@pslakhil](https://instagram.com/pslakhil))

---

## 🚀 Key Highlights & New Components

### 1. Universal YouTube & YouTube Music Playlist Importer
- **`PlaylistParser.kt`**: High-res universal regex parser extracting playlist identifiers from:
  - YouTube Music URLs: `https://music.youtube.com/playlist?list=...`
  - Standard YouTube URLs: `https://www.youtube.com/playlist?list=...`
  - Watch URLs with query parameters: `https://www.youtube.com/watch?v=...&list=...`
  - Shortlinks: `https://youtu.be/...`
  - URLs with tracking tokens: `?si=...`, `&theme=...`
  - Raw identifiers: `PL...`, `OLAK5uy_...` (albums), `RDCLAK5uy_...` (mixes).
- **`PlaylistImportRepository.kt`**: Resilient background importer using direct YouTube InnerTube browse extraction with multi-instance Piped fallback, persisting full playlists into Room (`PlaylistEntity` and `TrackEntity`) without main-thread stalls.
- **UI Quick-Action Integration**: Added direct "Import YouTube Playlist" icon button directly in the Vault/Playlists header alongside "Add Playlist", with tab-switchable import/create in `CreatePlaylistBottomSheet.kt`.

### 2. Android Hardware Equalizer & Audio DSP Pipeline
- **`HikeAudioEffectManager.kt`**: Direct binding of Android's native `android.media.audiofx.Equalizer`, `BassBoost`, and `Virtualizer` to ExoPlayer's native `audioSessionId`.
- **Dynamic Audio Session Binding**: Listens to ExoPlayer session updates (`onAudioSessionIdChanged` and `STATE_READY`) inside `HikeAudioService.kt` to ensure zero crash / `IllegalStateException` on uninitialized audio devices.
- **Hardware DSP Features**:
  - Real 5-band frequency tuning (`60Hz`, `230Hz`, `910Hz`, `3.6kHz`, `14kHz`) reading dynamic dB hardware limits (-15dB to +15dB).
  - Sub-Bass Punch slider (0–100%) mapped to native `BassBoost`.
  - 3D Spatial Audio Width slider (0–100%) mapped to native `Virtualizer`.
  - Acoustic DSP Presets: **Flat**, **Bass Boost**, **Vocal Enhance**, **Rock**, and **Electronic**.
- **Interactive Equalizer Bottom Sheet (`EqualizerSheet.kt`)**: Apple Light-Mode Liquid Glass modal accessible directly from Now Playing screen (3-dots options menu) and Settings screen ("Settings & Audio Lab").

### 3. Verification & Automated Unit Testing
- **`PlaylistAndEqualizerAuditTest.kt`**: Production audit test suite covering:
  - Regex URL validation across YouTube Music, standard YouTube, tracking URLs, and raw IDs.
  - Rejection of invalid inputs and non-playlist URLs.
  - DSP preset verification, frequency limits, bass/virtualizer value clamping, and thread-safe state flows.
  - End-to-end Gradle test execution: **BUILD SUCCESSFUL**.

---

## 📦 APK Artifacts
- **HikeMusic-v1.5.1.apk** (Debug standalone APK)
- **HikeMusic.apk** (Direct release copy)
