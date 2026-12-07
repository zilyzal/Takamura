package com.takamura.ui.components

import android.view.HapticFeedbackConstants
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.takamura.domain.model.Track
import com.takamura.ui.theme.LocalTakamuraColors
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

enum class MainTab(val label: String, val icon: ImageVector) {
    HOME("Discover", Icons.Rounded.Explore),
    SONGS("Songs", Icons.Rounded.MusicNote),
    ALBUMS("Albums", Icons.Rounded.Album),
    LIBRARY("Library", Icons.Rounded.LibraryMusic)
}

/**
 * Spatial Prismatic Mini-Player Capsule with Circular Progress Ring around Play/Pause,
 * non-conflicting swipe-left/right to skip track, and drag-up / tap to morph into Now Playing.
 */
@Composable
fun FloatingMiniPlayer(
    track: Track,
    isPlaying: Boolean,
    progressProvider: () -> Float,
    onExpand: () -> Unit,
    onVerticalDragDelta: (Float) -> Unit,
    onVerticalDragEnd: (Float) -> Unit,
    onTogglePlay: () -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrev: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalTakamuraColors.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val slideX = remember { Animatable(0f) }
    var lastVerticalVel by remember { mutableFloatStateOf(0f) }

    PrismaticGlassSurface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp)
            .graphicsLayer {
                translationX = slideX.value
            }
            .pointerInput(Unit) {
                detectVerticalDragGestures(
                    onVerticalDrag = { change, dragAmount ->
                        change.consume()
                        lastVerticalVel = dragAmount
                        if (dragAmount < 0f) {
                            onVerticalDragDelta(-dragAmount)
                        }
                    },
                    onDragEnd = {
                        onVerticalDragEnd(lastVerticalVel)
                        lastVerticalVel = 0f
                    }
                )
            },
        shape = RoundedCornerShape(26.dp),
        elevated = true,
        tintColor = colors.accent
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left interactive zone: Art + Metadata (handles tap-to-expand and horizontal swipe-to-skip cleanly!)
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(18.dp))
                    .pointerInput(track.id) {
                        detectHorizontalDragGestures(
                            onHorizontalDrag = { change, delta ->
                                change.consume()
                                scope.launch { slideX.snapTo((slideX.value + delta * 0.5f).coerceIn(-120f, 120f)) }
                            },
                            onDragEnd = {
                                val dx = slideX.value
                                when {
                                    dx < -64f -> {
                                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                        onSkipNext()
                                    }
                                    dx > 64f -> {
                                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                        onSkipPrev()
                                    }
                                }
                                scope.launch {
                                    slideX.animateTo(
                                        0f,
                                        spring(dampingRatio = Spring.DampingRatioMediumBouncy)
                                    )
                                }
                            },
                            onDragCancel = {
                                scope.launch { slideX.animateTo(0f, spring()) }
                            }
                        )
                    }
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onExpand
                    ),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AlbumArtImage(
                    albumId = track.albumId,
                    trackId = track.id,
                    trackUri = track.contentUri,
                    artworkUri = track.artworkUri,
                    filePath = track.filePath,
                    contentDescription = track.title,
                    cornerRadius = 16.dp,
                    modifier = Modifier.size(48.dp)
                )

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track.title,
                        color = colors.textPrimary,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(1.dp))
                    Text(
                        text = track.artist,
                        color = colors.textSecondary,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Play/Pause button wrapped in live 120Hz deferred Circular Progress Ring (zero parent recomposition!)
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .clickable {
                        view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                        onTogglePlay()
                    },
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val stroke = 2.4.dp.toPx()
                    drawCircle(
                        color = Color.White.copy(alpha = 0.12f),
                        radius = (size.minDimension - stroke) / 2f,
                        style = Stroke(width = stroke)
                    )
                    val sweep = (progressProvider().coerceIn(0f, 1f)) * 360f
                    drawArc(
                        brush = Brush.sweepGradient(listOf(colors.accent, colors.accentSecondary, colors.accent)),
                        startAngle = -90f,
                        sweepAngle = sweep,
                        useCenter = false,
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )
                }
                Icon(
                    imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (isPlaying) "Pause" else "Play",
                    tint = colors.textPrimary,
                    modifier = Modifier.size(22.dp)
                )
            }

            Spacer(modifier = Modifier.width(2.dp))

            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .clickable {
                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        onSkipNext()
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.SkipNext,
                    contentDescription = "Next",
                    tint = colors.textSecondary,
                    modifier = Modifier.size(23.dp)
                )
            }
        }
    }
}

/**
 * Floating Refractive Spatial Dock with Liquid Mercury Stretching Pill Indicator
 * coupled directly to [HorizontalPager]'s continuous page fraction.
 */
@Composable
fun FloatingSpatialDock(
    currentPageFraction: Float,
    selectedTab: MainTab,
    onSelectTab: (MainTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalTakamuraColors.current
    val view = LocalView.current
    val density = LocalDensity.current
    var rowWidthPx by remember { mutableFloatStateOf(0f) }

    PrismaticGlassSurface(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 10.dp)
            .height(64.dp),
        shape = RoundedCornerShape(32.dp),
        elevated = true
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 6.dp, vertical = 6.dp)
                .onSizeChanged { rowWidthPx = it.width.toFloat() }
        ) {
            // Liquid Mercury Stretching Pill Indicator
            if (rowWidthPx > 0f) {
                val tabCount = MainTab.entries.size
                val slotWidth = rowWidthPx / tabCount
                val clampedPage = currentPageFraction.coerceIn(0f, (tabCount - 1).toFloat())
                val baseIdx = clampedPage.toInt()
                val frac = clampedPage - baseIdx
                // Stretch width organically mid-swipe like liquid surface tension
                val stretchExtra = sin(frac * Math.PI).toFloat() * slotWidth * 0.28f
                val pillX = clampedPage * slotWidth - stretchExtra * 0.5f
                val pillW = slotWidth + stretchExtra

                Box(
                    modifier = Modifier
                        .offset { IntOffset(pillX.roundToInt(), 0) }
                        .width(with(density) { pillW.toDp() })
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(26.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    colors.accent.copy(alpha = 0.24f),
                                    colors.accentSecondary.copy(alpha = 0.18f)
                                )
                            )
                        )
                )
            }

            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MainTab.entries.forEach { tab ->
                    val selected = tab == selectedTab
                    val scale by animateFloatAsState(
                        targetValue = if (selected) 1.05f else 0.95f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        ),
                        label = "tabScale"
                    )
                    val tint by animateColorAsState(
                        targetValue = if (selected) colors.textPrimary else colors.textSecondary,
                        label = "tabTint"
                    )
                    val iconTint by animateColorAsState(
                        targetValue = if (selected) colors.accent else colors.textSecondary,
                        label = "tabIconTint"
                    )

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                            }
                            .clip(RoundedCornerShape(26.dp))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {
                                if (!selected) {
                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    onSelectTab(tab)
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = tab.icon,
                                contentDescription = tab.label,
                                tint = iconTint,
                                modifier = Modifier.size(21.dp)
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = tab.label,
                                color = tint,
                                fontSize = 10.5.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun sin(rad: Double): Double = kotlin.math.sin(rad)
