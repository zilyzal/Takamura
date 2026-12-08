package com.takamura.ui.motion

import android.graphics.RuntimeShader
import android.net.Uri
import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.withInfiniteAnimationFrameNanos
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.takamura.ui.components.AlbumArtImage
import com.takamura.ui.components.bouncingClickable
import com.takamura.ui.theme.LocalReducedMotion
import com.takamura.ui.theme.LocalTakamuraColors
import com.takamura.ui.theme.TakamuraMonoFont
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * Concentric corner radius calculator (jakubkrehel/better-ui):
 * innerRadius = max(outerRadius - padding, 4.dp)
 */
fun concentricInnerRadius(outer: Dp, padding: Dp): Dp = (outer - padding).coerceAtLeast(4.dp)

// =========================================================================================
// 1. PRISMAL AGSL SHADERS (Adapted from styropyr0/PrismalAGSL for Android 13-17 GPU @ 120Hz)
// =========================================================================================

private const val PRISMAL_SPECULAR_RIM_AGSL = """
    uniform float2 uRes;
    uniform float uRadius;
    uniform float uAngleRad;
    uniform float uBorderPx;
    uniform float4 uTint;

    float sdRoundedBox(float2 p, float2 b, float r) {
        float2 q = abs(p) - b + r;
        return min(max(q.x, q.y), 0.0) + length(max(q, 0.0)) - r;
    }

    half4 main(float2 fragCoord) {
        float2 halfSize = uRes * 0.5;
        float2 p = fragCoord - halfSize;
        float r = min(uRadius, min(halfSize.x, halfSize.y));
        float d = sdRoundedBox(p, halfSize, r);

        // Inside-edge razor specular rim
        if (d > 0.0 || d < -(uBorderPx * 2.4)) {
            return half4(0.0);
        }

        // Approximate outward unit normal via finite diff on SDF
        float eps = 1.0;
        float nx = sdRoundedBox(p + float2(eps, 0.0), halfSize, r) - sdRoundedBox(p - float2(eps, 0.0), halfSize, r);
        float ny = sdRoundedBox(p + float2(0.0, eps), halfSize, r) - sdRoundedBox(p - float2(0.0, eps), halfSize, r);
        float2 n = normalize(float2(nx, ny) + float2(0.0001));

        float2 lightDir = float2(cos(uAngleRad), sin(uAngleRad));
        float specPrimary = pow(max(dot(n, lightDir), 0.0), 2.4);
        float specBack = pow(max(dot(n, -lightDir), 0.0), 3.6) * 0.35;

        float edgeMask = 1.0 - smoothstep(0.0, uBorderPx * 1.8, -d);
        float alpha = clamp((0.18 + specPrimary * 0.78 + specBack) * edgeMask * uTint.a, 0.0, 1.0);
        return half4(uTint.rgb * alpha, alpha);
    }
"""

private const val PRISMAL_TOUCH_RIPPLE_AGSL = """
    uniform float2 uRes;
    uniform float2 uCenter;
    uniform float uProgress;
    uniform float4 uColor;

    half4 main(float2 fragCoord) {
        if (uProgress <= 0.001 || uProgress >= 0.999) {
            return half4(0.0);
        }
        float maxR = length(uRes) * 0.85;
        float radius = maxR * uProgress;
        float dist = length(fragCoord - uCenter);
        float band = 1.0 - smoothstep(0.0, max(28.0, maxR * 0.16), abs(dist - radius));
        float innerGlow = (1.0 - smoothstep(0.0, radius + 1.0, dist)) * 0.22;
        float fade = (1.0 - uProgress) * (1.0 - uProgress);
        float alpha = clamp((band * 0.65 + innerGlow) * fade * uColor.a, 0.0, 0.65);
        return half4(uColor.rgb * alpha, alpha);
    }
"""

/**
 * Draws a physically lit Fresnel specular glass rim around rounded containers using AGSL.
 */
