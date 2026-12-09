package com.takamura.ui.motion

import android.content.Context
import android.graphics.Matrix
import android.graphics.Path as AndroidPath
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.withInfiniteAnimationFrameNanos
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.graphics.shapes.CornerRounding
import androidx.graphics.shapes.Morph
import androidx.graphics.shapes.RoundedPolygon
import androidx.graphics.shapes.circle
import androidx.graphics.shapes.rectangle
import androidx.graphics.shapes.star
import androidx.graphics.shapes.toPath
import com.takamura.ui.theme.LocalReducedMotion
import com.takamura.ui.theme.LocalTakamuraColors
import com.takamura.ui.theme.TakamuraMonoFont
import com.takamura.ui.theme.TakamuraTouch
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

// =========================================================================================
// 1. SHINRA PHYSICAL SPRING TOKENS
// =========================================================================================

object ShinraSprings {
    val MechanicalDetent = spring<Float>(dampingRatio = 0.85f, stiffness = 1400f)
    val ElasticSheet = spring<Float>(dampingRatio = 0.82f, stiffness = 380f)
    val PaperGlide = spring<Float>(dampingRatio = 0.92f, stiffness = 240f)
    val ZeroBounceEffect = spring<Float>(dampingRatio = 1.0f, stiffness = 1800f)
}

// =========================================================================================
// 2. REUSABLE EXPRESSIVE MORPH POLYGON SHAPE (androidx.graphics.shapes)
// =========================================================================================

/**
 * Reusable Compose [Shape] that converts [morph] at [percentage] normalized from `[-1..1]`
 * into `[0..size.width, 0..size.height]` using a reused [Matrix] and [AndroidPath].
 */
class MorphPolygonShape(
    private val morph: Morph,
    private val percentage: Float
) : Shape {
    private val matrix = Matrix()
    private val androidPath = AndroidPath()

    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        androidPath.rewind()
        morph.toPath(progress = percentage.coerceIn(0f, 1f), path = androidPath)
        matrix.reset()
        matrix.setScale(size.width * 0.5f, size.height * 0.5f)
        matrix.postTranslate(size.width * 0.5f, size.height * 0.5f)
        androidPath.transform(matrix)
        return Outline.Generic(androidPath.asComposePath())
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is MorphPolygonShape) return false
        return morph === other.morph && percentage == other.percentage
    }

    override fun hashCode(): Int {
        var result = System.identityHashCode(morph)
        result = 31 * result + percentage.hashCode()
        return result
    }
}

// =========================================================================================
// 3. EXPRESSIVE MORPH PLAY/PAUSE BUTTON (Squircle <-> 12-Scallop Cookie)
// =========================================================================================

private val SquirclePlayPolygon: RoundedPolygon = RoundedPolygon.rectangle(
    width = 2f,
    height = 2f,
    rounding = CornerRounding(radius = 0.56f, smoothing = 0.72f)
)

private val Scallop12PlayPolygon: RoundedPolygon = RoundedPolygon.star(
    numVerticesPerRadius = 12,
    radius = 1f,
    innerRadius = 0.86f,
    rounding = CornerRounding(radius = 0.24f, smoothing = 0.55f),
    innerRounding = CornerRounding(radius = 0.24f, smoothing = 0.55f)
)

private val PlayPauseMorph: Morph = Morph(SquirclePlayPolygon, Scallop12PlayPolygon)

/**
 * M3 Expressive / Braun-meets-Tokyo morphing Play/Pause button.
 * - Paused: calm rounded squircle.
 * - Playing: morphs via [ShinraSprings.MechanicalDetent] into a gently breathing 12-scallop
 *   polygon rotating slowly at 8°/sec while the Play/Pause glyph stays dead-upright.
 */
