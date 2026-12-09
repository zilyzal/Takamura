package com.takamura.ui.motion

import android.graphics.RuntimeShader
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.withInfiniteAnimationFrameNanos
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.takamura.ui.theme.LocalReducedMotion
import com.takamura.ui.theme.LocalTakamuraColors

// =========================================================================================
// SHINRA v8.0.0 FP16 AGSL SHADERS (Android 13-17, Mali-G57 MC2 @ 120Hz, Zero Banding)
// =========================================================================================

/**
 * Analytic SDF liquid-glass bezel with top-left caustic specular, subtle R/G/B prismatic
 * rim dispersion, and IGN micro-dithered translucent surface sheen (inspired by AndroidLiquidGlass).
 */
private const val SHINRA_LIQUID_GLASS_AGSL = """
    uniform float2 uRes;
    uniform float uRadius;
    uniform float uRimPx;
    uniform float uRefraction;
    uniform float uIsLight;
    uniform float4 uTint;

    float sdRoundRect(float2 p, float2 b, float r) {
        float2 q = abs(p) - b + r;
        return min(max(q.x, q.y), 0.0) + length(max(q, 0.0)) - r;
    }

    float2 sdRoundRectNormal(float2 p, float2 b, float r) {
        float2 q = abs(p) - b + r;
        float2 s = float2(p.x >= 0.0 ? 1.0 : -1.0, p.y >= 0.0 ? 1.0 : -1.0);
        if (q.x > 0.0 && q.y > 0.0) {
            return normalize(q) * s;
        }
        // Smooth analytic blend near corner bevel to eliminate seam artifacts
        float2 axisN = (q.x > q.y) ? float2(s.x, 0.0) : float2(0.0, s.y);
        float cornerBlend = smoothstep(-r * 0.55, 0.0, min(q.x, q.y));
        float2 diagN = normalize(max(q + r * 0.65, float2(0.001))) * s;
        return normalize(mix(axisN, diagN, cornerBlend * 0.65) + float2(1e-5));
    }

    half4 main(float2 fragCoord) {
        float2 halfSize = uRes * 0.5;
        float2 p = fragCoord - halfSize;
        float r = min(uRadius, min(halfSize.x, halfSize.y));
        float d = sdRoundRect(p, halfSize, r);

        if (d > 0.5) {
            return half4(0.0);
        }

        // Anti-aliased inner mask
        half insideAA = half(1.0 - smoothstep(-0.5, 0.5, d));

        // Analytic outward normal along rounded perimeter
        float2 n = sdRoundRectNormal(p, halfSize, r);
        float2 lightTopLeft = normalize(float2(-0.62, -0.78));
        float2 lightBotRight = normalize(float2(0.58, 0.81));

        half ndlMain = half(max(dot(n, lightTopLeft), 0.0));
        half ndlBounce = half(max(dot(n, lightBotRight), 0.0));

        // Crisp outer caustic rim & inner bevel falloff
        float depth = max(-d, 0.0);
        half rimCore = half(1.0 - smoothstep(0.0, max(uRimPx * 1.45, 1.0), depth));
        half bevelGlow = half(1.0 - smoothstep(0.0, max(uRimPx * 5.2, 4.0), depth));

        half causticTop = half(pow(float(ndlMain), 2.8));
        half causticRim = half(pow(float(ndlMain), 7.0));
        half bounceRim = half(pow(float(ndlBounce), 3.6)) * half(0.32);

        // Refined prismatic R/G/B dispersion along specular rim
        half refr = half(clamp(uRefraction, 0.0, 1.5));
        float angle = atan(n.y, n.x);
        half dispR = half(0.5 + 0.5 * cos(angle + 0.32)) * half(0.11) * refr;
        half dispG = half(0.5 + 0.5 * cos(angle)) * half(0.07) * refr;
        half dispB = half(0.5 + 0.5 * cos(angle - 0.36)) * half(0.13) * refr;
        half3 prismShift = half3(dispR, dispG, dispB) * (causticTop * half(0.85) + half(0.25)) * rimCore;

        // Subtle frosted glass dome sheen from top-left to bottom-right
        float2 uv = fragCoord / max(uRes, float2(1.0));
        half dome = half(clamp(1.0 - (uv.x * 0.35 + uv.y * 0.85), 0.0, 1.0));
        half sheenAmt = (dome * half(0.055) + bevelGlow * causticTop * half(0.09)) * (uIsLight > 0.5 ? half(0.55) : half(1.0));

        // IGN micro-dither prevents 8-bit OLED banding on delicate glass sheens
        half ign = half(fract(52.9829189 * fract(dot(fragCoord, float2(0.06711056, 0.00583715)))) - 0.5);
        half dither = ign * half(1.2 / 255.0);

        half4 tint = half4(uTint);
        half3 specColor = (uIsLight > 0.5)
            ? mix(tint.rgb, half3(1.0, 1.0, 1.0), half(0.65))
            : mix(tint.rgb, half3(1.0, 1.0, 1.0), half(0.78));

        half rimIntensity = (half(0.20) + causticTop * half(0.58) + causticRim * half(0.45) + bounceRim) * rimCore;
        half alpha = clamp((rimIntensity * tint.a + sheenAmt * tint.a) * insideAA, half(0.0), half(0.82));
        half3 outCol = clamp(specColor + prismShift + half3(dither), half3(0.0), half3(1.0));

        return half4(outCol * alpha, alpha);
    }
"""

