package com.takamura.ui.screens.player

import android.view.HapticFeedbackConstants
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Loop
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material3.Icon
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
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.takamura.domain.model.EqualizerBandUi
import com.takamura.domain.model.EqualizerState
import com.takamura.domain.model.PlaybackMetaState
import com.takamura.domain.model.PlayerStageStyle
import com.takamura.domain.model.RepeatModeUi
import com.takamura.domain.model.ReverbPresetUi
import com.takamura.domain.model.Track
import com.takamura.domain.model.UserPrefs
import com.takamura.domain.model.formatDuration
import com.takamura.ui.TakamuraViewModel
import com.takamura.ui.components.AlbumArtImage
import com.takamura.ui.components.AmbientVuVisualizer
import com.takamura.ui.components.AnimatedSpectrumBars
import com.takamura.ui.components.AtmosphericArtworkBackdrop
import com.takamura.ui.components.AudioInspectorSheet
import com.takamura.ui.components.ElasticWaveScrubber
import com.takamura.ui.components.ExpressiveCloverShape
import com.takamura.ui.components.HeartBurstButton
import com.takamura.ui.components.PolygonMorphPlayButton
import com.takamura.ui.components.StudioRotaryKnob
import com.takamura.ui.components.TactileSurface
import com.takamura.ui.components.TakamuraBottomSheet
import com.takamura.ui.components.TakamuraSwitch
import com.takamura.ui.components.VinylTurntablePlatter
import com.takamura.ui.components.bouncingClickable
import com.takamura.ui.theme.LocalTakamuraColors
import com.takamura.ui.theme.TakamuraDisplayFont
import com.takamura.ui.theme.TakamuraMonoFont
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
    var stageStyle by remember(prefs.defaultStageStyle) { mutableStateOf(prefs.defaultStageStyle) }
    var showEqSheet by remember { mutableStateOf(false) }
    var showSleepSheet by remember { mutableStateOf(false) }
    var showSpeedSheet by remember { mutableStateOf(false) }
    var showInspector by remember { mutableStateOf(false) }
    var lastDragVel by remember { mutableFloatStateOf(0f) }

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
        // Real Pre-Blurred Album Artwork Atmosphere (Apple Music / Kissa Soul!)
        AtmosphericArtworkBackdrop(
            track = track,
            enabled = prefs.fluidShaderEnabled,
            intensity = 1.0f,
            animateMotion = playback.isPlaying && isFullyOpen,
            darkScrimStrength = if (activeMode == 0) 0.50f else 0.66f
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 22.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Drag Handle + Minimal Editorial Navigation Header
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
                        .width(38.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(Color(0xFFF6F1E7).copy(alpha = 0.28f))
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    TactileSurface(
                        modifier = Modifier
                            .size(40.dp)
                            .bouncingClickable(onClick = onCollapse),
                        shape = CircleShape,
                        elevated = true
                    ) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.KeyboardArrowDown,
                                contentDescription = "Collapse",
                                tint = colors.textPrimary,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }

                    // Stage / Lyrics / Queue Capsule
                    TactileSurface(
                        modifier = Modifier.height(36.dp),
                        shape = RoundedCornerShape(18.dp),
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
                                        .clip(RoundedCornerShape(15.dp))
                                        .background(if (selected) colors.accent else Color.Transparent)
                                        .clickable {
                                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                            activeMode = idx
                                        }
                                        .padding(horizontal = 13.dp, vertical = 5.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = label,
                                        color = if (selected) colors.onAccent else colors.textSecondary,
                                        fontSize = 11.8.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    // Live 3-Stage Style Switcher (Editorial / Turntable / Sculpted)
                    val styleIcon = when (stageStyle) {
                        PlayerStageStyle.EDITORIAL -> Icons.Rounded.Album
                        PlayerStageStyle.VINYL -> Icons.Rounded.AutoAwesome
                        PlayerStageStyle.EXPRESSIVE -> Icons.Rounded.Style
                    }
                    TactileSurface(
                        modifier = Modifier
                            .size(40.dp)
                            .bouncingClickable {
                                val all = PlayerStageStyle.entries
                                stageStyle = all[(all.indexOf(stageStyle) + 1) % all.size]
                            },
                        shape = CircleShape,
                        elevated = true,
                        tintColor = if (stageStyle != PlayerStageStyle.EDITORIAL) colors.accent else null
                    ) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = styleIcon,
                                contentDescription = "Switch visual stage",
                                tint = if (stageStyle != PlayerStageStyle.EDITORIAL) colors.accent else colors.textPrimary,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }
            }

            // Center Dynamic Stage: Artwork / Lyrics / Queue
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                AnimatedContent(
                    targetState = activeMode,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "nowPlayingCenterMode"
                ) { mode ->
                    when (mode) {
                        0 -> {
                            AnimatedContent(
                                targetState = stageStyle,
                                transitionSpec = {
                                    (fadeIn() + scaleIn(initialScale = 0.94f)) togetherWith
                                        (fadeOut() + scaleOut(targetScale = 0.94f))
                                },
                                label = "stageStyleMorph"
                            ) { style ->
                                when (style) {
                                    PlayerStageStyle.EDITORIAL -> EditorialArtworkPagerStage(
                                        playback = playback,
                                        onJumpToIndex = { viewModel.jumpToQueueIndex(it) }
                                    )
                                    PlayerStageStyle.VINYL -> Box(
                                        modifier = Modifier
                                            .fillMaxWidth(0.90f)
                                            .aspectRatio(1f),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        VinylTurntablePlatter(
                                            albumId = track.albumId,
                                            trackId = track.id,
                                            trackUri = track.contentUri,
                                            artworkUri = track.artworkUri,
                                            filePath = track.filePath,
                                            contentDescription = track.title,
                                            isPlaying = playback.isPlaying,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                    PlayerStageStyle.EXPRESSIVE -> SculptedExpressiveStage(
                                        track = track,
                                        isPlaying = playback.isPlaying
                                    )
                                }
                            }
                        }

                        1 -> SyncedLyricsStage(
                            playback = playback,
                            viewModel = viewModel
                        )

                        else -> InteractiveQueueStage(
                            playback = playback,
                            onJump = { viewModel.jumpToQueueIndex(it) },
                            onRemove = { viewModel.removeFromQueue(it) },
                            onMove = { from, to -> viewModel.moveQueueItem(from, to) },
                            onClearUpcoming = { viewModel.clearUpcomingQueue() }
                        )
                    }
                }
            }

            // Bottom Control Sanctuary: Editorial Track Info, Wave Scrubber, Transport Deck, Studio Pills
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Editorial Track Title Lockup + Heart Burst
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = track.title,
                            fontFamily = TakamuraDisplayFont,
                            fontSize = 31.sp,
                            lineHeight = 34.sp,
                            color = colors.textPrimary,
                            maxLines = 1,
                            modifier = Modifier.basicMarquee()
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = track.artist,
                                color = colors.textSecondary,
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            // Clickable Hi-Res Telemetry Badge -> Opens Audio Inspector!
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(
                                        if (track.isLossless) colors.emerald.copy(alpha = 0.16f)
                                        else colors.subtleSurface
                                    )
                                    .border(
                                        0.6.dp,
                                        if (track.isLossless) colors.emerald.copy(alpha = 0.40f)
                                        else colors.hairline,
                                        RoundedCornerShape(6.dp)
                                    )
                                    .bouncingClickable(scaleDown = 0.92f) { showInspector = true }
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = track.codecLabel,
                                    color = if (track.isLossless) colors.emerald else colors.accent,
                                    fontFamily = TakamuraMonoFont,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.width(6.dp))

                    HeartBurstButton(
                        isFavorite = track.isFavorite,
                        onClick = { viewModel.toggleFavorite(track) },
                        iconSize = 25.dp
                    )
                }

                // Isolated Progress Leaf (75ms updates only recompose this block!)
                IsolatedScrubberBlock(
                    viewModel = viewModel,
                    isPlaying = playback.isPlaying,
                    wavyEnabled = prefs.wavySeekbarEnabled,
                    loopPointAMs = playback.loopPointAMs,
                    loopPointBMs = playback.loopPointBMs
                )

                // Tactile Transport Deck
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    TransportIconBtn(
                        icon = Icons.Rounded.Shuffle,
                        contentDescription = "Shuffle",
                        active = playback.shuffleEnabled,
                        size = 42.dp,
                        iconSize = 21.dp,
                        onClick = { viewModel.toggleShuffle() }
                    )

                    TransportIconBtn(
                        icon = Icons.Rounded.SkipPrevious,
                        contentDescription = "Previous",
                        active = false,
                        size = 52.dp,
                        iconSize = 33.dp,
                        tintOverride = colors.textPrimary,
                        onClick = { viewModel.skipPrevious() }
                    )

                    PolygonMorphPlayButton(
                        isPlaying = playback.isPlaying,
                        onClick = { viewModel.togglePlayPause() },
                        size = 78.dp
                    )

                    TransportIconBtn(
                        icon = Icons.Rounded.SkipNext,
                        contentDescription = "Next",
                        active = false,
                        size = 52.dp,
                        iconSize = 33.dp,
                        tintOverride = colors.textPrimary,
                        onClick = { viewModel.skipNext() }
                    )

                    val repeatIcon = if (playback.repeatMode == RepeatModeUi.ONE) {
                        Icons.Rounded.RepeatOne
                    } else {
                        Icons.Rounded.Repeat
                    }
                    TransportIconBtn(
                        icon = repeatIcon,
                        contentDescription = "Repeat",
                        active = playback.repeatMode != RepeatModeUi.OFF,
                        size = 42.dp,
                        iconSize = 21.dp,
                        onClick = { viewModel.cycleRepeatMode() }
                    )
                }

                // Studio Utility Bar: EQ + Reverb, A-B Loop, Speed, Sleep Timer
                val loopLabel = when {
                    playback.loopPointAMs != null && playback.loopPointBMs != null -> "A↔B"
                    playback.loopPointAMs != null -> "Set B"
                    else -> "Loop"
                }
                val sleepActive = playback.sleepTimerRemainingMs > 0L || playback.sleepAfterCurrentTrack
                val sleepLabel = when {
                    playback.sleepAfterCurrentTrack -> "Track"
                    playback.sleepTimerRemainingMs > 0L -> "${((playback.sleepTimerRemainingMs + 59_999L) / 60_000L)}m"
                    else -> "Sleep"
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp, bottom = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StudioActionPill(
                        icon = Icons.Rounded.Equalizer,
                        label = if (equalizer.enabled) "Studio" else "EQ",
                        active = equalizer.enabled,
                        onClick = { showEqSheet = true },
                        modifier = Modifier.weight(1f)
                    )
                    StudioActionPill(
                        icon = Icons.Rounded.Loop,
                        label = loopLabel,
                        active = playback.loopPointAMs != null,
                        activeTint = colors.emerald,
                        onClick = { viewModel.toggleABLoop() },
                        modifier = Modifier.weight(1f)
                    )
                    StudioActionPill(
                        icon = Icons.Rounded.Speed,
                        label = if (abs(playback.playbackSpeed - 1f) < 0.01f) "1.0×" else "${"%.2f".format(playback.playbackSpeed)}×",
                        active = abs(playback.playbackSpeed - 1f) >= 0.01f,
                        onClick = { showSpeedSheet = true },
                        modifier = Modifier.weight(1f)
                    )
                    StudioActionPill(
                        icon = Icons.Rounded.Bedtime,
                        label = sleepLabel,
                        active = sleepActive,
                        onClick = { showSleepSheet = true },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }

    if (showEqSheet) {
        SoundStudioBottomSheet(
            equalizer = equalizer,
            viewModel = viewModel,
            onDismiss = { showEqSheet = false }
        )
    }

    if (showSpeedSheet) {
        PlaybackSpeedBottomSheet(
            currentSpeed = playback.playbackSpeed,
            pitchLocked = playback.pitchLocked,
            onSelectSpeed = { viewModel.setPlaybackSpeed(it) },
            onTogglePitchLock = { viewModel.setPitchLockedSpeed(it) },
            onDismiss = { showSpeedSheet = false }
        )
    }

    if (showSleepSheet) {
        SleepTimerBottomSheet(
            remainingMs = playback.sleepTimerRemainingMs,
            afterCurrent = playback.sleepAfterCurrentTrack,
            onSelectMinutes = { viewModel.setSleepTimerMinutes(it) },
            onAfterCurrent = { viewModel.setSleepAfterCurrentTrack() },
            onDismiss = { showSleepSheet = false }
        )
    }

    if (showInspector) {
        AudioInspectorSheet(
            track = track,
            onDismiss = { showInspector = false }
        )
    }
}

