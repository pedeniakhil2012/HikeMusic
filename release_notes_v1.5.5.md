# HikeMusic v1.5.5 - TiDB Serverless Integration, Animated Welcome Onboarding & User Profile System

**App Name:** HikeMusic  
**Version:** 1.5.5 (versionCode: 18)  
**Developer:** Pedeni Akhil ([@pedeniakhil](https://instagram.com/pedeniakhil), [@pslakhil](https://instagram.com/pslakhil))

---

## ⚡ Key Improvements & New Features

### 1. TiDB Serverless Cloud Database Integration
- **Live Distributed Cloud**:
  - Connected directly to live TiDB Serverless cluster (`gateway01.ap-southeast-1.prod.alicloud.tidbcloud.com:4000`) over TLS / SSL.
  - Initialized `hikemusic` database (MySQL 8.0 protocol / UTF8MB4).
- **Relational Distributed Schema**:
  - `users`: Core authentication, username, full name, email, phone number, password hash, avatar URL, timestamps, and indexes.
  - `playlists`: User-curated playlists with foreign key cascade deletion.
  - `playlist_tracks`: Junction table with composite indexes on `(playlist_id, video_id)`.
  - `user_favorites`: Liked tracks library with `(user_id, video_id)` uniqueness.
  - `user_listening_history`: Analytics play counters and last-played timestamps.
  - `user_search_history`: Search query history with single and bulk clear deletion support.
- **Android Direct TLS MySQL Driver**:
  - Integrated `org.mariadb.jdbc:mariadb-java-client:3.3.3` with TLS / SSL enabled.
  - Built [`TiDBConfig.kt`](file:///D:/HikeMusic/app/src/main/java/com/hikemusic/app/data/tidb/TiDBConfig.kt), [`TiDBModels.kt`](file:///D:/HikeMusic/app/src/main/java/com/hikemusic/app/data/tidb/TiDBModels.kt), and [`TiDBManager.kt`](file:///D:/HikeMusic/app/src/main/java/com/hikemusic/app/data/tidb/TiDBManager.kt).
  - Wired into [`CloudSyncClient.kt`](file:///D:/HikeMusic/app/src/main/java/com/hikemusic/app/data/sync/CloudSyncClient.kt) with in-memory caching and offline fallback.

### 2. Animated Welcome Onboarding (`OnboardingScreen.kt`)
- **Apple Light-Mode Liquid Glass Aesthetics**:
  - Horizontal carousel with animated spring page transitions and dynamic indicator pill expansion (`8.dp` ➔ `24.dp`).
  - Feature highlights: Liquid Audio Streaming (Opus/AAC), 3D Spatial Virtualizer (Hardware DSP), TiDB Cloud Sync (Distributed SQL), and Apple Liquid Glass design.
  - Responsive onboarding flow with "Get Started", "Continue as Guest", and "Sign In" shortcuts.
  - Controlled by `OnboardingPreferences` on initial launch with replay capability from Settings and Profile.

### 3. User Profile & Cloud Hub (`UserProfileBottomSheet.kt`)
- **Live TiDB Connection Dashboard**:
  - Real-time connection status pill ("TiDB Serverless Connected • MySQL 8.0 • ap-southeast-1").
  - "Sync Now" button triggering instant two-way synchronization between Room DB and TiDB.
- **Profile Presentation & In-App Editing**:
  - Avatar, Full Name, Username, Email, and Phone Number display.
  - Dedicated "Edit Profile" dialog updating TiDB `users` table directly.
- **Cloud Library Analytics**:
  - Live counts for Liked Songs (`user_favorites`), Playlists (`playlists`), and Songs Played (`user_listening_history`).
- **Flexible Authentication**:
  - Connect with Google Account.
  - Native Hike Account Registration (Full Name, Username, Email, Phone, Password).
  - Native Hike Account Sign In.
  - Session logout and seamless return to Guest Mode.

### 4. About & Update Hub Integration
- Added TiDB Serverless distributed SQL to the architecture specifications.
- Added one-click "Welcome Tour & Feature Guide" action in the About section.
- Integrated with the In-App GitHub Update Checker.

---

## 📦 APK Artifacts
- **HikeMusic-v1.5.5.apk** (Standalone release build)
- **HikeMusic.apk** (Direct release copy)
