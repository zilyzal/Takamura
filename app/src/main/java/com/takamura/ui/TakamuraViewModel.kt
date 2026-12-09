package com.takamura.ui

import android.net.Uri
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.takamura.AppContainer
import com.takamura.data.artwork.ArtworkEngine
import com.takamura.data.local.ListeningEventEntity
import com.takamura.domain.model.Album
import com.takamura.domain.model.AlbumStat
import com.takamura.domain.model.Artist
import com.takamura.domain.model.ArtistStat
import com.takamura.domain.model.ArtworkPalette
import com.takamura.domain.model.AudioStreamInfo
import com.takamura.domain.model.DailyListeningPoint
import com.takamura.domain.model.EqualizerState
import com.takamura.domain.model.ListeningArchetype
import com.takamura.domain.model.MusicFolder
import com.takamura.domain.model.PlaybackMetaState
import com.takamura.domain.model.PlaybackProgressState
import com.takamura.domain.model.PlayerStageStyle
import com.takamura.domain.model.Playlist
import com.takamura.domain.model.QueueBookmark
import com.takamura.domain.model.ReverbPresetUi
import com.takamura.domain.model.ScrubberStyle
import com.takamura.domain.model.SortOrder
import com.takamura.domain.model.ThemePreset
import com.takamura.domain.model.Track
import com.takamura.domain.model.UiFontScale
import com.takamura.domain.model.UserPrefs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar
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
    val topArtists: List<ArtistStat> = emptyList(),
    val totalDurationMs: Long = 0L,
    val totalStorageBytes: Long = 0L,
    val totalPlayCount: Int = 0,
    val searchQuery: String = "",
    val sortOrder: SortOrder = SortOrder.TITLE,
    val hasAudioPermission: Boolean = false,
    val pinnedTracks: List<Track> = emptyList(),
    val topAlbums: List<AlbumStat> = emptyList(),
    val dailyHeatmap: List<DailyListeningPoint> = emptyList(),
    val currentStreakDays: Int = 0,
    val longestStreakDays: Int = 0,
    val listeningArchetype: ListeningArchetype = ListeningArchetype(
        "Quiet Collector",
        "静聴家",
        "Building your listening signature."
    ),
    val queueBookmarks: List<QueueBookmark> = emptyList(),
    val hiResVault: List<Track> = emptyList(),
    val shortBursts: List<Track> = emptyList(),
    val longJourneys: List<Track> = emptyList(),
    val decadeMixes: Map<String, List<Track>> = emptyMap()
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
    val trackTransitionDirection: StateFlow<Int> = playback.trackTransitionDirection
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
        playback.onSleepTimerExtended = {
            postNotice("Sleep timer extended +10m")
        }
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
            repo.prefsRepo.prefs
                .distinctUntilChangedBy { it.sleepFadeSec }
                .collect { prefs ->
                    playback.setSleepFadeSec(prefs.sleepFadeSec)
                }
        }

        viewModelScope.launch {
            repo.prefsRepo.prefs
                .distinctUntilChangedBy { it.sleepShakeToExtend }
                .collect { prefs ->
                    playback.setSleepShakeToExtend(prefs.sleepShakeToExtend)
                }
        }

        viewModelScope.launch {
            repo.prefsRepo.prefs
                .distinctUntilChangedBy { it.insertAfterLastQueued }
                .collect { prefs ->
                    playback.setInsertAfterLastQueued(prefs.insertAfterLastQueued)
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

    private val sortOrderFlow = repo.prefsRepo.prefs
        .map { it.sortOrder }
        .distinctUntilChanged()

    private val baseLibraryFlow = combine(
        combine(repo.tracksFlow, repo.playlistsFlow, sortOrderFlow) { tracks, playlists, sortOrder ->
            Triple(tracks, playlists, sortOrder)
        },
        combine(repo.listeningEventsFlow, repo.queueBookmarksFlow, permissionFlow) { events, bookmarks, hasPerm ->
            Triple(events, bookmarks, hasPerm)
        }
    ) { (tracks, playlists, sortOrder), (events, bookmarks, hasPerm) ->
        val latest = tracks.sortedByDescending { it.dateAddedSec }

        val sorted = when (sortOrder) {
            SortOrder.TITLE -> tracks.sortedBy { it.title.lowercase() }
            SortOrder.ARTIST -> tracks.sortedWith(compareBy({ it.artist.lowercase() }, { it.title.lowercase() }))
            SortOrder.ALBUM -> tracks.sortedWith(compareBy({ it.album.lowercase() }, { it.trackNumber }, { it.title.lowercase() }))
            SortOrder.RECENTLY_ADDED -> latest
            SortOrder.DURATION -> tracks.sortedByDescending { it.durationMs }
            SortOrder.MOST_PLAYED -> tracks.sortedWith(compareByDescending<Track> { it.playCount }.thenBy { it.title.lowercase() })
        }

        val pinnedTracks = sorted.filter { it.isPinned }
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
        val hiResVault = tracks
            .filter { it.isLossless }
            .sortedWith(compareByDescending<Track> { it.bitrateKbps }.thenByDescending { it.sizeBytes })
        val shortBursts = tracks
            .filter { it.durationMs in 1L..180_000L }
            .sortedBy { it.durationMs }
            .take(24)
        val longJourneys = tracks
            .filter { it.durationMs >= 360_000L }
            .sortedByDescending { it.durationMs }
            .take(24)
        val decadeMixes = tracks
            .filter { it.year in 1920..2099 }
            .groupBy { "${(it.year / 10) * 10}s" }
            .entries
            .sortedByDescending { it.key }
            .associate { it.key to it.value }

        val albums = repo.deriveAlbums(tracks)
        val artists = repo.deriveArtists(tracks)
        val folders = repo.deriveFolders(tracks)

        val totalDuration = tracks.sumOf { it.durationMs }
        val totalStorage = tracks.sumOf { it.sizeBytes }
        val totalPlays = tracks.sumOf { it.playCount }

        val topArtists = tracks
            .groupBy { it.artist.ifBlank { "Unknown Artist" } }
            .map { (name, list) ->
                ArtistStat(
                    name = name,
                    playCount = list.sumOf { it.playCount },
                    trackCount = list.size,
                    representativeTrack = list.maxByOrNull { it.playCount } ?: list.firstOrNull()
                )
            }
            .sortedWith(compareByDescending<ArtistStat> { it.playCount }.thenByDescending { it.trackCount })
            .take(6)

        val playsByAlbumId = tracks
            .groupBy { if (it.albumId > 0L) it.albumId else it.album.lowercase().hashCode().toLong() }
            .mapValues { (_, list) -> list.sumOf { it.playCount } }

        val topAlbums = albums
            .map { alb -> AlbumStat(album = alb, playCount = playsByAlbumId[alb.id] ?: 0) }
            .sortedWith(compareByDescending<AlbumStat> { it.playCount }.thenByDescending { it.album.trackCount })
            .take(6)

        val (dailyHeatmap, currentStreak, longestStreak) = computeHeatmapAndStreaks(events)
        val archetype = computeListeningArchetype(tracks, events, topArtists, totalPlays)

        LibraryUiState(
            allTracks = tracks,
            latestTracks = latest,
            filteredTracks = sorted,
            forYouPicks = forYou,
            favorites = favorites,
            recentlyPlayed = recentlyPlayed,
            mostPlayed = mostPlayed,
            forgottenGems = forgottenGems,
            freshlyAdded = freshlyAdded,
            losslessTracks = lossless,
            albums = albums,
            artists = artists,
            folders = folders,
            playlists = playlists,
            topArtists = topArtists,
            totalDurationMs = totalDuration,
            totalStorageBytes = totalStorage,
            totalPlayCount = totalPlays,
            searchQuery = "",
            sortOrder = sortOrder,
            hasAudioPermission = hasPerm,
            pinnedTracks = pinnedTracks,
            topAlbums = topAlbums,
            dailyHeatmap = dailyHeatmap,
            currentStreakDays = currentStreak,
            longestStreakDays = longestStreak,
            listeningArchetype = archetype,
            queueBookmarks = bookmarks,
            hiResVault = hiResVault,
            shortBursts = shortBursts,
            longJourneys = longJourneys,
            decadeMixes = decadeMixes
        )
    }.flowOn(Dispatchers.Default)

    // Search filtering runs downstream so keystrokes NEVER recompute albums/artists/folders/stats/mixes!
    val libraryState: StateFlow<LibraryUiState> = combine(
        baseLibraryFlow,
        searchQuery
    ) { base, query ->
        if (query.isBlank()) {
            base.copy(searchQuery = query)
        } else {
            val q = query.trim().lowercase()
            val filtered = base.filteredTracks.filter {
                it.title.lowercase().contains(q) ||
                    it.artist.lowercase().contains(q) ||
                    it.album.lowercase().contains(q) ||
                    it.folderName.lowercase().contains(q) ||
                    it.codecLabel.lowercase().contains(q)
            }
            base.copy(filteredTracks = filtered, searchQuery = query)
        }
    }
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = LibraryUiState(hasAudioPermission = repo.hasAudioPermission())
        )

    private fun computeHeatmapAndStreaks(
        events: List<ListeningEventEntity>
    ): Triple<List<DailyListeningPoint>, Int, Int> {
        val todayEpoch = System.currentTimeMillis() / 86_400_000L
        val grouped = events.groupBy { it.dayEpoch }

        val heatmap = (27 downTo 0).map { offset ->
            val day = todayEpoch - offset.toLong()
            val dayEvents = grouped[day].orEmpty()
            DailyListeningPoint(
                dayEpoch = day,
                playCount = dayEvents.size,
                listenedMs = dayEvents.sumOf { it.listenedMs }
            )
        }

        val activeDays = grouped.keys.sorted()
        if (activeDays.isEmpty()) {
            return Triple(heatmap, 0, 0)
        }

        var longest = 1
        var run = 1
        for (i in 1 until activeDays.size) {
            if (activeDays[i] == activeDays[i - 1] + 1L) {
                run += 1
                if (run > longest) longest = run
            } else {
                run = 1
            }
        }

        val activeSet = activeDays.toHashSet()
        var current = 0
        var cursor = when {
            todayEpoch in activeSet -> todayEpoch
            (todayEpoch - 1L) in activeSet -> todayEpoch - 1L
            else -> -1L
        }
        while (cursor >= 0L && cursor in activeSet) {
            current += 1
            cursor -= 1L
        }

        return Triple(heatmap, current, longest)
    }

    private fun computeListeningArchetype(
        tracks: List<Track>,
        events: List<ListeningEventEntity>,
        topArtists: List<ArtistStat>,
        totalPlays: Int
    ): ListeningArchetype {
        if (totalPlays == 0 && events.isEmpty()) {
            return ListeningArchetype(
                title = "Quiet Collector",
                jpTitle = "静聴家",
                summary = "Building your listening signature."
            )
        }

        if (events.size >= 4) {
            val cal = Calendar.getInstance()
            val lateNightCount = events.count { ev ->
                cal.timeInMillis = ev.playedAtMs
                val hr = cal.get(Calendar.HOUR_OF_DAY)
                hr >= 22 || hr < 4
            }
            if (lateNightCount.toFloat() / events.size >= 0.42f) {
                return ListeningArchetype(
                    title = "Midnight Audiophile",
                    jpTitle = "深夜聴者",
                    summary = "Most immersed during quiet late-night sessions."
                )
            }
        }

        val losslessRatio = if (tracks.isNotEmpty()) {
            tracks.count { it.isLossless }.toFloat() / tracks.size
        } else 0f
        if (losslessRatio >= 0.45f) {
            return ListeningArchetype(
                title = "Master Tape Purist",
                jpTitle = "原盤主義",
                summary = "Curates uncompressed lossless studio recordings."
            )
        }

        val playedTracks = tracks.filter { it.playCount > 0 }
        val avgPlayedMs = if (playedTracks.isNotEmpty()) {
            playedTracks.sumOf { it.durationMs } / playedTracks.size
        } else 0L
        if (avgPlayedMs >= 300_000L) {
            return ListeningArchetype(
                title = "Deep Album Voyager",
                jpTitle = "長編探求",
                summary = "Savors expansive, long-form acoustic journeys."
            )
        }

        val topArtistShare = if (totalPlays > 0 && topArtists.isNotEmpty()) {
            topArtists.first().playCount.toFloat() / totalPlays
        } else 0f
        if (topArtistShare >= 0.35f) {
            return ListeningArchetype(
                title = "Devoted Patron",
                jpTitle = "一途愛好",
                summary = "Returns faithfully to signature artists and records."
            )
        }

        val distinctPlayedArtists = playedTracks.map { it.artist }.distinct().size
        if (distinctPlayedArtists >= 10) {
            return ListeningArchetype(
                title = "Sonic Nomad",
                jpTitle = "音旅人",
                summary = "Explores wide sonic landscapes across every session."
            )
        }

        return ListeningArchetype(
            title = "Studio Connoisseur",
            jpTitle = "音響通",
            summary = "Balanced daily curation across your private archive."
        )
    }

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

    fun saveCurrentABLoop() {
        if (playback.saveCurrentABLoop()) {
            postNotice("A–B loop saved to track")
        } else {
            postNotice("Set both A and B points first")
        }
    }

    fun clearSavedABLoop() {
        playback.clearSavedABLoop()
        postNotice("Saved A–B loop cleared")
    }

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

    fun togglePinTrack(track: Track) = viewModelScope.launch {
        repo.togglePinTrack(track.id, track.isPinned)
        postNotice(if (track.isPinned) "Unpinned \"${track.title}\"" else "Pinned \"${track.title}\"")
    }

    suspend fun inspectAudioStream(track: Track): AudioStreamInfo = repo.inspectAudioStream(track)

    // Queue Bookmarks & Save Queue as Playlist
    fun saveCurrentQueueAsPlaylist(name: String) = viewModelScope.launch {
        val queueIds = playbackState.value.queue.map { it.id }.filter { it > 0L }
        val cleanName = name.trim()
        if (cleanName.isBlank() || queueIds.isEmpty()) return@launch
        val newId = repo.createPlaylist(cleanName)
        repo.addTracksToPlaylist(newId, queueIds)
        postNotice("Saved ${queueIds.size} tracks to \"$cleanName\"")
    }

    fun saveQueueBookmark(name: String) = viewModelScope.launch {
        val meta = playbackState.value
        val prog = progressState.value
        val queueIds = meta.queue.map { it.id }.filter { it > 0L }
        if (queueIds.isEmpty()) {
            postNotice("Queue is empty")
            return@launch
        }
        val label = name.trim().ifBlank { meta.currentTrack?.title ?: "Session Bookmark" }
        repo.saveQueueBookmark(
            name = label,
            trackIds = queueIds,
            currentIndex = meta.currentIndex.coerceAtLeast(0),
            positionMs = prog.positionMs.coerceAtLeast(0L)
        )
        postNotice("Bookmarked queue \"$label\"")
    }

    fun restoreQueueBookmark(bookmark: QueueBookmark) {
        val ok = playback.restoreQueueBookmark(bookmark, libraryState.value.allTracks)
        if (ok) {
            postNotice("Restored \"${bookmark.name}\"")
        } else {
            postNotice("Bookmarked tracks no longer found")
        }
    }

    fun deleteQueueBookmark(id: Long) = viewModelScope.launch {
        repo.deleteQueueBookmark(id)
        postNotice("Bookmark removed")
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

    fun importPlaylistM3u(uri: Uri, fallbackName: String) = viewModelScope.launch {
        val (name, count) = repo.importPlaylistM3u(uri, fallbackName, libraryState.value.allTracks)
        if (count > 0) {
            postNotice("Imported \"$name\" ($count tracks)")
        } else {
            postNotice("No matching library tracks found")
        }
    }

    fun clearPlayHistory() = viewModelScope.launch {
        repo.clearPlayHistory()
        repo.clearListeningEvents()
        postNotice("Listening history cleared")
    }

    // Multi-Select Batch Operations
    fun batchPlayNext(tracks: List<Track>) {
        if (tracks.isEmpty()) return
        playback.playNextBatch(tracks)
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
        repo.addTracksToPlaylist(playlistId, trackIds)
        postNotice("Added ${trackIds.size} tracks to playlist")
    }

    fun createPlaylistAndAddTracks(name: String, trackIds: List<Long>) = viewModelScope.launch {
        val cleanName = name.trim()
        if (cleanName.isBlank() || trackIds.isEmpty()) return@launch
        val newId = repo.createPlaylist(cleanName)
        repo.addTracksToPlaylist(newId, trackIds)
        postNotice("Saved ${trackIds.size} tracks to \"$cleanName\"")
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
    fun setVirtualizer(strength: Int) = fx.setVirtualizer(strength)
    fun setReverbPreset(preset: ReverbPresetUi) = fx.setReverbPreset(preset)
    fun resetEqToFlat() {
        fx.applyPreset(0)
        fx.setBassBoost(0)
        fx.setLoudnessGain(0)
        fx.setVirtualizer(0)
        fx.setReverbPreset(ReverbPresetUi.OFF)
        postNotice("Sound Studio reset to Flat")
    }

    // Preferences
    fun setAmoledBlack(enabled: Boolean) = viewModelScope.launch { repo.prefsRepo.setAmoledBlack(enabled) }
    fun setThemePreset(preset: ThemePreset) = viewModelScope.launch { repo.prefsRepo.setThemePreset(preset) }
    fun setUiFontScale(scale: UiFontScale) = viewModelScope.launch { repo.prefsRepo.setUiFontScale(scale) }
    fun setFluidShader(enabled: Boolean) = viewModelScope.launch { repo.prefsRepo.setFluidShader(enabled) }
    fun setWavySeekbar(enabled: Boolean) = viewModelScope.launch { repo.prefsRepo.setWavySeekbar(enabled) }
    fun setScrubberStyle(style: ScrubberStyle) = viewModelScope.launch { repo.prefsRepo.setScrubberStyle(style) }
    fun setDateHeadersEnabled(enabled: Boolean) = viewModelScope.launch { repo.prefsRepo.setDateHeadersEnabled(enabled) }
    fun setDefaultStageStyle(style: PlayerStageStyle) = viewModelScope.launch { repo.prefsRepo.setDefaultStageStyle(style) }
    fun setPitchLockedSpeed(enabled: Boolean) = viewModelScope.launch { repo.prefsRepo.setPitchLockedSpeed(enabled) }
    fun setAudioOffload(enabled: Boolean) = viewModelScope.launch { repo.prefsRepo.setAudioOffload(enabled) }
    fun setSkipSilence(enabled: Boolean) = viewModelScope.launch { repo.prefsRepo.setSkipSilence(enabled) }
    fun setSmoothFade(enabled: Boolean) = viewModelScope.launch { repo.prefsRepo.setSmoothFade(enabled) }
    fun setMinDurationSec(sec: Int) = viewModelScope.launch { repo.prefsRepo.setMinDurationSec(sec) }
    fun toggleExcludedFolder(path: String) = viewModelScope.launch { repo.prefsRepo.toggleExcludedFolder(path) }
    fun setAudioBalance(balance: Float) = viewModelScope.launch { repo.prefsRepo.setAudioBalance(balance) }
    fun setMonoDownmix(enabled: Boolean) = viewModelScope.launch { repo.prefsRepo.setMonoDownmix(enabled) }
    fun setLiveFftEnabled(enabled: Boolean) = viewModelScope.launch { repo.prefsRepo.setLiveFftEnabled(enabled) }
    fun setSleepFadeSec(sec: Int) = viewModelScope.launch { repo.prefsRepo.setSleepFadeSec(sec) }
    fun setSleepShakeToExtend(enabled: Boolean) = viewModelScope.launch { repo.prefsRepo.setSleepShakeToExtend(enabled) }
    fun setInsertAfterLastQueued(enabled: Boolean) = viewModelScope.launch { repo.prefsRepo.setInsertAfterLastQueued(enabled) }
    fun setHolographicTiltEnabled(enabled: Boolean) = viewModelScope.launch { repo.prefsRepo.setHolographicTiltEnabled(enabled) }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            TakamuraViewModel(container) as T
    }
}
