package com.takamura

import android.Manifest
import android.content.Intent
import android.os.Bundle
import android.provider.OpenableColumns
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.platform.LocalContext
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
import com.takamura.ui.components.BatchPlaylistPickerSheet
import com.takamura.ui.components.HibikiFloatingIsland
import com.takamura.ui.components.MultiSelectActionBar
import com.takamura.ui.components.ShizukaHeader
import com.takamura.ui.components.ShizukaTab
import com.takamura.ui.components.ShojiNavigationDrawer
import com.takamura.ui.components.SumiCard
import com.takamura.ui.components.TrackOptionsBottomSheet
import com.takamura.ui.components.bouncingClickable
import com.takamura.ui.motion.liquidGlassSurface
import com.takamura.ui.screens.albums.AlbumsScreen
import com.takamura.ui.screens.albums.CrateMode
import com.takamura.ui.screens.home.HomeScreen
import com.takamura.ui.screens.insights.InsightsScreen
import com.takamura.ui.screens.player.NowPlayingSheet
import com.takamura.ui.screens.player.QuickQueueBottomSheet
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
                uiFontScale = prefs.uiFontScale,
                amoledBlack = prefs.amoledBlack,
                artworkEngine = viewModel.artworkEngine
            ) {
                TakamuraShizukaRoot(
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
private fun TakamuraShizukaRoot(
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
    val context = LocalContext.current

    var selectedTabName by rememberSaveable { mutableStateOf(ShizukaTab.LATEST.name) }
    val selectedTab = remember(selectedTabName) {
        ShizukaTab.entries.firstOrNull { it.name == selectedTabName } ?: ShizukaTab.LATEST
    }

    var isDrawerOpen by remember { mutableStateOf(false) }
    var isSearchActive by rememberSaveable { mutableStateOf(false) }
    var showSettings by rememberSaveable { mutableStateOf(false) }
    var showInsights by rememberSaveable { mutableStateOf(false) }
    var showSoundStudio by remember { mutableStateOf(false) }
    var showQuickQueue by remember { mutableStateOf(false) }
    var optionsContext by remember { mutableStateOf<Pair<Track, Long?>?>(null) }
    var inspectorTrack by remember { mutableStateOf<Track?>(null) }

    // Cache last non-null toast text so exit fade never flashes blank
    var lastToastText by remember { mutableStateOf("") }
    LaunchedEffect(toastMessage) {
        if (!toastMessage.isNullOrBlank()) {
            lastToastText = toastMessage
        }
    }

    // Multi-Select Batch State
    var selectedTrackIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var visibleSelectableTracks by remember { mutableStateOf<List<Track>>(emptyList()) }
    var showBatchPlaylistSheet by remember { mutableStateOf(false) }

    val transitionDir by viewModel.trackTransitionDirection.collectAsStateWithLifecycle()
    val playerExpansion = remember { Animatable(0f) }
    var predictiveBackShrink by remember { mutableFloatStateOf(0f) }

    var lastMiniTrack by remember { mutableStateOf<Track?>(playback.currentTrack) }
    LaunchedEffect(playback.currentTrack) {
        if (playback.currentTrack != null) {
            lastMiniTrack = playback.currentTrack
        }
    }

    LaunchedEffect(playback.currentTrack == null) {
        if (playback.currentTrack == null && playerExpansion.value > 0f) {
            playerExpansion.snapTo(0f)
        }
    }

    // Clear selection automatically when switching top tabs
    LaunchedEffect(selectedTab) {
        if (selectedTrackIds.isNotEmpty()) selectedTrackIds = emptySet()
    }

    // Layered BackHandler Priority: Drawer -> Multi-Select -> Search
    BackHandler(enabled = isDrawerOpen) {
        isDrawerOpen = false
    }

    BackHandler(enabled = selectedTrackIds.isNotEmpty() && !isDrawerOpen && !showSettings && !showInsights && playerExpansion.value < 0.2f) {
        selectedTrackIds = emptySet()
    }

    BackHandler(enabled = isSearchActive && selectedTrackIds.isEmpty() && !isDrawerOpen && !showSettings && !showInsights && playerExpansion.value < 0.2f) {
        isSearchActive = false
        viewModel.setSearchQuery("")
    }

    val permLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        viewModel.manualRescan()
    }

    val m3uImportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val fallbackName = runCatching {
                context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                    if (c.moveToFirst()) c.getString(0) else null
                }
            }.getOrNull()
                ?.substringBeforeLast('.')
                ?.takeIf { it.isNotBlank() }
                ?: uri.lastPathSegment?.substringAfterLast('/')?.substringBeforeLast('.')?.takeIf { it.isNotBlank() }
                ?: "Imported Playlist"
            viewModel.importPlaylistM3u(uri, fallbackName)
        }
    }

    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val hasBottomOverlay = playback.currentTrack != null || selectedTrackIds.isNotEmpty()
    val contentBottomPadding = navBottom + if (hasBottomOverlay) 104.dp else 24.dp

    val sheetSpring = spring<Float>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = 520f
    )

    val toggleSelectTrack: (Long) -> Unit = { id ->
        selectedTrackIds = if (id in selectedTrackIds) selectedTrackIds - id else selectedTrackIds + id
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        val screenHeightPx = with(density) { maxHeight.toPx().coerceAtLeast(1f) }
        val exp = (playerExpansion.value * (1f - predictiveBackShrink * 0.22f)).coerceIn(0f, 1f)

        // LAYER 1: Shizuka Calm Workspace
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
                val rootOverlay = when {
                    showSettings -> 1
                    showInsights -> 2
                    else -> 0
                }
                AnimatedContent(
                    targetState = rootOverlay,
                    transitionSpec = {
                        if (targetState > 0) {
                            (fadeIn(tween(160)) + slideInVertically { it / 20 }) togetherWith fadeOut(tween(115))
                        } else {
                            fadeIn(tween(150)) togetherWith (fadeOut(tween(130)) + slideOutVertically { it / 20 })
                        }
                    },
                    label = "rootOverlaySwitch"
                ) { screen ->
                    when (screen) {
                        1 -> SettingsScreen(
                            library = library,
                            prefs = prefs,
                            viewModel = viewModel,
                            onBack = { showSettings = false }
                        )

                        2 -> InsightsScreen(
                            library = library,
                            playback = playback,
                            onBack = { showInsights = false },
                            onPlayTracks = { list, idx, shuf -> viewModel.playTracks(list, idx, shuf) },
                            onTrackMore = { optionsContext = it to null },
                            onPlayNext = { viewModel.playNext(it) },
                            onToggleFavorite = { viewModel.toggleFavorite(it) }
                        )

                        else -> Box(modifier = Modifier.fillMaxSize()) {
                            // Structural Column: Header ALWAYS occupies exact natural height at ANY font scale!
                            Column(modifier = Modifier.fillMaxSize()) {
                                ShizukaHeader(
                                    selectedTab = selectedTab,
                                    isDrawerOpen = isDrawerOpen,
                                    isSearchActive = isSearchActive,
                                    searchQuery = library.searchQuery,
                                    eqEnabled = equalizer.enabled,
                                    selectedCount = selectedTrackIds.size,
                                    onToggleDrawer = { isDrawerOpen = !isDrawerOpen },
                                    onSelectTab = { tab -> selectedTabName = tab.name },
                                    onOpenSoundStudio = { showSoundStudio = true },
                                    onToggleSearch = { active ->
                                        isSearchActive = active
                                        if (active) {
                                            selectedTabName = ShizukaTab.TRACKS.name
                                        } else {
                                            viewModel.setSearchQuery("")
                                        }
                                    },
                                    onSearchQueryChange = { q ->
                                        viewModel.setSearchQuery(q)
                                        if (selectedTab != ShizukaTab.TRACKS) {
                                            selectedTabName = ShizukaTab.TRACKS.name
                                        }
                                    },
                                    onClearSelection = { selectedTrackIds = emptySet() },
                                    onSelectAllVisible = {
                                        val allIds = visibleSelectableTracks.map { it.id }.toSet()
                                        selectedTrackIds = if (selectedTrackIds.size == allIds.size) emptySet() else allIds
                                    }
                                )

                                // Directional Content Switcher across all 6 flat tabs (Kaze ultra-snappy tuning)
                                AnimatedContent(
                                    targetState = selectedTab,
                                    transitionSpec = {
                                        val dir = if (targetState.ordinal >= initialState.ordinal) 1 else -1
                                        (slideInHorizontally(
                                            animationSpec = spring(
                                                dampingRatio = Spring.DampingRatioNoBouncy,
                                                stiffness = 680f
                                            )
                                        ) { fullW -> (fullW * 0.10f * dir).toInt() } + fadeIn(tween(145))) togetherWith
                                            (slideOutHorizontally(tween(110)) { fullW -> (-fullW * 0.08f * dir).toInt() } + fadeOut(tween(105)))
                                    },
                                    label = "shizukaTabSwitch",
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(1f)
                                ) { tab ->
                                    when (tab) {
                                        ShizukaTab.LATEST -> HomeScreen(
                                            library = library,
                                            playback = playback,
                                            selectedTrackIds = selectedTrackIds,
                                            dateHeadersEnabled = prefs.dateHeadersEnabled,
                                            bottomPadding = contentBottomPadding,
                                            onPlayTrackList = { list, idx, shuf -> viewModel.playTracks(list, idx, shuf) },
                                            onTrackMore = { optionsContext = it to null },
                                            onPlayNext = { viewModel.playNext(it) },
                                            onToggleFavorite = { viewModel.toggleFavorite(it) },
                                            onToggleSelectTrack = toggleSelectTrack,
                                            onVisibleTracksChanged = { visibleSelectableTracks = it }
                                        )

                                        ShizukaTab.TRACKS -> SongsScreen(
                                            showFolders = false,
                                            library = library,
                                            playback = playback,
                                            selectedTrackIds = selectedTrackIds,
                                            bottomPadding = contentBottomPadding,
                                            onSortChange = { viewModel.setSortOrder(it) },
                                            onPlayTrack = { list, idx, shuf -> viewModel.playTracks(list, idx, shuf) },
                                            onTrackMore = { optionsContext = it to null },
                                            onPlayNext = { viewModel.playNext(it) },
                                            onToggleFavorite = { viewModel.toggleFavorite(it) },
                                            onToggleSelectTrack = toggleSelectTrack,
                                            onVisibleTracksChanged = { visibleSelectableTracks = it },
                                            onHideFolder = { viewModel.toggleExcludedFolder(it) }
                                        )

                                        ShizukaTab.ALBUMS -> AlbumsScreen(
                                            mode = CrateMode.ALBUMS,
                                            library = library,
                                            playback = playback,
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

                                        ShizukaTab.ARTISTS -> AlbumsScreen(
                                            mode = CrateMode.ARTISTS,
                                            library = library,
                                            playback = playback,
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

                                        ShizukaTab.PLAYLISTS -> AlbumsScreen(
                                            mode = CrateMode.PLAYLISTS,
                                            library = library,
                                            playback = playback,
                                            bottomPadding = contentBottomPadding,
                                            onPlayTracks = { list, idx, shuf -> viewModel.playTracks(list, idx, shuf) },
                                            onTrackMore = { track, plId -> optionsContext = track to plId },
                                            onPlayNext = { viewModel.playNext(it) },
                                            onToggleFavorite = { viewModel.toggleFavorite(it) },
                                            onCreatePlaylist = { viewModel.createPlaylist(it) },
                                            onRenamePlaylist = { id, name -> viewModel.renamePlaylist(id, name) },
                                            onDeletePlaylist = { viewModel.deletePlaylist(it) },
                                            onExportPlaylistM3u = { name, list -> viewModel.exportPlaylistM3u(name, list) },
                                            onImportPlaylistM3u = {
                                                m3uImportLauncher.launch(
                                                    arrayOf(
                                                        "audio/x-mpegurl",
                                                        "application/vnd.apple.mpegurl",
                                                        "text/plain",
                                                        "*/*"
                                                    )
                                                )
                                            }
                                        )

                                        ShizukaTab.FOLDERS -> SongsScreen(
                                            showFolders = true,
                                            library = library,
                                            playback = playback,
                                            selectedTrackIds = selectedTrackIds,
                                            bottomPadding = contentBottomPadding,
                                            onSortChange = { viewModel.setSortOrder(it) },
                                            onPlayTrack = { list, idx, shuf -> viewModel.playTracks(list, idx, shuf) },
                                            onTrackMore = { optionsContext = it to null },
                                            onPlayNext = { viewModel.playNext(it) },
                                            onToggleFavorite = { viewModel.toggleFavorite(it) },
                                            onToggleSelectTrack = toggleSelectTrack,
                                            onVisibleTracksChanged = { visibleSelectableTracks = it },
                                            onHideFolder = { viewModel.toggleExcludedFolder(it) }
                                        )
                                    }
                                }
                            }

                            // Bottom Overlay: Multi-Select Action Bar OR Floating Liquid-Glass Now Playing Island
                            val selectedTracks = remember(selectedTrackIds, library.allTracks) {
                                if (selectedTrackIds.isEmpty()) emptyList()
                                else library.allTracks.filter { it.id in selectedTrackIds }
                            }

                            androidx.compose.animation.AnimatedVisibility(
                                visible = selectedTrackIds.isNotEmpty(),
                                enter = slideInVertically { it } + fadeIn(tween(180)),
                                exit = slideOutVertically { it } + fadeOut(tween(140)),
                                modifier = Modifier.align(Alignment.BottomCenter)
                            ) {
                                MultiSelectActionBar(
                                    selectedCount = selectedTracks.size,
                                    onPlayNext = {
                                        viewModel.batchPlayNext(selectedTracks)
                                        selectedTrackIds = emptySet()
                                    },
                                    onAddToQueue = {
                                        viewModel.batchAddToQueue(selectedTracks)
                                        selectedTrackIds = emptySet()
                                    },
                                    onAddToPlaylist = {
                                        showBatchPlaylistSheet = true
                                    },
                                    onFavoriteAll = {
                                        viewModel.batchFavorite(selectedTracks)
                                        selectedTrackIds = emptySet()
                                    }
                                )
                            }

                            val currentTrack = playback.currentTrack
                            androidx.compose.animation.AnimatedVisibility(
                                visible = currentTrack != null && selectedTrackIds.isEmpty(),
                                enter = slideInVertically { it } + fadeIn(tween(180)),
                                exit = slideOutVertically { it } + fadeOut(tween(140)),
                                modifier = Modifier.align(Alignment.BottomCenter)
                            ) {
                                val displayTrack = currentTrack ?: lastMiniTrack
                                if (displayTrack != null) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .graphicsLayer {
                                                translationY = exp * 180f
                                                alpha = (1f - exp * 1.85f).coerceIn(0f, 1f)
                                            }
                                    ) {
                                        FloatingIslandWithIsolatedProgress(
                                            track = displayTrack,
                                            isPlaying = playback.isPlaying,
                                            transitionDirection = transitionDir,
                                            viewModel = viewModel,
                                            onExpand = {
                                                scope.launch { playerExpansion.animateTo(1f, sheetSpring) }
                                            },
                                            onOpenQuickQueue = { showQuickQueue = true },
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
                            }

                            // Calm Japanese Shoji Slide-Out Drawer
                            ShojiNavigationDrawer(
                                visible = isDrawerOpen,
                                selectedTab = selectedTab,
                                library = library,
                                currentTheme = prefs.themePreset,
                                currentFontScale = prefs.uiFontScale,
                                eqEnabled = equalizer.enabled,
                                onDismiss = { isDrawerOpen = false },
                                onSelectTab = { tab -> selectedTabName = tab.name },
                                onOpenInsights = { showInsights = true },
                                onOpenSoundStudio = { showSoundStudio = true },
                                onOpenSettings = { showSettings = true },
                                onSelectTheme = { viewModel.setThemePreset(it) },
                                onSelectFontScale = { viewModel.setUiFontScale(it) },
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
                onOpenArtist = { artist ->
                    scope.launch { playerExpansion.animateTo(0f, sheetSpring) }
                    viewModel.setSearchQuery(artist)
                    isSearchActive = true
                    selectedTabName = ShizukaTab.TRACKS.name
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

        // Crisp Liquid Glass Status Toast Pill (cached text prevents empty flash on exit fade)
        androidx.compose.animation.AnimatedVisibility(
            visible = toastMessage != null,
            enter = fadeIn() + slideInVertically { -it },
            exit = fadeOut() + slideOutVertically { -it },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 60.dp)
        ) {
            val toastShape = RoundedCornerShape(24.dp)
            Row(
                modifier = Modifier
                    .clip(toastShape)
                    .background(colors.surfaceElevated)
                    .liquidGlassSurface(cornerRadius = 24.dp)
                    .border(0.7.dp, colors.hairline, toastShape)
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(Modifier.size(6.dp).clip(CircleShape).background(colors.accent))
                Text(
                    text = toastMessage ?: lastToastText,
                    color = colors.textPrimary,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }

    // Batch Add-to-Playlist Sheet
    if (showBatchPlaylistSheet && selectedTrackIds.isNotEmpty()) {
        val idsList = selectedTrackIds.toList()
        BatchPlaylistPickerSheet(
            trackCount = idsList.size,
            playlists = library.playlists,
            onDismiss = { showBatchPlaylistSheet = false },
            onSelectPlaylist = { plId ->
                viewModel.batchAddToPlaylist(plId, idsList)
                selectedTrackIds = emptySet()
            },
            onCreateAndAdd = { name ->
                viewModel.createPlaylistAndAddTracks(name, idsList)
                selectedTrackIds = emptySet()
            }
        )
    }

    // Global Sound Studio Modal
    if (showSoundStudio) {
        SoundStudioBottomSheet(
            equalizer = equalizer,
            prefs = prefs,
            viewModel = viewModel,
            onDismiss = { showSoundStudio = false }
        )
    }

    // Mini-Player 1-Tap Quick Queue Modal
    if (showQuickQueue) {
        QuickQueueBottomSheet(
            playback = playback,
            queueBookmarks = library.queueBookmarks,
            viewModel = viewModel,
            onDismiss = { showQuickQueue = false }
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
            },
            onGoToAlbum = {
                viewModel.setSearchQuery(liveTrack.album)
                isSearchActive = true
                selectedTabName = ShizukaTab.TRACKS.name
            },
            onGoToArtist = {
                viewModel.setSearchQuery(liveTrack.artist)
                isSearchActive = true
                selectedTabName = ShizukaTab.TRACKS.name
            },
            onShare = {
                runCatching {
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = liveTrack.mimeType.ifBlank { "audio/*" }
                        putExtra(Intent.EXTRA_STREAM, liveTrack.contentUri)
                        putExtra(Intent.EXTRA_SUBJECT, "${liveTrack.title} — ${liveTrack.artist}")
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    context.startActivity(Intent.createChooser(shareIntent, "Share \"${liveTrack.title}\""))
                }
            },
            onTogglePin = { viewModel.togglePinTrack(liveTrack) }
        )
    }

    // Audio Signal Inspector Modal (with Live MediaExtractor Stream Readout)
    inspectorTrack?.let { selected ->
        AudioInspectorSheet(
            track = selected,
            onDismiss = { inspectorTrack = null },
            onInspectStream = { viewModel.inspectAudioStream(selected) }
        )
    }
}

@Composable
private fun FloatingIslandWithIsolatedProgress(
    track: Track,
    isPlaying: Boolean,
    transitionDirection: Int,
    viewModel: TakamuraViewModel,
    onExpand: () -> Unit,
    onOpenQuickQueue: () -> Unit,
    onVerticalDragDelta: (Float) -> Unit,
    onVerticalDragEnd: (Float) -> Unit
) {
    val progress by viewModel.progressState.collectAsStateWithLifecycle()
    HibikiFloatingIsland(
        track = track,
        isPlaying = isPlaying,
        progressProvider = { progress.fraction },
        onExpand = onExpand,
        onOpenQuickQueue = onOpenQuickQueue,
        onVerticalDragDelta = onVerticalDragDelta,
        onVerticalDragEnd = onVerticalDragEnd,
        onTogglePlay = { viewModel.togglePlayPause() },
        onSkipNext = { viewModel.skipNext() },
        onSkipPrev = { viewModel.skipPrevious() },
        transitionDirection = transitionDirection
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
            shape = RoundedCornerShape(20.dp),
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
                        .size(50.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(colors.accent.copy(alpha = 0.14f))
                        .border(1.dp, colors.accent.copy(alpha = 0.7f), RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text("森", color = colors.accent, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(16.dp))
                Text(
                    text = "TAKAMURA · SHINRA v8.0",
                    color = colors.textMuted,
                    fontFamily = TakamuraMonoFont,
                    fontSize = 10.5.sp,
                    letterSpacing = 1.4.sp
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Offline Hi-Fi Player",
                    color = colors.textPrimary,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.4).sp
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "Grant audio library access so Takamura can index your local FLAC, WAV, MP3, and OPUS music.",
                    color = colors.textSecondary,
                    fontSize = 13.5.sp,
                    lineHeight = 20.sp,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(22.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.primaryButton)
                        .bouncingClickable(onClick = onGrantClick)
                        .padding(vertical = 12.dp),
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
