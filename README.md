# Takamura

An offline Android local music player engineered for **Android 16 (Redmi Note 14S · MediaTek Helio G99-Ultra · Mali-G57 MC2 · 120Hz AMOLED)**.

## Highlights
- **120Hz GPU-Budgeted Liquid Glass + Material 3 Expressive UI:**
  - Lightweight 2-octave AGSL `RuntimeShader` Fluid Chromatic Mesh dynamically driven by active album-art colors (`Palette` on `Dispatchers.Default` with LRU cache) instead of heavy full-screen live Gaussian blurs.
  - **Animated Wavy Seekbar** (`Canvas` + `drawWithCache`) that flows during playback and flattens smoothly when paused or scrubbing rapidly.
  - **Shape-Morphing Play/Pause** (Squircle <-> Circle spring bounce), swipeable album art with rotational tilt, drag-to-expand Floating Mini-Player, and live animated spectrum bars.
  - **Pure AMOLED Black** (`#000000`) & Deep Obsidian Glass themes.
- **Media3 Audio Engine & DSP:**
  - `MediaLibraryService` + `ExoPlayer` with gapless playback, hardware audio offload toggle, rich Android 16 media notifications, and `AudioFocus` / becoming-noisy handling.
  - Built-in **5-Band Equalizer + 6 Presets + Bass Boost**, Playback Speed (`0.75x–2.0x`), and **Sleep Timer** (`15m/30m/45m/60m/End of Track`).
- **Offline Library & Synced Lyrics:**
  - Fast `MediaStore` scanner with live `ContentObserver` auto-refresh, Songs (A–Z fast jump + sort chips + instant search), Albums, Artists, Folders, and Room-backed Favorites, Play History, and Custom Playlists.
  - Automatic `.lrc` sidecar synced lyrics viewer with auto-scroll focus and tap-to-seek.