@Composable
fun ExpressiveMorphPlayButton(
    isPlaying: Boolean,
    onClick: () -> Unit,
    size: Dp = 68.dp,
    iconSize: Dp = 32.dp,
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    val colors = LocalTakamuraColors.current
    val reducedMotion = LocalReducedMotion.current
    val view = LocalView.current

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val morphProgress by animateFloatAsState(
        targetValue = if (isPlaying) 1f else 0f,
        animationSpec = if (reducedMotion) tween(0) else ShinraSprings.MechanicalDetent,
        label = "playButtonMorph"
    )
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed && !reducedMotion) 0.91f else 1f,
        animationSpec = ShinraSprings.MechanicalDetent,
        label = "playButtonSquash"
    )

    // Continuous 8°/sec rotation & subtle breathing read ONLY in graphicsLayer (0 recompositions)
    val rotationDegState = remember { mutableFloatStateOf(0f) }
    val breathPhaseState = remember { mutableFloatStateOf(0f) }

    LaunchedEffect(isPlaying, reducedMotion) {
        if (!isPlaying || reducedMotion) return@LaunchedEffect
        var lastNs = 0L
        while (true) {
            withInfiniteAnimationFrameNanos { frameNs ->
                if (lastNs != 0L) {
                    val dt = ((frameNs - lastNs) / 1_000_000_000f).coerceIn(0f, 0.05f)
                    rotationDegState.floatValue = (rotationDegState.floatValue + dt * 8f) % 360f
                    breathPhaseState.floatValue = (breathPhaseState.floatValue + dt * 2.2f) % (PI.toFloat() * 200f)
                }
                lastNs = frameNs
            }
        }
    }

    val containerShape = remember(morphProgress) {
        MorphPolygonShape(PlayPauseMorph, morphProgress)
    }

    val buttonSizeDp = size
    val outerSize = if (compact) buttonSizeDp else buttonSizeDp + 16.dp
    val accentColor = colors.accent

    Box(
        modifier = modifier.size(outerSize),
        contentAlignment = Alignment.Center
    ) {
        // Subtle ambient acoustic ring when playing in hero (non-compact) mode
        if (!compact && isPlaying && !reducedMotion) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawWithCache {
                        val baseR = buttonSizeDp.toPx() * 0.5f
                        val maxExpand = 8.dp.toPx()
                        val ringGapPx = 2.dp.toPx()
                        val ringStroke = Stroke(width = 1.4.dp.toPx())
                        onDrawBehind {
                            val pulse = (sin(breathPhaseState.floatValue) * 0.5f + 0.5f)
                            val ringR = baseR + ringGapPx + maxExpand * pulse
                            val alpha = (1f - pulse * 0.65f) * 0.34f
                            drawCircle(
                                color = accentColor.copy(alpha = alpha),
                                radius = ringR,
                                style = ringStroke
                            )
                        }
                    }
            )
        }

        // Tactile clickable hit box containing rotating polygon layer + upright glyph layer
        Box(
            modifier = Modifier
                .size(buttonSizeDp)
                .graphicsLayer {
                    scaleX = pressScale
                    scaleY = pressScale
                }
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    role = Role.Button
                ) {
                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    onClick()
                },
            contentAlignment = Alignment.Center
        ) {
            // Rotating outer morphed polygon fill (zero recompositions while playing)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val breath = if (isPlaying && !reducedMotion) {
                            1f + sin(breathPhaseState.floatValue) * 0.018f
                        } else {
                            1f
                        }
                        rotationZ = rotationDegState.floatValue
                        scaleX = breath
                        scaleY = breath
                        shape = containerShape
                        clip = true
                    }
                    .background(colors.primaryButton)
            )

            // Dead-upright Play/Pause icon overlay
            AnimatedContent(
                targetState = isPlaying,
                transitionSpec = {
                    (scaleIn(
                        initialScale = 0.72f,
                        animationSpec = ShinraSprings.MechanicalDetent
                    ) + fadeIn(tween(130))) togetherWith
                        (scaleOut(targetScale = 0.72f, animationSpec = tween(100)) + fadeOut(tween(90)))
                },
                label = "expressivePlayPauseIcon"
            ) { playing ->
                Icon(
                    imageVector = if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (playing) "Pause" else "Play",
                    tint = colors.onPrimaryButton,
                    modifier = Modifier
                        .size(iconSize)
                        .offset(x = if (playing) 0.dp else 1.5.dp)
                )
            }
        }
    }
}

// =========================================================================================
// 4. EXPRESSIVE STAGE MORPH BADGE (5 Visual Stage Shapes)
// =========================================================================================