@Composable
private fun EditorialArtworkPagerStage(
    playback: PlaybackMetaState,
    onJumpToIndex: (Int) -> Unit
) {
    val colors = LocalTakamuraColors.current
    val queue = playback.queue
    val currentTrack = playback.currentTrack ?: return

    if (queue.size <= 1) {
        Box(
            modifier = Modifier
                .fillMaxWidth(0.88f)
                .aspectRatio(1f),
            contentAlignment = Alignment.Center
        ) {
            AlbumArtImage(
                albumId = currentTrack.albumId,
                trackId = currentTrack.id,
                trackUri = currentTrack.contentUri,
                artworkUri = currentTrack.artworkUri,
                filePath = currentTrack.filePath,
                contentDescription = currentTrack.title,
                heroQuality = true,
                cornerRadius = 28.dp,
                modifier = Modifier
                    .fillMaxSize()
                    .border(0.8.dp, colors.specularTop, RoundedCornerShape(28.dp))
            )
        }
        return
    }

    val safeIndex = playback.currentIndex.coerceIn(0, queue.lastIndex)
    val pagerState = rememberPagerState(initialPage = safeIndex, pageCount = { queue.size })

    LaunchedEffect(safeIndex) {
        if (pagerState.currentPage != safeIndex && !pagerState.isScrollInProgress) {
            pagerState.animateScrollToPage(safeIndex)
        }
    }

    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.settledPage }
            .distinctUntilChanged()
            .collect { settled ->
                if (settled != playback.currentIndex && settled in queue.indices) {
                    onJumpToIndex(settled)
                }
            }
    }

    HorizontalPager(
        state = pagerState,
        contentPadding = PaddingValues(horizontal = 16.dp),
        pageSpacing = 14.dp,
        modifier = Modifier.fillMaxWidth()
    ) { page ->
        val item = queue[page]
        val pageOffset = ((pagerState.currentPage - page) + pagerState.currentPageOffsetFraction).coerceIn(-1f, 1f)
        val absOffset = abs(pageOffset)

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .graphicsLayer {
                    val s = 1f - absOffset * 0.10f
                    scaleX = s
                    scaleY = s
                    alpha = 1f - absOffset * 0.42f
                    rotationY = pageOffset * -9f
                    cameraDistance = 14f * density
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
                cornerRadius = 28.dp,
                modifier = Modifier
                    .fillMaxSize()
                    .border(0.85.dp, colors.specularTop, RoundedCornerShape(28.dp))
            )
        }
    }
}

