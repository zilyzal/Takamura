<div align="center">

# 高村 · Takamura

**Offline Hi-Fi Local Music Player for Android 13–17**  
*Miyabi · 雅 — Japanese Architectural Minimalism · 120Hz GPU AGSL Shaders · Zero Ads · Zero Internet Permission*

[![Latest Release](https://img.shields.io/github/v/release/zilyzal/Takamura?style=flat-square&color=E63946&label=Release)](https://github.com/zilyzal/Takamura/releases/latest)
[![Android API](https://img.shields.io/badge/Android-13%E2%80%9317%20(API%2033%E2%80%9337)-111114?style=flat-square&logo=android&logoColor=white)](https://github.com/zilyzal/Takamura/releases/latest)
[![Build APK](https://img.shields.io/github/actions/workflow/status/zilyzal/Takamura/build-apk.yml?style=flat-square&label=Release%20APK)](https://github.com/zilyzal/Takamura/actions/workflows/build-apk.yml)
[![16KB Page Aligned](https://img.shields.io/badge/16KB%20Page%20Aligned-Yes-22C55E?style=flat-square)](https://github.com/zilyzal/Takamura/releases/latest)

[**Download Signed Release APK (v7.0.0 — MIYABI · 雅)**](https://github.com/zilyzal/Takamura/releases/latest/download/Takamura-release.apk)

</div>

---

## Philosophy

**Takamura** (*Miyabi · 雅*) is crafted for local music collectors who want a fast, calm, tactile offline player with Japanese architectural restraint (*Ma · 間*), a bespoke Japanese **Torii Gate & Vermilion Sun** adaptive icon, and zero visual bloat.

- **100% Offline & Private** — Plays your local `FLAC`, `WAV`, `ALAC`, `OPUS`, `AAC/M4A`, `OGG`, and `MP3` files straight from device storage with zero network access or tracking.
- **Built for 120Hz OLED Displays** — True `#000000` AMOLED dark themes + crisp Light *Washi Paper* theme, GPU-only `graphicsLayer` and custom Android 13–17 **AGSL `RuntimeShader`** effects, smooth 150ms album-art ink-settle transitions, and idle-aware polling (`800ms` when paused) so scrolling stays locked at 120fps.
- **Phone Font-Scale Adaptive** — Built-in **Text Size** control (`Auto`, `Compact`, `Standard`, `Large`) with safe bounded density scaling and fluid `heightIn()` containers so large system font sizes never clip or crowd the UI.

---

## What's New & Core Features

### Library, Discovery & Insights
- **Latest-First Main Page with Subtle Date Markers** — Opens immediately to a clean, breathable list of your newest tracks grouped by subtle Japanese mono markers (`TODAY · 今日`, `THIS WEEK · 今週`, `THIS MONTH · 今月`, `EARLIER · 以前`, toggleable in Settings), 1-line filter pills (`Latest`, `Recent`, `Loved`, `Lossless`), instant `Shuffle`, and floating **Scroll-to-Top (`↑`)**.
- **Listening Insights (`Kiroku · 記録`)** — Dedicated offline analytics dashboard featuring an **animated radial Codec Donut chart** (Lossless vs Lossy), staggered **growing Top Artists bars**, library storage & hours telemetry, and your **Most-Spun Top 10** leaderboard.
- **Dynamic Smart Auto-Playlists** — Inside the **Playlists** tab, 4 live offline collections auto-curate from your listening habits: *Most Played*, *Forgotten Gems*, *Recently Played*, and *Lossless Hi-Res*.
- **Unboxed Editorial Header & 6 Flat Tabs** — Horizontally scrollable zero-clip tabs (`Latest`, `Tracks`, `Albums`, `Artists`, `Playlists`, `Folders`) with animated vermilion ink underline and inline **Morph-to-Search**.
- **Long-Press Multi-Select Batch Mode** — Long-press any track to batch-add to **Play Next**, **Queue**, **Playlists**, or **Loved** via an animated floating action bar.
- **Full Collection Management** — Shared-element Album fly-out with Parallax hero header, 3-column Artist portrait wall, 2×2 Mosaic Playlists with Rename & `.m3u8` export, Folder browser & Blacklist manager, **Share Audio File**, **Go to Album / Artist**, and **Audio Signal & File Inspector**.

### Floating Mini-Player & Studio Now Playing
- **Calm Non-Rotating Floating Mini-Player** — Crisp rounded-square jacket with smooth slide+fade track crossfades (no gimmicky spinning cover), album-tinted ambient wash, spring-tilt swipe physics (`rotationZ`), orbiting specular glass rim while playing, and a **1-tap Quick Queue** sheet accessible from any tab.
- **4 Live Visual Stages**:
  1. **Sleeve (`盤面`)** — 3D perspective swipeable cover deck (`rotationY` + `cameraDistance`) with **double-tap to Love** heart shockwave burst.
  2. **Turntable (`円盤`)** — Interactive finger-scratchable 33⅓ RPM vinyl platter with 48-tick radial spectrum halo and swirling **Mirage Smoke Aura** (drag the edge to scrub!).
  3. **Waves (`音波`)** — Live 32-bar symmetrical Japanese kinetic soundwave visualizer.
  4. **Aurora (`絹波`)** — 4-ribbon flowing Japanese silk **AGSL GPU shader** reactive to playback energy & album palette.
- **3 Selectable Scrubber Styles** — Choose between **Studio Waveform Bars (`波形`)** (56 deterministic per-track organic bars with floating drag timestamp & A–B loop coloring), **Harmonic Wave (`音波`)**, or **Clean Line (`静線`)**.
- **Offline Custom Lyrics Editor & Kinetic Karaoke** — Tap **Edit / Add Custom Lyrics** inside the Lyrics stage to paste plain lyrics or synced `[mm:ss.xx]` LRC lines directly on-device, with kinetic active-line scaling, tap-to-seek, and `±0.25s` sync offset.
- **Persistent 10-Preset Sound Studio** — 5-band interactive Bezier EQ curve, 1-tap **Reset to Flat**, Bass Boost & Loudness Gain rotary knobs, and 5 Reverb Rooms.
- **Audiophile Playback Engine** — **A–B Section Loop**, `±10s` quick skip, clickable Artist jump from Now Playing, `0.75×–2.0×` speed with optional **Pitch Lock**, **Skip Silence**, **Smooth 180ms Analog Fade**, **Hardware Audio Offload**, **Sleep Timer** (`15/30/45/60m` or *End of Track*), **Landscape Hi-Fi DAC Split Layout**, and full **Queue + Shuffle + Repeat persistence** across restarts.

---

## Gesture Cheat Sheet

| Gesture | Action |
| :--- | :--- |
| **Swipe Right** on any track row | Queue **Play Next** |
| **Swipe Left** on any track row | **Love / Unlove** track |
| **Long-Press** any track row | Enter **Multi-Select Batch Mode** |
| **Drag** right edge of Tracks list | **Fisheye Wave Magnifying A–Z Rail** |
| **Swipe Left / Right** on Floating Island | Skip **Next / Previous** track (with spring tilt) |
| **Tap Queue Icon** on Floating Island | Open **1-Tap Quick Queue** from any tab |
| **Drag Up / Tap** Floating Island | Continuous **Now Playing** expansion |
| **Double-Tap** Album Art in Now Playing | **Love / Unlove** with heart burst |
| **Drag Edge** of Vinyl Turntable | **Scratch / Scrub** forward & backward |

---

## 7 Japanese Colorways

| Theme | Kanji | Palette |
| :--- | :---: | :--- |
| **Sumi & Shu** | 墨・朱 | Pure OLED ink black & Japanese vermilion |
| **Adaptive Obi** | 帯色 | Dynamic album-extracted accent on sumi ink |
| **Ai-iro** | 藍色 | Traditional Kyoto indigo |
| **Matcha** | 抹茶 | Crisp Uji botanical green |
| **Sakura** | 桜色 | Soft spring blossom pink |
| **Kintsugi** | 金継 | Architectural brushed gold |
| **Washi Paper** | 和紙 | Crisp Japanese light paper & ink with auto light system bars |

---

## Tech Stack & Build

- **Kotlin 2.2.10** · **AGP 9.5.3** · **JDK 21** · `compileSdk = 37.2`, `targetSdk = 37`, `minSdk = 33`
- **UI & Motion**: Jetpack Compose BOM `2026.12.00`, Material 3, Custom Android 13–17 AGSL `RuntimeShader`s (`TakamuraMotion.kt`)
- **Audio & Storage**: AndroidX Media3 ExoPlayer `1.11.1`, Room `2.8.5`, DataStore Preferences `1.2.1`, Palette KTX
- **Release Pipeline**: Automated GitHub Actions R8 minification & log stripping, `zipalign -p 16384` (Android 15–17 16KB page alignment), v1+v2+v3 APK signing, and release publishing.

```bash
./gradlew assembleRelease
```

---

## Design & Motion Inspirations

Built with principles and techniques inspired by open-source design & Compose communities including `pbakaus/impeccable`, `nextlevelbuilder/ui-ux-pro-max-skill`, `jakubkrehel/skills`, `AndroidPoet/mirage`, `styropyr0/PrismalAGSL`, and `MrDemonc/Lune`.
