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
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import com.takamura.ui.components.AuroraSilkBackdrop
import com.takamura.ui.components.FloatingMiniPlayer
import com.takamura.ui.components.FloatingSpatialDock
import com.takamura.ui.components.MainTab
import com.takamura.ui.components.PrismaticGlassSurface
import com.takamura.ui.components.TrackOptionsBottomSheet
import com.takamura.ui.screens.albums.AlbumsScreen
import com.takamura.ui.screens.home.HomeScreen
import com.takamura.ui.screens.library.LibraryScreen
import com.takamura.ui.screens.player.NowPlayingSheet
import com.takamura.ui.screens.settings.SettingsScreen
import com.takamura.ui.screens.songs.SongsScreen
import com.takamura.ui.theme.LocalTakamuraColors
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
                amoledBlack = prefs.amoledBlack,
                artworkEngine = viewModel.artworkEngine
            ) {
                TakamuraSpatialRoot(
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
private fun TakamuraSpatialRoot(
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

    // Continuous 0f..1f Spatial Sheet Expansion (0f = Docked Mini-Player, 1f = Fullscreen Now Playing)
    val playerExpansion = remember { Animatable(0f) }
    var predictiveBackShrink by remember { mutableFloatStateOf(0f) }

    // Automatically collapse player sheet if queue becomes empty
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
    val listBottomPadding = if (hasMiniPlayer) 188.dp else 112.dp

    val sheetSpring = spring<Float>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMediumLow
    )

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        val screenHeightPx = with(density) { maxHeight.toPx().coerceAtLeast(1f) }
        val exp = (playerExpansion.value * (1f - predictiveBackShrink * 0.22f)).coerceIn(0f, 1f)

        // LAYER 1: Spatial Background Library Deck (scales down & rounds corners smoothly as Now Playing rises!)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val deckScale = 1f - 0.055f * exp
                    scaleX = deckScale
                    scaleY = deckScale
                    alpha = 1f - 0.28f * exp
                    val cornerPx = 28.dp.toPx() * exp
                    shape = RoundedCornerShape(topStart = cornerPx.toDp(), topEnd = cornerPx.toDp())
                    clip = exp > 0.01f
                }
        ) {
            AuroraSilkBackdrop(
                enabled = prefs.fluidShaderEnabled,
                intensity = if (prefs.amoledBlack) 0.52f else 0.78f,
                animateMotion = playback.isPlaying && exp < 0.85f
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
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "settingsTransition"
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

                            // Floating Mini-Player Capsule + Liquid Mercury Spatial Dock
                            Column(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .fillMaxWidth()
                                    .graphicsLayer {
                                        translationY = exp * 180.dp.toPx()
                                        alpha = (1f - exp * 2.2f).coerceIn(0f, 1f)
                                    },
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                val activeTrack = playback.currentTrack
                                AnimatedVisibility(
                                    visible = activeTrack != null,
                                    enter = slideInVertically(
                                        initialOffsetY = { it },
                                        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy)
                                    ) + fadeIn(),
                                    exit = slideOutVertically(targetOffsetY = { it }) + fadeOut()
                                ) {
                                    if (activeTrack != null) {
                                        MiniPlayerWithIsolatedProgress(
                                            track = activeTrack,
                                            isPlaying = playback.isPlaying,
                                            viewModel = viewModel,
                                            onExpand = {
                                                scope.launch { playerExpansion.animateTo(1f, sheetSpring) }
                                            },
                                            onVerticalDragDelta = { upPx ->
                                                scope.launch {
                                                    val next = (playerExpansion.value + upPx / (screenHeightPx * 0.72f))
                                                        .coerceIn(0f, 1f)
                                                    playerExpansion.snapTo(next)
                                                }
                                            },
                                            onVerticalDragEnd = { vel ->
                                                val target = if (playerExpansion.value > 0.16f || vel < -18f) 1f else 0f
                                                scope.launch { playerExpansion.animateTo(target, sheetSpring) }
                                            }
                                        )
                                    }
                                }

                                val currentPageFrac = pagerState.currentPage + pagerState.currentPageOffsetFraction
                                FloatingSpatialDock(
                                    currentPageFraction = currentPageFrac,
                                    selectedTab = MainTab.entries[pagerState.currentPage],
                                    onSelectTab = { tab ->
                                        scope.launch {
                                            pagerState.animateScrollToPage(
                                                page = tab.ordinal,
                                                animationSpec = spring(
                                                    dampingRatio = Spring.DampingRatioNoBouncy,
                                                    stiffness = Spring.StiffnessMediumLow
                                                )
                                            )
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        // LAYER 2: Continuous 0f..1f Spatial Now Playing Sheet (Zero double-animation jump!)
        if (playback.currentTrack != null && exp > 0.004f) {
            val topCornerDp = 30.dp * (1f - exp)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        translationY = (1f - exp) * screenHeightPx
                        val backScale = 1f - predictiveBackShrink * 0.06f
                        scaleX = backScale
                        scaleY = backScale
                        shape = RoundedCornerShape(topStart = topCornerDp, topEnd = topCornerDp)
                        clip = exp < 0.995f
                    }
            ) {
                NowPlayingSheet(
                    playback = playback,
                    equalizer = equalizer,
                    prefs = prefs,
                    viewModel = viewModel,
                    isFullyOpen = playerExpansion.value > 0.85f,
                    onDragDownDeltaPx = { dy ->
                        scope.launch {
                            val next = (playerExpansion.value - dy / (screenHeightPx * 0.78f))
                                .coerceIn(0f, 1f)
                            playerExpansion.snapTo(next)
                        }
                    },
                    onDragDownEnd = { vel ->
                        val target = if (playerExpansion.value < 0.74f || vel > 22f) 0f else 1f
                        scope.launch { playerExpansion.animateTo(target, sheetSpring) }
                    },
                    onPredictiveBackProgress = { backFrac ->
                        predictiveBackShrink = backFrac
                    },
                    onCollapse = {
                        predictiveBackShrink = 0f
                        scope.launch { playerExpansion.animateTo(0f, sheetSpring) }
                    }
                )
            }
        }
    }

    optionsTrack?.let { tr ->
        TrackOptionsBottomSheet(
            track = tr,
            playlists = library.playlists,
            onDismiss = { optionsTrack = null },
            onPlayNext = { viewModel.playNext(tr) },
            onAddToQueue = { viewModel.addToQueue(tr) },
            onToggleFavorite = { viewModel.toggleFavorite(tr) },
            onAddToPlaylist = { plId -> viewModel.addTrackToPlaylist(plId, tr.id) }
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
private fun PermissionOnboardingStage(onGrantClick: () -> Unit) {
    val colors = LocalTakamuraColors.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        PrismaticGlassSurface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(32.dp),
            elevated = true,
            tintColor = colors.accent
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(30.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Rounded.GraphicEq,
                    contentDescription = null,
                    tint = colors.accent,
                    modifier = Modifier.size(56.dp)
                )
                Spacer(modifier = Modifier.height(18.dp))
                Text(
                    text = "Takamura Hi-Fi",
                    style = MaterialTheme.typography.displaySmall,
                    color = colors.textPrimary
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Grant local audio access to unlock your offline FLAC, WAV, MP3 & M4A library, embedded cover art, and live synced lyrics at 120Hz.",
                    color = colors.textSecondary,
                    fontSize = 14.sp,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(24.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .clip(RoundedCornerShape(26.dp))
                        .background(
                            Brush.horizontalGradient(listOf(colors.accent, colors.accentSecondary))
                        )
                        .clickable(onClick = onGrantClick),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Unlock Offline Library",
                        color = colors.onAccent,
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }
    }
}