fun Modifier.prismalSpecularRim(
    cornerRadius: Dp,
    angleDeg: Float = -52f,
    borderWidth: Dp = 1.25.dp,
    tint: Color? = null
): Modifier = composed {
    val colors = LocalTakamuraColors.current
    val resolvedTint = tint ?: if (colors.isLight) {
        Color(0xFF111114).copy(alpha = 0.24f)
    } else {
        Color.White.copy(alpha = 0.42f)
    }
    val shader = remember { RuntimeShader(PRISMAL_SPECULAR_RIM_AGSL) }
    val angleRad = (angleDeg * PI / 180.0).toFloat()

    this.drawWithCache {
        val brush = ShaderBrush(shader)
        val radiusPx = cornerRadius.toPx()
        val borderPx = borderWidth.toPx()
        onDrawWithContent {
            drawContent()
            shader.setFloatUniform("uRes", size.width.coerceAtLeast(1f), size.height.coerceAtLeast(1f))
            shader.setFloatUniform("uRadius", radiusPx)
            shader.setFloatUniform("uAngleRad", angleRad)
            shader.setFloatUniform("uBorderPx", borderPx)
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
 * Passive fingertip-origin AGSL light ripple overlay. Does not consume taps or drags,
 * so it layers cleanly over clickable or swipeable cards.
 */
fun Modifier.prismalTouchRipple(
    rippleColor: Color? = null
): Modifier = composed {
    val colors = LocalTakamuraColors.current
    val reducedMotion = LocalReducedMotion.current
    if (reducedMotion) return@composed this

    val resolvedColor = rippleColor ?: colors.accent.copy(alpha = 0.55f)
    val scope = rememberCoroutineScope()
    val progress = remember { Animatable(0f) }
    var touchCenter by remember { mutableStateOf(Offset.Zero) }
    val shader = remember { RuntimeShader(PRISMAL_TOUCH_RIPPLE_AGSL) }

    this
        .pointerInput(Unit) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                touchCenter = down.position
                scope.launch {
                    progress.snapTo(0.01f)
                    progress.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing)
                    )
                    progress.snapTo(0f)
                }
            }
        }
        .drawWithCache {
            val brush = ShaderBrush(shader)
            onDrawWithContent {
                drawContent()
                val p = progress.value
                if (p > 0.005f && p < 0.995f) {
                    shader.setFloatUniform("uRes", size.width.coerceAtLeast(1f), size.height.coerceAtLeast(1f))
                    shader.setFloatUniform("uCenter", touchCenter.x, touchCenter.y)
                    shader.setFloatUniform("uProgress", p)
                    shader.setFloatUniform(
                        "uColor",
                        resolvedColor.red,
                        resolvedColor.green,
                        resolvedColor.blue,
                        resolvedColor.alpha
                    )
                    drawRect(brush = brush)
                }
            }
        }
}

// =========================================================================================
// 2. ANIMATED HAMBURGER <-> CROSS MORPH ICON (Japanese Architectural Lines)
// =========================================================================================

@Composable
fun AnimatedHamburgerIcon(
    isOpen: Boolean,
    tint: Color = LocalTakamuraColors.current.textPrimary,
    modifier: Modifier = Modifier
) {
    val progress by animateFloatAsState(
        targetValue = if (isOpen) 1f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "hamburgerMorph"
    )

    Canvas(modifier = modifier.size(22.dp)) {
        val stroke = 2.dp.toPx()
        val w = size.width
        val h = size.height
        val padX = w * 0.14f
        val cy = h * 0.5f
        val spanY = h * 0.28f

        // Top bar -> diagonal \
        val topStartY = (cy - spanY) + (0f) * progress
        val topEndY = (cy - spanY) + (spanY * 2f) * progress
        drawLine(
            color = tint,
            start = Offset(padX, topStartY),
            end = Offset(w - padX, topEndY),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )

        // Middle bar -> collapses asymmetrically (Japanese ma aesthetic)
        val midAlpha = (1f - progress * 1.4f).coerceIn(0f, 1f)
        if (midAlpha > 0.02f) {
            val midRight = w - padX - w * 0.16f * (1f - progress) - (w * 0.3f * progress)
            drawLine(
                color = tint.copy(alpha = midAlpha),
                start = Offset(padX, cy),
                end = Offset(midRight.coerceAtLeast(padX + 1f), cy),
                strokeWidth = stroke,
                cap = StrokeCap.Round
            )
        }

        // Bottom bar -> diagonal /
        val botStartY = (cy + spanY)
        val botEndY = (cy + spanY) - (spanY * 2f) * progress
        drawLine(
            color = tint,
            start = Offset(padX, botStartY),
            end = Offset(w - padX, botEndY),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
    }
}

// =========================================================================================
// 3. ROLLING DIGIT COUNTER (Slot-Machine / Split-Flap Monospace Ticker)
// =========================================================================================

@Composable
fun RollingDigitText(
    text: String,
    color: Color,
    fontSize: TextUnit = 11.5.sp,
    fontWeight: FontWeight = FontWeight.Medium,
    modifier: Modifier = Modifier
) {
    val reducedMotion = LocalReducedMotion.current
    if (reducedMotion) {
        Text(
            text = text,
            color = color,
            fontFamily = TakamuraMonoFont,
            fontSize = fontSize,
            fontWeight = fontWeight,
            modifier = modifier
        )
        return
    }

    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        text.forEachIndexed { idx, ch ->
            AnimatedContent(
                targetState = ch,
                transitionSpec = {
                    (slideInVertically(
                        animationSpec = tween(190, easing = FastOutSlowInEasing)
                    ) { height -> height / 2 } + fadeIn(tween(150))) togetherWith
                        (slideOutVertically(
                            animationSpec = tween(160, easing = FastOutSlowInEasing)
                        ) { height -> -height / 2 } + fadeOut(tween(120)))
                },
                label = "digit_$idx"
            ) { char ->
                Text(
                    text = char.toString(),
                    color = color,
                    fontFamily = TakamuraMonoFont,
                    fontSize = fontSize,
                    fontWeight = fontWeight
                )
            }
        }
    }
}

