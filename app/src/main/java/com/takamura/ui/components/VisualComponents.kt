package com.takamura.ui.components

import android.graphics.RuntimeShader
import android.net.Uri
import android.view.HapticFeedbackConstants
import androidx.compose.animation.animateColorAsState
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
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.graphics.shapes.CornerRounding
import androidx.graphics.shapes.Morph
import androidx.graphics.shapes.RoundedPolygon
import androidx.graphics.shapes.circle
import androidx.graphics.shapes.star
import androidx.graphics.shapes.toPath
import com.takamura.data.artwork.ArtworkEngine
import com.takamura.domain.model.formatDuration
import com.takamura.ui.theme.LocalArtworkEngine
import com.takamura.ui.theme.LocalTakamuraColors
import com.takamura.ui.theme.tabular
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

// Mali-G57 MC2 tuned 3-lobe Aurora Silk AGSL shader with 1-LSB IGN dithering (zero 8-bit OLED banding!)
private const val TAKAMURA_AURORA_SILK_AGSL = """
    uniform float2 uRes;
    uniform float uTime;
    uniform float4 uBase;
    uniform float4 uColA;
    uniform float4 uColB;
    uniform float4 uColC;
    uniform float uIntensity;

    half4 main(float2 fragCoord) {
        float2 uv = fragCoord / max(uRes, float2(1.0, 1.0));
        float aspect = uRes.x / max(uRes.y, 1.0);
        float2 p = float2((uv.x - 0.5) * aspect, uv.y - 0.34);

        // 3 drifting organic aurora lobes
        float2 c1 = float2(sin(uTime * 0.55) * 0.24, cos(uTime * 0.42) * 0.18 - 0.08);
        float2 c2 = float2(cos(uTime * 0.48 + 1.9) * 0.28, sin(uTime * 0.61 + 0.8) * 0.24 + 0.14);
        float2 c3 = float2(sin(uTime * 0.37 + 3.8) * 0.22, cos(uTime * 0.52 + 2.4) * 0.22 + 0.36);

        float warp = sin(uv.x * 3.4 + uTime * 0.7) * cos(uv.y * 2.7 - uTime * 0.5) * 0.11;
        float l1 = smoothstep(0.76, 0.0, length(p - c1) + warp) * 0.44 * uIntensity;
        float l2 = smoothstep(0.82, 0.0, length(p - c2) - warp * 0.8) * 0.34 * uIntensity;
        float l3 = smoothstep(0.88, 0.0, length(p - c3) + warp * 0.6) * 0.26 * uIntensity;

        float4 col = mix(uBase, uColA, clamp(l1, 0.0, 1.0));
        col = mix(col, uColB, clamp(l2, 0.0, 1.0));
        col = mix(col, uColC, clamp(l3, 0.0, 1.0));

        // Subtle vignette toward bottom dock for crisp contrast
        float vig = smoothstep(1.08, 0.22, uv.y) * 0.15 + 0.85;
        col.rgb *= vig;

        // Interleaved Gradient Noise dithering prevents 8-bit banding on 120Hz AMOLED panels
        float ign = fract(52.9829189 * fract(dot(fragCoord, float2(0.06711056, 0.00583715)))) - 0.5;
        col.rgb = clamp(col.rgb + ign * (1.2 / 255.0), 0.0, 1.0);

        return half4(col.rgb, 1.0);
    }
"""

@Composable
fun AuroraSilkBackdrop(
    enabled: Boolean,
    intensity: Float = 0.85f,
    animateMotion: Boolean = true,
    modifier: Modifier = Modifier
) {
    val colors = LocalTakamuraColors.current
    val shader = remember { RuntimeShader(TAKAMURA_AURORA_SILK_AGSL) }

    val time = if (enabled && animateMotion) {
        val inf = rememberInfiniteTransition(label = "auroraSilk")
        val t by inf.animateFloat(
            initialValue = 0f,
            targetValue = (PI * 2.0).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 22_000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "auroraTime"
        )
        t
    } else {
        1.45f
    }

    if (!enabled) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            colors.glow.copy(alpha = 0.16f * intensity),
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
                    shader.setFloatUniform("uColC", colors.glow.red, colors.glow.green, colors.glow.blue, 1f)
                    shader.setFloatUniform("uIntensity", intensity)
                    drawRect(brush = brush)
                }
            }
    )
}

