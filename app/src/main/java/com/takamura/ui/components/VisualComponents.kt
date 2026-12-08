package com.takamura.ui.components

import android.graphics.RuntimeShader
import android.net.Uri
import android.view.HapticFeedbackConstants
import androidx.compose.animation.Crossfade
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
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Outline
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
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.graphics.shapes.CornerRounding
import androidx.graphics.shapes.Morph
import androidx.graphics.shapes.RoundedPolygon
import androidx.graphics.shapes.circle
import androidx.graphics.shapes.star
import androidx.graphics.shapes.toPath
import com.takamura.data.artwork.ArtworkEngine
import com.takamura.domain.model.Track
import com.takamura.domain.model.formatDuration
import com.takamura.ui.theme.LocalArtworkEngine
import com.takamura.ui.theme.LocalTakamuraColors
import com.takamura.ui.theme.TakamuraDisplayFont
import com.takamura.ui.theme.TakamuraMonoFont
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

// Warm Nocturne Kissa AGSL shader with subtle film grain dithering (zero 8-bit OLED banding)
private const val TAKAMURA_NOCTURNE_AGSL = """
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
        float2 p = float2((uv.x - 0.5) * aspect, uv.y - 0.28);

        float2 c1 = float2(sin(uTime * 0.42) * 0.22 - 0.06, cos(uTime * 0.34) * 0.14 - 0.12);
        float2 c2 = float2(cos(uTime * 0.38 + 2.1) * 0.26 + 0.08, sin(uTime * 0.46 + 0.9) * 0.18 + 0.16);
        float2 c3 = float2(sin(uTime * 0.29 + 4.0) * 0.20, cos(uTime * 0.40 + 2.2) * 0.20 + 0.42);

        float warp = sin(uv.x * 2.8 + uTime * 0.5) * cos(uv.y * 2.4 - uTime * 0.35) * 0.09;
        float l1 = smoothstep(0.84, 0.0, length(p - c1) + warp) * 0.38 * uIntensity;
        float l2 = smoothstep(0.90, 0.0, length(p - c2) - warp * 0.7) * 0.28 * uIntensity;
        float l3 = smoothstep(0.95, 0.0, length(p - c3) + warp * 0.5) * 0.20 * uIntensity;

        float4 col = mix(uBase, uColA, clamp(l1, 0.0, 1.0));
        col = mix(col, uColB, clamp(l2, 0.0, 1.0));
        col = mix(col, uColC, clamp(l3, 0.0, 1.0));

        float vig = smoothstep(1.12, 0.18, uv.y) * 0.22 + 0.78;
        col.rgb *= vig;

        // Analog film grain & 1-LSB IGN dithering
        float ign = fract(52.9829189 * fract(dot(fragCoord, float2(0.06711056, 0.00583715)))) - 0.5;
        col.rgb = clamp(col.rgb + ign * (1.8 / 255.0), 0.0, 1.0);

        return half4(col.rgb, 1.0);
    }
"""

/**
 * Tactile spring-press clickable modifier with crisp haptic feedback (pure GPU graphicsLayer).
 */
fun Modifier.bouncingClickable(
    scaleDown: Float = 0.93f,
    haptic: Boolean = true,
    enabled: Boolean = true,
    onClick: () -> Unit
): Modifier = composed {
    val view = LocalView.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) scaleDown else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "bounceScale"
    )
    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clickable(
            interactionSource = interactionSource,
            indication = null,
            enabled = enabled
        ) {
            if (haptic) view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
            onClick()
        }
}

/**
 * Real Pre-Blurred Album Artwork Atmosphere (Apple Music / iOS 26 soul at <0.1ms GPU cost!).
 * Falls back gracefully to the warm dithered Nocturne AGSL wash when no album art is present.
 */
