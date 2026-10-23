## 🌿 HikeMusic v1.4.5 - Emerald Liquid Glass Redesign, Interactive Search Glow & Batch Download Vault

### ✨ Highlights & Key Features

1. **Emerald-Tinted Liquid Glass System (Direct Design Reference Alignment):**
   - **Deep Obsidian & Emerald Canvas:** Deep obsidian base with soft forest and emerald radial ambient gradients (`#060B08` to `#0A140F`), translucent dark-slate containers (`Color(0x2E14211A)`), and crisp 1dp frosted glass borders (`Color(0x26FFFFFF)`).
   - **Screen 1 (Home Screen):**
     - Greeting typography ("Hello Maya!" / dynamic logged-in Google username).
     - Top-right circular glass action button (`Icons.Rounded.Notifications`) launching account and notification preferences.
     - "New Album" carousel featuring 28dp corner radius hero cards ("New Release", title, artist credits) with direct transition into full album view.
     - "Popular Song" horizontal row with 20dp squircle thumbnails and direct play triggers.
   - **Screen 2 (Now Playing Screen):**
     - Sub-header: "Playing from [Source]" with circular back button and options menu.
     - Centered full-bleed rounded artwork card (28dp corner radius) with breathing animation during playback.
     - Clean bold typography with artist name and loop/queue circular action badge on right.
     - Tactile pill scrubber bar with white capsule drag indicator and elapsed/remaining duration labels.
     - 5-button control cluster: Shuffle, Previous, large 72dp circular Play/Pause button with outer glow ring, Next, Repeat.
   - **Screen 3 (Album / Playlist Detail Screen):**
     - Immersive hero banner with album art and smooth downward gradient fade into emerald canvas.
     - Centered title, artist name, and 3-button control row: circular Shuffle, primary white pill `▶ Play` button, and circular Add `+` button.
     - Bio / description section with expandable "Read More" toggle.
     - Dark translucent glass sheet tracklist container with track numbering ("1", "2", "3") and trailing options menu.
   - **Ultra-Wide Docked Navigation:**
     - 36dp corner radius floating pill dock with translucent emerald backdrop (`Color(0xD9121E18)`).
     - 5 clean vector navigation icons: `Home`, `Browse`, `Favorites`, `Profile`, and `Search`.
     - Active item expands with emerald glow pill highlight (`Color(0x332DD4BF)`).

2. **Interactive Search Focus & Animated Glow Bezel:**
   - Implemented `GlassSearchBar.kt` featuring smooth animated transition from subtle white frosted stroke (`Color(0x1FFFFFFF)`) to glowing electric blue (`Color(0xFF007AFF)`) on touch/focus.
   - Dynamically animates border width from 1dp to 2dp, tints search vector icon, and illuminates the cursor brush with `GlowingSearchBlue`.
   - Connected bottom dock `Search` tab directly to auto-focus `GlassSearchBar`.

3. **Batch Download Deletion in Downloaded Vault:**
   - Multi-select capability in `VaultScreen.kt` for local offline storage management:
     - "Select" mode toggle entering batch management.
     - "Select All" / "Deselect All" quick toggle.
     - Dynamic selected counter ("N Selected").
     - Red "Delete (N)" action pill with `Icons.Rounded.DeleteOutline`.
     - Material3 confirmation dialog ("Delete N Download(s)?") with cancel safety and asynchronous scoped storage purging.
     - Real-time offline storage calculation ("X Tracks • Y MB").

4. **Preserved Developer Attribution:**
   - "Created by Pedeni Akhil" with clickable Instagram handles `@pedeniakhil` and `@pslakhil` in Settings and Account modal.

---
📲 **Download & Install:**
Download `HikeMusic-v1.4.5.apk` below and install directly on any Android device (Android 8.0+ / API 26+).