@Composable
private fun SculptedExpressiveStage(
    track: Track,
    isPlaying: Boolean
) {
    val colors = LocalTakamuraColors.current
    val cloverShape = remember { ExpressiveCloverShape(numVertices = 10, innerRadius = 0.88f) }
    val scale by animateFloatAsState(
        targetValue = if (isPlaying) 1.0f else 0.93f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
        label = "sculptedPulse"
    )

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(0.76f)
                .aspectRatio(1f)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                },
            contentAlignment = Alignment.Center
        ) {
            AlbumArtImage(
                albumId = track.albumId,
                trackId = track.id,
                trackUri = track.contentUri,
                artworkUri = track.artworkUri,
                filePath = track.filePath,
                contentDescription = track.title,
                heroQuality = true,
                shape = cloverShape,
                modifier = Modifier
                    .fillMaxSize()
                    .border(1.2.dp, colors.accent.copy(alpha = 0.45f), cloverShape)
            )
        }

        AmbientVuVisualizer(
            isPlaying = isPlaying,
            modifier = Modifier.padding(horizontal = 24.dp)
        )
    }
}

@Composable
private fun IsolatedScrubberBlock(
    viewModel: TakamuraViewModel,
    isPlaying: Boolean,
    wavyEnabled: Boolean,
    loopPointAMs: Long?,
    loopPointBMs: Long?
) {
    val colors = LocalTakamuraColors.current
    val progress by viewModel.progressState.collectAsStateWithLifecycle()

    Column(modifier = Modifier.fillMaxWidth()) {
        ElasticWaveScrubber(
            positionMs = progress.positionMs,
            durationMs = progress.durationMs,
            isPlaying = isPlaying,
            wavyEnabled = wavyEnabled,
            loopPointAMs = loopPointAMs,
            loopPointBMs = loopPointBMs,
            onSeekFraction = { viewModel.seekToFraction(it) }
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = formatDuration(progress.positionMs),
                color = colors.textSecondary,
                fontFamily = TakamuraMonoFont,
                fontSize = 11.5.sp
            )
            if (loopPointAMs != null) {
                val loopInfo = if (loopPointBMs != null) {
                    "LOOP ${formatDuration(loopPointAMs)} → ${formatDuration(loopPointBMs)}"
                } else {
                    "POINT A · ${formatDuration(loopPointAMs)}"
                }
                Text(
                    text = loopInfo,
                    color = colors.emerald,
                    fontFamily = TakamuraMonoFont,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Text(
                text = formatDuration(progress.durationMs),
                color = colors.textSecondary,
                fontFamily = TakamuraMonoFont,
                fontSize = 11.5.sp
            )
        }
    }
}

@Composable
private fun SyncedLyricsStage(
    playback: PlaybackMetaState,
    viewModel: TakamuraViewModel
) {
    val colors = LocalTakamuraColors.current
    val progress by viewModel.progressState.collectAsStateWithLifecycle()
    val lyrics = playback.lyrics
    val listState = rememberLazyListState()

    if (lyrics.isEmpty()) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(Icons.Rounded.Lyrics, null, tint = colors.accent.copy(alpha = 0.7f), modifier = Modifier.size(38.dp))
            Spacer(Modifier.height(12.dp))
            Text(
                text = "No Lyrics Attached",
                fontFamily = TakamuraDisplayFont,
                fontStyle = FontStyle.Italic,
                fontSize = 28.sp,
                color = colors.textPrimary
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Place a matching .lrc file next to your track\nfor synced studio karaoke lyrics.",
                color = colors.textSecondary,
                fontSize = 13.sp,
                textAlign = TextAlign.Center
            )
        }
        return
    }

    val activeIdx = remember(progress.positionMs, lyrics, playback.isSyncedLyrics) {
        if (!playback.isSyncedLyrics) -1
        else lyrics.indexOfLast { it.timeMs <= progress.positionMs + 250L }
    }

    LaunchedEffect(activeIdx) {
        if (activeIdx >= 0) {
            listState.animateScrollToItem((activeIdx - 2).coerceAtLeast(0))
        }
    }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(vertical = 48.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        itemsIndexed(lyrics, key = { idx, line -> "${idx}_${line.timeMs}" }) { idx, line ->
            val isActive = idx == activeIdx
            val scale by animateFloatAsState(
                targetValue = if (isActive) 1.05f else 0.96f,
                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
                label = "lyricScale_$idx"
            )
            val textColor by animateColorAsState(
                targetValue = if (isActive || !playback.isSyncedLyrics) colors.textPrimary else colors.textPrimary.copy(alpha = 0.34f),
                animationSpec = spring(stiffness = Spring.StiffnessLow),
                label = "lyricColor_$idx"
            )
            Text(
                text = line.text,
                fontFamily = if (isActive) TakamuraDisplayFont else androidx.compose.ui.text.font.FontFamily.SansSerif,
                fontSize = if (isActive) 29.sp else 21.sp,
                lineHeight = if (isActive) 34.sp else 28.sp,
                fontWeight = if (isActive) FontWeight.Normal else FontWeight.Bold,
                color = textColor,
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                    }
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(enabled = playback.isSyncedLyrics && line.timeMs >= 0L) {
                        viewModel.seekToMs(line.timeMs)
                    }
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
    }
}

