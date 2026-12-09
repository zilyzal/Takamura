package com.takamura.ui.screens.player

import android.view.HapticFeedbackConstants
import androidx.activity.compose.BackHandler
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.interaction.collectIsDraggedAsState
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
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Flare
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Loop
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.ViewCarousel
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.takamura.domain.model.EqualizerBandUi
import com.takamura.domain.model.EqualizerState
import com.takamura.domain.model.PlaybackMetaState
import com.takamura.domain.model.PlayerStageStyle
import com.takamura.domain.model.QueueBookmark
import com.takamura.domain.model.RepeatModeUi
import com.takamura.domain.model.ReverbPresetUi
import com.takamura.domain.model.ScrubberStyle
import com.takamura.domain.model.Track
import com.takamura.domain.model.UserPrefs
import com.takamura.domain.model.formatDuration
import com.takamura.playback.TakamuraAudioTap
import com.takamura.ui.TakamuraViewModel
import com.takamura.ui.components.AlbumArtImage
import com.takamura.ui.components.AnimatedSpectrumBars
import com.takamura.ui.components.HairlineDivider
import com.takamura.ui.components.HeartBurstButton
import com.takamura.ui.components.PrecisionWaveScrubber
import com.takamura.ui.components.StudioRotaryKnob
import com.takamura.ui.components.SumiCard
import com.takamura.ui.components.TakamuraBottomSheet
import com.takamura.ui.components.TakamuraSwitch
import com.takamura.ui.components.bouncingClickable
import com.takamura.ui.motion.DoubleTapHeartBurstOverlay
import com.takamura.ui.motion.ExpressiveMorphPlayButton
import com.takamura.ui.motion.ExpressiveStageMorphBadge
import com.takamura.ui.motion.HolographicTiltCard
import com.takamura.ui.motion.InteractiveScratchVinyl
import com.takamura.ui.motion.KintsugiFftRingStage
import com.takamura.ui.motion.LiveFftStudioVisualizer
import com.takamura.ui.motion.MirageSilkBackdrop
import com.takamura.ui.motion.MirageSmokeAura
import com.takamura.ui.motion.MiyabiFlowRibbonStage
import com.takamura.ui.motion.RollingDigitText
import com.takamura.ui.motion.StudioWaveformScrubber
import com.takamura.ui.motion.TouchWavefrontRippleOverlay
import com.takamura.ui.motion.prismalSpecularRim
import com.takamura.ui.motion.prismalTouchRipple
import com.takamura.ui.theme.LocalReducedMotion
import com.takamura.ui.theme.LocalTakamuraColors
import com.takamura.ui.theme.TakamuraMonoFont
import com.takamura.ui.theme.TakamuraTouch
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlin.coroutines.cancellation.CancellationException
import kotlin.math.abs
import kotlin.math.roundToInt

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

    var activeMode by remember { mutableIntStateOf(0) } // 0 = Art/Stage, 1 = Lyrics, 2 = Queue
    var stageStyle by remember(prefs.defaultStageStyle) { mutableStateOf(prefs.defaultStageStyle) }
    var isZenMode by remember { mutableStateOf(false) }
    var showEqSheet by remember { mutableStateOf(false) }
    var showSleepSheet by remember { mutableStateOf(false) }
    var showSpeedSheet by remember { mutableStateOf(false) }
    var showSignalPath by remember { mutableStateOf(false) }

    var stageToastText by remember { mutableStateOf("") }
    var stageToastNonce by remember { mutableIntStateOf(0) }
    var showStageToast by remember { mutableStateOf(false) }

    LaunchedEffect(stageToastNonce) {
        if (stageToastNonce > 0) {
            showStageToast = true
            delay(1450L)
            showStageToast = false
        }
    }

    val queueBookmarks by remember(viewModel) {
        viewModel.libraryState
            .map { it.queueBookmarks }
            .distinctUntilChanged()
    }.collectAsStateWithLifecycle(initialValue = emptyList())

    val velocityTracker = remember { VelocityTracker() }

    BackHandler(enabled = isZenMode) {
        isZenMode = false
    }

    PredictiveBackHandler(enabled = isFullyOpen && !isZenMode) { progress ->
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
            // Minimal Japanese Header (Dedicated VelocityTracker drag-to-collapse zone, hidden smoothly in Zen Mode)
            androidx.compose.animation.AnimatedVisibility(
                visible = !isZenMode,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .pointerInput(Unit) {
                            var cumulativeY = 0f
                            detectVerticalDragGestures(
                                onDragStart = {
                                    velocityTracker.resetTracking()
                                    cumulativeY = 0f
                                },
                                onVerticalDrag = { change, dragAmount ->
                                    change.consume()
                                    cumulativeY += dragAmount
                                    velocityTracker.addPosition(change.uptimeMillis, Offset(0f, cumulativeY))
                                    onDragDownDeltaPx(dragAmount)
                                },
                                onDragEnd = {
                                    val velPxPerSec = velocityTracker.calculateVelocity().y
                                    velocityTracker.resetTracking()
                                    // Normalized to 60Hz frame-delta units so > 16f == > 960 px/sec on any refresh rate
                                    onDragDownEnd(velPxPerSec / 60f)
                                },
                                onDragCancel = {
                                    velocityTracker.resetTracking()
                                    onDragDownEnd(0f)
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
                                .size(TakamuraTouch.compact)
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
                                        .padding(horizontal = 11.dp, vertical = 7.dp),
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

                        // Right Cluster: Zen Focus Button + 5-Stage Expressive Morphing Cycler
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .bouncingClickable { isZenMode = true },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SelfImprovement,
                                    contentDescription = "Enter Zen focus mode",
                                    tint = colors.textSecondary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            val modeIcon = when (stageStyle) {
                                PlayerStageStyle.ARTWORK -> Icons.Rounded.ViewCarousel
                                PlayerStageStyle.VINYL -> Icons.Rounded.Album
                                PlayerStageStyle.VISUALIZER -> Icons.Rounded.GraphicEq
                                PlayerStageStyle.AURORA -> Icons.Rounded.AutoAwesome
                                PlayerStageStyle.KINTSUGI -> Icons.Rounded.Flare
                            }
                            ExpressiveStageMorphBadge(
                                stageIndex = stageStyle.ordinal,
                                icon = modeIcon,
                                contentDescription = "Cycle visual stage mode (${stageStyle.label})",
                                onClick = {
                                    val entries = PlayerStageStyle.entries
                                    val next = entries[(stageStyle.ordinal + 1) % entries.size]
                                    stageStyle = next
                                    activeMode = 0
                                    stageToastText = "${next.jpLabel} · ${next.label}"
                                    stageToastNonce++
                                }
                            )
                        }
                    }
                }
            }

            if (isLandscape) {
                // Adaptive Landscape Hi-Fi DAC Split Layout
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
                            .weight(if (isZenMode) 1f else 0.95f)
                            .fillMaxHeight(),
                        contentAlignment = Alignment.Center
                    ) {
                        CenterDynamicStage(
                            activeMode = activeMode,
                            stageStyle = stageStyle,
                            track = track,
                            playback = playback,
                            prefs = prefs,
                            queueBookmarks = queueBookmarks,
                            isLandscape = true,
                            viewModel = viewModel
                        )
                    }
                    if (!isZenMode) {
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
                                onShowSignalPath = { showSignalPath = true },
                                onShowEq = { showEqSheet = true },
                                onShowSpeed = { showSpeedSheet = true },
                                onShowSleep = { showSleepSheet = true },
                                onOpenArtist = onOpenArtist
                            )
                        }
                    }
                }
            } else {
                // Classic Portrait Layout (Expands calmly in Zen Mode)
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
                        prefs = prefs,
                        queueBookmarks = queueBookmarks,
                        isLandscape = false,
                        viewModel = viewModel
                    )
                }

                androidx.compose.animation.AnimatedVisibility(
                    visible = !isZenMode,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    ControlDeckBlock(
                        track = track,
                        playback = playback,
                        equalizer = equalizer,
                        prefs = prefs,
                        viewModel = viewModel,
                        onShowSignalPath = { showSignalPath = true },
                        onShowEq = { showEqSheet = true },
                        onShowSpeed = { showSpeedSheet = true },
                        onShowSleep = { showSleepSheet = true },
                        onOpenArtist = onOpenArtist
                    )
                }
            }
        }

        // Brief Floating Stage Name Toast Pill when cycling the 5 live stages
        androidx.compose.animation.AnimatedVisibility(
            visible = showStageToast && stageToastText.isNotEmpty() && !isZenMode,
            enter = fadeIn() + slideInVertically { -it / 2 },
            exit = fadeOut() + slideOutVertically { -it / 2 },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 68.dp)
        ) {
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(colors.surfaceElevated.copy(alpha = 0.94f))
                    .border(0.8.dp, colors.accent.copy(alpha = 0.45f), CircleShape)
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(colors.accent)
                )
                Text(
                    text = stageToastText,
                    color = colors.textPrimary,
                    fontFamily = TakamuraMonoFont,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.6.sp,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }

        // Subtle Floating Exit Zen Pill when Full-Screen Focus Mode is active
        androidx.compose.animation.AnimatedVisibility(
            visible = isZenMode,
            enter = fadeIn() + slideInVertically { it / 2 },
            exit = fadeOut() + slideOutVertically { it / 2 },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 18.dp)
        ) {
            Row(
                modifier = Modifier
                    .heightIn(min = 40.dp)
                    .clip(CircleShape)
                    .background(colors.surfaceElevated.copy(alpha = 0.86f))
                    .border(0.8.dp, colors.hairline, CircleShape)
                    .bouncingClickable { isZenMode = false }
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.SelfImprovement,
                    contentDescription = "Exit Zen mode",
                    tint = colors.accent,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "禅 · Exit Zen",
                    color = colors.textPrimary,
                    fontFamily = TakamuraMonoFont,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }

    if (showEqSheet) {
        SoundStudioBottomSheet(
            equalizer = equalizer,
            prefs = prefs,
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
            sleepFadeSec = prefs.sleepFadeSec,
            sleepShakeToExtend = prefs.sleepShakeToExtend,
            onSelectMinutes = { viewModel.setSleepTimerMinutes(it) },
            onAfterCurrent = { viewModel.setSleepAfterCurrentTrack() },
            onSelectFadeSec = { viewModel.setSleepFadeSec(it) },
            onToggleShakeToExtend = { viewModel.setSleepShakeToExtend(it) },
            onDismiss = { showSleepSheet = false }
        )
    }

    if (showSignalPath) {
        SignalPathSheet(
            track = track,
            equalizer = equalizer,
            prefs = prefs,
            viewModel = viewModel,
            onDismiss = { showSignalPath = false }
        )
    }
}

