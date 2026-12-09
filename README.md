<div align="center">

# 高村 · Takamura

**Offline Hi-Fi Local Music Player for Android 13–17**  
*Shinra · 森羅 — Japanese Minimalism · Liquid Glass AGSL · Zero-Permission Live PCM FFT · Material 3 Expressive Shapes · Zero Ads · Zero Internet Permission*

[![Latest Release](https://img.shields.io/github/v/release/zilyzal/Takamura?style=flat-square&color=E63946&label=Release)](https://github.com/zilyzal/Takamura/releases/latest)
[![Android API](https://img.shields.io/badge/Android-13%E2%80%9317%20(API%2033%E2%80%9337)-111114?style=flat-square&logo=android&logoColor=white)](https://github.com/zilyzal/Takamura/releases/latest)
[![Build APK](https://img.shields.io/github/actions/workflow/status/zilyzal/Takamura/build-apk.yml?style=flat-square&label=Release%20APK)](https://github.com/zilyzal/Takamura/actions/workflows/build-apk.yml)
[![16KB Page Aligned](https://img.shields.io/badge/16KB%20Page%20Aligned-Yes-22C55E?style=flat-square)](https://github.com/zilyzal/Takamura/releases/latest)

[**Download Signed Release APK (v8.0.0 — SHINRA · 森羅)**](https://github.com/zilyzal/Takamura/releases/latest/download/Takamura-release.apk)

</div>

---

## Philosophy

**Takamura** (*Shinra · 森羅*) is crafted for local music collectors who want a fast, tactile, deeply engineered offline player combining Japanese architectural restraint (*Ma · 間*), a bespoke **Torii Gate & Vermilion Sun** adaptive icon, zero-permission live PCM audio visualization, and flagship 120Hz motion physics.

- **100% Offline & Private** — Plays your local `FLAC`, `WAV`, `ALAC`, `OPUS`, `AAC/M4A`, `OGG`, and `MP3` files straight from device storage with zero network access, zero ads, and zero `RECORD_AUDIO` permission needed for live spectrum visuals.
- **Engineered for 120Hz OLED Displays** — FP16 (`half`) Android 13–17 **AGSL `RuntimeShader`** Liquid Glass, Holographic Foil, and Kintsugi Gold-Vein effects, zero-allocation live FFT drawing, split session DataStore (zero background recompute storms), and smooth animated Dark ↔ Washi Light theme transitions.
- **High Font-Scale Bulletproof** — Built-in **Text Size** engine (`Auto`, `Compact`, `Standard`, `Large`), tabular numerals (`tnum`), `heightIn(min = ...)` controls, and scrollable bottom sheets engineered for large system font scales on Android 17.

---

## What's New in v8.0.0 ("SHINRA · 森羅")

### Zero-Permission Live FFT & Audiophile DSP
- **Zero-Permission Live PCM FFT Engine (`TakamuraFftAudioProcessor`)** — Taps raw Media3 PCM buffers directly in-process to run an allocation-free 512-point radix-2 FFT across **32 logarithmically spaced bands** with gravity peak-hold caps and sub-bass energy tracking — zero microphone permission required.
- **Japanese Blueprint "Signal Path" Modal (`音源 → 復号 → 処理 → 音響 → 出力`)** — Tap the codec badge in Now Playing to inspect live `MediaExtractor` audio telemetry (**true sample rate kHz, 16/24/32-bit depth, channels, ALAC vs AAC profile, Hi-Res status**) through every stage of Takamura's audio pipeline.
- **Pro Stereo Signal Chain** — Sample-accurate **L/R Channel Balance (`-100%..+100%`)**, **Mono Downmix**, hardware **Stereo Width (`Virtualizer`)**, fixed **Auxiliary Reverb Rooms**, and **10-Preset 2D Bezier EQ** (full vertical + horizontal drag + 1-tap Reset to Flat).
- **Persistent Saved A–B Loops & Per-Track Lyric Sync** — Save & auto-recall A–B practice loops and `±0.25s` lyric timing offsets per track in Room v2 (`MIGRATION_1_2` preserves all existing favorites, playlists, and history).
- **Sleep Timer Pro** — Configurable gentle fade-out (`5s–30s`) with zero pause-pop plus optional **Shake-to-Extend (`+10m`)** (accelerometer active strictly while timer is running).

### Shinra Motion System — Liquid Glass, Expressive Shapes & Tactile Physics
- **5 Live Visual Stages** (cycled with `androidx.graphics.shapes` **Expressive Stage Morph Badge**):
  1. **Sleeve (`盤面`)** — 3D perspective swipeable deck with **Gyroscope Holographic Tilt Foil (`HolographicTiltCard`)** and **Touch Wavefront Liquid Ripple** + heart shockwave burst on double-tap.
  2. **Turntable (`円盤`)** — Interactive finger-scratchable 33⅓ RPM vinyl platter with swirling **Mirage Smoke Aura**.
  3. **Waves (`音波`)** — Live 32-band zero-allocation **Studio FFT Visualizer** with falling gravity peak-hold dots.
  4. **Aurora (`絹波`)** — 4-ribbon flowing Japanese silk **AGSL GPU shader**.
  5. **Kintsugi (`金継`)** — Brand-new molten gold-lacquer **AGSL resonance shader + 64-spoke live FFT golden halo ring** framing the floating album jacket.
- **Expressive Morphing Play/Pause (`RoundedPolygon` + `Morph`)** — Smoothly morphs between a calm Japanese squircle (paused) and a gently breathing 12-scallop M3 Expressive star/cookie (playing) using mechanical spring physics.
- **Liquid Glass SDF Specular Refraction (`liquidGlassSurface`)** — Analytic `sdRoundRect` bezel highlights across the Mini-Player, Multi-Select bar, Bottom Sheets, Floating Toast, and Scroll-to-Top capsule.
- **Calm Non-Rotating Floating Mini-Player** — Zero spinning cover art; crisp `46dp` rounded-square jacket with **direction-aware track cross-slide**, unified `VelocityTracker` swipe/expand physics, expressive play/pause morph, and **1-tap Quick Queue**.
- **True Drag-to-Reorder Queue & Queue Snapshots** — Hold & drag the dedicated 48dp handle with spring lift, slot-crossing haptics, and `animateItem()` swaps; **Save Queue as Playlist** or save/restore **Queue Snapshots** (exact queue + timestamp); toggle **Insert After Last Queued (FIFO)**.
- **Full-Screen Zen / Focus Mode** — Hide chrome with 1 tap for pure ambient silk + soft edge-faded lyrics or visual stage immersion.
- **Interactive Tap-to-Stamp LRC Lyrics Studio** — Edit plain/LRC text OR switch to **Tap-to-Stamp Sync (`同期`)** to stamp `[mm:ss.xx]` timestamps line-by-line while listening offline.
- **Fine-Scrubbing Studio Waveform** — Slide upward while scrubbing on **Studio Bars (`波形`)** to engage **`0.35×` Fine-Scrub Precision Mode** with floating tabular timestamp readout.

### Library, Discovery, Kiroku Insights v2 & Live-Preview Settings
- **Ultra-Clean Latest-First Main Page** — Preserves Takamura's serene zero-carousel home feed with **Pinned Tracks (`固定`)**, standalone keyed Japanese date headers (`TODAY · 今日`, `THIS WEEK · 今週`, `THIS MONTH · 今月`, `EARLIER · 以前`), dp-scaled elastic swipe actions, and sleek active-track indicator bars.
- **8 Dynamic Smart Auto-Playlists & `.m3u8` Import/Export** — *Most Played*, *Forgotten Gems*, *Recently Played*, *Lossless Hi-Res*, *Hi-Res Vault*, *Short Bursts (<3m)*, *Long Journeys (>6m)*, and dynamic *Decade Mixes*, plus Scoped-Storage `.m3u8` export and SAF `.m3u`/`.m3u8` import.
- **Kiroku · 記録 Insights v2** — **28-Day Japanese Listening Rhythm Heatmap (`聴取暦`)**, **Current & Best Daily Streaks**, **Listening Archetype Badge (`聴取気質`)**, animated radial Codec Donut, **Top Albums Showcase**, Top Artists bars, and Most-Spun Top 10.
- **Live-Preview Settings v2** — Mini-UI colorway preview cards across 7 Japanese themes (6 Dark Sumi + Washi Paper Light with animated transitions), **live interactive scrubber preview**, 5-stage visual picker, Pro Audio Engine controls, and confirmation sheets for destructive actions.

---

## Gesture Cheat Sheet

| Gesture | Action |
| :--- | :--- |
| **Swipe Right** on any track row | Queue **Play Next** (dp-scaled elastic detent) |
| **Swipe Left** on any track row | **Love / Unlove** track |
| **Long-Press** any track row | Enter **Multi-Select Batch Mode** |
| **Drag** right edge of Tracks list | **Fisheye Wave Magnifying A–Z Rail** |
| **Swipe Left / Right** on Mini-Player | Skip **Next / Previous** (direction-aware slide, no spin!) |
| **Drag Up / Tap** Mini-Player | Interruptible `VelocityTracker` **Now Playing** expansion |
| **Swipe Left** on Shoji Drawer | Smoothly dismiss navigation drawer |
| **Slide Up** while scrubbing waveform | **`0.35×` Fine-Scrub Precision Mode** |
| **Hold & Drag** queue handle | **Drag-to-Reorder** Up Next with spring lift & haptics |
| **Double-Tap** Album Art in Now Playing | **Love / Unlove** with liquid wavefront ripple & heart burst |
| **Tap Codec Pill** in Now Playing | Open **Japanese Blueprint Signal Path** modal |
| **Drag Edge** of Vinyl Turntable | **Scratch / Scrub** forward & backward |

---

## Tech Stack & Build

- **Kotlin 2.2.10** · **AGP 9.5.3** · **JDK 21** · `compileSdk = 37.2`, `targetSdk = 37`, `minSdk = 33`
- **UI & Motion**: Jetpack Compose BOM `2026.12.00`, Material 3, `androidx.graphics.shapes`, Custom Android 13–17 FP16 AGSL `RuntimeShader`s (`ShinraShaders.kt`, `ShinraMotionSystem.kt`, `TakamuraMotion.kt`)
- **Audio & Storage**: AndroidX Media3 ExoPlayer `1.11.1` + Custom `TakamuraFftAudioProcessor`, Room `2.8.5` (v2 with `MIGRATION_1_2`), Split DataStore Preferences `1.2.1`, Palette KTX
- **Release Pipeline**: Automated GitHub Actions R8 minification & log stripping, `zipalign -p 16384` (Android 15–17 16KB page alignment), v1+v2+v3 APK signing, and release publishing.

```bash
./gradlew assembleRelease
```

---

## Open-Source Design & Motion Inspirations

Built with engineering and design craft inspired by `Kyant0/AndroidLiquidGlass`, `chrisbanes/haze`, `meticha/material-3-expressive-catalog`, `Calvin-LL/Reorderable`, `JumpingKeyCaps/DynamicVisualEffectsAGSL`, `JumpingKeyCaps/RealTimeSpectrogramFFT`, `drinkthestars/shady`, `vercel-labs/web-interface-guidelines`, `emilkowalski/vaul`, `pbakaus/impeccable`, `jakubkrehel/skills`, `AndroidPoet/mirage`, `styropyr0/PrismalAGSL`, `OxygenCobalt/Auxio`, and `AkaneFoundation/Gramophone`.
