package com.takamura.ui.screens.player

import android.view.HapticFeedbackConstants
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.takamura.domain.model.EqualizerState
import com.takamura.domain.model.RepeatModeUi
import com.takamura.domain.model.Track
import com.takamura.domain.model.formatDuration
import com.takamura.ui.TakamuraUiState
import com.takamura.ui.TakamuraViewModel
import com.takamura.ui.components.AlbumArtImage
import com.takamura.ui.components.AnimatedSpectrumBars
import com.takamura.ui.components.FluidChromaticBackdrop
import com.takamura.ui.components.LiquidGlassSurface
import com.takamura.ui.components.MorphingPlayPauseButton
import com.takamura.ui.components.WavySeekbar
import com.takamura.ui.theme.LocalTakamuraColors
import com.takamura.ui.theme.tabular
import kotlinx.coroutines.launch

@Composable
fun NowPlayingSheet(
    uiState: TakamuraUiState,
    viewModel: TakamuraViewModel,
    onCollapse: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalTakamuraColors.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val playback = uiState.playback
    val track = playback.currentTrack ?: return

    var activeMode by remember { mutableIntStateOf(0) } // 0=Player, 1=Lyrics, 2=Queue
    var showEqSheet by remember { mutableStateOf(false) }
    var showSleepSheet by remember { mutableStateOf(false) }

    val dismissOffsetY = remember { Animatable(0f) }

    BackHandler {
        if (activeMode != 0) activeMode = 0 else onCollapse()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer {
                translationY = dismissOffsetY.value.coerceAtLeast(0f)
                val progress = (dismissOffsetY.value / 700f).coerceIn(0f, 1f)
                alpha = 1f - progress * 0.25f
                scaleX = 1f - progress * 0.05f
                scaleY = 1f - progress * 0.05f
            }
            .pointerInput(activeMode) {
                if (activeMode == 0) {
                    detectVerticalDragGestures(
                        onVerticalDrag = { _, delta ->
                            scope.launch {
                                dismissOffsetY.snapTo((dismissOffsetY.value + delta).coerceAtLeast(0f))
                            }
                        },
                        onDragEnd = {
                            if (dismissOffsetY.value > 220f) {
                                onCollapse()
                            } else {
                                scope.launch {
                                    dismissOffsetY.animateTo(
                                        0f,
                                        spring(dampingRatio = Spring.DampingRatioMediumBouncy)
                                    )
                                }
                            }
                        },
                        onDragCancel = {
                            scope.launch { dismissOffsetY.animateTo(0f, spring()) }
                        }
                    )
                }
            }
    ) {
        FluidChromaticBackdrop(
            enabled = uiState.prefs.fluidShaderEnabled,
            intensity = 1.0f,
            animateMotion = playback.isPlaying
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Bar: Collapse + Segmented Switcher (Player / Lyrics / Queue)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                LiquidGlassSurface(
                    modifier = Modifier
                        .size(42.dp)
                        .clickable(onClick = onCollapse),
                    shape = CircleShape,
                    elevated = true
                ) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = "Collapse",
                            tint = colors.textPrimary,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }

                LiquidGlassSurface(
                    modifier = Modifier.height(38.dp),
                    shape = RoundedCornerShape(19.dp),
                    elevated = true
                ) {
                    Row(
                        modifier = Modifier.padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        listOf("Player", "Lyrics", "Queue").forEachIndexed { idx, label ->
                            val selected = activeMode == idx
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(if (selected) colors.accent.copy(alpha = 0.25f) else Color.Transparent)
                                    .clickable {
                                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                        activeMode = idx
                                    }
                                    .padding(horizontal = 14.dp, vertical = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    color = if (selected) colors.textPrimary else colors.textSecondary,
                                    fontSize = 12.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                )
                            }
                        }
                    }
                }

                // Format Badge Pill
                LiquidGlassSurface(
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.height(32.dp)
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = track.formatBadge.substringBefore(" ·"),
                            color = colors.accent,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.labelMedium.tabular()
                        )
                    }
                }
            }

            // Middle Interactive Stage
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(vertical = 12.dp)
            ) {
                AnimatedContent(
                    targetState = activeMode,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "playerMode"
                ) { mode ->
                    when (mode) {
                        0 -> ArtworkStage(
                            track = track,
                            isPlaying = playback.isPlaying,
                            onSkipNext = { viewModel.skipNext() },
                            onSkipPrev = { viewModel.skipPrevious() }
                        )
                        1 -> SyncedLyricsStage(
                            uiState = uiState,
                            onSeekToMs = { viewModel.seekToMs(it) }
                        )
                        else -> QueueStage(
                            queue = playback.queue,
                            currentIndex = playback.currentIndex,
                            isPlaying = playback.isPlaying,
                            onJump = { viewModel.jumpToQueueIndex(it) },
                            onRemove = { viewModel.removeFromQueue(it) }
                        )
                    }
                }
            }

            // Bottom Controls Section
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Title + Artist + Favorite Heart
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = track.title,
                            color = colors.textPrimary,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "${track.artist} · ${track.album}",
                            color = colors.textSecondary,
                            fontSize = 14.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    val favScale by animateFloatAsState(
                        targetValue = if (track.isFavorite) 1.15f else 1f,
                        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                        label = "favScale"
                    )
                    LiquidGlassSurface(
                        modifier = Modifier
                            .size(46.dp)
                            .graphicsLayer {
                                scaleX = favScale
                                scaleY = favScale
                            }
                            .clickable {
                                view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                                viewModel.toggleFavorite(track)
                            },
                        shape = CircleShape,
                        tintColor = if (track.isFavorite) colors.rose else null
                    ) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (track.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                contentDescription = "Favorite",
                                tint = if (track.isFavorite) colors.rose else colors.textPrimary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }

                // Material 3 Expressive Wavy Seekbar + Timestamps
                val progress = if (playback.durationMs > 0L) {
                    (playback.positionMs.toFloat() / playback.durationMs.toFloat()).coerceIn(0f, 1f)
                } else 0f

                Column(modifier = Modifier.fillMaxWidth()) {
                    WavySeekbar(
                        progress = progress,
                        isPlaying = playback.isPlaying,
                        wavyEnabled = uiState.prefs.wavySeekbarEnabled,
                        onSeek = { viewModel.seekToFraction(it) }
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = formatDuration(playback.positionMs),
                            color = colors.textSecondary,
                            fontSize = 12.sp,
                            style = MaterialTheme.typography.bodyMedium.tabular()
                        )
                        Text(
                            text = track.formatBadge,
                            color = colors.accent.copy(alpha = 0.85f),
                            fontSize = 11.sp,
                            style = MaterialTheme.typography.labelMedium.tabular()
                        )
                        Text(
                            text = formatDuration(playback.durationMs),
                            color = colors.textSecondary,
                            fontSize = 12.sp,
                            style = MaterialTheme.typography.bodyMedium.tabular()
                        )
                    }
                }

                // Primary Transport Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SpringIconButton(
                        icon = Icons.Rounded.Shuffle,
                        contentDescription = "Shuffle",
                        tint = if (playback.shuffleEnabled) colors.accent else colors.textSecondary,
                        size = 44.dp,
                        iconSize = 23.dp,
                        onClick = { viewModel.toggleShuffle() }
                    )

                    SpringIconButton(
                        icon = Icons.Rounded.SkipPrevious,
                        contentDescription = "Previous",
                        tint = colors.textPrimary,
                        size = 54.dp,
                        iconSize = 34.dp,
                        onClick = { viewModel.skipPrevious() }
                    )

                    MorphingPlayPauseButton(
                        isPlaying = playback.isPlaying,
                        size = 76.dp,
                        onClick = { viewModel.togglePlayPause() }
                    )

                    SpringIconButton(
                        icon = Icons.Rounded.SkipNext,
                        contentDescription = "Next",
                        tint = colors.textPrimary,
                        size = 54.dp,
                        iconSize = 34.dp,
                        onClick = { viewModel.skipNext() }
                    )

                    val repeatIcon = if (playback.repeatMode == RepeatModeUi.ONE) {
                        Icons.Rounded.RepeatOne
                    } else {
                        Icons.Rounded.Repeat
                    }
                    SpringIconButton(
                        icon = repeatIcon,
                        contentDescription = "Repeat",
                        tint = if (playback.repeatMode != RepeatModeUi.OFF) colors.accent else colors.textSecondary,
                        size = 44.dp,
                        iconSize = 23.dp,
                        onClick = { viewModel.cycleRepeatMode() }
                    )
                }

                // Bottom Utility Glass Strip (EQ, Speed, Sleep Timer, Lyrics/Queue)
                LiquidGlassSurface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(26.dp),
                    elevated = true
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        UtilityChip(
                            icon = Icons.Rounded.Equalizer,
                            label = if (uiState.equalizer.enabled) "EQ On" else "EQ",
                            active = uiState.equalizer.enabled,
                            onClick = { showEqSheet = true }
                        )
                        UtilityChip(
                            icon = Icons.Rounded.Speed,
                            label = "${"%.2g".format(playback.playbackSpeed)}x",
                            active = playback.playbackSpeed != 1.0f,
                            onClick = {
                                val next = when {
                                    playback.playbackSpeed < 1.0f -> 1.0f
                                    playback.playbackSpeed < 1.25f -> 1.25f
                                    playback.playbackSpeed < 1.5f -> 1.5f
                                    playback.playbackSpeed < 2.0f -> 2.0f
                                    else -> 0.75f
                                }
                                viewModel.setPlaybackSpeed(next)
                            }
                        )
                        val sleepActive = playback.sleepTimerRemainingMs > 0L || playback.sleepAfterCurrentTrack
                        val sleepLabel = when {
                            playback.sleepAfterCurrentTrack -> "Track End"
                            playback.sleepTimerRemainingMs > 0L -> formatDuration(playback.sleepTimerRemainingMs)
                            else -> "Sleep"
                        }
                        UtilityChip(
                            icon = Icons.Rounded.Bedtime,
                            label = sleepLabel,
                            active = sleepActive,
                            onClick = { showSleepSheet = true }
                        )
                        UtilityChip(
                            icon = if (activeMode == 1) Icons.Rounded.QueueMusic else Icons.Rounded.Lyrics,
                            label = if (activeMode == 1) "Queue" else "Lyrics",
                            active = activeMode != 0,
                            onClick = { activeMode = if (activeMode == 1) 2 else 1 }
                        )
                    }
                }
            }
        }
    }

    if (showEqSheet) {
        EqualizerBottomSheet(
            eq = uiState.equalizer,
            playbackSpeed = playback.playbackSpeed,
            onDismiss = { showEqSheet = false },
            onToggleEnabled = { viewModel.setEqEnabled(it) },
            onSelectPreset = { viewModel.applyEqPreset(it) },
            onBandChange = { idx, mb -> viewModel.setEqBandLevel(idx, mb) },
            onBassBoostChange = { viewModel.setBassBoost(it) },
            onSpeedChange = { viewModel.setPlaybackSpeed(it) }
        )
    }

    if (showSleepSheet) {
        SleepTimerBottomSheet(
            remainingMs = playback.sleepTimerRemainingMs,
            afterCurrent = playback.sleepAfterCurrentTrack,
            onDismiss = { showSleepSheet = false },
            onSelectMinutes = {
                viewModel.setSleepTimerMinutes(it)
                showSleepSheet = false
            },
            onSelectAfterTrack = {
                viewModel.setSleepAfterCurrentTrack()
                showSleepSheet = false
            }
        )
    }
}