/**
 * Thin-film specular light band + Japanese vinyl-obi micro-iridescence gliding across
 * album art proportional to gyroscope tiltX/tiltY (inspired by DynamicVisualEffectsAGSL).
 */
private const val SHINRA_HOLOGRAPHIC_FOIL_AGSL = """
    uniform float2 uRes;
    uniform float uRadius;
    uniform float2 uTilt;
    uniform float uIntensity;

    float sdRoundRect(float2 p, float2 b, float r) {
        float2 q = abs(p) - b + r;
        return min(max(q.x, q.y), 0.0) + length(max(q, 0.0)) - r;
    }

    half4 main(float2 fragCoord) {
        float2 halfSize = uRes * 0.5;
        float2 p = fragCoord - halfSize;
        float r = min(uRadius, min(halfSize.x, halfSize.y));
        float d = sdRoundRect(p, halfSize, r);
        if (d > 0.5) {
            return half4(0.0);
        }

        half insideAA = half(1.0 - smoothstep(-0.5, 0.5, d));
        float2 uv = fragCoord / max(uRes, float2(1.0));
        float2 centered = uv * 2.0 - 1.0;

        // Diagonal light plane displaced by device pitch/roll
        float tiltShift = uTilt.x * 0.85 + uTilt.y * 0.65;
        float diag = (centered.x * 0.72 + centered.y * 0.69) - tiltShift;

        // Primary specular foil sweep + soft secondary reflection
        half bandPrimary = half(exp(-diag * diag * 7.5));
        float diag2 = (centered.x * 0.58 - centered.y * 0.81) + uTilt.x * 0.55 - uTilt.y * 0.50;
        half bandSecondary = half(exp(-diag2 * diag2 * 12.0)) * half(0.45);

        // Subtle Japanese vinyl-obi thin-film interference spectrum
        float filmPhase = diag * 3.4 + (uTilt.x - uTilt.y) * 2.4 + centered.y * 1.1;
        half3 irid = half3(
            half(0.5 + 0.5 * cos(filmPhase)),
            half(0.5 + 0.5 * cos(filmPhase + 2.094)),
            half(0.5 + 0.5 * cos(filmPhase + 4.188))
        );
        // Refine saturation so it reads like brushed metallic lacquer & silk obi, never garish rainbow
        half3 foilCol = mix(half3(0.96, 0.97, 1.0), irid, half(0.42));

        // Micro-anisotropic diagonal grain shimmer
        half micro = half(0.92 + 0.08 * sin((fragCoord.x + fragCoord.y) * 0.45 + tiltShift * 8.0));

        // Subtle inner edge rim catch when tilted
        half tiltMag = half(clamp(length(uTilt), 0.0, 1.0));
        half edgeCatch = half(1.0 - smoothstep(0.0, 5.0, max(-d, 0.0))) * tiltMag * half(0.28);

        half ign = half(fract(52.9829189 * fract(dot(fragCoord, float2(0.06711056, 0.00583715)))) - 0.5);
        half dither = ign * half(1.2 / 255.0);

        half energy = (bandPrimary * half(0.75) + bandSecondary + edgeCatch) * micro;
        half alpha = clamp(energy * half(uIntensity) * (half(0.55) + tiltMag * half(0.65)) * insideAA, half(0.0), half(0.48));
        half3 outCol = clamp(foilCol + half3(dither), half3(0.0), half3(1.0));

        return half4(outCol * alpha, alpha);
    }
"""