@Composable
private fun CenterDynamicStage(
    activeMode: Int,
    stageStyle: PlayerStageStyle,
    track: Track,
    playback: PlaybackMetaState,
    prefs: UserPrefs,
    queueBookmarks: List<QueueBookmark>,
    isLandscape: Boolean,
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
                                    modifier = if (isLandscape) {
                                        Modifier.fillMaxHeight(0.80f).aspectRatio(1f)
                                    } else {
                                        Modifier.fillMaxWidth(0.88f).aspectRatio(1f)
                                    },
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
                                    letterSpacing = 1.1.sp,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }

                        PlayerStageStyle.VISUALIZER -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(14.dp)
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
                                            text = "音波 · LIVE FFT STUDIO",
                                            color = colors.accent,
                                            fontFamily = TakamuraMonoFont,
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 1.sp,
                                            maxLines = 1,
                                            softWrap = false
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
                                            fontSize = 10.sp,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 150.dp, max = 210.dp)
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
                                    LiveFftStudioVisualizer(
                                        isPlaying = playback.isPlaying,
                                        bandsProvider = {
                                            if (prefs.liveFftEnabled && TakamuraAudioTap.isSignalFresh()) {
                                                TakamuraAudioTap.bands
                                            } else {
                                                null
                                            }
                                        },
                                        peaksProvider = {
                                            if (prefs.liveFftEnabled && TakamuraAudioTap.isSignalFresh()) {
                                                TakamuraAudioTap.peaks
                                            } else {
                                                null
                                            }
                                        },
                                        primaryColor = colors.accent,
                                        secondaryColor = colors.accentSecondary,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }
                        }

                        PlayerStageStyle.AURORA -> {
                            val auroraModifier = if (isLandscape) {
                                Modifier.fillMaxHeight(0.82f).aspectRatio(1.05f)
                            } else {
                                Modifier.fillMaxWidth().heightIn(max = 320.dp).aspectRatio(1.05f)
                            }
                            Box(
                                modifier = auroraModifier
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
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }
                        }

                        PlayerStageStyle.KINTSUGI -> {
                            val kintsugiModifier = if (isLandscape) {
                                Modifier.fillMaxHeight(0.84f).aspectRatio(1f)
                            } else {
                                Modifier.fillMaxWidth().heightIn(max = 324.dp).aspectRatio(1f)
                            }
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = kintsugiModifier,
                                    contentAlignment = Alignment.Center
                                ) {
                                    KintsugiFftRingStage(
                                        isPlaying = playback.isPlaying,
                                        bandsProvider = {
                                            if (prefs.liveFftEnabled && TakamuraAudioTap.isSignalFresh()) {
                                                TakamuraAudioTap.bands
                                            } else {
                                                null
                                            }
                                        },
                                        bassEnergyProvider = {
                                            if (prefs.liveFftEnabled && TakamuraAudioTap.isSignalFresh()) {
                                                TakamuraAudioTap.bassEnergy
                                            } else {
                                                0f
                                            }
                                        },
                                        primaryColor = colors.accent,
                                        secondaryColor = colors.accentSecondary,
                                        modifier = Modifier.fillMaxSize()
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(Color(0xFF0A0A0C)),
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
                                                cornerRadius = 14.dp,
                                                modifier = Modifier
                                                    .sizeIn(maxWidth = 116.dp, maxHeight = 116.dp)
                                                    .fillMaxSize(0.76f)
                                            )
                                        }
                                    }

                                    // Floating badge nestled cleanly at bottom edge of the Kintsugi lacquer frame
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomCenter)
                                            .padding(bottom = 12.dp)
                                            .clip(CircleShape)
                                            .background(Color.Black.copy(alpha = 0.62f))
                                            .border(0.7.dp, Color(0xFFE5B85C).copy(alpha = 0.55f), CircleShape)
                                            .padding(horizontal = 12.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = "金継 · KINTSUGI FFT",
                                            color = Color(0xFFF6DCA2),
                                            fontFamily = TakamuraMonoFont,
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 1.sp,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }
                        }

                        PlayerStageStyle.ARTWORK -> {
                            var heartBurstCount by remember { mutableIntStateOf(0) }
                            var burstLovedState by remember { mutableStateOf(track.isFavorite) }
                            var rippleOriginX by remember { mutableFloatStateOf(0.5f) }
                            var rippleOriginY by remember { mutableFloatStateOf(0.5f) }
                            val view = LocalView.current
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .pointerInput(track.id, track.isFavorite) {
                                        detectTapGestures(
                                            onDoubleTap = { offset ->
                                                view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                                                rippleOriginX = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                                rippleOriginY = (offset.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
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
                                    holographicTiltEnabled = prefs.holographicTiltEnabled,
                                    onJumpToIndex = { viewModel.jumpToQueueIndex(it) }
                                )
                                TouchWavefrontRippleOverlay(
                                    triggerCount = heartBurstCount,
                                    originFractionX = rippleOriginX,
                                    originFractionY = rippleOriginY,
                                    tint = if (burstLovedState) colors.shuRed else colors.accent,
                                    modifier = Modifier.matchParentSize()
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
                queueBookmarks = queueBookmarks,
                onJump = { viewModel.jumpToQueueIndex(it) },
                onRemove = { viewModel.removeFromQueue(it) },
                onMove = { from, to -> viewModel.moveQueueItem(from, to) },
                onClearUpcoming = { viewModel.clearUpcomingQueue() },
                onSaveAsPlaylist = { name -> viewModel.saveCurrentQueueAsPlaylist(name) },
                onSaveBookmark = { name -> viewModel.saveQueueBookmark(name) },
                onRestoreBookmark = { bookmark -> viewModel.restoreQueueBookmark(bookmark) },
                onDeleteBookmark = { id -> viewModel.deleteQueueBookmark(id) }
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
    onShowSignalPath: () -> Unit,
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
                    // Codec Badge -> Opens SignalPathSheet
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(5.dp))
                            .background(if (track.isLossless) colors.emerald.copy(alpha = 0.14f) else colors.subtleSurface)
                            .border(
                                0.6.dp,
                                if (track.isLossless) colors.emerald.copy(alpha = 0.35f) else colors.hairline,
                                RoundedCornerShape(5.dp)
                            )
                            .bouncingClickable(onClick = onShowSignalPath)
                            .padding(horizontal = 7.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = track.codecLabel,
                            color = if (track.isLossless) colors.emerald else colors.textSecondary,
                            fontFamily = TakamuraMonoFont,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false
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

        // Isolated Scrubber + Rolling Timestamps + ±10s Skip + Dedicated Saved A-B Loop Row
        IsolatedScrubberBlock(
            trackId = track.id,
            viewModel = viewModel,
            isPlaying = playback.isPlaying,
            scrubberStyle = prefs.scrubberStyle,
            loopPointAMs = playback.loopPointAMs,
            loopPointBMs = playback.loopPointBMs,
            hasSavedLoop = playback.hasSavedLoop
        )

        // Symmetrical 48dp+ Clean Transport Controls with Expressive Morph Play/Pause Button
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

            ExpressiveMorphPlayButton(
                isPlaying = playback.isPlaying,
                onClick = { viewModel.togglePlayPause() },
                size = 68.dp,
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
    holographicTiltEnabled: Boolean,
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
        HolographicTiltCard(
            enabled = holographicTiltEnabled,
            cornerRadius = 20.dp,
            modifier = Modifier
                .fillMaxWidth(0.90f)
                .aspectRatio(1f)
                .graphicsLayer {
                    scaleX = playScale
                    scaleY = playScale
                }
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
    val latestIndex by rememberUpdatedState(playback.currentIndex)
    val latestQueueSize by rememberUpdatedState(queue.size)

    LaunchedEffect(safeIndex) {
        if (pagerState.currentPage != safeIndex && !pagerState.isScrollInProgress) {
            pagerState.animateScrollToPage(safeIndex)
        }
    }

    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.settledPage }
            .distinctUntilChanged()
            .collect { settled ->
                if (settled != latestIndex && settled in 0 until latestQueueSize) {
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

        HolographicTiltCard(
            enabled = holographicTiltEnabled && isActive,
            cornerRadius = 20.dp,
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
                .prismalSpecularRim(cornerRadius = 20.dp, borderWidth = 1.3.dp)
                .prismalTouchRipple(colors.accent.copy(alpha = 0.55f))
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
    loopPointBMs: Long?,
    hasSavedLoop: Boolean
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

        // Clean Timestamp + 44dp ±10s Skip Row (Never collides with A-B Loop even at LARGE font scale)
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
                        .size(TakamuraTouch.compact)
                        .clip(CircleShape)
                        .bouncingClickable { viewModel.seekByMs(-10_000L) },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Replay10,
                        contentDescription = "Rewind 10 seconds",
                        tint = colors.textSecondary,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(TakamuraTouch.compact)
                        .clip(CircleShape)
                        .bouncingClickable { viewModel.seekByMs(10_000L) },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Forward10,
                        contentDescription = "Forward 10 seconds",
                        tint = colors.textSecondary,
                        modifier = Modifier.size(19.dp)
                    )
                }
                Text(
                    text = formatDuration(progress.durationMs),
                    color = colors.textMuted,
                    fontFamily = TakamuraMonoFont,
                    fontSize = 11.5.sp,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }

        // Dedicated Compact A -> B Loop Readout & Save Loop Pill Row
        androidx.compose.animation.AnimatedVisibility(
            visible = loopPointAMs != null,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            if (loopPointAMs != null) {
                val loopInfo = if (loopPointBMs != null) {
                    "A ${formatDuration(loopPointAMs)} → B ${formatDuration(loopPointBMs)}"
                } else {
                    "A · ${formatDuration(loopPointAMs)} — tap Loop to set B"
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = loopInfo,
                        color = colors.emerald,
                        fontFamily = TakamuraMonoFont,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (loopPointBMs != null) {
                        Spacer(Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(
                                    if (hasSavedLoop) colors.emerald.copy(alpha = 0.18f)
                                    else colors.surfaceElevated
                                )
                                .border(
                                    0.7.dp,
                                    if (hasSavedLoop) colors.emerald.copy(alpha = 0.55f) else colors.hairline,
                                    RoundedCornerShape(6.dp)
                                )
                                .bouncingClickable {
                                    if (hasSavedLoop) viewModel.clearSavedABLoop()
                                    else viewModel.saveCurrentABLoop()
                                }
                                .padding(horizontal = 9.dp, vertical = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (hasSavedLoop) "Saved ✓" else "Save Loop",
                                color = if (hasSavedLoop) colors.emerald else colors.textPrimary,
                                fontFamily = TakamuraMonoFont,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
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
    var showLyricsStudio by remember { mutableStateOf(false) }

    // Pause auto-scroll for 4 seconds whenever the user manually drags the lyrics list
    val isUserDragging by listState.interactionSource.collectIsDraggedAsState()
    var lastUserScrollEndMs by remember { mutableLongStateOf(0L) }
    LaunchedEffect(isUserDragging) {
        if (isUserDragging) {
            lastUserScrollEndMs = Long.MAX_VALUE
        } else if (lastUserScrollEndMs == Long.MAX_VALUE) {
            lastUserScrollEndMs = System.currentTimeMillis()
        }
    }

    val fadeMaskBrush = remember {
        Brush.verticalGradient(
            0.0f to Color.Transparent,
            0.10f to Color.Black,
            0.88f to Color.Black,
            1.0f to Color.Transparent
        )
    }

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
                text = "Place a matching .lrc file next to this track\nor paste & tap-sync lyrics offline.",
                color = colors.textSecondary,
                fontSize = 13.sp,
                textAlign = TextAlign.Center
            )
            if (track != null) {
                Spacer(Modifier.height(16.dp))
                Row(
                    modifier = Modifier
                        .heightIn(min = 44.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(colors.primaryButton)
                        .bouncingClickable { showLyricsStudio = true }
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Icon(Icons.Rounded.Edit, null, tint = colors.onPrimaryButton, modifier = Modifier.size(15.dp))
                    Text(
                        text = "Add / Sync Lyrics",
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
            val now = System.currentTimeMillis()
            val manualPauseActive = isUserDragging ||
                (lastUserScrollEndMs > 0L && (now - lastUserScrollEndMs) < 4_000L)
            if (activeIdx >= 0 && !manualPauseActive) {
                listState.animateScrollToItem((activeIdx - 2).coerceAtLeast(0))
            }
        }

        Column(modifier = Modifier.fillMaxSize()) {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                    .drawWithContent {
                        drawContent()
                        drawRect(brush = fadeMaskBrush, blendMode = BlendMode.DstIn)
                    },
                contentPadding = PaddingValues(vertical = 36.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                itemsIndexed(lyrics, key = { idx, line -> "${idx}_${line.timeMs}" }) { idx, line ->
                    val isActive = idx == activeIdx
                    val textColor by animateColorAsState(
                        targetValue = if (isActive || !playback.isSyncedLyrics) {
                            colors.textPrimary
                        } else {
                            colors.textPrimary.copy(alpha = 0.34f)
                        },
                        animationSpec = spring(stiffness = Spring.StiffnessLow),
                        label = "lyricCol_$idx"
                    )
                    val lyricScale by animateFloatAsState(
                        targetValue = if (isActive && !reducedMotion) 1.07f else 1.0f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        ),
                        label = "lyricScale_$idx"
                    )
                    // Constant fontSize + lineHeight + weight -> ZERO layout jump; GPU-only scale!
                    Text(
                        text = line.text,
                        fontSize = 19.sp,
                        lineHeight = 27.sp,
                        fontWeight = FontWeight.Bold,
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
                            .padding(vertical = 4.dp, horizontal = 2.dp)
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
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
                                modifier = Modifier
                                    .heightIn(min = 36.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .bouncingClickable { viewModel.adjustLyricOffsetMs(-250L) }
                                    .padding(horizontal = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "-0.25s",
                                    color = colors.textSecondary,
                                    fontFamily = TakamuraMonoFont,
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .heightIn(min = 36.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .bouncingClickable { viewModel.resetLyricOffset() }
                                    .padding(horizontal = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "SYNC ${"%+.2f".format(playback.lyricOffsetMs / 1000f)}s",
                                    color = if (playback.lyricOffsetMs == 0L) colors.textMuted else colors.accent,
                                    fontFamily = TakamuraMonoFont,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .heightIn(min = 36.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .bouncingClickable { viewModel.adjustLyricOffsetMs(250L) }
                                    .padding(horizontal = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "+0.25s",
                                    color = colors.textSecondary,
                                    fontFamily = TakamuraMonoFont,
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
                if (track != null) {
                    SumiCard(
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.bouncingClickable { showLyricsStudio = true }
                    ) {
                        Row(
                            modifier = Modifier
                                .heightIn(min = 40.dp)
                                .padding(horizontal = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(Icons.Rounded.Edit, "Sync or edit lyrics", tint = colors.accent, modifier = Modifier.size(14.dp))
                            Text(
                                text = "Sync / Edit",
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

    if (showLyricsStudio && track != null) {
        LyricsSyncStudioSheet(
            track = track,
            isPlaying = playback.isPlaying,
            viewModel = viewModel,
            onDismiss = { showLyricsStudio = false }
        )
    }
}

@Composable
private fun InteractiveQueueStage(
    playback: PlaybackMetaState,
    queueBookmarks: List<QueueBookmark>,
    onJump: (Int) -> Unit,
    onRemove: (Int) -> Unit,
    onMove: (Int, Int) -> Unit,
    onClearUpcoming: () -> Unit,
    onSaveAsPlaylist: (String) -> Unit,
    onSaveBookmark: (String) -> Unit,
    onRestoreBookmark: (QueueBookmark) -> Unit,
    onDeleteBookmark: (Long) -> Unit
) {
    val colors = LocalTakamuraColors.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val queue = playback.queue

    // Inline save bar mode: 0 = hidden, 1 = Save Queue as Playlist, 2 = Save Queue Snapshot
    var inlineSaveMode by remember { mutableIntStateOf(0) }
    var inlineNameDraft by remember { mutableStateOf("") }

    if (queue.isEmpty()) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("Queue is empty", color = colors.textMuted, fontSize = 14.sp)
            if (queueBookmarks.isNotEmpty()) {
                Spacer(Modifier.height(14.dp))
                QueueBookmarkStrip(
                    bookmarks = queueBookmarks,
                    onRestore = onRestoreBookmark,
                    onDelete = onDeleteBookmark
                )
            }
        }
        return
    }

    val remainingMs = remember(queue, playback.currentIndex) {
        val startIdx = playback.currentIndex.coerceIn(0, queue.lastIndex)
        queue.subList(startIdx, queue.size).sumOf { it.durationMs }
    }

    // Stable occurrence keys so duplicate tracks have non-index keys and animateItem() animates swaps cleanly
    val keyedQueue = remember(queue) {
        val counts = HashMap<Long, Int>(queue.size)
        queue.map { track ->
            val occ = counts.getOrDefault(track.id, 0)
            counts[track.id] = occ + 1
            Pair("q_${track.id}_$occ", track)
        }
    }

    val listState = rememberLazyListState()
    var draggedIndex by remember { mutableIntStateOf(-1) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    val latestQueueSize by rememberUpdatedState(queue.size)
    val latestOnMove by rememberUpdatedState(onMove)

    Column(modifier = Modifier.fillMaxSize()) {
        // Queue Meta Line
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "UP NEXT · ${queue.size} · ${formatDuration(remainingMs)}",
                color = colors.textMuted,
                fontFamily = TakamuraMonoFont,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }

        // Scrollable Queue Action Pills (Save Playlist · Snapshot · Clear Up Next)
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            item {
                QueueHeaderActionPill(
                    icon = Icons.AutoMirrored.Rounded.PlaylistAdd,
                    label = "Save Playlist",
                    active = inlineSaveMode == 1,
                    onClick = {
                        if (inlineSaveMode == 1) {
                            inlineSaveMode = 0
                        } else {
                            inlineNameDraft = ""
                            inlineSaveMode = 1
                        }
                    }
                )
            }
            item {
                QueueHeaderActionPill(
                    icon = Icons.Rounded.BookmarkAdd,
                    label = "Snapshot",
                    active = inlineSaveMode == 2,
                    onClick = {
                        if (inlineSaveMode == 2) {
                            inlineSaveMode = 0
                        } else {
                            inlineNameDraft = playback.currentTrack?.title ?: "Session"
                            inlineSaveMode = 2
                        }
                    }
                )
            }
            if (playback.currentIndex in 0 until queue.lastIndex) {
                item {
                    QueueHeaderActionPill(
                        icon = Icons.Rounded.Close,
                        label = "Clear Up Next",
                        active = false,
                        accentOverride = colors.shuRed,
                        onClick = onClearUpcoming
                    )
                }
            }
        }

        // Inline Save Playlist / Queue Snapshot Input Row
        androidx.compose.animation.AnimatedVisibility(
            visible = inlineSaveMode != 0,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = inlineNameDraft,
                    onValueChange = { inlineNameDraft = it },
                    placeholder = {
                        Text(
                            text = if (inlineSaveMode == 1) "Playlist name..." else "Snapshot label...",
                            color = colors.textMuted,
                            fontSize = 12.5.sp
                        )
                    },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.accent,
                        unfocusedBorderColor = colors.hairline,
                        focusedTextColor = colors.textPrimary,
                        unfocusedTextColor = colors.textPrimary,
                        cursorColor = colors.accent
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(colors.primaryButton)
                        .bouncingClickable {
                            val clean = inlineNameDraft.trim()
                            if (inlineSaveMode == 1) {
                                if (clean.isNotEmpty()) {
                                    onSaveAsPlaylist(clean)
                                    inlineSaveMode = 0
                                }
                            } else if (inlineSaveMode == 2) {
                                onSaveBookmark(clean)
                                inlineSaveMode = 0
                            }
                        }
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Save",
                        color = colors.onPrimaryButton,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }

        // Saved Queue Snapshots Horizontal Strip
        if (queueBookmarks.isNotEmpty()) {
            QueueBookmarkStrip(
                bookmarks = queueBookmarks,
                onRestore = onRestoreBookmark,
                onDelete = onDeleteBookmark,
                modifier = Modifier.padding(bottom = 8.dp)
            )
        }

        HairlineDivider()

        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 6.dp, bottom = 10.dp)
        ) {
            itemsIndexed(keyedQueue, key = { _, pair -> pair.first }) { idx, (rowKey, item) ->
                val isCurrent = idx == playback.currentIndex
                val isDragging = idx == draggedIndex
                val currentIdx by rememberUpdatedState(idx)

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .zIndex(if (isDragging) 1f else 0f)
                        .then(if (isDragging) Modifier else Modifier.animateItem())
                        .graphicsLayer {
                            if (isDragging) {
                                translationY = dragOffsetY
                                scaleX = 1.025f
                                scaleY = 1.025f
                            }
                        }
                        .then(
                            if (isDragging) {
                                Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(colors.surfaceElevated)
                                    .border(1.dp, colors.accent.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                            } else {
                                Modifier
                            }
                        )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(if (isCurrent && !isDragging) colors.accent.copy(alpha = 0.08f) else Color.Transparent)
                            .clickable { onJump(currentIdx) }
                            .padding(vertical = 7.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Dedicated 48dp Drag-to-Reorder Handle
                        Box(
                            modifier = Modifier
                                .size(TakamuraTouch.min)
                                .pointerInput(rowKey) {
                                    detectVerticalDragGestures(
                                        onDragStart = {
                                            draggedIndex = currentIdx
                                            dragOffsetY = 0f
                                            view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                                        },
                                        onVerticalDrag = { change, dragAmount ->
                                            change.consume()
                                            if (draggedIndex < 0) return@detectVerticalDragGestures
                                            dragOffsetY += dragAmount
                                            val layoutInfo = listState.layoutInfo
                                            val currentInfo = layoutInfo.visibleItemsInfo
                                                .firstOrNull { it.index == draggedIndex }
                                            if (currentInfo != null) {
                                                val middleY = currentInfo.offset + dragOffsetY + currentInfo.size * 0.5f
                                                val targetItem = layoutInfo.visibleItemsInfo.firstOrNull { candidate ->
                                                    candidate.index != draggedIndex &&
                                                        middleY >= candidate.offset &&
                                                        middleY <= candidate.offset + candidate.size
                                                }
                                                if (targetItem != null && targetItem.index in 0 until latestQueueSize) {
                                                    val from = draggedIndex
                                                    val to = targetItem.index
                                                    val delta = (targetItem.offset - currentInfo.offset).toFloat()
                                                    latestOnMove(from, to)
                                                    draggedIndex = to
                                                    dragOffsetY -= delta
                                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                                } else {
                                                    // Gentle edge auto-scroll while dragging near viewport bounds
                                                    val topEdge = layoutInfo.viewportStartOffset + 56f
                                                    val bottomEdge = layoutInfo.viewportEndOffset - 56f
                                                    val itemTop = currentInfo.offset + dragOffsetY
                                                    val itemBottom = itemTop + currentInfo.size
                                                    if (itemBottom > bottomEdge) {
                                                        scope.launch { listState.scrollBy(14f) }
                                                    } else if (itemTop < topEdge) {
                                                        scope.launch { listState.scrollBy(-14f) }
                                                    }
                                                }
                                            }
                                        },
                                        onDragEnd = {
                                            draggedIndex = -1
                                            dragOffsetY = 0f
                                        },
                                        onDragCancel = {
                                            draggedIndex = -1
                                            dragOffsetY = 0f
                                        }
                                    )
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DragHandle,
                                contentDescription = "Drag to reorder",
                                tint = if (isDragging) colors.accent else colors.textMuted,
                                modifier = Modifier.size(20.dp)
                            )
                        }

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
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color.Black.copy(alpha = 0.58f)),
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
                            Text(
                                text = item.artist,
                                color = colors.textSecondary,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        if (!isCurrent) {
                            Box(
                                modifier = Modifier
                                    .size(TakamuraTouch.compact)
                                    .clip(CircleShape)
                                    .bouncingClickable { onRemove(currentIdx) },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Remove from queue",
                                    tint = colors.textSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                    if (idx < queue.lastIndex && !isDragging) HairlineDivider()
                }
            }
        }
    }
}

@Composable
private fun QueueHeaderActionPill(
    icon: ImageVector,
    label: String,
    active: Boolean,
    accentOverride: Color? = null,
    onClick: () -> Unit
) {
    val colors = LocalTakamuraColors.current
    val tint = accentOverride ?: if (active) colors.onPrimaryButton else colors.textPrimary
    val bg = when {
        active -> colors.primaryButton
        accentOverride != null -> accentOverride.copy(alpha = 0.12f)
        else -> colors.surfaceElevated
    }
    Row(
        modifier = Modifier
            .heightIn(min = 34.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(bg)
            .border(0.7.dp, if (active) colors.primaryButton else colors.hairline, RoundedCornerShape(8.dp))
            .bouncingClickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(14.dp))
        Text(
            text = label,
            color = tint,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
private fun QueueBookmarkStrip(
    bookmarks: List<QueueBookmark>,
    onRestore: (QueueBookmark) -> Unit,
    onDelete: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalTakamuraColors.current
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        items(bookmarks, key = { it.id }) { bookmark ->
            Row(
                modifier = Modifier
                    .heightIn(min = 34.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(colors.accent.copy(alpha = 0.12f))
                    .border(0.7.dp, colors.accent.copy(alpha = 0.42f), RoundedCornerShape(8.dp))
                    .clickable { onRestore(bookmark) }
                    .padding(start = 9.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Bookmarks,
                    contentDescription = null,
                    tint = colors.accent,
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    text = "${bookmark.name} (${bookmark.trackIds.size})",
                    color = colors.textPrimary,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .bouncingClickable { onDelete(bookmark.id) },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Delete snapshot ${bookmark.name}",
                        tint = colors.textMuted,
                        modifier = Modifier.size(13.dp)
                    )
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
            .heightIn(min = 42.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (active) activeColor.copy(alpha = 0.14f) else Color.Transparent)
            .bouncingClickable(scaleDown = 0.94f, onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp),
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
    prefs: UserPrefs = UserPrefs(),
    viewModel: TakamuraViewModel,
    onDismiss: () -> Unit
) {
    val colors = LocalTakamuraColors.current
    val livePrefs by viewModel.prefsState.collectAsStateWithLifecycle()
    val effectivePrefs = if (livePrefs == UserPrefs() && prefs != UserPrefs()) prefs else livePrefs
    val effectiveBalance = effectivePrefs.audioBalance
    val effectiveMono = effectivePrefs.monoDownmix

    val balanceReadout = when {
        abs(effectiveBalance) < 0.03f -> "CENTER"
        effectiveBalance < 0f -> "L ${(abs(effectiveBalance) * 100f).roundToInt()}%"
        else -> "R ${(abs(effectiveBalance) * 100f).roundToInt()}%"
    }

    TakamuraBottomSheet(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "SOUND STUDIO · 音響",
                        color = colors.textMuted,
                        fontFamily = TakamuraMonoFont,
                        fontSize = 10.5.sp,
                        letterSpacing = 1.2.sp,
                        maxLines = 1,
                        softWrap = false
                    )
                    Text(
                        text = "Equalizer & Space",
                        color = colors.textPrimary,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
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
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            softWrap = false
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

            // 3 Studio Rotary Knobs: BASS · SPACE (Virtualizer Stereo Width) · GAIN
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                StudioRotaryKnob(
                    label = "BASS",
                    valueText = "${equalizer.bassBoostStrength / 10}%",
                    fraction = equalizer.bassBoostStrength / 1000f,
                    accentColor = colors.accent,
                    onFractionChange = { viewModel.setBassBoost((it * 1000f).toInt()) },
                    modifier = Modifier.size(98.dp)
                )
                StudioRotaryKnob(
                    label = "WIDTH",
                    valueText = "${equalizer.virtualizerStrength / 10}%",
                    fraction = equalizer.virtualizerStrength / 1000f,
                    accentColor = colors.accentSecondary,
                    onFractionChange = { viewModel.setVirtualizer((it * 1000f).toInt()) },
                    modifier = Modifier.size(98.dp)
                )
                StudioRotaryKnob(
                    label = "GAIN",
                    valueText = "+${"%.1f".format(equalizer.loudnessGainMb / 100f)}dB",
                    fraction = equalizer.loudnessGainMb / 1000f,
                    accentColor = colors.textPrimary,
                    onFractionChange = { viewModel.setLoudnessGain((it * 1000f).toInt()) },
                    modifier = Modifier.size(98.dp)
                )
            }

            // Compact L/R Balance & Mono Downmix Strip
            SumiCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "L/R BALANCE · 定位",
                            color = colors.textMuted,
                            fontFamily = TakamuraMonoFont,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp,
                            maxLines = 1,
                            softWrap = false
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(
                                    if (abs(effectiveBalance) >= 0.03f) colors.accent.copy(alpha = 0.16f)
                                    else colors.subtleSurface
                                )
                                .bouncingClickable { viewModel.setAudioBalance(0f) }
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = balanceReadout,
                                color = if (abs(effectiveBalance) >= 0.03f) colors.accent else colors.textSecondary,
                                fontFamily = TakamuraMonoFont,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "L",
                            color = colors.textMuted,
                            fontFamily = TakamuraMonoFont,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Slider(
                            value = effectiveBalance.coerceIn(-1f, 1f),
                            onValueChange = { raw ->
                                val snapped = if (abs(raw) < 0.06f) 0f else raw
                                viewModel.setAudioBalance(snapped)
                            },
                            valueRange = -1f..1f,
                            colors = SliderDefaults.colors(
                                thumbColor = colors.accent,
                                activeTrackColor = colors.accent,
                                inactiveTrackColor = colors.trackRail
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "R",
                            color = colors.textMuted,
                            fontFamily = TakamuraMonoFont,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    HairlineDivider()

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                            Text(
                                text = "Mono Downmix",
                                color = colors.textPrimary,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Sum stereo channels cleanly for single-ear listening",
                                color = colors.textSecondary,
                                fontSize = 11.5.sp
                            )
                        }
                        TakamuraSwitch(
                            checked = effectiveMono,
                            onCheckedChange = { viewModel.setMonoDownmix(it) }
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "REVERB ROOM · 残響",
                    color = colors.textMuted,
                    fontFamily = TakamuraMonoFont,
                    fontSize = 10.5.sp,
                    letterSpacing = 1.sp,
                    maxLines = 1,
                    softWrap = false
                )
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
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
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
    val latestBands by rememberUpdatedState(bands)
    val latestOnChange by rememberUpdatedState(onBandLevelChange)

    SumiCard(modifier = Modifier.fillMaxWidth().height(168.dp), shape = RoundedCornerShape(14.dp)) {
        Column(modifier = Modifier.fillMaxSize().padding(14.dp)) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .pointerInput(Unit) {
                        detectTapGestures { offset ->
                            val currentBands = latestBands
                            if (currentBands.isEmpty()) return@detectTapGestures
                            val idx = ((offset.x / size.width.coerceAtLeast(1)) * currentBands.size)
                                .toInt()
                                .coerceIn(0, currentBands.lastIndex)
                            val band = currentBands[idx]
                            val frac = 1f - (offset.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                            val mb = (band.minMb + frac * (band.maxMb - band.minMb)).toInt()
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            latestOnChange(band.index, mb)
                        }
                    }
                    .pointerInput(Unit) {
                        detectDragGestures { change, _ ->
                            change.consume()
                            val currentBands = latestBands
                            if (currentBands.isEmpty()) return@detectDragGestures
                            val idx = ((change.position.x / size.width.coerceAtLeast(1)) * currentBands.size)
                                .toInt()
                                .coerceIn(0, currentBands.lastIndex)
                            val band = currentBands[idx]
                            val frac = 1f - (change.position.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                            val mb = (band.minMb + frac * (band.maxMb - band.minMb)).toInt()
                            latestOnChange(band.index, mb)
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
                        Text(
                            text = b.centerFreqLabel,
                            color = colors.textMuted,
                            fontFamily = TakamuraMonoFont,
                            fontSize = 10.sp,
                            maxLines = 1,
                            softWrap = false
                        )
                        val db = b.levelMb / 100f
                        Text(
                            text = if (db >= 0f) "+${"%.0f".format(db)}" else "${"%.0f".format(db)}",
                            color = if (enabled) colors.accent else colors.textMuted,
                            fontFamily = TakamuraMonoFont,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false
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
                .verticalScroll(rememberScrollState())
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
                            .heightIn(min = 44.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) colors.primaryButton else colors.surface)
                            .border(0.7.dp, if (selected) colors.primaryButton else colors.hairline, RoundedCornerShape(10.dp))
                            .bouncingClickable { onSelectSpeed(sp) }
                            .padding(horizontal = 15.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "${"%.2f".format(sp)}×",
                            color = if (selected) colors.onPrimaryButton else colors.textPrimary,
                            fontFamily = TakamuraMonoFont,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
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
    sleepFadeSec: Int,
    sleepShakeToExtend: Boolean,
    onSelectMinutes: (Int) -> Unit,
    onAfterCurrent: () -> Unit,
    onSelectFadeSec: (Int) -> Unit,
    onToggleShakeToExtend: (Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalTakamuraColors.current
    TakamuraBottomSheet(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Sleep Timer · 就寝", color = colors.textPrimary, fontSize = 19.sp, fontWeight = FontWeight.Bold)
            Text(
                text = when {
                    afterCurrent -> "Will fade & pause after the current track."
                    remainingMs > 0L -> "Gentle ${sleepFadeSec}s fade-out in ${formatDuration(remainingMs)}."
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
                            .heightIn(min = 48.dp)
                            .bouncingClickable { onSelectMinutes(min); onDismiss() },
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Box(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "${min}m",
                                color = colors.textPrimary,
                                fontFamily = TakamuraMonoFont,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SumiCard(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .bouncingClickable { onAfterCurrent(); onDismiss() },
                    shape = RoundedCornerShape(10.dp),
                    elevated = true
                ) {
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp, horizontal = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "End of Track",
                            color = colors.textPrimary,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
                if (remainingMs > 0L || afterCurrent) {
                    SumiCard(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .bouncingClickable { onSelectMinutes(0); onDismiss() },
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Box(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp, horizontal = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Turn Off",
                                color = colors.shuRed,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }

            HairlineDivider()

            // Configurable Fade-Out Duration Pills
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "FADE-OUT DURATION · 減衰時間",
                    color = colors.textMuted,
                    fontFamily = TakamuraMonoFont,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp,
                    maxLines = 1,
                    softWrap = false
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(5, 10, 20, 30).forEach { sec ->
                        val selected = sleepFadeSec == sec
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 40.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .background(if (selected) colors.primaryButton else colors.surface)
                                .border(0.7.dp, if (selected) colors.primaryButton else colors.hairline, RoundedCornerShape(9.dp))
                                .bouncingClickable { onSelectFadeSec(sec) }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "${sec}s",
                                color = if (selected) colors.onPrimaryButton else colors.textPrimary,
                                fontFamily = TakamuraMonoFont,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }

            // Shake to Extend (+10m) Switch
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                    Text(
                        text = "Shake to Extend (+10m)",
                        color = colors.textPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = "Gently shake phone while timer is active to add 10 minutes",
                        color = colors.textSecondary,
                        fontSize = 12.sp
                    )
                }
                TakamuraSwitch(
                    checked = sleepShakeToExtend,
                    onCheckedChange = onToggleShakeToExtend
                )
            }

            Spacer(Modifier.height(10.dp))
        }
    }
}

@Composable
fun QuickQueueBottomSheet(
    playback: PlaybackMetaState,
    queueBookmarks: List<QueueBookmark> = emptyList(),
    viewModel: TakamuraViewModel,
    onDismiss: () -> Unit
) {
    val liveBookmarks by remember(viewModel) {
        viewModel.libraryState
            .map { it.queueBookmarks }
            .distinctUntilChanged()
    }.collectAsStateWithLifecycle(initialValue = queueBookmarks)

    val effectiveBookmarks = queueBookmarks.ifEmpty { liveBookmarks }

    TakamuraBottomSheet(onDismiss = onDismiss) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.68f)
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 6.dp)
        ) {
            InteractiveQueueStage(
                playback = playback,
                queueBookmarks = effectiveBookmarks,
                onJump = { idx ->
                    viewModel.jumpToQueueIndex(idx)
                    onDismiss()
                },
                onRemove = { viewModel.removeFromQueue(it) },
                onMove = { from, to -> viewModel.moveQueueItem(from, to) },
                onClearUpcoming = { viewModel.clearUpcomingQueue() },
                onSaveAsPlaylist = { name -> viewModel.saveCurrentQueueAsPlaylist(name) },
                onSaveBookmark = { name -> viewModel.saveQueueBookmark(name) },
                onRestoreBookmark = { bookmark -> viewModel.restoreQueueBookmark(bookmark) },
                onDeleteBookmark = { id -> viewModel.deleteQueueBookmark(id) }
            )
        }
    }
}