@Composable
private fun InteractiveQueueStage(
    playback: PlaybackMetaState,
    onJump: (Int) -> Unit,
    onRemove: (Int) -> Unit,
    onMove: (Int, Int) -> Unit,
    onClearUpcoming: () -> Unit
) {
    val colors = LocalTakamuraColors.current
    val queue = playback.queue

    if (queue.isEmpty()) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(Icons.Rounded.QueueMusic, null, tint = colors.accent, modifier = Modifier.size(38.dp))
            Spacer(Modifier.height(10.dp))
            Text("Queue is Empty", fontFamily = TakamuraDisplayFont, fontSize = 26.sp, color = colors.textPrimary)
        }
        return
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "UP NEXT · ${queue.size} TRACKS",
                color = colors.accent,
                fontFamily = TakamuraMonoFont,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.2.sp
            )
            if (playback.currentIndex in 0 until queue.lastIndex) {
                Text(
                    text = "Clear Up Next",
                    color = colors.textSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable(onClick = onClearUpcoming)
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            itemsIndexed(queue, key = { idx, t -> "q_${idx}_${t.id}" }) { idx, item ->
                val isCurrent = idx == playback.currentIndex
                TactileSurface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onJump(idx) },
                    shape = RoundedCornerShape(16.dp),
                    elevated = isCurrent,
                    tintColor = if (isCurrent) colors.accent else null
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(modifier = Modifier.size(42.dp), contentAlignment = Alignment.Center) {
                            AlbumArtImage(
                                albumId = item.albumId,
                                trackId = item.id,
                                trackUri = item.contentUri,
                                artworkUri = item.artworkUri,
                                filePath = item.filePath,
                                contentDescription = item.title,
                                cornerRadius = 11.dp,
                                modifier = Modifier.fillMaxSize()
                            )
                            if (isCurrent) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(RoundedCornerShape(11.dp))
                                        .background(Color.Black.copy(alpha = 0.55f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    AnimatedSpectrumBars(isPlaying = playback.isPlaying, color = colors.accent)
                                }
                            }
                        }

                        Spacer(Modifier.width(10.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.title,
                                color = if (isCurrent) colors.accent else colors.textPrimary,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = item.artist,
                                color = colors.textSecondary,
                                fontSize = 11.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        if (!isCurrent) {
                            if (idx > 0) {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .clickable { onMove(idx, idx - 1) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.ArrowUpward, "Move up", tint = colors.textMuted, modifier = Modifier.size(16.dp))
                                }
                            }
                            if (idx < queue.lastIndex) {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .clickable { onMove(idx, idx + 1) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.ArrowDownward, "Move down", tint = colors.textMuted, modifier = Modifier.size(16.dp))
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .clickable { onRemove(idx) },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Close, "Remove", tint = colors.textMuted, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TransportIconBtn(
    icon: ImageVector,
    contentDescription: String,
    active: Boolean,
    size: androidx.compose.ui.unit.Dp,
    iconSize: androidx.compose.ui.unit.Dp,
    tintOverride: Color? = null,
    onClick: () -> Unit
) {
    val colors = LocalTakamuraColors.current
    val tint = tintOverride ?: if (active) colors.accent else colors.textSecondary
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .bouncingClickable(scaleDown = 0.86f, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(imageVector = icon, contentDescription = contentDescription, tint = tint, modifier = Modifier.size(iconSize))
    }
}

@Composable
private fun StudioActionPill(
    icon: ImageVector,
    label: String,
    active: Boolean,
    activeTint: Color = LocalTakamuraColors.current.accent,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalTakamuraColors.current
    Box(
        modifier = modifier
            .height(38.dp)
            .clip(RoundedCornerShape(19.dp))
            .background(if (active) activeTint.copy(alpha = 0.18f) else colors.surface.copy(alpha = 0.72f))
            .border(
                width = 0.7.dp,
                color = if (active) activeTint.copy(alpha = 0.45f) else colors.hairline,
                shape = RoundedCornerShape(19.dp)
            )
            .bouncingClickable(scaleDown = 0.92f, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (active) activeTint else colors.textSecondary,
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = label,
                color = if (active) activeTint else colors.textSecondary,
                fontFamily = TakamuraMonoFont,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun SoundStudioBottomSheet(
    equalizer: EqualizerState,
    viewModel: TakamuraViewModel,
    onDismiss: () -> Unit
) {
    val colors = LocalTakamuraColors.current
    TakamuraBottomSheet(onDismiss = onDismiss) {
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
                    Text(
                        text = "SOUND STUDIO DSP",
                        color = colors.accent,
                        fontFamily = TakamuraMonoFont,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.4.sp
                    )
                    Text(
                        text = "Equalizer & Acoustics",
                        fontFamily = TakamuraDisplayFont,
                        fontStyle = FontStyle.Italic,
                        fontSize = 30.sp,
                        color = colors.textPrimary
                    )
                }
                TakamuraSwitch(
                    checked = equalizer.enabled,
                    onCheckedChange = { viewModel.setEqEnabled(it) }
                )
            }

            // 10 Studio Presets Strip
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                itemsIndexed(equalizer.presetNames) { idx, name ->
                    val selected = equalizer.enabled && equalizer.presetIndex == idx
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(if (selected) colors.accent else colors.subtleSurface)
                            .border(0.65.dp, if (selected) colors.accent else colors.hairline, RoundedCornerShape(50))
                            .bouncingClickable(scaleDown = 0.94f) { viewModel.applyEqPreset(idx) }
                            .padding(horizontal = 13.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = name,
                            color = if (selected) colors.onAccent else colors.textSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Smooth Bezier Interactive 5-Band EQ Curve
            if (equalizer.bands.isNotEmpty()) {
                InteractiveEqCurve(
                    bands = equalizer.bands,
                    enabled = equalizer.enabled,
                    onBandLevelChange = { idx, mb -> viewModel.setEqBandLevel(idx, mb) }
                )
            }

            // Rotary Bass Boost & Loudness Knobs
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                StudioRotaryKnob(
                    label = "BASS",
                    valueText = "${(equalizer.bassBoostStrength / 10)}%",
                    fraction = equalizer.bassBoostStrength / 1000f,
                    accentColor = colors.accent,
                    onFractionChange = { viewModel.setBassBoost((it * 1000f).toInt()) }
                )
                StudioRotaryKnob(
                    label = "GAIN",
                    valueText = "+${"%.1f".format(equalizer.loudnessGainMb / 100f)}dB",
                    fraction = equalizer.loudnessGainMb / 1000f,
                    accentColor = colors.accentSecondary,
                    onFractionChange = { viewModel.setLoudnessGain((it * 1000f).toInt()) }
                )
            }

            // Hardware Acoustic Space (PresetReverb)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "ACOUSTIC SPACE (REVERB)",
                    color = colors.textSecondary,
                    fontFamily = TakamuraMonoFont,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    itemsIndexed(ReverbPresetUi.entries) { _, preset ->
                        val selected = equalizer.enabled && equalizer.reverbPreset == preset
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (selected) colors.accentSecondary.copy(alpha = 0.20f) else colors.subtleSurface)
                                .border(
                                    0.7.dp,
                                    if (selected) colors.accentSecondary else colors.hairline,
                                    RoundedCornerShape(14.dp)
                                )
                                .bouncingClickable(scaleDown = 0.94f) { viewModel.setReverbPreset(preset) }
                                .padding(horizontal = 13.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = preset.label,
                                color = if (selected) colors.accentSecondary else colors.textSecondary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun InteractiveEqCurve(
    bands: List<EqualizerBandUi>,
    enabled: Boolean,
    onBandLevelChange: (Int, Int) -> Unit
) {
    val colors = LocalTakamuraColors.current
    val view = LocalView.current

    TactileSurface(
        modifier = Modifier
            .fillMaxWidth()
            .height(172.dp),
        shape = RoundedCornerShape(22.dp),
        elevated = false
    ) {
        Column(modifier = Modifier.fillMaxSize().padding(14.dp)) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .pointerInput(bands) {
                        detectTapGestures { offset ->
                            val idx = ((offset.x / size.width.coerceAtLeast(1)) * bands.size)
                                .toInt()
                                .coerceIn(0, bands.lastIndex)
                            val band = bands[idx]
                            val frac = 1f - (offset.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                            val mb = (band.minMb + frac * (band.maxMb - band.minMb)).toInt()
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            onBandLevelChange(band.index, mb)
                        }
                    }
                    .pointerInput(bands) {
                        detectHorizontalDragGestures { change, _ ->
                            change.consume()
                            val idx = ((change.position.x / size.width.coerceAtLeast(1)) * bands.size)
                                .toInt()
                                .coerceIn(0, bands.lastIndex)
                            val band = bands[idx]
                            val frac = 1f - (change.position.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                            val mb = (band.minMb + frac * (band.maxMb - band.minMb)).toInt()
                            onBandLevelChange(band.index, mb)
                        }
                    }
            ) {
                val midY = size.height / 2f
                drawLine(
                    color = Color(0xFFF6F1E7).copy(alpha = 0.12f),
                    start = Offset(0f, midY),
                    end = Offset(size.width, midY),
                    strokeWidth = 1.dp.toPx()
                )

                val points = bands.mapIndexed { idx, b ->
                    val x = size.width * ((idx + 0.5f) / bands.size.toFloat())
                    val norm = ((b.levelMb - b.minMb).toFloat() / (b.maxMb - b.minMb).coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
                    val y = size.height * (1f - norm)
                    Offset(x, y)
                }

                if (points.size >= 2) {
                    val path = Path().apply {
                        moveTo(points.first().x, points.first().y)
                        for (i in 0 until points.lastIndex) {
                            val p0 = points[i]
                            val p1 = points[i + 1]
                            val cx = (p0.x + p1.x) / 2f
                            cubicTo(cx, p0.y, cx, p1.y, p1.x, p1.y)
                        }
                    }
                    val lineBrush = if (enabled) {
                        Brush.horizontalGradient(listOf(colors.accent, colors.accentSecondary))
                    } else {
                        Brush.horizontalGradient(listOf(colors.textMuted, colors.textMuted))
                    }
                    drawPath(path = path, brush = lineBrush, style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round))
                }

                points.forEach { pt ->
                    drawCircle(
                        color = if (enabled) colors.accent else colors.textMuted,
                        radius = 6.dp.toPx(),
                        center = pt
                    )
                    drawCircle(
                        color = colors.background,
                        radius = 2.6.dp.toPx(),
                        center = pt
                    )
                }
            }

            Spacer(Modifier.height(6.dp))

            Row(modifier = Modifier.fillMaxWidth()) {
                bands.forEach { b ->
                    Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = b.centerFreqLabel,
                            color = colors.textMuted,
                            fontFamily = TakamuraMonoFont,
                            fontSize = 9.5.sp
                        )
                        val db = b.levelMb / 100f
                        Text(
                            text = if (db >= 0f) "+${"%.0f".format(db)}" else "${"%.0f".format(db)}",
                            color = if (enabled) colors.accent else colors.textMuted,
                            fontFamily = TakamuraMonoFont,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PlaybackSpeedBottomSheet(
    currentSpeed: Float,
    pitchLocked: Boolean,
    onSelectSpeed: (Float) -> Unit,
    onTogglePitchLock: (Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalTakamuraColors.current
    val speeds = listOf(0.75f, 0.85f, 1.0f, 1.15f, 1.25f, 1.5f, 2.0f)

    TakamuraBottomSheet(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 22.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Tempo & Pitch",
                fontFamily = TakamuraDisplayFont,
                fontStyle = FontStyle.Italic,
                fontSize = 30.sp,
                color = colors.textPrimary
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                itemsIndexed(speeds) { _, sp ->
                    val selected = abs(currentSpeed - sp) < 0.02f
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (selected) colors.accent else colors.subtleSurface)
                            .border(0.7.dp, if (selected) colors.accent else colors.hairline, RoundedCornerShape(16.dp))
                            .bouncingClickable(scaleDown = 0.94f) { onSelectSpeed(sp) }
                            .padding(horizontal = 15.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = "${"%.2f".format(sp)}×",
                            color = if (selected) colors.onAccent else colors.textPrimary,
                            fontFamily = TakamuraMonoFont,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Lock Vocal Pitch", color = colors.textPrimary, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold)
                    Text("Turn off for slowed+reverb / vinyl pitch shift feel", color = colors.textSecondary, fontSize = 12.sp)
                }
                TakamuraSwitch(checked = pitchLocked, onCheckedChange = onTogglePitchLock)
            }
            Spacer(Modifier.height(10.dp))
        }
    }
}

@Composable
private fun SleepTimerBottomSheet(
    remainingMs: Long,
    afterCurrent: Boolean,
    onSelectMinutes: (Int) -> Unit,
    onAfterCurrent: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalTakamuraColors.current
    TakamuraBottomSheet(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 22.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Sleep Timer",
                fontFamily = TakamuraDisplayFont,
                fontStyle = FontStyle.Italic,
                fontSize = 30.sp,
                color = colors.textPrimary
            )
            Text(
                text = when {
                    afterCurrent -> "Will fade & pause right after this track."
                    remainingMs > 0L -> "Gentle analog fade-out in ${formatDuration(remainingMs)}."
                    else -> "Automatically fades volume gently before pausing."
                },
                color = colors.textSecondary,
                fontSize = 13.sp
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(15, 30, 45, 60).forEach { min ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .background(colors.subtleSurface)
                            .border(0.7.dp, colors.hairline, RoundedCornerShape(16.dp))
                            .bouncingClickable(scaleDown = 0.94f) {
                                onSelectMinutes(min)
                                onDismiss()
                            }
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("${min}m", color = colors.textPrimary, fontFamily = TakamuraMonoFont, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(colors.accent.copy(alpha = 0.16f))
                        .border(0.7.dp, colors.accent.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
                        .bouncingClickable {
                            onAfterCurrent()
                            onDismiss()
                        }
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("End of Track", color = colors.accent, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                }

                if (remainingMs > 0L || afterCurrent) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .background(colors.rose.copy(alpha = 0.16f))
                            .border(0.7.dp, colors.rose.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
                            .bouncingClickable {
                                onSelectMinutes(0)
                                onDismiss()
                            }
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Turn Off", color = colors.rose, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
        }
    }
}
