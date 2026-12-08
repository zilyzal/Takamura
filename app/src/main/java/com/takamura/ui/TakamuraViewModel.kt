package com.takamura.ui

import android.net.Uri
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.takamura.AppContainer
import com.takamura.data.artwork.ArtworkEngine
import com.takamura.domain.model.Album
import com.takamura.domain.model.Artist
import com.takamura.domain.model.ArtworkPalette
import com.takamura.domain.model.EqualizerState
import com.takamura.domain.model.MusicFolder
import com.takamura.domain.model.PlaybackMetaState
import com.takamura.domain.model.PlaybackProgressState
import com.takamura.domain.model.PlayerStageStyle
import com.takamura.domain.model.Playlist
import com.takamura.domain.model.ReverbPresetUi
import com.takamura.domain.model.SortOrder
import com.takamura.domain.model.ThemePreset
import com.takamura.domain.model.Track
import com.takamura.domain.model.UserPrefs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.random.Random

@Immutable
data class LibraryUiState(
    val allTracks: List<Track> = emptyList(),
    val filteredTracks: List<Track> = emptyList(),
    val forYouPicks: List<Track> = emptyList(),
    val favorites: List<Track> = emptyList(),
    val recentlyPlayed: List<Track> = emptyList(),
    val mostPlayed: List<Track> = emptyList(),
    val forgottenGems: List<Track> = emptyList(),
    val freshlyAdded: List<Track> = emptyList(),
    val losslessTracks: List<Track> = emptyList(),
    val albums: List<Album> = emptyList(),
    val artists: List<Artist> = emptyList(),
    val folders: List<MusicFolder> = emptyList(),
    val playlists: List<Playlist> = emptyList(),
    val searchQuery: String = "",
    val sortOrder: SortOrder = SortOrder.TITLE,
    val hasAudioPermission: Boolean = false
)

class TakamuraViewModel(private val container: AppContainer) : ViewModel() {

    val artworkEngine: ArtworkEngine = container.artworkEngine
    private val repo = container.musicRepository
    private val playback = container.playbackController
    private val fx = container.audioEffectsController

    private val sessionSeed = Random.nextInt(1, 100_000)
    private val searchQuery = MutableStateFlow("")
    private val permissionFlow = MutableStateFlow(repo.hasAudioPermission())
    private val _paletteState = MutableStateFlow(ArtworkPalette())

