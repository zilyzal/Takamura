package com.takamura

import android.Manifest
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.takamura.domain.model.EqualizerState
import com.takamura.domain.model.PlaybackMetaState
import com.takamura.domain.model.ThemePreset
import com.takamura.domain.model.Track
import com.takamura.domain.model.UserPrefs
import com.takamura.ui.LibraryUiState
import com.takamura.ui.TakamuraViewModel
import com.takamura.ui.components.AudioInspectorSheet
import com.takamura.ui.components.HibikiFloatingIsland
import com.takamura.ui.components.HibikiSpace
import com.takamura.ui.components.HibikiTopBar
import com.takamura.ui.components.ShojiNavigationDrawer
import com.takamura.ui.components.SumiCanvasBackdrop
import com.takamura.ui.components.SumiCard
import com.takamura.ui.components.TrackOptionsBottomSheet
import com.takamura.ui.components.bouncingClickable
import com.takamura.ui.motion.prismalSpecularRim
import com.takamura.ui.screens.albums.AlbumsScreen
import com.takamura.ui.screens.home.HomeScreen
import com.takamura.ui.screens.player.NowPlayingSheet
import com.takamura.ui.screens.player.SoundStudioBottomSheet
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

            val isLightTheme = prefs.themePreset == ThemePreset.WASHI_LIGHT
            LaunchedEffect(isLightTheme) {
                WindowCompat.getInsetsController(window, window.decorView).apply {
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
                TakamuraHibikiRoot(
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
private fun TakamuraHibikiRoot(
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

    var selectedSpaceName by rememberSaveable { mutableStateOf(HibikiSpace.STAGE.name) }
    val selectedSpace = remember(selectedSpaceName) {
        HibikiSpace.entries.firstOrNull { it.name == selectedSpaceName } ?: HibikiSpace.STAGE
    }

    var isDrawerOpen by remember { mutableStateOf(false) }
    var isSearchActive by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var showSoundStudio by remember { mutableStateOf(false) }
    var optionsContext by remember { mutableStateOf<Pair<Track, Long?>?>(null) }
    var inspectorTrack by remember { mutableStateOf<Track?>(null) }

    val playerExpansion = remember { Animatable(0f) }
    var predictiveBackShrink by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(playback.currentTrack == null) {
        if (playback.currentTrack == null && playerExpansion.value > 0f) {
            playerExpansion.snapTo(0f)
        }
    }

    BackHandler(enabled = isDrawerOpen) {
        isDrawerOpen = false
    }

    BackHandler(enabled = isSearchActive && !isDrawerOpen && !showSettings && playerExpansion.value < 0.2f) {
        isSearchActive = false
        viewModel.setSearchQuery("")
    }

    val permLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        viewModel.manualRescan()
    }

    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val contentTopPadding = statusTop + 72.dp
    val hasMiniIsland = playback.currentTrack != null
    val contentBottomPadding = navBottom + if (hasMiniIsland) 108.dp else 28.dp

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

        // LAYER 1: Hibiki Main Spatial Workspace
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val deckScale = 1f - 0.045f * exp
                    scaleX = deckScale
                    scaleY = deckScale
                    alpha = 1f - 0.30f * exp
                    val cornerPx = 24.dp.toPx() * exp
                    shape = RoundedCornerShape(topStart = cornerPx.toDp(), topEnd = cornerPx.toDp())
                    clip = exp > 0.01f
                }
        ) {
            SumiCanvasBackdrop(
                glowColor = colors.glow,
                enabled = prefs.fluidShaderEnabled && playback.currentTrack != null,
                intensity = 0.16f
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
                            (fadeIn(tween(220)) + slideInVertically { it / 16 }) togetherWith fadeOut(tween(150))
                        } else {
                            fadeIn(tween(180)) togetherWith (fadeOut(tween(180)) + slideOutVertically { it / 16 })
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
                            // Directional AnimatedContent between the 3 Hibiki Spaces
                            // (Eliminates HorizontalPager gesture conflict with 3D carousel & dual-swipe rows!)
                            AnimatedContent(
                                targetState = selectedSpace,
                                transitionSpec = {
                                    val dir = if (targetState.ordinal >= initialState.ordinal) 1 else -1
                                    (slideInHorizontally(
                                        animationSpec = spring(
                                            dampingRatio = Spring.DampingRatioNoBouncy,
                                            stiffness = Spring.StiffnessMediumLow
                                        )
                                    ) { fullW -> (fullW * 0.18f * dir).toInt() } + fadeIn(tween(220))) togetherWith
                                        (slideOutHorizontally(tween(170)) { fullW -> (-fullW * 0.12f * dir).toInt() } + fadeOut(tween(150)))
                                },
                                label = "hibikiSpaceSwitch",
                                modifier = Modifier.fillMaxSize()
                            ) { space ->
                                when (space) {
                                    HibikiSpace.STAGE -> HomeScreen(
                                        library = library,
                                        playback = playback,
                                        topPadding = contentTopPadding,
                                        bottomPadding = contentBottomPadding,
                                        onShuffleAll = { viewModel.shuffleAll() },
                                        onPlayTrackList = { list, idx, shuf -> viewModel.playTracks(list, idx, shuf) },
                                        onTrackMore = { optionsContext = it to null },
                                        onPlayNext = { viewModel.playNext(it) },
                                        onToggleFavorite = { viewModel.toggleFavorite(it) },
                                        onOpenSoundStudio = { showSoundStudio = true },
                                        onOpenCrate = { selectedSpaceName = HibikiSpace.CRATE.name }
                                    )

                                    HibikiSpace.CRATE -> AlbumsScreen(
                                        library = library,
                                        playback = playback,
                                        topPadding = contentTopPadding,
                                        bottomPadding = contentBottomPadding,
                                        onPlayTracks = { list, idx, shuf -> viewModel.playTracks(list, idx, shuf) },
                                        onTrackMore = { track, plId -> optionsContext = track to plId },
                                        onPlayNext = { viewModel.playNext(it) },
                                        onToggleFavorite = { viewModel.toggleFavorite(it) },
                                        onCreatePlaylist = { viewModel.createPlaylist(it) },
                                        onRenamePlaylist = { id, name -> viewModel.renamePlaylist(id, name) },
                                        onDeletePlaylist = { viewModel.deletePlaylist(it) },
                                        onExportPlaylistM3u = { name, list -> viewModel.exportPlaylistM3u(name, list) }
                                    )

                                    HibikiSpace.INDEX -> SongsScreen(
                                        library = library,
                                        playback = playback,
                                        topPadding = contentTopPadding,
                                        bottomPadding = contentBottomPadding,
                                        onSortChange = { viewModel.setSortOrder(it) },
                                        onPlayTrack = { list, idx, shuf -> viewModel.playTracks(list, idx, shuf) },
                                        onTrackMore = { optionsContext = it to null },
                                        onPlayNext = { viewModel.playNext(it) },
                                        onToggleFavorite = { viewModel.toggleFavorite(it) },
                                        onHideFolder = { viewModel.toggleExcludedFolder(it) }
                                    )
                                }
                            }

                            // Floating Liquid-Glass Top Chrome (Shoji Menu + 3-Space Pill + Morphing Search)
                            HibikiTopBar(
                                selectedSpace = selectedSpace,
                                isDrawerOpen = isDrawerOpen,
                                isSearchActive = isSearchActive,
                                searchQuery = library.searchQuery,
                                onToggleDrawer = { isDrawerOpen = !isDrawerOpen },
                                onSelectSpace = { space ->
                                    selectedSpaceName = space.name
                                },
                                onToggleSearch = { active ->
                                    isSearchActive = active
                                    if (active) {
                                        selectedSpaceName = HibikiSpace.INDEX.name
                                    } else {
                                        viewModel.setSearchQuery("")
                                    }
                                },
                                onSearchQueryChange = { q ->
                                    viewModel.setSearchQuery(q)
                                    if (selectedSpace != HibikiSpace.INDEX) {
                                        selectedSpaceName = HibikiSpace.INDEX.name
                                    }
                                },
                                modifier = Modifier.align(Alignment.TopCenter)
                            )

                            // Floating Liquid-Glass Now Playing Island (Zero Bottom Nav Bar!)
                            val currentTrack = playback.currentTrack
                            if (currentTrack != null) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .fillMaxWidth()
                                        .graphicsLayer {
                                            translationY = exp * 180f
                                            alpha = (1f - exp * 1.85f).coerceIn(0f, 1f)
                                        }
                                ) {
                                    FloatingIslandWithIsolatedProgress(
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
                            }

                            // Slide-Out Japanese Shoji Navigation Drawer
                            ShojiNavigationDrawer(
                                visible = isDrawerOpen,
                                selectedSpace = selectedSpace,
                                library = library,
                                currentTheme = prefs.themePreset,
                                eqEnabled = equalizer.enabled,
                                onDismiss = { isDrawerOpen = false },
                                onSelectSpace = { space -> selectedSpaceName = space.name },
                                onOpenSoundStudio = { showSoundStudio = true },
                                onOpenSettings = { showSettings = true },
                                onSelectTheme = { viewModel.setThemePreset(it) },
                                onRescan = { viewModel.manualRescan() }
                            )
                        }
                    }
                }
            }
        }

        // LAYER 2: Continuous Stacked-Deck Hibiki Studio Player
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
                        val topCornerPx = (26.dp.toPx() * (1f - exp) + 22.dp.toPx() * predictiveBackShrink)
                        shape = RoundedCornerShape(topStart = topCornerPx.toDp(), topEnd = topCornerPx.toDp())
                        clip = topCornerPx > 1f
                    }
            )
        }

        // Crisp Floating Status Pill
        androidx.compose.animation.AnimatedVisibility(
            visible = toastMessage != null,
            enter = fadeIn() + slideInVertically { -it },
            exit = fadeOut() + slideOutVertically { -it },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 66.dp)
        ) {
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(colors.surfaceElevated)
                    .prismalSpecularRim(cornerRadius = 20.dp, borderWidth = 1.dp)
                    .padding(horizontal = 16.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(Modifier.size(6.dp).clip(CircleShape).background(colors.accent))
                Text(
                    text = toastMessage ?: "",
                    color = colors.textPrimary,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }

    // Global Sound Studio Modal (Accessible from Shoji Drawer & Stage DSP chip)
    if (showSoundStudio) {
        SoundStudioBottomSheet(
            equalizer = equalizer,
            viewModel = viewModel,
            onDismiss = { showSoundStudio = false }
        )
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
private fun FloatingIslandWithIsolatedProgress(
    track: Track,
    isPlaying: Boolean,
    viewModel: TakamuraViewModel,
    onExpand: () -> Unit,
    onVerticalDragDelta: (Float) -> Unit,
    onVerticalDragEnd: (Float) -> Unit
) {
    val progress by viewModel.progressState.collectAsStateWithLifecycle()
    HibikiFloatingIsland(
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
            modifier = Modifier
                .fillMaxWidth()
                .prismalSpecularRim(cornerRadius = 24.dp, borderWidth = 1.2.dp),
            shape = RoundedCornerShape(24.dp),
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
                        .size(54.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(colors.accent.copy(alpha = 0.16f))
                        .border(1.2.dp, colors.accent, RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text("響", color = colors.accent, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold)
                }
                Spacer(Modifier.height(16.dp))
                Text(
                    text = "TAKAMURA · HIBIKI v5.0",
                    color = colors.textMuted,
                    fontFamily = TakamuraMonoFont,
                    fontSize = 11.sp,
                    letterSpacing = 1.6.sp
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Offline Hi-Fi Studio",
                    color = colors.textPrimary,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.5).sp
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "Grant audio library access so Takamura can index your local FLAC, WAV, MP3, and OPUS music.",
                    color = colors.textSecondary,
                    fontSize = 13.5.sp,
                    lineHeight = 20.sp,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(24.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .clip(RoundedCornerShape(14.dp))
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
