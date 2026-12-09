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
import kotlinx.coroutines.delay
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
    val latestTracks: List<Track> = emptyList(),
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
    val topArtists: List<com.takamura.domain.model.ArtistStat> = emptyList(),
    val totalDurationMs: Long = 0L,
    val totalStorageBytes: Long = 0L,
    val totalPlayCount: Int = 0,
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
    private val _toastMessage = MutableStateFlow<String?>(null)

    val paletteState: StateFlow<ArtworkPalette> = _paletteState.asStateFlow()
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()
    val playbackState: StateFlow<PlaybackMetaState> = playback.metaState
    val progressState: StateFlow<PlaybackProgressState> = playback.progressState
    val equalizerState: StateFlow<EqualizerState> = fx.state
    val allFoldersState: StateFlow<List<MusicFolder>> = repo.allFoldersFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )
    val prefsState: StateFlow<UserPrefs> = repo.prefsRepo.prefs.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = UserPrefs()
    )

    init {
        playback.connect()

        viewModelScope.launch {
            var prefetched = false
            repo.tracksFlow.collect { tracks ->
                playback.updateTrackCatalog(tracks)
                if (!prefetched && tracks.isNotEmpty()) {
                    prefetched = true
                    launch(Dispatchers.IO) {
                        val newest = tracks.sortedByDescending { it.dateAddedSec }
                        artworkEngine.prefetchThumbs(newest, limit = 14)
                    }
                }
            }
        }

        viewModelScope.launch {
            repo.prefsRepo.prefs
                .distinctUntilChangedBy { it.pitchLockedSpeed }
                .collect { prefs ->
                    playback.setPitchLocked(prefs.pitchLockedSpeed)
                }
        }

        viewModelScope.launch {
            repo.prefsRepo.prefs
                .distinctUntilChangedBy { it.smoothFadeEnabled }
                .collect { prefs ->
                    playback.setSmoothFadeEnabled(prefs.smoothFadeEnabled)
                }
        }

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

    val libraryState: StateFlow<LibraryUiState> = combine(
        repo.tracksFlow,
        repo.playlistsFlow,
        repo.prefsRepo.prefs,
        searchQuery,
        permissionFlow
    ) { tracks, playlists, prefs, query, hasPerm ->
        val latest = tracks.sortedByDescending { it.dateAddedSec }

        val sorted = when (prefs.sortOrder) {
            SortOrder.TITLE -> tracks.sortedBy { it.title.lowercase() }
            SortOrder.ARTIST -> tracks.sortedWith(compareBy({ it.artist.lowercase() }, { it.title.lowercase() }))
            SortOrder.ALBUM -> tracks.sortedWith(compareBy({ it.album.lowercase() }, { it.trackNumber }, { it.title.lowercase() }))
            SortOrder.RECENTLY_ADDED -> latest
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
            .take(24)
        val mostPlayed = tracks.filter { it.playCount > 0 }
            .sortedByDescending { it.playCount }
            .take(14)
        val forgottenGems = tracks.filter { it.playCount == 0 }
            .sortedBy { ((it.id xor (sessionSeed.toLong() + 17L)) * 2654435761L).toInt() }
            .take(18)
        val freshlyAdded = latest.take(18)
        val lossless = tracks.filter { it.isLossless }
        val totalDuration = tracks.sumOf { it.durationMs }
        val totalStorage = tracks.sumOf { it.sizeBytes }
        val totalPlays = tracks.sumOf { it.playCount }
        val topArtists = tracks
            .groupBy { it.artist.ifBlank { "Unknown Artist" } }
            .map { (name, list) ->
                com.takamura.domain.model.ArtistStat(
                    name = name,
                    playCount = list.sumOf { it.playCount },
                    trackCount = list.size,
                    representativeTrack = list.maxByOrNull { it.playCount } ?: list.firstOrNull()
                )
            }
            .sortedWith(compareByDescending<com.takamura.domain.model.ArtistStat> { it.playCount }.thenByDescending { it.trackCount })
            .take(6)

        LibraryUiState(
            allTracks = tracks,
            latestTracks = latest,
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
            topArtists = topArtists,
            totalDurationMs = totalDuration,
            totalStorageBytes = totalStorage,
            totalPlayCount = totalPlays,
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

    private fun postNotice(msg: String) {
        viewModelScope.launch {
            _toastMessage.value = msg
            delay(2200L)
            if (_toastMessage.value == msg) _toastMessage.value = null
        }
    }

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
        if (granted) {
            repo.triggerRescan()
            postNotice("Library rescanned")
        }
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
    fun playNext(track: Track) {
        playback.playNext(track)
        postNotice("Queued next: ${track.title}")
    }
    fun addToQueue(track: Track) {
        playback.addToQueue(track)
        postNotice("Added to queue")
    }
    fun jumpToQueueIndex(index: Int) = playback.jumpToQueueIndex(index)
    fun removeFromQueue(index: Int) = playback.removeFromQueue(index)
    fun moveQueueItem(fromIndex: Int, toIndex: Int) = playback.moveQueueItem(fromIndex, toIndex)
    fun clearUpcomingQueue() = playback.clearUpcomingQueue()
    fun toggleABLoop() = playback.toggleABLoop()
    fun clearABLoop() = playback.clearABLoop()
    fun adjustLyricOffsetMs(deltaMs: Long) = playback.adjustLyricOffsetMs(deltaMs)
    fun resetLyricOffset() = playback.resetLyricOffset()
    fun togglePlayPause() = playback.togglePlayPause()
    fun skipNext() = playback.skipNext()
    fun skipPrevious() = playback.skipPrevious()
    fun seekByMs(deltaMs: Long) = playback.seekByMs(deltaMs)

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
        if (name.isNotBlank()) {
            repo.createPlaylist(name)
            postNotice("Created playlist \"$name\"")
        }
    }

    fun createPlaylistAndAddTrack(name: String, trackId: Long) = viewModelScope.launch {
        if (name.isNotBlank()) {
            repo.createPlaylistAndAddTrack(name, trackId)
            postNotice("Saved to \"$name\"")
        }
    }

    fun renamePlaylist(playlistId: Long, newName: String) = viewModelScope.launch {
        if (newName.isNotBlank()) {
            repo.renamePlaylist(playlistId, newName)
            postNotice("Renamed to \"$newName\"")
        }
    }

    fun deletePlaylist(playlistId: Long) = viewModelScope.launch {
        repo.deletePlaylist(playlistId)
        postNotice("Playlist deleted")
    }

    fun addTrackToPlaylist(playlistId: Long, trackId: Long) = viewModelScope.launch {
        repo.addTrackToPlaylist(playlistId, trackId)
        postNotice("Added to playlist")
    }

    fun removeTrackFromPlaylist(playlistId: Long, trackId: Long) = viewModelScope.launch {
        repo.removeTrackFromPlaylist(playlistId, trackId)
        postNotice("Removed from playlist")
    }

    fun exportPlaylistM3u(playlistName: String, tracks: List<Track>) = viewModelScope.launch {
        val fileName = repo.exportPlaylistM3u(playlistName, tracks)
        if (fileName != null) {
            postNotice("Exported Downloads/$fileName")
        } else {
            postNotice("Could not export playlist")
        }
    }

    fun clearPlayHistory() = viewModelScope.launch {
        repo.clearPlayHistory()
        postNotice("Listening history cleared")
    }

    // Multi-Select Batch Operations
    fun batchPlayNext(tracks: List<Track>) {
        if (tracks.isEmpty()) return
        tracks.asReversed().forEach { playback.playNext(it) }
        postNotice("Queued ${tracks.size} tracks next")
    }

    fun batchAddToQueue(tracks: List<Track>) {
        if (tracks.isEmpty()) return
        tracks.forEach { playback.addToQueue(it) }
        postNotice("Added ${tracks.size} tracks to queue")
    }

    fun batchFavorite(tracks: List<Track>) = viewModelScope.launch {
        if (tracks.isEmpty()) return@launch
        val unloved = tracks.filter { !it.isFavorite }
        val targets = unloved.ifEmpty { tracks }
        targets.forEach { repo.toggleFavorite(it.id, it.isFavorite) }
        postNotice(if (unloved.isNotEmpty()) "Loved ${unloved.size} tracks" else "Removed ${tracks.size} from Loved")
    }

    fun batchAddToPlaylist(playlistId: Long, trackIds: List<Long>) = viewModelScope.launch {
        if (trackIds.isEmpty()) return@launch
        trackIds.forEach { repo.addTrackToPlaylist(playlistId, it) }
        postNotice("Added ${trackIds.size} tracks to playlist")
    }

    fun createPlaylistAndAddTracks(name: String, trackIds: List<Long>) = viewModelScope.launch {
        if (name.isBlank() || trackIds.isEmpty()) return@launch
        val first = trackIds.first()
        repo.createPlaylistAndAddTrack(name, first)
        if (trackIds.size > 1) {
            delay(150L)
            val created = libraryState.value.playlists.firstOrNull { it.name == name }
            if (created != null) {
                trackIds.drop(1).forEach { repo.addTrackToPlaylist(created.id, it) }
            }
        }
        postNotice("Saved ${trackIds.size} tracks to \"$name\"")
    }

    // Custom Offline Lyrics
    suspend fun readCustomLyricsRaw(trackId: Long): String = repo.readCustomLyricsRaw(trackId)

    fun saveCustomLyrics(trackId: Long, rawText: String) = viewModelScope.launch {
        val ok = repo.saveCustomLyrics(trackId, rawText)
        if (ok) {
            playback.reloadCurrentLyrics()
            postNotice(if (rawText.isBlank()) "Custom lyrics cleared" else "Lyrics saved offline")
        }
    }

    // Sound Studio & DSP
    fun setEqEnabled(enabled: Boolean) = fx.setEnabled(enabled)
    fun applyEqPreset(index: Int) = fx.applyPreset(index)
    fun setEqBandLevel(bandIdx: Int, levelMb: Int) = fx.setBandLevel(bandIdx, levelMb)
    fun setBassBoost(strength: Int) = fx.setBassBoost(strength)
    fun setLoudnessGain(gainMb: Int) = fx.setLoudnessGain(gainMb)
    fun setReverbPreset(preset: ReverbPresetUi) = fx.setReverbPreset(preset)
    fun resetEqToFlat() {
        fx.applyPreset(0)
        fx.setBassBoost(0)
        fx.setLoudnessGain(0)
        fx.setReverbPreset(ReverbPresetUi.OFF)
        postNotice("Sound Studio reset to Flat")
    }

    // Preferences
    fun setAmoledBlack(enabled: Boolean) = viewModelScope.launch { repo.prefsRepo.setAmoledBlack(enabled) }
    fun setThemePreset(preset: ThemePreset) = viewModelScope.launch { repo.prefsRepo.setThemePreset(preset) }
    fun setUiFontScale(scale: com.takamura.domain.model.UiFontScale) = viewModelScope.launch { repo.prefsRepo.setUiFontScale(scale) }
    fun setFluidShader(enabled: Boolean) = viewModelScope.launch { repo.prefsRepo.setFluidShader(enabled) }
    fun setWavySeekbar(enabled: Boolean) = viewModelScope.launch { repo.prefsRepo.setWavySeekbar(enabled) }
    fun setScrubberStyle(style: com.takamura.domain.model.ScrubberStyle) = viewModelScope.launch { repo.prefsRepo.setScrubberStyle(style) }
    fun setDateHeadersEnabled(enabled: Boolean) = viewModelScope.launch { repo.prefsRepo.setDateHeadersEnabled(enabled) }
    fun setDefaultStageStyle(style: PlayerStageStyle) = viewModelScope.launch { repo.prefsRepo.setDefaultStageStyle(style) }
    fun setPitchLockedSpeed(enabled: Boolean) = viewModelScope.launch { repo.prefsRepo.setPitchLockedSpeed(enabled) }
    fun setAudioOffload(enabled: Boolean) = viewModelScope.launch { repo.prefsRepo.setAudioOffload(enabled) }
    fun setSkipSilence(enabled: Boolean) = viewModelScope.launch { repo.prefsRepo.setSkipSilence(enabled) }
    fun setSmoothFade(enabled: Boolean) = viewModelScope.launch { repo.prefsRepo.setSmoothFade(enabled) }
    fun setMinDurationSec(sec: Int) = viewModelScope.launch { repo.prefsRepo.setMinDurationSec(sec) }
    fun toggleExcludedFolder(path: String) = viewModelScope.launch { repo.prefsRepo.toggleExcludedFolder(path) }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            TakamuraViewModel(container) as T
    }
}
