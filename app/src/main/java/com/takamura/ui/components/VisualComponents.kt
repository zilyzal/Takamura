package com.takamura.ui.components

import android.graphics.RuntimeShader
import android.net.Uri
import android.view.HapticFeedbackConstants
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.withInfiniteAnimationFrameNanos
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.ripple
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.takamura.data.artwork.ArtworkEngine
import com.takamura.domain.model.formatDuration
import com.takamura.ui.theme.LocalArtworkEngine
import com.takamura.ui.theme.LocalReducedMotion
import com.takamura.ui.theme.LocalTakamuraColors
import com.takamura.ui.theme.TakamuraMonoFont
import com.takamura.ui.theme.TakamuraRadius
import com.takamura.ui.theme.TakamuraTouch
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private const val SUMI_RADIAL_AURA_AGSL = """
    uniform float2 uRes;
    uniform float4 uBase;
    uniform float4 uGlow;
    uniform float uIntensity;

    half4 main(float2 fragCoord) {
        float2 uv = fragCoord / max(uRes, float2(1.0, 1.0));
        float aspect = uRes.x / max(uRes.y, 1.0);
        float2 p = float2((uv.x - 0.5) * aspect, (uv.y - 0.14) * 1.15);
        float radial = smoothstep(0.92, 0.0, length(p)) * uIntensity;
        float4 col = mix(uBase, uGlow, clamp(radial, 0.0, 0.40));
        float ign = fract(52.9829189 * fract(dot(fragCoord, float2(0.06711056, 0.00583715)))) - 0.5;
        col.rgb = clamp(col.rgb + ign * (1.0 / 255.0), 0.0, 1.0);
        return half4(col.rgb, 1.0);
    }
"""

/**
 * UI/UX Pro Max Tactile Clickable:
 * - Immediate bounded Material ripple state-layer feedback (<100ms)
 * - Subtle GPU-only press scale (zero layout shift; automatically honors system Reduced Motion)
 * - Semantic accessibility Role support
 */
fun Modifier.bouncingClickable(
    scaleDown: Float = 0.97f,
    haptic: Boolean = true,
    enabled: Boolean = true,
    role: Role = Role.Button,
    onClick: () -> Unit
): Modifier = composed {
    val view = LocalView.current
    val reducedMotion = LocalReducedMotion.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled && !reducedMotion) scaleDown else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "tapScale"
    )
    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clickable(
            interactionSource = interactionSource,
            indication = ripple(bounded = true),
            enabled = enabled,
            role = role
        ) {
            if (haptic) view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
            onClick()
        }
}

@Composable
fun SumiCanvasBackdrop(
    glowColor: Color,
    enabled: Boolean,
    intensity: Float = 0.28f,
    modifier: Modifier = Modifier
) {
    val colors = LocalTakamuraColors.current
    if (!enabled || intensity <= 0.01f) {
        Box(modifier = modifier.fillMaxSize().background(colors.background))
        return
    }

    val effectiveIntensity = if (colors.isLight) intensity * 0.45f else intensity
    val shader = remember { RuntimeShader(SUMI_RADIAL_AURA_AGSL) }
    Box(
        modifier = modifier
            .fillMaxSize()
            .drawWithCache {
                val brush = ShaderBrush(shader)
                onDrawBehind {
                    shader.setFloatUniform("uRes", size.width, size.height)
                    shader.setFloatUniform("uBase", colors.background.red, colors.background.green, colors.background.blue, 1f)
                    shader.setFloatUniform("uGlow", glowColor.red, glowColor.green, glowColor.blue, 1f)
                    shader.setFloatUniform("uIntensity", effectiveIntensity)
                    drawRect(brush = brush)
                }
            }
    )
}

@Composable
fun SumiCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(TakamuraRadius.md),
    elevated: Boolean = false,
    accentBorder: Boolean = false,
    content: @Composable BoxScope.() -> Unit
) {
    val colors = LocalTakamuraColors.current
    val fill = if (elevated) colors.surfaceElevated else colors.surface
    val borderColor = if (accentBorder) colors.accent.copy(alpha = 0.65f) else colors.hairline

    Box(
        modifier = modifier
            .clip(shape)
            .background(fill)
            .border(width = 0.7.dp, color = borderColor, shape = shape),
        content = content
    )
}

@Composable
fun HairlineDivider(modifier: Modifier = Modifier) {
    HorizontalDivider(
        modifier = modifier,
        thickness = 0.6.dp,
        color = LocalTakamuraColors.current.hairline
    )
}

