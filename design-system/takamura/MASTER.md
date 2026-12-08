# Takamura Design System — MASTER Specification (UI/UX Pro Max + Japanese Minimalist Hi-Fi)

> Generated & audited with `ui-ux-pro-max-skill` (`pro-rules.md`, `quick-reference.md`, `app-interface.csv`, `jetpack-compose.csv`, and 3-layer token architecture).

## 1. Three-Layer Token Architecture

### Layer 1: Spacing, Radius, Touch & Icon Rhythm (Strict 4dp / 8dp Grid)
| Token | Value | Usage |
|---|---|---|
| `Space.xs` | `4.dp` | Tight inline gaps (badge padding, label-to-dot) |
| `Space.sm` | `8.dp` | Minimum gap between adjacent touch targets, compact row spacing |
| `Space.md` | `12.dp` | Card internal gaps, list item art-to-text gap |
| `Space.lg` | `16.dp` | Standard screen horizontal gutter, card padding |
| `Space.xl` | `24.dp` | Section vertical rhythm |
| `Space.xxl` | `32.dp` | Major hero & onboarding breathing room |
| `Radius.sm` | `8.dp` | Chips, compact art, badges, search inputs |
| `Radius.md` | `12.dp` | Cards, album grid tiles, buttons |
| `Radius.lg` | `16.dp` | Hero album art, bottom sheet top corners |
| `Touch.min` | `48.dp` | Mandatory Android minimum interactive touch target |
| `Icon.sm` | `18.dp` | Inline metadata & compact action icons |
| `Icon.md` | `22.dp` | Navigation bar & header action icons |
| `Icon.lg` | `28.dp` | Transport skip & collapse icons |
| `Icon.hero` | `34.dp` | Primary Play/Pause glyph |

### Layer 2: Semantic Color Tokens & Verified WCAG AA+ Contrast
**Dark Mode (Sumi Ink `#000000` / `#08080A` & Elevated `#121216`):**
- `textPrimary`: `#F9F9FB` (**19.5:1** on `#000000`, **17.4:1** on `#121216`)
- `textSecondary`: `#B6B6C0` (**10.4:1** on `#000000`, **9.3:1** on `#121216`)
- `textMuted`: `#8E8E98` (**6.4:1** on `#000000`, **5.7:1** on `#121216` — exceeds 4.5:1 AA!)
- `hairline`: `rgba(255, 255, 255, 0.11)` (crisp visible separator)
- `primaryButton`: `#F9F9FB` / `onPrimaryButton`: `#09090B` (**18.5:1**)

**Light Mode (Washi Paper `#F7F6F2` & Card `#FFFFFF`):**
- `textPrimary`: `#111114` (**17.4:1** on `#F7F6F2`, **18.8:1** on `#FFFFFF`)
- `textSecondary`: `#4A4A54` (**8.2:1** on `#F7F6F2`)
- `textMuted`: `#666672` (**5.3:1** on `#F7F6F2` — exceeds 4.5:1 AA!)
- `hairline`: `rgba(17, 17, 20, 0.10)`
- `primaryButton`: `#111114` / `onPrimaryButton`: `#FAFAFA`

### Layer 3: Typography (`MaterialTheme.typography` Strict Roles)
- **Display/Headlines:** `Plus Jakarta Sans` Bold (`28sp / 24sp / 20sp`, tight tracking `-0.5sp..-0.7sp`)
- **Titles/Body:** `Plus Jakarta Sans` SemiBold/Medium/Regular (`16sp / 15sp / 14sp`, line-height `1.4–1.5×`)
- **Telemetry/Mono:** `JetBrains Mono` (`12sp / 11sp`, tabular `tnum` numerals — never below readable threshold)

## 2. Motion & Accessibility Contract
- **Reduced Motion:** Reads `Settings.Global.ANIMATOR_DURATION_SCALE == 0f` via `LocalReducedMotion`; disables continuous vinyl spin & wave motion when enabled.
- **Tap Feedback:** Bounded Material ripple state-layer + subtle GPU `0.97f` scale press (`100ms` feel, zero layout shift).
- **Adaptive Landscape:** `NowPlayingSheet` switches to a side-by-side Hi-Fi DAC layout when `maxWidth > maxHeight`.
- **Accessibility Semantics:** `Role.Button` / `Role.Tab` + `selected` state on custom interactive controls; `contentDescription = null` on decorative icons beside visible text.
