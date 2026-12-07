# Takamura v2.0 — Carbon Spatial Hi-Fi Offline Music Player

**Takamura v2.0** is an offline-first, audiophile-grade local music player built specifically for **Android 17 (API 37)** and tuned for locked **120Hz AMOLED** fluidity on **Redmi Note 14S** (MediaTek Helio G99-Ultra + Mali-G57 MC2).

---

## Highlights in `v2.0.0`

### 1. Late-2026 Carbon Spatial UI & Material 3 Expressive Motion
- **Dithered 3-Lobe Aurora Silk AGSL Shader (`AuroraSilkBackdrop`):** 10-bit band-free interleaved gradient noise dithering driven by 4 live OLED jewel tones extracted asynchronously from each song's cover art (`< 0.45ms/frame` at 120Hz on Mali-G57 MC2).
- **Continuous `0f..1f` Stacked-Deck Player Morph:** Unified spring-physics spatial sheet that scales & rounds the underlying library deck as Now Playing rises, with native **Android 17 Predictive Back** edge-gesture shrink preview.
- **Dual Interactive Now Playing Stage:**
  - **3D Coverflow Queue Deck (`HorizontalPager`):** Swipe directly through live upcoming/previous covers in your Media3 queue with 3D tilt and breathing play/pause elevation.
  - **120Hz Micro-Grooved Vinyl Turntable (`SpinningVinylDisc`):** Frame-accurate angular momentum spin-up, friction braking on pause, anisotropic groove reflections, and interactive DJ finger-scratching.
- **Material 3 Expressive Polygon Morphing (`PolygonMorphPlayButton`):** Uses `androidx.graphics.shapes` (`RoundedPolygon` + `Morph`) to spring-morph the hero Play/Pause control between an 8-point Scallop and a Circle.
- **Elastic Harmonic Wave Scrubber v2:** Dual-harmonic wave progress bar with floating glass timestamp preview pill and granular haptic ticks.
- **Frameless Spatial Editorial Lists:** Lossless (`FLAC` / `WAV` / `ALAC`) micro-badges, elastic **swipe-right to Play Next** & **swipe-left to Love**, tap-and-drag haptic A–Z scroller, and `SharedTransitionLayout` album cover expansion.

### 2. Zero-Glitch Architecture & Audio Engine
- **Frequency-Isolated Reactive State:** `libraryState` (`Dispatchers.Default`), `playbackState` (discrete transitions), and `progressState` (75ms leaf-only clock) — **0 parent screen recompositions** while music plays.
- **4-Stage Embedded + Thumbnail `ArtworkEngine`:** Synchronous 0ms RAM `LruCache` + WebP disk cache decoding via `ContentResolver.loadThumbnail`, `MediaMetadataRetriever.embeddedPicture`, MediaStore `albumart`, and folder `cover.jpg` sidecars.
- **Embedded + Sidecar Karaoke Synced Lyrics:** Automatically parses both `.lrc` sidecar files and embedded ID3 / FLAC Vorbis / M4A LRC timestamp tags with depth-graded spatial focus.
- **Media3 `1.11.1` Sound Studio & DSP:** Gapless `ExoPlayer` + `MediaLibraryService`, **Live Bezier Spline 5-Band Graphic Equalizer**, Sub-Bass Punch, Preamp Loudness Enhancer, Analog Vinyl Pitch-Shift vs Time-Stretch Speed, and 4-second analog fade-out Sleep Timer.

---

## Tech Stack
- **SDK & Toolchain:** `compileSdk = 37`, `targetSdk = 37`, `minSdk = 33`, Gradle `9.9.3`, AGP `9.5.3` (Built-in Kotlin `2.2.10`, JDK 21), KSP `2.2.10-2.0.2`.
- **Libraries:** Jetpack Compose BOM `2026.12.00` (Material 3 `1.5.0`, Animation `1.13.1`), `androidx.graphics:graphics-shapes:1.1.0`, Media3 `1.11.1`, Room `2.8.5`, DataStore `1.2.1`.
- **Packaging:** R8 minified & resource-shrunk, 16KB page-aligned (`zipalign -P 16 -f -v 4`), signed with APK Signature Scheme **v1 + v2 + v3**.
