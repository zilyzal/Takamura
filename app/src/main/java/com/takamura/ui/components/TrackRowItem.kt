package com.takamura.ui.components

import android.view.HapticFeedbackConstants
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QueuePlayNext
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.takamura.domain.model.Playlist
import com.takamura.domain.model.Track
import com.takamura.domain.model.formatDuration
import com.takamura.ui.theme.LocalTakamuraColors
import com.takamura.ui.theme.TakamuraDisplayFont
import com.takamura.ui.theme.TakamuraMonoFont
import kotlinx.coroutines.launch

/**
 * Frameless Editorial Track Row:
 * - Zero box-spam — breathing warm spacing, crisp artwork, tabular JetBrains Mono duration/index
 * - Swipe right to Queue Next with warm haptic & amber reveal
 * - HeartBurstButton + subtle active spectrum overlay
 */
@Composable
fun TrackRowItem(
    track: Track,
    isCurrent: Boolean,
    isPlaying: Boolean,
    onClick: () -> Unit,
    onMoreClick: () -> Unit,
    onPlayNext: () -> Unit,
    onToggleFavorite: () -> Unit,
    indexLabel: String? = null,
    showArtwork: Boolean = true,
    modifier: Modifier = Modifier
) {
    val colors = LocalTakamuraColors.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val swipeOffset = remember { Animatable(0f) }

    val rowBg by animateColorAsState(
        targetValue = if (isCurrent) colors.accent.copy(alpha = 0.11f) else Color.Transparent,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "rowHighlight"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 1.dp)
            .clip(RoundedCornerShape(18.dp))
    ) {
        if (swipeOffset.value > 6f) {
            Row(
                modifier = Modifier
                    .matchParentSize()
                    .background(colors.accent.copy(alpha = 0.22f))
                    .padding(start = 18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.QueuePlayNext,
                    contentDescription = "Play Next",
                    tint = colors.accent,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Up Next",
                    color = colors.accent,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer { translationX = swipeOffset.value }
                .clip(RoundedCornerShape(18.dp))
                .background(rowBg)
                .pointerInput(track.id) {
                    detectHorizontalDragGestures(
                        onHorizontalDrag = { change, delta ->
                            val next = (swipeOffset.value + delta).coerceIn(0f, 160f)
                            if (next > 0f) {
                                change.consume()
                                scope.launch { swipeOffset.snapTo(next) }
                            }
                        },
                        onDragEnd = {
                            if (swipeOffset.value > 82f) {
                                view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                                onPlayNext()
                            }
                            scope.launch {
                                swipeOffset.animateTo(
                                    0f,
                                    spring(dampingRatio = Spring.DampingRatioMediumBouncy)
                                )
                            }
                        },
                        onDragCancel = {
                            scope.launch { swipeOffset.animateTo(0f, spring()) }
                        }
                    )
                }
                .clickable {
                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    onClick()
                }
                .padding(horizontal = 10.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (indexLabel != null) {
                Box(
                    modifier = Modifier.width(28.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (isCurrent) {
                        AnimatedSpectrumBars(isPlaying = isPlaying, color = colors.accent)
                    } else {
                        Text(
                            text = indexLabel,
                            color = colors.textMuted,
                            fontFamily = TakamuraMonoFont,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            if (showArtwork) {
                Box(modifier = Modifier.size(50.dp), contentAlignment = Alignment.Center) {
                    AlbumArtImage(
                        albumId = track.albumId,
                        trackId = track.id,
                        trackUri = track.contentUri,
                        artworkUri = track.artworkUri,
                        filePath = track.filePath,
                        contentDescription = track.title,
                        cornerRadius = 13.dp,
                        modifier = Modifier.fillMaxSize()
                    )
                    if (isCurrent) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(13.dp))
                                .background(Color.Black.copy(alpha = 0.56f)),
                            contentAlignment = Alignment.Center
                        ) {
                            AnimatedSpectrumBars(isPlaying = isPlaying, color = colors.accent)
                        }
                    }
                }
                Spacer(modifier = Modifier.width(13.dp))
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = track.title,
                    color = if (isCurrent) colors.accent else colors.textPrimary,
                    fontSize = 14.8.sp,
                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(3.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (track.isLossless) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(colors.emerald.copy(alpha = 0.14f))
                                .border(0.6.dp, colors.emerald.copy(alpha = 0.35f), RoundedCornerShape(4.dp))
                                .padding(horizontal = 4.5.dp, vertical = 1.dp)
                        ) {
                            Text(
                                text = track.codecLabel,
                                color = colors.emerald,
                                fontFamily = TakamuraMonoFont,
                                fontSize = 8.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Text(
                        text = track.artist,
                        color = colors.textSecondary,
                        fontSize = 12.3.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Text(
                        text = "· ${formatDuration(track.durationMs)}",
                        color = colors.textMuted,
                        fontFamily = TakamuraMonoFont,
                        fontSize = 11.2.sp,
                        maxLines = 1
                    )
                }
            }

            Spacer(modifier = Modifier.width(4.dp))

            HeartBurstButton(
                isFavorite = track.isFavorite,
                onClick = onToggleFavorite,
                iconSize = 18.dp
            )

            Box(
                modifier = Modifier
                    .size(34.dp)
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
                    tint = colors.textMuted,
                    modifier = Modifier.size(19.dp)
                )
            }
        }
    }
}

@Composable
fun TrackOptionsBottomSheet(
    track: Track,
    playlists: List<Playlist>,
    onDismiss: () -> Unit,
    onPlayNow: () -> Unit,
    onPlayNext: () -> Unit,
    onAddToQueue: () -> Unit,
    onToggleFavorite: () -> Unit,
    onInspectAudio: () -> Unit,
    onAddToPlaylist: (Long) -> Unit,
    onCreatePlaylistAndAdd: (String) -> Unit
) {
    val colors = LocalTakamuraColors.current
    var showPlaylistPicker by remember { mutableStateOf(false) }
    var newPlaylistName by remember { mutableStateOf("") }

    TakamuraBottomSheet(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 22.dp, vertical = 8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                AlbumArtImage(
                    albumId = track.albumId,
                    trackId = track.id,
                    trackUri = track.contentUri,
                    artworkUri = track.artworkUri,
                    filePath = track.filePath,
                    contentDescription = track.title,
                    cornerRadius = 16.dp,
                    modifier = Modifier.size(58.dp)
                )
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track.title,
                        color = colors.textPrimary,
                        fontSize = 16.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${track.artist} · ${track.album}",
                        color = colors.textSecondary,
                        fontSize = 12.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = "${track.formatBadge} · ${track.sizeMbLabel}",
                        color = if (track.isLossless) colors.emerald else colors.accent,
                        fontFamily = TakamuraMonoFont,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            HorizontalDivider(color = colors.hairline)
            Spacer(modifier = Modifier.height(8.dp))

            if (!showPlaylistPicker) {
                OptionActionRow(Icons.Rounded.PlayArrow, "Play Now", colors.accent) {
                    onPlayNow(); onDismiss()
                }
                OptionActionRow(Icons.Rounded.QueuePlayNext, "Play Next in Queue", colors.textPrimary) {
                    onPlayNext(); onDismiss()
                }
                OptionActionRow(Icons.AutoMirrored.Rounded.QueueMusic, "Add to End of Queue", colors.textPrimary) {
                    onAddToQueue(); onDismiss()
                }
                OptionActionRow(
                    if (track.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    if (track.isFavorite) "Remove from Favorites" else "Add to Favorites",
                    if (track.isFavorite) colors.rose else colors.textPrimary
                ) {
                    onToggleFavorite(); onDismiss()
                }
                OptionActionRow(Icons.AutoMirrored.Rounded.PlaylistAdd, "Add to Playlist", colors.textPrimary) {
                    showPlaylistPicker = true
                }
                OptionActionRow(Icons.Rounded.Info, "Audio Signal & File Details", colors.accentSecondary) {
                    onDismiss()
                    onInspectAudio()
                }
            } else {
                Text(
                    text = "Add to Playlist",
                    fontFamily = TakamuraDisplayFont,
                    fontSize = 26.sp,
                    color = colors.textPrimary
                )
                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = newPlaylistName,
                        onValueChange = { newPlaylistName = it },
                        placeholder = { Text("New playlist name", color = colors.textMuted, fontSize = 13.sp) },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = colors.accent,
                            unfocusedBorderColor = colors.hairline,
                            focusedTextColor = colors.textPrimary,
                            unfocusedTextColor = colors.textPrimary,
                            cursorColor = colors.accent
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(colors.accent)
                            .bouncingClickable {
                                if (newPlaylistName.isNotBlank()) {
                                    onCreatePlaylistAndAdd(newPlaylistName.trim())
                                    onDismiss()
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "Create", tint = colors.onAccent)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                if (playlists.isEmpty()) {
                    Text(
                        text = "No playlists yet — name one above to create it.",
                        color = colors.textSecondary,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(vertical = 10.dp)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(210.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(playlists, key = { it.id }) { pl ->
                            TactileSurface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onAddToPlaylist(pl.id)
                                        onDismiss()
                                    },
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = pl.name,
                                        color = colors.textPrimary,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 14.5.sp
                                    )
                                    Text(
                                        text = "${pl.trackIds.size} tracks",
                                        color = colors.textSecondary,
                                        fontFamily = TakamuraMonoFont,
                                        fontSize = 11.5.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}

/**
 * Audiophile Signal & File Telemetry Inspector Sheet.
 */
@Composable
fun AudioInspectorSheet(
    track: Track,
    onDismiss: () -> Unit
) {
    val colors = LocalTakamuraColors.current
    TakamuraBottomSheet(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 22.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(colors.accent.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.GraphicEq,
                        contentDescription = null,
                        tint = colors.accent,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "Signal Inspector",
                        fontFamily = TakamuraDisplayFont,
                        fontStyle = FontStyle.Italic,
                        fontSize = 28.sp,
                        color = colors.textPrimary
                    )
                    Text(
                        text = if (track.isLossless) "MASTER LOSSLESS AUDIO STREAM" else "LOCAL AUDIO TELEMETRY",
                        fontFamily = TakamuraMonoFont,
                        fontSize = 10.sp,
                        color = if (track.isLossless) colors.emerald else colors.accent,
                        letterSpacing = 1.sp
                    )
                }
            }

            TactileSurface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                elevated = true
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(11.dp)
                ) {
                    InspectorRow("TITLE", track.title)
                    InspectorRow("ARTIST", track.artist)
                    InspectorRow("ALBUM", track.album)
                    HorizontalDivider(color = colors.hairline)
                    InspectorRow("CODEC", "${track.codecLabel} (${if (track.isLossless) "Lossless" else "Compressed"})")
                    InspectorRow("BITRATE", if (track.bitrateKbps > 0) "${track.bitrateKbps} kbps" else "Variable")
                    InspectorRow("DURATION", formatDuration(track.durationMs))
                    InspectorRow("FILE SIZE", track.sizeMbLabel)
                    InspectorRow("YEAR", if (track.year > 0) track.year.toString() else "—")
                    InspectorRow("PLAYS", "${track.playCount} sessions")
                    HorizontalDivider(color = colors.hairline)
                    InspectorRow("FOLDER", track.folderName)
                    if (track.filePath.isNotBlank()) {
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = "PATH",
                                color = colors.textMuted,
                                fontFamily = TakamuraMonoFont,
                                fontSize = 10.sp,
                                letterSpacing = 0.8.sp
                            )
                            Text(
                                text = track.filePath,
                                color = colors.textSecondary,
                                fontFamily = TakamuraMonoFont,
                                fontSize = 11.sp,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

@Composable
private fun InspectorRow(label: String, value: String) {
    val colors = LocalTakamuraColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            color = colors.textMuted,
            fontFamily = TakamuraMonoFont,
            fontSize = 10.5.sp,
            letterSpacing = 0.8.sp
        )
        Spacer(modifier = Modifier.width(16.dp))
        Text(
            text = value,
            color = colors.textPrimary,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun OptionActionRow(
    icon: ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit
) {
    val view = LocalView.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable {
                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                onClick()
            }
            .padding(horizontal = 8.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(imageVector = icon, contentDescription = label, tint = tint, modifier = Modifier.size(21.dp))
        Spacer(modifier = Modifier.width(15.dp))
        Text(
            text = label,
            color = tint,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}
