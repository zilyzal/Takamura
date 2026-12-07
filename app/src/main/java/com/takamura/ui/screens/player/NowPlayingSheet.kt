package com.takamura.ui.screens.player

import android.view.HapticFeedbackConstants
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.takamura.domain.model.ArtworkStageMode
import com.takamura.domain.model.EqualizerBandUi
import com.takamura.domain.model.EqualizerState
import com.takamura.domain.model.PlaybackMetaState
import com.takamura.domain.model.RepeatModeUi
import com.takamura.domain.model.Track
import com.takamura.domain.model.UserPrefs
import com.takamura.domain.model.formatDuration
import com.takamura.ui.TakamuraViewModel
import com.takamura.ui.components.AlbumArtImage
import com.takamura.ui.components.AnimatedSpectrumBars
import com.takamura.ui.components.AuroraSilkBackdrop
import com.takamura.ui.components.ElasticWaveScrubber
import com.takamura.ui.components.PolygonMorphPlayButton
import com.takamura.ui.components.PrismaticGlassSurface
import com.takamura.ui.components.SpinningVinylDisc
import com.takamura.ui.components.TakamuraBottomSheet
import com.takamura.ui.components.TakamuraSwitch
import com.takamura.ui.theme.LocalTakamuraColors
import com.takamura.ui.theme.tabular
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlin.coroutines.cancellation.CancellationException
import kotlin.math.abs

