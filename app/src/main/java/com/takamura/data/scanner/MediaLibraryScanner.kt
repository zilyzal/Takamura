package com.takamura.data.scanner

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.database.ContentObserver
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import androidx.core.content.ContextCompat
import com.takamura.domain.model.LyricLine
import com.takamura.domain.model.Track
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import java.io.File

class MediaLibraryScanner(private val context: Context) {

    fun hasAudioPermission(): Boolean =
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_MEDIA_AUDIO
        ) == PackageManager.PERMISSION_GRANTED

    fun observeRawTracks(refreshTrigger: Flow<Int>): Flow<List<Track>> = callbackFlow {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                trySend(Unit)
            }
        }
        runCatching {
            context.contentResolver.registerContentObserver(
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                true,
                observer
            )
        }
        trySend(Unit)
        awaitClose {
            runCatching { context.contentResolver.unregisterContentObserver(observer) }
        }
    }.let { mediaChange ->
        flow {
            kotlinx.coroutines.flow.merge(mediaChange, refreshTrigger).collect {
                emit(withContext(Dispatchers.IO) { scanDeviceAudio() })
            }
        }
    }.flowOn(Dispatchers.IO)

    fun scanDeviceAudio(): List<Track> {
        if (!hasAudioPermission()) return emptyList()

        val tracks = ArrayList<Track>(256)
        val albumArtBaseUri = Uri.parse("content://media/external/audio/albumart")

        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.ALBUM_ID,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.TRACK,
            MediaStore.Audio.Media.YEAR,
            MediaStore.Audio.Media.DATE_ADDED,
            MediaStore.Audio.Media.BITRATE,
            MediaStore.Audio.Media.MIME_TYPE,
            MediaStore.Audio.Media.SIZE,
            MediaStore.Audio.Media.RELATIVE_PATH,
            MediaStore.Audio.Media.DATA
        )

        val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0"
        val sortOrder = "${MediaStore.Audio.Media.TITLE} COLLATE NOCASE ASC"

        context.contentResolver.query(
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
            projection,
            selection,
            null,
            sortOrder
        )?.use { c ->
            val idIdx = c.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
            val titleIdx = c.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
            val artistIdx = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
            val albumIdx = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
            val albumIdIdx = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
            val durIdx = c.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
            val trackIdx = c.getColumnIndexOrThrow(MediaStore.Audio.Media.TRACK)
            val yearIdx = c.getColumnIndexOrThrow(MediaStore.Audio.Media.YEAR)
            val addedIdx = c.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_ADDED)
            val bitrateIdx = c.getColumnIndexOrThrow(MediaStore.Audio.Media.BITRATE)
            val mimeIdx = c.getColumnIndexOrThrow(MediaStore.Audio.Media.MIME_TYPE)
            val sizeIdx = c.getColumnIndexOrThrow(MediaStore.Audio.Media.SIZE)
            val relPathIdx = c.getColumnIndexOrThrow(MediaStore.Audio.Media.RELATIVE_PATH)
            val dataIdx = c.getColumnIndexOrThrow(MediaStore.Audio.Media.DATA)

            while (c.moveToNext()) {
                val id = c.getLong(idIdx)
                val dur = c.getLong(durIdx)
                if (dur <= 0L) continue

                val albumId = c.getLong(albumIdIdx)
                val relPath = c.getString(relPathIdx)?.trimEnd('/') ?: "Music"
                val folderName = relPath.substringAfterLast('/').ifBlank { "Internal Storage" }
                val rawArtist = c.getString(artistIdx)?.takeIf { it.isNotBlank() && it != "<unknown>" }
                    ?: "Unknown Artist"
                val rawAlbum = c.getString(albumIdx)?.takeIf { it.isNotBlank() && it != "<unknown>" }
                    ?: "Unknown Album"
                val rawTitle = c.getString(titleIdx)?.takeIf { it.isNotBlank() } ?: "Untitled Track"
                val bitrateRaw = c.getInt(bitrateIdx)
                val bitrateKbps = if (bitrateRaw > 1000) bitrateRaw / 1000 else bitrateRaw

                tracks.add(
                    Track(
                        id = id,
                        contentUri = ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id),
                        artworkUri = ContentUris.withAppendedId(albumArtBaseUri, albumId),
                        title = rawTitle,
                        artist = rawArtist,
                        album = rawAlbum,
                        albumId = albumId,
                        durationMs = dur,
                        trackNumber = c.getInt(trackIdx) % 1000,
                        year = c.getInt(yearIdx),
                        dateAddedSec = c.getLong(addedIdx),
                        bitrateKbps = bitrateKbps,
                        mimeType = c.getString(mimeIdx) ?: "audio/mpeg",
                        sizeBytes = c.getLong(sizeIdx),
                        folderName = folderName,
                        folderPath = relPath,
                        filePath = c.getString(dataIdx).orEmpty()
                    )
                )
            }
        }
        return tracks
    }

    suspend fun loadLyricsForTrack(track: Track): Pair<List<LyricLine>, Boolean> = withContext(Dispatchers.IO) {
        if (track.filePath.isBlank()) return@withContext emptyList<LyricLine>() to false

        val audioFile = File(track.filePath)
        val baseName = audioFile.nameWithoutExtension
        val parent = audioFile.parentFile ?: return@withContext emptyList<LyricLine>() to false

        val candidates = listOf(
            File(parent, "$baseName.lrc"),
            File(parent, "${track.title}.lrc"),
            File(parent, "$baseName.txt")
        )
        val lrcFile = candidates.firstOrNull { it.exists() && it.canRead() }
            ?: return@withContext emptyList<LyricLine>() to false

        val rawText = runCatching { lrcFile.readText(Charsets.UTF_8) }.getOrNull()
            ?: return@withContext emptyList<LyricLine>() to false

        parseLrc(rawText)
    }

    companion object {
        private val LRC_TAG_REGEX = Regex("""\[(\d{1,2}):(\d{2})(?:[.:](\d{1,3}))?]""")

        fun parseLrc(raw: String): Pair<List<LyricLine>, Boolean> {
            val synced = ArrayList<LyricLine>()
            val plain = ArrayList<LyricLine>()

            raw.lineSequence().forEach { rawLine ->
                val trimmed = rawLine.trim()
                if (trimmed.isEmpty()) return@forEach

                val matches = LRC_TAG_REGEX.findAll(trimmed).toList()
                if (matches.isNotEmpty()) {
                    val text = trimmed.replace(LRC_TAG_REGEX, "").trim()
                    if (text.isNotEmpty()) {
                        for (m in matches) {
                            val min = m.groupValues[1].toLongOrNull() ?: 0L
                            val sec = m.groupValues[2].toLongOrNull() ?: 0L
                            val fracStr = m.groupValues[3]
                            val ms = when (fracStr.length) {
                                1 -> (fracStr.toLongOrNull() ?: 0L) * 100L
                                2 -> (fracStr.toLongOrNull() ?: 0L) * 10L
                                3 -> fracStr.toLongOrNull() ?: 0L
                                else -> 0L
                            }
                            synced.add(LyricLine(min * 60_000L + sec * 1000L + ms, text))
                        }
                    }
                } else if (!trimmed.startsWith("[")) {
                    plain.add(LyricLine(0L, trimmed))
                }
            }

            return if (synced.isNotEmpty()) {
                synced.sortedBy { it.timeMs } to true
            } else {
                plain to false
            }
        }
    }
}