@Composable
fun AtmosphericArtworkBackdrop(
    track: Track?,
    enabled: Boolean,
    intensity: Float = 0.85f,
    animateMotion: Boolean = true,
    darkScrimStrength: Float = 0.55f,
    modifier: Modifier = Modifier
) {
    val colors = LocalTakamuraColors.current
    val engine = LocalArtworkEngine.current

    val albumId = track?.albumId ?: 0L
    val trackId = track?.id ?: 0L

    var atmoBitmap by remember(albumId, trackId, enabled) {
        mutableStateOf(
            if (enabled && track != null) {
                engine?.peekMemory(albumId, trackId, ArtworkEngine.Bucket.ATMOSPHERE)
            } else {
                null
            }
        )
    }

    LaunchedEffect(albumId, trackId, enabled, engine) {
        if (!enabled || track == null || engine == null) {
            atmoBitmap = null
            return@LaunchedEffect
        }
        val cached = engine.peekMemory(albumId, trackId, ArtworkEngine.Bucket.ATMOSPHERE)
        if (cached != null) {
            atmoBitmap = cached
            return@LaunchedEffect
        }
        atmoBitmap = engine.loadArtwork(
            albumId = track.albumId,
            trackId = track.id,
            trackUri = track.contentUri,
            albumArtUri = track.artworkUri,
            filePath = track.filePath,
            bucket = ArtworkEngine.Bucket.ATMOSPHERE
        )
    }

    val drift = if (enabled && animateMotion) {
        val inf = rememberInfiniteTransition(label = "atmoDrift")
        val d by inf.animateFloat(
            initialValue = 0f,
            targetValue = (PI * 2.0).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 28_000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "atmoPhase"
        )
        d
    } else {
        0.9f
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        // Layer 1: Warm dithered Nocturne base wash
        NocturneWashLayer(
            enabled = enabled,
            intensity = if (atmoBitmap != null) intensity * 0.45f else intensity * 0.85f,
            phase = drift
        )

        // Layer 2: Pre-blurred Album Art Atmosphere with slow Ken Burns organic drift
        Crossfade(
            targetState = atmoBitmap,
            animationSpec = tween(durationMillis = 680, easing = FastOutSlowInEasing),
            label = "atmoArtCrossfade"
        ) { bmp ->
            if (bmp != null && enabled) {
                Image(
                    bitmap = bmp,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            val s = 1.24f + sin(drift) * 0.08f
                            scaleX = s
                            scaleY = s
                            translationX = cos(drift * 0.7f) * 32f
                            translationY = sin(drift * 0.5f) * 26f
                            alpha = (0.78f * intensity).coerceIn(0f, 0.90f)
                        }
                )
            }
        }

        // Layer 3: Editorial Obsidian Vignette & Top Warmth Scrim (guarantees effortless typography contrast)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to colors.background.copy(alpha = (darkScrimStrength * 0.58f).coerceIn(0f, 0.85f)),
                        0.38f to colors.background.copy(alpha = (darkScrimStrength * 0.42f).coerceIn(0f, 0.78f)),
                        0.76f to colors.background.copy(alpha = (darkScrimStrength * 0.82f).coerceIn(0f, 0.94f)),
                        1.0f to colors.backgroundDeep.copy(alpha = (darkScrimStrength * 0.98f).coerceIn(0.4f, 0.99f))
                    )
                )
        )
    }
}

@Composable
private fun NocturneWashLayer(
    enabled: Boolean,
    intensity: Float,
    phase: Float
) {
    val colors = LocalTakamuraColors.current
    if (!enabled) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            colors.glow.copy(alpha = 0.22f * intensity),
                            colors.background,
                            colors.backgroundDeep
                        )
                    )
                )
        )
        return
    }

    val shader = remember { RuntimeShader(TAKAMURA_NOCTURNE_AGSL) }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .drawWithCache {
                val brush = ShaderBrush(shader)
                onDrawBehind {
                    shader.setFloatUniform("uRes", size.width, size.height)
                    shader.setFloatUniform("uTime", phase)
                    shader.setFloatUniform("uBase", colors.background.red, colors.background.green, colors.background.blue, 1f)
                    shader.setFloatUniform("uColA", colors.glow.red, colors.glow.green, colors.glow.blue, 1f)
                    shader.setFloatUniform("uColB", colors.accentSecondary.red, colors.accentSecondary.green, colors.accentSecondary.blue, 1f)
                    shader.setFloatUniform("uColC", colors.accent.red, colors.accent.green, colors.accent.blue, 1f)
                    shader.setFloatUniform("uIntensity", intensity)
                    drawRect(brush = brush)
                }
            }
    )
}

/**
 * Refined Tonal Editorial Surface — warm matte obsidian kissed by album chroma,
 * with a whisper-thin top light edge instead of harsh neon glassmorphism boxes.
 */
@Composable
fun TactileSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    elevated: Boolean = false,
    tintColor: Color? = null,
    borderAlpha: Float = 1f,
    content: @Composable BoxScope.() -> Unit
) {
    val colors = LocalTakamuraColors.current
    val baseFill = if (elevated) colors.surfaceElevated else colors.surface

    val fillBrush = remember(baseFill, tintColor) {
        if (tintColor != null) {
            Brush.linearGradient(
                colors = listOf(
                    tintColor.copy(alpha = 0.16f),
                    baseFill.copy(alpha = 0.94f),
                    baseFill
                )
            )
        } else {
            Brush.verticalGradient(
                colors = listOf(
                    Color(0x10F6F1E7),
                    baseFill
                )
            )
        }
    }

    val rimBrush = remember(colors.specularTop, colors.specularBottom, tintColor, borderAlpha) {
        val topCol = tintColor?.copy(alpha = 0.30f * borderAlpha) ?: colors.specularTop.copy(alpha = colors.specularTop.alpha * borderAlpha)
        val botCol = colors.specularBottom.copy(alpha = colors.specularBottom.alpha * borderAlpha)
        Brush.verticalGradient(listOf(topCol, botCol))
    }

    Box(
        modifier = modifier
            .clip(shape)
            .background(fillBrush)
            .border(width = 0.65.dp, brush = rimBrush, shape = shape),
        content = content
    )
}

