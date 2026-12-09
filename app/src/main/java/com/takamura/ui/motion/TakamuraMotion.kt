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
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.KeyboardArrowUp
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.takamura.domain.model.formatDuration
import com.takamura.ui.components.AlbumArtImage
import com.takamura.ui.components.bouncingClickable
import com.takamura.ui.theme.LocalReducedMotion
import com.takamura.ui.theme.LocalTakamuraColors
import com.takamura.ui.theme.TakamuraMonoFont
import com.takamura.ui.theme.TakamuraTouch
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
    val phaseState = remember { mutableFloatStateOf(0f) }

    val energyState = animateFloatAsState(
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
                    val dt = ((frameNs - lastNs) / 1_000_000_000f).coerceIn(0f, 0.05f)
                    phaseState.floatValue = (phaseState.floatValue + dt * 4.4f) % (PI.toFloat() * 200f)
                }
                lastNs = frameNs
            }
        }
    }

    val hairlineColor = colors.hairline

    Box(
        modifier = modifier.drawWithCache {
            val barCount = 32
            val half = barCount / 2
            val gap = 3.5.dp.toPx()
            val totalGap = gap * (barCount - 1)
            val barW = ((size.width - totalGap) / barCount).coerceAtLeast(2f)
            val cy = size.height * 0.5f
            val maxHalfH = size.height * 0.44f
            val minHalfH = 4.dp.toPx()
            val capGapPx = 5.dp.toPx()
            val strokePx = 0.8.dp.toPx()
            val cornerR = CornerRadius(barW / 2f, barW / 2f)

            // Pre-cached full-span vertical gradient: 0 bytes/frame allocation!
            val cachedBarBrush = Brush.verticalGradient(
                colors = listOf(
                    secondaryColor.copy(alpha = 0.88f),
                    primaryColor,
                    secondaryColor.copy(alpha = 0.55f)
                ),
                startY = cy - maxHalfH,
                endY = cy + maxHalfH
            )

            onDrawBehind {
                val phase = phaseState.floatValue
                val energy = energyState.value

                // Subtle horizontal Japanese horizon axis
                drawLine(
                    color = hairlineColor,
                    start = Offset(0f, cy),
                    end = Offset(size.width, cy),
                    strokeWidth = strokePx
                )

                for (i in 0 until barCount) {
                    val distFromCenter = abs((i + 0.5f) - half) / half.toFloat()
                    val envelope = (1f - distFromCenter * 0.62f).coerceIn(0.22f, 1f)

                    val w1 = sin(phase * 1.15f + i * 0.46f)
                    val w2 = cos(phase * 1.92f - i * 0.28f) * 0.55f
                    val w3 = sin(phase * 3.05f + i * 0.88f) * 0.30f
                    val normalized = ((w1 + w2 + w3) * 0.34f + 0.54f).coerceIn(0.10f, 1f)

                    val barHalfH = (maxHalfH * normalized * envelope * energy).coerceAtLeast(minHalfH)
                    val x = i * (barW + gap)

                    drawRoundRect(
                        brush = cachedBarBrush,
                        topLeft = Offset(x, cy - barHalfH),
                        size = Size(barW, barHalfH * 2f),
                        cornerRadius = cornerR
                    )

                    // Peak floating dot cap
                    if (energy > 0.3f) {
                        val capY = cy - barHalfH - capGapPx
                        drawCircle(
                            color = primaryColor.copy(alpha = 0.72f * envelope),
                            radius = barW * 0.38f,
                            center = Offset(x + barW / 2f, capY)
                        )
                    }
                }
            }
        }
    )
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

// =========================================================================================
// 9. MIRAGE NEXT-GEN 2026 AGSL SHADERS (Adapted from AndroidPoet/mirage for 120Hz Android 17)
// =========================================================================================

