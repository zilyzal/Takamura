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
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.takamura.domain.model.Track
import com.takamura.ui.TakamuraUiState
import com.takamura.ui.TakamuraViewModel
import com.takamura.ui.components.FloatingGlassDock
import com.takamura.ui.components.FloatingMiniPlayer
import com.takamura.ui.components.FluidChromaticBackdrop
import com.takamura.ui.components.LiquidGlassSurface
import com.takamura.ui.components.MainTab
import com.takamura.ui.components.TrackOptionsBottomSheet
import com.takamura.ui.screens.albums.AlbumsScreen
import com.takamura.ui.screens.home.HomeScreen
import com.takamura.ui.screens.library.LibraryScreen
import com.takamura.ui.screens.player.NowPlayingSheet
import com.takamura.ui.screens.settings.SettingsScreen
import com.takamura.ui.screens.songs.SongsScreen
import com.takamura.ui.theme.LocalTakamuraColors
import com.takamura.ui.theme.TakamuraTheme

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
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            val lifecycleOwner = LocalLifecycleOwner.current
            DisposableEffect(lifecycleOwner) {
                val obs = LifecycleEventObserver { _, event ->
                    if (event == Lifecycle.Event.ON_RESUME) {
                        viewModel.refreshPermissionAndRescan()
                    }
                }
                lifecycleOwner.lifecycle.addObserver(obs)
                onDispose { lifecycleOwner.lifecycle.removeObserver(obs) }
            }

            TakamuraTheme(
                palette = uiState.palette,
                amoledBlack = uiState.prefs.amoledBlack
            ) {
                TakamuraRoot(uiState = uiState, viewModel = viewModel)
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
                .filter { it.physicalWidth == currentMode.physicalWidth && it.physicalHeight == currentMode.physicalHeight }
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
private fun TakamuraRoot(
    uiState: TakamuraUiState,
    viewModel: TakamuraViewModel
) {
    var selectedTab by remember { mutableStateOf(MainTab.HOME) }
    var showSettings by remember { mutableStateOf(false) }
    var playerExpanded by remember { mutableStateOf(false) }
    var optionsTrack by remember { mutableStateOf<Track?>(null) }

    val permLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        viewModel.refreshPermissionAndRescan()
    }

    BackHandler(enabled = showSettings) {
        showSettings = false
    }

    val hasMiniPlayer = uiState.playback.currentTrack != null
    val listBottomPadding = if (hasMiniPlayer) 186.dp else 112.dp

    Box(modifier = Modifier.fillMaxSize()) {
        FluidChromaticBackdrop(
            enabled = uiState.prefs.fluidShaderEnabled,
            intensity = if (uiState.prefs.amoledBlack) 0.42f else 0.72f,
            animateMotion = uiState.playback.isPlaying && !playerExpanded
        )

        if (!uiState.hasAudioPermission) {
            PermissionOnboardingCard(
                onGrantClick = {
                    permLauncher.launch(
                        arrayOf(
                            Manifest.permission.READ_MEDIA_AUDIO,
                            Manifest.permission.POST_NOTIFICATIONS
                        )
                    )
                }
            )
        } else if (showSettings) {
            SettingsScreen(
                uiState = uiState,
                viewModel = viewModel,
                onBack = { showSettings = false }
            )
        } else {
            AnimatedContent(
                targetState = selectedTab,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "mainTab"
            ) { tab ->
                when (tab) {
                    MainTab.HOME -> HomeScreen(
                        uiState = uiState,
                        bottomPadding = listBottomPadding,
                        onShuffleAll = { viewModel.shuffleAll() },
                        onPlayTrackList = { list, idx -> viewModel.playTracks(list, idx) },
                        onTrackMore = { optionsTrack = it },
                        onOpenSettings = { showSettings = true }
                    )
                    MainTab.SONGS -> SongsScreen(
                        uiState = uiState,
                        bottomPadding = listBottomPadding,
                        onSearchChange = { viewModel.setSearchQuery(it) },
                        onSortChange = { viewModel.setSortOrder(it) },
                        onPlayTrack = { list, idx -> viewModel.playTracks(list, idx) },
                        onShuffleTracks = { list -> viewModel.playTracks(list.shuffled(), 0, shuffle = true) },
                        onTrackMore = { optionsTrack = it }
                    )
                    MainTab.ALBUMS -> AlbumsScreen(
                        uiState = uiState,
                        bottomPadding = listBottomPadding,
                        onPlayTracks = { list, idx, shuf -> viewModel.playTracks(list, idx, shuf) },
                        onTrackMore = { optionsTrack = it }
                    )
                    MainTab.LIBRARY -> LibraryScreen(
                        uiState = uiState,
                        bottomPadding = listBottomPadding,
                        onPlayTracks = { list, idx, shuf -> viewModel.playTracks(list, idx, shuf) },
                        onTrackMore = { optionsTrack = it },
                        onCreatePlaylist = { viewModel.createPlaylist(it) },
                        onDeletePlaylist = { viewModel.deletePlaylist(it) }
                    )
                }
            }

            // Floating Mini-Player + Bottom Glass Dock
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val activeTrack = uiState.playback.currentTrack
                AnimatedVisibility(
                    visible = activeTrack != null,
                    enter = slideInVertically(
                        initialOffsetY = { it },
                        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy)
                    ) + fadeIn(),
                    exit = slideOutVertically(targetOffsetY = { it }) + fadeOut()
                ) {
                    if (activeTrack != null) {
                        val prog = if (uiState.playback.durationMs > 0L) {
                            uiState.playback.positionMs.toFloat() / uiState.playback.durationMs.toFloat()
                        } else 0f
                        FloatingMiniPlayer(
                            track = activeTrack,
                            isPlaying = uiState.playback.isPlaying,
                            progress = prog,
                            onExpand = { playerExpanded = true },
                            onTogglePlay = { viewModel.togglePlayPause() },
                            onSkipNext = { viewModel.skipNext() },
                            onSkipPrev = { viewModel.skipPrevious() }
                        )
                    }
                }

                FloatingGlassDock(
                    selectedTab = selectedTab,
                    onSelectTab = { selectedTab = it }
                )
            }
        }

        // Full-Screen Spring Now Playing Overlay
        AnimatedVisibility(
            visible = playerExpanded && uiState.playback.currentTrack != null,
            enter = slideInVertically(
                initialOffsetY = { it },
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            ) + fadeIn(),
            exit = slideOutVertically(
                targetOffsetY = { it },
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMedium
                )
            ) + fadeOut()
        ) {
            NowPlayingSheet(
                uiState = uiState,
                viewModel = viewModel,
                onCollapse = { playerExpanded = false }
            )
        }
    }

    optionsTrack?.let { tr ->
        TrackOptionsBottomSheet(
            track = tr,
            playlists = uiState.playlists,
            onDismiss = { optionsTrack = null },
            onPlayNext = { viewModel.playNext(tr) },
            onAddToQueue = { viewModel.addToQueue(tr) },
            onToggleFavorite = { viewModel.toggleFavorite(tr) },
            onAddToPlaylist = { plId -> viewModel.addTrackToPlaylist(plId, tr.id) }
        )
    }
}

@Composable
private fun PermissionOnboardingCard(onGrantClick: () -> Unit) {
    val colors = LocalTakamuraColors.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        LiquidGlassSurface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(30.dp),
            elevated = true,
            tintColor = colors.accent
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Rounded.LibraryMusic,
                    contentDescription = null,
                    tint = colors.accent,
                    modifier = Modifier.size(54.dp)
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "Welcome to Takamura",
                    color = colors.textPrimary,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Allow local audio access so Takamura can index your offline songs, albums, folders, and .lrc lyrics.",
                    color = colors.textSecondary,
                    fontSize = 14.sp,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(22.dp))
                LiquidGlassSurface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .clickable(onClick = onGrantClick),
                    shape = RoundedCornerShape(26.dp),
                    tintColor = colors.accent
                ) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            text = "Grant Music Access",
                            color = colors.textPrimary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