private val StagePolygons: List<RoundedPolygon> = listOf(
    // 0: Sleeve — architectural rounded squircle
    RoundedPolygon.rectangle(
        width = 2f,
        height = 2f,
        rounding = CornerRounding(radius = 0.48f, smoothing = 0.7f)
    ),
    // 1: Turntable — pure vinyl circle
    RoundedPolygon.circle(
        numVertices = 12,
        radius = 1f
    ),
    // 2: Waves — rounded acoustic hexagon
    RoundedPolygon(
        numVertices = 6,
        radius = 1f,
        rounding = CornerRounding(radius = 0.34f, smoothing = 0.6f)
    ),
    // 3: Aurora — 4-petal silk clover
    RoundedPolygon.star(
        numVerticesPerRadius = 4,
        radius = 1f,
        innerRadius = 0.74f,
        rounding = CornerRounding(radius = 0.34f, smoothing = 0.65f),
        innerRounding = CornerRounding(radius = 0.34f, smoothing = 0.65f)
    ),
    // 4: Kintsugi — 8-scallop Japanese crest
    RoundedPolygon.star(
        numVerticesPerRadius = 8,
        radius = 1f,
        innerRadius = 0.84f,
        rounding = CornerRounding(radius = 0.24f, smoothing = 0.55f),
        innerRounding = CornerRounding(radius = 0.24f, smoothing = 0.55f)
    )
)

/**
 * Morphs container shape smoothly across the 5 Now Playing visual stages + bounces crisply on tap.
 */
