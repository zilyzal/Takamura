package com.takamura.ui

import android.net.Uri
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.takamura.AppContainer
import com.takamura.domain.model.Album
import com.takamura.domain.model.Artist
import com.takamura.domain.model.ArtworkPalette
import com.takamura.domain.model.EqualizerState
import com.takamura.domain.model.MusicFolder
import com.takamura.domain.model.PlaybackUiState
import com.takamura.domain.model.Playlist
import com.takamura.domain.model.SortOrder
import com.takamura.domain.model.Track
import com.takamura.domain.model.UserPrefs
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@Immutable
data class TakamuraUiState(
    val allTracks: List<Track> = emptyList(),
    val filteredTracks: List<Track> = emptyList(),
    val favorites: List<Track> = emptyList(),
    val recentlyPlayed: List<Track> = emptyList(),
    val mostPlayed: List<Track> = emptyList(),
    val albums: List<Album> = emptyList(),
    val artists: List<Artist> = emptyList(),
    val folders: List<MusicFolder> = emptyList(),
    val playlists: List<Playlist> = emptyList(),
    val playback: PlaybackUiState = PlaybackUiState(),
    val equalizer: EqualizerState = EqualizerState(),
    val palette: ArtworkPalette = ArtworkPalette(),
    val prefs: UserPrefs = UserPrefs(),
    val searchQuery: String = "",
    val hasAudioPermission: Boolean = false
)

class TakamuraViewModel(private val container: AppContainer) : ViewModel() {

    private val repo = container.musicRepository
    private val playback = container.playbackController
    private val fx = container.audioEffectsController

    private val searchQuery = MutableStateFlow("")
    private val paletteFlow = MutableStateFlow(ArtworkPalette())
    private val permissionFlow = MutableStateFlow(repo.hasAudioPermission())

    init {
        playback.connect()

        // Keep PlaybackController catalog synced with Room & MediaStore
        viewModelScope.launch {
            repo.tracksFlow.collect { tracks ->
                playback.updateTrackCatalog(tracks)
            }
        }

        // Extract dynamic colors whenever the active track's album changes
        viewModelScope.launch {
            playback.state
                .distinctUntilChangedBy { it.currentTrack?.albumId }
                .collect { st ->
                    val track = st.currentTrack
                    if (track != null) {
                        paletteFlow.value = repo.extractPalette(track.albumId, track.artworkUri)
                    } else {
                        paletteFlow.value = ArtworkPalette()
                    }
                }
        }
    }

    val uiState: StateFlow<TakamuraUiState> = combine(
        repo.tracksFlow,
        repo.playlistsFlow,
        playback.state,
        fx.state,
        paletteFlow,
        repo.prefsRepo.prefs,
        searchQuery,
        permissionFlow
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val tracks = values[0] as List<Track>
        @Suppress("UNCHECKED_CAST")
        val playlists = values[1] as List<Playlist>
        val playState = values[2] as PlaybackUiState
        val eqState = values[3] as EqualizerState
        val palette = values[4] as ArtworkPalette
        val prefs = values[5] as UserPrefs
        val query = values[6] as String
        val hasPerm = values[7] as Boolean

        val sorted = when (prefs.sortOrder) {
            SortOrder.TITLE -> tracks.sortedBy { it.title.lowercase() }
            SortOrder.ARTIST -> tracks.sortedWith(compareBy({ it.artist.lowercase() }, { it.title.lowercase() }))
            SortOrder.RECENTLY_ADDED -> tracks.sortedByDescending { it.dateAddedSec }
            SortOrder.DURATION -> tracks.sortedByDescending { it.durationMs }
            SortOrder.MOST_PLAYED -> tracks.sortedByDescending { it.playCount }
        }

        val filtered = if (query.isBlank()) {
            sorted
        } else {
            val q = query.trim().lowercase()
            sorted.filter {
                it.title.lowercase().contains(q) ||
                    it.artist.lowercase().contains(q) ||
                    it.album.lowercase().contains(q) ||
                    it.folderName.lowercase().contains(q)
            }
        }

        val favorites = tracks.filter { it.isFavorite }
        val recentlyPlayed = tracks.filter { it.lastPlayedMs > 0L }
            .sortedByDescending { it.lastPlayedMs }
            .take(15)
        val mostPlayed = tracks.filter { it.playCount > 0 }
            .sortedByDescending { it.playCount }
            .take(12)

        TakamuraUiState(
            allTracks = tracks,
            filteredTracks = filtered,
            favorites = favorites,
            recentlyPlayed = recentlyPlayed,
            mostPlayed = mostPlayed,
            albums = repo.deriveAlbums(tracks),
            artists = repo.deriveArtists(tracks),
            folders = repo.deriveFolders(tracks),
            playlists = playlists,
            playback = playState,
            equalizer = eqState,
            palette = palette,
            prefs = prefs,
            searchQuery = query,
            hasAudioPermission = hasPerm
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = TakamuraUiState(hasAudioPermission = repo.hasAudioPermission())
    )

    fun refreshPermissionAndRescan() {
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
        val all = uiState.value.allTracks
        if (all.isNotEmpty()) {
            val shuffled = all.shuffled()
            playback.playQueue(shuffled, 0, shuffle = true)
        }
    }

    fun playExternalUri(uri: Uri) = playback.playSingleUri(uri)
    fun playNext(track: Track) = playback.playNext(track)
    fun addToQueue(track: Track) = playback.addToQueue(track)
    fun jumpToQueueIndex(index: Int) = playback.jumpToQueueIndex(index)
    fun removeFromQueue(index: Int) = playback.removeFromQueue(index)
    fun togglePlayPause() = playback.togglePlayPause()
    fun skipNext() = playback.skipNext()
    fun skipPrevious() = playback.skipPrevious()
    fun seekToFraction(fraction: Float) {
        val dur = uiState.value.playback.durationMs
        if (dur > 0L) playback.seekTo((dur * fraction).toLong())
    }
    fun seekToMs(ms: Long) = playback.seekTo(ms)
    fun toggleShuffle() = playback.toggleShuffle()
    fun cycleRepeatMode() = playback.cycleRepeatMode()
    fun setPlaybackSpeed(speed: Float) = playback.setPlaybackSpeed(speed)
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

    // Equalizer & DSP
    fun setEqEnabled(enabled: Boolean) = fx.setEnabled(enabled)
    fun applyEqPreset(index: Int) = fx.applyPreset(index)
    fun setEqBandLevel(bandIdx: Int, levelMb: Int) = fx.setBandLevel(bandIdx, levelMb)
    fun setBassBoost(strength: Int) = fx.setBassBoost(strength)

    // Settings
    fun setAmoledBlack(enabled: Boolean) = viewModelScope.launch { repo.prefsRepo.setAmoledBlack(enabled) }
    fun setFluidShader(enabled: Boolean) = viewModelScope.launch { repo.prefsRepo.setFluidShader(enabled) }
    fun setWavySeekbar(enabled: Boolean) = viewModelScope.launch { repo.prefsRepo.setWavySeekbar(enabled) }
    fun setAudioOffload(enabled: Boolean) = viewModelScope.launch { repo.prefsRepo.setAudioOffload(enabled) }
    fun setMinDurationSec(sec: Int) = viewModelScope.launch { repo.prefsRepo.setMinDurationSec(sec) }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            TakamuraViewModel(container) as T
    }
}
