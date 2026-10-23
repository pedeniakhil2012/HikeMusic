## 🎧 HikeMusic v1.4.4 - YouTube 403 Anti-Throttle Engine, Bottom Navigation Settings Tab & Developer Profile Integration

### ✨ Key Fixes & Enhancements

1. **YouTube 40-50s Playback Stall & 403 Forbidden Elimination:**
   - **Desktop Chrome & Web-Remix Header Alignment:** Configured ExoPlayer's `DefaultHttpDataSource.Factory` with desktop Chrome User-Agent (`Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Safari/537.36`), `Origin: https://www.youtube.com`, `Referer: https://www.youtube.com/`, `Sec-Fetch-Mode: navigate`, and `Accept: */*`.
   - **Extended Buffer LoadControl:** Expanded `DefaultLoadControl` to `minBufferMs = 30_000`, `maxBufferMs = 120_000`, and `backBufferMs = 30_000` to prevent premature buffer underruns during chunk fetching.
   - **Automatic 403 Recovery & Stream Refresh:** In `AudioPlayerManager.PlayerEventListener`, intercepted `HttpDataSource.InvalidResponseCodeException` (HTTP 403) and IO bad status codes, triggering real-time stream re-resolution with `forceRefresh = true` to acquire fresh unthrottled streaming tokens and automatically resume playback at the exact elapsed position.
   - **Multi-Client InnerTube Audio Extraction:** Enhanced `PipedApiClient` to leverage `WEB_REMIX` (`1.20240401.01.00`) alongside `ANDROID`, matching request origins and tokens seamlessly.

2. **Render Missing Settings Tab in Floating Island Bottom Navigation:**
   - Exposed `Screen.Settings` directly inside `FloatingIslandBottomNavigation` in `MainActivity.kt` (`items = listOf(Screen.Home, Screen.Create, Screen.Library, Screen.Settings)`).
   - Designed with active glowing pill indicator, smooth transitions, and high-quality Material vector icon (`Icons.Rounded.Settings`).

3. **Developer Profile & Social Links in Settings and Account Sheet:**
   - Extracted and integrated `DeveloperCreditsSection` into both `SettingsScreen.kt` and `AccountProfileBottomSheet.kt`.
   - Displays "Created by Pedeni Akhil" with heart indicator and support subtitle.
   - High-quality frosted glass cards for `@pedeniakhil` ("Personal & Developer Updates") and `@pslakhil` ("Creative & Official Support") with instant Instagram app deep-linking and browser fallback.

---
📲 **Download & Install:**
Download `HikeMusic-v1.4.4.apk` below and install directly on any Android device (Android 8.0+ / API 26+).