@Composable
fun ExpressiveStageMorphBadge(
    stageIndex: Int,
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalTakamuraColors.current
    val reducedMotion = LocalReducedMotion.current
    val view = LocalView.current

    val normalizedStage = ((stageIndex % StagePolygons.size) + StagePolygons.size) % StagePolygons.size
    var prevStage by remember { mutableIntStateOf(normalizedStage) }
    val morphAnim = remember { Animatable(1f) }
    val currentMorph = remember(prevStage, normalizedStage) {
        Morph(StagePolygons[prevStage], StagePolygons[normalizedStage])
    }

    LaunchedEffect(normalizedStage) {
        if (prevStage != normalizedStage) {
            if (reducedMotion) {
                morphAnim.snapTo(1f)
            } else {
                morphAnim.snapTo(0f)
                morphAnim.animateTo(1f, ShinraSprings.MechanicalDetent)
            }
            prevStage = normalizedStage
        }
    }

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed && !reducedMotion) 0.88f else 1f,
        animationSpec = ShinraSprings.MechanicalDetent,
        label = "stageBadgePress"
    )

    val badgeShape = remember(currentMorph, morphAnim.value) {
        MorphPolygonShape(currentMorph, morphAnim.value)
    }

    Box(
        modifier = modifier
            .size(TakamuraTouch.min)
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = false, radius = 24.dp),
                role = Role.Button
            ) {
                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                onClick()
            },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(badgeShape)
                .background(colors.surfaceElevated.copy(alpha = 0.92f))
                .border(1.dp, colors.accent.copy(alpha = 0.45f), badgeShape),
            contentAlignment = Alignment.Center
        ) {
            AnimatedContent(
                targetState = icon,
                transitionSpec = {
                    (scaleIn(initialScale = 0.75f, animationSpec = ShinraSprings.MechanicalDetent) +
                        fadeIn(tween(140))) togetherWith
                        (scaleOut(targetScale = 0.75f, animationSpec = tween(100)) + fadeOut(tween(90)))
                },
                label = "stageBadgeIcon"
            ) { currentIcon ->
                Icon(
                    imageVector = currentIcon,
                    contentDescription = contentDescription,
                    tint = colors.accent,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

// =========================================================================================
// 5. HOLOGRAPHIC GYROSCOPE TILT CARD (Sensor.TYPE_GAME_ROTATION_VECTOR + Foil AGSL)
// =========================================================================================

/**
 * Interactive 3D gyroscope tilt jacket card using [Sensor.TYPE_GAME_ROTATION_VECTOR] (graceful
 * fallback if absent). Low-pass filters pitch/roll with zero recompositions per sensor event,
 * applies ±6° perspective tilt via `graphicsLayer`, and layers [holographicFoilSheen].
 */
@Composable
fun HolographicTiltCard(
    enabled: Boolean,
    cornerRadius: Dp = 20.dp,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val context = LocalContext.current
    val reducedMotion = LocalReducedMotion.current
    val active = enabled && !reducedMotion

    val tiltXState = remember { mutableFloatStateOf(0f) }
    val tiltYState = remember { mutableFloatStateOf(0f) }

    DisposableEffect(active, context) {
        if (!active) {
            tiltXState.floatValue = 0f
            tiltYState.floatValue = 0f
            return@DisposableEffect onDispose {}
        }

        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val rotationSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_GAME_ROTATION_VECTOR)
        if (sensorManager == null || rotationSensor == null) {
            tiltXState.floatValue = 0f
            tiltYState.floatValue = 0f
            return@DisposableEffect onDispose {}
        }

        val rotationMatrix = FloatArray(9)
        val orientation = FloatArray(3)
        var hasBaseline = false
        var basePitch = 0f
        var baseRoll = 0f
        var smoothX = 0f
        var smoothY = 0f

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
                SensorManager.getOrientation(rotationMatrix, orientation)
                val pitch = orientation[1]
                val roll = orientation[2]

                if (!hasBaseline) {
                    basePitch = pitch
                    baseRoll = roll
                    hasBaseline = true
                } else {
                    // Ultra-gentle baseline recentering so natural hand posture stays centered
                    basePitch += (pitch - basePitch) * 0.008f
                    baseRoll += (roll - baseRoll) * 0.008f
                }

                // ±0.42 rad (~24°) physical tilt maps to full -1..+1 normalized range
                val targetX = ((roll - baseRoll) / 0.42f).coerceIn(-1f, 1f)
                val targetY = ((pitch - basePitch) / 0.42f).coerceIn(-1f, 1f)

                smoothX += (targetX - smoothX) * 0.16f
                smoothY += (targetY - smoothY) * 0.16f

                tiltXState.floatValue = smoothX
                tiltYState.floatValue = smoothY
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }

        sensorManager.registerListener(listener, rotationSensor, SensorManager.SENSOR_DELAY_GAME)
        onDispose {
            sensorManager.unregisterListener(listener)
            tiltXState.floatValue = 0f
            tiltYState.floatValue = 0f
        }
    }

    val shape = RoundedCornerShape(cornerRadius)
    Box(
        modifier = modifier
            .graphicsLayer {
                if (active) {
                    rotationY = tiltXState.floatValue * 6f
                    rotationX = -tiltYState.floatValue * 6f
                    cameraDistance = 14f * density
                }
            }
            .clip(shape)
            .holographicFoilSheen(
                tiltXProvider = { tiltXState.floatValue },
                tiltYProvider = { tiltYState.floatValue },
                cornerRadius = cornerRadius,
                enabled = active,
                intensity = 0.22f
            ),
        contentAlignment = Alignment.Center,
        content = content
    )
}

// =========================================================================================
// 6. ZERO-ALLOCATION LIVE 32-BAR FFT STUDIO SPECTRUM VISUALIZER WITH GRAVITY PEAKS
// =========================================================================================

/**
 * Zero-allocation 32-bar studio spectrum visualizer with falling gravity peak-hold dots.
 * Reads real PCM FFT bands from [bandsProvider] when live signal is present, and seamlessly
 * falls back to smooth deterministic multi-harmonic waves when null/silent (e.g. hardware offload).
 */
@Composable
fun LiveFftStudioVisualizer(
    isPlaying: Boolean,
    bandsProvider: () -> FloatArray?,
    peaksProvider: () -> FloatArray?,
    primaryColor: Color,
    secondaryColor: Color,
    modifier: Modifier = Modifier
) {
    val colors = LocalTakamuraColors.current
    val reducedMotion = LocalReducedMotion.current
    val barCount = 32

    // Pre-allocated state arrays — ZERO per-frame allocations
    val smoothedBars = remember { FloatArray(barCount) { 0.08f } }
    val gravityPeaks = remember { FloatArray(barCount) { 0.10f } }
    val peakVelocities = remember { FloatArray(barCount) { 0f } }
    val phaseState = remember { mutableFloatStateOf(0f) }
    val energyState = remember { mutableFloatStateOf(if (isPlaying) 1f else 0.14f) }

    LaunchedEffect(isPlaying, reducedMotion) {
        if (reducedMotion) {
            energyState.floatValue = if (isPlaying) 0.55f else 0.14f
            return@LaunchedEffect
        }
        var lastNs = 0L
        while (true) {
            withInfiniteAnimationFrameNanos { frameNs ->
                if (lastNs != 0L) {
                    val dt = ((frameNs - lastNs) / 1_000_000_000f).coerceIn(0f, 0.05f)
                    val targetEnergy = if (isPlaying) 1f else 0.14f
                    energyState.floatValue += (targetEnergy - energyState.floatValue) * (dt * 7f).coerceIn(0.04f, 0.35f)
                    if (isPlaying || energyState.floatValue > 0.16f) {
                        phaseState.floatValue = (phaseState.floatValue + dt * 4.2f) % (PI.toFloat() * 200f)
                    }

                    val liveBands = if (isPlaying) bandsProvider() else null
                    val livePeaks = if (isPlaying) peaksProvider() else null
                    var liveEnergySum = 0f
                    if (liveBands != null && liveBands.isNotEmpty()) {
                        val checkCount = minOf(liveBands.size, barCount)
                        for (i in 0 until checkCount) {
                            liveEnergySum += liveBands[i]
                        }
                    }
                    val hasLiveFft = liveBands != null && liveEnergySum > 0.02f
                    val phase = phaseState.floatValue
                    val energy = energyState.floatValue

                    for (i in 0 until barCount) {
                        val target = if (hasLiveFft && liveBands != null) {
                            val srcIdx = (i * liveBands.size / barCount).coerceIn(0, liveBands.lastIndex)
                            liveBands[srcIdx].coerceIn(0.06f, 1f) * energy
                        } else {
                            val centerDist = abs((i + 0.5f) - barCount * 0.5f) / (barCount * 0.5f)
                            val env = (1f - centerDist * 0.55f).coerceIn(0.24f, 1f)
                            val w1 = sin(phase * 1.15f + i * 0.44f)
                            val w2 = cos(phase * 1.88f - i * 0.31f) * 0.55f
                            val w3 = sin(phase * 3.12f + i * 0.79f) * 0.28f
                            (((w1 + w2 + w3) * 0.34f + 0.52f).coerceIn(0.08f, 1f)) * env * energy
                        }

                        // Fast attack, smooth studio release
                        val coeff = if (target > smoothedBars[i]) {
                            (dt * 26f).coerceIn(0.25f, 0.72f)
                        } else {
                            (dt * 11f).coerceIn(0.08f, 0.35f)
                        }
                        val nextVal = smoothedBars[i] + (target - smoothedBars[i]) * coeff
                        smoothedBars[i] = nextVal

                        // Gravity peak-hold tracking
                        val providedPeak = if (hasLiveFft && livePeaks != null && livePeaks.isNotEmpty()) {
                            val pIdx = (i * livePeaks.size / barCount).coerceIn(0, livePeaks.lastIndex)
                            livePeaks[pIdx].coerceIn(0f, 1f) * energy
                        } else {
                            0f
                        }
                        val peakFloor = max(nextVal, providedPeak)
                        if (peakFloor >= gravityPeaks[i]) {
                            gravityPeaks[i] = peakFloor
                            peakVelocities[i] = 0f
                        } else {
                            peakVelocities[i] += dt * 1.65f
                            gravityPeaks[i] = (gravityPeaks[i] - peakVelocities[i] * dt).coerceAtLeast(nextVal)
                        }
                    }
                }
                lastNs = frameNs
            }
        }
    }

    val hairlineColor = colors.hairline
    val peakColor = lerp(primaryColor, Color.White, 0.45f)

    Box(
        modifier = modifier.drawWithCache {
            val gap = 3.2.dp.toPx()
            val barW = ((size.width - gap * (barCount - 1)) / barCount).coerceAtLeast(2f)
            val cornerR = CornerRadius(barW * 0.5f, barW * 0.5f)
            val baselineY = size.height - 6.dp.toPx()
            val maxBarH = (size.height - 14.dp.toPx()).coerceAtLeast(8f)
            val minBarH = 4.dp.toPx()
            val peakDotR = (barW * 0.42f).coerceIn(1.6f, 3.2.dp.toPx())
            val peakGapPx = 4.dp.toPx()
            val strokeHairline = 0.8.dp.toPx()

            // Single cached vertical gradient brush for all 32 bars — 0 bytes/frame allocation!
            val barGradient = Brush.verticalGradient(
                colors = listOf(
                    secondaryColor,
                    primaryColor,
                    primaryColor.copy(alpha = 0.48f)
                ),
                startY = baselineY - maxBarH,
                endY = baselineY
            )

            onDrawBehind {
                // Read phaseState to subscribe draw phase cleanly to frame loop
                val activeEnergy = energyState.floatValue
                @Suppress("UNUSED_VARIABLE")
                val frameTick = phaseState.floatValue

                drawLine(
                    color = hairlineColor,
                    start = Offset(0f, baselineY + 1.5f),
                    end = Offset(size.width, baselineY + 1.5f),
                    strokeWidth = strokeHairline
                )

                for (i in 0 until barCount) {
                    val v = smoothedBars[i].coerceIn(0.04f, 1f)
                    val h = (maxBarH * v).coerceAtLeast(minBarH)
                    val x = i * (barW + gap)
                    val topY = baselineY - h

                    drawRoundRect(
                        brush = barGradient,
                        topLeft = Offset(x, topY),
                        size = Size(barW, h),
                        cornerRadius = cornerR
                    )

                    if (activeEnergy > 0.22f) {
                        val peakV = gravityPeaks[i].coerceIn(v, 1f)
                        val peakY = (baselineY - maxBarH * peakV - peakGapPx).coerceAtLeast(peakDotR)
                        drawCircle(
                            color = peakColor.copy(alpha = (0.35f + peakV * 0.58f).coerceIn(0f, 0.95f)),
                            radius = peakDotR,
                            center = Offset(x + barW * 0.5f, peakY)
                        )
                    }
                }
            }
        }
    )
}

// =========================================================================================
// 7. KINTSUGI FFT RING STAGE (5th Now Playing Visual Stage)
// =========================================================================================

private val KintsugiGold = Color(0xFFE5B85C)

/**
 * Full 5th Now Playing visual stage combining [KintsugiGoldWaveBackdrop], a 64-spoke live-FFT /
 * harmonic golden-accent radial halo ring (zero per-frame allocations!), and the floating crisp
 * center jacket ([centerContent]).
 */
@Composable
fun KintsugiFftRingStage(
    isPlaying: Boolean,
    bandsProvider: () -> FloatArray?,
    bassEnergyProvider: () -> Float,
    primaryColor: Color,
    secondaryColor: Color,
    modifier: Modifier = Modifier,
    centerContent: @Composable BoxScope.() -> Unit
) {
    val reducedMotion = LocalReducedMotion.current
    val spokeCount = 64

    // Pre-allocated unit circle trig & smoothing buffers (0 allocations/frame)
    val cosTable = remember {
        FloatArray(spokeCount) { i ->
            cos((i.toDouble() / spokeCount) * 2.0 * PI - PI * 0.5).toFloat()
        }
    }
    val sinTable = remember {
        FloatArray(spokeCount) { i ->
            sin((i.toDouble() / spokeCount) * 2.0 * PI - PI * 0.5).toFloat()
        }
    }
    val smoothedSpokes = remember { FloatArray(spokeCount) { 0.16f } }
    val phaseState = remember { mutableFloatStateOf(0f) }
    val bassBreathState = remember { mutableFloatStateOf(0f) }

    LaunchedEffect(isPlaying, reducedMotion) {
        if (!isPlaying || reducedMotion) {
            bassBreathState.floatValue = 0f
            return@LaunchedEffect
        }
        var lastNs = 0L
        while (true) {
            withInfiniteAnimationFrameNanos { frameNs ->
                if (lastNs != 0L) {
                    val dt = ((frameNs - lastNs) / 1_000_000_000f).coerceIn(0f, 0.05f)
                    phaseState.floatValue = (phaseState.floatValue + dt * 3.1f) % (PI.toFloat() * 200f)

                    val targetBass = bassEnergyProvider().coerceIn(0f, 1.2f)
                    bassBreathState.floatValue += (targetBass - bassBreathState.floatValue) * (dt * 12f).coerceIn(0.06f, 0.35f)

                    val liveBands = bandsProvider()
                    var liveSum = 0f
                    if (liveBands != null && liveBands.isNotEmpty()) {
                        for (j in liveBands.indices) liveSum += liveBands[j]
                    }
                    val hasLiveFft = liveBands != null && liveSum > 0.02f
                    val phase = phaseState.floatValue

                    for (i in 0 until spokeCount) {
                        val target = if (hasLiveFft && liveBands != null) {
                            // Mirror FFT symmetrically around the ring for balanced Japanese crest geometry
                            val mirrorIdx = if (i < spokeCount / 2) i else spokeCount - 1 - i
                            val bandIdx = (mirrorIdx * liveBands.size / (spokeCount / 2)).coerceIn(0, liveBands.lastIndex)
                            liveBands[bandIdx].coerceIn(0.10f, 1f)
                        } else {
                            val w1 = sin(phase * 1.1f + i * 0.39f)
                            val w2 = cos(phase * 1.75f - i * 0.24f) * 0.55f
                            val w3 = sin(phase * 2.85f + i * 0.72f) * 0.30f
                            ((w1 + w2 + w3) * 0.30f + 0.48f).coerceIn(0.12f, 1f)
                        }
                        val coeff = if (target > smoothedSpokes[i]) {
                            (dt * 24f).coerceIn(0.2f, 0.68f)
                        } else {
                            (dt * 10f).coerceIn(0.08f, 0.30f)
                        }
                        smoothedSpokes[i] += (target - smoothedSpokes[i]) * coeff
                    }
                }
                lastNs = frameNs
            }
        }
    }

    val goldWarm = remember(primaryColor) { lerp(KintsugiGold, primaryColor, 0.28f) }
    val accentGlow = remember(primaryColor, secondaryColor) { lerp(primaryColor, secondaryColor, 0.5f) }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(24.dp))
            .liquidGlassSurface(cornerRadius = 24.dp, rimWidth = 1.25.dp),
        contentAlignment = Alignment.Center
    ) {
        // Layer 1: Kintsugi Gold Wave FP16 AGSL shader backdrop
        KintsugiGoldWaveBackdrop(
            isPlaying = isPlaying,
            bassEnergyProvider = bassEnergyProvider,
            primaryColor = primaryColor,
            goldColor = KintsugiGold,
            modifier = Modifier.fillMaxSize()
        )

        // Layer 2: 64-spoke live-FFT / harmonic golden-accent radial halo ring (0 alloc/frame)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val minDim = size.minDimension
                    val cx = size.width * 0.5f
                    val cy = size.height * 0.5f
                    val innerR = minDim * 0.335f
                    val maxSpokeLen = minDim * 0.135f
                    val minSpokeLen = 3.dp.toPx()
                    val spokeStroke = 2.dp.toPx()
                    val ringStrokeObj = Stroke(width = 1.dp.toPx())
                    val bassScalePx = 5.dp.toPx()
                    val innerRingOffsetPx = 2.dp.toPx()

                    onDrawBehind {
                        @Suppress("UNUSED_VARIABLE")
                        val frameTick = phaseState.floatValue
                        val bassBoost = bassBreathState.floatValue
                        val activeRadius = innerR + bassBoost * bassScalePx

                        // Fine gold inner lacquer ring
                        drawCircle(
                            color = KintsugiGold.copy(alpha = 0.28f + bassBoost * 0.22f),
                            radius = activeRadius - innerRingOffsetPx,
                            center = Offset(cx, cy),
                            style = ringStrokeObj
                        )

                        for (i in 0 until spokeCount) {
                            val amp = if (isPlaying && !reducedMotion) smoothedSpokes[i] else 0.18f
                            val len = (maxSpokeLen * amp + minSpokeLen)
                            val c = cosTable[i]
                            val s = sinTable[i]
                            val startX = cx + c * activeRadius
                            val startY = cy + s * activeRadius
                            val endX = cx + c * (activeRadius + len)
                            val endY = cy + s * (activeRadius + len)

                            val spokeColor = if (i % 4 == 0) {
                                KintsugiGold.copy(alpha = (0.45f + amp * 0.52f).coerceIn(0f, 0.96f))
                            } else if (i % 2 == 0) {
                                goldWarm.copy(alpha = (0.34f + amp * 0.52f).coerceIn(0f, 0.88f))
                            } else {
                                accentGlow.copy(alpha = (0.28f + amp * 0.48f).coerceIn(0f, 0.82f))
                            }

                            drawLine(
                                color = spokeColor,
                                start = Offset(startX, startY),
                                end = Offset(endX, endY),
                                strokeWidth = spokeStroke,
                                cap = StrokeCap.Round
                            )
                        }
                    }
                }
        )

        // Layer 3: Floating crisp center album jacket with subtle bass-synced breathing scale
        Box(
            modifier = Modifier
                .fillMaxSize(0.60f)
                .graphicsLayer {
                    val scale = 1f + bassBreathState.floatValue * 0.028f
                    scaleX = scale
                    scaleY = scale
                }
                .clip(CircleShape)
                .border(1.4.dp, KintsugiGold.copy(alpha = 0.55f), CircleShape),
            contentAlignment = Alignment.Center,
            content = centerContent
        )
    }
}

