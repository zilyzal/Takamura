# Takamura v3.0 — "Kissa" Editorial Offline Hi-Fi Music Player

**Takamura v3.0 (Kissa Edition)** is a warm, editorial, tactile offline music sanctuary built for **Android 17 (API 37.2)** and tuned for locked **120Hz AMOLED** fluidity on **Redmi Note 14S** (MediaTek Helio G99-Ultra + Mali-G57 MC2).

---

## Highlights in `v3.0.0` ("Kissa")

### 1. Editorial Identity, Warm Soul & Bundled Typography
- **3-Font Editorial Type System (`app/src/main/res/font/`):**
  - **Display Serif:** `Instrument Serif` (Regular & Italic) for poetic mastheads, hero titles, album lockups, lyrics highlights, and A–Z magnifiers.
  - **UI Grotesk:** `Plus Jakarta Sans` (variable weights) for crisp hierarchy across cards, tabs, and rows.
  - **Audiophile Mono:** `JetBrains Mono` (variable weights) for tabular timecodes, track indices (`01`, `02`), codec specs (`FLAC · 1411 KBPS`), EQ dB readouts, and A–B loop timestamps.
- **6 Live Curated Theme Packs (`ThemePreset`):** *Adaptive Vinyl*, *Amber Kissa*, *Sakura Dusk*, *Jade Studio*, *Crimson Velvet*, and *Monochrome Ink* — plus **True AMOLED Black (`#000000`)** toggle.
- **Real Blurred Album Art Atmosphere (`ArtworkEngine.Bucket.ATMOSPHERE`):** Multi-pass pre-blurred `72×72` artwork textures cached in RAM & WebP disk, rendered via GPU bilinear upscaling with slow Ken Burns drift and analog film dithering (`<0.1ms` GPU cost at 120Hz).
- **Generative Modernist Record Sleeves (`GenerativeRecordSleeve`):** Untagged local tracks automatically receive deterministic Bauhaus/vinyl sleeve artwork with editorial monograms.

### 2. High-Craft Features & Audiophile Studio
- **3 Live-Switchable Now Playing Stages:**
  1. **Editorial:** Swipeable 3D Coverflow queue pager (`HorizontalPager`) with crisp sleeve framing.
  2. **Turntable:** 120Hz micro-grooved 33⅓ RPM spinning vinyl platter with an **animated pivoting brushed-aluminum Tonearm** that drops onto the groove when playing and parks on pause.
  3. **Sculpted:** Material 3 Expressive scalloped polygon art frame (`RoundedPolygon.star`) paired with a live stereo VU pulse visualizer.
- **The Listening Room (`HomeScreen`):** Full-bleed editorial hero stage, auto-curated **Smart Mixes** (*Heavy Rotation*, *Lossless Vault*, *Loved Cuts*, *Unplayed Gems*, *Fresh Pressings*), **Vinyl Shelf** peeking-record carousel, and Archive Telemetry pulse.
- **A–B Studio Loop:** Mark loop start `[A]` and end `[B]` directly on the Elastic Wave Scrubber with visual emerald range brackets and automatic seamless looping.
- **Audio Signal Inspector Sheet:** Tap any track's codec badge or options menu to inspect lossless status, codec, bitrate, file size, play count, folder, and storage path.
- **Upgraded Sound Studio DSP (`AudioEffectsController`):** 10 audiophile EQ presets (*Flat, Warm Vinyl, Sub Bass, Studio Vocal, Jazz Kissa, Electronic, Acoustic, Rock, Late Night, Treble Air*), interactive Bezier 5-band curve, rotary Bass & Gain dials, and hardware **`PresetReverb`** acoustic rooms.
- **Interactive Queue Manager:** Move tracks up/down in queue live (synced with Media3 `moveMediaItem`), remove items, or clear upcoming tracks.

### 3. 120Hz Motion & Android 17 Architecture
- Tactile spring press compression (`Modifier.bouncingClickable`) with harmonic haptic feedback, **Heart Burst** ember particles, Material 3 Expressive **Polygon-Morph Play/Pause**, continuous `0f..1f` stacked-deck Now Playing expansion with **Android 17 Predictive Back**, and strictly isolated 75ms progress observation.

---

## Tech Stack
- **SDK & Toolchain:** `compileSdk = 37.2`, `targetSdk = 37`, `minSdk = 33`, Gradle `9.9.3`, AGP `9.5.3` (Built-in Kotlin `2.2.10`, JDK 21), KSP `2.2.10-2.0.2`.
- **Libraries:** Jetpack Compose BOM `2026.12.00` (Material 3 `1.5.0`, Animation `1.13.1`), `androidx.graphics:graphics-shapes:1.1.0`, Media3 `1.11.1`, Room `2.8.5`, DataStore `1.2.1`.
- **Packaging:** R8 minified & resource-shrunk, 16KB page-aligned (`zipalign -P 16 -f -v 4`), signed with APK Signature Scheme **v1 + v2 + v3**.
