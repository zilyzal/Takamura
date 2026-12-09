package com.takamura.ui.components

import android.view.HapticFeedbackConstants
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.QueuePlayNext
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.takamura.domain.model.AudioStreamInfo
import com.takamura.domain.model.Playlist
import com.takamura.domain.model.Track
import com.takamura.domain.model.formatDuration
import com.takamura.ui.theme.LocalTakamuraColors
import com.takamura.ui.theme.TakamuraMonoFont
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * Calm Frameless Japanese Track Row (v8.0 SHINRA):
 * - Breathable 52dp artwork (10dp corners), sleek 3dp left accent bar for active track, inline spectrum & heart
 * - dp-scaled elastic swipes (64dp trigger / 120dp clamp) with threshold detent haptic & progressive icon spring
 * - Long-press Multi-Select support with animated selection badge
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TrackRowItem(
    track: Track,
    isCurrent: Boolean,
    isPlaying: Boolean,
    onClick: () -> Unit,
    onMoreClick: () -> Unit,
    onPlayNext: () -> Unit,
    onToggleFavorite: () -> Unit,
    isSelectionMode: Boolean = false,
    isSelected: Boolean = false,
    onLongClick: (() -> Unit)? = null,
    indexLabel: String? = null,
    showArtwork: Boolean = true,
    showDivider: Boolean = true,
    modifier: Modifier = Modifier
) {
    val colors = LocalTakamuraColors.current
    val view = LocalView.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val swipeOffset = remember { Animatable(0f) }

    val maxSwipePx = with(density) { 120.dp.toPx() }
    val triggerThresholdPx = with(density) { 64.dp.toPx() }
    val revealThresholdPx = with(density) { 4.dp.toPx() }

    val swipeAbs = abs(swipeOffset.value)
    val swipeProgress = (swipeAbs / triggerThresholdPx.coerceAtLeast(1f)).coerceIn(0f, 1f)
    val swipeIconScale by animateFloatAsState(
        targetValue = if (swipeAbs >= triggerThresholdPx) 1.15f else 0.75f + 0.30f * swipeProgress,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "swipeIconScale"
    )

    val rowBg by animateColorAsState(
        targetValue = when {
            isSelected -> colors.accent.copy(alpha = 0.14f)
            isCurrent -> colors.accent.copy(alpha = 0.07f)
            else -> Color.Transparent
        },
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "rowHighlight"
    )

    Column(modifier = modifier.fillMaxWidth()) {
        Box(modifier = Modifier.fillMaxWidth()) {
            // Swipe Right Reveal -> Queue Next
            if (!isSelectionMode && swipeOffset.value > revealThresholdPx) {
                Row(
                    modifier = Modifier
                        .matchParentSize()
                        .background(colors.accent.copy(alpha = 0.10f + 0.10f * swipeProgress))
                        .padding(start = 20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.QueuePlayNext,
                        contentDescription = "Play Next",
                        tint = colors.accent,
                        modifier = Modifier
                            .size(19.dp)
                            .graphicsLayer {
                                scaleX = swipeIconScale
                                scaleY = swipeIconScale
                            }
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Play Next",
                        color = colors.accent,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }
            }

            // Swipe Left Reveal -> Love / Unlove
            if (!isSelectionMode && swipeOffset.value < -revealThresholdPx) {
                Row(
                    modifier = Modifier
                        .matchParentSize()
                        .background(colors.shuRed.copy(alpha = 0.10f + 0.10f * swipeProgress))
                        .padding(end = 20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.End
                ) {
                    Text(
                        text = if (track.isFavorite) "Remove Love" else "Love",
                        color = colors.shuRed,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        imageVector = if (track.isFavorite) Icons.Rounded.FavoriteBorder else Icons.Rounded.Favorite,
                        contentDescription = "Toggle Favorite",
                        tint = colors.shuRed,
                        modifier = Modifier
                            .size(19.dp)
                            .graphicsLayer {
                                scaleX = swipeIconScale
                                scaleY = swipeIconScale
                            }
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer { translationX = swipeOffset.value }
                    .background(rowBg)
                    .then(
                        if (!isSelectionMode) {
                            Modifier.pointerInput(track.id, track.isFavorite, maxSwipePx, triggerThresholdPx) {
                                var crossedTrigger = false
                                detectHorizontalDragGestures(
                                    onDragStart = {
                                        crossedTrigger = false
                                    },
                                    onHorizontalDrag = { change, delta ->
                                        val current = swipeOffset.value
                                        val movingOutward = (current >= 0f && delta > 0f) || (current <= 0f && delta < 0f)
                                        val dampedDelta = if (abs(current) >= triggerThresholdPx && movingOutward) {
                                            delta * 0.36f
                                        } else {
                                            delta
                                        }
                                        val next = (current + dampedDelta).coerceIn(-maxSwipePx, maxSwipePx)
                                        val nowCrossed = abs(next) >= triggerThresholdPx
                                        if (nowCrossed && !crossedTrigger) {
                                            crossedTrigger = true
                                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                        } else if (!nowCrossed && crossedTrigger) {
                                            crossedTrigger = false
                                        }
                                        if (abs(next) > 2f) {
                                            change.consume()
                                            scope.launch { swipeOffset.snapTo(next) }
                                        }
                                    },
                                    onDragEnd = {
                                        crossedTrigger = false
                                        when {
                                            swipeOffset.value >= triggerThresholdPx -> {
                                                view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                                                onPlayNext()
                                            }
                                            swipeOffset.value <= -triggerThresholdPx -> {
                                                view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                                                onToggleFavorite()
                                            }
                                        }
                                        scope.launch {
                                            swipeOffset.animateTo(
                                                0f,
                                                spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium)
                                            )
                                        }
                                    },
                                    onDragCancel = {
                                        crossedTrigger = false
                                        scope.launch {
                                            swipeOffset.animateTo(0f, spring(dampingRatio = Spring.DampingRatioNoBouncy))
                                        }
                                    }
                                )
                            }
                        } else {
                            Modifier
                        }
                    )
                    .combinedClickable(
                        onClick = {
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            onClick()
                        },
                        onLongClick = onLongClick?.let { cb ->
                            {
                                view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                                cb()
                            }
                        }
                    )
            ) {
                if (isCurrent) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .width(3.dp)
                            .height(34.dp)
                            .clip(RoundedCornerShape(topEnd = 3.dp, bottomEnd = 3.dp))
                            .background(colors.accent)
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (indexLabel != null) {
                        Box(modifier = Modifier.width(28.dp), contentAlignment = Alignment.CenterStart) {
                            if (isCurrent) {
                                AnimatedSpectrumBars(isPlaying = isPlaying, color = colors.accent)
                            } else {
                                Text(
                                    text = indexLabel,
                                    color = colors.textMuted,
                                    fontFamily = TakamuraMonoFont,
                                    fontSize = 11.5.sp,
                                    style = TextStyle(fontFeatureSettings = "tnum")
                                )
                            }
                        }
                    }

                    if (showArtwork) {
                        Box(modifier = Modifier.size(52.dp), contentAlignment = Alignment.Center) {
                            AlbumArtImage(
                                albumId = track.albumId,
                                trackId = track.id,
                                trackUri = track.contentUri,
                                artworkUri = track.artworkUri,
                                filePath = track.filePath,
                                contentDescription = track.title,
                                cornerRadius = 10.dp,
                                modifier = Modifier.fillMaxSize()
                            )
                            if (isSelected) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(colors.accent.copy(alpha = 0.85f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.Check, "Selected", tint = colors.onAccent, modifier = Modifier.size(24.dp))
                                }
                            }
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = track.title,
                            color = if (isCurrent) colors.accent else colors.textPrimary,
                            fontSize = 14.5.sp,
                            fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            if (track.isPinned) {
                                Icon(
                                    imageVector = Icons.Rounded.PushPin,
                                    contentDescription = "Pinned",
                                    tint = colors.accent,
                                    modifier = Modifier.size(11.dp)
                                )
                            }
                            if (track.isLossless) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(colors.emerald.copy(alpha = 0.14f))
                                        .padding(horizontal = 4.dp, vertical = 1.dp)
                                ) {
                                    Text(
                                        text = track.codecLabel,
                                        color = colors.emerald,
                                        fontFamily = TakamuraMonoFont,
                                        fontSize = 8.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1
                                    )
                                }
                            }
                            Text(
                                text = track.artist,
                                color = colors.textSecondary,
                                fontSize = 12.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            Text(
                                text = "· ${formatDuration(track.durationMs)}",
                                color = colors.textMuted,
                                fontFamily = TakamuraMonoFont,
                                fontSize = 11.sp,
                                maxLines = 1,
                                softWrap = false,
                                style = TextStyle(fontFeatureSettings = "tnum")
                            )
                            if (isCurrent && indexLabel == null) {
                                AnimatedSpectrumBars(
                                    isPlaying = isPlaying,
                                    color = colors.accent,
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                            if (track.isFavorite) {
                                Icon(
                                    imageVector = Icons.Rounded.Favorite,
                                    contentDescription = "Loved",
                                    tint = colors.shuRed,
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.width(4.dp))

                    if (isSelectionMode) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(if (isSelected) colors.accent else Color.Transparent)
                                .border(1.5.dp, if (isSelected) colors.accent else colors.textMuted, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isSelected) {
                                Icon(Icons.Rounded.Check, null, tint = colors.onAccent, modifier = Modifier.size(15.dp))
                            }
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .bouncingClickable(scaleDown = 0.90f, onClick = onMoreClick),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MoreVert,
                                contentDescription = "Track options",
                                tint = colors.textMuted,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }
            }
        }

        if (showDivider) {
            HairlineDivider(modifier = Modifier.padding(start = if (showArtwork) 84.dp else 46.dp, end = 18.dp))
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
    onCreatePlaylistAndAdd: (String) -> Unit,
    onRemoveFromCurrentPlaylist: (() -> Unit)? = null,
    onGoToAlbum: (() -> Unit)? = null,
    onGoToArtist: (() -> Unit)? = null,
    onShare: (() -> Unit)? = null,
    onTogglePin: (() -> Unit)? = null
) {
    val colors = LocalTakamuraColors.current
    var showPlaylistPicker by remember { mutableStateOf(false) }
    var newPlaylistName by remember { mutableStateOf("") }

    TakamuraBottomSheet(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 6.dp)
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
                    cornerRadius = 10.dp,
                    modifier = Modifier.size(52.dp)
                )
                Spacer(modifier = Modifier.width(13.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track.title,
                        color = colors.textPrimary,
                        fontSize = 15.5.sp,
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
                    Text(
                        text = "${track.formatBadge} · ${track.sizeMbLabel}",
                        color = if (track.isLossless) colors.emerald else colors.textMuted,
                        fontFamily = TakamuraMonoFont,
                        fontSize = 10.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            HairlineDivider()
            Spacer(modifier = Modifier.height(6.dp))

            if (!showPlaylistPicker) {
                OptionActionRow(Icons.Rounded.PlayArrow, "Play Now", colors.accent) {
                    onPlayNow(); onDismiss()
                }
                OptionActionRow(Icons.Rounded.QueuePlayNext, "Play Next", colors.textPrimary) {
                    onPlayNext(); onDismiss()
                }
                OptionActionRow(Icons.AutoMirrored.Rounded.QueueMusic, "Add to Queue", colors.textPrimary) {
                    onAddToQueue(); onDismiss()
                }
                OptionActionRow(
                    if (track.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    if (track.isFavorite) "Remove from Loved" else "Add to Loved",
                    if (track.isFavorite) colors.shuRed else colors.textPrimary
                ) {
                    onToggleFavorite(); onDismiss()
                }
                if (onTogglePin != null) {
                    OptionActionRow(
                        Icons.Rounded.PushPin,
                        if (track.isPinned) "Unpin Track" else "Pin to Top of Latest",
                        if (track.isPinned) colors.accent else colors.textPrimary
                    ) {
                        onTogglePin(); onDismiss()
                    }
                }
                OptionActionRow(Icons.AutoMirrored.Rounded.PlaylistAdd, "Add to Playlist", colors.textPrimary) {
                    showPlaylistPicker = true
                }
                if (onRemoveFromCurrentPlaylist != null) {
                    OptionActionRow(Icons.Rounded.DeleteOutline, "Remove from This Playlist", colors.shuRed) {
                        onRemoveFromCurrentPlaylist(); onDismiss()
                    }
                }
                if (onGoToAlbum != null) {
                    OptionActionRow(Icons.Rounded.Album, "Go to Album", colors.textSecondary) {
                        onDismiss(); onGoToAlbum()
                    }
                }
                if (onGoToArtist != null) {
                    OptionActionRow(Icons.Rounded.Person, "Go to Artist", colors.textSecondary) {
                        onDismiss(); onGoToArtist()
                    }
                }
                if (onShare != null) {
                    OptionActionRow(Icons.Rounded.Share, "Share Audio File", colors.textSecondary) {
                        onDismiss(); onShare()
                    }
                }
                OptionActionRow(Icons.Rounded.Info, "Audio Signal & File Info", colors.textSecondary) {
                    onDismiss()
                    onInspectAudio()
                }
            } else {
                Text(
                    text = "Add to Playlist",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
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
                        shape = RoundedCornerShape(12.dp),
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
                            .clip(RoundedCornerShape(12.dp))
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

                Spacer(modifier = Modifier.height(10.dp))

                if (playlists.isEmpty()) {
                    Text(
                        text = "No playlists yet — enter a name above to create & add.",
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
                            SumiCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onAddToPlaylist(pl.id)
                                        onDismiss()
                                    },
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(pl.name, color = colors.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                    Text(
                                        text = "${pl.trackIds.size}",
                                        color = colors.textMuted,
                                        fontFamily = TakamuraMonoFont,
                                        fontSize = 11.5.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
fun AudioInspectorSheet(
    track: Track,
    onDismiss: () -> Unit,
    onInspectStream: (suspend () -> AudioStreamInfo)? = null
) {
    val colors = LocalTakamuraColors.current
    var streamInfo by remember(track.id) { mutableStateOf<AudioStreamInfo?>(null) }
    var isProbing by remember(track.id) { mutableStateOf(onInspectStream != null) }

    LaunchedEffect(track.id, onInspectStream) {
        if (onInspectStream != null) {
            isProbing = true
            streamInfo = runCatching { onInspectStream() }.getOrNull()
            isProbing = false
        } else {
            streamInfo = null
            isProbing = false
        }
    }

    TakamuraBottomSheet(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(colors.accent))
                    Text(
                        text = "SIGNAL INSPECTOR · 音響情報",
                        color = colors.textSecondary,
                        fontFamily = TakamuraMonoFont,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.2.sp
                    )
                }
                if (streamInfo?.isHiRes == true) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(colors.amber.copy(alpha = 0.16f))
                            .border(0.7.dp, colors.amber.copy(alpha = 0.6f), RoundedCornerShape(6.dp))
                            .padding(horizontal = 7.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "HI-RES",
                            color = colors.amber,
                            fontFamily = TakamuraMonoFont,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp
                        )
                    }
                }
            }

            SumiCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                elevated = true
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    InspectorRow("TITLE", track.title)
                    InspectorRow("ARTIST", track.artist)
                    InspectorRow("ALBUM", track.album)
                    HairlineDivider()
                    InspectorRow("CODEC", "${track.codecLabel} · ${if (track.isLossless) "Lossless" else "Lossy"}")
                    if (onInspectStream != null) {
                        val info = streamInfo
                        val sampleRateLabel = when {
                            isProbing -> "Probing…"
                            info != null && info.sampleRateHz > 0 -> {
                                val khz = info.sampleRateHz / 1000.0
                                if (info.sampleRateHz % 1000 == 0) "${info.sampleRateHz / 1000}.0 kHz"
                                else "%.1f kHz".format(khz)
                            }
                            else -> "—"
                        }
                        val bitDepthLabel = when {
                            isProbing -> "Probing…"
                            info != null && info.bitDepth > 0 -> "${info.bitDepth}-bit"
                            else -> if (track.isLossless) "16-bit" else "—"
                        }
                        val channelsLabel = when {
                            isProbing -> "Probing…"
                            info == null || info.channelCount <= 0 -> "—"
                            info.channelCount == 1 -> "Mono"
                            info.channelCount == 2 -> "Stereo"
                            else -> "${info.channelCount} ch"
                        }
                        val profileLabel = when {
                            isProbing -> "Probing…"
                            info != null && info.codecProfile.isNotBlank() -> info.codecProfile
                            else -> track.codecLabel
                        }
                        InspectorRow("SAMPLE RATE", sampleRateLabel)
                        InspectorRow("BIT DEPTH", bitDepthLabel)
                        InspectorRow("CHANNELS", channelsLabel)
                        InspectorRow("PROFILE", profileLabel)
                    }
                    InspectorRow("BITRATE", if (track.bitrateKbps > 0) "${track.bitrateKbps} kbps" else "Variable")
                    InspectorRow("LENGTH", formatDuration(track.durationMs))
                    InspectorRow("SIZE", track.sizeMbLabel)
                    InspectorRow("YEAR", if (track.year > 0) track.year.toString() else "—")
                    InspectorRow("PLAYS", "${track.playCount}")
                    HairlineDivider()
                    InspectorRow("FOLDER", track.folderName)
                    if (track.filePath.isNotBlank()) {
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text("PATH", color = colors.textMuted, fontFamily = TakamuraMonoFont, fontSize = 10.sp)
                            Text(
                                text = track.filePath,
                                color = colors.textSecondary,
                                fontFamily = TakamuraMonoFont,
                                fontSize = 10.5.sp,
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
        Text(label, color = colors.textMuted, fontFamily = TakamuraMonoFont, fontSize = 10.sp, letterSpacing = 0.8.sp)
        Spacer(modifier = Modifier.width(16.dp))
        Text(
            text = value,
            color = colors.textPrimary,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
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
            .clip(RoundedCornerShape(10.dp))
            .clickable {
                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                onClick()
            }
            .padding(horizontal = 6.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(imageVector = icon, contentDescription = label, tint = tint, modifier = Modifier.size(20.dp))
        Spacer(modifier = Modifier.width(14.dp))
        Text(text = label, color = tint, fontSize = 14.5.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
fun BatchPlaylistPickerSheet(
    trackCount: Int,
    playlists: List<Playlist>,
    onDismiss: () -> Unit,
    onSelectPlaylist: (Long) -> Unit,
    onCreateAndAdd: (String) -> Unit
) {
    val colors = LocalTakamuraColors.current
    var newName by remember { mutableStateOf("") }

    TakamuraBottomSheet(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Add $trackCount tracks to playlist",
                color = colors.textPrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    placeholder = { Text("New playlist name", color = colors.textMuted, fontSize = 13.5.sp) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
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
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.accent)
                        .bouncingClickable {
                            if (newName.isNotBlank()) {
                                onCreateAndAdd(newName.trim())
                                onDismiss()
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Add, "Create playlist", tint = colors.onAccent)
                }
            }

            if (playlists.isNotEmpty()) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(playlists, key = { it.id }) { pl ->
                        SumiCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onSelectPlaylist(pl.id)
                                    onDismiss()
                                },
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(pl.name, color = colors.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                Text("${pl.trackIds.size}", color = colors.textMuted, fontFamily = TakamuraMonoFont, fontSize = 11.5.sp)
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