/**
 * Refractive Prismatic Glass Chrome — reserved intentionally for floating bars, capsules,
 * hero cards, and sheets (never spammed on list items).
 */
@Composable
fun PrismaticGlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(26.dp),
    elevated: Boolean = false,
    tintColor: Color? = null,
    borderAlpha: Float = 1f,
    content: @Composable BoxScope.() -> Unit
) {
    val colors = LocalTakamuraColors.current
    val baseFill = if (elevated) colors.sheetGlass else colors.chromeGlass

    val fillBrush = remember(baseFill, tintColor) {
        if (tintColor != null) {
            Brush.linearGradient(
                colors = listOf(
                    tintColor.copy(alpha = 0.24f),
                    baseFill.copy(alpha = 0.94f),
                    baseFill
                )
            )
        } else {
            Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.09f),
                    baseFill
                )
            )
        }
    }

    val rimBrush = remember(colors.specularTop, colors.specularBottom, tintColor, borderAlpha) {
        Brush.linearGradient(
            colors = listOf(
                (tintColor?.copy(alpha = 0.58f) ?: colors.specularTop).copy(
                    alpha = ((tintColor?.let { 0.58f } ?: colors.specularTop.alpha) * borderAlpha).coerceIn(0f, 1f)
                ),
                colors.specularBottom.copy(alpha = colors.specularBottom.alpha * borderAlpha),
                (tintColor?.copy(alpha = 0.28f) ?: colors.specularTop.copy(alpha = 0.18f)).copy(
                    alpha = (0.24f * borderAlpha).coerceIn(0f, 1f)
                )
            )
        )
    }

    Box(
        modifier = modifier
            .clip(shape)
            .background(fillBrush)
            .border(width = 0.9.dp, brush = rimBrush, shape = shape),
        content = content
    )
}

/**
 * Fast, zero-bleed Album Artwork component backed by [ArtworkEngine].
 * Performs synchronous 0ms RAM lookup on Frame 0 so scrolling and shared-element morphs never flicker.
 */
@Composable
fun AlbumArtImage(
    albumId: Long,
    trackId: Long = 0L,
    trackUri: Uri? = null,
    artworkUri: Uri? = null,
    filePath: String = "",
    contentDescription: String,
    heroQuality: Boolean = false,
    cornerRadius: Dp = 14.dp,
    shape: Shape = RoundedCornerShape(cornerRadius),
    modifier: Modifier = Modifier
) {
    val colors = LocalTakamuraColors.current
    val engine = LocalArtworkEngine.current
    val bucket = if (heroQuality) ArtworkEngine.Bucket.HERO else ArtworkEngine.Bucket.THUMB

    val syncCached = remember(engine, albumId, trackId, bucket) {
        engine?.peekMemory(albumId, trackId, bucket)
            ?: if (heroQuality) engine?.peekMemory(albumId, trackId, ArtworkEngine.Bucket.THUMB) else null
    }

    var loadedBitmap by remember(albumId, trackId, bucket) {
        mutableStateOf<ImageBitmap?>(syncCached)
    }

    LaunchedEffect(engine, albumId, trackId, trackUri, artworkUri, bucket) {
        if (engine == null) return@LaunchedEffect
        val exact = engine.peekMemory(albumId, trackId, bucket)
        if (exact != null) {
            loadedBitmap = exact
            return@LaunchedEffect
        }
        val fetched = engine.loadArtwork(
            albumId = albumId,
            trackId = trackId,
            trackUri = trackUri,
            albumArtUri = artworkUri,
            filePath = filePath,
            bucket = bucket
        )
        if (fetched != null) {
            loadedBitmap = fetched
        }
    }

    val activeBitmap = loadedBitmap ?: syncCached
    val fadeAlpha by animateFloatAsState(
        targetValue = if (activeBitmap != null) 1f else 0f,
        animationSpec = tween(durationMillis = if (syncCached != null) 0 else 180),
        label = "artFade"
    )

    Box(
        modifier = modifier
            .clip(shape)
            .background(
                Brush.linearGradient(
                    listOf(
                        colors.accent.copy(alpha = 0.18f),
                        Color(0xFF101522),
                        Color(0xFF080B12)
                    )
                )
            )
            .border(0.75.dp, Color.White.copy(alpha = 0.12f), shape),
        contentAlignment = Alignment.Center
    ) {
        // Bespoke Vinyl Monogram Placeholder (ONLY rendered when cover art is absent!)
        if (activeBitmap == null || fadeAlpha < 0.99f) {
            Canvas(modifier = Modifier.fillMaxSize(0.68f)) {
                val r = size.minDimension / 2f
                val c = Offset(size.width / 2f, size.height / 2f)
                drawCircle(color = Color.White.copy(alpha = 0.06f), radius = r, center = c)
                drawCircle(
                    color = Color.White.copy(alpha = 0.10f),
                    radius = r * 0.76f,
                    center = c,
                    style = Stroke(width = 1.dp.toPx())
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.08f),
                    radius = r * 0.54f,
                    center = c,
                    style = Stroke(width = 1.dp.toPx())
                )
                drawCircle(
                    brush = Brush.linearGradient(listOf(colors.accent, colors.accentSecondary)),
                    radius = r * 0.32f,
                    center = c
                )
                drawCircle(color = Color(0xFF070A12), radius = r * 0.09f, center = c)
            }
        }

        if (activeBitmap != null) {
            Image(
                bitmap = activeBitmap,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = fadeAlpha }
            )
        }
    }
}