/**
 * 500ms damped concentric liquid wavefront ring shimmer triggered on double-tap favorite
 * (inspired by drinkthestars/shady).
 */
private const val TOUCH_WAVEFRONT_RIPPLE_AGSL = """
    uniform float2 uRes;
    uniform float2 uOrigin;
    uniform float uProgress;
    uniform float4 uTint;

    half4 main(float2 fragCoord) {
        if (uProgress <= 0.001 || uProgress >= 0.999) {
            return half4(0.0);
        }

        float2 originPx = uOrigin * uRes;
        float maxR = length(uRes) * 0.78;
        float radius = maxR * uProgress;
        float dist = length(fragCoord - originPx);
        float delta = dist - radius;

        // Sharp primary wavefront crest + damped trailing concentric harmonics
        float bandWidth = max(20.0, maxR * 0.085);
        float primaryWave = exp(-(delta * delta) / (bandWidth * bandWidth * 0.45));
        float harmonicMask = exp(-abs(delta) / (bandWidth * 1.45));
        float trailingOsc = (delta < 0.0) ? (0.5 + 0.5 * cos(delta * 0.24)) * harmonicMask * 0.52 : 0.0;

        half env = half((1.0 - uProgress) * (1.0 - uProgress));
        half wave = half(primaryWave * 0.88 + trailingOsc);

        // Subtle caustic crest brightening
        half crest = half(exp(-(delta * delta) / (bandWidth * bandWidth * 0.08)));
        half3 tintRgb = half3(uTint.rgb);
        half3 col = mix(tintRgb, half3(1.0, 0.98, 0.96), crest * half(0.55));

        half ign = half(fract(52.9829189 * fract(dot(fragCoord, float2(0.06711056, 0.00583715)))) - 0.5);
        col = clamp(col + half3(ign * half(1.2 / 255.0)), half3(0.0), half3(1.0));

        half alpha = clamp(wave * env * half(uTint.a) * half(0.82), half(0.0), half(0.76));
        return half4(col * alpha, alpha);
    }
"""

/**
 * 5th Now Playing Stage GPU shader: Dark sumi lacquer canvas laced with undulating
 * kintsugi gold & album-accent acoustic veins breathing with real-time bass energy.
 */
