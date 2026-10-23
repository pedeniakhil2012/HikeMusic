## 🎧 HikeMusic v1.4.1 - Zero-Mock Production Repair, Real YouTube Account Menu Auth, Playback Mismatch Fix & Universal Playlist Parser

### ✨ Key Upgrades & Architectural Fixes

1. **Zero-Mock Production Repair & Clean Account Architecture:**
   - Completely eliminated all mock URLs, hardcoded Unsplash fallback avatars, and fake login simulations across the codebase.
   - Removed fake manual text-entry fields ("Profile Picture (URL)" and "Display Name") from `AccountProfileBottomSheet`.
   - Dynamic profile header displays real user avatars from Google / YouTube with automatic Coil disk & memory cache invalidation on logout.

2. **Real YouTube Account Authentication (InnerTune / RiMusic Standard):**
   - Full-screen `YouTubeWebLoginSheet` opens `https://accounts.google.com/ServiceLogin?service=youtube`.
   - Intercepts authentic session cookies (`SAPISID`, `__Secure-3PAPISID`, `LOGIN_INFO`, `SSID`) using Android `CookieManager`.
   - Generates authentic `SAPISIDHASH` headers (`SAPISIDHASH {timestamp}_{sha1}`) and queries InnerTube `https://music.youtube.com/youtubei/v1/account/account_menu` (with fallback to `www.youtube.com`).
   - Automatically extracts real Google Display Name, channel handle, and high-res account profile avatar (`https://yt3.ggpht.com/...`).
   - Persists session into `UserSessionManager` and `AuthRepository`.

3. **Song Playback Mismatch & Overlap Fix:**
   - Added immediate `player.stop()` and `player.clearMediaItems()` before preparing and playing any new track in `AudioPlayerManager.kt`.
   - Completely resolved race conditions where previous tracks would bleed or play over new track selections.
   - Streams are resolved strictly using immutable YouTube `videoId` (`track.id`) with dynamic stream URL querying.
   - Added explicit verification logging: `Log.d("PlaybackCheck", "Requested ID: $videoId | Now Playing: ${playableTrack.title}")`.

4. **Universal YouTube Playlist Import URL Parser:**
   - Universal `YouTubeUrlParser` extracting playlist IDs with comprehensive regex matching `[?&]list=([a-zA-Z0-9_-]+)` and clean ID prefixes (`PL`, `OLAK5uy_`, `RDCLAK5uy_`).
   - Handles `music.youtube.com`, `youtube.com`, `youtu.be`, and direct IDs seamlessly.
   - Unit-tested with 100% test pass rate in `YouTubeUrlParserTest.kt`.

5. **Design System & Vector Iconography:**
   - 100% vector-based Material Symbols / Material Icons Rounded across all screens and sheets with 0 unicode emojis.
   - Frosted Glassmorphism with deep canvas `#0A0A0C`, translucent card blur, and subtle cyan glows.
   - Developer Credits for Pedeni Akhil (@pedeniakhil, @pslakhil) with direct Instagram deep-linking.

---
📲 **Download & Install:**
Download `HikeMusic-v1.4.1.apk` below and install directly on any Android device (Android 8.0+ / API 26+).
