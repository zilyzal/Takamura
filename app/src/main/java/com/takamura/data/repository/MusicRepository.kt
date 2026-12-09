package com.takamura.data.repository

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import android.provider.OpenableColumns
import com.takamura.data.artwork.ArtworkEngine
import com.takamura.data.local.FavoriteEntity
import com.takamura.data.local.ListeningEventDao
import com.takamura.data.local.ListeningEventEntity
import com.takamura.data.local.MusicDao
import com.takamura.data.local.PlayHistoryEntity
import com.takamura.data.local.PlaylistEntity
import com.takamura.data.local.PlaylistTrackEntity
import com.takamura.data.local.PreferencesRepository
import com.takamura.data.local.QueueBookmarkDao
import com.takamura.data.local.QueueBookmarkEntity
import com.takamura.data.local.TrackExtrasDao
import com.takamura.data.local.TrackExtrasEntity
import com.takamura.data.scanner.MediaLibraryScanner
import com.takamura.domain.model.Album
import com.takamura.domain.model.Artist
import com.takamura.domain.model.ArtworkPalette
import com.takamura.domain.model.AudioStreamInfo
import com.takamura.domain.model.LyricLine
import com.takamura.domain.model.MusicFolder
import com.takamura.domain.model.Playlist
import com.takamura.domain.model.QueueBookmark
import com.takamura.domain.model.Track
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStreamReader

class MusicRepository(
    private val context: Context,
    val artworkEngine: ArtworkEngine,
    private val scanner: MediaLibraryScanner,
    private val dao: MusicDao,
    private val listeningEventDao: ListeningEventDao,
    private val trackExtrasDao: TrackExtrasDao,
    private val queueBookmarkDao: QueueBookmarkDao,
    val prefsRepo: PreferencesRepository
) {
    private val repoScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val refreshTrigger = MutableStateFlow(0)

    private val rawTracksFlow: Flow<List<Track>> = scanner.observeRawTracks(refreshTrigger)
        .shareIn(repoScope, SharingStarted.WhileSubscribed(5000), replay = 1)

    // Unfiltered folders so Settings Folder Blacklist can display & unhide excluded directories
    val allFoldersFlow: Flow<List<MusicFolder>> = rawTracksFlow
        .map { deriveFolders(it) }
        .flowOn(Dispatchers.Default)

    private val libraryFilterPrefsFlow: Flow<Pair<Int, Set<String>>> = prefsRepo.prefs
        .map { it.minDurationSec to it.excludedFolders }
        .distinctUntilChanged()

    val trackExtrasFlow: Flow<List<TrackExtrasEntity>> = trackExtrasDao.observeAll()

    val listeningEventsFlow: Flow<List<ListeningEventEntity>> = listeningEventDao.observeAllEvents()

    val queueBookmarksFlow: Flow<List<QueueBookmark>> = queueBookmarkDao.observeAll()
        .map { list ->
            list.map { entity ->
                val ids = if (entity.trackIdsCsv.isBlank()) {
                    emptyList()
                } else {
                    entity.trackIdsCsv.split(',').mapNotNull { it.toLongOrNull() }
                }
                QueueBookmark(
                    id = entity.id,
                    name = entity.name,
                    trackIds = ids,
                    currentIndex = entity.currentIndex,
                    positionMs = entity.positionMs,
                    createdAtMs = entity.createdAtMs
                )
            }
        }
        .flowOn(Dispatchers.Default)

    val tracksFlow: Flow<List<Track>> = combine(
        rawTracksFlow,
        dao.observeFavoriteIds(),
        dao.observePlayHistory(),
        trackExtrasFlow,
        libraryFilterPrefsFlow
    ) { rawTracks, favIds, historyList, extrasList, (minDurationSec, excludedFolders) ->
        val favSet = favIds.toHashSet()
        val historyMap = historyList.associateBy { it.trackId }
        val pinnedSet = extrasList.asSequence()
            .filter { it.isPinned }
            .map { it.trackId }
            .toHashSet()
        val minMs = minDurationSec * 1000L

        rawTracks
            .asSequence()
            .filter { it.durationMs >= minMs && it.folderPath !in excludedFolders }
            .map { t ->
                val hist = historyMap[t.id]
                t.copy(
                    isFavorite = t.id in favSet,
                    playCount = hist?.playCount ?: 0,
                    lastPlayedMs = hist?.lastPlayedMs ?: 0L,
                    isPinned = t.id in pinnedSet
                )
            }
            .toList()
    }
        .flowOn(Dispatchers.Default)
        .shareIn(repoScope, SharingStarted.WhileSubscribed(5000), replay = 1)

    val playlistsFlow: Flow<List<Playlist>> = combine(
        dao.observePlaylists(),
        dao.observeAllPlaylistTracks(),
        tracksFlow
    ) { playlists, crossRefs, tracks ->
        val trackById = tracks.associateBy { it.id }
        val grouped = crossRefs.groupBy { it.playlistId }
        playlists.map { pl ->
            val ids = grouped[pl.id]?.map { it.trackId }.orEmpty()
            val repTrack = ids.firstNotNullOfOrNull { trackById[it] }
            Playlist(
                id = pl.id,
                name = pl.name,
                trackIds = ids,
                representativeTrack = repTrack
            )
        }
    }.flowOn(Dispatchers.Default)

    fun hasAudioPermission(): Boolean = scanner.hasAudioPermission()

    fun triggerRescan() {
        artworkEngine.clearMissingCache()
        refreshTrigger.value += 1
    }

    fun deriveAlbums(tracks: List<Track>): List<Album> =
        tracks.groupBy { if (it.albumId > 0L) it.albumId else it.album.lowercase().hashCode().toLong() }
            .map { (albumId, items) ->
                val first = items.first()
                Album(
                    id = albumId,
                    name = first.album,
                    artist = first.artist,
                    artworkUri = first.artworkUri,
                    representativeTrackUri = first.contentUri,
                    representativeFilePath = first.filePath,
                    year = items.maxOfOrNull { it.year } ?: 0,
                    trackCount = items.size,
                    totalDurationMs = items.sumOf { it.durationMs }
                )
            }
            .sortedBy { it.name.lowercase() }

    fun deriveArtists(tracks: List<Track>): List<Artist> =
        tracks.groupBy { it.artist }
            .map { (artistName, items) ->
                val first = items.firstOrNull()
                Artist(
                    name = artistName,
                    artworkUri = first?.artworkUri,
                    representativeTrack = first,
                    albumCount = items.map { it.albumId }.distinct().size,
                    trackCount = items.size
                )
            }
            .sortedBy { it.name.lowercase() }

    fun deriveFolders(tracks: List<Track>): List<MusicFolder> =
        tracks.groupBy { it.folderPath }
            .map { (path, items) ->
                val first = items.first()
                MusicFolder(
                    name = first.folderName,
                    path = path,
                    trackCount = items.size,
                    representativeTrack = first
                )
            }
            .sortedBy { it.name.lowercase() }

    suspend fun toggleFavorite(trackId: Long, currentlyFavorite: Boolean) {
        if (currentlyFavorite) {
            dao.removeFavorite(trackId)
        } else {
            dao.addFavorite(FavoriteEntity(trackId))
        }
    }

    suspend fun recordPlay(trackId: Long) {
        val existing = dao.getPlayHistory(trackId)
        dao.upsertPlayHistory(
            PlayHistoryEntity(
                trackId = trackId,
                playCount = (existing?.playCount ?: 0) + 1,
                lastPlayedMs = System.currentTimeMillis()
            )
        )
    }

    suspend fun clearPlayHistory() {
        dao.clearPlayHistory()
    }

    suspend fun recordListeningEvent(
        trackId: Long,
        artistName: String,
        listenedMs: Long,
        playedAtMs: Long = System.currentTimeMillis()
    ) {
        if (trackId <= 0L || listenedMs <= 0L) return
        val dayEpoch = playedAtMs / 86_400_000L
        listeningEventDao.insertEvent(
            ListeningEventEntity(
                trackId = trackId,
                artistName = artistName.ifBlank { "Unknown Artist" },
                playedAtMs = playedAtMs,
                listenedMs = listenedMs,
                dayEpoch = dayEpoch
            )
        )
    }

    suspend fun clearListeningEvents() {
        listeningEventDao.clearAll()
    }

    suspend fun getTrackExtras(trackId: Long): TrackExtrasEntity? {
        if (trackId <= 0L) return null
        return trackExtrasDao.getForTrack(trackId)
    }

    suspend fun togglePinTrack(trackId: Long, currentlyPinned: Boolean) {
        if (trackId <= 0L) return
        val existing = trackExtrasDao.getForTrack(trackId)
        val nextPinned = !currentlyPinned
        val updated = (existing ?: TrackExtrasEntity(trackId = trackId)).copy(
            isPinned = nextPinned,
            pinnedAtMs = if (nextPinned) System.currentTimeMillis() else 0L
        )
        trackExtrasDao.upsert(updated)
    }

    suspend fun saveTrackLoop(trackId: Long, loopAMs: Long?, loopBMs: Long?) {
        if (trackId <= 0L) return
        val existing = trackExtrasDao.getForTrack(trackId)
        val updated = (existing ?: TrackExtrasEntity(trackId = trackId)).copy(
            savedLoopAMs = loopAMs,
            savedLoopBMs = loopBMs
        )
        trackExtrasDao.upsert(updated)
    }

    suspend fun saveTrackLyricOffset(trackId: Long, offsetMs: Long) {
        if (trackId <= 0L) return
        val existing = trackExtrasDao.getForTrack(trackId)
        val updated = (existing ?: TrackExtrasEntity(trackId = trackId)).copy(
            lyricOffsetMs = offsetMs.coerceIn(-3000L, 3000L)
        )
        trackExtrasDao.upsert(updated)
    }

    suspend fun saveQueueBookmark(
        name: String,
        trackIds: List<Long>,
        currentIndex: Int,
        positionMs: Long
    ): Long {
        val cleanName = name.trim().ifBlank { "Session Bookmark" }
        val trimmed = trackIds.take(400)
        return queueBookmarkDao.insert(
            QueueBookmarkEntity(
                name = cleanName,
                trackIdsCsv = trimmed.joinToString(","),
                currentIndex = currentIndex.coerceIn(0, (trimmed.size - 1).coerceAtLeast(0)),
                positionMs = positionMs.coerceAtLeast(0L),
                createdAtMs = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteQueueBookmark(id: Long) {
        queueBookmarkDao.delete(id)
    }

    suspend fun createPlaylist(name: String): Long =
        dao.insertPlaylist(PlaylistEntity(name = name.trim()))

    suspend fun createPlaylistAndAddTrack(name: String, trackId: Long): Long {
        val id = dao.insertPlaylist(PlaylistEntity(name = name.trim()))
        addTrackToPlaylist(id, trackId)
        return id
    }

    suspend fun renamePlaylist(playlistId: Long, newName: String) {
        if (newName.isNotBlank()) {
            dao.renamePlaylist(playlistId, newName.trim())
        }
    }

    suspend fun deletePlaylist(playlistId: Long) {
        dao.deletePlaylistTracks(playlistId)
        dao.deletePlaylist(playlistId)
    }

    suspend fun addTrackToPlaylist(playlistId: Long, trackId: Long) {
        val nextPos = dao.nextPlaylistPosition(playlistId)
        dao.addTrackToPlaylist(
            PlaylistTrackEntity(
                playlistId = playlistId,
                trackId = trackId,
                position = nextPos
            )
        )
    }

    suspend fun addTracksToPlaylist(playlistId: Long, trackIds: List<Long>) {
        if (trackIds.isEmpty()) return
        val startPos = dao.nextPlaylistPosition(playlistId)
        val distinctIds = trackIds.distinct()
        val entities = distinctIds.mapIndexed { idx, trackId ->
            PlaylistTrackEntity(
                playlistId = playlistId,
                trackId = trackId,
                position = startPos + idx
            )
        }
        dao.addTracksToPlaylist(entities)
    }

    suspend fun removeTrackFromPlaylist(playlistId: Long, trackId: Long) {
        dao.removeTrackFromPlaylist(playlistId, trackId)
    }

    /**
     * Exports a local playlist as standard UTF-8 M3U8 into public Downloads via MediaStore
     * for full Android 13–17 Scoped Storage compliance.
     */
    suspend fun exportPlaylistM3u(playlistName: String, tracks: List<Track>): String? = withContext(Dispatchers.IO) {
        runCatching {
            val safeName = playlistName.replace(Regex("[^a-zA-Z0-9._ -]"), "_").trim().ifBlank { "playlist" }
            val fileName = "Takamura_${safeName}.m3u8"
            val content = buildString {
                appendLine("#EXTM3U")
                appendLine("#PLAYLIST:$playlistName")
                tracks.forEach { t ->
                    val sec = (t.durationMs / 1000L).coerceAtLeast(0L)
                    appendLine("#EXTINF:$sec,${t.artist} - ${t.title}")
                    appendLine(t.filePath.ifBlank { t.contentUri.toString() })
                }
            }

            val resolver = context.contentResolver
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                put(MediaStore.Downloads.MIME_TYPE, "audio/x-mpegurl")
                put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                put(MediaStore.Downloads.IS_PENDING, 1)
            }

            val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values) ?: return@runCatching null
            try {
                resolver.openOutputStream(uri)?.use { out ->
                    out.write(content.toByteArray(Charsets.UTF_8))
                    out.flush()
                } ?: throw IllegalStateException("Unable to open output stream for $uri")

                val readyValues = ContentValues().apply {
                    put(MediaStore.Downloads.IS_PENDING, 0)
                }
                resolver.update(uri, readyValues, null, null)
                fileName
            } catch (t: Throwable) {
                runCatching { resolver.delete(uri, null, null) }
                throw t
            }
        }.getOrNull()
    }

    /**
     * Imports a standard .m3u / .m3u8 playlist from a document Uri, matching entries against
     * the local library by exact path -> relative path -> filename -> artist/title metadata.
     */
    suspend fun importPlaylistM3u(
        uri: Uri,
        fallbackName: String,
        allTracks: List<Track>
    ): Pair<String, Int> = withContext(Dispatchers.IO) {
        val rawLines = runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).readLines()
            }
        }.getOrNull().orEmpty()

        val displayFileName = runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) c.getString(0) else null
            }
        }.getOrNull()
            ?.substringBeforeLast('.')
            ?.removePrefix("Takamura_")
            ?.trim()
            ?.takeIf { it.isNotBlank() }

        var playlistName = displayFileName ?: fallbackName.ifBlank { "Imported Playlist" }
        if (rawLines.isEmpty() || allTracks.isEmpty()) {
            return@withContext playlistName to 0
        }

        // Pre-index library for O(1) lookup across match tiers
        val byExactPath = HashMap<String, Track>(allTracks.size)
        val byRelPath = HashMap<String, Track>(allTracks.size)
        val byFileName = HashMap<String, Track>(allTracks.size)
        val byArtistTitle = HashMap<String, Track>(allTracks.size)
        val byTitleOnly = HashMap<String, Track>(allTracks.size)

        allTracks.forEach { t ->
            val normPath = t.filePath.replace('\\', '/').lowercase()
            if (normPath.isNotBlank()) {
                byExactPath.putIfAbsent(normPath, t)
                val fileName = normPath.substringAfterLast('/')
                if (fileName.isNotBlank()) {
                    byFileName.putIfAbsent(fileName, t)
                }
                val relKey = "${t.folderPath.replace('\\', '/').trimEnd('/').lowercase()}/$fileName"
                byRelPath.putIfAbsent(relKey, t)
            }
            val artistTitleKey = "${t.artist.trim().lowercase()} - ${t.title.trim().lowercase()}"
            byArtistTitle.putIfAbsent(artistTitleKey, t)
            byTitleOnly.putIfAbsent(t.title.trim().lowercase(), t)
        }

        val matchedIds = LinkedHashSet<Long>()
        var pendingExtInfMeta: String? = null

        for (raw in rawLines) {
            val line = raw.trim().trimStart('\uFEFF')
            if (line.isEmpty()) continue

            if (line.startsWith("#PLAYLIST:", ignoreCase = true)) {
                val headerName = line.substringAfter(':').trim()
                if (headerName.isNotBlank()) playlistName = headerName
                continue
            }
            if (line.startsWith("#EXTINF:", ignoreCase = true)) {
                pendingExtInfMeta = line.substringAfter(',', "").trim().takeIf { it.isNotBlank() }
                continue
            }
            if (line.startsWith("#")) continue

            val decodedEntry = runCatching { Uri.decode(line) }.getOrDefault(line)
            val normalized = decodedEntry.replace('\\', '/').removePrefix("file://").lowercase()
            val entryFileName = normalized.substringAfterLast('/')
            val entryStem = entryFileName.substringBeforeLast('.')

            val matched = byExactPath[normalized]
                ?: byRelPath.entries.firstOrNull { (rel, _) -> normalized.endsWith(rel) }?.value
                ?: byFileName[entryFileName]
                ?: pendingExtInfMeta?.lowercase()?.let { meta ->
                    byArtistTitle[meta] ?: byTitleOnly[meta.substringAfter(" - ").trim()]
                }
                ?: byTitleOnly[entryStem]

            if (matched != null) {
                matchedIds.add(matched.id)
            }
            pendingExtInfMeta = null
        }

        if (matchedIds.isNotEmpty()) {
            val newId = createPlaylist(playlistName)
            addTracksToPlaylist(newId, matchedIds.toList())
        }

        playlistName to matchedIds.size
    }

    suspend fun inspectAudioStream(track: Track): AudioStreamInfo =
        scanner.inspectAudioStream(track)

    suspend fun loadLyrics(track: Track): Pair<List<LyricLine>, Boolean> =
        scanner.loadLyricsForTrack(track)

    suspend fun saveCustomLyrics(trackId: Long, rawText: String): Boolean =
        scanner.saveCustomLyrics(trackId, rawText)

    suspend fun readCustomLyricsRaw(trackId: Long): String =
        scanner.readCustomLyricsRaw(trackId)

    suspend fun extractPalette(track: Track): ArtworkPalette =
        artworkEngine.extractPalette(
            albumId = track.albumId,
            trackId = track.id,
            trackUri = track.contentUri,
            albumArtUri = track.artworkUri,
            filePath = track.filePath
        )
}