private const val KINTSUGI_GOLD_WAVE_AGSL = """
    uniform float2 uRes;
    uniform float uTime;
    uniform float uBass;
    uniform float4 uBase;
    uniform float4 uPrimary;
    uniform float4 uGold;

    float hash21(float2 p) {
        p = fract(p * float2(127.1, 311.7));
        p += dot(p, p + 34.53);
        return fract(p.x * p.y);
    }

    float vnoise(float2 p) {
        float2 i = floor(p);
        float2 f = fract(p);
        float2 u = f * f * (3.0 - 2.0 * f);
        float a = hash21(i);
        float b = hash21(i + float2(1.0, 0.0));
        float c = hash21(i + float2(0.0, 1.0));
        float d = hash21(i + float2(1.0, 1.0));
        return mix(mix(a, b, u.x), mix(c, d, u.x), u.y);
    }

    float ridgedFbm(float2 p) {
        float val = 0.0;
        float amp = 0.55;
        for (int i = 0; i < 3; i++) {
            float n = vnoise(p);
            float ridge = 1.0 - abs(n * 2.0 - 1.0);
            val += ridge * ridge * amp;
            p = float2(p.x * 1.92 - p.y * 0.72, p.x * 0.72 + p.y * 1.92) + float2(3.1, 1.7);
            amp *= 0.5;
        }
        return val;
    }

    half4 main(float2 fragCoord) {
        float2 res = max(uRes, float2(1.0));
        float2 uv = (fragCoord - res * 0.5) / max(min(res.x, res.y), 1.0);
        float r = length(uv);
        float t = uTime * 0.24;
        float bass = clamp(uBass, 0.0, 1.5);

        // Domain-warped sumi lacquer flow field
        float2 warp = float2(
            vnoise(uv * 2.1 + float2(t * 0.65, -t * 0.42)),
            vnoise(uv * 2.1 + float2(-t * 0.48 + 4.3, t * 0.56 + 1.9))
        ) - 0.5;

        float2 p = uv * (2.65 - bass * 0.14) + warp * (0.68 + bass * 0.22);

        // Primary kintsugi gold fissures & secondary harmonic veins
        float veinFieldA = ridgedFbm(p + float2(t * 0.28, -t * 0.19));
        float veinFieldB = ridgedFbm(p * 1.45 - float2(t * 0.22, t * 0.31) + warp * 0.45);

        half goldCore = half(smoothstep(0.76, 0.96, veinFieldA));
        half goldRim = half(smoothstep(0.62, 0.86, veinFieldA)) * half(0.42);
        half accentVein = half(smoothstep(0.74, 0.95, veinFieldB));

        // Subtle radial acoustic swell synced with bass energy
        float radialWave = 0.5 + 0.5 * sin(r * 10.5 - uTime * 2.1);
        half bassBreath = half(0.38 + bass * 0.62) * half(0.72 + 0.28 * radialWave);

        // Deep sumi lacquer vignette
        half vignette = half(smoothstep(1.15, 0.18, r));

        half3 baseCol = half3(uBase.rgb);
        half3 primCol = half3(uPrimary.rgb);
        half3 goldCol = half3(uGold.rgb);
        half3 hotGold = mix(goldCol, half3(1.0, 0.96, 0.84), half(0.55));

        // Soft album-accent lacquer undertone
        half3 lacquer = mix(baseCol, primCol, half(0.14 + bass * 0.10) * vignette);
        half3 veins = goldCol * goldRim * bassBreath
            + hotGold * goldCore * (half(0.78) + half(bass) * half(0.45))
            + primCol * accentVein * half(0.52) * bassBreath;

        half3 col = clamp(lacquer + veins * vignette, half3(0.0), half3(1.0));

        // IGN film-grain dither removes 8-bit OLED banding completely
        half ign = half(fract(52.9829189 * fract(dot(fragCoord, float2(0.06711056, 0.00583715)))) - 0.5);
        col = clamp(col + half3(ign * half(1.2 / 255.0)), half3(0.0), half3(1.0));

        return half4(col, half(1.0));
    }
"""

/**
 * Analytic SDF Liquid Glass surface overlay with top-left caustic specular, subtle R/G/B
 * prismatic rim dispersion, and micro-dithered surface sheen. Zero per-frame allocations.
 */