private const val MIRAGE_SILK_MESH_AGSL = """
    uniform float2 uRes;
    uniform float uTime;
    uniform float4 uBase;
    uniform float4 uC1;
    uniform float4 uC2;
    uniform float uIntensity;

    half4 main(float2 fragCoord) {
        float2 uv = fragCoord / max(uRes, float2(1.0));
        float aspect = uRes.x / max(uRes.y, 1.0);
        float t = uTime * 0.35;

        // Soft silk distortion inspired by AndroidPoet/mirage MeshGradient
        float2 p = uv;
        p.x += 0.045 * sin(t + p.y * 3.1) * cos(t * 0.6 + p.y * 2.2);
        p.y += 0.045 * cos(t * 0.8 + p.x * 2.7);

        float2 n1 = float2(0.5 + 0.28 * sin(t * 0.85), 0.22 + 0.14 * cos(t * 0.65));
        float2 n2 = float2(0.5 + 0.30 * cos(t * 0.72 + 1.8), 0.42 + 0.18 * sin(t * 0.55 + 1.1));

        float d1 = length(float2((p.x - n1.x) * aspect, p.y - n1.y));
        float d2 = length(float2((p.x - n2.x) * aspect, p.y - n2.y));

        float w1 = smoothstep(0.95, 0.0, d1);
        float w2 = smoothstep(0.88, 0.0, d2) * 0.72;

        float3 glow = (uC1.rgb * w1 + uC2.rgb * w2) / max(w1 + w2, 1.0);
        float mixAmt = clamp((w1 * 0.68 + w2 * 0.52) * uIntensity, 0.0, 0.44);
        float3 col = mix(uBase.rgb, glow, mixAmt);

        // Micro film-grain IGN dither eliminates 8-bit OLED gradient banding completely
        float ign = fract(52.9829189 * fract(dot(fragCoord, float2(0.06711056, 0.00583715)))) - 0.5;
        col = clamp(col + ign * (1.2 / 255.0), 0.0, 1.0);
        return half4(col, 1.0);
    }
"""

private const val MIRAGE_PULSING_RIM_AGSL = """
    uniform float2 uRes;
    uniform float uRadius;
    uniform float uBorderPx;
    uniform float uTime;
    uniform float uActive;
    uniform float4 uAccent;
    uniform float4 uRimBase;

    float sdRoundedBox(float2 p, float2 b, float r) {
        float2 q = abs(p) - b + r;
        return min(max(q.x, q.y), 0.0) + length(max(q, 0.0)) - r;
    }

    half4 main(float2 fragCoord) {
        float2 halfSize = uRes * 0.5;
        float2 p = fragCoord - halfSize;
        float r = min(uRadius, min(halfSize.x, halfSize.y));
        float d = sdRoundedBox(p, halfSize, r);

        if (d > 0.0 || d < -(uBorderPx * 2.8)) {
            return half4(0.0);
        }

        float edgeMask = 1.0 - smoothstep(0.0, uBorderPx * 1.9, -d);
        float angle = atan(p.y, p.x);

        // Dual orbiting specular spots + subtle acoustic heartbeat (adapted from Mirage PulsingBorder)
        float orbit1 = pow(0.5 + 0.5 * cos(angle - uTime * 1.35), 5.0);
        float orbit2 = pow(0.5 + 0.5 * cos(angle + uTime * 0.90 + 2.4), 6.0) * 0.65;
        float beat = 0.78 + 0.22 * pow(abs(sin(uTime * 1.9)), 6.0);

        float pulseMask = clamp((orbit1 + orbit2) * beat * uActive, 0.0, 1.0);
        float3 col = mix(uRimBase.rgb, uAccent.rgb, pulseMask * 0.85);
        float alpha = clamp((uRimBase.a * 0.52 + pulseMask * 0.62) * edgeMask, 0.0, 1.0);
        return half4(col * alpha, alpha);
    }
"""

