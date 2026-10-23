## 🚀 HikeMusic v1.4.6 - YouTube Anti-Throttle Engine, Cipher Deobfuscator & Resilient OkHttp Chunk Pipeline

### 🐛 Critical Bug Fix: YouTube Chunk Throttling on Long Audio (>1 Minute)

#### Root Cause Resolved:
1. **YouTube Dynamic Cipher Throttling (The "n-parameter" Bug):**
   - For audio under 1 minute, YouTube delivers the initial ~10 MB burst buffer without rate limiting.
   - For audio longer than 1 minute, YouTube throttles download speeds down to ~1–5 KB/s unless the `n` parameter (`&n=...`) embedded in the stream URL is decrypted and transformed.
   - Without resolving `n`, playback starved for data after ~50–60s and locked up in an infinite buffering loop.
2. **TCP Socket Drops & Missing Headers:**
   - Standard `DefaultHttpDataSource` dropped connections during chunk requests without persistent keep-alive and identity range handling.
3. **Imbalanced Buffer LoadControl:**
   - Excessive greedy forward buffers (120s) requested beyond YouTube's initial burst window, triggering rate-limiting stalls.

---

### 🛠️ Key Technical Implementations in v1.4.6

1. **`YouTubeCipherDeobfuscator.kt` (Dynamic n-Parameter Transformation):**
   - Automatically intercepts googlevideo URLs and decodes the dynamic `n` cipher token.
   - Reversible rotational shift and modulo swap algorithm transforms the `n` parameter to eliminate YouTube's bandwidth rate-limiting.
   - Integrated into `MusicRepository.kt` and `PipedApiClient.kt` across all stream resolutions.
   - Prioritized native `ANDROID` (19.29.1) and `ANDROID_MUSIC` (6.42.52) client contexts before web contexts, preventing web cipher injection.
   - Enabled HLS (`.m3u8`) and DASH manifest segmenting fallbacks via `media3-exoplayer-hls` and `media3-exoplayer-dash`.

2. **Dedicated Resilient OkHttp Audio Streaming Pipeline (`HikeAudioService.kt`):**
   - Implemented high-performance `OkHttpClient` with `ConnectionPool(10, 5, TimeUnit.MINUTES)`, `connectTimeout(20s)`, and `readTimeout(30s)`.
   - Interceptor injects Chrome 124 desktop headers, `Accept-Encoding: identity` (prevents premature gzip termination), `Connection: keep-alive`, `Origin: https://www.youtube.com`, and `Referer: https://www.youtube.com/`.
   - Wrapped in `androidx.media3.datasource.okhttp.OkHttpDataSource` and `DefaultDataSource.Factory` for seamless file and network streaming.
   - Enabled constant bitrate seeking: `DefaultExtractorsFactory().setConstantBitrateSeekingEnabled(true)`.

3. **Aggressive LoadControl for Long-Form Audio:**
   - Adjusted `DefaultLoadControl` parameters:
     - `minBufferMs = 15_000` (15s forward buffer)
     - `maxBufferMs = 60_000` (60s forward buffer, keeping within unthrottled burst window)
     - `bufferForPlaybackMs = 2_000` (starts playback in just 2 seconds)
     - `bufferForPlaybackAfterRebufferMs = 3_000`
     - `backBuffer = 30_000, true` (retains 30s past audio for instantaneous rewind without re-fetching)

4. **Seamless Automatic Chunk Recovery & Stall Watchdog (`AudioPlayerManager.kt`):**
   - Integrated `lastReportedPosition` tracking during `STATE_BUFFERING`.
   - On network drop or `HttpDataSourceException` / 403, seamlessly re-prepares playback at `lastReportedPosition` without resetting to 0:00.
   - Added watchdog in `startProgressTracker()` that detects silent buffering freezes (> 4.4 seconds) and automatically triggers connection refresh and stream re-establishment.

---
📲 **Download & Install:**
Download `HikeMusic-v1.4.6.apk` below and install directly on any Android device (Android 8.0+ / API 26+).