fun Modifier.liquidGlassSurface(
    cornerRadius: Dp,
    tint: Color = Color.Unspecified,
    rimWidth: Dp = 1.25.dp,
    refractionStrength: Float = 0.75f
): Modifier = composed {
    val colors = LocalTakamuraColors.current
    val isLight = colors.isLight
    val resolvedTint = if (tint != Color.Unspecified) {
        tint
    } else if (isLight) {
        Color(0xFF1A1A20).copy(alpha = 0.26f)
    } else {
        Color(0xFFF4F6FA).copy(alpha = 0.44f)
    }
    val shader = remember { RuntimeShader(SHINRA_LIQUID_GLASS_AGSL) }

    this.drawWithCache {
        val brush = ShaderBrush(shader)
        val radiusPx = cornerRadius.toPx()
        val rimPx = rimWidth.toPx()
        onDrawWithContent {
            drawContent()
            shader.setFloatUniform("uRes", size.width.coerceAtLeast(1f), size.height.coerceAtLeast(1f))
            shader.setFloatUniform("uRadius", radiusPx)
            shader.setFloatUniform("uRimPx", rimPx)
            shader.setFloatUniform("uRefraction", refractionStrength)
            shader.setFloatUniform("uIsLight", if (isLight) 1f else 0f)
            shader.setFloatUniform(
                "uTint",
                resolvedTint.red,
                resolvedTint.green,
                resolvedTint.blue,
                resolvedTint.alpha
            )
            drawRect(brush = brush)
        }
    }
}

/**
 * Thin-film specular light band + subtle Japanese vinyl-obi micro-iridescence gliding across
 * album art proportional to [tiltX] and [tiltY] (`-1f..+1f`). Zero overhead when `!enabled`.
 */
fun Modifier.holographicFoilSheen(
    tiltX: Float,
    tiltY: Float,
    cornerRadius: Dp,
    enabled: Boolean = true,
    intensity: Float = 0.22f
): Modifier = holographicFoilSheen(
    tiltXProvider = { tiltX },
    tiltYProvider = { tiltY },
    cornerRadius = cornerRadius,
    enabled = enabled,
    intensity = intensity
)

/**
 * Zero-recomposition provider overload of [holographicFoilSheen] for 120Hz gyroscope streams.
 */
fun Modifier.holographicFoilSheen(
    tiltXProvider: () -> Float,
    tiltYProvider: () -> Float,
    cornerRadius: Dp,
    enabled: Boolean = true,
    intensity: Float = 0.22f
): Modifier = composed {
    if (!enabled || intensity <= 0.001f) return@composed this
    val shader = remember { RuntimeShader(SHINRA_HOLOGRAPHIC_FOIL_AGSL) }

    this.drawWithCache {
        val brush = ShaderBrush(shader)
        val radiusPx = cornerRadius.toPx()
        onDrawWithContent {
            drawContent()
            shader.setFloatUniform("uRes", size.width.coerceAtLeast(1f), size.height.coerceAtLeast(1f))
            shader.setFloatUniform("uRadius", radiusPx)
            shader.setFloatUniform(
                "uTilt",
                tiltXProvider().coerceIn(-1f, 1f),
                tiltYProvider().coerceIn(-1f, 1f)
            )
            shader.setFloatUniform("uIntensity", intensity.coerceIn(0f, 1f))
            drawRect(brush = brush)
        }
    }
}

/**
 * 500ms damped concentric liquid wavefront ring shimmer triggered on double-tap favorite.
 * Completely unmounts at 0ms GPU cost when inactive.
 */
