package com.takamura.ui.components

import android.view.HapticFeedbackConstants
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Home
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.takamura.domain.model.Track
import com.takamura.ui.theme.LocalTakamuraColors
import kotlinx.coroutines.launch

enum class MainTab(val label: String, val jpLabel: String, val icon: ImageVector) {
    HOME("Home", "音楽", Icons.Rounded.Home),
    SONGS("Songs", "楽曲", Icons.Rounded.MusicNote),
    ALBUMS("Albums", "盤面", Icons.Rounded.Album),
    LIBRARY("Library", "書庫", Icons.Rounded.LibraryMusic)
}

/**
 * Clean Docked Japanese Minimalist Mini-Player Bar:
 * - Razor-thin 2dp accent progress line flush along the top edge (zero parent recomposition!)
 * - Crisp 42dp artwork (8dp corners), bold title + neutral artist, clean transport icons
 * - Swipe left/right to skip track; tap or drag up to open Now Playing
 */
@Composable
fun DockedMiniPlayerBar(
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

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.navBar)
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
        // Razor-thin 2dp progress hairline flush across the top edge
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(2.dp)
        ) {
            drawRect(color = Color.White.copy(alpha = 0.08f))
            val frac = progressProvider().coerceIn(0f, 1f)
            if (frac > 0.002f) {
                drawRect(
                    color = colors.accent,
                    topLeft = Offset.Zero,
                    size = Size(size.width * frac, size.height)
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp)
                .padding(horizontal = 14.dp)
                .graphicsLayer { translationX = slideX.value },
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .pointerInput(track.id) {
                        detectHorizontalDragGestures(
                            onHorizontalDrag = { change, delta ->
                                change.consume()
                                scope.launch { slideX.snapTo((slideX.value + delta * 0.45f).coerceIn(-100f, 100f)) }
                            },
                            onDragEnd = {
                                val dx = slideX.value
                                when {
                                    dx < -54f -> {
                                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                        onSkipNext()
                                    }
                                    dx > 54f -> {
                                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                        onSkipPrev()
                                    }
                                }
                                scope.launch { slideX.animateTo(0f, spring(dampingRatio = Spring.DampingRatioNoBouncy)) }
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
                    cornerRadius = 8.dp,
                    modifier = Modifier.size(42.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track.title,
                        color = colors.textPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = track.artist,
                        color = colors.textSecondary,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.width(6.dp))

            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .bouncingClickable(scaleDown = 0.88f, onClick = onTogglePlay),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (isPlaying) "Pause" else "Play",
                    tint = colors.textPrimary,
                    modifier = Modifier.size(25.dp)
                )
            }

            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .bouncingClickable(scaleDown = 0.88f, onClick = onSkipNext),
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
 * Clean Edge-to-Edge Japanese Minimalist Bottom Navigation Bar:
 * - Zero floating-pill bulk; crisp 0.5dp hairline divider & tiny surgical active dot indicator
 */
@Composable
fun SumiBottomNavBar(
    selectedTab: MainTab,
    onSelectTab: (MainTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalTakamuraColors.current
    val view = LocalView.current

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.navBar)
            .navigationBarsPadding()
    ) {
        HairlineDivider()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(58.dp)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MainTab.entries.forEach { tab ->
                val isSelected = tab == selectedTab
                val contentColor by animateColorAsState(
                    targetValue = if (isSelected) colors.textPrimary else colors.textMuted,
                    animationSpec = spring(stiffness = Spring.StiffnessMedium),
                    label = "navCol_${tab.name}"
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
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
                        modifier = Modifier.size(21.dp)
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = tab.label,
                        color = contentColor,
                        fontSize = 10.5.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Box(
                        modifier = Modifier
                            .size(width = if (isSelected) 12.dp else 0.dp, height = 2.dp)
                            .clip(RoundedCornerShape(1.dp))
                            .background(if (isSelected) colors.accent else Color.Transparent)
                    )
                }
            }
        }
    }
}