@Composable
fun NowPlayingSheet(
    playback: PlaybackMetaState,
    equalizer: EqualizerState,
    prefs: UserPrefs,
    viewModel: TakamuraViewModel,
    isFullyOpen: Boolean,
    onDragDownDeltaPx: (Float) -> Unit,
    onDragDownEnd: (Float) -> Unit,
    onPredictiveBackProgress: (Float) -> Unit,
    onCollapse: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalTakamuraColors.current
    val view = LocalView.current
    val track = playback.currentTrack ?: return

    var activeMode by remember { mutableIntStateOf(0) } // 0 = Stage, 1 = Lyrics, 2 = Queue
    var stageStyle by remember(prefs.vinylModeDefault) {
        mutableStateOf(if (prefs.vinylModeDefault) ArtworkStageMode.VINYL else ArtworkStageMode.COVERFLOW)
    }
    var showEqSheet by remember { mutableStateOf(false) }
    var showSleepSheet by remember { mutableStateOf(false) }
    var lastDragVel by remember { mutableFloatStateOf(0f) }

    // Android 17 Predictive Back: smoothly shrinks Now Playing live with edge gesture
    PredictiveBackHandler(enabled = isFullyOpen) { progress ->
        try {
            progress.collect { event ->
                if (activeMode == 0) {
                    onPredictiveBackProgress(event.progress)
                }
            }
            onPredictiveBackProgress(0f)
            if (activeMode != 0) {
                activeMode = 0
            } else {
                onCollapse()
            }
        } catch (_: CancellationException) {
            onPredictiveBackProgress(0f)
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        AuroraSilkBackdrop(
            enabled = prefs.fluidShaderEnabled,
            intensity = 1.0f,
            animateMotion = playback.isPlaying && isFullyOpen
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Drag Handle + Header Bar (Dedicated vertical drag-to-collapse zone -> zero gesture conflicts!)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .pointerInput(Unit) {
                        detectVerticalDragGestures(
                            onVerticalDrag = { change, dragAmount ->
                                change.consume()
                                lastDragVel = dragAmount
                                onDragDownDeltaPx(dragAmount)
                            },
                            onDragEnd = {
                                onDragDownEnd(lastDragVel)
                                lastDragVel = 0f
                            },
                            onDragCancel = {
                                onDragDownEnd(0f)
                                lastDragVel = 0f
                            }
                        )
                    },
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .padding(bottom = 10.dp)
                        .width(40.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(Color.White.copy(alpha = 0.28f))
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    PrismaticGlassSurface(
                        modifier = Modifier
                            .size(42.dp)
                            .clickable {
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                onCollapse()
                            },
                        shape = CircleShape,
                        elevated = true
                    ) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.KeyboardArrowDown,
                                contentDescription = "Collapse",
                                tint = colors.textPrimary,
                                modifier = Modifier.size(25.dp)
                            )
                        }
                    }

                    // Segmented Mode Pill: Stage / Lyrics / Queue
                    PrismaticGlassSurface(
                        modifier = Modifier.height(38.dp),
                        shape = RoundedCornerShape(19.dp),
                        elevated = true
                    ) {
                        Row(
                            modifier = Modifier.padding(3.dp),
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            listOf("Stage", "Lyrics", "Queue").forEachIndexed { idx, label ->
                                val selected = activeMode == idx
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(if (selected) colors.accent.copy(alpha = 0.26f) else Color.Transparent)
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

                    // 1-Tap Coverflow <-> Vinyl Turntable Switcher Pill
                    val isVinyl = stageStyle == ArtworkStageMode.VINYL
                    PrismaticGlassSurface(
                        modifier = Modifier
                            .size(42.dp)
                            .clickable {
                                view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                                activeMode = 0
                                stageStyle = if (isVinyl) ArtworkStageMode.COVERFLOW else ArtworkStageMode.VINYL
                            },
                        shape = CircleShape,
                        elevated = true,
                        tintColor = if (isVinyl) colors.accent else null
                    ) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Album,
                                contentDescription = "Toggle Vinyl Turntable",
                                tint = if (isVinyl) colors.accent else colors.textSecondary,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                    }
                }
            }

            // Center Interactive Stage (3D Coverflow Queue Deck / 120Hz Spinning Vinyl / Karaoke Lyrics / Live Queue)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(vertical = 10.dp)
            ) {
                AnimatedContent(
                    targetState = activeMode,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "nowPlayingStageMode"
                ) { mode ->
                    when (mode) {
                        0 -> {
                            AnimatedContent(
                                targetState = stageStyle,
                                transitionSpec = { fadeIn() togetherWith fadeOut() },
                                label = "coverVsVinyl"
                            ) { style ->
                                if (style == ArtworkStageMode.VINYL) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .pointerInput(Unit) {
                                                detectTapGestures(
                                                    onDoubleTap = {
                                                        view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                                                        stageStyle = ArtworkStageMode.COVERFLOW
                                                    }
                                                )
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        SpinningVinylDisc(
                                            albumId = track.albumId,
                                            trackId = track.id,
                                            trackUri = track.contentUri,
                                            artworkUri = track.artworkUri,
                                            filePath = track.filePath,
                                            title = track.title,
                                            isPlaying = playback.isPlaying,
                                            modifier = Modifier
                                                .fillMaxWidth(0.92f)
                                                .aspectRatio(1f)
                                        )
                                    }
                                } else {
                                    CoverflowArtworkDeck(
                                        currentTrack = track,
                                        queue = playback.queue,
                                        currentIndex = playback.currentIndex,
                                        isPlaying = playback.isPlaying,
                                        onJumpToIndex = { viewModel.jumpToQueueIndex(it) },
                                        onDoubleTapToggleVinyl = {
                                            view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                                            stageStyle = ArtworkStageMode.VINYL
                                        }
                                    )
                                }
                            }
                        }

                        1 -> SyncedLyricsStage(
                            playback = playback,
                            viewModel = viewModel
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

            // Bottom Controls Deck
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Track Title + Artist + Codec Pill + Bouncy Favorite Heart
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = track.title,
                            color = colors.textPrimary,
                            fontSize = 23.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-0.5).sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = "${track.artist} · ${track.album}",
                            color = colors.textSecondary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    val favScale by animateFloatAsState(
                        targetValue = if (track.isFavorite) 1.14f else 1f,
                        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                        label = "favHeartBounce"
                    )
                    PrismaticGlassSurface(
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

                // Leaf-Isolated Elastic Harmonic Wave Scrubber (only this tiny block observes 75ms progress!)
                IsolatedScrubberBlock(
                    track = track,
                    isPlaying = playback.isPlaying,
                    wavyEnabled = prefs.wavySeekbarEnabled,
                    viewModel = viewModel
                )

                // Expressive Transport Controls (with M3 RoundedPolygon + Morph Hero Play Button!)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TactileTransportButton(
                        icon = Icons.Rounded.Shuffle,
                        contentDescription = "Shuffle",
                        tint = if (playback.shuffleEnabled) colors.accent else colors.textSecondary,
                        activeDot = playback.shuffleEnabled,
                        size = 44.dp,
                        iconSize = 22.dp,
                        onClick = { viewModel.toggleShuffle() }
                    )

                    TactileTransportButton(
                        icon = Icons.Rounded.SkipPrevious,
                        contentDescription = "Previous",
                        tint = colors.textPrimary,
                        size = 56.dp,
                        iconSize = 34.dp,
                        onClick = { viewModel.skipPrevious() }
                    )

                    PolygonMorphPlayButton(
                        isPlaying = playback.isPlaying,
                        size = 78.dp,
                        onClick = { viewModel.togglePlayPause() }
                    )

                    TactileTransportButton(
                        icon = Icons.Rounded.SkipNext,
                        contentDescription = "Next",
                        tint = colors.textPrimary,
                        size = 56.dp,
                        iconSize = 34.dp,
                        onClick = { viewModel.skipNext() }
                    )

                    val repeatIcon = if (playback.repeatMode == RepeatModeUi.ONE) {
                        Icons.Rounded.RepeatOne
                    } else {
                        Icons.Rounded.Repeat
                    }
                    TactileTransportButton(
                        icon = repeatIcon,
                        contentDescription = "Repeat",
                        tint = if (playback.repeatMode != RepeatModeUi.OFF) colors.accent else colors.textSecondary,
                        activeDot = playback.repeatMode != RepeatModeUi.OFF,
                        size = 44.dp,
                        iconSize = 22.dp,
                        onClick = { viewModel.cycleRepeatMode() }
                    )
                }

                // Bottom Refractive Utility Capsule (Sound Studio EQ, Speed/Pitch, Sleep, Lyrics/Queue)
                PrismaticGlassSurface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(25.dp),
                    elevated = true
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        UtilityActionPill(
                            icon = Icons.Rounded.Equalizer,
                            label = if (equalizer.enabled) "DSP On" else "Studio EQ",
                            active = equalizer.enabled,
                            onClick = { showEqSheet = true }
                        )
                        UtilityActionPill(
                            icon = Icons.Rounded.Speed,
                            label = "${"%.2g".format(playback.playbackSpeed)}x",
                            active = playback.playbackSpeed != 1.0f,
                            onClick = {
                                val next = when {
                                    playback.playbackSpeed < 0.99f -> 1.0f
                                    playback.playbackSpeed < 1.14f -> 1.15f
                                    playback.playbackSpeed < 1.29f -> 1.3f
                                    playback.playbackSpeed < 1.55f -> 0.85f // Dreamy 0.85x slowed!
                                    else -> 1.0f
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
                        UtilityActionPill(
                            icon = Icons.Rounded.Bedtime,
                            label = sleepLabel,
                            active = sleepActive,
                            onClick = { showSleepSheet = true }
                        )
                        UtilityActionPill(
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
        SoundStudioBottomSheet(
            eq = equalizer,
            playbackSpeed = playback.playbackSpeed,
            pitchLocked = prefs.pitchLockedSpeed,
            onDismiss = { showEqSheet = false },
            onToggleEnabled = { viewModel.setEqEnabled(it) },
            onSelectPreset = { viewModel.applyEqPreset(it) },
            onBandChange = { idx, mb -> viewModel.setEqBandLevel(idx, mb) },
            onBassBoostChange = { viewModel.setBassBoost(it) },
            onLoudnessChange = { viewModel.setLoudnessGain(it) },
            onSpeedChange = { viewModel.setPlaybackSpeed(it) },
            onTogglePitchLock = { viewModel.setPitchLockedSpeed(it) }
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
private fun IsolatedScrubberBlock(
    track: Track,
    isPlaying: Boolean,
    wavyEnabled: Boolean,
    viewModel: TakamuraViewModel
) {
    val colors = LocalTakamuraColors.current
    val progress by viewModel.progressState.collectAsStateWithLifecycle()

    Column(modifier = Modifier.fillMaxWidth()) {
        ElasticWaveScrubber(
            progress = progress.fraction,
            durationMs = progress.durationMs,
            isPlaying = isPlaying,
            wavyEnabled = wavyEnabled,
            onSeek = { viewModel.seekToFraction(it) }
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = formatDuration(progress.positionMs),
                color = colors.textSecondary,
                fontSize = 12.sp,
                style = MaterialTheme.typography.bodyMedium.tabular()
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(
                        if (track.isLossless) colors.emerald.copy(alpha = 0.16f)
                        else colors.subtleSurface
                    )
                    .border(
                        0.6.dp,
                        if (track.isLossless) colors.emerald.copy(alpha = 0.45f) else colors.hairline,
                        RoundedCornerShape(8.dp)
                    )
                    .padding(horizontal = 8.dp, vertical = 2.5.dp)
            ) {
                Text(
                    text = track.formatBadge,
                    color = if (track.isLossless) colors.emerald else colors.accent,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    style = MaterialTheme.typography.labelMedium.tabular()
                )
            }
            Text(
                text = formatDuration(progress.durationMs),
                color = colors.textSecondary,
                fontSize = 12.sp,
                style = MaterialTheme.typography.bodyMedium.tabular()
            )
        }
    }
}

/**
 * 3D Coverflow Queue Deck: HorizontalPager synced bidirectionally with Media3 queue!
 */
@Composable
private fun CoverflowArtworkDeck(
    currentTrack: Track,
    queue: List<Track>,
    currentIndex: Int,
    isPlaying: Boolean,
    onJumpToIndex: (Int) -> Unit,
    onDoubleTapToggleVinyl: () -> Unit
) {
    val colors = LocalTakamuraColors.current
    val view = LocalView.current
    val safeQueue = remember(queue, currentTrack) {
        queue.ifEmpty { listOf(currentTrack) }
    }
    val safeIndex = currentIndex.coerceIn(0, (safeQueue.size - 1).coerceAtLeast(0))

    val pagerState = rememberPagerState(
        initialPage = safeIndex,
        pageCount = { safeQueue.size }
    )

    // Keep pager aligned when user taps Next/Prev buttons or auto-advances
    LaunchedEffect(safeIndex, safeQueue.size) {
        if (!pagerState.isScrollInProgress && pagerState.currentPage != safeIndex && safeIndex in safeQueue.indices) {
            pagerState.animateScrollToPage(safeIndex)
        }
    }

    // Trigger track switch when user physically swipes cover deck to a new page
    LaunchedEffect(pagerState, safeQueue.size) {
        snapshotFlow { pagerState.settledPage }
            .distinctUntilChanged()
            .collect { page ->
                if (page != currentIndex && page in safeQueue.indices && queue.isNotEmpty()) {
                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    onJumpToIndex(page)
                }
            }
    }

    val breathingScale by animateFloatAsState(
        targetValue = if (isPlaying) 1.0f else 0.90f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "coverBreathing"
    )

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        // Ambient multi-stop glow behind active cover
        Box(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .aspectRatio(1f)
                .graphicsLayer {
                    scaleX = breathingScale * 1.08f
                    scaleY = breathingScale * 1.08f
                }
                .background(
                    Brush.radialGradient(
                        listOf(
                            colors.accent.copy(alpha = if (isPlaying) 0.36f else 0.14f),
                            colors.accentSecondary.copy(alpha = if (isPlaying) 0.16f else 0.06f),
                            Color.Transparent
                        )
                    ),
                    shape = CircleShape
                )
        )

        HorizontalPager(
            state = pagerState,
            contentPadding = PaddingValues(horizontal = 20.dp),
            pageSpacing = 16.dp,
            modifier = Modifier.fillMaxSize()
        ) { page ->
            val item = safeQueue.getOrNull(page) ?: currentTrack
            val pageOffset = ((pagerState.currentPage - page) + pagerState.currentPageOffsetFraction)
            val absOffset = abs(pageOffset).coerceIn(0f, 1f)

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        detectTapGestures(onDoubleTap = { onDoubleTapToggleVinyl() })
                    },
                contentAlignment = Alignment.Center
            ) {
                AlbumArtImage(
                    albumId = item.albumId,
                    trackId = item.id,
                    trackUri = item.contentUri,
                    artworkUri = item.artworkUri,
                    filePath = item.filePath,
                    contentDescription = item.title,
                    heroQuality = true,
                    cornerRadius = 32.dp,
                    modifier = Modifier
                        .fillMaxWidth(0.94f)
                        .aspectRatio(1f)
                        .graphicsLayer {
                            val coverScale = (1f - absOffset * 0.14f) * breathingScale
                            scaleX = coverScale
                            scaleY = coverScale
                            rotationY = (pageOffset * -16f).coerceIn(-18f, 18f)
                            alpha = 1f - absOffset * 0.32f
                            cameraDistance = 14f * density
                        }
                )
            }
        }
    }
}

/**
 * Depth-Focused Karaoke Synced Lyrics Stage (reads sidecar .lrc AND embedded audio lyrics!).
 */
@Composable
private fun SyncedLyricsStage(
    playback: PlaybackMetaState,
    viewModel: TakamuraViewModel
) {
    val colors = LocalTakamuraColors.current
    val view = LocalView.current
    val lines = playback.lyrics
    val synced = playback.isSyncedLyrics
    val progress by viewModel.progressState.collectAsStateWithLifecycle()
    val posMs = progress.positionMs
    val listState = rememberLazyListState()

    if (lines.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            PrismaticGlassSurface(
                shape = RoundedCornerShape(28.dp),
                modifier = Modifier.padding(16.dp),
                elevated = true
            ) {
                Column(
                    modifier = Modifier.padding(28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(Icons.Rounded.Lyrics, null, tint = colors.accent, modifier = Modifier.size(38.dp))
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("No Lyrics Embedded or Found", color = colors.textPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Takamura automatically displays embedded ID3 / FLAC Vorbis synced lyrics or any matching .lrc file in the track's folder.",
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
        else lines.indexOfLast { it.timeMs <= posMs + 160L }
    }

    LaunchedEffect(activeIndex) {
        if (activeIndex >= 0) {
            listState.animateScrollToItem((activeIndex - 2).coerceAtLeast(0))
        }
    }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(vertical = 48.dp, horizontal = 10.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        itemsIndexed(lines, key = { idx, l -> "${idx}_${l.timeMs}" }) { idx, line ->
            val distance = if (activeIndex >= 0) abs(idx - activeIndex) else 0
            val isActive = synced && idx == activeIndex

            val targetScale = when {
                !synced -> 1f
                isActive -> 1.05f
                distance == 1 -> 0.97f
                else -> 0.93f
            }
            val targetAlpha = when {
                !synced -> 0.92f
                isActive -> 1.0f
                distance == 1 -> 0.56f
                distance == 2 -> 0.34f
                else -> 0.20f
            }

            val scale by animateFloatAsState(
                targetValue = targetScale,
                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
                label = "lyricScale"
            )
            val lineAlpha by animateFloatAsState(
                targetValue = targetAlpha,
                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                label = "lyricAlpha"
            )

            Text(
                text = line.text,
                color = if (isActive) colors.textPrimary else colors.textSecondary,
                fontSize = if (isActive) 24.sp else 19.sp,
                fontWeight = if (isActive) FontWeight.ExtraBold else FontWeight.SemiBold,
                lineHeight = if (isActive) 31.sp else 26.sp,
                letterSpacing = (-0.3).sp,
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        alpha = lineAlpha
                        transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0f, 0.5f)
                    }
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(enabled = synced) {
                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        viewModel.seekToMs(line.timeMs)
                    }
                    .padding(vertical = 2.dp)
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
    val listState = rememberLazyListState()

    LaunchedEffect(currentIndex) {
        if (currentIndex >= 0 && currentIndex < queue.size) {
            listState.scrollToItem((currentIndex - 1).coerceAtLeast(0))
        }
    }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        itemsIndexed(queue, key = { idx, t -> "q_${idx}_${t.id}" }) { idx, item ->
            val isCurrent = idx == currentIndex
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(if (isCurrent) colors.accent.copy(alpha = 0.18f) else colors.subtleSurface)
                    .then(
                        if (isCurrent) Modifier.border(0.8.dp, colors.accent.copy(alpha = 0.4f), RoundedCornerShape(18.dp))
                        else Modifier
                    )
                    .clickable { onJump(idx) }
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AlbumArtImage(
                    albumId = item.albumId,
                    trackId = item.id,
                    trackUri = item.contentUri,
                    artworkUri = item.artworkUri,
                    filePath = item.filePath,
                    contentDescription = item.title,
                    cornerRadius = 11.dp,
                    modifier = Modifier.size(44.dp)
                )
                Spacer(modifier = Modifier.width(11.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.title,
                        color = if (isCurrent) colors.accent else colors.textPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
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
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .clickable { onRemove(idx) },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Remove",
                            tint = colors.textMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TactileTransportButton(
    icon: ImageVector,
    contentDescription: String,
    tint: Color,
    size: Dp,
    iconSize: Dp,
    activeDot: Boolean = false,
    onClick: () -> Unit
) {
    val colors = LocalTakamuraColors.current
    val view = LocalView.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.82f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "transportBtnScale"
    )
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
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
        if (activeDot) {
            Box(
                modifier = Modifier
                    .size(4.dp)
                    .clip(CircleShape)
                    .background(colors.accent)
            )
        }
    }
}

@Composable
private fun UtilityActionPill(
    icon: ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit
) {
    val colors = LocalTakamuraColors.current
    val view = LocalView.current
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable {
                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                onClick()
            }
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (active) colors.accent else colors.textSecondary,
            modifier = Modifier.size(17.dp)
        )
        Text(
            text = label,
            color = if (active) colors.accent else colors.textSecondary,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.labelMedium.tabular()
        )
    }
}

/**
 * Live Bezier Spline Graphic Equalizer & Sound Studio Bottom Sheet!
 */
@Composable
private fun SoundStudioBottomSheet(
    eq: EqualizerState,
    playbackSpeed: Float,
    pitchLocked: Boolean,
    onDismiss: () -> Unit,
    onToggleEnabled: (Boolean) -> Unit,
    onSelectPreset: (Int) -> Unit,
    onBandChange: (Int, Int) -> Unit,
    onBassBoostChange: (Int) -> Unit,
    onLoudnessChange: (Int) -> Unit,
    onSpeedChange: (Float) -> Unit,
    onTogglePitchLock: (Boolean) -> Unit
) {
    val colors = LocalTakamuraColors.current
    val view = LocalView.current

    TakamuraBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Sound Studio & DSP", style = MaterialTheme.typography.headlineMedium, color = colors.textPrimary)
                    Text("5-Band Spline EQ · Sub-Bass · Preamp · Speed", color = colors.textSecondary, fontSize = 12.sp)
                }
                TakamuraSwitch(checked = eq.enabled, onCheckedChange = onToggleEnabled)
            }

            // Preset Chips
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                itemsIndexed(eq.presetNames) { idx, name ->
                    val selected = eq.enabled && eq.presetIndex == idx
                    val shape = RoundedCornerShape(16.dp)
                    Box(
                        modifier = Modifier
                            .clip(shape)
                            .background(if (selected) colors.accent.copy(alpha = 0.24f) else colors.subtleSurface)
                            .border(
                                0.8.dp,
                                if (selected) colors.accent.copy(alpha = 0.6f) else colors.hairline,
                                shape
                            )
                            .clickable {
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                onSelectPreset(idx)
                            }
                            .padding(horizontal = 14.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = name,
                            color = colors.textPrimary,
                            fontSize = 12.sp,
                            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium
                        )
                    }
                }
            }

            // Live Bezier Spline Frequency Response Graph + Vertical Touch Faders
            if (eq.bands.isNotEmpty()) {
                PrismaticGlassSurface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(176.dp),
                    shape = RoundedCornerShape(24.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 12.dp, vertical = 12.dp)
                    ) {
                        // Glowing Bezier Spline Curve across the 5 bands
                        SplineEqCurveCanvas(
                            bands = eq.bands,
                            accent = colors.accent,
                            secondary = colors.accentSecondary,
                            modifier = Modifier
                                .fillMaxWidth()
                                .fillMaxHeight(0.76f)
                                .align(Alignment.TopCenter)
                        )

                        // Interactive Vertical Band Faders
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            eq.bands.forEach { band ->
                                VerticalEqFader(
                                    band = band,
                                    accent = colors.accent,
                                    onLevelChange = { onBandChange(band.index, it) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                )
                            }
                        }
                    }
                }
            }

            // Sub-Bass & Preamp Loudness Glass Bars
            GlassTouchBar(
                label = "Sub-Bass Punch",
                valueText = "${eq.bassBoostStrength / 10}%",
                fraction = (eq.bassBoostStrength / 1000f).coerceIn(0f, 1f),
                accent = colors.accent,
                onFractionChange = { onBassBoostChange((it * 1000f).toInt()) }
            )

            GlassTouchBar(
                label = "Preamp Gain",
                valueText = "+${"%.1f".format(eq.loudnessGainMb / 100f)} dB",
                fraction = (eq.loudnessGainMb / 1000f).coerceIn(0f, 1f),
                accent = colors.accentSecondary,
                onFractionChange = { onLoudnessChange((it * 1000f).toInt()) }
            )

            // Playback Speed + Vinyl Pitch-Shift Row
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (pitchLocked) "Tempo (Pitch-Locked)" else "Vinyl Tape Speed (Pitch-Shifted)",
                        color = colors.textPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = if (pitchLocked) "Switch to Vinyl Pitch" else "Switch to Time-Stretch",
                        color = colors.accent,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.clickable {
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            onTogglePitchLock(!pitchLocked)
                        }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(0.85f, 1.0f, 1.15f, 1.25f, 1.5f).forEach { sp ->
                        val sel = abs(playbackSpeed - sp) < 0.03f
                        val shape = RoundedCornerShape(14.dp)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(36.dp)
                                .clip(shape)
                                .background(if (sel) colors.accent.copy(alpha = 0.24f) else colors.subtleSurface)
                                .border(0.8.dp, if (sel) colors.accent.copy(alpha = 0.6f) else colors.hairline, shape)
                                .clickable {
                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    onSpeedChange(sp)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "${sp}x",
                                color = colors.textPrimary,
                                fontSize = 12.sp,
                                fontWeight = if (sel) FontWeight.ExtraBold else FontWeight.Medium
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
private fun SplineEqCurveCanvas(
    bands: List<EqualizerBandUi>,
    accent: Color,
    secondary: Color,
    modifier: Modifier = Modifier
) {
    val curvePath = remember { Path() }
    val fillPath = remember { Path() }

    Canvas(modifier = modifier) {
        if (bands.size < 2) return@Canvas
        val slotW = size.width / bands.size
        val pts = bands.mapIndexed { idx, b ->
            val x = slotW * idx + slotW / 2f
            val span = (b.maxMb - b.minMb).coerceAtLeast(1)
            val norm = ((b.levelMb - b.minMb).toFloat() / span.toFloat()).coerceIn(0f, 1f)
            val y = size.height * (1f - norm * 0.84f - 0.08f)
            Offset(x, y)
        }

        // Zero-dB center reference line
        drawLine(
            color = Color.White.copy(alpha = 0.08f),
            start = Offset(0f, size.height / 2f),
            end = Offset(size.width, size.height / 2f),
            strokeWidth = 1.dp.toPx()
        )

        curvePath.reset()
        fillPath.reset()
        curvePath.moveTo(pts.first().x, pts.first().y)
        fillPath.moveTo(pts.first().x, size.height)
        fillPath.lineTo(pts.first().x, pts.first().y)

        for (i in 0 until pts.lastIndex) {
            val p0 = pts[i]
            val p1 = pts[i + 1]
            val midX = (p0.x + p1.x) / 2f
            curvePath.cubicTo(midX, p0.y, midX, p1.y, p1.x, p1.y)
            fillPath.cubicTo(midX, p0.y, midX, p1.y, p1.x, p1.y)
        }
        fillPath.lineTo(pts.last().x, size.height)
        fillPath.close()

        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                listOf(accent.copy(alpha = 0.24f), Color.Transparent)
            )
        )
        drawPath(
            path = curvePath,
            brush = Brush.horizontalGradient(listOf(accent, secondary)),
            style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round)
        )
    }
}

@Composable
private fun VerticalEqFader(
    band: EqualizerBandUi,
    accent: Color,
    onLevelChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalTakamuraColors.current
    val view = LocalView.current
    val span = (band.maxMb - band.minMb).coerceAtLeast(1)
    val norm = ((band.levelMb - band.minMb).toFloat() / span.toFloat()).coerceIn(0f, 1f)

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "${if (band.levelMb > 0) "+" else ""}${band.levelMb / 100}",
            color = colors.accent,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.labelMedium.tabular()
        )

        Canvas(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .pointerInput(band.index, band.minMb, band.maxMb) {
                    detectTapGestures { offset ->
                        val frac = 1f - (offset.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        onLevelChange((band.minMb + frac * span).toInt())
                    }
                }
                .pointerInput(band.index, band.minMb, band.maxMb) {
                    detectVerticalDragGestures { change, _ ->
                        change.consume()
                        val frac = 1f - (change.position.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                        onLevelChange((band.minMb + frac * span).toInt())
                    }
                }
        ) {
            val cx = size.width / 2f
            val topPad = 8.dp.toPx()
            val botPad = size.height - 8.dp.toPx()
            val usableH = (botPad - topPad).coerceAtLeast(1f)
            val thumbY = botPad - norm * usableH

            drawLine(
                color = Color.White.copy(alpha = 0.12f),
                start = Offset(cx, topPad),
                end = Offset(cx, botPad),
                strokeWidth = 3.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawLine(
                color = accent,
                start = Offset(cx, thumbY),
                end = Offset(cx, botPad),
                strokeWidth = 3.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawCircle(
                color = accent.copy(alpha = 0.30f),
                radius = 10.dp.toPx(),
                center = Offset(cx, thumbY)
            )
            drawCircle(
                color = Color.White,
                radius = 5.5.dp.toPx(),
                center = Offset(cx, thumbY)
            )
        }

        Text(
            text = band.centerFreqLabel,
            color = colors.textSecondary,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun GlassTouchBar(
    label: String,
    valueText: String,
    fraction: Float,
    accent: Color,
    onFractionChange: (Float) -> Unit
) {
    val colors = LocalTakamuraColors.current
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, color = colors.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Text(valueText, color = accent, fontSize = 12.sp, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium.tabular())
        }
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(26.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(colors.subtleSurface)
                .pointerInput(Unit) {
                    detectTapGestures { offset ->
                        onFractionChange((offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f))
                    }
                }
                .pointerInput(Unit) {
                    detectHorizontalDragGestures { change, _ ->
                        change.consume()
                        onFractionChange((change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f))
                    }
                }
        ) {
            drawRect(
                brush = Brush.horizontalGradient(listOf(accent.copy(alpha = 0.45f), accent.copy(alpha = 0.85f))),
                size = androidx.compose.ui.geometry.Size(size.width * fraction.coerceIn(0f, 1f), size.height)
            )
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
    TakamuraBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Analog Fade Sleep Timer", style = MaterialTheme.typography.headlineMedium, color = colors.textPrimary)
            if (remainingMs > 0L) {
                Text("Gently fading out in ${formatDuration(remainingMs)}", color = colors.accent, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            } else if (afterCurrent) {
                Text("Pausing cleanly after current song finishes", color = colors.accent, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            } else {
                Text("Smooth 4-second analog volume fade before pausing", color = colors.textSecondary, fontSize = 12.5.sp)
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(15, 30, 45, 60).forEach { min ->
                    PrismaticGlassSurface(
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                            .clickable { onSelectMinutes(min) },
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text("${min}m", color = colors.textPrimary, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PrismaticGlassSurface(
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp)
                        .clickable(onClick = onSelectAfterTrack),
                    shape = RoundedCornerShape(16.dp),
                    tintColor = if (afterCurrent) colors.accent else null
                ) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("End of Track", color = colors.textPrimary, fontWeight = FontWeight.Bold)
                    }
                }
                PrismaticGlassSurface(
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp)
                        .clickable { onSelectMinutes(0) },
                    shape = RoundedCornerShape(16.dp),
                    tintColor = colors.rose
                ) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("Turn Off", color = colors.textPrimary, fontWeight = FontWeight.Bold)
                    }
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}
