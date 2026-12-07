package com.takamura.data.repository

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.LruCache
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.palette.graphics.Palette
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
import kotlinx.coroutines.withContext

class MusicRepository(
    private val context: Context,
    private val scanner: MediaLibraryScanner,
    private val dao: MusicDao,
    val prefsRepo: PreferencesRepository
) {
    private val refreshTrigger = MutableStateFlow(0)
    private val paletteCache = LruCache<Long, ArtworkPalette>(64)

    val tracksFlow: Flow<List<Track>> = combine(
        scanner.observeRawTracks(refreshTrigger),
        dao.observeFavoriteIds(),
        dao.observePlayHistory(),
        prefsRepo.prefs
    ) { rawTracks, favIds, historyList, prefs ->
        val favSet = favIds.toHashSet()
        val historyMap = historyList.associateBy { it.trackId }
        val minMs = prefs.minDurationSec * 1000L

        rawTracks
            .asSequence()
            .filter { it.durationMs >= minMs }
            .map { t ->
                val hist = historyMap[t.id]
                t.copy(
                    isFavorite = t.id in favSet,
                    playCount = hist?.playCount ?: 0,
                    lastPlayedMs = hist?.lastPlayedMs ?: 0L
                )
            }
            .toList()
    }

    val playlistsFlow: Flow<List<Playlist>> = combine(
        dao.observePlaylists(),
        dao.observeAllPlaylistTracks(),
        tracksFlow
    ) { playlists, crossRefs, tracks ->
        val trackById = tracks.associateBy { it.id }
        val grouped = crossRefs.groupBy { it.playlistId }
        playlists.map { pl ->
            val ids = grouped[pl.id]?.map { it.trackId }.orEmpty()
            val preview = ids.firstOrNull()?.let { trackById[it]?.artworkUri }
            Playlist(
                id = pl.id,
                name = pl.name,
                trackIds = ids,
                previewArtUri = preview
            )
        }
    }

    fun hasAudioPermission(): Boolean = scanner.hasAudioPermission()

    fun triggerRescan() {
        refreshTrigger.value += 1
    }

    fun deriveAlbums(tracks: List<Track>): List<Album> =
        tracks.groupBy { it.albumId }
            .map { (albumId, items) ->
                val first = items.first()
                Album(
                    id = albumId,
                    name = first.album,
                    artist = first.artist,
                    artworkUri = first.artworkUri,
                    year = items.maxOfOrNull { it.year } ?: 0,
                    trackCount = items.size,
                    totalDurationMs = items.sumOf { it.durationMs }
                )
            }
            .sortedBy { it.name.lowercase() }

    fun deriveArtists(tracks: List<Track>): List<Artist> =
        tracks.groupBy { it.artist }
            .map { (artistName, items) ->
                Artist(
                    name = artistName,
                    artworkUri = items.firstOrNull()?.artworkUri,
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
                    previewArtUri = first.artworkUri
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

    suspend fun createPlaylist(name: String): Long =
        dao.insertPlaylist(PlaylistEntity(name = name.trim()))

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

    suspend fun loadLyrics(track: Track): Pair<List<LyricLine>, Boolean> =
        scanner.loadLyricsForTrack(track)

    suspend fun extractPalette(albumId: Long, artworkUri: Uri): ArtworkPalette {
        paletteCache.get(albumId)?.let { return it }

        val result = withContext(Dispatchers.Default) {
            val bitmap = runCatching {
                val opts = BitmapFactory.Options().apply { inSampleSize = 4 }
                context.contentResolver.openInputStream(artworkUri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, opts)
                }
            }.getOrNull() ?: return@withContext ArtworkPalette()

            try {
                val pal = Palette.from(bitmap).maximumColorCount(12).generate()
                val vibrant = pal.getVibrantColor(0)
                val lightVibrant = pal.getLightVibrantColor(0)
                val darkVibrant = pal.getDarkVibrantColor(0)
                val muted = pal.getMutedColor(0)
                val dominant = pal.getDominantColor(0)

                val primaryInt = when {
                    lightVibrant != 0 -> lightVibrant
                    vibrant != 0 -> vibrant
                    dominant != 0 -> dominant
                    else -> 0xFF38BDF8.toInt()
                }
                val secondaryInt = when {
                    vibrant != 0 && vibrant != primaryInt -> vibrant
                    muted != 0 -> muted
                    else -> 0xFF818CF8.toInt()
                }
                val glowInt = when {
                    darkVibrant != 0 -> darkVibrant
                    vibrant != 0 -> vibrant
                    else -> 0xFF0EA5E9.toInt()
                }

                val primaryColor = boostSaturationForOled(Color(primaryInt))
                val secondaryColor = boostSaturationForOled(Color(secondaryInt))
                val glowColor = Color(glowInt)
                val onAccent = if (primaryColor.luminance() > 0.45f) Color(0xFF060912) else Color(0xFFF8FAFC)

                ArtworkPalette(
                    primary = primaryColor,
                    secondary = secondaryColor,
                    glow = glowColor,
                    surfaceTint = Color(
                        red = (glowColor.red * 0.16f).coerceIn(0.02f, 0.14f),
                        green = (glowColor.green * 0.16f).coerceIn(0.02f, 0.14f),
                        blue = (glowColor.blue * 0.18f).coerceIn(0.03f, 0.18f),
                        alpha = 1f
                    ),
                    onAccent = onAccent
                )
            } finally {
                bitmap.recycle()
            }
        }
        paletteCache.put(albumId, result)
        return result
    }

    private fun boostSaturationForOled(color: Color): Color {
        val lum = color.luminance()
        return if (lum < 0.22f) {
            Color(
                red = (color.red + 0.28f).coerceAtMost(0.95f),
                green = (color.green + 0.28f).coerceAtMost(0.95f),
                blue = (color.blue + 0.30f).coerceAtMost(0.98f),
                alpha = 1f
            )
        } else {
            color
        }
    }
}
