package com.takamura.ui.components

import android.view.HapticFeedbackConstants
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.rounded.AutoAwesome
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.takamura.domain.model.Track
import com.takamura.ui.theme.LocalTakamuraColors
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

enum class MainTab(val label: String, val icon: ImageVector) {
    HOME("Room", Icons.Rounded.AutoAwesome),
    SONGS("Songs", Icons.Rounded.MusicNote),
    ALBUMS("Albums", Icons.Rounded.Album),
    LIBRARY("Vault", Icons.Rounded.LibraryMusic)
}

/**
 * Slim Artwork-Tinted Floating Mini-Player Capsule:
 * - Warm chroma-tinted obsidian pill with whisper top highlight
 * - Razor-thin live 120Hz glowing progress hairline along its bottom edge (zero parent recomposition!)
 * - Swipe left/right on artwork/title to skip tracks with spring recoil
 * - Drag up or tap to morph seamlessly into full Now Playing Sanctuary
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

    val capsuleShape = RoundedCornerShape(22.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp)
            .graphicsLayer {
                translationX = slideX.value
            }
            .clip(capsuleShape)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        colors.accent.copy(alpha = 0.22f),
                        colors.chromeGlass,
                        colors.sheetGlass
                    )
                )
            )
            .border(
                width = 0.7.dp,
                brush = Brush.verticalGradient(
                    listOf(
                        colors.accent.copy(alpha = 0.34f),
                        colors.hairline
                    )
                ),
                shape = capsuleShape
            )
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
            }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 8.dp, end = 8.dp, top = 7.dp, bottom = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left interactive zone: Art + Metadata
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .pointerInput(track.id) {
                        detectHorizontalDragGestures(
                            onHorizontalDrag = { change, delta ->
                                change.consume()
                                scope.launch { slideX.snapTo((slideX.value + delta * 0.45f).coerceIn(-110f, 110f)) }
                            },
                            onDragEnd = {
                                val dx = slideX.value
                                when {
                                    dx < -58f -> {
                                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                        onSkipNext()
                                    }
                                    dx > 58f -> {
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
                    cornerRadius = 14.dp,
                    modifier = Modifier.size(44.dp)
                )

                Spacer(modifier = Modifier.width(11.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track.title,
                        color = colors.textPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(1.dp))
                    Text(
                        text = track.artist,
                        color = colors.textSecondary,
                        fontSize = 11.8.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.width(6.dp))

            // Tactile Play/Pause button
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(colors.accent)
                    .bouncingClickable(scaleDown = 0.88f, onClick = onTogglePlay),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (isPlaying) "Pause" else "Play",
                    tint = colors.onAccent,
                    modifier = Modifier.size(21.dp)
                )
            }

            Spacer(modifier = Modifier.width(4.dp))

            // Skip Next button
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .bouncingClickable(scaleDown = 0.88f, onClick = onSkipNext),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.SkipNext,
                    contentDescription = "Next",
                    tint = colors.textPrimary.copy(alpha = 0.88f),
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        // Razor-thin glowing progress line anchored cleanly at the bottom edge of the capsule
        Canvas(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .height(2.4.dp)
        ) {
            val frac = progressProvider().coerceIn(0f, 1f)
            drawRoundRect(
                color = Color(0xFFF6F1E7).copy(alpha = 0.10f),
                topLeft = Offset.Zero,
                size = Size(size.width, size.height),
                cornerRadius = CornerRadius(size.height / 2f, size.height / 2f)
            )
            if (frac > 0.004f) {
                drawRoundRect(
                    brush = Brush.horizontalGradient(listOf(colors.accent, colors.accentSecondary)),
                    topLeft = Offset.Zero,
                    size = Size(size.width * frac, size.height),
                    cornerRadius = CornerRadius(size.height / 2f, size.height / 2f)
                )
            }
        }
    }
}

/**
 * Compact Floating Acoustic Navigation Dock with spring-sliding active pill & bottom soft gradient veil.
 */
@Composable
fun FloatingSpatialDock(
    selectedTab: MainTab,
    onSelectTab: (MainTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalTakamuraColors.current
    val view = LocalView.current
    val tabs = MainTab.entries
    val selectedIndex = tabs.indexOf(selectedTab).coerceAtLeast(0)

    var dockWidthPx by remember { mutableFloatStateOf(0f) }
    val animatedIndex by animateFloatAsState(
        targetValue = selectedIndex.toFloat(),
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "dockIndicator"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 18.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        TactileSurface(
            modifier = Modifier
                .fillMaxWidth()
                .height(58.dp),
            shape = RoundedCornerShape(29.dp),
            elevated = true
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 5.dp, vertical = 5.dp)
                    .onSizeChanged { dockWidthPx = it.width.toFloat() }
            ) {
                if (dockWidthPx > 0f) {
                    val slotW = dockWidthPx / tabs.size
                    val offsetX = (slotW * animatedIndex).roundToInt()
                    Box(
                        modifier = Modifier
                            .offset { IntOffset(offsetX, 0) }
                            .fillMaxWidth(1f / tabs.size)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(24.dp))
                            .background(colors.accent.copy(alpha = 0.16f))
                            .border(
                                width = 0.7.dp,
                                color = colors.accent.copy(alpha = 0.30f),
                                shape = RoundedCornerShape(24.dp)
                            )
                    )
                }

                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    tabs.forEach { tab ->
                        val isSelected = tab == selectedTab
                        val contentColor by animateColorAsState(
                            targetValue = if (isSelected) colors.accent else colors.textSecondary,
                            animationSpec = spring(stiffness = Spring.StiffnessMedium),
                            label = "tabColor_${tab.name}"
                        )
                        val scale by animateFloatAsState(
                            targetValue = if (isSelected) 1.04f else 0.96f,
                            animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                            label = "tabScale_${tab.name}"
                        )

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(24.dp))
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) {
                                    if (!isSelected) {
                                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                        onSelectTab(tab)
                                    }
                                },
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = tab.icon,
                                contentDescription = tab.label,
                                tint = contentColor,
                                modifier = Modifier
                                    .size(21.dp)
                                    .graphicsLayer {
                                        scaleX = scale
                                        scaleY = scale
                                    }
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = tab.label,
                                color = contentColor,
                                fontSize = 10.5.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}