/**
 * Bespoke Generative Modernist Vinyl Record Sleeve for tracks without embedded album art.
 * Deterministically seeded from album/track identity so every untagged song looks like an indie vinyl release!
 */
@Composable
fun GenerativeRecordSleeve(
    seedKey: Long,
    labelText: String,
    modifier: Modifier = Modifier
) {
    val palettes = remember {
        listOf(
            Triple(Color(0xFF2B1E16), Color(0xFFD98B4E), Color(0xFFF3D5A5)), // Warm Terracotta Vinyl
            Triple(Color(0xFF1D2421), Color(0xFF5FA896), Color(0xFFDCEEE8)), // Kyoto Moss
            Triple(Color(0xFF281921), Color(0xFFC86D88), Color(0xFFF6D4DF)), // Plum Nocturne
            Triple(Color(0xFF1A1E29), Color(0xFF7B93C4), Color(0xFFDCE6F8)), // Midnight Indigo
            Triple(Color(0xFF2A2118), Color(0xFFC9A25B), Color(0xFFF5E6C8)), // Brushed Brass
            Triple(Color(0xFF241A18), Color(0xFFCC6B52), Color(0xFFF2D0C4))  // Burnt Sienna
        )
    }
    val hash = abs((seedKey * 2654435761L) xor labelText.hashCode().toLong())
    val palette = palettes[(hash % palettes.size).toInt()]
    val motif = (hash / 7L % 3L).toInt()
    val monogram = remember(labelText) {
        labelText.trim().firstOrNull { it.isLetterOrDigit() }?.uppercaseChar()?.toString() ?: "T"
    }

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(
                brush = Brush.linearGradient(
                    colors = listOf(palette.first, Color(0xFF0E0C0B)),
                    start = Offset.Zero,
                    end = Offset(size.width, size.height)
                )
            )
            when (motif) {
                0 -> {
                    // Bauhaus offset vinyl disc + sun arc
                    drawCircle(
                        color = palette.second.copy(alpha = 0.36f),
                        radius = size.minDimension * 0.44f,
                        center = Offset(size.width * 0.72f, size.height * 0.28f)
                    )
                    drawCircle(
                        color = palette.third.copy(alpha = 0.18f),
                        radius = size.minDimension * 0.34f,
                        center = Offset(size.width * 0.32f, size.height * 0.74f),
                        style = Stroke(width = size.minDimension * 0.025f)
                    )
                }
                1 -> {
                    // Concentric acoustic ripple grooves
                    val c = Offset(size.width * 0.5f, size.height * 0.5f)
                    for (i in 1..4) {
                        drawCircle(
                            color = palette.second.copy(alpha = 0.14f + i * 0.05f),
                            radius = size.minDimension * (0.14f * i),
                            center = c,
                            style = Stroke(width = size.minDimension * 0.015f)
                        )
                    }
                }
                else -> {
                    // Split editorial vinyl sleeve geometry
                    drawCircle(
                        color = palette.second.copy(alpha = 0.32f),
                        radius = size.minDimension * 0.56f,
                        center = Offset(size.width * 0.18f, size.height * 0.85f)
                    )
                    drawLine(
                        color = palette.third.copy(alpha = 0.28f),
                        start = Offset(size.width * 0.14f, size.height * 0.18f),
                        end = Offset(size.width * 0.86f, size.height * 0.18f),
                        strokeWidth = size.minDimension * 0.014f
                    )
                }
            }
        }
        Text(
            text = monogram,
            fontFamily = TakamuraDisplayFont,
            fontStyle = FontStyle.Italic,
            fontSize = 26.sp,
            color = palette.third.copy(alpha = 0.90f)
        )
    }
}