// =========================================================================================
// 4. STAGGERED SPRING ENTRANCE REVEAL
// =========================================================================================

@Composable
fun StaggeredReveal(
    index: Int,
    key: Any = Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val reducedMotion = LocalReducedMotion.current
    if (reducedMotion || index > 14) {
        Box(modifier = modifier) { content() }
        return
    }

    val progress = remember(key, index) { Animatable(0f) }
    LaunchedEffect(key, index) {
        delay((index.coerceAtMost(10) * 32L))
        progress.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
        )
    }

    Box(
        modifier = modifier.graphicsLayer {
            val p = progress.value
            alpha = p
            translationY = (1f - p) * 24f
        }
    ) {
        content()
    }
}

// =========================================================================================
// 5. ACOUSTIC PULSE PLAY/PAUSE BUTTON (Optical Play Alignment + Concentric Sound Rings)
// =========================================================================================

@Composable
fun AcousticPulsePlayButton(
    isPlaying: Boolean,
    onClick: () -> Unit,
    size: Dp = 68.dp,
    iconSize: Dp = 34.dp,
    containerColor: Color = LocalTakamuraColors.current.primaryButton,
    contentColor: Color = LocalTakamuraColors.current.onPrimaryButton,
    pulseColor: Color = LocalTakamuraColors.current.accent,
    modifier: Modifier = Modifier
) {
    val reducedMotion = LocalReducedMotion.current
    val pulsePhase = if (isPlaying && !reducedMotion) {
        val inf = rememberInfiniteTransition(label = "acousticPulse")
        val p by inf.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(1800, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "ring"
        )
        p
    } else {
        0f
    }

    Box(
        modifier = modifier.size(size + 26.dp),
        contentAlignment = Alignment.Center
    ) {
        if (isPlaying && !reducedMotion) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val baseR = (size.toPx() / 2f)
                val maxExpand = 13.dp.toPx()
                for (wave in 0..1) {
                    val p = (pulsePhase + wave * 0.5f) % 1f
                    val r = baseR + maxExpand * p
                    val alpha = (1f - p) * (1f - p) * 0.42f
                    drawCircle(
                        color = pulseColor.copy(alpha = alpha),
                        radius = r,
                        style = Stroke(width = (1.8f * (1f - p * 0.5f)).dp.toPx())
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .background(containerColor)
                .bouncingClickable(scaleDown = 0.91f, onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            AnimatedContent(
                targetState = isPlaying,
                transitionSpec = {
                    (scaleIn(initialScale = 0.72f, animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy)) + fadeIn(tween(140))) togetherWith
                        (scaleOut(targetScale = 0.72f, animationSpec = tween(110)) + fadeOut(tween(100)))
                },
                label = "playPauseMorph"
            ) { playing ->
                Icon(
                    imageVector = if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (playing) "Pause" else "Play",
                    tint = contentColor,
                    modifier = Modifier
                        .size(iconSize)
                        // Optical alignment nudge for asymmetric Play triangle (jakubkrehel/better-ui)
                        .offset(x = if (playing) 0.dp else 1.5.dp)
                )
            }
        }
    }
}

// =========================================================================================
// 6. FISHEYE WAVE ALPHABET RAIL (macOS Dock Magnifying Scrubber for Index)
// =========================================================================================

@Composable
fun FisheyeAlphaRail(
    letters: List<String>,
    activeLetter: String?,
    onSelectLetter: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    if (letters.size < 4) return
    val colors = LocalTakamuraColors.current
    val view = LocalView.current
    val reducedMotion = LocalReducedMotion.current

    var railHeightPx by remember { mutableFloatStateOf(1f) }
    var dragIndexFloat by remember { mutableFloatStateOf(-1f) }
    var lastSelectedIdx by remember { mutableIntStateOf(-1) }

    fun triggerAtY(y: Float) {
        val frac = (y / railHeightPx.coerceAtLeast(1f)).coerceIn(0f, 0.9999f)
        val floatIdx = frac * letters.lastIndex.coerceAtLeast(1)
        dragIndexFloat = floatIdx
        val idx = floatIdx.toInt().coerceIn(0, letters.lastIndex)
        if (idx != lastSelectedIdx) {
            lastSelectedIdx = idx
            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
            onSelectLetter(letters[idx])
        }
    }

    Box(
        modifier = modifier
            .width(34.dp)
            .onSizeChanged { railHeightPx = it.height.toFloat().coerceAtLeast(1f) }
            .pointerInput(letters) {
                detectTapGestures { offset ->
                    triggerAtY(offset.y)
                    dragIndexFloat = -1f
                }
            }
            .pointerInput(letters) {
                detectVerticalDragGestures(
                    onDragStart = { offset -> triggerAtY(offset.y) },
                    onVerticalDrag = { change, _ ->
                        change.consume()
                        triggerAtY(change.position.y)
                    },
                    onDragEnd = { dragIndexFloat = -1f },
                    onDragCancel = { dragIndexFloat = -1f }
                )
            },
        contentAlignment = Alignment.CenterEnd
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .padding(vertical = 8.dp),
            verticalArrangement = Arrangement.SpaceEvenly,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            letters.forEachIndexed { idx, letter ->
                val dist = if (dragIndexFloat >= 0f && !reducedMotion) abs(idx - dragIndexFloat) else 99f
                val influence = if (dist < 3.2f) cos((dist / 3.2f) * (PI / 2.0)).toFloat().coerceIn(0f, 1f) else 0f
                val isCurrent = letter == activeLetter || (dragIndexFloat >= 0f && idx == lastSelectedIdx)

                val shiftX = -influence * 34f
                val scale = 1f + influence * 0.72f

                Text(
                    text = letter,
                    color = when {
                        influence > 0.65f -> colors.accent
                        isCurrent -> colors.accent
                        else -> colors.textMuted
                    },
                    fontFamily = TakamuraMonoFont,
                    fontSize = 9.5.sp,
                    fontWeight = if (isCurrent || influence > 0.5f) FontWeight.Bold else FontWeight.Medium,
                    modifier = Modifier.graphicsLayer {
                        translationX = shiftX
                        scaleX = scale
                        scaleY = scale
                    }
                )
            }
        }
    }
}

