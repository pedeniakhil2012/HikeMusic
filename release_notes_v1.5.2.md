# HikeMusic v1.5.2 - Audio Playback Repair, Pure White Liquid Glass, Reactive Download Vault & Bulletproof Playlist Parser

**App Name:** HikeMusic  
**Version:** 1.5.2 (versionCode: 15)  
**Developer:** Pedeni Akhil ([@pedeniakhil](https://instagram.com/pedeniakhil), [@pslakhil](https://instagram.com/pslakhil))

---

## 🚀 Key Improvements & Fixes

### 1. Critical Playback Repair (0:00 Freeze & Silence Eliminated)
- **Primary `ANDROID_VR` Client Context**: Integrated `ANDROID_VR` (`1.60.19`) into `PipedApiClient.kt` as the primary InnerTube resolver. Returns status `OK` with direct, unthrottled streaming URLs bypassing Google login gates and bot checks.
- **Opus itag 251 & AAC itag 140 Prioritization**: Priority-scores chunked WebM Opus (`itag 251`) and MP4 AAC (`itag 140`) formats for highest-fidelity direct audio.
- **Realistic Mobile Chrome HTTP Headers**:
  - `User-Agent`: `Mozilla/5.0 (Linux; Android 14; Pixel 8 Build/UQ1A.240205.004) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/128.0.0.0 Mobile Safari/537.36`
  - `Origin`: `https://music.youtube.com`
  - `Referer`: `https://music.youtube.com/`
  - `Accept`: `*/*`
- **Immediate Play Trigger**: Explicitly triggers `exoPlayer.playWhenReady = true` right after `exoPlayer.prepare()` across all playback initiation paths.
- **Logcat Diagnostics**: Added full state transition logging across `STATE_IDLE`, `STATE_BUFFERING`, `STATE_READY`, and `STATE_ENDED`, with detailed root-cause logging in `onPlayerError`.

### 2. Google Login & Profile Claims Extraction
- Configured `server_client_id` (`812839958797-h7km5ikq276g4o00a187q2i224c3n930.apps.googleusercontent.com`) in `strings.xml` and wired dynamically into `GoogleAuthManager.kt`.
- Directly extracts real Google user claims (`displayName`, `givenName`, `profilePictureUri`, `id`) from `GoogleIdTokenCredential`.
- Retains authenticated YouTube Music cookie extraction via `https://music.youtube.com/youtubei/v1/account/account_menu` with `SAPISIDHASH`.

### 3. Apple-Style Pure White Liquid Glass UI Polish
- **Base Canvas**: Pure ceramic / soft snow white (`#F8FAFC` to `#FFFFFF`).
- **Glass Surfaces**: Translucent white containers (`Color.White.copy(alpha = 0.70f)`) with crisp frosted borders (`1.dp` solid `Color.White.copy(alpha = 0.90f)`).
- **Typography**: Deep charcoal/black (`#0F172A`) for titles and soft slate (`#475569`) for artist/metadata labels.
- **Interactive Controls**: Tactile spring-physics scrubber and equalizer sliders with high-contrast translucent blue tracks (`Color(0x26007AFF)`) and `AppleDynamicBlue` progress.

### 4. Download Vault Fix (Songs Missing from List)
- **Room `insertDownload` Integration**: `TrackDownloadManager.kt` commits completed downloads to `downloadDao.insertDownload(entity)`.
- **Reactive Multi-Table Room Flow**: `MusicRepository.getDownloadedTracksFlow()` reacts instantly to Room's `downloadDao.getAllDownloads()` and `trackDao.getDownloadedTracks()`, ensuring new downloads appear in real time without restarting the app.
- **Strict File Existence Validation**: Every download is verified with `File(localFilePath).exists()` inside `context.getExternalFilesDir(Environment.DIRECTORY_MUSIC)/HikeDownloads/`.

### 5. Universal Playlist Link Parser
- `PlaylistParser.kt` decodes URL-encoded share strings (`%3D`), strips `VL` prefixes, resolves standard YouTube URLs, YouTube Music URLs, shortlinks, tracking tokens (`?si=...`), and direct ID formats (`PL...`, `OLAK5uy_...`, `RDCLAK5uy_...`, `RD...`, `UU...`).

---

## 📦 APK Artifacts
- **HikeMusic-v1.5.2.apk** (Debug standalone APK)
- **HikeMusic.apk** (Direct release copy)