/**
 * Fast, zero-bleed Album Artwork component backed by [ArtworkEngine].
 * Synchronous 0ms RAM lookup on Frame 0 + bespoke [GenerativeRecordSleeve] fallback.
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

    Box(
        modifier = modifier
            .clip(shape)
            .background(Color(0xFF161412)),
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
            GenerativeRecordSleeve(
                seedKey = identityId,
                labelText = contentDescription,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

/**
 * Signature Kissa Vinyl-Peek Album Sleeve:
 * Crisp album cover with a subtle micro-grooved black vinyl disc peeking out from the right edge.
 */
@Composable
fun VinylPeekAlbumArt(
    albumId: Long,
    trackId: Long = 0L,
    trackUri: Uri? = null,
    artworkUri: Uri? = null,
    filePath: String = "",
    contentDescription: String,
    cornerRadius: Dp = 18.dp,
    modifier: Modifier = Modifier
) {
    val colors = LocalTakamuraColors.current
    Box(modifier = modifier) {
        // Peeking vinyl disc on the right edge
        Canvas(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .fillMaxHeight(0.86f)
                .aspectRatio(1f)
        ) {
            val r = size.minDimension / 2f
            val c = Offset(size.width * 0.5f, size.height * 0.5f)
            drawCircle(color = Color(0xFF0C0B0A), radius = r, center = c)
            drawCircle(
                color = Color(0xFF282522),
                radius = r * 0.96f,
                center = c,
                style = Stroke(width = 1.dp.toPx())
            )
            for (f in listOf(0.82f, 0.70f, 0.58f)) {
                drawCircle(
                    color = Color.White.copy(alpha = 0.08f),
                    radius = r * f,
                    center = c,
                    style = Stroke(width = 0.7.dp.toPx())
                )
            }
            drawCircle(color = colors.accent.copy(alpha = 0.85f), radius = r * 0.30f, center = c)
            drawCircle(color = Color(0xFF0D0B0A), radius = r * 0.07f, center = c)
        }

        // Front Album Jacket occupying ~84% width so the vinyl peeks tastefully on the right
        AlbumArtImage(
            albumId = albumId,
            trackId = trackId,
            trackUri = trackUri,
            artworkUri = artworkUri,
            filePath = filePath,
            contentDescription = contentDescription,
            cornerRadius = cornerRadius,
            modifier = Modifier
                .align(Alignment.CenterStart)
                .fillMaxHeight()
                .aspectRatio(1f)
                .border(0.6.dp, Color(0x28F6F1E7), RoundedCornerShape(cornerRadius))
        )
    }
}

/**
 * Material 3 Expressive Sculpted Scallop/Clover Shape for the Expressive Now Playing stage.
 */
class ExpressiveCloverShape(private val numVertices: Int = 10, private val innerRadius: Float = 0.86f) : Shape {
    private val polygon = RoundedPolygon.star(
        numVerticesPerRadius = numVertices,
        radius = 1f,
        innerRadius = innerRadius,
        rounding = CornerRounding(0.28f),
        innerRounding = CornerRounding(0.28f)
    )

    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val androidPath = polygon.toPath()
        val composePath = androidPath.asComposePath()
        val matrix = Matrix().apply {
            scale(size.width / 2f, size.height / 2f)
            translate(1f, 1f)
        }
        composePath.transform(matrix)
        return Outline.Generic(composePath)
    }
}

/**
 * Hi-Fi Vinyl Turntable Deck with 120Hz GPU-accelerated spinning micro-grooved platter
 * AND an animated brushed-aluminum pivoting Tonearm that physically drops onto the groove!
 */