// =========================================================================================
// 7. LIVE 32-BAR SYMMETRICAL JAPANESE SOUNDWAVE VISUALIZER
// =========================================================================================

@Composable
fun LiveMirroredVisualizer(
    isPlaying: Boolean,
    primaryColor: Color = LocalTakamuraColors.current.accent,
    secondaryColor: Color = LocalTakamuraColors.current.accentSecondary,
    modifier: Modifier = Modifier
) {
    val colors = LocalTakamuraColors.current
    val reducedMotion = LocalReducedMotion.current
    var phase by remember { mutableFloatStateOf(0f) }

    val energy by animateFloatAsState(
        targetValue = if (isPlaying) 1f else 0.14f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessLow),
        label = "vizEnergy"
    )

    LaunchedEffect(isPlaying, reducedMotion) {
        if (!isPlaying || reducedMotion) return@LaunchedEffect
        var lastNs = 0L
        while (true) {
            withInfiniteAnimationFrameNanos { frameNs ->
                if (lastNs != 0L) {
                    val dt = (frameNs - lastNs) / 1_000_000_000f
                    phase = (phase + dt * 4.4f) % (PI.toFloat() * 200f)
                }
                lastNs = frameNs
            }
        }
    }

    Canvas(modifier = modifier) {
        val barCount = 32
        val half = barCount / 2
        val gap = 3.5.dp.toPx()
        val totalGap = gap * (barCount - 1)
        val barW = ((size.width - totalGap) / barCount).coerceAtLeast(2f)
        val cy = size.height * 0.5f
        val maxHalfH = size.height * 0.44f

        // Subtle horizontal Japanese horizon axis
        drawLine(
            color = colors.hairline,
            start = Offset(0f, cy),
            end = Offset(size.width, cy),
            strokeWidth = 0.8.dp.toPx()
        )

        for (i in 0 until barCount) {
            val distFromCenter = abs((i + 0.5f) - half) / half.toFloat()
            val envelope = (1f - distFromCenter * 0.62f).coerceIn(0.22f, 1f)

            val w1 = sin(phase * 1.15f + i * 0.46f)
            val w2 = cos(phase * 1.92f - i * 0.28f) * 0.55f
            val w3 = sin(phase * 3.05f + i * 0.88f) * 0.30f
            val normalized = ((w1 + w2 + w3) * 0.34f + 0.54f).coerceIn(0.10f, 1f)

            val barHalfH = (maxHalfH * normalized * envelope * energy).coerceAtLeast(4.dp.toPx())
            val x = i * (barW + gap)

            val barBrush = Brush.verticalGradient(
                colors = listOf(
                    secondaryColor.copy(alpha = 0.88f),
                    primaryColor,
                    secondaryColor.copy(alpha = 0.55f)
                ),
                startY = cy - barHalfH,
                endY = cy + barHalfH
            )

            drawRoundRect(
                brush = barBrush,
                topLeft = Offset(x, cy - barHalfH),
                size = Size(barW, barHalfH * 2f),
                cornerRadius = CornerRadius(barW / 2f, barW / 2f)
            )

            // Peak floating dot cap
            if (energy > 0.3f) {
                val capY = cy - barHalfH - 5.dp.toPx()
                drawCircle(
                    color = primaryColor.copy(alpha = 0.72f * envelope),
                    radius = barW * 0.38f,
                    center = Offset(x + barW / 2f, capY)
                )
            }
        }
    }
}