private const val MIRAGE_SMOKE_RING_AGSL = """
    uniform float2 uRes;
    uniform float uTime;
    uniform float4 uColor;
    uniform float uEnergy;

    float hash21(float2 p) {
        p = fract(p * float2(123.34, 456.21));
        p += dot(p, p + 45.32);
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

    half4 main(float2 fragCoord) {
        float2 uv = (fragCoord - uRes * 0.5) / max(min(uRes.x, uRes.y) * 0.5, 1.0);
        float r = length(uv);
        float a = atan(uv.y, uv.x);

        float n = vnoise(float2(a * 2.4 + uTime * 0.45, r * 3.8 - uTime * 0.55));
        n += 0.5 * vnoise(float2(a * 5.0 - uTime * 0.65, r * 6.5 + uTime * 0.4));
        n *= 0.66;

        float displaced = r + (n - 0.5) * 0.16 * uEnergy;
        float ring = smoothstep(0.56, 0.84, displaced) * (1.0 - smoothstep(0.84, 1.04, displaced));
        float alpha = clamp(ring * 0.46 * uEnergy * uColor.a, 0.0, 0.55);
        return half4(uColor.rgb * alpha, alpha);
    }
"""

/**
 * Silky orbiting AGSL liquid color mesh backdrop (zero banding, pauses cleanly when paused).
 */
@Composable
fun MirageSilkBackdrop(
    primaryGlow: Color,
    secondaryGlow: Color,
    isPlaying: Boolean,
    enabled: Boolean,
    intensity: Float = 0.34f,
    modifier: Modifier = Modifier
) {
    val colors = LocalTakamuraColors.current
    val reducedMotion = LocalReducedMotion.current
    if (!enabled || intensity <= 0.01f) {
        Box(modifier = modifier.fillMaxSize().background(colors.background))
        return
    }

    var shaderTime by remember { mutableFloatStateOf(1.2f) }
    LaunchedEffect(isPlaying, reducedMotion) {
        if (!isPlaying || reducedMotion) return@LaunchedEffect
        var lastNs = 0L
        while (true) {
            withInfiniteAnimationFrameNanos { frameNs ->
                if (lastNs != 0L) {
                    val dt = (frameNs - lastNs) / 1_000_000_000f
                    shaderTime = (shaderTime + dt) % 600f
                }
                lastNs = frameNs
            }
        }
    }

    val effectiveIntensity = if (colors.isLight) intensity * 0.44f else intensity
    val shader = remember { RuntimeShader(MIRAGE_SILK_MESH_AGSL) }
    Box(
        modifier = modifier
            .fillMaxSize()
            .drawWithCache {
                val brush = ShaderBrush(shader)
                onDrawBehind {
                    shader.setFloatUniform("uRes", size.width.coerceAtLeast(1f), size.height.coerceAtLeast(1f))
                    shader.setFloatUniform("uTime", shaderTime)
                    shader.setFloatUniform("uBase", colors.background.red, colors.background.green, colors.background.blue, 1f)
                    shader.setFloatUniform("uC1", primaryGlow.red, primaryGlow.green, primaryGlow.blue, 1f)
                    shader.setFloatUniform("uC2", secondaryGlow.red, secondaryGlow.green, secondaryGlow.blue, 1f)
                    shader.setFloatUniform("uIntensity", effectiveIntensity)
                    drawRect(brush = brush)
                }
            }
    )
}

/**
 * Orbiting specular rim + acoustic heartbeat pulse around Floating Now Playing Island while playing.
 */
