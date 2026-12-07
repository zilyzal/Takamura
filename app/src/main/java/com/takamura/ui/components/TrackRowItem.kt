package com.takamura.ui.components

import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.QueuePlayNext
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.takamura.domain.model.Playlist
import com.takamura.domain.model.Track
import com.takamura.domain.model.formatDuration
import com.takamura.ui.theme.LocalTakamuraColors
import com.takamura.ui.theme.tabular
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * Frameless 2026 Spatial Editorial Track Row with elastic swipe-right (Play Next)
 * and swipe-left (Favorite), active luminous highlight, and lossless micro-badge.
 */
@Composable
fun TrackRowItem(
    track: Track,
    isCurrent: Boolean,
    isPlaying: Boolean,
    onClick: () -> Unit,
    onMoreClick: () -> Unit,
    onSwipePlayNext: (() -> Unit)? = null,
    onSwipeFavorite: (() -> Unit)? = null,
    indexNumber: Int? = null,
    modifier: Modifier = Modifier
) {
    val colors = LocalTakamuraColors.current
    val view = LocalView.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()

    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.975f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium),
        label = "rowPress"
    )

    val offsetX = remember { Animatable(0f) }
    var thresholdCrossed by remember { mutableStateOf(false) }
    val thresholdPx = with(density) { 78.dp.toPx() }
    val swipeEnabled = onSwipePlayNext != null || onSwipeFavorite != null

    val rowShape = RoundedCornerShape(18.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(rowShape)
    ) {
        // Elastic Swipe Action Underlay
        if (swipeEnabled && abs(offsetX.value) > 4f) {
            val swipingRight = offsetX.value > 0f
            val revealTint = if (swipingRight) colors.emerald else colors.rose
            val progress = (abs(offsetX.value) / thresholdPx).coerceIn(0f, 1.2f)

            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(revealTint.copy(alpha = (0.14f + 0.18f * progress).coerceAtMost(0.34f)))
                    .padding(horizontal = 20.dp),
                contentAlignment = if (swipingRight) Alignment.CenterStart else Alignment.CenterEnd
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.graphicsLayer {
                        val pop = (0.75f + 0.32f * progress).coerceAtMost(1.12f)
                        scaleX = pop
                        scaleY = pop
                    }
                ) {
                    Icon(
                        imageVector = if (swipingRight) Icons.Rounded.QueuePlayNext else Icons.Rounded.Favorite,
                        contentDescription = null,
                        tint = revealTint,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = if (swipingRight) "Play Next" else if (track.isFavorite) "Unlove" else "Favorite",
                        color = revealTint,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Foreground Frameless Editorial Content (luminous pill ONLY when active)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    translationX = offsetX.value
                    scaleX = pressScale
                    scaleY = pressScale
                }
                .then(
                    if (isCurrent) {
                        Modifier
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        colors.accent.copy(alpha = 0.18f),
                                        colors.accentSecondary.copy(alpha = 0.07f),
                                        Color.Transparent
                                    )
                                ),
                                shape = rowShape
                            )
                            .border(0.8.dp, colors.accent.copy(alpha = 0.32f), rowShape)
                    } else {
                        Modifier
                    }
                )
                .then(
                    if (swipeEnabled) {
                        Modifier.pointerInput(track.id, track.isFavorite) {
                            detectHorizontalDragGestures(
                                onHorizontalDrag = { change, dragAmount ->
                                    change.consume()
                                    val next = (offsetX.value + dragAmount * 0.58f)
                                        .coerceIn(-thresholdPx * 1.35f, thresholdPx * 1.35f)
                                    val nowCrossed = abs(next) >= thresholdPx
                                    if (nowCrossed && !thresholdCrossed) {
                                        thresholdCrossed = true
                                        view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                                    } else if (!nowCrossed && thresholdCrossed) {
                                        thresholdCrossed = false
                                    }
                                    scope.launch { offsetX.snapTo(next) }
                                },
                                onDragEnd = {
                                    val finalVal = offsetX.value
                                    thresholdCrossed = false
                                    when {
                                        finalVal >= thresholdPx && onSwipePlayNext != null -> onSwipePlayNext()
                                        finalVal <= -thresholdPx && onSwipeFavorite != null -> onSwipeFavorite()
                                    }
                                    scope.launch {
                                        offsetX.animateTo(
                                            0f,
                                            spring(
                                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                                stiffness = Spring.StiffnessMedium
                                            )
                                        )
                                    }
                                },
                                onDragCancel = {
                                    thresholdCrossed = false
                                    scope.launch { offsetX.animateTo(0f, spring()) }
                                }
                            )
                        }
                    } else {
                        Modifier
                    }
                )
                .clickable(
                    interactionSource = interaction,
                    indication = null,
                    onClick = onClick
                )
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (indexNumber != null) {
                Box(
                    modifier = Modifier.width(28.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (isCurrent) {
                        AnimatedSpectrumBars(isPlaying = isPlaying, color = colors.accent)
                    } else {
                        Text(
                            text = indexNumber.toString(),
                            color = colors.textMuted,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            style = MaterialTheme.typography.bodyMedium.tabular()
                        )
                    }
                }
            } else {
                AlbumArtImage(
                    albumId = track.albumId,
                    trackId = track.id,
                    trackUri = track.contentUri,
                    artworkUri = track.artworkUri,
                    filePath = track.filePath,
                    contentDescription = track.title,
                    cornerRadius = 14.dp,
                    modifier = Modifier.size(52.dp)
                )
                Spacer(modifier = Modifier.width(13.dp))
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = track.title,
                        color = if (isCurrent) colors.accent else colors.textPrimary,
                        fontSize = 15.sp,
                        fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (track.isFavorite) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.Rounded.Favorite,
                            contentDescription = null,
                            tint = colors.rose,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(3.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (track.isLossless) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(5.dp))
                                .background(colors.emerald.copy(alpha = 0.16f))
                                .border(0.6.dp, colors.emerald.copy(alpha = 0.4f), RoundedCornerShape(5.dp))
                                .padding(horizontal = 5.dp, vertical = 1.dp)
                        ) {
                            Text(
                                text = track.codecLabel,
                                color = colors.emerald,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.4.sp
                            )
                        }
                    }
                    Text(
                        text = "${track.artist} · ${formatDuration(track.durationMs)}",
                        color = colors.textSecondary,
                        fontSize = 12.5.sp,
                        style = MaterialTheme.typography.bodyMedium.tabular(),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (isCurrent && indexNumber == null) {
                AnimatedSpectrumBars(
                    isPlaying = isPlaying,
                    color = colors.accent,
                    modifier = Modifier.padding(horizontal = 8.dp)
                )
            }

            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .clickable {
                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        onMoreClick()
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.MoreHoriz,
                    contentDescription = "Track options",
                    tint = colors.textSecondary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

/**
 * Bespoke Multi-Page Frosted Glass Track Options Sheet (no stock AlertDialogs!).
 */
@Composable
fun TrackOptionsBottomSheet(
    track: Track,
    playlists: List<Playlist>,
    onDismiss: () -> Unit,
    onPlayNext: () -> Unit,
    onAddToQueue: () -> Unit,
    onToggleFavorite: () -> Unit,
    onAddToPlaylist: (Long) -> Unit,
    onCreateAndAddPlaylist: ((String) -> Unit)? = null
) {
    val colors = LocalTakamuraColors.current
    val view = LocalView.current
    var sheetPage by remember { mutableIntStateOf(0) } // 0 = Actions, 1 = Playlist Picker, 2 = Audio Inspector

    TakamuraBottomSheet(onDismissRequest = onDismiss) {
        AnimatedContent(
            targetState = sheetPage,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "optionsSheetPage"
        ) { page ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                when (page) {
                    0 -> {
                        // Track Hero Header
                        PrismaticGlassSurface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(22.dp),
                            tintColor = colors.accent
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(12.dp)
                            ) {
                                AlbumArtImage(
                                    albumId = track.albumId,
                                    trackId = track.id,
                                    trackUri = track.contentUri,
                                    artworkUri = track.artworkUri,
                                    filePath = track.filePath,
                                    contentDescription = track.title,
                                    cornerRadius = 14.dp,
                                    modifier = Modifier.size(54.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = track.title,
                                        color = colors.textPrimary,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "${track.artist} · ${track.album}",
                                        color = colors.textSecondary,
                                        fontSize = 12.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = track.formatBadge,
                                        color = colors.accent,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.labelMedium.tabular()
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        GlassActionTile(Icons.Rounded.QueuePlayNext, "Play Next", "Insert immediately after active track", colors.accent) {
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            onPlayNext()
                            onDismiss()
                        }
                        GlassActionTile(Icons.Rounded.QueueMusic, "Add to Up Next Queue", "Append to end of current queue", colors.accentSecondary) {
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            onAddToQueue()
                            onDismiss()
                        }
                        GlassActionTile(
                            icon = if (track.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            title = if (track.isFavorite) "Remove from Favorites" else "Save to Favorites",
                            subtitle = "Pin to your loved offline collection",
                            tint = colors.rose
                        ) {
                            view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                            onToggleFavorite()
                            onDismiss()
                        }
                        GlassActionTile(Icons.Rounded.PlaylistAdd, "Add to Playlist", "${playlists.size} custom playlists", colors.emerald) {
                            sheetPage = 1
                        }
                        GlassActionTile(Icons.Rounded.GraphicEq, "Audio File Inspector", "Codec, bitrate, size & storage path", colors.amber) {
                            sheetPage = 2
                        }
                    }

                    1 -> {
                        SheetSubHeader(title = "Add to Playlist", onBack = { sheetPage = 0 })
                        if (playlists.isEmpty()) {
                            PrismaticGlassSurface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(20.dp)
                            ) {
                                Text(
                                    text = "No playlists yet. Open the Library tab -> Playlists to create custom mixes.",
                                    color = colors.textSecondary,
                                    fontSize = 13.sp,
                                    modifier = Modifier.padding(18.dp)
                                )
                            }
                        } else {
                            playlists.forEach { pl ->
                                PrismaticGlassSurface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                            onAddToPlaylist(pl.id)
                                            onDismiss()
                                        },
                                    shape = RoundedCornerShape(18.dp)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 14.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(pl.name, color = colors.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                                        Text("${pl.trackIds.size} tracks", color = colors.textSecondary, fontSize = 12.sp)
                                    }
                                }
                            }
                        }
                    }

                    else -> {
                        val sizeMb = "%.2f MB".format(track.sizeBytes / (1024.0 * 1024.0))
                        SheetSubHeader(title = "Audio File Inspector", onBack = { sheetPage = 0 })
                        PrismaticGlassSurface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(22.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                InspectorMetaRow("Codec & Bitrate", track.formatBadge, colors.accent)
                                InspectorMetaRow("Duration", formatDuration(track.durationMs))
                                InspectorMetaRow("File Size", sizeMb)
                                InspectorMetaRow("Album", if (track.year > 0) "${track.album} (${track.year})" else track.album)
                                InspectorMetaRow("Play Count", "${track.playCount} plays")
                                InspectorMetaRow("Folder", track.folderPath.ifBlank { track.folderName })
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
            }
        }
    }
}

@Composable
private fun SheetSubHeader(title: String, onBack: () -> Unit) {
    val colors = LocalTakamuraColors.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(bottom = 6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(colors.subtleSurface)
                .clickable(onClick = onBack),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = colors.textPrimary, modifier = Modifier.size(18.dp))
        }
        Spacer(modifier = Modifier.width(10.dp))
        Text(title, color = colors.textPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun InspectorMetaRow(label: String, value: String, valueColor: Color? = null) {
    val colors = LocalTakamuraColors.current
    Column {
        Text(label, color = colors.textMuted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        Text(value, color = valueColor ?: colors.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun GlassActionTile(
    icon: ImageVector,
    title: String,
    subtitle: String,
    tint: Color,
    onClick: () -> Unit
) {
    val colors = LocalTakamuraColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(colors.subtleSurface)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(tint.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(imageVector = icon, contentDescription = title, tint = tint, modifier = Modifier.size(20.dp))
        }
        Spacer(modifier = Modifier.width(13.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, color = colors.textPrimary, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold)
            Text(text = subtitle, color = colors.textSecondary, fontSize = 11.5.sp)
        }
    }
}