// =========================================================================================
// 8. INTERACTIVE SCRATCHABLE TURNTABLE + RADIAL SPECTRUM HALO
// =========================================================================================

@Composable
fun InteractiveScratchVinyl(
    albumId: Long,
    trackId: Long,
    trackUri: Uri?,
    artworkUri: Uri?,
    filePath: String,
    contentDescription: String,
    isPlaying: Boolean,
    onScratchDeltaMs: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalTakamuraColors.current
    val reducedMotion = LocalReducedMotion.current
    val view = LocalView.current

    var angleDeg by remember { mutableFloatStateOf(0f) }
    var haloPhase by remember { mutableFloatStateOf(0f) }
    var isScratching by remember { mutableStateOf(false) }
    var lastTouchAngle by remember { mutableFloatStateOf(0f) }
    var accumulatedDeg by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(isPlaying, isScratching, reducedMotion) {
        if (!isPlaying || isScratching || reducedMotion) return@LaunchedEffect
        var lastNs = 0L
        while (true) {
            withInfiniteAnimationFrameNanos { frameNs ->
                if (lastNs != 0L) {
                    val dt = (frameNs - lastNs) / 1_000_000_000f
                    angleDeg = (angleDeg + dt * 45f) % 360f
                    haloPhase = (haloPhase + dt * 3.8f) % (PI.toFloat() * 200f)
                }
                lastNs = frameNs
            }
        }
    }

    Box(
        modifier = modifier
            .pointerInput(trackId) {
                detectDragGestures(
                    onDragStart = { pos ->
                        isScratching = true
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        lastTouchAngle = Math.toDegrees(atan2((pos.y - cy).toDouble(), (pos.x - cx).toDouble())).toFloat()
                        accumulatedDeg = 0f
                    },
                    onDrag = { change, _ ->
                        change.consume()
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        val curr = Math.toDegrees(
                            atan2((change.position.y - cy).toDouble(), (change.position.x - cx).toDouble())
                        ).toFloat()
                        var delta = curr - lastTouchAngle
                        if (delta > 180f) delta -= 360f
                        if (delta < -180f) delta += 360f
                        lastTouchAngle = curr
                        angleDeg = (angleDeg + delta) % 360f
                        accumulatedDeg += delta
                        if (abs(accumulatedDeg) >= 18f) {
                            val seekMs = (accumulatedDeg * 70f).toLong()
                            onScratchDeltaMs(seekMs)
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            accumulatedDeg = 0f
                        }
                    },
                    onDragEnd = { isScratching = false },
                    onDragCancel = { isScratching = false }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        // Outer radial acoustic spectrum halo (48 micro-ticks around vinyl perimeter)
        Canvas(modifier = Modifier.fillMaxSize()) {
            val rOuter = size.minDimension / 2f
            val baseR = rOuter * 0.90f
            val bars = 48
            val c = center
            val energy = if (isPlaying && !reducedMotion) 1f else 0.18f

            for (i in 0 until bars) {
                val theta = (i.toFloat() / bars) * (2.0 * PI)
                val amp = if (isPlaying && !reducedMotion) {
                    (0.32f + 0.68f * ((sin(haloPhase + i * 0.65f) + cos(haloPhase * 1.7f - i * 0.3f)) * 0.25f + 0.5f))
                } else {
                    0.25f
                }
                val tickLen = (rOuter * 0.085f) * amp * energy + 2.dp.toPx()
                val start = Offset(
                    x = c.x + (cos(theta) * baseR).toFloat(),
                    y = c.y + (sin(theta) * baseR).toFloat()
                )
                val end = Offset(
                    x = c.x + (cos(theta) * (baseR + tickLen)).toFloat(),
                    y = c.y + (sin(theta) * (baseR + tickLen)).toFloat()
                )
                drawLine(
                    color = if (isScratching) colors.accent else colors.accent.copy(alpha = 0.28f + amp * 0.55f),
                    start = start,
                    end = end,
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
        }

        // Spinning Vinyl Platter
        Box(
            modifier = Modifier
                .fillMaxSize(0.86f)
                .graphicsLayer { rotationZ = angleDeg },
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val r = size.minDimension / 2f
                val c = center
                drawCircle(color = Color(0xFF0E0E12), radius = r, center = c)

                val grooveCount = 18
                for (i in 1..grooveCount) {
                    val frac = 0.44f + (i.toFloat() / grooveCount) * 0.53f
                    drawCircle(
                        color = Color.White.copy(alpha = if (i % 4 == 0) 0.09f else 0.03f),
                        radius = r * frac,
                        center = c,
                        style = Stroke(width = 0.65.dp.toPx())
                    )
                }

                // Anisotropic vinyl sheen sweep
                drawArc(
                    brush = Brush.sweepGradient(
                        0.0f to Color.Transparent,
                        0.11f to Color.White.copy(alpha = 0.14f),
                        0.23f to Color.Transparent,
                        0.50f to Color.Transparent,
                        0.61f to Color.White.copy(alpha = 0.10f),
                        0.73f to Color.Transparent,
                        1.0f to Color.Transparent
                    ),
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    style = Stroke(width = r * 0.48f)
                )

                drawCircle(
                    color = Color.White.copy(alpha = 0.20f),
                    radius = r - 0.8.dp.toPx(),
                    center = c,
                    style = Stroke(width = 1.dp.toPx())
                )
            }

            AlbumArtImage(
                albumId = albumId,
                trackId = trackId,
                trackUri = trackUri,
                artworkUri = artworkUri,
                filePath = filePath,
                contentDescription = contentDescription,
                heroQuality = true,
                shape = CircleShape,
                modifier = Modifier
                    .fillMaxSize(0.47f)
                    .border(1.2.dp, Color.White.copy(alpha = 0.25f), CircleShape)
            )

            // Center spindle pin
            Canvas(modifier = Modifier.size(16.dp)) {
                drawCircle(color = Color(0xFF09090C), radius = size.minDimension / 2f)
                drawCircle(color = colors.accent, radius = size.minDimension * 0.24f)
            }
        }
    }
}