    val paletteState: StateFlow<ArtworkPalette> = _paletteState.asStateFlow()
    val playbackState: StateFlow<PlaybackMetaState> = playback.metaState
    val progressState: StateFlow<PlaybackProgressState> = playback.progressState
    val equalizerState: StateFlow<EqualizerState> = fx.state
    val prefsState: StateFlow<UserPrefs> = repo.prefsRepo.prefs.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = UserPrefs()
    )

    init {
        playback.connect()

        viewModelScope.launch {
            repo.tracksFlow.collect { tracks ->
                playback.updateTrackCatalog(tracks)
            }
        }

        viewModelScope.launch {
            repo.prefsRepo.prefs
                .distinctUntilChangedBy { it.pitchLockedSpeed }
                .collect { prefs ->
                    playback.setPitchLocked(prefs.pitchLockedSpeed)
                }
        }

        // Extract rich warm OLED dynamic palette asynchronously whenever active track changes
        viewModelScope.launch {
            playback.metaState
                .distinctUntilChangedBy { "${it.currentTrack?.albumId}_${it.currentTrack?.id}" }
                .collect { st ->
                    val track = st.currentTrack
                    if (track != null && track.id >= 0L) {
                        _paletteState.value = repo.extractPalette(track)
                    } else {
                        _paletteState.value = ArtworkPalette()
                    }
                }
        }
    }

    // Isolated from 75ms playback clock ticks -> zero recomposition storm
    val libraryState: StateFlow<LibraryUiState> = combine(
        repo.tracksFlow,
        repo.playlistsFlow,
        repo.prefsRepo.prefs,
        searchQuery,
        permissionFlow
    ) { tracks, playlists, prefs, query, hasPerm ->
        val sorted = when (prefs.sortOrder) {
            SortOrder.TITLE -> tracks.sortedBy { it.title.lowercase() }
            SortOrder.ARTIST -> tracks.sortedWith(compareBy({ it.artist.lowercase() }, { it.title.lowercase() }))
            SortOrder.ALBUM -> tracks.sortedWith(compareBy({ it.album.lowercase() }, { it.trackNumber }, { it.title.lowercase() }))
            SortOrder.RECENTLY_ADDED -> tracks.sortedByDescending { it.dateAddedSec }
            SortOrder.DURATION -> tracks.sortedByDescending { it.durationMs }
            SortOrder.MOST_PLAYED -> tracks.sortedWith(compareByDescending<Track> { it.playCount }.thenBy { it.title.lowercase() })
        }

        val filtered = if (query.isBlank()) {
            sorted
        } else {
            val q = query.trim().lowercase()
            sorted.filter {
                it.title.lowercase().contains(q) ||
                    it.artist.lowercase().contains(q) ||
                    it.album.lowercase().contains(q) ||
                    it.folderName.lowercase().contains(q) ||
                    it.codecLabel.lowercase().contains(q)
            }
        }

        val forYou = tracks
            .sortedBy { ((it.id xor sessionSeed.toLong()) * 2654435761L).toInt() }
            .take(14)

        val favorites = tracks.filter { it.isFavorite }
        val recentlyPlayed = tracks.filter { it.lastPlayedMs > 0L }
            .sortedByDescending { it.lastPlayedMs }
            .take(16)
        val mostPlayed = tracks.filter { it.playCount > 0 }
            .sortedByDescending { it.playCount }
            .take(14)
        val forgottenGems = tracks.filter { it.playCount == 0 }
            .sortedBy { ((it.id xor (sessionSeed.toLong() + 17L)) * 2654435761L).toInt() }
            .take(18)
        val freshlyAdded = tracks.sortedByDescending { it.dateAddedSec }.take(18)
        val lossless = tracks.filter { it.isLossless }

        LibraryUiState(
            allTracks = tracks,
            filteredTracks = filtered,
            forYouPicks = forYou,
            favorites = favorites,
            recentlyPlayed = recentlyPlayed,
            mostPlayed = mostPlayed,
            forgottenGems = forgottenGems,
            freshlyAdded = freshlyAdded,
            losslessTracks = lossless,
            albums = repo.deriveAlbums(tracks),
            artists = repo.deriveArtists(tracks),
            folders = repo.deriveFolders(tracks),
            playlists = playlists,
            searchQuery = query,
            sortOrder = prefs.sortOrder,
            hasAudioPermission = hasPerm
        )
    }
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = LibraryUiState(hasAudioPermission = repo.hasAudioPermission())
        )

    fun checkPermissionOnResume() {
        val wasGranted = permissionFlow.value
        val nowGranted = repo.hasAudioPermission()
        if (nowGranted != wasGranted) {
            permissionFlow.value = nowGranted
            if (nowGranted) repo.triggerRescan()
        }
    }

    fun manualRescan() {
        val granted = repo.hasAudioPermission()
        permissionFlow.value = granted
        if (granted) repo.triggerRescan()
    }

    fun setSearchQuery(q: String) {
        searchQuery.value = q
    }

    fun setSortOrder(order: SortOrder) = viewModelScope.launch {
        repo.prefsRepo.setSortOrder(order)
    }

    fun playTracks(tracks: List<Track>, startIndex: Int = 0, shuffle: Boolean = false) {
        playback.playQueue(tracks, startIndex, shuffle)
    }

    fun shuffleAll() {
        val all = libraryState.value.allTracks
        if (all.isNotEmpty()) {
            playback.playQueue(all, Random.nextInt(all.size), shuffle = true)
        }
    }

    fun playExternalUri(uri: Uri) = playback.playSingleUri(uri)
    fun playNext(track: Track) = playback.playNext(track)
    fun addToQueue(track: Track) = playback.addToQueue(track)
    fun jumpToQueueIndex(index: Int) = playback.jumpToQueueIndex(index)
    fun removeFromQueue(index: Int) = playback.removeFromQueue(index)
    fun moveQueueItem(fromIndex: Int, toIndex: Int) = playback.moveQueueItem(fromIndex, toIndex)
    fun clearUpcomingQueue() = playback.clearUpcomingQueue()
    fun toggleABLoop() = playback.toggleABLoop()
    fun clearABLoop() = playback.clearABLoop()
    fun togglePlayPause() = playback.togglePlayPause()
    fun skipNext() = playback.skipNext()
    fun skipPrevious() = playback.skipPrevious()

    fun seekToFraction(fraction: Float) {
        val dur = progressState.value.durationMs
        if (dur > 0L) playback.seekTo((dur * fraction.coerceIn(0f, 1f)).toLong())
    }

    fun seekToMs(ms: Long) = playback.seekTo(ms)
    fun toggleShuffle() = playback.toggleShuffle()
    fun cycleRepeatMode() = playback.cycleRepeatMode()
    fun setPlaybackSpeed(speed: Float) = playback.setPlaybackSpeed(speed, prefsState.value.pitchLockedSpeed)
    fun setSleepTimerMinutes(min: Int) = playback.setSleepTimerMinutes(min)
    fun setSleepAfterCurrentTrack() = playback.setSleepAfterCurrentTrack()

    fun toggleFavorite(track: Track) = viewModelScope.launch {
        repo.toggleFavorite(track.id, track.isFavorite)
    }

    fun createPlaylist(name: String) = viewModelScope.launch {
        if (name.isNotBlank()) repo.createPlaylist(name)
    }

    fun deletePlaylist(playlistId: Long) = viewModelScope.launch {
        repo.deletePlaylist(playlistId)
    }

    fun addTrackToPlaylist(playlistId: Long, trackId: Long) = viewModelScope.launch {
        repo.addTrackToPlaylist(playlistId, trackId)
    }

    fun removeTrackFromPlaylist(playlistId: Long, trackId: Long) = viewModelScope.launch {
        repo.removeTrackFromPlaylist(playlistId, trackId)
    }

    // Sound Studio & DSP
    fun setEqEnabled(enabled: Boolean) = fx.setEnabled(enabled)
    fun applyEqPreset(index: Int) = fx.applyPreset(index)
    fun setEqBandLevel(bandIdx: Int, levelMb: Int) = fx.setBandLevel(bandIdx, levelMb)
    fun setBassBoost(strength: Int) = fx.setBassBoost(strength)
    fun setLoudnessGain(gainMb: Int) = fx.setLoudnessGain(gainMb)
    fun setReverbPreset(preset: ReverbPresetUi) = fx.setReverbPreset(preset)

    // Preferences
    fun setAmoledBlack(enabled: Boolean) = viewModelScope.launch { repo.prefsRepo.setAmoledBlack(enabled) }
    fun setThemePreset(preset: ThemePreset) = viewModelScope.launch { repo.prefsRepo.setThemePreset(preset) }
    fun setFluidShader(enabled: Boolean) = viewModelScope.launch { repo.prefsRepo.setFluidShader(enabled) }
    fun setWavySeekbar(enabled: Boolean) = viewModelScope.launch { repo.prefsRepo.setWavySeekbar(enabled) }
    fun setDefaultStageStyle(style: PlayerStageStyle) = viewModelScope.launch { repo.prefsRepo.setDefaultStageStyle(style) }
    fun setPitchLockedSpeed(enabled: Boolean) = viewModelScope.launch { repo.prefsRepo.setPitchLockedSpeed(enabled) }
    fun setAudioOffload(enabled: Boolean) = viewModelScope.launch { repo.prefsRepo.setAudioOffload(enabled) }
    fun setMinDurationSec(sec: Int) = viewModelScope.launch { repo.prefsRepo.setMinDurationSec(sec) }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            TakamuraViewModel(container) as T
    }
}