@Composable
fun MinimalistSleevePlaceholder(
    labelText: String,
    modifier: Modifier = Modifier
) {
    val colors = LocalTakamuraColors.current
    Box(
        modifier = modifier
            .background(colors.surfaceElevated)
            .border(0.6.dp, colors.hairline),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.MusicNote,
            contentDescription = labelText,
            tint = colors.textMuted,
            modifier = Modifier.size(22.dp)
        )
    }
}

@Composable
fun AlbumArtImage(
    albumId: Long,
    trackId: Long = 0L,
    trackUri: Uri? = null,
    artworkUri: Uri? = null,
    filePath: String = "",
    contentDescription: String,
    heroQuality: Boolean = false,
    cornerRadius: Dp = TakamuraRadius.sm,
    shape: Shape = RoundedCornerShape(cornerRadius),
    modifier: Modifier = Modifier
) {
    val colors = LocalTakamuraColors.current
    val engine = LocalArtworkEngine.current
    val bucket = if (heroQuality) ArtworkEngine.Bucket.HERO else ArtworkEngine.Bucket.THUMB
    val identityId = if (albumId > 0L) albumId else trackId

    var bitmap by remember(albumId, trackId, bucket) {
        val instant = engine?.peekMemory(albumId, trackId, bucket)
            ?: if (heroQuality) engine?.peekMemory(albumId, trackId, ArtworkEngine.Bucket.THUMB) else null
        mutableStateOf(instant)
    }

    LaunchedEffect(albumId, trackId, trackUri, artworkUri, filePath, bucket, engine) {
        if (engine == null) return@LaunchedEffect
        val memHit = engine.peekMemory(albumId, trackId, bucket)
        if (memHit != null) {
            bitmap = memHit
            return@LaunchedEffect
        }
        if (identityId != 0L && engine.isKnownMissing(identityId)) {
            bitmap = null
            return@LaunchedEffect
        }
        val loaded = engine.loadArtwork(
            albumId = albumId,
            trackId = trackId,
            trackUri = trackUri,
            albumArtUri = artworkUri,
            filePath = filePath,
            bucket = bucket
        )
        if (loaded != null) {
            bitmap = loaded
        } else if (bitmap == null) {
            bitmap = null
        }
    }

    val outlineColor = if (colors.isLight) Color.Black.copy(alpha = 0.10f) else Color.White.copy(alpha = 0.10f)

    Box(
        modifier = modifier
            .clip(shape)
            .background(colors.surfaceElevated)
            .border(width = 0.7.dp, color = outlineColor, shape = shape),
        contentAlignment = Alignment.Center
    ) {
        val currentBmp = bitmap
        if (currentBmp != null) {
            Image(
                bitmap = currentBmp,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            MinimalistSleevePlaceholder(
                labelText = contentDescription,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
fun MinimalVinylDisc(
    albumId: Long,
    trackId: Long,
    trackUri: Uri?,
    artworkUri: Uri?,
    filePath: String,
    contentDescription: String,
    isPlaying: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = LocalTakamuraColors.current
    val reducedMotion = LocalReducedMotion.current
    var angleDeg by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(isPlaying, reducedMotion) {
        if (!isPlaying || reducedMotion) return@LaunchedEffect
        var lastNs = 0L
        while (true) {
            withInfiniteAnimationFrameNanos { frameNs ->
                if (lastNs != 0L) {
                    val dt = (frameNs - lastNs) / 1_000_000_000f
                    angleDeg = (angleDeg + dt * 42f) % 360f
                }
                lastNs = frameNs
            }
        }
    }

    Box(
        modifier = modifier.graphicsLayer { rotationZ = angleDeg },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val r = size.minDimension / 2f
            val c = center
            drawCircle(color = Color(0xFF101014), radius = r, center = c)

            val grooveCount = 16
            for (i in 1..grooveCount) {
                val frac = 0.44f + (i.toFloat() / grooveCount) * 0.53f
                drawCircle(
                    color = Color.White.copy(alpha = if (i % 4 == 0) 0.08f else 0.03f),
                    radius = r * frac,
                    center = c,
                    style = Stroke(width = 0.6.dp.toPx())
                )
            }

            drawArc(
                brush = Brush.sweepGradient(
                    0.0f to Color.Transparent,
                    0.10f to Color.White.copy(alpha = 0.11f),
                    0.22f to Color.Transparent,
                    0.52f to Color.Transparent,
                    0.62f to Color.White.copy(alpha = 0.08f),
                    0.74f to Color.Transparent,
                    1.0f to Color.Transparent
                ),
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                style = Stroke(width = r * 0.48f)
            )

            drawCircle(
                color = Color.White.copy(alpha = 0.18f),
                radius = r - 0.8.dp.toPx(),
                center = c,
                style = Stroke(width = 0.8.dp.toPx())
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
                .fillMaxSize(0.46f)
                .border(1.dp, Color.White.copy(alpha = 0.24f), CircleShape)
        )

        Canvas(modifier = Modifier.size(14.dp)) {
            drawCircle(color = Color(0xFF0A0A0D), radius = size.minDimension / 2f)
            drawCircle(color = colors.accent, radius = size.minDimension * 0.24f)
        }
    }
}

/**
 * Full 48dp Android touch-target Heart Button honoring Reduced Motion.
 */
@Composable
fun HeartBurstButton(
    isFavorite: Boolean,
    onClick: () -> Unit,
    iconSize: Dp = 20.dp,
    modifier: Modifier = Modifier
) {
    val colors = LocalTakamuraColors.current
    val reducedMotion = LocalReducedMotion.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val burstProgress = remember { Animatable(0f) }
    val popScale = remember { Animatable(1f) }
    val tint by animateColorAsState(
        targetValue = if (isFavorite) colors.shuRed else colors.textSecondary,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "heartTint"
    )

    Box(
        modifier = modifier
            .size(TakamuraTouch.min)
            .clip(CircleShape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = true),
                role = Role.Button
            ) {
                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                val becomingFav = !isFavorite
                onClick()
                if (!reducedMotion) {
                    scope.launch {
                        popScale.snapTo(if (becomingFav) 0.80f else 0.90f)
                        popScale.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
                    }
                    if (becomingFav) {
                        scope.launch {
                            burstProgress.snapTo(0f)
                            burstProgress.animateTo(1f, tween(340, easing = FastOutSlowInEasing))
                            burstProgress.snapTo(0f)
                        }
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        if (burstProgress.value > 0.01f) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val p = burstProgress.value
                val alpha = (1f - p).coerceIn(0f, 1f)
                val maxR = size.minDimension * 0.44f
                for (i in 0 until 6) {
                    val angle = (i * 60f) * (PI / 180.0)
                    val dist = maxR * (0.35f + p * 0.65f)
                    drawCircle(
                        color = colors.shuRed.copy(alpha = alpha),
                        radius = (2.2.dp.toPx() * (1f - p * 0.6f)).coerceAtLeast(0.6f),
                        center = Offset(
                            center.x + (cos(angle) * dist).toFloat(),
                            center.y + (sin(angle) * dist).toFloat()
                        )
                    )
                }
            }
        }
        Icon(
            imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
            contentDescription = if (isFavorite) "Remove from loved" else "Add to loved",
            tint = tint,
            modifier = Modifier
                .size(iconSize)
                .graphicsLayer {
                    scaleX = popScale.value
                    scaleY = popScale.value
                }
        )
    }
}

@Composable
fun PrecisionWaveScrubber(
    positionMs: Long,
    durationMs: Long,
    isPlaying: Boolean,
    wavyEnabled: Boolean,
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
    var scrubFraction by remember { mutableFloatStateOf(0f) }
    var trackWidthPx by remember { mutableFloatStateOf(1f) }
    var lastHapticStep by remember { mutableIntStateOf(-1) }

    val safeDur = durationMs.coerceAtLeast(1L)
    val liveFraction = (positionMs.toFloat() / safeDur.toFloat()).coerceIn(0f, 1f)
    val displayFraction = if (isScrubbing) scrubFraction else liveFraction
    val allowWave = wavyEnabled && !reducedMotion

    val waveAmp by animateFloatAsState(
        targetValue = if (allowWave && isPlaying && !isScrubbing) 1f else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "waveAmp"
    )

    val phase = if (allowWave && isPlaying) {
        val inf = rememberInfiniteTransition(label = "wavePhase")
        val p by inf.animateFloat(
            initialValue = 0f,
            targetValue = (PI * 2.0).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1600, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "phase"
        )
        p
    } else {
        0f
    }

    val thumbRadiusDp by animateDpAsState(
        targetValue = if (isScrubbing) 8.dp else 5.dp,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium),
        label = "thumbRadius"
    )

    val wavePath = remember { Path() }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(TakamuraTouch.min)
            .pointerInput(durationMs) {
                detectTapGestures { offset ->
                    val frac = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    onSeekFraction(frac)
                }
            }
            .pointerInput(durationMs) {
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        isScrubbing = true
                        scrubFraction = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                        lastHapticStep = (scrubFraction * 20).toInt()
                    },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        val frac = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                        scrubFraction = frac
                        val step = (frac * 20).toInt()
                        if (step != lastHapticStep) {
                            lastHapticStep = step
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        }
                    },
                    onDragEnd = {
                        onSeekFraction(scrubFraction)
                        isScrubbing = false
                    },
                    onDragCancel = { isScrubbing = false }
                )
            }
    ) {
        if (isScrubbing) {
            val previewMs = (scrubFraction * safeDur).toLong()
            val xPx = (scrubFraction * trackWidthPx).roundToInt()
            val bubbleOffsetX = (xPx - with(density) { 26.dp.roundToPx() })
                .coerceIn(0, (trackWidthPx - with(density) { 54.dp.toPx() }).roundToInt().coerceAtLeast(0))
            Box(
                modifier = Modifier
                    .offset { IntOffset(bubbleOffsetX, -with(density) { 6.dp.roundToPx() }) }
                    .clip(RoundedCornerShape(6.dp))
                    .background(colors.primaryButton)
                    .padding(horizontal = 8.dp, vertical = 2.5.dp)
            ) {
                Text(
                    text = formatDuration(previewMs),
                    color = colors.onPrimaryButton,
                    fontSize = 11.sp,
                    fontFamily = TakamuraMonoFont,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(32.dp)
                .align(Alignment.BottomCenter)
        ) {
            trackWidthPx = size.width.coerceAtLeast(1f)
            val cy = size.height / 2f
            val pad = 6.dp.toPx()
            val usableW = (size.width - pad * 2f).coerceAtLeast(1f)
            val activeX = pad + usableW * displayFraction

            drawLine(
                color = colors.trackRail,
                start = Offset(pad, cy),
                end = Offset(size.width - pad, cy),
                strokeWidth = 3.dp.toPx(),
                cap = StrokeCap.Round
            )

            if (loopPointAMs != null) {
                val fracA = (loopPointAMs.toFloat() / safeDur.toFloat()).coerceIn(0f, 1f)
                val xA = pad + usableW * fracA
                if (loopPointBMs != null && loopPointBMs > loopPointAMs) {
                    val fracB = (loopPointBMs.toFloat() / safeDur.toFloat()).coerceIn(0f, 1f)
                    val xB = pad + usableW * fracB
                    drawLine(
                        color = colors.emerald.copy(alpha = 0.45f),
                        start = Offset(xA, cy),
                        end = Offset(xB, cy),
                        strokeWidth = 7.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = colors.emerald,
                        start = Offset(xB, cy - 7.dp.toPx()),
                        end = Offset(xB, cy + 7.dp.toPx()),
                        strokeWidth = 2.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
                drawLine(
                    color = colors.emerald,
                    start = Offset(xA, cy - 7.dp.toPx()),
                    end = Offset(xA, cy + 7.dp.toPx()),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            val playedLen = (activeX - pad).coerceAtLeast(0f)
            if (playedLen > 1f) {
                val ampPx = 2.8.dp.toPx() * waveAmp
                if (ampPx > 0.25f) {
                    wavePath.reset()
                    val stepPx = 3.5.dp.toPx()
                    val wavelengthPx = 24.dp.toPx()
                    var x = 0f
                    wavePath.moveTo(pad, cy)
                    while (x <= playedLen) {
                        val edgeFade = ((x / 16f).coerceIn(0f, 1f)) * (((playedLen - x) / 14f).coerceIn(0f, 1f))
                        val y = cy + sin((x / wavelengthPx) * (2f * PI.toFloat()) - phase) * ampPx * edgeFade
                        wavePath.lineTo(pad + x, y)
                        x += stepPx
                    }
                    wavePath.lineTo(activeX, cy)
                    drawPath(
                        path = wavePath,
                        color = colors.accent,
                        style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                    )
                } else {
                    drawLine(
                        color = colors.accent,
                        start = Offset(pad, cy),
                        end = Offset(activeX, cy),
                        strokeWidth = 3.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }

            drawCircle(
                color = colors.textPrimary,
                radius = thumbRadiusDp.toPx(),
                center = Offset(activeX, cy)
            )
        }
    }
}

@Composable
fun AnimatedSpectrumBars(
    isPlaying: Boolean,
    color: Color = LocalTakamuraColors.current.accent,
    modifier: Modifier = Modifier
) {
    val reducedMotion = LocalReducedMotion.current
    val activeAnim = isPlaying && !reducedMotion
    val t = if (activeAnim) {
        val inf = rememberInfiniteTransition(label = "specBars")
        val v by inf.animateFloat(
            initialValue = 0f,
            targetValue = (PI * 2.0).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 820, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "specPhase"
        )
        v
    } else {
        0f
    }

    Canvas(modifier = modifier.size(16.dp)) {
        val barCount = 3
        val gap = 2.dp.toPx()
        val barW = (size.width - gap * (barCount - 1)) / barCount
        val phases = floatArrayOf(0f, 1.9f, 3.6f)

        for (i in 0 until barCount) {
            val hFrac = if (activeAnim) {
                0.28f + 0.68f * ((sin(t + phases[i]) + 1f) * 0.5f)
            } else {
                if (i == 1) 0.62f else 0.34f
            }
            val bh = size.height * hFrac
            drawRoundRect(
                color = color,
                topLeft = Offset(i * (barW + gap), size.height - bh),
                size = Size(barW, bh),
                cornerRadius = CornerRadius(barW / 2f, barW / 2f)
            )
        }
    }
}

@Composable
fun TakamuraSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalTakamuraColors.current
    val view = LocalView.current
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 20.dp else 2.dp,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium),
        label = "switchOffset"
    )
    val trackColor by animateColorAsState(
        targetValue = if (checked) colors.accent else colors.subtleSurface,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "switchTrack"
    )

    Box(
        modifier = modifier
            .height(TakamuraTouch.compact)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Switch
            ) {
                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                onCheckedChange(!checked)
            },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .width(46.dp)
                .height(26.dp)
                .clip(CircleShape)
                .background(trackColor)
                .border(
                    width = 0.7.dp,
                    color = if (checked) colors.accent else colors.hairline,
                    shape = CircleShape
                )
                .padding(2.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Box(
                modifier = Modifier
                    .offset(x = thumbOffset)
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(if (checked) colors.onAccent else colors.textPrimary)
            )
        }
    }
}

@Composable
fun StudioRotaryKnob(
    label: String,
    valueText: String,
    fraction: Float,
    accentColor: Color,
    onFractionChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalTakamuraColors.current
    val view = LocalView.current
    var lastHapticTick by remember { mutableIntStateOf(-1) }

    Box(
        modifier = modifier
            .size(112.dp)
            .pointerInput(Unit) {
                detectDragGestures { change, _ ->
                    change.consume()
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val dx = change.position.x - cx
                    val dy = change.position.y - cy
                    var deg = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat()
                    if (deg < 0f) deg += 360f
                    val mapped = when {
                        deg in 135f..360f -> (deg - 135f) / 270f
                        deg in 0f..45f -> (deg + 225f) / 270f
                        deg < 90f -> 1f
                        else -> 0f
                    }.coerceIn(0f, 1f)
                    val tick = (mapped * 12).roundToInt()
                    if (tick != lastHapticTick) {
                        lastHapticTick = tick
                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    }
                    onFractionChange(mapped)
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = 4.5.dp.toPx()
            val pad = 9.dp.toPx()
            val arcSize = Size(size.width - pad * 2f, size.height - pad * 2f)
            val topLeft = Offset(pad, pad)

            drawArc(
                color = colors.trackRail,
                startAngle = 135f,
                sweepAngle = 270f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
            if (fraction > 0.01f) {
                drawArc(
                    color = accentColor,
                    startAngle = 135f,
                    sweepAngle = 270f * fraction.coerceIn(0f, 1f),
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
            }
            drawCircle(color = colors.surfaceElevated, radius = size.minDimension * 0.30f)
            drawCircle(color = colors.hairline, radius = size.minDimension * 0.30f, style = Stroke(width = 0.7.dp.toPx()))
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = valueText,
                color = colors.textPrimary,
                fontFamily = TakamuraMonoFont,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = label,
                color = colors.textMuted,
                fontFamily = TakamuraMonoFont,
                fontSize = 10.sp
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TakamuraBottomSheet(
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = LocalTakamuraColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.sheetBackground,
        contentColor = colors.textPrimary,
        shape = RoundedCornerShape(topStart = TakamuraRadius.sheet, topEnd = TakamuraRadius.sheet),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 12.dp, bottom = 8.dp)
                    .width(36.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(colors.trackRail)
            )
        },
        content = content
    )
}