@Composable
fun VinylTurntablePlatter(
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
    var angleDeg by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(isPlaying) {
        if (!isPlaying) return@LaunchedEffect
        var lastNs = 0L
        while (true) {
            withInfiniteAnimationFrameNanos { frameNs ->
                if (lastNs != 0L) {
                    val dt = (frameNs - lastNs) / 1_000_000_000f
                    // Smooth 33.3 RPM inspired visual rotation (~46 deg/sec)
                    angleDeg = (angleDeg + dt * 46f) % 360f
                }
                lastNs = frameNs
            }
        }
    }

    val tonearmAngle by animateFloatAsState(
        targetValue = if (isPlaying) 14f else -14f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessVeryLow
        ),
        label = "tonearmDrop"
    )

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        // Warm recessed platter deck shadow & subtle brass ring
        Canvas(modifier = Modifier.fillMaxSize(0.94f)) {
            val r = size.minDimension / 2f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(colors.accent.copy(alpha = 0.22f), Color.Transparent),
                    radius = r * 1.12f
                ),
                radius = r * 1.12f
            )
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
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFF191716), Color(0xFF090808), Color(0xFF161413)),
                        center = c,
                        radius = r
                    ),
                    radius = r,
                    center = c
                )

                // Micro-grooves
                val grooveCount = 18
                for (i in 1..grooveCount) {
                    val frac = 0.44f + (i.toFloat() / grooveCount) * 0.53f
                    drawCircle(
                        color = Color(0xFFF6F1E7).copy(alpha = if (i % 4 == 0) 0.085f else 0.032f),
                        radius = r * frac,
                        center = c,
                        style = Stroke(width = 0.7.dp.toPx())
                    )
                }

                // Warm lacquer anisotropic sheen
                drawArc(
                    brush = Brush.sweepGradient(
                        0.0f to Color.Transparent,
                        0.09f to Color(0xFFF6F1E7).copy(alpha = 0.14f),
                        0.20f to Color.Transparent,
                        0.50f to Color.Transparent,
                        0.60f to colors.accent.copy(alpha = 0.18f),
                        0.72f to Color.Transparent,
                        1.0f to Color.Transparent
                    ),
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    style = Stroke(width = r * 0.50f)
                )

                // Outer chamfered rim
                drawCircle(
                    color = Color(0xFFF6F1E7).copy(alpha = 0.16f),
                    radius = r - 1.dp.toPx(),
                    center = c,
                    style = Stroke(width = 1.dp.toPx())
                )
            }

            // Center Record Label Art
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
                    .fillMaxSize(0.45f)
                    .border(2.dp, colors.accent.copy(alpha = 0.50f), CircleShape)
            )

            // Brushed Brass Spindle
            Canvas(modifier = Modifier.size(16.dp)) {
                drawCircle(color = Color(0xFF0A0908), radius = size.minDimension / 2f)
                drawCircle(color = Color(0xFFE6C88C), radius = size.minDimension * 0.28f)
            }
        }

        // Animated Pivoting Brushed-Aluminum Tonearm (Top-Right Gimbal)
        Canvas(modifier = Modifier.fillMaxSize()) {
            val pivot = Offset(size.width * 0.88f, size.height * 0.14f)
            val armLen = size.minDimension * 0.44f

            // Gimbal base ring
            drawCircle(
                color = Color(0xFF2B2724),
                radius = 15.dp.toPx(),
                center = pivot
            )
            drawCircle(
                color = Color(0x66F6F1E7),
                radius = 15.dp.toPx(),
                center = pivot,
                style = Stroke(width = 1.dp.toPx())
            )

            rotate(degrees = tonearmAngle, pivot = pivot) {
                val elbow = Offset(pivot.x - armLen * 0.12f, pivot.y + armLen * 0.72f)
                val stylus = Offset(pivot.x - armLen * 0.34f, pivot.y + armLen * 0.94f)

                // Counterweight behind pivot
                drawLine(
                    color = Color(0xFFB8AEA2),
                    start = Offset(pivot.x + 2.dp.toPx(), pivot.y - 12.dp.toPx()),
                    end = pivot,
                    strokeWidth = 5.dp.toPx(),
                    cap = StrokeCap.Round
                )

                // Main brushed-aluminum arm tube
                drawLine(
                    color = Color(0xFFE8E2D8),
                    start = pivot,
                    end = elbow,
                    strokeWidth = 3.2.dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = Color(0xFFD5CEC4),
                    start = elbow,
                    end = stylus,
                    strokeWidth = 3.2.dp.toPx(),
                    cap = StrokeCap.Round
                )

                // Headshell cartridge
                drawLine(
                    color = colors.accent,
                    start = Offset(
                        elbow.x + (stylus.x - elbow.x) * 0.55f,
                        elbow.y + (stylus.y - elbow.y) * 0.55f
                    ),
                    end = stylus,
                    strokeWidth = 6.5.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            // Center pivot cap screw
            drawCircle(color = colors.accent, radius = 4.5.dp.toPx(), center = pivot)
        }
    }
}

/**
 * Tactile Heart Burst Button: springs outward + emits 8 warm ember particles when favorited!
 */
