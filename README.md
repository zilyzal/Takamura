# Takamura v4.1 — "SUMI" (墨) Japanese Minimalist Offline Hi-Fi Player

**Takamura v4.1 (SUMI · UI/UX Pro Max Audited)** is an ultra-clean, Japanese minimalist offline music player built for **Android 17 (API 37.2)** and tuned for locked **120Hz AMOLED** fluidity on **Redmi Note 14S** (MediaTek Helio G99-Ultra + Mali-G57 MC2).

---

## Highlights in `v4.1.0` ("SUMI · 墨")

### 1. UI/UX Pro Max Audited Japanese Minimalist Design (*Kanso* 簡素 · *Ma* 間)
- **3-Layer Design Token Architecture (`design-system/takamura/MASTER.md`):** Strict 4/8dp spacing rhythm (`TakamuraSpace`, `TakamuraRadius`, `TakamuraTouch`, `TakamuraIconSize`), zero hardcoded raw hexes in screens, and WCAG AA+ verified contrast (`#F9F9FB` primary 19.5:1, `#B6B6C0` secondary 9.3:1, `#8E8E98` muted 5.7:1).
- **7 Authentic Japanese Colorways (Dark Sumi OLED + Light Washi Paper):** *Sumi & Shu (墨・朱)*, *Adaptive Obi (帯色)*, *Ai-iro (藍色)*, *Matcha (抹茶)*, *Sakura (桜色)*, *Kintsugi (金継)*, and **Washi Paper Light (和紙)** with automatic light/dark Android status & navigation bar icon switching.
- **48dp Android Touch Targets, Bounded Ripples & Reduced Motion:** Every interactive icon button hits Android's `48dp` target minimum with bounded Material ripple state layers, `Role` accessibility semantics, `rememberSaveable` tab/filter persistence, and automatic Android Reduced Motion compliance (`Settings.Global.ANIMATOR_DURATION_SCALE`).
- **Adaptive Landscape Hi-Fi DAC Now Playing:** Automatically switches into a two-column split layout (artwork on left, controls & scrubber on right) when rotated to landscape.
- **Architectural Typography:** Bundled `Plus Jakarta Sans` paired with `JetBrains Mono` (tabular timestamps, track indices, lossless specs) and subtle Japanese vinyl Obi micro-labels (`音楽`, `楽曲`, `盤面`, `書庫`, `音響`).
- **Uncluttered Chrome & Stage:** Edge-to-edge docked navigation bar + sleek docked Mini-Player (2.5dp top progress bar), oversized `90%`-width crisp artwork in Now Playing with Apple-Music play/pause spring scaling (`0.93f ↔ 1.0f`), solid high-contrast Play/Pause circle, and precision matte-black Vinyl mode.

### 2. Deep Audio Engine, Persistence & Library Upgrades
- **Cold-Start Queue & Position Restore:** Automatically persists your active queue, current track, and playback position in DataStore so reopening Takamura resumes right where you left off.
- **Persistent Sound Studio DSP:** All EQ band curves (10 presets + 5-band interactive Bezier curve), Bass Boost, Loudness Gain, and hardware **`PresetReverb`** acoustic rooms persist across app restarts.
- **ExoPlayer Skip Silence (`skipSilenceEnabled`):** Hardware-level silence skipping toggle for podcasts, live recordings, and long album outros.
- **Smooth Analog Volume Fade:** Gentle `180ms` volume ramp on play/pause eliminating harsh digital clicks.
- **Folder Filter & Blacklist Manager:** Hide unwanted folders (voice notes, call recordings, messaging audio) right from Library or Settings.
- **Playlist Power-Tools:** Create & immediately add track, **Rename Playlist**, **Remove Track from Playlist**, and **Export `.m3u8`** directly to `Downloads/`.
- **Audiophile Tools:** A–B Studio Loop with scrubber brackets, `±10s` precision skip buttons, **Synced Lyrics Calibration (`±0.25s` live offset)**, reorderable Queue (`moveMediaItem`), Audio Signal Inspector sheet, and Play History reset.

---

## Tech Stack
- **SDK & Toolchain:** `compileSdk = 37.2`, `targetSdk = 37`, `minSdk = 33`, Gradle `9.9.3`, AGP `9.5.3` (Built-in Kotlin `2.2.10`, JDK 21), KSP `2.2.10-2.0.2`.
- **Libraries:** Jetpack Compose BOM `2026.12.00` (Material 3 `1.5.0`, Animation `1.13.1`), Media3 `1.11.1`, Room `2.8.5`, DataStore `1.2.1`.
- **Packaging:** R8 minified & resource-shrunk, 16KB page-aligned (`zipalign -P 16 -f -v 4`), signed with APK Signature Scheme **v1 + v2 + v3**.
