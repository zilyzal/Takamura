# Takamura v4.0 — "SUMI" (墨) Japanese Minimalist Offline Hi-Fi Player

**Takamura v4.0 (SUMI Edition)** is an ultra-clean, Japanese minimalist offline music player built for **Android 17 (API 37.2)** and tuned for locked **120Hz AMOLED** fluidity on **Redmi Note 14S** (MediaTek Helio G99-Ultra + Mali-G57 MC2).

---

## Highlights in `v4.0.0` ("SUMI · 墨")

### 1. Japanese Minimalist Design Language (*Kanso* 簡素 · *Ma* 間)
- **Pure Sumi Ink & Crisp Shiro Contrast:** Pure `#000000` AMOLED / `#08080A` ink canvas, luminous `#F8F8FA` typography, razor `0.5dp` hairlines, crisp `10–14dp` architectural artwork corners, and surgical Japanese Vermilion (*Shu-iro* `#E63946`) hanko accents.
- **6 Authentic Japanese Colorways:** *Sumi & Shu (墨・朱)*, *Adaptive Obi (帯色)*, *Ai-iro (藍色)*, *Matcha (抹茶)*, *Sakura (桜色)*, and *Kintsugi (金継)*.
- **Architectural Typography:** Bundled `Plus Jakarta Sans` (clean geometric grotesk) paired with `JetBrains Mono` (tabular timestamps, track indices, lossless specs) and tasteful Japanese vinyl Obi micro-labels (`音楽`, `楽曲`, `盤面`, `書庫`, `音響`).
- **Uncluttered Chrome & Stage:** Edge-to-edge docked navigation bar + sleek docked Mini-Player (with a razor 2dp top progress line), oversized `92%`-width crisp artwork in Now Playing with Apple-Music play/pause spring scaling (`0.93f ↔ 1.0f`), solid high-contrast Play/Pause button, and precision matte-black Vinyl mode.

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