/**
 * 120Hz Hi-Fi Spinning Vinyl Record Stage with physical angular inertia, friction braking on pause,
 * interactive finger-scratch rotation, and anisotropic diagonal groove reflections.
 */
@Composable
fun SpinningVinylDisc(
    albumId: Long,
    trackId: Long,
    trackUri: Uri?,
    artworkUri: Uri?,
    filePath: String,
    title: String,
    isPlaying: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = LocalTakamuraColors.current
    var angleDeg by remember { mutableFloatStateOf(0f) }
    var angularVel by remember { mutableFloatStateOf(0f) } // deg / sec
    var isScratching by remember { mutableStateOf(false) }
    var lastTouchAngle by remember { mutableFloatStateOf(0f) }

    // Continuous 120Hz frame-accurate angular physics loop (33 1/3 RPM = 200 deg/sec -> subtle 36 deg/sec visual hi-fi spin)
    LaunchedEffect(isPlaying, isScratching) {
        var lastNanos = 0L
        while (true) {
            withInfiniteAnimationFrameNanos { now ->
                if (lastNanos != 0L && !isScratching) {
                    val dt = ((now - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                    val targetVel = if (isPlaying) 34f else 0f
                    val accel = if (isPlaying) 48f else 42f
                    angularVel += (targetVel - angularVel).coerceIn(-accel * dt, accel * dt)
                    if (angularVel > 0.05f) {
                        angleDeg = (angleDeg + angularVel * dt) % 360f
                    }
                }
                lastNanos = now
            }
        }
    }

    Box(
        modifier = modifier
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { offset ->
                        isScratching = true
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        lastTouchAngle = Math.toDegrees(atan2((offset.y - cy).toDouble(), (offset.x - cx).toDouble())).toFloat()
                    },
                    onDrag = { change, _ ->
                        change.consume()
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        val cur = Math.toDegrees(atan2((change.position.y - cy).toDouble(), (change.position.x - cx).toDouble())).toFloat()
                        var delta = cur - lastTouchAngle
                        if (delta > 180f) delta -= 360f
                        if (delta < -180f) delta += 360f
                        angleDeg = (angleDeg + delta) % 360f
                        lastTouchAngle = cur
                    },
                    onDragEnd = { isScratching = false },
                    onDragCancel = { isScratching = false }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        // Ambient colored halo underneath the turntable platter
        Box(
            modifier = Modifier
                .fillMaxSize(0.96f)
                .background(
                    Brush.radialGradient(
                        listOf(
                            colors.accent.copy(alpha = if (isPlaying) 0.34f else 0.16f),
                            Color.Transparent
                        )
                    ),
                    shape = CircleShape
                )
        )

        // Obsidian Vinyl Platter + Cached Micro-Grooves & Anisotropic Specular Sheen
        Canvas(
            modifier = Modifier
                .fillMaxSize(0.90f)
                .graphicsLayer { rotationZ = angleDeg }
        ) {
            val r = size.minDimension / 2f
            val center = Offset(size.width / 2f, size.height / 2f)

            // Base obsidian vinyl body
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF1A1F2C),
                        Color(0xFF0A0D14),
                        Color(0xFF141925),
                        Color(0xFF06080D)
                    ),
                    center = center,
                    radius = r
                ),
                radius = r,
                center = center
            )

            // Anisotropic diagonal sheen reflection cones
            rotate(degrees = -28f, pivot = center) {
                drawCircle(
                    brush = Brush.sweepGradient(
                        0.00f to Color.Transparent,
                        0.08f to Color.White.copy(alpha = 0.13f),
                        0.16f to Color.Transparent,
                        0.50f to Color.Transparent,
                        0.58f to Color.White.copy(alpha = 0.11f),
                        0.66f to Color.Transparent,
                        1.00f to Color.Transparent,
                        center = center
                    ),
                    radius = r * 0.98f,
                    center = center
                )
            }

            // Concentric micro-grooves
            val grooveRadii = floatArrayOf(0.95f, 0.89f, 0.83f, 0.77f, 0.71f, 0.65f, 0.59f, 0.53f)
            for (gr in grooveRadii) {
                drawCircle(
                    color = Color.White.copy(alpha = 0.055f),
                    radius = r * gr,
                    center = center,
                    style = Stroke(width = 0.9.dp.toPx())
                )
            }

            // Outer rim bevel
            drawCircle(
                brush = Brush.linearGradient(
                    listOf(
                        colors.accent.copy(alpha = 0.45f),
                        Color.White.copy(alpha = 0.12f),
                        colors.accentSecondary.copy(alpha = 0.35f)
                    )
                ),
                radius = r - 1.dp.toPx(),
                center = center,
                style = Stroke(width = 1.5.dp.toPx())
            )
        }

        // Rotating Center Album Label + Metallic Spindle Hole
        Box(
            modifier = Modifier
                .fillMaxSize(0.41f)
                .graphicsLayer { rotationZ = angleDeg },
            contentAlignment = Alignment.Center
        ) {
            AlbumArtImage(
                albumId = albumId,
                trackId = trackId,
                trackUri = trackUri,
                artworkUri = artworkUri,
                filePath = filePath,
                contentDescription = title,
                heroQuality = true,
                shape = CircleShape,
                modifier = Modifier
                    .fillMaxSize()
                    .border(2.dp, colors.accent.copy(alpha = 0.55f), CircleShape)
            )
            // Center spindle ring & hole
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFE2E8F0))
                    .padding(4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                        .background(Color(0xFF05070D))
                )
            }
        }
    }
}

