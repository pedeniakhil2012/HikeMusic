## 🎧 HikeMusic v1.4.2 - Native InnerTube Streaming, Playback Desynchronization Elimination & Liquid Glass Visual Redesign

### ✨ Core Breakthroughs & Architectural Upgrades

1. **Instant YouTube InnerTube Audio Streaming (< 1.5s):**
   - Implemented native `extractInnerTubeAudioStream` directly calling `https://www.youtube.com/youtubei/v1/player` with client `ANDROID` (`20.10.38`).
   - Completely replaced slow proxy iterations (10 Piped instances) that were causing up to 60+ seconds of buffering delays.
   - Extracts unencrypted high-bitrate Opus (~136 kbps) and AAC (~130 kbps) direct streams from Google Video CDNs.

2. **Complete Elimination of Track Desynchronization & Fallback Mismatches:**
   - **Deleted all fake fallback audio streams** (`riceracer_soundtrack.mp3`, `Epoq-Lepidoptera.ogg`, etc.). The app will never play an unrelated song.
   - Prevented expiring remote googlevideo URLs from being written into SQLite Room DB.
   - Added user track-switch race condition protection in `AudioPlayerManager.kt`: any async resolution belonging to an older track request is discarded if the user taps a new track.
   - Explicit verification logging: `Log.d("PlaybackSync", "Requested ID: ${track.id} | MediaItem ID: ${mediaItem.mediaId} | Playing: ${playableTrack.title}")`.

3. **True Frosted "Liquid Glass" Visual Redesign:**
   - Replaced flat opaque black container styling with layered translucent frosted glass (`LiquidSurfaceDark = Color(0x1AFFFFFF)`) and crisp outer edge reflection strokes (`LiquidBorderCrisp = Color(0x2EFFFFFF)`).
   - **Now Playing Screen:**
     - Tactile vertical pill scrubber thumb indicator at the exact playhead position matching iOS / RiMusic reference.
     - Bold track title, rounded artist badge pill, squircle lyrics button.
     - Light squircle central Play/Pause button (`#D2D6E4`).
     - Real audio quality badge (`24-BIT / 192k`, `24-BIT / 96k`, etc.).
   - **Playlists / Library Screen:**
     - Header matching reference: `Playlist` (`30.sp` bold) with track counts, `+` button and `Sort` button.
     - Stacked frosted glass cards with rounded thumbnails, pin indicators, track count & dates, direct circular play button, and more menu.
   - **Playlist Detail Screen:**
     - Immersive hero header with cover image gradient fade.
     - Circular shuffle button and light pill Play button.
     - Filter bar: "Custom order ^", track count, and privacy lock.
   - **Floating Bottom Island Dock:**
     - Sleek frosted glass capsule dock floating over content.
     - Selected tab highlighted as an accented capsule pill (`[=] Playlists`).
   - **Settings Screen & Streaming Quality Sheet:**
     - Experimental section: "Liquid Glass" toggle, "Lyrics Animation", and "Equalizer".
     - Audiophile resolution cards matching reference specifications.

---
📲 **Download & Install:**
Download `HikeMusic-v1.4.2.apk` below and install directly on any Android device (Android 8.0+ / API 26+).
