# Takamura (高村) · v5.0.0 "HIBIKI · 響"

Native offline Hi-Fi local music player for Android 13–17 (built specifically for 120Hz OLED displays such as Redmi Note 14S running Android 17 / API 37.2), completely redesigned from the ground up with Japanese architectural minimalism (*Ma* / *Sumi* / *Washi* / *Shoji*) and GPU-accelerated AGSL & Compose animations.

---

## Architecture & Spatial Redesign (v5.0 "HIBIKI")

Takamura v5.0 replaces the traditional 4-tab bottom bar with a floating liquid-glass spatial layout:

- **Top Floating Chrome (`HibikiTopBar`)**:
  - **Animated Shoji Menu Button**: Morphs smoothly between 3 architectural bars and a cross (`≡ ↔ ×`).
  - **Liquid-Glass 3-Space Pill Switcher**: Sliding active lens with Prismal AGSL specular rim transitioning between **Stage (`舞台`)**, **Crate (`盤面`)**, and **Index (`目録`)**.
  - **Morph-to-Search**: Expands the top bar inline into an instant live filter bar.
- **Japanese Shoji Slide-Out Drawer (`ShojiNavigationDrawer`)**:
  - Staggered spring navigation rows, direct Sound Studio EQ access, live Library Telemetry (`RollingDigitText` counters), instant 7-way Japanese Colorway orb switcher, and one-tap library rescan.
- **Floating Now Playing Island (`HibikiFloatingIsland`)**:
  - Detached bottom liquid-glass capsule with concentric corner radii (`26dp` outer / `18dp` inner), Prismal AGSL specular glass rim & fingertip touch-origin ripple, spinning mini vinyl disc, circular progress arc around Play/Pause, horizontal flick-to-skip, and continuous vertical drag-up expansion.

---

## Spaces & Features

1. **Stage (`舞台`) — Main Page (`HomeScreen.kt`)**:
   - **3D Perspective Spotlight Carousel**: Interactive `HorizontalPager` cover deck with real `rotationY`, `cameraDistance`, depth scale, and AGSL touch light-ripples.
   - **Japanese *Tatami* Asymmetric Bento Grid**: Tall *"Tonight's Flow · 今夜の響"* tile with live embedded 32-bar animated soundwave + stacked *"Lossless Vault · 無損失"* and *"Loved Cuts · 喜愛"* tiles with rolling counters.
   - **Smart Mix Capsules**, **Recently Spun Tape Strip**, and **Dual-Swipe Track Feed**.
2. **Crate (`盤面`) — Visual Collections (`AlbumsScreen.kt`)**:
   - Unified sliding sub-pill for **Albums**, **Artists**, and **Playlists**.
   - **Shared-Element Album Fly-Out** into a **Parallax Collapsing Hero Album Detail**.
   - **3-Column Artist Portrait Wall** and **2×2 Mosaic Playlists** with Rename, Delete, and `.m3u8` export.
3. **Index (`目録`) — High-Speed Catalogue (`SongsScreen.kt`)**:
   - Unified **Tracks / Folders** sliding toggle, Filter chips (`All` / `Loved` / `Lossless`), 6 sort orders, and Folder Blacklist hiding.
   - **Fisheye Magnifying Alphabet Rail (`FisheyeAlphaRail`)**: macOS-Dock-inspired sine-wave magnifying A–Z scrubber with haptic feedback.
   - **Dual Elastic Track Swipes**: Swipe Right = Queue Next (`次曲`), Swipe Left = Toggle Love (`喜愛`).
4. **Hibiki Studio Now Playing (`NowPlayingSheet.kt`)**:
   - **3 Live Visual Modes**:
     - **Sleeve (`盤面`)**: 3D perspective album cover deck with swipeable queue.
     - **Turntable (`円盤`)**: Finger-scratchable 33⅓ RPM vinyl platter with 48-tick radial spectrum halo (drag edge to scrub forward/back).
     - **Waves (`音波`)**: Live 32-bar symmetrical kinetic soundwave equalizer.
   - **Acoustic Pulse Play/Pause** with concentric sound rings & optical Play alignment, **Rolling Digit Timestamps**, **Harmonic Wave Scrubber** with **A–B Loop** & `±10s` skip, **Synced `.lrc` Lyrics** with `±0.25s` offset, **Reorderable Queue**, **Persistent 10-Preset Sound Studio EQ + Reverb**, **Audio Signal Inspector**, and **Landscape Hi-Fi DAC Split Mode**.
5. **Core Audio & Performance Optimizations**:
   - Restores & persists Shuffle and Repeat modes across app restarts.
   - Eliminated rapid Play/Pause fade volume race condition with optimistic Frame-0 updates.
   - `96px` fast palette extraction + automatic LRU disk-cache pruning (`>250` cached thumbnails).
   - 7 Japanese themes (6 Dark Sumi OLED presets + Washi Paper Light) with automatic status/navigation bar contrast and full Reduced Motion accessibility support.

---

## Build & Toolchain

- **Android Gradle Plugin**: 9.5.3 (Kotlin 2.2.10, JDK 21)
- **SDK**: `compileSdk = 37.2`, `targetSdk = 37`, `minSdk = 33`
- **UI**: Jetpack Compose BOM `2026.12.00`, Material 3, Custom Android 13–17 AGSL RuntimeShaders (`TakamuraMotion.kt`)
- **Audio**: AndroidX Media3 ExoPlayer `1.11.1`, Room `2.8.5`, DataStore `1.2.1`
- **CI/CD**: Automated R8 release build, 16KB page alignment (`zipalign -p 16384`), v1+v2+v3 APK signing, and GitHub Release publishing via `.github/workflows/build-apk.yml`.