/**
 * Material 3 Expressive Polygon-Morphing Hero Play/Pause Button using [RoundedPolygon] & [Morph].
 * Morphs organically between an 8-point Expressive Scallop Cookie (paused) and a sleek Circle/Pill (playing).
 */
@Composable
fun PolygonMorphPlayButton(
    isPlaying: Boolean,
    size: Dp = 78.dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalTakamuraColors.current
    val view = LocalView.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()

    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.87f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "heroPress"
    )

    val morphProgress by animateFloatAsState(
        targetValue = if (isPlaying) 1f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "polygonMorph"
    )

    val morph = remember {
        val scallop = RoundedPolygon.star(
            numVerticesPerRadius = 8,
            innerRadius = 0.84f,
            rounding = CornerRounding(0.32f)
        ).normalized()
        val smoothCircle = RoundedPolygon.circle(numVertices = 8).normalized()
        Morph(scallop, smoothCircle)
    }

    val androidPath = remember { android.graphics.Path() }
    val composeMatrix = remember { Matrix() }

    Box(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .drawBehind {
                // Soft ambient glow halo behind the expressive hero button
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(
                            colors.accent.copy(alpha = 0.42f),
                            Color.Transparent
                        )
                    ),
                    radius = this.size.minDimension * 0.68f
                )

                androidPath.reset()
                morph.toPath(morphProgress.coerceIn(0f, 1f), androidPath)
                val path = androidPath.asComposePath()
                composeMatrix.reset()
                composeMatrix.scale(this.size.width, this.size.height)
                path.transform(composeMatrix)

                rotate(degrees = (1f - morphProgress) * 22.5f) {
                    drawPath(
                        path = path,
                        brush = Brush.linearGradient(
                            colors = listOf(colors.accent, colors.accentSecondary)
                        )
                    )
                    drawPath(
                        path = path,
                        color = Color.White.copy(alpha = 0.34f),
                        style = Stroke(width = 1.2.dp.toPx())
                    )
                }
            }
            .clip(CircleShape)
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
            modifier = Modifier.size(size * 0.44f)
        )
    }
}

