package com.takamura.data.repository

import android.os.Environment
import com.takamura.data.artwork.ArtworkEngine
import com.takamura.data.local.FavoriteEntity
import com.takamura.data.local.MusicDao
import com.takamura.data.local.PlayHistoryEntity
import com.takamura.data.local.PlaylistEntity
import com.takamura.data.local.PlaylistTrackEntity
import com.takamura.data.local.PreferencesRepository
import com.takamura.data.scanner.MediaLibraryScanner
import com.takamura.domain.model.Album
import com.takamura.domain.model.Artist
import com.takamura.domain.model.ArtworkPalette
import com.takamura.domain.model.LyricLine
import com.takamura.domain.model.MusicFolder
import com.takamura.domain.model.Playlist
import com.takamura.domain.model.Track
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.File

class MusicRepository(
    val artworkEngine: ArtworkEngine,
    private val scanner: MediaLibraryScanner,
    private val dao: MusicDao,
    val prefsRepo: PreferencesRepository
) {
    private val refreshTrigger = MutableStateFlow(0)
    private val rawTracksFlow: Flow<List<Track>> = scanner.observeRawTracks(refreshTrigger)

    // Unfiltered folders so Settings Folder Blacklist can display & unhide excluded directories
    val allFoldersFlow: Flow<List<MusicFolder>> = rawTracksFlow
        .map { deriveFolders(it) }
        .flowOn(Dispatchers.Default)

    val tracksFlow: Flow<List<Track>> = combine(
        rawTracksFlow,
        dao.observeFavoriteIds(),
        dao.observePlayHistory(),
        prefsRepo.prefs
    ) { rawTracks, favIds, historyList, prefs ->
        val favSet = favIds.toHashSet()
        val historyMap = historyList.associateBy { it.trackId }
        val minMs = prefs.minDurationSec * 1000L
        val excluded = prefs.excludedFolders

        rawTracks
            .asSequence()
            .filter { it.durationMs >= minMs && it.folderPath !in excluded }
            .map { t ->
                val hist = historyMap[t.id]
                t.copy(
                    isFavorite = t.id in favSet,
                    playCount = hist?.playCount ?: 0,
                    lastPlayedMs = hist?.lastPlayedMs ?: 0L
                )
            }
            .toList()
    }.flowOn(Dispatchers.Default)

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
        dao.addTrackToPlaylist(
            PlaylistTrackEntity(
                playlistId = playlistId,
                trackId = trackId,
                position = (System.currentTimeMillis() / 1000L).toInt()
            )
        )
    }

    suspend fun removeTrackFromPlaylist(playlistId: Long, trackId: Long) {
        dao.removeTrackFromPlaylist(playlistId, trackId)
    }

    /**
     * Exports a local playlist as standard UTF-8 M3U8 into the public Downloads directory.
     */
    suspend fun exportPlaylistM3u(playlistName: String, tracks: List<Track>): String? = withContext(Dispatchers.IO) {
        runCatching {
            val downloads = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
            if (!downloads.exists()) downloads.mkdirs()
            val safeName = playlistName.replace(Regex("[^a-zA-Z0-9._ -]"), "_").ifBlank { "playlist" }
            val outFile = File(downloads, "Takamura_${safeName}.m3u8")
            val content = buildString {
                appendLine("#EXTM3U")
                tracks.forEach { t ->
                    val sec = (t.durationMs / 1000L).coerceAtLeast(0L)
                    appendLine("#EXTINF:$sec,${t.artist} - ${t.title}")
                    appendLine(t.filePath.ifBlank { t.contentUri.toString() })
                }
            }
            outFile.writeText(content, Charsets.UTF_8)
            outFile.name
        }.getOrNull()
    }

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