fun Modifier.miragePulsingRim(
    cornerRadius: Dp,
    isPlaying: Boolean,
    borderWidth: Dp = 1.4.dp
): Modifier = composed {
    val colors = LocalTakamuraColors.current
    val reducedMotion = LocalReducedMotion.current
    var time by remember { mutableFloatStateOf(0.5f) }

    val activeAmt by animateFloatAsState(
        targetValue = if (isPlaying && !reducedMotion) 1f else 0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "pulsingRimActive"
    )

    LaunchedEffect(isPlaying, reducedMotion) {
        if (!isPlaying || reducedMotion) return@LaunchedEffect
        var lastNs = 0L
        while (true) {
            withInfiniteAnimationFrameNanos { frameNs ->
                if (lastNs != 0L) {
                    val dt = (frameNs - lastNs) / 1_000_000_000f
                    time = (time + dt) % 600f
                }
                lastNs = frameNs
            }
        }
    }

    val rimBase = if (colors.isLight) Color(0xFF111114).copy(alpha = 0.24f) else Color.White.copy(alpha = 0.36f)
    val shader = remember { RuntimeShader(MIRAGE_PULSING_RIM_AGSL) }

    this.drawWithCache {
        val brush = ShaderBrush(shader)
        val radiusPx = cornerRadius.toPx()
        val borderPx = borderWidth.toPx()
        onDrawWithContent {
            drawContent()
            shader.setFloatUniform("uRes", size.width.coerceAtLeast(1f), size.height.coerceAtLeast(1f))
            shader.setFloatUniform("uRadius", radiusPx)
            shader.setFloatUniform("uBorderPx", borderPx)
            shader.setFloatUniform("uTime", time)
            shader.setFloatUniform("uActive", activeAmt)
            shader.setFloatUniform("uAccent", colors.accent.red, colors.accent.green, colors.accent.blue, 1f)
            shader.setFloatUniform("uRimBase", rimBase.red, rimBase.green, rimBase.blue, rimBase.alpha)
            drawRect(brush = brush)
        }
    }
}

/**
 * Swirling polar fBm smoke ring aura behind Turntable & Visualizer stages.
 */
@Composable
fun MirageSmokeAura(
    isPlaying: Boolean,
    color: Color = LocalTakamuraColors.current.accent,
    modifier: Modifier = Modifier
) {
    val reducedMotion = LocalReducedMotion.current
    if (reducedMotion) return

    var time by remember { mutableFloatStateOf(0f) }
    val energy by animateFloatAsState(
        targetValue = if (isPlaying) 1f else 0.15f,
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "smokeEnergy"
    )

    LaunchedEffect(isPlaying) {
        if (!isPlaying) return@LaunchedEffect
        var lastNs = 0L
        while (true) {
            withInfiniteAnimationFrameNanos { frameNs ->
                if (lastNs != 0L) {
                    val dt = (frameNs - lastNs) / 1_000_000_000f
                    time = (time + dt) % 600f
                }
                lastNs = frameNs
            }
        }
    }

    val shader = remember { RuntimeShader(MIRAGE_SMOKE_RING_AGSL) }
    Box(
        modifier = modifier.drawWithCache {
            val brush = ShaderBrush(shader)
            onDrawBehind {
                shader.setFloatUniform("uRes", size.width.coerceAtLeast(1f), size.height.coerceAtLeast(1f))
                shader.setFloatUniform("uTime", time)
                shader.setFloatUniform("uColor", color.red, color.green, color.blue, 1f)
                shader.setFloatUniform("uEnergy", energy)
                drawRect(brush = brush)
            }
        }
    )
}

/**
 * Glowing vermilion heart burst with expanding shockwave ring when double-tapping album art.
 */