@Composable
fun HeartBurstButton(
    isFavorite: Boolean,
    onClick: () -> Unit,
    iconSize: Dp = 22.dp,
    modifier: Modifier = Modifier
) {
    val colors = LocalTakamuraColors.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val burstProgress = remember { Animatable(0f) }
    val popScale = remember { Animatable(1f) }
    val tint by animateColorAsState(
        targetValue = if (isFavorite) colors.rose else colors.textSecondary,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "heartTint"
    )

    Box(
        modifier = modifier
            .size(iconSize + 18.dp)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                val becomingFav = !isFavorite
                onClick()
                scope.launch {
                    popScale.snapTo(if (becomingFav) 0.72f else 0.85f)
                    popScale.animateTo(
                        1f,
                        spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMedium
                        )
                    )
                }
                if (becomingFav) {
                    scope.launch {
                        burstProgress.snapTo(0f)
                        burstProgress.animateTo(1f, tween(420, easing = FastOutSlowInEasing))
                        burstProgress.snapTo(0f)
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        if (burstProgress.value > 0.01f) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val p = burstProgress.value
                val alpha = (1f - p).coerceIn(0f, 1f)
                val maxR = size.minDimension * 0.56f
                for (i in 0 until 8) {
                    val angle = (i * 45f) * (PI / 180.0)
                    val dist = maxR * (0.35f + p * 0.65f)
                    val pos = Offset(
                        center.x + (cos(angle) * dist).toFloat(),
                        center.y + (sin(angle) * dist).toFloat()
                    )
                    drawCircle(
                        color = if (i % 2 == 0) colors.rose.copy(alpha = alpha) else colors.amber.copy(alpha = alpha),
                        radius = (3.2.dp.toPx() * (1f - p * 0.6f)).coerceAtLeast(0.8f),
                        center = pos
                    )
                }
            }
        }
        Icon(
            imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
            contentDescription = if (isFavorite) "Remove favorite" else "Favorite",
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

/**
 * Material 3 Expressive Morphing Play/Pause Hero Button:
 * Smoothly morphs between a 10-point soft scalloped cookie (playing) and sleek circle (paused)
 * with a soft breathing aura halo while playing.
 */
@Composable
fun PolygonMorphPlayButton(
    isPlaying: Boolean,
    onClick: () -> Unit,
    size: Dp = 78.dp,
    modifier: Modifier = Modifier
) {
    val colors = LocalTakamuraColors.current
    val view = LocalView.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    val morphProgress by animateFloatAsState(
        targetValue = if (isPlaying) 1f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "m3PlayMorph"
    )
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.90f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "playPressScale"
    )

    val idleSpin = if (isPlaying) {
        val inf = rememberInfiniteTransition(label = "playPolygonSpin")
        val rot by inf.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 24_000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "polyRot"
        )
        rot
    } else {
        0f
    }

    val morph = remember {
        val circlePoly = RoundedPolygon.circle(numVertices = 10)
        val starPoly = RoundedPolygon.star(
            numVerticesPerRadius = 10,
            radius = 1f,
            innerRadius = 0.85f,
            rounding = CornerRounding(0.32f),
            innerRounding = CornerRounding(0.32f)
        )
        Morph(circlePoly, starPoly)
    }
    val androidPath = remember { android.graphics.Path() }

    Box(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null
            ) {
                view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                onClick()
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Soft warm halo behind hero play button
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        colors.accent.copy(alpha = if (isPlaying) 0.34f else 0.16f),
                        Color.Transparent
                    ),
                    radius = this.size.minDimension * 0.72f
                ),
                radius = this.size.minDimension * 0.72f
            )

            androidPath.reset()
            morph.toPath(morphProgress, androidPath)
            val composePath = androidPath.asComposePath()
            val matrix = Matrix().apply {
                scale(this@Canvas.size.width * 0.45f, this@Canvas.size.height * 0.45f)
                translate(this@Canvas.size.width / (this@Canvas.size.width * 0.90f), this@Canvas.size.height / (this@Canvas.size.height * 0.90f))
            }
            composePath.transform(matrix)

            rotate(degrees = idleSpin) {
                drawPath(
                    path = composePath,
                    brush = Brush.linearGradient(
                        colors = listOf(colors.accent, colors.accentSecondary)
                    )
                )
            }
        }

        Icon(
            imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
            contentDescription = if (isPlaying) "Pause" else "Play",
            tint = colors.onAccent,
            modifier = Modifier.size(size * 0.44f)
        )
    }
}

/**
 * Elastic Harmonic Wave Scrubber with A-B Loop highlight markers & JetBrains Mono floating tooltip.
 */
