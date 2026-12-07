package com.takamura.ui.components

import android.graphics.RuntimeShader
import android.net.Uri
import android.view.HapticFeedbackConstants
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
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.takamura.ui.theme.LocalTakamuraColors
import kotlin.math.PI
import kotlin.math.sin

// Mali-G57 MC2 optimized lightweight 2-octave AGSL fluid mesh (<0.4ms/frame at 120Hz)
private const val TAKAMURA_FLUID_AGSL = """
    uniform float2 uRes;
    uniform float uTime;
    uniform float4 uBase;
    uniform float4 uColA;
    uniform float4 uColB;
    uniform float4 uGlow;
    uniform float uIntensity;

    half4 main(float2 fragCoord) {
        float2 uv = fragCoord / max(uRes, float2(1.0, 1.0));
        float w1 = sin(uv.x * 2.8 + uTime * 0.65) * cos(uv.y * 2.2 - uTime * 0.45);
        float w2 = cos((uv.x * 2.1 - uv.y * 2.6) + uTime * 0.5);
        float m1 = smoothstep(-0.85, 0.95, w1) * uIntensity * 0.34;
        float m2 = smoothstep(-0.75, 0.95, w2) * uIntensity * 0.26;
        float radial = smoothstep(0.95, 0.0, length(uv - float2(0.5, 0.28))) * uIntensity * 0.24;
        float4 col = mix(uBase, uColA, m1);
        col = mix(col, uColB, m2);
        col = mix(col, uGlow, radial);
        return half4(col);
    }
"""

@Composable
fun FluidChromaticBackdrop(
    enabled: Boolean,
    intensity: Float = 0.85f,
    animateMotion: Boolean = true,
    modifier: Modifier = Modifier
) {
    val colors = LocalTakamuraColors.current
    val shader = remember { RuntimeShader(TAKAMURA_FLUID_AGSL) }

    val time = if (enabled && animateMotion) {
        val inf = rememberInfiniteTransition(label = "fluidMesh")
        val t by inf.animateFloat(
            initialValue = 0f,
            targetValue = (PI * 2.0).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 18_000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "shaderTime"
        )
        t
    } else {
        1.2f
    }

    if (!enabled) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            colors.glow.copy(alpha = 0.14f),
                            colors.background,
                            colors.backgroundDeep
                        )
                    )
                )
        )
        return
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .drawWithCache {
                val brush = ShaderBrush(shader)
                onDrawBehind {
                    shader.setFloatUniform("uRes", size.width, size.height)
                    shader.setFloatUniform("uTime", time)
                    shader.setFloatUniform("uBase", colors.background.red, colors.background.green, colors.background.blue, 1f)
                    shader.setFloatUniform("uColA", colors.accent.red, colors.accent.green, colors.accent.blue, 1f)
                    shader.setFloatUniform("uColB", colors.accentSecondary.red, colors.accentSecondary.green, colors.accentSecondary.blue, 1f)
                    shader.setFloatUniform("uGlow", colors.glow.red, colors.glow.green, colors.glow.blue, 1f)
                    shader.setFloatUniform("uIntensity", intensity)
                    drawRect(brush = brush)
                }
            }
    )
}

@Composable
fun LiquidGlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    elevated: Boolean = false,
    tintColor: Color? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val colors = LocalTakamuraColors.current
    val baseFill = if (elevated) colors.glassElevated else colors.glassFill
    val bgBrush = remember(baseFill, tintColor) {
        if (tintColor != null) {
            Brush.linearGradient(
                colors = listOf(
                    tintColor.copy(alpha = 0.28f),
                    baseFill.copy(alpha = 0.88f)
                )
            )
        } else {
            Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.08f),
                    baseFill
                )
            )
        }
    }
    val rimBrush = remember(colors.specularStart, colors.specularEnd, tintColor) {
        Brush.linearGradient(
            colors = listOf(
                tintColor?.copy(alpha = 0.50f) ?: colors.specularStart,
                colors.specularEnd,
                colors.specularStart.copy(alpha = 0.16f)
            )
        )
    }

    Box(
        modifier = modifier
            .clip(shape)
            .background(bgBrush)
            .border(width = 1.dp, brush = rimBrush, shape = shape),
        content = content
    )
}

