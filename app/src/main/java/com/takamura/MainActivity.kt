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
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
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
import com.takamura.ui.components.AudioInspectorSheet
import com.takamura.ui.components.DockedMiniPlayerBar
import com.takamura.ui.components.MainTab
import com.takamura.ui.components.SumiBottomNavBar
import com.takamura.ui.components.SumiCanvasBackdrop
import com.takamura.ui.components.SumiCard
import com.takamura.ui.components.TrackOptionsBottomSheet
import com.takamura.ui.components.bouncingClickable
import com.takamura.ui.screens.albums.AlbumsScreen
import com.takamura.ui.screens.home.HomeScreen
import com.takamura.ui.screens.library.LibraryScreen
import com.takamura.ui.screens.player.NowPlayingSheet
import com.takamura.ui.screens.settings.SettingsScreen
import com.takamura.ui.screens.songs.SongsScreen
import com.takamura.ui.theme.LocalTakamuraColors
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
            val toast by viewModel.toastMessage.collectAsStateWithLifecycle()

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

            val isLightTheme = prefs.themePreset == com.takamura.domain.model.ThemePreset.WASHI_LIGHT
            LaunchedEffect(isLightTheme) {
                androidx.core.view.WindowCompat.getInsetsController(window, window.decorView).apply {
                    isAppearanceLightStatusBars = isLightTheme
                    isAppearanceLightNavigationBars = isLightTheme
                }
            }

            TakamuraTheme(
                palette = palette,
                themePreset = prefs.themePreset,
                amoledBlack = prefs.amoledBlack,
                artworkEngine = viewModel.artworkEngine
            ) {
                TakamuraSumiRoot(
                    library = library,
                    playback = playback,
                    equalizer = equalizer,
                    prefs = prefs,
                    toastMessage = toast,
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
            intent.data?.let { uri -> viewModel.playExternalUri(uri) }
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
private fun TakamuraSumiRoot(
    library: LibraryUiState,
    playback: PlaybackMetaState,
    equalizer: EqualizerState,
    prefs: UserPrefs,
    toastMessage: String?,
    viewModel: TakamuraViewModel
) {
    val colors = LocalTakamuraColors.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    val pagerState = rememberPagerState(initialPage = 0, pageCount = { MainTab.entries.size })

    var showSettings by remember { mutableStateOf(false) }
    var optionsContext by remember { mutableStateOf<Pair<Track, Long?>?>(null) }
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
    val listBottomPadding = if (hasMiniPlayer) 144.dp else 82.dp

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

        // LAYER 1: Crisp Sumi Library Deck
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val deckScale = 1f - 0.045f * exp
                    scaleX = deckScale
                    scaleY = deckScale
                    alpha = 1f - 0.30f * exp
                    val cornerPx = 22.dp.toPx() * exp
                    shape = RoundedCornerShape(topStart = cornerPx.toDp(), topEnd = cornerPx.toDp())
                    clip = exp > 0.01f
                }
        ) {
            SumiCanvasBackdrop(
                glowColor = colors.glow,
                enabled = false,
                intensity = 0f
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
                            (fadeIn() + slideInVertically { it / 18 }) togetherWith fadeOut()
                        } else {
                            fadeIn() togetherWith (fadeOut() + slideOutVertically { it / 18 })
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
                                        onTrackMore = { optionsContext = it to null },
                                        onPlayNext = { viewModel.playNext(it) },
                                        onToggleFavorite = { viewModel.toggleFavorite(it) },
                                        onOpenSearch = {
                                            scope.launch { pagerState.animateScrollToPage(MainTab.entries.indexOf(MainTab.SONGS)) }
                                        },
                                        onOpenSettings = { showSettings = true }
                                    )

                                    MainTab.SONGS -> SongsScreen(
                                        library = library,
                                        playback = playback,
                                        bottomPadding = listBottomPadding,
                                        onSearchChange = { viewModel.setSearchQuery(it) },
                                        onSortChange = { viewModel.setSortOrder(it) },
                                        onPlayTrack = { list, idx, shuf -> viewModel.playTracks(list, idx, shuf) },
                                        onTrackMore = { optionsContext = it to null },
                                        onPlayNext = { viewModel.playNext(it) },
                                        onToggleFavorite = { viewModel.toggleFavorite(it) }
                                    )

                                    MainTab.ALBUMS -> AlbumsScreen(
                                        library = library,
                                        playback = playback,
                                        bottomPadding = listBottomPadding,
                                        onPlayTracks = { list, idx, shuf -> viewModel.playTracks(list, idx, shuf) },
                                        onTrackMore = { optionsContext = it to null },
                                        onPlayNext = { viewModel.playNext(it) },
                                        onToggleFavorite = { viewModel.toggleFavorite(it) }
                                    )

                                    MainTab.LIBRARY -> LibraryScreen(
                                        library = library,
                                        playback = playback,
                                        bottomPadding = listBottomPadding,
                                        onPlayTracks = { list, idx, shuf -> viewModel.playTracks(list, idx, shuf) },
                                        onTrackMore = { track, plId -> optionsContext = track to plId },
                                        onPlayNext = { viewModel.playNext(it) },
                                        onToggleFavorite = { viewModel.toggleFavorite(it) },
                                        onCreatePlaylist = { viewModel.createPlaylist(it) },
                                        onRenamePlaylist = { id, name -> viewModel.renamePlaylist(id, name) },
                                        onDeletePlaylist = { viewModel.deletePlaylist(it) },
                                        onExportPlaylistM3u = { name, list -> viewModel.exportPlaylistM3u(name, list) },
                                        onHideFolder = { viewModel.toggleExcludedFolder(it) }
                                    )
                                }
                            }

                            // Clean Docked Mini-Player + Edge-to-Edge Navigation Bar
                            Column(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .fillMaxWidth()
                                    .graphicsLayer {
                                        translationY = exp * 160f
                                        alpha = (1f - exp * 1.9f).coerceIn(0f, 1f)
                                    }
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

                                SumiBottomNavBar(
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

        // LAYER 2: Continuous Stacked-Deck Now Playing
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
                onPredictiveBackProgress = { p -> predictiveBackShrink = p },
                onCollapse = {
                    scope.launch { playerExpansion.animateTo(0f, sheetSpring) }
                },
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        translationY = (1f - exp) * screenHeightPx
                        val s = 1f - predictiveBackShrink * 0.05f
                        scaleX = s
                        scaleY = s
                        val topCornerPx = (24.dp.toPx() * (1f - exp) + 22.dp.toPx() * predictiveBackShrink)
                        shape = RoundedCornerShape(topStart = topCornerPx.toDp(), topEnd = topCornerPx.toDp())
                        clip = topCornerPx > 1f
                    }
            )
        }

        // Crisp Minimal Status Notice Pill
        androidx.compose.animation.AnimatedVisibility(
            visible = toastMessage != null,
            enter = fadeIn() + slideInVertically { -it },
            exit = fadeOut() + slideOutVertically { -it },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 12.dp)
        ) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(colors.surfaceElevated)
                    .border(0.6.dp, colors.hairline, RoundedCornerShape(50))
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(Modifier.size(6.dp).clip(CircleShape).background(colors.accent))
                Text(
                    text = toastMessage ?: "",
                    color = colors.textPrimary,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }

    // Track Options Modal
    optionsContext?.let { (selected, playlistContextId) ->
        val liveTrack = library.allTracks.firstOrNull { it.id == selected.id } ?: selected
        TrackOptionsBottomSheet(
            track = liveTrack,
            playlists = library.playlists,
            onDismiss = { optionsContext = null },
            onPlayNow = {
                val idx = library.allTracks.indexOfFirst { it.id == liveTrack.id }.coerceAtLeast(0)
                viewModel.playTracks(library.allTracks.ifEmpty { listOf(liveTrack) }, idx, false)
            },
            onPlayNext = { viewModel.playNext(liveTrack) },
            onAddToQueue = { viewModel.addToQueue(liveTrack) },
            onToggleFavorite = { viewModel.toggleFavorite(liveTrack) },
            onInspectAudio = { inspectorTrack = liveTrack },
            onAddToPlaylist = { plId -> viewModel.addTrackToPlaylist(plId, liveTrack.id) },
            onCreatePlaylistAndAdd = { name -> viewModel.createPlaylistAndAddTrack(name, liveTrack.id) },
            onRemoveFromCurrentPlaylist = playlistContextId?.let { plId ->
                { viewModel.removeTrackFromPlaylist(plId, liveTrack.id) }
            }
        )
    }

    // Audio Signal Inspector Modal
    inspectorTrack?.let { selected ->
        AudioInspectorSheet(track = selected, onDismiss = { inspectorTrack = null })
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
    DockedMiniPlayerBar(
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
        SumiCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            elevated = true
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(14.dp)
                        .clip(CircleShape)
                        .background(colors.accent)
                )
                Spacer(Modifier.height(16.dp))
                Text(
                    text = "TAKAMURA · 音楽",
                    color = colors.textMuted,
                    fontFamily = TakamuraMonoFont,
                    fontSize = 11.sp,
                    letterSpacing = 1.6.sp
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Offline Hi-Fi Player",
                    color = colors.textPrimary,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.5).sp
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "Grant audio library access so Takamura can index your local FLAC, WAV, MP3, and OPUS files.",
                    color = colors.textSecondary,
                    fontSize = 13.5.sp,
                    lineHeight = 20.sp,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(24.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.primaryButton)
                        .bouncingClickable(onClick = onGrantClick),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Allow Audio Access",
                        color = colors.onPrimaryButton,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