@Composable
fun ElasticWaveScrubber(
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
    val view = LocalView.current
    val density = LocalDensity.current

    var isScrubbing by remember { mutableStateOf(false) }
    var scrubFraction by remember { mutableFloatStateOf(0f) }
    var trackWidthPx by remember { mutableFloatStateOf(1f) }
    var lastHapticStep by remember { mutableIntStateOf(-1) }

    val safeDur = durationMs.coerceAtLeast(1L)
    val liveFraction = (positionMs.toFloat() / safeDur.toFloat()).coerceIn(0f, 1f)
    val displayFraction = if (isScrubbing) scrubFraction else liveFraction

    val waveAmp by animateFloatAsState(
        targetValue = if (wavyEnabled && isPlaying && !isScrubbing) 1f else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "waveAmp"
    )

    val phase = if (wavyEnabled && isPlaying) {
        val inf = rememberInfiniteTransition(label = "wavePhase")
        val p by inf.animateFloat(
            initialValue = 0f,
            targetValue = (PI * 2.0).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1500, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "phase"
        )
        p
    } else {
        0f
    }

    val thumbRadiusDp by animateDpAsState(
        targetValue = if (isScrubbing) 8.5.dp else 5.5.dp,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "thumbRadius"
    )

    val wavePath = remember { Path() }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(50.dp)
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
                    onDragCancel = {
                        isScrubbing = false
                    }
                )
            }
    ) {
        if (isScrubbing) {
            val previewMs = (scrubFraction * safeDur).toLong()
            val xPx = (scrubFraction * trackWidthPx).roundToInt()
            val bubbleOffsetX = (xPx - with(density) { 28.dp.roundToPx() })
                .coerceIn(0, (trackWidthPx - with(density) { 58.dp.toPx() }).roundToInt().coerceAtLeast(0))
            Box(
                modifier = Modifier
                    .offset { IntOffset(bubbleOffsetX, -with(density) { 10.dp.roundToPx() }) }
                    .clip(RoundedCornerShape(10.dp))
                    .background(colors.accent)
                    .padding(horizontal = 9.dp, vertical = 3.dp)
            ) {
                Text(
                    text = formatDuration(previewMs),
                    color = colors.onAccent,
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
            val pad = 7.dp.toPx()
            val usableW = (size.width - pad * 2f).coerceAtLeast(1f)
            val activeX = pad + usableW * displayFraction

            // Unplayed rail
            drawLine(
                color = Color(0xFFF6F1E7).copy(alpha = 0.16f),
                start = Offset(pad, cy),
                end = Offset(size.width - pad, cy),
                strokeWidth = 3.dp.toPx(),
                cap = StrokeCap.Round
            )

            // A-B Loop highlight bracket if active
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
                        strokeWidth = 8.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = colors.emerald,
                        start = Offset(xB, cy - 8.dp.toPx()),
                        end = Offset(xB, cy + 8.dp.toPx()),
                        strokeWidth = 2.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
                drawLine(
                    color = colors.emerald,
                    start = Offset(xA, cy - 8.dp.toPx()),
                    end = Offset(xA, cy + 8.dp.toPx()),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            // Played harmonic wave or clean line
            val playedLen = (activeX - pad).coerceAtLeast(0f)
            if (playedLen > 2f) {
                val ampPx = 3.4.dp.toPx() * waveAmp
                if (ampPx > 0.25f) {
                    wavePath.reset()
                    val stepPx = 3.5.dp.toPx()
                    val wavelengthPx = 24.dp.toPx()
                    var x = 0f
                    wavePath.moveTo(pad, cy)
                    while (x <= playedLen) {
                        val edgeFade = ((x / 18f).coerceIn(0f, 1f)) * (((playedLen - x) / 14f).coerceIn(0f, 1f))
                        val y = cy + sin((x / wavelengthPx) * (2f * PI.toFloat()) - phase) * ampPx * edgeFade
                        wavePath.lineTo(pad + x, y)
                        x += stepPx
                    }
                    wavePath.lineTo(activeX, cy)
                    drawPath(
                        path = wavePath,
                        brush = Brush.horizontalGradient(
                            colors = listOf(colors.accent, colors.accentSecondary),
                            startX = pad,
                            endX = activeX.coerceAtLeast(pad + 1f)
                        ),
                        style = Stroke(width = 3.4.dp.toPx(), cap = StrokeCap.Round)
                    )
                } else {
                    drawLine(
                        brush = Brush.horizontalGradient(
                            colors = listOf(colors.accent, colors.accentSecondary),
                            startX = pad,
                            endX = activeX.coerceAtLeast(pad + 1f)
                        ),
                        start = Offset(pad, cy),
                        end = Offset(activeX, cy),
                        strokeWidth = 3.6.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }

            val tr = thumbRadiusDp.toPx()
            drawCircle(
                color = colors.accent.copy(alpha = 0.28f),
                radius = tr * 1.9f,
                center = Offset(activeX, cy)
            )
            drawCircle(
                color = Color(0xFFF6F1E7),
                radius = tr,
                center = Offset(activeX, cy)
            )
        }
    }
}

/**
 * Compact 3-bar reactive playing indicator for track rows.
 */
@Composable
fun AnimatedSpectrumBars(
    isPlaying: Boolean,
    color: Color = LocalTakamuraColors.current.accent,
    modifier: Modifier = Modifier
) {
    val t = if (isPlaying) {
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

    Canvas(modifier = modifier.size(18.dp)) {
        val barCount = 3
        val gap = 2.2.dp.toPx()
        val barW = (size.width - gap * (barCount - 1)) / barCount
        val phases = floatArrayOf(0f, 1.9f, 3.6f)

        for (i in 0 until barCount) {
            val hFrac = if (isPlaying) {
                0.28f + 0.68f * ((sin(t + phases[i]) + 1f) * 0.5f)
            } else {
                if (i == 1) 0.45f else 0.25f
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

/**
 * Multi-bar ambient stereo VU visualizer for the Sculpted/Expressive Now Playing stage.
 */
@Composable
fun AmbientVuVisualizer(
    isPlaying: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = LocalTakamuraColors.current
    val phase = if (isPlaying) {
        val inf = rememberInfiniteTransition(label = "vuPulse")
        val v by inf.animateFloat(
            initialValue = 0f,
            targetValue = (PI * 2.0).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1200, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "vuPhase"
        )
        v
    } else {
        0f
    }

    Canvas(modifier = modifier.fillMaxWidth().height(26.dp)) {
        val bars = 24
        val gap = 4.dp.toPx()
        val barW = ((size.width - gap * (bars - 1)) / bars).coerceAtLeast(2f)
        val centerIdx = (bars - 1) / 2f
        for (i in 0 until bars) {
            val distFromCenter = 1f - (abs(i - centerIdx) / centerIdx).coerceIn(0f, 1f)
            val env = 0.25f + 0.75f * distFromCenter
            val wave = if (isPlaying) {
                val s1 = sin(phase * 2f + i * 0.65f)
                val s2 = cos(phase * 3f - i * 0.42f)
                (0.22f + 0.76f * ((s1 * 0.55f + s2 * 0.45f + 1f) * 0.5f)) * env
            } else {
                0.14f + 0.10f * distFromCenter
            }
            val bh = (size.height * wave).coerceAtLeast(3.dp.toPx())
            val x = i * (barW + gap)
            val y = (size.height - bh) / 2f
            drawRoundRect(
                brush = Brush.verticalGradient(
                    listOf(colors.accent, colors.accentSecondary.copy(alpha = 0.75f))
                ),
                topLeft = Offset(x, y),
                size = Size(barW, bh),
                cornerRadius = CornerRadius(barW / 2f, barW / 2f)
            )
        }
    }
}

/**
 * Tactile Studio Toggle Switch.
 */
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
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "switchOffset"
    )
    val trackColor by animateColorAsState(
        targetValue = if (checked) colors.accent else colors.subtleSurface,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "switchTrack"
    )

    Box(
        modifier = modifier
            .width(48.dp)
            .height(28.dp)
            .clip(CircleShape)
            .background(trackColor)
            .border(
                width = 0.8.dp,
                color = if (checked) colors.accent.copy(alpha = 0.6f) else colors.hairline,
                shape = CircleShape
            )
            .clickable {
                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                onCheckedChange(!checked)
            }
            .padding(2.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(22.dp)
                .clip(CircleShape)
                .background(if (checked) colors.onAccent else Color(0xFFF6F1E7))
        )
    }
}

/**
 * Tactile Precision Rotary Dial for Sound Studio DSP (Bass Boost / Loudness).
 */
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
            .size(116.dp)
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
            val stroke = 6.dp.toPx()
            val pad = 10.dp.toPx()
            val arcSize = Size(size.width - pad * 2f, size.height - pad * 2f)
            val topLeft = Offset(pad, pad)

            drawArc(
                color = Color(0xFFF6F1E7).copy(alpha = 0.12f),
                startAngle = 135f,
                sweepAngle = 270f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
            if (fraction > 0.01f) {
                drawArc(
                    brush = Brush.sweepGradient(listOf(accentColor, colors.accentSecondary, accentColor)),
                    startAngle = 135f,
                    sweepAngle = 270f * fraction.coerceIn(0f, 1f),
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
            }
            // Inner anodized dial
            drawCircle(
                color = colors.surfaceElevated,
                radius = size.minDimension * 0.30f
            )
            drawCircle(
                color = colors.hairline,
                radius = size.minDimension * 0.30f,
                style = Stroke(width = 0.8.dp.toPx())
            )
        }
        androidx.compose.foundation.layout.Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = valueText,
                color = colors.textPrimary,
                fontFamily = TakamuraMonoFont,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = label,
                color = colors.textSecondary,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.SemiBold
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
        containerColor = colors.sheetGlass,
        contentColor = colors.textPrimary,
        shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 12.dp, bottom = 8.dp)
                    .width(40.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(Color(0xFFF6F1E7).copy(alpha = 0.24f))
            )
        },
        content = content
    )
}