@Composable
fun TouchWavefrontRippleOverlay(
    triggerCount: Int,
    originFractionX: Float = 0.5f,
    originFractionY: Float = 0.5f,
    tint: Color,
    modifier: Modifier = Modifier
) {
    val reducedMotion = LocalReducedMotion.current
    var isActive by remember { mutableStateOf(false) }
    val progress = remember { Animatable(0f) }

    LaunchedEffect(triggerCount) {
        if (triggerCount <= 0) return@LaunchedEffect
        isActive = true
        progress.snapTo(0.001f)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(
                durationMillis = if (reducedMotion) 220 else 500,
                easing = FastOutSlowInEasing
            )
        )
        progress.snapTo(0f)
        isActive = false
    }

    if (!isActive) return

    val shader = remember { RuntimeShader(TOUCH_WAVEFRONT_RIPPLE_AGSL) }
    Box(
        modifier = modifier
            .fillMaxSize()
            .drawWithCache {
                val brush = ShaderBrush(shader)
                onDrawBehind {
                    val p = progress.value
                    if (p > 0.001f && p < 0.999f) {
                        shader.setFloatUniform(
                            "uRes",
                            size.width.coerceAtLeast(1f),
                            size.height.coerceAtLeast(1f)
                        )
                        shader.setFloatUniform(
                            "uOrigin",
                            originFractionX.coerceIn(0f, 1f),
                            originFractionY.coerceIn(0f, 1f)
                        )
                        shader.setFloatUniform("uProgress", p)
                        shader.setFloatUniform(
                            "uTint",
                            tint.red,
                            tint.green,
                            tint.blue,
                            tint.alpha
                        )
                        drawRect(brush = brush)
                    }
                }
            }
    )
}

/**
 * 5th Now Playing Stage GPU backdrop: dark sumi lacquer canvas laced with undulating
 * kintsugi gold & album-accent acoustic veins that breathe gently with [bassEnergyProvider].
 * Freezes cleanly when paused or under Reduced Motion with zero recompositions per frame.
 */
@Composable
fun KintsugiGoldWaveBackdrop(
    isPlaying: Boolean,
    bassEnergyProvider: () -> Float,
    primaryColor: Color,
    goldColor: Color,
    modifier: Modifier = Modifier
) {
    val colors = LocalTakamuraColors.current
    val reducedMotion = LocalReducedMotion.current
    val timeState = remember { mutableFloatStateOf(1.8f) }
    val smoothedBassState = remember { mutableFloatStateOf(0.2f) }

    LaunchedEffect(isPlaying, reducedMotion) {
        if (!isPlaying || reducedMotion) return@LaunchedEffect
        var lastNs = 0L
        while (true) {
            withInfiniteAnimationFrameNanos { frameNs ->
                if (lastNs != 0L) {
                    val dt = ((frameNs - lastNs) / 1_000_000_000f).coerceIn(0f, 0.05f)
                    timeState.floatValue = (timeState.floatValue + dt) % 600f
                    val targetBass = bassEnergyProvider().coerceIn(0f, 1.4f)
                    smoothedBassState.floatValue += (targetBass - smoothedBassState.floatValue) * (dt * 12f).coerceIn(0.05f, 0.35f)
                }
                lastNs = frameNs
            }
        }
    }

    val baseFill = if (colors.isLight) Color(0xFF1A1816) else Color(0xFF060608)
    val shader = remember { RuntimeShader(KINTSUGI_GOLD_WAVE_AGSL) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .drawWithCache {
                val brush = ShaderBrush(shader)
                onDrawBehind {
                    val t = timeState.floatValue
                    val bass = if (isPlaying && !reducedMotion) {
                        smoothedBassState.floatValue
                    } else {
                        0.16f
                    }
                    shader.setFloatUniform("uRes", size.width.coerceAtLeast(1f), size.height.coerceAtLeast(1f))
                    shader.setFloatUniform("uTime", t)
                    shader.setFloatUniform("uBass", bass)
                    shader.setFloatUniform("uBase", baseFill.red, baseFill.green, baseFill.blue, 1f)
                    shader.setFloatUniform("uPrimary", primaryColor.red, primaryColor.green, primaryColor.blue, 1f)
                    shader.setFloatUniform("uGold", goldColor.red, goldColor.green, goldColor.blue, 1f)
                    drawRect(brush = brush)
                }
            }
    )
}