@Composable
fun DoubleTapHeartBurstOverlay(
    triggerCount: Int,
    isLoved: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = LocalTakamuraColors.current
    val progress = remember { Animatable(0f) }

    LaunchedEffect(triggerCount) {
        if (triggerCount == 0) return@LaunchedEffect
        progress.snapTo(0.01f)
        progress.animateTo(1f, tween(durationMillis = 520, easing = FastOutSlowInEasing))
        progress.snapTo(0f)
    }

    val p = progress.value
    if (p <= 0.005f) return

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.size(140.dp)) {
            val ringR = size.minDimension * (0.20f + p * 0.34f)
            val ringAlpha = (1f - p) * (1f - p) * 0.72f
            drawCircle(
                color = (if (isLoved) colors.shuRed else Color.White).copy(alpha = ringAlpha),
                radius = ringR,
                style = Stroke(width = (3.dp.toPx() * (1f - p * 0.6f)).coerceAtLeast(0.8f))
            )
        }
        val scale = if (p < 0.35f) 0.55f + (p / 0.35f) * 0.65f else 1.2f - ((p - 0.35f) / 0.65f) * 0.25f
        val alpha = if (p < 0.6f) 1f else ((1f - p) / 0.4f).coerceIn(0f, 1f)
        Icon(
            imageVector = if (isLoved) {
                androidx.compose.material.icons.Icons.Rounded.Favorite
            } else {
                androidx.compose.material.icons.Icons.Rounded.FavoriteBorder
            },
            contentDescription = null,
            tint = if (isLoved) colors.shuRed else Color.White,
            modifier = Modifier
                .size(64.dp)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    this.alpha = alpha
                }
        )
    }
}

/**
 * Crisp spring-reveal floating Scroll-to-Top button for long music lists.
 */