/**
 * Elastic Harmonic Wave Scrubber v2 with floating glass timestamp preview pill and granular haptics.
 */
@Composable
fun ElasticWaveScrubber(
    progress: Float,
    durationMs: Long,
    isPlaying: Boolean,
    wavyEnabled: Boolean,
    onSeek: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalTakamuraColors.current
    val view = LocalView.current
    val density = LocalDensity.current

    var isScrubbing by remember { mutableStateOf(false) }
    var scrubProgress by remember { mutableFloatStateOf(progress) }
    var trackWidthPx by remember { mutableFloatStateOf(1f) }
    var lastHapticBucket by remember { mutableIntStateOf(-1) }

    val displayProgress = if (isScrubbing) scrubProgress else progress.coerceIn(0f, 1f)

    val phaseTransition = rememberInfiniteTransition(label = "wavePhaseV2")
    val wavePhase by phaseTransition.animateFloat(
        initialValue = 0f,
        targetValue = (PI * 2.0).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1650, easing = LinearEasing),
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
        label = "waveAmp"
    )

    val strokeDp by animateDpAsState(
        targetValue = if (isScrubbing) 6.dp else 4.dp,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "strokeW"
    )

    val thumbHeight by animateDpAsState(
        targetValue = if (isScrubbing) 26.dp else 18.dp,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "thumbH"
    )

    val wavePath = remember { Path() }

    Box(modifier = modifier.fillMaxWidth()) {
        // Floating Prismatic Glass Timestamp Preview Pill while scrubbing
        if (isScrubbing && durationMs > 0L) {
            val pillWidthDp = 64.dp
            val pillWidthPx = with(density) { pillWidthDp.toPx() }
            val xOffset = ((displayProgress * trackWidthPx) - pillWidthPx / 2f)
                .coerceIn(0f, (trackWidthPx - pillWidthPx).coerceAtLeast(0f))

            PrismaticGlassSurface(
                modifier = Modifier
                    .offset { IntOffset(xOffset.roundToInt(), with(density) { (-30).dp.roundToPx() }) }
                    .width(pillWidthDp)
                    .height(26.dp),
                shape = RoundedCornerShape(13.dp),
                elevated = true,
                tintColor = colors.accent
            ) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = formatDuration((durationMs * displayProgress).toLong()),
                        color = colors.textPrimary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.labelMedium.tabular()
                    )
                }
            }
        }

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(38.dp)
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
                            val frac = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                            scrubProgress = frac
                            lastHapticBucket = (frac * 25).toInt()
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        },
                        onHorizontalDrag = { change, _ ->
                            change.consume()
                            val frac = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                            scrubProgress = frac
                            val bucket = (frac * 25).toInt()
                            if (bucket != lastHapticBucket) {
                                lastHapticBucket = bucket
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            }
                        },
                        onDragEnd = {
                            onSeek(scrubProgress)
                            isScrubbing = false
                            view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                        },
                        onDragCancel = {
                            isScrubbing = false
                        }
                    )
                }
        ) {
            trackWidthPx = size.width
            val centerY = size.height / 2f
            val thumbX = (displayProgress * size.width).coerceIn(5.dp.toPx(), (size.width - 5.dp.toPx()).coerceAtLeast(5.dp.toPx()))
            val trackStroke = strokeDp.toPx()

            // Unplayed track
            drawLine(
                color = Color.White.copy(alpha = 0.16f),
                start = Offset(thumbX, centerY),
                end = Offset(size.width, centerY),
                strokeWidth = trackStroke,
                cap = StrokeCap.Round
            )

            // Played harmonic wave
            val ampPx = 4.2.dp.toPx() * amplitudeFactor
            val wavelengthPx = 28.dp.toPx()
            val stepPx = 2.8.dp.toPx()

            if (ampPx > 0.25f && thumbX > 4f) {
                wavePath.reset()
                var x = 0f
                while (x <= thumbX) {
                    val angle = (x / wavelengthPx) * (PI * 2.0) - wavePhase
                    val startTaper = (x / 12.dp.toPx()).coerceIn(0f, 1f)
                    val endTaper = ((thumbX - x) / 14.dp.toPx()).coerceIn(0f, 1f)
                    val y = centerY + (sin(angle).toFloat() * 0.8f + cos(angle * 0.5).toFloat() * 0.2f) * ampPx * startTaper * endTaper
                    if (x == 0f) wavePath.moveTo(x, y) else wavePath.lineTo(x, y)
                    x += stepPx
                }
                wavePath.lineTo(thumbX, centerY)
                drawPath(
                    path = wavePath,
                    brush = Brush.horizontalGradient(listOf(colors.accent, colors.accentSecondary)),
                    style = Stroke(width = trackStroke, cap = StrokeCap.Round)
                )
            } else if (thumbX > 0f) {
                drawLine(
                    brush = Brush.horizontalGradient(listOf(colors.accent, colors.accentSecondary)),
                    start = Offset(0f, centerY),
                    end = Offset(thumbX, centerY),
                    strokeWidth = trackStroke,
                    cap = StrokeCap.Round
                )
            }

            // Glowing capsule thumb
            val tWidth = if (isScrubbing) 8.dp.toPx() else 6.dp.toPx()
            val tHeight = thumbHeight.toPx()
            drawCircle(
                color = colors.accent.copy(alpha = if (isScrubbing) 0.38f else 0.20f),
                radius = tHeight * 0.76f,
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
            animation = tween(850, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "barPhase"
    )

    Canvas(modifier = modifier.size(width = 18.dp, height = 16.dp)) {
        val barCount = 4
        val gap = 2.2.dp.toPx()
        val barWidth = (size.width - gap * (barCount - 1)) / barCount
        for (i in 0 until barCount) {
            val hFrac = if (isPlaying) {
                0.24f + 0.76f * ((sin(p + i * 1.55) + 1.0).toFloat() * 0.5f)
            } else {
                0.24f + (i % 2) * 0.14f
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

/**
 * Custom Spring-Driven Liquid Pill Switch (replaces generic stock Material Switch).
 */
@Composable
fun TakamuraSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalTakamuraColors.current
    val view = LocalView.current
    val thumbBias by animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "switchBias"
    )
    val trackColor by animateColorAsState(
        targetValue = if (checked) colors.accent else Color.White.copy(alpha = 0.14f),
        label = "switchTrack"
    )

    Box(
        modifier = modifier
            .width(50.dp)
            .height(28.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(trackColor)
            .border(0.8.dp, Color.White.copy(alpha = if (checked) 0.35f else 0.14f), RoundedCornerShape(14.dp))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                onCheckedChange(!checked)
            }
            .padding(3.dp)
    ) {
        val density = LocalDensity.current
        val travelPx = with(density) { 22.dp.roundToPx() }
        Box(
            modifier = Modifier
                .offset { IntOffset((travelPx * thumbBias).roundToInt(), 0) }
                .size(22.dp)
                .clip(CircleShape)
                .background(if (checked) colors.onAccent else Color.White)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TakamuraBottomSheet(
    onDismissRequest: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = LocalTakamuraColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        containerColor = colors.sheetGlass,
        contentColor = colors.textPrimary,
        scrimColor = Color.Black.copy(alpha = 0.62f),
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 12.dp, bottom = 6.dp)
                    .width(42.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(Color.White.copy(alpha = 0.26f))
            )
        },
        content = content
    )
}