@Composable
fun AlbumArtImage(
    artworkUri: Uri?,
    contentDescription: String,
    sizePx: Int = 256,
    cornerRadius: Dp = 14.dp,
    modifier: Modifier = Modifier
) {
    val colors = LocalTakamuraColors.current
    val context = LocalContext.current
    val shape = RoundedCornerShape(cornerRadius)

    Box(
        modifier = modifier
            .clip(shape)
            .background(
                Brush.linearGradient(
                    listOf(
                        colors.accent.copy(alpha = 0.25f),
                        colors.glassElevated
                    )
                )
            )
            .border(1.dp, colors.specularStart.copy(alpha = 0.25f), shape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.MusicNote,
            contentDescription = null,
            tint = colors.accent.copy(alpha = 0.65f),
            modifier = Modifier.size(28.dp)
        )
        if (artworkUri != null) {
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(artworkUri)
                    .size(sizePx)
                    .crossfade(220)
                    .build(),
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
fun WavySeekbar(
    progress: Float,
    isPlaying: Boolean,
    wavyEnabled: Boolean,
    onSeek: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalTakamuraColors.current
    val view = LocalView.current

    var isScrubbing by remember { mutableStateOf(false) }
    var scrubProgress by remember { mutableFloatStateOf(progress) }
    val displayProgress = if (isScrubbing) scrubProgress else progress.coerceIn(0f, 1f)

    val phaseTransition = rememberInfiniteTransition(label = "wavePhase")
    val wavePhase by phaseTransition.animateFloat(
        initialValue = 0f,
        targetValue = (PI * 2.0).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "phase"
    )

    val amplitudeFactor by animateFloatAsState(
        targetValue = if (wavyEnabled && isPlaying && !isScrubbing) 1f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "amp"
    )

    val thumbHeight by animateDpAsState(
        targetValue = if (isScrubbing) 26.dp else 18.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "thumbH"
    )

    val wavePath = remember { Path() }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(36.dp)
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val frac = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    onSeek(frac)
                }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        isScrubbing = true
                        scrubProgress = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        scrubProgress = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                    },
                    onDragEnd = {
                        onSeek(scrubProgress)
                        isScrubbing = false
                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    },
                    onDragCancel = {
                        isScrubbing = false
                    }
                )
            }
    ) {
        val centerY = size.height / 2f
        val thumbX = (displayProgress * size.width).coerceIn(6.dp.toPx(), size.width - 6.dp.toPx())
        val trackStroke = 4.dp.toPx()

        // Remaining unplayed track
        drawLine(
            color = Color.White.copy(alpha = 0.22f),
            start = Offset(thumbX, centerY),
            end = Offset(size.width, centerY),
            strokeWidth = trackStroke,
            cap = StrokeCap.Round
        )

        // Played wavy segment
        val ampPx = 3.8.dp.toPx() * amplitudeFactor
        val wavelengthPx = 26.dp.toPx()
        val stepPx = 3.dp.toPx()

        if (ampPx > 0.25f && thumbX > 4f) {
            wavePath.reset()
            var x = 0f
            while (x <= thumbX) {
                val angle = (x / wavelengthPx) * (PI * 2.0) - wavePhase
                // Smoothly taper wave right at start and thumb
                val edgeFade = ((thumbX - x) / 14.dp.toPx()).coerceIn(0f, 1f)
                val y = centerY + sin(angle).toFloat() * ampPx * edgeFade
                if (x == 0f) wavePath.moveTo(x, y) else wavePath.lineTo(x, y)
                x += stepPx
            }
            wavePath.lineTo(thumbX, centerY)
            drawPath(
                path = wavePath,
                color = colors.accent,
                style = Stroke(width = trackStroke, cap = StrokeCap.Round)
            )
        } else if (thumbX > 0f) {
            drawLine(
                color = colors.accent,
                start = Offset(0f, centerY),
                end = Offset(thumbX, centerY),
                strokeWidth = trackStroke,
                cap = StrokeCap.Round
            )
        }

        // Expressive pill thumb with subtle glow
        val tWidth = 6.dp.toPx()
        val tHeight = thumbHeight.toPx()
        drawCircle(
            color = colors.accent.copy(alpha = if (isScrubbing) 0.35f else 0.18f),
            radius = tHeight * 0.72f,
            center = Offset(thumbX, centerY)
        )
        drawRoundRect(
            color = Color.White,
            topLeft = Offset(thumbX - tWidth / 2f, centerY - tHeight / 2f),
            size = Size(tWidth, tHeight),
            cornerRadius = CornerRadius(tWidth / 2f, tWidth / 2f)
        )
    }
}

@Composable
fun MorphingPlayPauseButton(
    isPlaying: Boolean,
    size: Dp = 74.dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalTakamuraColors.current
    val view = LocalView.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.88f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "playScale"
    )
    val cornerRadius by animateDpAsState(
        targetValue = if (isPlaying) size / 2 else 22.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "playCorner"
    )

    Box(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(cornerRadius))
            .background(
                Brush.linearGradient(
                    listOf(colors.accent, colors.accentSecondary)
                )
            )
            .clickable(
                interactionSource = interaction,
                indication = null
            ) {
                view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                onClick()
            },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
            contentDescription = if (isPlaying) "Pause" else "Play",
            tint = colors.onAccent,
            modifier = Modifier.size(size * 0.48f)
        )
    }
}

@Composable
fun AnimatedSpectrumBars(
    isPlaying: Boolean,
    color: Color,
    modifier: Modifier = Modifier
) {
    val inf = rememberInfiniteTransition(label = "spectrum")
    val p by inf.animateFloat(
        initialValue = 0f,
        targetValue = (PI * 2.0).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "barPhase"
    )

    Canvas(modifier = modifier.size(width = 18.dp, height = 16.dp)) {
        val barCount = 4
        val gap = 2.dp.toPx()
        val barWidth = (size.width - gap * (barCount - 1)) / barCount
        for (i in 0 until barCount) {
            val hFrac = if (isPlaying) {
                0.28f + 0.72f * ((sin(p + i * 1.45) + 1.0).toFloat() * 0.5f)
            } else {
                0.25f + (i % 2) * 0.15f
            }
            val barHeight = size.height * hFrac
            drawRoundRect(
                color = color,
                topLeft = Offset(i * (barWidth + gap), size.height - barHeight),
                size = Size(barWidth, barHeight),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
            )
        }
    }
}