@Composable
fun ScrollToTopCapsule(
    visible: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalTakamuraColors.current
    androidx.compose.animation.AnimatedVisibility(
        visible = visible,
        enter = scaleIn(initialScale = 0.7f, animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 700f)) + fadeIn(tween(150)),
        exit = scaleOut(targetScale = 0.7f, animationSpec = tween(120)) + fadeOut(tween(110)),
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .size(TakamuraTouch.min)
                .clip(CircleShape)
                .background(colors.surfaceElevated.copy(alpha = 0.92f))
                .liquidGlassSurface(cornerRadius = 24.dp, rimWidth = 1.25.dp)
                .bouncingClickable(scaleDown = 0.90f, onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = KeyboardArrowUpIcon,
                contentDescription = "Scroll to top",
                tint = colors.textPrimary,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

private val KeyboardArrowUpIcon = Icons.Rounded.KeyboardArrowUp

// =========================================================================================
// 10. MIYABI FLOWING SILK RIBBON AGSL SHADER (4th Live Visual Stage Mode: "Aurora · 絹波")
// =========================================================================================

private const val MIYABI_FLOW_RIBBON_AGSL = """
    uniform float2 uRes;
    uniform float uTime;
    uniform float4 uBase;
    uniform float4 uAccent;
    uniform float4 uSecondary;
    uniform float uEnergy;

    half4 main(float2 fragCoord) {
        float2 uv = fragCoord / max(uRes, float2(1.0));
        float x = uv.x * 2.0 - 1.0;
        float y = uv.y * 2.0 - 1.0;
        float t = uTime * 1.15;

        float3 col = uBase.rgb;
        float totalGlow = 0.0;

        // 4 undulating Japanese silk acoustic ribbons
        for (int i = 0; i < 4; i++) {
            float fi = float(i);
            float freq = 1.8 + fi * 0.62;
            float speed = 0.85 + fi * 0.28;
            float amp = (0.14 + 0.06 * sin(t * 0.7 + fi)) * (0.35 + 0.65 * uEnergy);
            float waveY = sin(x * freq + t * speed + fi * 1.45) * amp
                        + cos(x * (freq * 1.7) - t * (speed * 0.7)) * (amp * 0.42);
            float centerShift = (fi - 1.5) * 0.14;
            float dist = abs(y - (waveY + centerShift));

            float core = smoothstep(0.032, 0.0, dist);
            float halo = smoothstep(0.24, 0.0, dist) * 0.42;

            float3 ribbonCol = mix(uAccent.rgb, uSecondary.rgb, fi / 3.0);
            col += ribbonCol * (core * 0.85 + halo) * (0.45 + 0.55 * uEnergy);
            totalGlow += core + halo;
        }

        // Subtle horizontal vignette fade at left/right edges
        float edgeFade = smoothstep(1.0, 0.65, abs(x));
        col = mix(uBase.rgb, clamp(col, 0.0, 1.0), edgeFade);

        // IGN dither prevents 8-bit OLED banding
        float ign = fract(52.9829189 * fract(dot(fragCoord, float2(0.06711056, 0.00583715)))) - 0.5;
        col = clamp(col + ign * (1.2 / 255.0), 0.0, 1.0);
        return half4(col, 1.0);
    }
"""

@Composable
fun MiyabiFlowRibbonStage(
    isPlaying: Boolean,
    primaryColor: Color = LocalTakamuraColors.current.accent,
    secondaryColor: Color = LocalTakamuraColors.current.accentSecondary,
    modifier: Modifier = Modifier
) {
    val colors = LocalTakamuraColors.current
    val reducedMotion = LocalReducedMotion.current
    var time by remember { mutableFloatStateOf(0.8f) }

    val energy by animateFloatAsState(
        targetValue = if (isPlaying) 1f else 0.22f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessLow),
        label = "ribbonEnergy"
    )

    LaunchedEffect(isPlaying, reducedMotion) {
        if (!isPlaying || reducedMotion) return@LaunchedEffect
        var lastNs = 0L
        while (true) {
            withInfiniteAnimationFrameNanos { frameNs ->
                if (lastNs != 0L) {
                    val dt = (frameNs - lastNs) / 1_000_000_000f
                    time = (time + dt) % 600f
                }
                lastNs = frameNs
            }
        }
    }

    val shader = remember { RuntimeShader(MIYABI_FLOW_RIBBON_AGSL) }
    val baseFill = if (colors.isLight) colors.surface else Color(0xFF0A0A0E)
    Box(
        modifier = modifier.drawWithCache {
            val brush = ShaderBrush(shader)
            onDrawBehind {
                shader.setFloatUniform("uRes", size.width.coerceAtLeast(1f), size.height.coerceAtLeast(1f))
                shader.setFloatUniform("uTime", time)
                shader.setFloatUniform("uBase", baseFill.red, baseFill.green, baseFill.blue, 1f)
                shader.setFloatUniform("uAccent", primaryColor.red, primaryColor.green, primaryColor.blue, 1f)
                shader.setFloatUniform("uSecondary", secondaryColor.red, secondaryColor.green, secondaryColor.blue, 1f)
                shader.setFloatUniform("uEnergy", energy)
                drawRect(brush = brush)
            }
        }
    )
}

// =========================================================================================
// 11. STUDIO WAVEFORM SCRUBBER (56 Deterministic Per-Track Organic Waveform Bars)
// =========================================================================================

@Composable
fun StudioWaveformScrubber(
    trackId: Long,
    positionMs: Long,
    durationMs: Long,
    isPlaying: Boolean,
    loopPointAMs: Long? = null,
    loopPointBMs: Long? = null,
    onSeekFraction: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalTakamuraColors.current
    val reducedMotion = LocalReducedMotion.current
    val view = LocalView.current
    val density = LocalDensity.current

    var isScrubbing by remember { mutableStateOf(false) }
    var isFineScrub by remember { mutableStateOf(false) }
    var scrubFraction by remember { mutableFloatStateOf(0f) }
    var dragStartY by remember { mutableFloatStateOf(0f) }
    var trackWidthPx by remember { mutableFloatStateOf(1f) }
    var bubbleWidthPx by remember { mutableIntStateOf(0) }
    var lastHapticStep by remember { mutableIntStateOf(-1) }
    val fineThresholdPx = with(density) { -36.dp.toPx() }

    // Deterministic organic waveform profile uniquely shaped per trackId (zero per-frame alloc)
    val bars = remember(trackId) {
        val count = 56
        FloatArray(count) { i ->
            val t = i.toFloat() / count.toFloat()
            val envelope = sin(t * PI).toFloat().coerceIn(0.25f, 1f)
            val hash = ((trackId * 1103515245L + i * 12345L) xor (i * 2654435761L))
            val n1 = ((hash ushr 16) and 0xFFL) / 255f
            val n2 = (sin(i * 0.48 + (trackId % 19) * 0.7) * 0.5 + 0.5).toFloat()
            (0.20f + (n1 * 0.52f + n2 * 0.48f) * 0.78f * envelope).coerceIn(0.16f, 1.0f)
        }
    }

    val safeDur = durationMs.coerceAtLeast(1L)
    val liveFraction = (positionMs.toFloat() / safeDur.toFloat()).coerceIn(0f, 1f)
    val displayFraction = if (isScrubbing) scrubFraction else liveFraction

    val pulsePhase = if (isPlaying && !reducedMotion && !isScrubbing) {
        val inf = rememberInfiniteTransition(label = "wfPulse")
        val p by inf.animateFloat(
            initialValue = 0f,
            targetValue = (PI * 2.0).toFloat(),
            animationSpec = infiniteRepeatable(tween(1400, easing = LinearEasing), RepeatMode.Restart),
            label = "wfP"
        )
        p
    } else {
        0f
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .pointerInput(durationMs) {
                detectTapGestures { offset ->
                    val frac = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    onSeekFraction(frac)
                }
            }
            .pointerInput(durationMs, fineThresholdPx) {
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        isScrubbing = true
                        isFineScrub = false
                        dragStartY = offset.y
                        scrubFraction = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                        lastHapticStep = (scrubFraction * 24).toInt()
                    },
                    onHorizontalDrag = { change, dragAmount ->
                        change.consume()
                        val dragY = change.position.y - dragStartY
                        val nowFine = dragY < fineThresholdPx
                        if (nowFine != isFineScrub) {
                            isFineScrub = nowFine
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        }
                        val widthPx = size.width.coerceAtLeast(1).toFloat()
                        val speed = if (nowFine) 0.35f else 1.0f
                        val frac = (scrubFraction + (dragAmount / widthPx) * speed).coerceIn(0f, 1f)
                        scrubFraction = frac
                        val stepScale = if (nowFine) 64 else 24
                        val step = (frac * stepScale).toInt()
                        if (step != lastHapticStep) {
                            lastHapticStep = step
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        }
                    },
                    onDragEnd = {
                        onSeekFraction(scrubFraction)
                        isScrubbing = false
                        isFineScrub = false
                    },
                    onDragCancel = {
                        isScrubbing = false
                        isFineScrub = false
                    }
                )
            }
    ) {
        // Dedicated top header lane: prevents negative-Y overlap & clips-free at LARGE font scale
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 24.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            if (isScrubbing) {
                val previewMs = (scrubFraction * safeDur).toLong()
                val formatted = formatDuration(previewMs)
                val tooltipText = if (isFineScrub) "0.35× FINE · $formatted" else formatted
                val xPx = (scrubFraction * trackWidthPx).toInt()
                val maxBubbleX = (trackWidthPx.toInt() - bubbleWidthPx).coerceAtLeast(0)
                val bubbleX = (xPx - bubbleWidthPx / 2).coerceIn(0, maxBubbleX)

                Box(
                    modifier = Modifier
                        .offset { IntOffset(bubbleX, 0) }
                        .wrapContentWidth(unbounded = false)
                        .onSizeChanged { bubbleWidthPx = it.width }
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (isFineScrub) colors.accent else colors.primaryButton)
                        .padding(horizontal = 8.dp, vertical = 2.5.dp)
                ) {
                    Text(
                        text = tooltipText,
                        color = if (isFineScrub) colors.onAccent else colors.onPrimaryButton,
                        fontSize = 11.sp,
                        fontFamily = TakamuraMonoFont,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(36.dp)
                .onSizeChanged { trackWidthPx = it.width.toFloat().coerceAtLeast(1f) }
        ) {
            val count = bars.size
            val gap = 2.2.dp.toPx()
            val barW = ((size.width - gap * (count - 1)) / count).coerceAtLeast(1.8f)
            val cy = size.height * 0.5f
            val activeBarFloat = displayFraction * count

            val loopAFrac = loopPointAMs?.let { (it.toFloat() / safeDur.toFloat()).coerceIn(0f, 1f) }
            val loopBFrac = loopPointBMs?.let { (it.toFloat() / safeDur.toFloat()).coerceIn(0f, 1f) }

            for (i in 0 until count) {
                val barFrac = (i + 0.5f) / count.toFloat()
                val played = i < activeBarFloat
                val nearPlayhead = abs(i - activeBarFloat) < 1.8f && isPlaying && !reducedMotion
                val boost = if (nearPlayhead) 1f + 0.14f * ((sin(pulsePhase + i) + 1f) * 0.5f) else 1f
                val h = (size.height * 0.86f * bars[i] * boost).coerceIn(4.dp.toPx(), size.height)

                val inLoop = loopAFrac != null && loopBFrac != null && loopBFrac > loopAFrac &&
                    barFrac in loopAFrac..loopBFrac

                val col = when {
                    inLoop && played -> colors.emerald
                    inLoop -> colors.emerald.copy(alpha = 0.42f)
                    played -> colors.accent
                    else -> colors.trackRail
                }

                val x = i * (barW + gap)
                drawRoundRect(
                    color = col,
                    topLeft = Offset(x, cy - h * 0.5f),
                    size = Size(barW, h),
                    cornerRadius = CornerRadius(barW / 2f, barW / 2f)
                )
            }

            // Crisp playhead needle
            val playX = (displayFraction * size.width).coerceIn(2f, size.width - 2f)
            drawLine(
                color = if (isFineScrub) colors.accent else colors.textPrimary,
                start = Offset(playX, 1.dp.toPx()),
                end = Offset(playX, size.height - 1.dp.toPx()),
                strokeWidth = if (isScrubbing) 2.6.dp.toPx() else 1.8.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
    }
}

// =========================================================================================
// 12. ANIMATED RADIAL CODEC DONUT CHART (For Kiroku Listening Insights)
// =========================================================================================

@Composable
fun AnimatedCodecDonut(
    losslessFraction: Float,
    modifier: Modifier = Modifier
) {
    val colors = LocalTakamuraColors.current
    val reducedMotion = LocalReducedMotion.current
    val sweepAnim = remember { Animatable(if (reducedMotion) 1f else 0f) }

    LaunchedEffect(losslessFraction) {
        if (!reducedMotion) {
            sweepAnim.snapTo(0f)
            sweepAnim.animateTo(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessLow)
            )
        } else {
            sweepAnim.snapTo(1f)
        }
    }

    val safeFrac = losslessFraction.coerceIn(0f, 1f)
    Canvas(modifier = modifier) {
        val stroke = 9.dp.toPx()
        val inset = stroke / 2f + 2.dp.toPx()
        val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
        val topLeft = Offset(inset, inset)

        drawArc(
            color = colors.trackRail,
            startAngle = -90f,
            sweepAngle = 360f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = stroke, cap = StrokeCap.Round)
        )

        val p = sweepAnim.value
        val lossySweep = (1f - safeFrac) * 360f * p
        val losslessSweep = safeFrac * 360f * p

        if (lossySweep > 1f) {
            drawArc(
                color = colors.accent.copy(alpha = 0.75f),
                startAngle = -90f + losslessSweep,
                sweepAngle = lossySweep,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
        }
        if (losslessSweep > 1f) {
            drawArc(
                color = colors.emerald,
                startAngle = -90f,
                sweepAngle = losslessSweep,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
        }
    }
}


