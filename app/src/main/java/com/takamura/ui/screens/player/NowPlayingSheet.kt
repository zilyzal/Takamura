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
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Loop
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.ViewCarousel
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.takamura.domain.model.EqualizerBandUi
import com.takamura.domain.model.EqualizerState
import com.takamura.domain.model.PlaybackMetaState
import com.takamura.domain.model.PlayerStageStyle
import com.takamura.domain.model.RepeatModeUi
import com.takamura.domain.model.ReverbPresetUi
import com.takamura.domain.model.ScrubberStyle
import com.takamura.domain.model.Track
import com.takamura.domain.model.UserPrefs
import com.takamura.domain.model.formatDuration
import com.takamura.ui.TakamuraViewModel
import com.takamura.ui.components.AlbumArtImage
import com.takamura.ui.components.AnimatedSpectrumBars
import com.takamura.ui.components.AudioInspectorSheet
import com.takamura.ui.components.HairlineDivider
import com.takamura.ui.components.HeartBurstButton
import com.takamura.ui.components.PrecisionWaveScrubber
import com.takamura.ui.components.StudioRotaryKnob
import com.takamura.ui.components.SumiCard
import com.takamura.ui.components.TakamuraBottomSheet
import com.takamura.ui.components.TakamuraSwitch
import com.takamura.ui.components.bouncingClickable
import com.takamura.ui.motion.AcousticPulsePlayButton
import com.takamura.ui.motion.DoubleTapHeartBurstOverlay
import com.takamura.ui.motion.InteractiveScratchVinyl
import com.takamura.ui.motion.LiveMirroredVisualizer
import com.takamura.ui.motion.MirageSilkBackdrop
import com.takamura.ui.motion.MirageSmokeAura
import com.takamura.ui.motion.MiyabiFlowRibbonStage
import com.takamura.ui.motion.RollingDigitText
import com.takamura.ui.motion.StudioWaveformScrubber
import com.takamura.ui.motion.prismalSpecularRim
import com.takamura.ui.motion.prismalTouchRipple
import com.takamura.ui.theme.LocalReducedMotion
import com.takamura.ui.theme.LocalTakamuraColors
import com.takamura.ui.theme.TakamuraMonoFont
import com.takamura.ui.theme.TakamuraTouch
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
    onOpenArtist: ((String) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val colors = LocalTakamuraColors.current
    val view = LocalView.current
    val track = playback.currentTrack ?: return

    var activeMode by remember { mutableIntStateOf(0) } // 0 = Art, 1 = Lyrics, 2 = Queue
    var stageStyle by remember(prefs.defaultStageStyle) { mutableStateOf(prefs.defaultStageStyle) }
    var showEqSheet by remember { mutableStateOf(false) }
    var showSleepSheet by remember { mutableStateOf(false) }
    var showSpeedSheet by remember { mutableStateOf(false) }
    var showInspector by remember { mutableStateOf(false) }
    var lastDragVel by remember { mutableFloatStateOf(0f) }

    PredictiveBackHandler(enabled = isFullyOpen) { progress ->
        try {
            progress.collect { event ->
                if (activeMode == 0) onPredictiveBackProgress(event.progress)
            }
            onPredictiveBackProgress(0f)
            if (activeMode != 0) activeMode = 0 else onCollapse()
        } catch (_: CancellationException) {
            onPredictiveBackProgress(0f)
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isLandscape = maxWidth > maxHeight

        // Mirage Orbiting Liquid Silk Mesh Backdrop (Band-free film-grain dithered AGSL, auto-pauses when paused)
        MirageSilkBackdrop(
            primaryGlow = colors.glow,
            secondaryGlow = colors.accent,
            isPlaying = playback.isPlaying && isFullyOpen,
            enabled = prefs.fluidShaderEnabled,
            intensity = 0.36f
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = if (isLandscape) 24.dp else 20.dp, vertical = 6.dp)
        ) {
            // Minimal Japanese Header (Dedicated drag-to-collapse zone, 48dp touch targets)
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
                        .padding(bottom = 8.dp)
                        .width(36.dp)
                        .height(3.5.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(colors.trackRail)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Box(
                        modifier = Modifier
                            .size(TakamuraTouch.min)
                            .clip(CircleShape)
                            .bouncingClickable(onClick = onCollapse),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = "Collapse now playing",
                            tint = colors.textPrimary,
                            modifier = Modifier.size(26.dp)
                        )
                    }

                    // Liquid-Glass Mode Pill (Stage / Lyrics / Queue)
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(colors.surfaceElevated.copy(alpha = 0.85f))
                            .prismalSpecularRim(cornerRadius = 20.dp, borderWidth = 1.dp)
                            .padding(horizontal = 4.dp, vertical = 3.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        listOf("Stage", "Lyrics", "Queue").forEachIndexed { idx, label ->
                            val selected = activeMode == idx
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(if (selected) colors.primaryButton else Color.Transparent)
                                    .clickable(role = Role.Tab) {
                                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                        activeMode = idx
                                    }
                                    .padding(horizontal = 13.dp, vertical = 7.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    color = if (selected) colors.onPrimaryButton else colors.textSecondary,
                                    fontSize = 12.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }

                    // 4-Way Live Visual Mode Button (Sleeve -> Turntable -> Waves -> Aurora)
                    val modeIcon = when (stageStyle) {
                        PlayerStageStyle.ARTWORK -> Icons.Rounded.ViewCarousel
                        PlayerStageStyle.VINYL -> Icons.Rounded.Album
                        PlayerStageStyle.VISUALIZER -> Icons.Rounded.GraphicEq
                        PlayerStageStyle.AURORA -> Icons.Rounded.AutoAwesome
                    }
                    Box(
                        modifier = Modifier
                            .size(TakamuraTouch.min)
                            .clip(CircleShape)
                            .background(if (stageStyle != PlayerStageStyle.ARTWORK) colors.accent.copy(alpha = 0.16f) else Color.Transparent)
                            .bouncingClickable {
                                stageStyle = when (stageStyle) {
                                    PlayerStageStyle.ARTWORK -> PlayerStageStyle.VINYL
                                    PlayerStageStyle.VINYL -> PlayerStageStyle.VISUALIZER
                                    PlayerStageStyle.VISUALIZER -> PlayerStageStyle.AURORA
                                    PlayerStageStyle.AURORA -> PlayerStageStyle.ARTWORK
                                }
                                activeMode = 0
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = modeIcon,
                            contentDescription = "Cycle visual stage mode (${stageStyle.label})",
                            tint = if (stageStyle != PlayerStageStyle.ARTWORK) colors.accent else colors.textSecondary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            if (isLandscape) {
                // Adaptive Landscape Hi-Fi DAC Split Layout (Pro Max Responsive Breakpoint!)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .weight(0.95f)
                            .fillMaxHeight(),
                        contentAlignment = Alignment.Center
                    ) {
                        CenterDynamicStage(
                            activeMode = activeMode,
                            stageStyle = stageStyle,
                            track = track,
                            playback = playback,
                            viewModel = viewModel
                        )
                    }
                    Box(
                        modifier = Modifier
                            .weight(1.05f)
                            .fillMaxHeight(),
                        contentAlignment = Alignment.Center
                    ) {
                        ControlDeckBlock(
                            track = track,
                            playback = playback,
                            equalizer = equalizer,
                            prefs = prefs,
                            viewModel = viewModel,
                            onShowInspector = { showInspector = true },
                            onShowEq = { showEqSheet = true },
                            onShowSpeed = { showSpeedSheet = true },
                            onShowSleep = { showSleepSheet = true },
                            onOpenArtist = onOpenArtist
                        )
                    }
                }
            } else {
                // Classic Portrait Layout
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CenterDynamicStage(
                        activeMode = activeMode,
                        stageStyle = stageStyle,
                        track = track,
                        playback = playback,
                        viewModel = viewModel
                    )
                }

                ControlDeckBlock(
                    track = track,
                    playback = playback,
                    equalizer = equalizer,
                    prefs = prefs,
                    viewModel = viewModel,
                    onShowInspector = { showInspector = true },
                    onShowEq = { showEqSheet = true },
                    onShowSpeed = { showSpeedSheet = true },
                    onShowSleep = { showSleepSheet = true },
                    onOpenArtist = onOpenArtist
                )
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
        AudioInspectorSheet(track = track, onDismiss = { showInspector = false })
    }
}

@Composable
private fun CenterDynamicStage(
    activeMode: Int,
    stageStyle: PlayerStageStyle,
    track: Track,
    playback: PlaybackMetaState,
    viewModel: TakamuraViewModel
) {
    val colors = LocalTakamuraColors.current
    AnimatedContent(
        targetState = activeMode,
        transitionSpec = { fadeIn() togetherWith fadeOut() },
        label = "nowPlayingCenter"
    ) { mode ->
        when (mode) {
            0 -> {
                AnimatedContent(
                    targetState = stageStyle,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "stageStyleSwitch"
                ) { style ->
                    when (style) {
                        PlayerStageStyle.VINYL -> {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(0.88f)
                                        .aspectRatio(1f),
                                    contentAlignment = Alignment.Center
                                ) {
                                    MirageSmokeAura(
                                        isPlaying = playback.isPlaying,
                                        color = colors.accent,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    InteractiveScratchVinyl(
                                        albumId = track.albumId,
                                        trackId = track.id,
                                        trackUri = track.contentUri,
                                        artworkUri = track.artworkUri,
                                        filePath = track.filePath,
                                        contentDescription = track.title,
                                        isPlaying = playback.isPlaying,
                                        onScratchDeltaMs = { delta -> viewModel.seekByMs(delta) },
                                        modifier = Modifier.fillMaxSize(0.95f)
                                    )
                                }
                                Text(
                                    text = "円盤 · DRAG EDGE TO SCRUB",
                                    color = colors.textMuted,
                                    fontFamily = TakamuraMonoFont,
                                    fontSize = 9.5.sp,
                                    letterSpacing = 1.1.sp
                                )
                            }
                        }

                        PlayerStageStyle.VISUALIZER -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(18.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(colors.surfaceElevated.copy(alpha = 0.85f))
                                        .prismalSpecularRim(cornerRadius = 18.dp, borderWidth = 1.dp)
                                        .padding(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    AlbumArtImage(
                                        albumId = track.albumId,
                                        trackId = track.id,
                                        trackUri = track.contentUri,
                                        artworkUri = track.artworkUri,
                                        filePath = track.filePath,
                                        contentDescription = track.title,
                                        cornerRadius = 10.dp,
                                        modifier = Modifier.size(54.dp)
                                    )
                                    Column(modifier = Modifier.padding(end = 10.dp)) {
                                        Text(
                                            text = "音波 · LIVE WAVE STAGE",
                                            color = colors.accent,
                                            fontFamily = TakamuraMonoFont,
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 1.sp
                                        )
                                        Text(
                                            text = track.album,
                                            color = colors.textPrimary,
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = track.formatBadge,
                                            color = colors.textMuted,
                                            fontFamily = TakamuraMonoFont,
                                            fontSize = 10.sp
                                        )
                                    }
                                }

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(190.dp)
                                        .clip(RoundedCornerShape(22.dp))
                                        .background(colors.surface.copy(alpha = 0.72f))
                                        .prismalSpecularRim(cornerRadius = 22.dp, borderWidth = 1.1.dp)
                                        .padding(horizontal = 16.dp, vertical = 14.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    MirageSmokeAura(
                                        isPlaying = playback.isPlaying,
                                        color = colors.accent,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    LiveMirroredVisualizer(
                                        isPlaying = playback.isPlaying,
                                        primaryColor = colors.accent,
                                        secondaryColor = colors.accentSecondary,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }
                        }

                        PlayerStageStyle.AURORA -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(1.05f)
                                    .clip(RoundedCornerShape(24.dp))
                                    .prismalSpecularRim(cornerRadius = 24.dp, borderWidth = 1.2.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                MiyabiFlowRibbonStage(
                                    isPlaying = playback.isPlaying,
                                    primaryColor = colors.accent,
                                    secondaryColor = colors.accentSecondary,
                                    modifier = Modifier.fillMaxSize()
                                )
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.padding(20.dp)
                                ) {
                                    AlbumArtImage(
                                        albumId = track.albumId,
                                        trackId = track.id,
                                        trackUri = track.contentUri,
                                        artworkUri = track.artworkUri,
                                        filePath = track.filePath,
                                        contentDescription = track.title,
                                        heroQuality = true,
                                        cornerRadius = 16.dp,
                                        modifier = Modifier.size(124.dp)
                                    )
                                    Box(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(Color.Black.copy(alpha = 0.52f))
                                            .padding(horizontal = 12.dp, vertical = 5.dp)
                                    ) {
                                        Text(
                                            text = "絹波 · AURORA SILK · ${track.formatBadge}",
                                            color = Color.White,
                                            fontFamily = TakamuraMonoFont,
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 0.9.sp,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }

                        PlayerStageStyle.ARTWORK -> {
                            var heartBurstCount by remember { mutableIntStateOf(0) }
                            var burstLovedState by remember { mutableStateOf(track.isFavorite) }
                            val view = LocalView.current
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .pointerInput(track.id, track.isFavorite) {
                                        detectTapGestures(
                                            onDoubleTap = {
                                                view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                                                burstLovedState = !track.isFavorite
                                                heartBurstCount++
                                                viewModel.toggleFavorite(track)
                                            }
                                        )
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                CleanArtworkPagerStage(
                                    playback = playback,
                                    onJumpToIndex = { viewModel.jumpToQueueIndex(it) }
                                )
                                DoubleTapHeartBurstOverlay(
                                    triggerCount = heartBurstCount,
                                    isLoved = burstLovedState
                                )
                            }
                        }
                    }
                }
            }

            1 -> SyncedLyricsStage(playback = playback, viewModel = viewModel)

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

@Composable
private fun ControlDeckBlock(
    track: Track,
    playback: PlaybackMetaState,
    equalizer: EqualizerState,
    prefs: UserPrefs,
    viewModel: TakamuraViewModel,
    onShowInspector: () -> Unit,
    onShowEq: () -> Unit,
    onShowSpeed: () -> Unit,
    onShowSleep: () -> Unit,
    onOpenArtist: ((String) -> Unit)? = null
) {
    val colors = LocalTakamuraColors.current

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Track Metadata Lockup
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
                    letterSpacing = (-0.5).sp,
                    maxLines = 1,
                    modifier = Modifier.basicMarquee()
                )
                Spacer(Modifier.height(3.dp))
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
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .clip(RoundedCornerShape(6.dp))
                            .clickable(enabled = onOpenArtist != null) {
                                onOpenArtist?.invoke(track.artist)
                            }
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(5.dp))
                            .background(if (track.isLossless) colors.emerald.copy(alpha = 0.14f) else colors.subtleSurface)
                            .bouncingClickable(onClick = onShowInspector)
                            .padding(horizontal = 7.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = track.codecLabel,
                            color = if (track.isLossless) colors.emerald else colors.textSecondary,
                            fontFamily = TakamuraMonoFont,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            HeartBurstButton(
                isFavorite = track.isFavorite,
                onClick = { viewModel.toggleFavorite(track) },
                iconSize = 24.dp
            )
        }

        // Isolated Scrubber (Studio Bars / Harmonic Wave / Clean Line) + Rolling Timestamps + ±10s Skip
        IsolatedScrubberBlock(
            trackId = track.id,
            viewModel = viewModel,
            isPlaying = playback.isPlaying,
            scrubberStyle = prefs.scrubberStyle,
            loopPointAMs = playback.loopPointAMs,
            loopPointBMs = playback.loopPointBMs
        )

        // Symmetrical 48dp+ Clean Transport Controls
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            TransportBtn(
                icon = Icons.Rounded.Shuffle,
                contentDescription = "Shuffle",
                active = playback.shuffleEnabled,
                size = TakamuraTouch.min,
                iconSize = 21.dp,
                onClick = { viewModel.toggleShuffle() }
            )

            TransportBtn(
                icon = Icons.Rounded.SkipPrevious,
                contentDescription = "Previous track",
                active = false,
                size = 52.dp,
                iconSize = 32.dp,
                tintOverride = colors.textPrimary,
                onClick = { viewModel.skipPrevious() }
            )

            AcousticPulsePlayButton(
                isPlaying = playback.isPlaying,
                onClick = { viewModel.togglePlayPause() },
                size = 66.dp,
                iconSize = 33.dp
            )

            TransportBtn(
                icon = Icons.Rounded.SkipNext,
                contentDescription = "Next track",
                active = false,
                size = 52.dp,
                iconSize = 32.dp,
                tintOverride = colors.textPrimary,
                onClick = { viewModel.skipNext() }
            )

            val repeatIcon = if (playback.repeatMode == RepeatModeUi.ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat
            TransportBtn(
                icon = repeatIcon,
                contentDescription = "Repeat mode",
                active = playback.repeatMode != RepeatModeUi.OFF,
                size = TakamuraTouch.min,
                iconSize = 21.dp,
                onClick = { viewModel.cycleRepeatMode() }
            )
        }

        // Clean Bottom Utility Strip (44dp comfortable targets)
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
                .padding(bottom = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            UtilityChip(
                icon = Icons.Rounded.Equalizer,
                label = if (equalizer.enabled) "DSP" else "EQ",
                active = equalizer.enabled,
                onClick = onShowEq
            )
            UtilityChip(
                icon = Icons.Rounded.Loop,
                label = loopLabel,
                active = playback.loopPointAMs != null,
                activeColor = colors.emerald,
                onClick = { viewModel.toggleABLoop() }
            )
            UtilityChip(
                icon = Icons.Rounded.Speed,
                label = if (abs(playback.playbackSpeed - 1f) < 0.01f) "1.0×" else "${"%.2f".format(playback.playbackSpeed)}×",
                active = abs(playback.playbackSpeed - 1f) >= 0.01f,
                onClick = onShowSpeed
            )
            UtilityChip(
                icon = Icons.Rounded.Bedtime,
                label = sleepLabel,
                active = sleepActive,
                onClick = onShowSleep
            )
        }
    }
}

@Composable
private fun CleanArtworkPagerStage(
    playback: PlaybackMetaState,
    onJumpToIndex: (Int) -> Unit
) {
    val colors = LocalTakamuraColors.current
    val reducedMotion = LocalReducedMotion.current
    val queue = playback.queue
    val currentTrack = playback.currentTrack ?: return

    val playScale by animateFloatAsState(
        targetValue = if (playback.isPlaying || reducedMotion) 1.0f else 0.93f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessLow),
        label = "artPlayScale"
    )

    if (queue.size <= 1) {
        Box(
            modifier = Modifier
                .fillMaxWidth(0.90f)
                .aspectRatio(1f)
                .graphicsLayer {
                    scaleX = playScale
                    scaleY = playScale
                }
                .clip(RoundedCornerShape(20.dp))
                .prismalSpecularRim(cornerRadius = 20.dp, borderWidth = 1.3.dp)
                .prismalTouchRipple(colors.accent.copy(alpha = 0.55f))
        ) {
            AlbumArtImage(
                albumId = currentTrack.albumId,
                trackId = currentTrack.id,
                trackUri = currentTrack.contentUri,
                artworkUri = currentTrack.artworkUri,
                filePath = currentTrack.filePath,
                contentDescription = currentTrack.title,
                heroQuality = true,
                cornerRadius = 20.dp,
                modifier = Modifier.fillMaxSize()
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
        contentPadding = PaddingValues(horizontal = 8.dp),
        pageSpacing = 18.dp,
        modifier = Modifier.fillMaxWidth()
    ) { page ->
        val item = queue[page]
        val isActive = page == pagerState.currentPage
        val rawOffset = (pagerState.currentPage - page) + pagerState.currentPageOffsetFraction
        val pageOffset = abs(rawOffset).coerceIn(0f, 1f)
        val targetScale = (if (isActive) playScale else 0.92f) * (1f - pageOffset * 0.06f)

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .graphicsLayer {
                    scaleX = targetScale
                    scaleY = targetScale
                    alpha = 1f - pageOffset * 0.35f
                    if (!reducedMotion) {
                        rotationY = (rawOffset * -14f).coerceIn(-20f, 20f)
                        cameraDistance = 14f * density
                    }
                }
                .clip(RoundedCornerShape(20.dp))
                .prismalSpecularRim(cornerRadius = 20.dp, borderWidth = 1.3.dp)
                .prismalTouchRipple(colors.accent.copy(alpha = 0.55f)),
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
                cornerRadius = 20.dp,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
private fun IsolatedScrubberBlock(
    trackId: Long,
    viewModel: TakamuraViewModel,
    isPlaying: Boolean,
    scrubberStyle: ScrubberStyle,
    loopPointAMs: Long?,
    loopPointBMs: Long?
) {
    val colors = LocalTakamuraColors.current
    val progress by viewModel.progressState.collectAsStateWithLifecycle()

    Column(modifier = Modifier.fillMaxWidth()) {
        when (scrubberStyle) {
            ScrubberStyle.WAVEFORM -> {
                StudioWaveformScrubber(
                    trackId = trackId,
                    positionMs = progress.positionMs,
                    durationMs = progress.durationMs,
                    isPlaying = isPlaying,
                    loopPointAMs = loopPointAMs,
                    loopPointBMs = loopPointBMs,
                    onSeekFraction = { viewModel.seekToFraction(it) }
                )
            }
            ScrubberStyle.HARMONIC -> {
                PrecisionWaveScrubber(
                    positionMs = progress.positionMs,
                    durationMs = progress.durationMs,
                    isPlaying = isPlaying,
                    wavyEnabled = true,
                    loopPointAMs = loopPointAMs,
                    loopPointBMs = loopPointBMs,
                    onSeekFraction = { viewModel.seekToFraction(it) }
                )
            }
            ScrubberStyle.MINIMAL -> {
                PrecisionWaveScrubber(
                    positionMs = progress.positionMs,
                    durationMs = progress.durationMs,
                    isPlaying = isPlaying,
                    wavyEnabled = false,
                    loopPointAMs = loopPointAMs,
                    loopPointBMs = loopPointBMs,
                    onSeekFraction = { viewModel.seekToFraction(it) }
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                RollingDigitText(
                    text = formatDuration(progress.positionMs),
                    color = colors.textMuted,
                    fontSize = 11.5.sp
                )
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .bouncingClickable { viewModel.seekByMs(-10_000L) },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Replay10, "Rewind 10 seconds", tint = colors.textSecondary, modifier = Modifier.size(19.dp))
                }
            }

            if (loopPointAMs != null) {
                val loopInfo = if (loopPointBMs != null) {
                    "A ${formatDuration(loopPointAMs)} → B ${formatDuration(loopPointBMs)}"
                } else {
                    "A · ${formatDuration(loopPointAMs)}"
                }
                Text(
                    text = loopInfo,
                    color = colors.emerald,
                    fontFamily = TakamuraMonoFont,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .bouncingClickable { viewModel.seekByMs(10_000L) },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Forward10, "Forward 10 seconds", tint = colors.textSecondary, modifier = Modifier.size(19.dp))
                }
                Text(
                    text = formatDuration(progress.durationMs),
                    color = colors.textMuted,
                    fontFamily = TakamuraMonoFont,
                    fontSize = 11.5.sp
                )
            }
        }
    }
}

@Composable
private fun SyncedLyricsStage(
    playback: PlaybackMetaState,
    viewModel: TakamuraViewModel
) {
    val colors = LocalTakamuraColors.current
    val reducedMotion = LocalReducedMotion.current
    val progress by viewModel.progressState.collectAsStateWithLifecycle()
    val track = playback.currentTrack
    val lyrics = playback.lyrics
    val listState = rememberLazyListState()
    var showLyricsEditor by remember { mutableStateOf(false) }

    if (lyrics.isEmpty()) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(Icons.Rounded.Lyrics, null, tint = colors.textMuted, modifier = Modifier.size(32.dp))
            Spacer(Modifier.height(10.dp))
            Text("No Lyrics Found", color = colors.textPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Place a matching .lrc file next to this track\nor paste custom synced/plain lyrics below.",
                color = colors.textSecondary,
                fontSize = 13.sp,
                textAlign = TextAlign.Center
            )
            if (track != null) {
                Spacer(Modifier.height(16.dp))
                Row(
                    modifier = Modifier
                        .heightIn(min = 42.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(colors.primaryButton)
                        .bouncingClickable { showLyricsEditor = true }
                        .padding(horizontal = 16.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Icon(Icons.Rounded.Edit, null, tint = colors.onPrimaryButton, modifier = Modifier.size(15.dp))
                    Text(
                        text = "Add Custom Lyrics",
                        color = colors.onPrimaryButton,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    } else {
        val adjustedPos = progress.positionMs + playback.lyricOffsetMs
        val activeIdx = remember(adjustedPos, lyrics, playback.isSyncedLyrics) {
            if (!playback.isSyncedLyrics) -1
            else lyrics.indexOfLast { it.timeMs <= adjustedPos + 200L }
        }

        LaunchedEffect(activeIdx) {
            if (activeIdx >= 0) listState.animateScrollToItem((activeIdx - 2).coerceAtLeast(0))
        }

        Column(modifier = Modifier.fillMaxSize()) {
            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(vertical = 28.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                itemsIndexed(lyrics, key = { idx, line -> "${idx}_${line.timeMs}" }) { idx, line ->
                    val isActive = idx == activeIdx
                    val textColor by animateColorAsState(
                        targetValue = if (isActive || !playback.isSyncedLyrics) colors.textPrimary else colors.textPrimary.copy(alpha = 0.34f),
                        animationSpec = spring(stiffness = Spring.StiffnessLow),
                        label = "lyricCol_$idx"
                    )
                    val lyricScale by animateFloatAsState(
                        targetValue = if (isActive && !reducedMotion) 1.035f else 1.0f,
                        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow),
                        label = "lyricScale_$idx"
                    )
                    Text(
                        text = line.text,
                        fontSize = if (isActive) 21.sp else 18.sp,
                        lineHeight = if (isActive) 29.sp else 26.sp,
                        fontWeight = if (isActive) FontWeight.Bold else FontWeight.SemiBold,
                        color = textColor,
                        modifier = Modifier
                            .fillMaxWidth()
                            .graphicsLayer {
                                scaleX = lyricScale
                                scaleY = lyricScale
                                transformOrigin = TransformOrigin(0f, 0.5f)
                            }
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(enabled = playback.isSyncedLyrics && line.timeMs >= 0L) {
                                viewModel.seekToMs((line.timeMs - playback.lyricOffsetMs).coerceAtLeast(0L))
                            }
                            .padding(vertical = 4.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (playback.isSyncedLyrics) {
                    SumiCard(shape = RoundedCornerShape(10.dp)) {
                        Row(
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Box(
                                modifier = Modifier.height(36.dp).clip(RoundedCornerShape(8.dp)).bouncingClickable { viewModel.adjustLyricOffsetMs(-250L) }.padding(horizontal = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("-0.25s", color = colors.textSecondary, fontFamily = TakamuraMonoFont, fontSize = 11.sp)
                            }
                            Box(
                                modifier = Modifier.height(36.dp).clip(RoundedCornerShape(8.dp)).bouncingClickable { viewModel.resetLyricOffset() }.padding(horizontal = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "SYNC ${"%+.2f".format(playback.lyricOffsetMs / 1000f)}s",
                                    color = if (playback.lyricOffsetMs == 0L) colors.textMuted else colors.accent,
                                    fontFamily = TakamuraMonoFont,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Box(
                                modifier = Modifier.height(36.dp).clip(RoundedCornerShape(8.dp)).bouncingClickable { viewModel.adjustLyricOffsetMs(250L) }.padding(horizontal = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("+0.25s", color = colors.textSecondary, fontFamily = TakamuraMonoFont, fontSize = 11.sp)
                            }
                        }
                    }
                }
                if (track != null) {
                    SumiCard(
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.bouncingClickable { showLyricsEditor = true }
                    ) {
                        Row(
                            modifier = Modifier.height(40.dp).padding(horizontal = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(Icons.Rounded.Edit, "Edit lyrics", tint = colors.accent, modifier = Modifier.size(14.dp))
                            Text(
                                text = "Edit",
                                color = colors.textPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        }
    }

    if (showLyricsEditor && track != null) {
        CustomLyricsEditorSheet(
            track = track,
            viewModel = viewModel,
            onDismiss = { showLyricsEditor = false }
        )
    }
}

@Composable
private fun CustomLyricsEditorSheet(
    track: Track,
    viewModel: TakamuraViewModel,
    onDismiss: () -> Unit
) {
    val colors = LocalTakamuraColors.current
    var draft by remember(track.id) { mutableStateOf("") }
    var loaded by remember(track.id) { mutableStateOf(false) }

    LaunchedEffect(track.id) {
        draft = viewModel.readCustomLyricsRaw(track.id)
        loaded = true
    }

    TakamuraBottomSheet(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("CUSTOM LYRICS · 歌詞編集", color = colors.textMuted, fontFamily = TakamuraMonoFont, fontSize = 10.5.sp, letterSpacing = 1.sp)
                    Text(track.title, color = colors.textPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            Text(
                text = "Paste plain lyrics or synced [mm:ss.xx] LRC lines. Saved locally on device.",
                color = colors.textSecondary,
                fontSize = 12.sp
            )
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it },
                enabled = loaded,
                placeholder = {
                    Text(
                        text = "[00:12.50] First line of lyrics\n[00:18.00] Second line...",
                        color = colors.textMuted,
                        fontSize = 12.5.sp
                    )
                },
                minLines = 7,
                maxLines = 11,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = colors.accent,
                    unfocusedBorderColor = colors.hairline,
                    focusedTextColor = colors.textPrimary,
                    unfocusedTextColor = colors.textPrimary,
                    cursorColor = colors.accent
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 44.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(colors.surface)
                        .border(0.7.dp, colors.hairline, RoundedCornerShape(10.dp))
                        .bouncingClickable {
                            viewModel.saveCustomLyrics(track.id, "")
                            onDismiss()
                        }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Clear", color = colors.shuRed, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                }
                Box(
                    modifier = Modifier
                        .weight(2f)
                        .heightIn(min = 44.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(colors.primaryButton)
                        .bouncingClickable {
                            viewModel.saveCustomLyrics(track.id, draft)
                            onDismiss()
                        }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Save Lyrics", color = colors.onPrimaryButton, fontSize = 13.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                }
            }
            Spacer(Modifier.height(6.dp))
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
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Queue is empty", color = colors.textMuted, fontSize = 14.sp)
        }
        return
    }

    val remainingMs = remember(queue, playback.currentIndex) {
        val startIdx = playback.currentIndex.coerceIn(0, queue.lastIndex)
        queue.subList(startIdx, queue.size).sumOf { it.durationMs }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "UP NEXT · ${queue.size} · ${formatDuration(remainingMs)}",
                color = colors.textMuted,
                fontFamily = TakamuraMonoFont,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp
            )
            if (playback.currentIndex in 0 until queue.lastIndex) {
                Text(
                    text = "Clear Up Next",
                    color = colors.accent,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .bouncingClickable(onClick = onClearUpcoming)
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
        HairlineDivider()

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 6.dp)
        ) {
            itemsIndexed(queue, key = { idx, t -> "q_${idx}_${t.id}" }) { idx, item ->
                val isCurrent = idx == playback.currentIndex
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(if (isCurrent) colors.accent.copy(alpha = 0.08f) else Color.Transparent)
                            .clickable { onJump(idx) }
                            .padding(vertical = 8.dp, horizontal = 4.dp),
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
                                cornerRadius = 8.dp,
                                modifier = Modifier.fillMaxSize()
                            )
                            if (isCurrent) {
                                Box(
                                    modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(8.dp)).background(Color.Black.copy(alpha = 0.58f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    AnimatedSpectrumBars(isPlaying = playback.isPlaying, color = colors.accent)
                                }
                            }
                        }

                        Spacer(Modifier.width(12.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.title,
                                color = if (isCurrent) colors.accent else colors.textPrimary,
                                fontSize = 14.sp,
                                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(item.artist, color = colors.textSecondary, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }

                        if (!isCurrent) {
                            if (idx > 0) {
                                Box(Modifier.size(40.dp).clip(CircleShape).bouncingClickable { onMove(idx, idx - 1) }, Alignment.Center) {
                                    Icon(Icons.Rounded.ArrowUpward, "Move up", tint = colors.textSecondary, modifier = Modifier.size(18.dp))
                                }
                            }
                            if (idx < queue.lastIndex) {
                                Box(Modifier.size(40.dp).clip(CircleShape).bouncingClickable { onMove(idx, idx + 1) }, Alignment.Center) {
                                    Icon(Icons.Rounded.ArrowDownward, "Move down", tint = colors.textSecondary, modifier = Modifier.size(18.dp))
                                }
                            }
                            Box(Modifier.size(40.dp).clip(CircleShape).bouncingClickable { onRemove(idx) }, Alignment.Center) {
                                Icon(Icons.Rounded.Close, "Remove from queue", tint = colors.textSecondary, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                    if (idx < queue.lastIndex) HairlineDivider()
                }
            }
        }
    }
}

@Composable
private fun TransportBtn(
    icon: ImageVector,
    contentDescription: String,
    active: Boolean,
    size: Dp,
    iconSize: Dp,
    tintOverride: Color? = null,
    onClick: () -> Unit
) {
    val colors = LocalTakamuraColors.current
    val tint = tintOverride ?: if (active) colors.accent else colors.textSecondary
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .bouncingClickable(scaleDown = 0.90f, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(imageVector = icon, contentDescription = contentDescription, tint = tint, modifier = Modifier.size(iconSize))
    }
}

@Composable
private fun UtilityChip(
    icon: ImageVector,
    label: String,
    active: Boolean,
    activeColor: Color = LocalTakamuraColors.current.accent,
    onClick: () -> Unit
) {
    val colors = LocalTakamuraColors.current
    val tint = if (active) activeColor else colors.textSecondary
    Row(
        modifier = Modifier
            .height(42.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (active) activeColor.copy(alpha = 0.14f) else Color.Transparent)
            .bouncingClickable(scaleDown = 0.94f, onClick = onClick)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
        Text(
            text = label,
            color = tint,
            fontFamily = TakamuraMonoFont,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
fun SoundStudioBottomSheet(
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
                    Text("SOUND STUDIO · 音響", color = colors.textMuted, fontFamily = TakamuraMonoFont, fontSize = 10.5.sp, letterSpacing = 1.2.sp)
                    Text("Equalizer & Space", color = colors.textPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .heightIn(min = 34.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(colors.surface)
                            .border(0.7.dp, colors.hairline, RoundedCornerShape(8.dp))
                            .bouncingClickable { viewModel.resetEqToFlat() }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Reset",
                            color = colors.textSecondary,
                            fontFamily = TakamuraMonoFont,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                    TakamuraSwitch(checked = equalizer.enabled, onCheckedChange = { viewModel.setEqEnabled(it) })
                }
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                itemsIndexed(equalizer.presetNames) { idx, name ->
                    val selected = equalizer.enabled && equalizer.presetIndex == idx
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (selected) colors.primaryButton else colors.surface)
                            .border(0.7.dp, if (selected) colors.primaryButton else colors.hairline, RoundedCornerShape(8.dp))
                            .bouncingClickable { viewModel.applyEqPreset(idx) }
                            .padding(horizontal = 13.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = name,
                            color = if (selected) colors.onPrimaryButton else colors.textSecondary,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            if (equalizer.bands.isNotEmpty()) {
                InteractiveEqCurve(
                    bands = equalizer.bands,
                    enabled = equalizer.enabled,
                    onBandLevelChange = { idx, mb -> viewModel.setEqBandLevel(idx, mb) }
                )
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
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
                    accentColor = colors.textPrimary,
                    onFractionChange = { viewModel.setLoudnessGain((it * 1000f).toInt()) }
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("REVERB ROOM · 残響", color = colors.textMuted, fontFamily = TakamuraMonoFont, fontSize = 10.5.sp, letterSpacing = 1.sp)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    itemsIndexed(ReverbPresetUi.entries) { _, preset ->
                        val selected = equalizer.enabled && equalizer.reverbPreset == preset
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (selected) colors.accent.copy(alpha = 0.16f) else colors.surface)
                                .border(0.7.dp, if (selected) colors.accent else colors.hairline, RoundedCornerShape(8.dp))
                                .bouncingClickable { viewModel.setReverbPreset(preset) }
                                .padding(horizontal = 13.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = preset.label,
                                color = if (selected) colors.accent else colors.textSecondary,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold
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

    SumiCard(modifier = Modifier.fillMaxWidth().height(168.dp), shape = RoundedCornerShape(14.dp)) {
        Column(modifier = Modifier.fillMaxSize().padding(14.dp)) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .pointerInput(bands) {
                        detectTapGestures { offset ->
                            val idx = ((offset.x / size.width.coerceAtLeast(1)) * bands.size).toInt().coerceIn(0, bands.lastIndex)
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
                            val idx = ((change.position.x / size.width.coerceAtLeast(1)) * bands.size).toInt().coerceIn(0, bands.lastIndex)
                            val band = bands[idx]
                            val frac = 1f - (change.position.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                            val mb = (band.minMb + frac * (band.maxMb - band.minMb)).toInt()
                            onBandLevelChange(band.index, mb)
                        }
                    }
            ) {
                val midY = size.height / 2f
                drawLine(colors.trackRail, Offset(0f, midY), Offset(size.width, midY), 1.dp.toPx())

                val points = bands.mapIndexed { idx, b ->
                    val x = size.width * ((idx + 0.5f) / bands.size.toFloat())
                    val norm = ((b.levelMb - b.minMb).toFloat() / (b.maxMb - b.minMb).coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
                    Offset(x, size.height * (1f - norm))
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
                    drawPath(
                        path = path,
                        color = if (enabled) colors.accent else colors.textMuted,
                        style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round)
                    )
                }

                points.forEach { pt ->
                    drawCircle(color = if (enabled) colors.textPrimary else colors.textMuted, radius = 5.5.dp.toPx(), center = pt)
                    drawCircle(color = colors.background, radius = 2.2.dp.toPx(), center = pt)
                }
            }

            Spacer(Modifier.height(6.dp))

            Row(modifier = Modifier.fillMaxWidth()) {
                bands.forEach { b ->
                    Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(b.centerFreqLabel, color = colors.textMuted, fontFamily = TakamuraMonoFont, fontSize = 10.sp)
                        val db = b.levelMb / 100f
                        Text(
                            text = if (db >= 0f) "+${"%.0f".format(db)}" else "${"%.0f".format(db)}",
                            color = if (enabled) colors.accent else colors.textMuted,
                            fontFamily = TakamuraMonoFont,
                            fontSize = 10.5.sp,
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
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("Playback Speed", color = colors.textPrimary, fontSize = 19.sp, fontWeight = FontWeight.Bold)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                itemsIndexed(speeds) { _, sp ->
                    val selected = abs(currentSpeed - sp) < 0.02f
                    Box(
                        modifier = Modifier
                            .height(44.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) colors.primaryButton else colors.surface)
                            .border(0.7.dp, if (selected) colors.primaryButton else colors.hairline, RoundedCornerShape(10.dp))
                            .bouncingClickable { onSelectSpeed(sp) }
                            .padding(horizontal = 15.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "${"%.2f".format(sp)}×",
                            color = if (selected) colors.onPrimaryButton else colors.textPrimary,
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
                    Text("Lock Vocal Pitch", color = colors.textPrimary, fontSize = 14.5.sp, fontWeight = FontWeight.Medium)
                    Text("Turn off for slowed+reverb / vinyl pitch shift", color = colors.textSecondary, fontSize = 12.5.sp)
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
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Sleep Timer", color = colors.textPrimary, fontSize = 19.sp, fontWeight = FontWeight.Bold)
            Text(
                text = when {
                    afterCurrent -> "Will fade & pause after the current track."
                    remainingMs > 0L -> "Gentle fade-out in ${formatDuration(remainingMs)}."
                    else -> "Automatically fades volume gently before pausing."
                },
                color = colors.textSecondary,
                fontSize = 13.sp
            )

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(15, 30, 45, 60).forEach { min ->
                    SumiCard(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .bouncingClickable { onSelectMinutes(min); onDismiss() },
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text("${min}m", color = colors.textPrimary, fontFamily = TakamuraMonoFont, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SumiCard(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .bouncingClickable { onAfterCurrent(); onDismiss() },
                    shape = RoundedCornerShape(10.dp),
                    elevated = true
                ) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("End of Track", color = colors.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
                if (remainingMs > 0L || afterCurrent) {
                    SumiCard(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .bouncingClickable { onSelectMinutes(0); onDismiss() },
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text("Turn Off", color = colors.shuRed, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
        }
    }
}

@Composable
fun QuickQueueBottomSheet(
    playback: PlaybackMetaState,
    viewModel: TakamuraViewModel,
    onDismiss: () -> Unit
) {
    TakamuraBottomSheet(onDismiss = onDismiss) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(430.dp)
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 6.dp)
        ) {
            InteractiveQueueStage(
                playback = playback,
                onJump = { idx ->
                    viewModel.jumpToQueueIndex(idx)
                    onDismiss()
                },
                onRemove = { viewModel.removeFromQueue(it) },
                onMove = { from, to -> viewModel.moveQueueItem(from, to) },
                onClearUpcoming = { viewModel.clearUpcomingQueue() }
            )
        }
    }
}

