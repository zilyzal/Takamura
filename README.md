# Takamura (高村) · v6.0.0 "SHIZUKA · 静"

Ultra-clean, calm, Japanese-minimalist offline Hi-Fi music player for Android 13–17 (built for 120Hz OLED displays such as Redmi Note 14S running Android 17 / API 37.2), distilled using design principles from **`pbakaus/impeccable`**, **`nextlevelbuilder/ui-ux-pro-max-skill`**, **`jakubkrehel/skills`**, **`MrDemonc/Lune`**, and **`styropyr0/PrismalAGSL`**.

---

## What's New in v6.0.0 ("SHIZUKA · 静")

- **Instant Latest-First Main Page (`HomeScreen.kt`)**:
  - Removed heavy top carousels, bento walls, and greeting banners — opens immediately to a clean, breathable **Latest Songs List** (newest added first) with 1-line filter pills (`Latest` / `Recent` / `Loved` / `Lossless`), instant `Shuffle`, smooth `animateItem()` filtering, dual elastic swipes, and long-press multi-select.
- **Phone Font-Size Adaptive Engine (`UiFontScale` + Bounded `LocalDensity`)**:
  - Solves large system font clipping/cramping completely: `Auto` safely bounds text scaling (`0.85×–1.14×`), and built-in **Text Size** controls (`Auto`, `Compact`, `Standard`, `Large`) live right inside both the Shoji Drawer and Settings.
  - All chrome, tabs, buttons, and chips use fluid `heightIn()` sizing and non-wrapping typography.
- **Unboxed Editorial Header & Zero-Clip Tab Rail (`ShizukaHeader`)**:
  - Calm unboxed Top Bar (`AnimatedHamburgerIcon` + `Takamura` + Sound Studio EQ + Morph-to-Search) paired with a horizontally scrollable 6-tab editorial rail (`Latest`, `Tracks`, `Albums`, `Artists`, `Playlists`, `Folders`) with an animated vermilion ink underline.
- **Long-Press Multi-Select Batch Mode (`MultiSelectActionBar` + `BatchPlaylistPickerSheet`)**:
  - Long-press any track in Latest, Tracks, or Folders to batch-add to **Play Next**, **Queue**, **Playlists**, or **Loved** via a floating animated bottom action bar.
- **Listening Insights & Shoji Drawer (`ShojiNavigationDrawer`)**:
  - Live rolling telemetry (Tracks, Total Hours, Lossless count, Total Spins), Text Size selector, 7 Japanese Colorway orbs (6 OLED Dark Sumi + Light Washi Paper), Sound Studio EQ, and Settings.
- **14 Purposeful 120Hz Animations**:
  - Hamburger-to-Cross morph, Morph-to-Search bar, sliding vermilion ink tab bar, directional space transitions, `LazyColumn.animateItem()`, staggered spring reveals, dual elastic track swipes, multi-select action bar, heart particle burst, shared-element Album Fly-Out into Parallax Hero Detail, Fisheye Wave Magnifying A–Z Rail, Prismal AGSL Floating Now Playing Island (with spinning vinyl + circular progress ring), 3-mode Studio Now Playing (3D Sleeve / Scratchable Turntable / 32-Bar Mirrored Waves), and Acoustic Pulse Play/Pause + Rolling Digit Timestamps + Harmonic Wave Scrubber.

---

## Build & Toolchain

- **Android Gradle Plugin**: 9.5.3 (Kotlin 2.2.10, JDK 21)
- **SDK**: `compileSdk = 37.2`, `targetSdk = 37`, `minSdk = 33`
- **UI**: Jetpack Compose BOM `2026.12.00`, Material 3, Custom Android 13–17 AGSL RuntimeShaders (`TakamuraMotion.kt`)
- **Audio**: AndroidX Media3 ExoPlayer `1.11.1`, Room `2.8.5`, DataStore `1.2.1`
- **CI/CD**: Automated R8 release build, 16KB page alignment (`zipalign -p 16384`), v1+v2+v3 APK signing, and GitHub Release publishing via `.github/workflows/build-apk.yml`.
