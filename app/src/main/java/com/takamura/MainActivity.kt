package com.takamura

import android.Manifest
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.takamura.domain.model.EqualizerState
import com.takamura.domain.model.PlaybackMetaState
import com.takamura.domain.model.Track
import com.takamura.domain.model.UserPrefs
import com.takamura.ui.LibraryUiState
import com.takamura.ui.TakamuraViewModel
import com.takamura.ui.components.AtmosphericArtworkBackdrop
import com.takamura.ui.components.AudioInspectorSheet
import com.takamura.ui.components.FloatingMiniPlayer
import com.takamura.ui.components.FloatingSpatialDock
import com.takamura.ui.components.MainTab
import com.takamura.ui.components.TactileSurface
import com.takamura.ui.components.TrackOptionsBottomSheet
import com.takamura.ui.components.bouncingClickable
import com.takamura.ui.screens.albums.AlbumsScreen
import com.takamura.ui.screens.home.HomeScreen
import com.takamura.ui.screens.library.LibraryScreen
import com.takamura.ui.screens.player.NowPlayingSheet
import com.takamura.ui.screens.settings.SettingsScreen
import com.takamura.ui.screens.songs.SongsScreen
import com.takamura.ui.theme.LocalTakamuraColors
import com.takamura.ui.theme.TakamuraDisplayFont
import com.takamura.ui.theme.TakamuraMonoFont
import com.takamura.ui.theme.TakamuraTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val viewModel: TakamuraViewModel by viewModels {
        TakamuraViewModel.Factory((application as TakamuraApp).container)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        preferHighRefreshRate()
        handleIncomingAudioIntent(intent)

        setContent {
            val library by viewModel.libraryState.collectAsStateWithLifecycle()
            val playback by viewModel.playbackState.collectAsStateWithLifecycle()
            val equalizer by viewModel.equalizerState.collectAsStateWithLifecycle()
            val palette by viewModel.paletteState.collectAsStateWithLifecycle()
            val prefs by viewModel.prefsState.collectAsStateWithLifecycle()

            val lifecycleOwner = LocalLifecycleOwner.current
            DisposableEffect(lifecycleOwner) {
                val obs = LifecycleEventObserver { _, event ->
                    if (event == Lifecycle.Event.ON_RESUME) {
                        viewModel.checkPermissionOnResume()
                    }
                }
                lifecycleOwner.lifecycle.addObserver(obs)
                onDispose { lifecycleOwner.lifecycle.removeObserver(obs) }
            }

            TakamuraTheme(
                palette = palette,
                themePreset = prefs.themePreset,
                amoledBlack = prefs.amoledBlack,
                artworkEngine = viewModel.artworkEngine
            ) {
                TakamuraKissaRoot(
                    library = library,
                    playback = playback,
                    equalizer = equalizer,
                    prefs = prefs,
                    viewModel = viewModel
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingAudioIntent(intent)
    }

    private fun handleIncomingAudioIntent(intent: Intent?) {
        if (intent?.action == Intent.ACTION_VIEW) {
            intent.data?.let { uri ->
                viewModel.playExternalUri(uri)
            }
        }
    }

    private fun preferHighRefreshRate() {
        runCatching {
            val currentDisplay = display ?: return
            val currentMode = currentDisplay.mode
            val bestMode = currentDisplay.supportedModes
                .filter {
                    it.physicalWidth == currentMode.physicalWidth &&
                        it.physicalHeight == currentMode.physicalHeight
                }
                .maxByOrNull { it.refreshRate }
            if (bestMode != null && bestMode.refreshRate > currentMode.refreshRate) {
                val attrs = window.attributes
                attrs.preferredDisplayModeId = bestMode.modeId
                window.attributes = attrs
            }
        }
    }
}

@Composable
private fun TakamuraKissaRoot(
    library: LibraryUiState,
    playback: PlaybackMetaState,
    equalizer: EqualizerState,
    prefs: UserPrefs,
    viewModel: TakamuraViewModel
) {
    val colors = LocalTakamuraColors.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    val pagerState = rememberPagerState(
        initialPage = 0,
        pageCount = { MainTab.entries.size }
    )

    var showSettings by remember { mutableStateOf(false) }
    var optionsTrack by remember { mutableStateOf<Track?>(null) }
    var inspectorTrack by remember { mutableStateOf<Track?>(null) }

    val playerExpansion = remember { Animatable(0f) }
    var predictiveBackShrink by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(playback.currentTrack == null) {
        if (playback.currentTrack == null && playerExpansion.value > 0f) {
            playerExpansion.snapTo(0f)
        }
    }

    val permLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        viewModel.manualRescan()
    }

    val hasMiniPlayer = playback.currentTrack != null
    val listBottomPadding = if (hasMiniPlayer) 166.dp else 100.dp

    val sheetSpring = spring<Float>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMediumLow
    )

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        val screenHeightPx = with(density) { maxHeight.toPx().coerceAtLeast(1f) }
        val exp = (playerExpansion.value * (1f - predictiveBackShrink * 0.22f)).coerceIn(0f, 1f)

        // LAYER 1: Spatial Library Deck (scales down & rounds smoothly as Now Playing rises)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val deckScale = 1f - 0.055f * exp
                    scaleX = deckScale
                    scaleY = deckScale
                    alpha = 1f - 0.30f * exp
                    val cornerPx = 28.dp.toPx() * exp
                    shape = RoundedCornerShape(topStart = cornerPx.toDp(), topEnd = cornerPx.toDp())
                    clip = exp > 0.01f
                }
        ) {
            AtmosphericArtworkBackdrop(
                track = playback.currentTrack,
                enabled = prefs.fluidShaderEnabled,
                intensity = if (prefs.amoledBlack) 0.36f else 0.58f,
                animateMotion = playback.isPlaying && exp < 0.85f,
                darkScrimStrength = if (prefs.amoledBlack) 0.84f else 0.72f
            )

            if (!library.hasAudioPermission) {
                PermissionOnboardingStage(
                    onGrantClick = {
                        permLauncher.launch(
                            arrayOf(
                                Manifest.permission.READ_MEDIA_AUDIO,
                                Manifest.permission.POST_NOTIFICATIONS
                            )
                        )
                    }
                )
            } else {
                AnimatedContent(
                    targetState = showSettings,
                    transitionSpec = {
                        if (targetState) {
                            (fadeIn() + slideInVertically { it / 16 }) togetherWith fadeOut()
                        } else {
                            fadeIn() togetherWith (fadeOut() + slideOutVertically { it / 16 })
                        }
                    },
                    label = "rootSettingsSwitch"
                ) { inSettings ->
                    if (inSettings) {
                        SettingsScreen(
                            library = library,
                            prefs = prefs,
                            viewModel = viewModel,
                            onBack = { showSettings = false }
                        )
                    } else {
                        Box(modifier = Modifier.fillMaxSize()) {
                            HorizontalPager(
                                state = pagerState,
                                beyondViewportPageCount = 1,
                                modifier = Modifier.fillMaxSize()
                            ) { page ->
                                when (MainTab.entries[page]) {
                                    MainTab.HOME -> HomeScreen(
                                        library = library,
                                        playback = playback,
                                        bottomPadding = listBottomPadding,
                                        onShuffleAll = { viewModel.shuffleAll() },
                                        onPlayTrackList = { list, idx, shuf -> viewModel.playTracks(list, idx, shuf) },
                                        onTrackMore = { optionsTrack = it },
                                        onPlayNext = { viewModel.playNext(it) },
                                        onToggleFavorite = { viewModel.toggleFavorite(it) },
                                        onOpenSettings = { showSettings = true }
                                    )

                                    MainTab.SONGS -> SongsScreen(
                                        library = library,
                                        playback = playback,
                                        bottomPadding = listBottomPadding,
                                        onSearchChange = { viewModel.setSearchQuery(it) },
                                        onSortChange = { viewModel.setSortOrder(it) },
                                        onPlayTrack = { list, idx, shuf -> viewModel.playTracks(list, idx, shuf) },
                                        onTrackMore = { optionsTrack = it },
                                        onPlayNext = { viewModel.playNext(it) },
                                        onToggleFavorite = { viewModel.toggleFavorite(it) }
                                    )

                                    MainTab.ALBUMS -> AlbumsScreen(
                                        library = library,
                                        playback = playback,
                                        bottomPadding = listBottomPadding,
                                        onPlayTracks = { list, idx, shuf -> viewModel.playTracks(list, idx, shuf) },
                                        onTrackMore = { optionsTrack = it },
                                        onPlayNext = { viewModel.playNext(it) },
                                        onToggleFavorite = { viewModel.toggleFavorite(it) }
                                    )

                                    MainTab.LIBRARY -> LibraryScreen(
                                        library = library,
                                        playback = playback,
                                        bottomPadding = listBottomPadding,
                                        onPlayTracks = { list, idx, shuf -> viewModel.playTracks(list, idx, shuf) },
                                        onTrackMore = { optionsTrack = it },
                                        onPlayNext = { viewModel.playNext(it) },
                                        onToggleFavorite = { viewModel.toggleFavorite(it) },
                                        onCreatePlaylist = { viewModel.createPlaylist(it) },
                                        onDeletePlaylist = { viewModel.deletePlaylist(it) }
                                    )
                                }
                            }

                            // Soft bottom atmospheric fade veil so scrolling content melts gently behind the floating dock
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .fillMaxWidth()
                                    .height(if (hasMiniPlayer) 172.dp else 108.dp)
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(
                                                Color.Transparent,
                                                colors.backgroundDeep.copy(alpha = 0.86f),
                                                colors.backgroundDeep
                                            )
                                        )
                                    )
                            )

                            // Slim Floating Mini-Player + Compact Acoustic Dock
                            Column(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .fillMaxWidth()
                                    .graphicsLayer {
                                        translationY = exp * 190f
                                        alpha = (1f - exp * 1.9f).coerceIn(0f, 1f)
                                    },
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                val currentTrack = playback.currentTrack
                                if (currentTrack != null) {
                                    MiniPlayerWithIsolatedProgress(
                                        track = currentTrack,
                                        isPlaying = playback.isPlaying,
                                        viewModel = viewModel,
                                        onExpand = {
                                            scope.launch { playerExpansion.animateTo(1f, sheetSpring) }
                                        },
                                        onVerticalDragDelta = { upPx ->
                                            scope.launch {
                                                val next = (playerExpansion.value + upPx / screenHeightPx).coerceIn(0f, 1f)
                                                playerExpansion.snapTo(next)
                                            }
                                        },
                                        onVerticalDragEnd = { vel ->
                                            scope.launch {
                                                val open = playerExpansion.value > 0.16f || vel < -14f
                                                playerExpansion.animateTo(if (open) 1f else 0f, sheetSpring)
                                            }
                                        }
                                    )
                                }

                                FloatingSpatialDock(
                                    selectedTab = MainTab.entries[pagerState.currentPage],
                                    onSelectTab = { tab ->
                                        scope.launch {
                                            pagerState.animateScrollToPage(MainTab.entries.indexOf(tab))
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        // LAYER 2: Continuous Stacked-Deck Now Playing Sanctuary
        if (playback.currentTrack != null && exp > 0.002f) {
            NowPlayingSheet(
                playback = playback,
                equalizer = equalizer,
                prefs = prefs,
                viewModel = viewModel,
                isFullyOpen = playerExpansion.value > 0.5f,
                onDragDownDeltaPx = { downPx ->
                    scope.launch {
                        val next = (playerExpansion.value - downPx / screenHeightPx).coerceIn(0f, 1f)
                        playerExpansion.snapTo(next)
                    }
                },
                onDragDownEnd = { vel ->
                    scope.launch {
                        val stayOpen = playerExpansion.value > 0.72f && vel < 16f
                        playerExpansion.animateTo(if (stayOpen) 1f else 0f, sheetSpring)
                    }
                },
                onPredictiveBackProgress = { p ->
                    predictiveBackShrink = p
                },
                onCollapse = {
                    scope.launch { playerExpansion.animateTo(0f, sheetSpring) }
                },
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        translationY = (1f - exp) * screenHeightPx
                        val s = 1f - predictiveBackShrink * 0.06f
                        scaleX = s
                        scaleY = s
                        val topCornerPx = (32.dp.toPx() * (1f - exp) + 28.dp.toPx() * predictiveBackShrink)
                        shape = RoundedCornerShape(topStart = topCornerPx.toDp(), topEnd = topCornerPx.toDp())
                        clip = topCornerPx > 1f
                    }
            )
        }
    }

    // Track Options Modal
    optionsTrack?.let { selected ->
        val liveTrack = library.allTracks.firstOrNull { it.id == selected.id } ?: selected
        TrackOptionsBottomSheet(
            track = liveTrack,
            playlists = library.playlists,
            onDismiss = { optionsTrack = null },
            onPlayNow = {
                val idx = library.allTracks.indexOfFirst { it.id == liveTrack.id }.coerceAtLeast(0)
                viewModel.playTracks(library.allTracks.ifEmpty { listOf(liveTrack) }, idx, false)
            },
            onPlayNext = { viewModel.playNext(liveTrack) },
            onAddToQueue = { viewModel.addToQueue(liveTrack) },
            onToggleFavorite = { viewModel.toggleFavorite(liveTrack) },
            onInspectAudio = { inspectorTrack = liveTrack },
            onAddToPlaylist = { plId -> viewModel.addTrackToPlaylist(plId, liveTrack.id) },
            onCreatePlaylistAndAdd = { name -> viewModel.createPlaylist(name) }
        )
    }

    // Audio Signal & File Telemetry Inspector Modal
    inspectorTrack?.let { selected ->
        AudioInspectorSheet(
            track = selected,
            onDismiss = { inspectorTrack = null }
        )
    }
}

@Composable
private fun MiniPlayerWithIsolatedProgress(
    track: Track,
    isPlaying: Boolean,
    viewModel: TakamuraViewModel,
    onExpand: () -> Unit,
    onVerticalDragDelta: (Float) -> Unit,
    onVerticalDragEnd: (Float) -> Unit
) {
    val progress by viewModel.progressState.collectAsStateWithLifecycle()
    FloatingMiniPlayer(
        track = track,
        isPlaying = isPlaying,
        progressProvider = { progress.fraction },
        onExpand = onExpand,
        onVerticalDragDelta = onVerticalDragDelta,
        onVerticalDragEnd = onVerticalDragEnd,
        onTogglePlay = { viewModel.togglePlayPause() },
        onSkipNext = { viewModel.skipNext() },
        onSkipPrev = { viewModel.skipPrevious() }
    )
}

@Composable
private fun PermissionOnboardingStage(
    onGrantClick: () -> Unit
) {
    val colors = LocalTakamuraColors.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(28.dp),
        contentAlignment = Alignment.Center
    ) {
        TactileSurface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(32.dp),
            elevated = true,
            tintColor = colors.accent
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(listOf(colors.accent, colors.accentSecondary))
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.GraphicEq,
                        contentDescription = null,
                        tint = colors.onAccent,
                        modifier = Modifier.size(36.dp)
                    )
                }
                Spacer(modifier = Modifier.height(22.dp))
                Text(
                    text = "KISSA EDITION",
                    color = colors.accent,
                    fontFamily = TakamuraMonoFont,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.8.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Takamura",
                    fontFamily = TakamuraDisplayFont,
                    fontStyle = FontStyle.Italic,
                    fontSize = 44.sp,
                    color = colors.textPrimary
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "An intimate offline Hi-Fi listening room built for your local FLAC, WAV, MP3, and OPUS collection.",
                    color = colors.textSecondary,
                    fontSize = 14.sp,
                    lineHeight = 21.sp,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(28.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .clip(RoundedCornerShape(50))
                        .background(colors.accent)
                        .bouncingClickable(scaleDown = 0.95f, onClick = onGrantClick),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Enter Listening Room",
                        color = colors.onAccent,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