@Composable
private fun ArtworkStage(
    track: Track,
    isPlaying: Boolean,
    onSkipNext: () -> Unit,
    onSkipPrev: () -> Unit
) {
    val colors = LocalTakamuraColors.current
    val view = LocalView.current

    var dragX by remember { mutableFloatStateOf(0f) }
    val smoothDragX by animateFloatAsState(
        targetValue = dragX,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "artDrag"
    )
    val playScale by animateFloatAsState(
        targetValue = if (isPlaying) 1.0f else 0.90f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "artPlayScale"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(track.id) {
                detectHorizontalDragGestures(
                    onHorizontalDrag = { _, delta -> dragX += delta },
                    onDragEnd = {
                        when {
                            dragX < -130f -> {
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                onSkipNext()
                            }
                            dragX > 130f -> {
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                onSkipPrev()
                            }
                        }
                        dragX = 0f
                    },
                    onDragCancel = { dragX = 0f }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        // Soft ambient colored halo behind artwork (zero live Gaussian blur cost)
        Box(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .aspectRatio(1f)
                .graphicsLayer {
                    scaleX = playScale * 1.06f
                    scaleY = playScale * 1.06f
                }
                .background(
                    Brush.radialGradient(
                        listOf(
                            colors.accent.copy(alpha = if (isPlaying) 0.36f else 0.14f),
                            Color.Transparent
                        )
                    ),
                    shape = CircleShape
                )
        )

        AlbumArtImage(
            artworkUri = track.artworkUri,
            contentDescription = track.title,
            sizePx = 1024,
            cornerRadius = 30.dp,
            modifier = Modifier
                .fillMaxWidth(0.86f)
                .aspectRatio(1f)
                .graphicsLayer {
                    scaleX = playScale
                    scaleY = playScale
                    translationX = smoothDragX * 0.45f
                    rotationZ = (smoothDragX / 45f).coerceIn(-8f, 8f)
                }
        )
    }
}

@Composable
private fun SyncedLyricsStage(
    uiState: TakamuraUiState,
    onSeekToMs: (Long) -> Unit
) {
    val colors = LocalTakamuraColors.current
    val lines = uiState.playback.lyrics
    val synced = uiState.playback.isSyncedLyrics
    val posMs = uiState.playback.positionMs
    val listState = rememberLazyListState()

    if (lines.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            LiquidGlassSurface(
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.padding(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(Icons.Rounded.Lyrics, null, tint = colors.accent, modifier = Modifier.size(36.dp))
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("No Synced Lyrics Found", color = colors.textPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Place a matching .lrc file in the same folder as this audio file for live auto-scrolling lyrics.",
                        color = colors.textSecondary,
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
        return
    }

    val activeIndex = remember(lines, posMs, synced) {
        if (!synced) -1
        else lines.indexOfLast { it.timeMs <= posMs + 150L }
    }

    LaunchedEffect(activeIndex) {
        if (activeIndex >= 0) {
            listState.animateScrollToItem((activeIndex - 2).coerceAtLeast(0))
        }
    }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(vertical = 36.dp, horizontal = 8.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        itemsIndexed(lines, key = { idx, l -> "${idx}_${l.timeMs}" }) { idx, line ->
            val isActive = idx == activeIndex
            val scale by animateFloatAsState(
                targetValue = if (isActive) 1.06f else 0.96f,
                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                label = "lyricScale"
            )
            Text(
                text = line.text,
                color = if (isActive || !synced) colors.textPrimary else colors.textSecondary.copy(alpha = 0.50f),
                fontSize = if (isActive) 22.sp else 18.sp,
                fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                lineHeight = 28.sp,
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                    }
                    .clickable(enabled = synced) { onSeekToMs(line.timeMs) }
            )
        }
    }
}

@Composable
private fun QueueStage(
    queue: List<Track>,
    currentIndex: Int,
    isPlaying: Boolean,
    onJump: (Int) -> Unit,
    onRemove: (Int) -> Unit
) {
    val colors = LocalTakamuraColors.current
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        itemsIndexed(queue, key = { idx, t -> "${idx}_${t.id}" }) { idx, item ->
            val isCurrent = idx == currentIndex
            LiquidGlassSurface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onJump(idx) },
                shape = RoundedCornerShape(18.dp),
                tintColor = if (isCurrent) colors.accent else null
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AlbumArtImage(
                        artworkUri = item.artworkUri,
                        contentDescription = item.title,
                        sizePx = 128,
                        cornerRadius = 10.dp,
                        modifier = Modifier.size(42.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = item.title,
                            color = if (isCurrent) colors.accent else colors.textPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = item.artist,
                            color = colors.textSecondary,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (isCurrent) {
                        AnimatedSpectrumBars(isPlaying = isPlaying, color = colors.accent)
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Remove",
                            tint = colors.textSecondary,
                            modifier = Modifier
                                .size(20.dp)
                                .clickable { onRemove(idx) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SpringIconButton(
    icon: ImageVector,
    contentDescription: String,
    tint: Color,
    size: androidx.compose.ui.unit.Dp,
    iconSize: androidx.compose.ui.unit.Dp,
    onClick: () -> Unit
) {
    val view = LocalView.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.84f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "btnScale"
    )
    Box(
        modifier = Modifier
            .size(size)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .clickable(
                interactionSource = interaction,
                indication = null
            ) {
                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                onClick()
            },
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription, tint = tint, modifier = Modifier.size(iconSize))
    }
}

@Composable
private fun UtilityChip(
    icon: ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit
) {
    val colors = LocalTakamuraColors.current
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (active) colors.accent else colors.textSecondary,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = label,
            color = if (active) colors.accent else colors.textSecondary,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            style = MaterialTheme.typography.labelMedium.tabular()
        )
    }
}

@Composable
private fun EqualizerBottomSheet(
    eq: EqualizerState,
    playbackSpeed: Float,
    onDismiss: () -> Unit,
    onToggleEnabled: (Boolean) -> Unit,
    onSelectPreset: (Int) -> Unit,
    onBandChange: (Int, Int) -> Unit,
    onBassBoostChange: (Int) -> Unit,
    onSpeedChange: (Float) -> Unit
) {
    val colors = LocalTakamuraColors.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF0D1320),
        contentColor = colors.textPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Sound FX & Equalizer", fontSize = 19.sp, fontWeight = FontWeight.Bold)
                Switch(checked = eq.enabled, onCheckedChange = onToggleEnabled)
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                itemsIndexed(eq.presetNames) { idx, name ->
                    val selected = eq.enabled && eq.presetIndex == idx
                    LiquidGlassSurface(
                        modifier = Modifier.clickable { onSelectPreset(idx) },
                        shape = RoundedCornerShape(16.dp),
                        tintColor = if (selected) colors.accent else null
                    ) {
                        Text(
                            text = name,
                            color = colors.textPrimary,
                            fontSize = 12.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }
                }
            }

            if (eq.bands.isEmpty()) {
                Text(
                    text = "Start playing a track (with Hardware Audio Offload off) to unlock live 5-band EQ sliders.",
                    color = colors.textSecondary,
                    fontSize = 13.sp
                )
            } else {
                eq.bands.forEach { band ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = band.centerFreqLabel,
                            color = colors.textSecondary,
                            fontSize = 12.sp,
                            modifier = Modifier.width(52.dp)
                        )
                        Slider(
                            value = band.levelMb.toFloat(),
                            onValueChange = { onBandChange(band.index, it.toInt()) },
                            valueRange = band.minMb.toFloat()..band.maxMb.toFloat(),
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "${band.levelMb / 100}dB",
                            color = colors.accent,
                            fontSize = 12.sp,
                            modifier = Modifier.width(42.dp),
                            textAlign = TextAlign.End
                        )
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Bass Boost", color = colors.textPrimary, fontSize = 13.sp, modifier = Modifier.width(84.dp))
                Slider(
                    value = eq.bassBoostStrength.toFloat(),
                    onValueChange = { onBassBoostChange(it.toInt()) },
                    valueRange = 0f..1000f,
                    modifier = Modifier.weight(1f)
                )
                Text("${eq.bassBoostStrength / 10}%", color = colors.accent, fontSize = 12.sp, modifier = Modifier.width(40.dp))
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f).forEach { sp ->
                    val sel = playbackSpeed == sp
                    LiquidGlassSurface(
                        modifier = Modifier
                            .weight(1f)
                            .height(36.dp)
                            .clickable { onSpeedChange(sp) },
                        shape = RoundedCornerShape(14.dp),
                        tintColor = if (sel) colors.accent else null
                    ) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text("${sp}x", color = colors.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@Composable
private fun SleepTimerBottomSheet(
    remainingMs: Long,
    afterCurrent: Boolean,
    onDismiss: () -> Unit,
    onSelectMinutes: (Int) -> Unit,
    onSelectAfterTrack: () -> Unit
) {
    val colors = LocalTakamuraColors.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF0D1320),
        contentColor = colors.textPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Sleep Timer", fontSize = 19.sp, fontWeight = FontWeight.Bold)
            if (remainingMs > 0L) {
                Text("Stopping in ${formatDuration(remainingMs)}", color = colors.accent, fontSize = 13.sp)
            } else if (afterCurrent) {
                Text("Stopping at end of current track", color = colors.accent, fontSize = 13.sp)
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(15, 30, 45, 60).forEach { min ->
                    LiquidGlassSurface(
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .clickable { onSelectMinutes(min) },
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text("${min}m", color = colors.textPrimary, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LiquidGlassSurface(
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .clickable(onClick = onSelectAfterTrack),
                    shape = RoundedCornerShape(16.dp),
                    tintColor = if (afterCurrent) colors.accent else null
                ) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("End of Track", color = colors.textPrimary, fontWeight = FontWeight.SemiBold)
                    }
                }
                LiquidGlassSurface(
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .clickable { onSelectMinutes(0) },
                    shape = RoundedCornerShape(16.dp),
                    tintColor = colors.rose
                ) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("Turn Off", color = colors.textPrimary, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
            Spacer(modifier = Modifier.height(22.dp))
        }
    }
}