// =========================================================================================
// 8. JAPANESE LISTENING RHYTHM HEATMAP GRID (聴取暦 — 4 Weeks × 7 Days)
// =========================================================================================

private val HeatmapDayLabels = listOf("M", "T", "W", "T", "F", "S", "S")

/**
 * Clean 4-week × 7-day (28-day) Japanese listening rhythm heatmap (`聴取暦`) with staggered
 * entrance animation and intensity levels (`0`, `1–2`, `3–5`, `6+` spins). Self-contained.
 */
@Composable
fun ListeningHeatmapGrid(
    dailyPlayCounts: List<Int>,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val colors = LocalTakamuraColors.current
    val reducedMotion = LocalReducedMotion.current

    // Normalize input safely into exactly 28 chronological cells (oldest -> today)
    val cells = remember(dailyPlayCounts) {
        if (dailyPlayCounts.size >= 28) {
            dailyPlayCounts.takeLast(28)
        } else {
            List(28 - dailyPlayCounts.size) { 0 } + dailyPlayCounts
        }
    }

    val revealProgress = remember(cells) { Animatable(if (reducedMotion) 1f else 0f) }
    LaunchedEffect(cells, reducedMotion) {
        if (reducedMotion) {
            revealProgress.snapTo(1f)
        } else {
            revealProgress.snapTo(0f)
            delay(40L)
            revealProgress.animateTo(1f, ShinraSprings.PaperGlide)
        }
    }

    val level0 = colors.trackRail.copy(alpha = if (colors.isLight) 0.55f else 0.45f)
    val level1 = accentColor.copy(alpha = 0.28f)
    val level2 = accentColor.copy(alpha = 0.60f)
    val level3 = accentColor.copy(alpha = 0.96f)

    fun colorForCount(count: Int): Color = when {
        count <= 0 -> level0
        count <= 2 -> level1
        count <= 5 -> level2
        else -> level3
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(colors.surface)
            .border(0.8.dp, colors.hairline, RoundedCornerShape(16.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Header row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "聴取暦 · 28 DAYS",
                color = colors.textPrimary,
                fontFamily = TakamuraMonoFont,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
            val totalSpins = remember(cells) { cells.sum() }
            Text(
                text = "$totalSpins SPINS",
                color = accentColor,
                fontFamily = TakamuraMonoFont,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                softWrap = false
            )
        }

        // Weekday column markers
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            HeatmapDayLabels.forEach { day ->
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = day,
                        color = colors.textMuted,
                        fontFamily = TakamuraMonoFont,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }

        // 4 weeks × 7 days matrix
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            for (week in 0 until 4) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    for (day in 0 until 7) {
                        val idx = week * 7 + day
                        val count = cells[idx]
                        val tileColor = colorForCount(count)
                        val staggerOffset = (idx.toFloat() / 28f) * 0.45f

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1.25f)
                                .graphicsLayer {
                                    val p = ((revealProgress.value - staggerOffset) / (1f - staggerOffset))
                                        .coerceIn(0f, 1f)
                                    alpha = p
                                    val s = 0.72f + 0.28f * p
                                    scaleX = s
                                    scaleY = s
                                }
                                .clip(RoundedCornerShape(6.dp))
                                .background(tileColor)
                                .then(
                                    if (count >= 6) {
                                        Modifier.border(
                                            0.8.dp,
                                            Color.White.copy(alpha = if (colors.isLight) 0.35f else 0.28f),
                                            RoundedCornerShape(6.dp)
                                        )
                                    } else {
                                        Modifier
                                    }
                                )
                        )
                    }
                }
            }
        }

        // Intensity legend (0, 1–2, 3–5, 6+) — font-scale safe
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            HeatmapLegendChip(color = level0, label = "0", textColor = colors.textMuted)
            Spacer(modifier = Modifier.width(8.dp))
            HeatmapLegendChip(color = level1, label = "1–2", textColor = colors.textMuted)
            Spacer(modifier = Modifier.width(8.dp))
            HeatmapLegendChip(color = level2, label = "3–5", textColor = colors.textMuted)
            Spacer(modifier = Modifier.width(8.dp))
            HeatmapLegendChip(color = level3, label = "6+", textColor = colors.textSecondary)
        }
    }
}

@Composable
private fun HeatmapLegendChip(
    color: Color,
    label: String,
    textColor: Color
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(9.dp)
                .clip(RoundedCornerShape(2.5.dp))
                .background(color)
        )
        Text(
            text = label,
            color = textColor,
            fontFamily = TakamuraMonoFont,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            softWrap = false
        )
    }
}
