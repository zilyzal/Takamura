package com.takamura.data.scanner

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.database.ContentObserver
import android.media.AudioFormat
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import androidx.core.content.ContextCompat
import com.takamura.domain.model.AudioStreamInfo
import com.takamura.domain.model.LyricLine
import com.takamura.domain.model.Track
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.withContext
import java.io.File
import java.io.RandomAccessFile
import java.nio.charset.Charset

class MediaLibraryScanner(private val context: Context) {

    fun hasAudioPermission(): Boolean =
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_MEDIA_AUDIO
        ) == PackageManager.PERMISSION_GRANTED

    @OptIn(FlowPreview::class)
    fun observeRawTracks(refreshTrigger: Flow<Int>): Flow<List<Track>> {
        val observerFlow = callbackFlow {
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
            awaitClose {
                runCatching { context.contentResolver.unregisterContentObserver(observer) }
            }
        }.debounce(450L)

        return flow {
            emit(scanDeviceAudio())
            merge(observerFlow, refreshTrigger).collect {
                emit(scanDeviceAudio())
            }
        }.flowOn(Dispatchers.IO)
    }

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

        val selection = "(${MediaStore.Audio.Media.IS_MUSIC} != 0 OR ${MediaStore.Audio.Media.DURATION} >= 15000) " +
            "AND ${MediaStore.Audio.Media.IS_TRASHED} = 0 AND ${MediaStore.Audio.Media.IS_PENDING} = 0"
        val sortOrder = "${MediaStore.Audio.Media.TITLE} COLLATE NOCASE ASC"

        runCatching {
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

                    val filePath = c.getString(dataIdx).orEmpty()
                    // Skip ringtones/notifications/call recordings if IS_MUSIC wasn't filtered strictly
                    val relPath = c.getString(relPathIdx)?.trimEnd('/') ?: "Music"
                    if (relPath.contains("Ringtones", ignoreCase = true) ||
                        relPath.contains("Notifications", ignoreCase = true) ||
                        relPath.contains("Alarms", ignoreCase = true)
                    ) continue

                    val albumId = c.getLong(albumIdIdx)
                    val folderName = relPath.substringAfterLast('/').ifBlank { "Internal Storage" }
                    val rawArtist = c.getString(artistIdx)
                        ?.takeIf { it.isNotBlank() && it != "<unknown>" }
                        ?: "Unknown Artist"
                    val rawAlbum = c.getString(albumIdx)
                        ?.takeIf { it.isNotBlank() && it != "<unknown>" }
                        ?: folderName
                    val fallbackName = filePath.substringAfterLast('/').substringBeforeLast('.').ifBlank { "Untitled Track" }
                    val rawTitle = c.getString(titleIdx)?.takeIf { it.isNotBlank() } ?: fallbackName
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
                            filePath = filePath
                        )
                    )
                }
            }
        }
        return tracks
    }

    private val customLyricsDir: File by lazy {
        File(context.filesDir, "custom_lyrics").apply { mkdirs() }
    }

    suspend fun saveCustomLyrics(trackId: Long, rawText: String): Boolean = withContext(Dispatchers.IO) {
        if (trackId <= 0L) return@withContext false
        runCatching {
            val file = File(customLyricsDir, "$trackId.lrc")
            if (rawText.isBlank()) {
                if (file.exists()) file.delete()
            } else {
                file.writeText(rawText.trim(), Charsets.UTF_8)
            }
            true
        }.getOrDefault(false)
    }

    suspend fun readCustomLyricsRaw(trackId: Long): String = withContext(Dispatchers.IO) {
        if (trackId <= 0L) return@withContext ""
        val file = File(customLyricsDir, "$trackId.lrc")
        if (file.exists() && file.canRead()) {
            runCatching { file.readText(Charsets.UTF_8) }.getOrDefault("")
        } else {
            ""
        }
    }

    suspend fun loadLyricsForTrack(track: Track): Pair<List<LyricLine>, Boolean> = withContext(Dispatchers.IO) {
        // 0. User-saved offline custom lyrics take priority
        if (track.id > 0L) {
            val customFile = File(customLyricsDir, "${track.id}.lrc")
            if (customFile.exists() && customFile.canRead()) {
                val raw = runCatching { customFile.readText(Charsets.UTF_8) }.getOrNull()
                if (!raw.isNullOrBlank()) {
                    val parsed = parseLrc(raw)
                    if (parsed.first.isNotEmpty()) return@withContext parsed
                }
            }
        }

        // 1. Check sidecar .lrc / .txt files next to the audio file
        if (track.filePath.isNotBlank()) {
            val audioFile = File(track.filePath)
            val baseName = audioFile.nameWithoutExtension
            val parent = audioFile.parentFile
            if (parent != null && parent.exists()) {
                val candidates = listOf(
                    File(parent, "$baseName.lrc"),
                    File(parent, "${track.title}.lrc"),
                    File(parent, "${track.artist} - ${track.title}.lrc"),
                    File(parent, "$baseName.txt")
                )
                val lrcFile = candidates.firstOrNull { it.exists() && it.canRead() }
                if (lrcFile != null) {
                    val rawText = runCatching { lrcFile.readText(Charsets.UTF_8) }.getOrNull()
                    if (!rawText.isNullOrBlank()) {
                        val parsed = parseLrc(rawText)
                        if (parsed.first.isNotEmpty()) return@withContext parsed
                    }
                }
            }

            // 2. Scan embedded metadata header (ID3 USLT/SYLT, FLAC Vorbis LYRICS=, M4A ©lyr)
            extractEmbeddedLrcBlock(audioFile)?.let { embedded ->
                val parsed = parseLrc(embedded)
                if (parsed.first.isNotEmpty()) return@withContext parsed
            }
        }

        // 3. Fallback stream scan via ContentResolver if direct filePath wasn't readable
        val streamLrc = runCatching {
            context.contentResolver.openInputStream(track.contentUri)?.use { stream ->
                val buf = ByteArray(256 * 1024)
                var total = 0
                while (total < buf.size) {
                    val r = stream.read(buf, total, buf.size - total)
                    if (r <= 0) break
                    total += r
                }
                if (total > 0) extractLrcTimestampsFromBytes(buf, total) else null
            }
        }.getOrNull()

        if (!streamLrc.isNullOrBlank()) {
            val parsed = parseLrc(streamLrc)
            if (parsed.first.isNotEmpty()) return@withContext parsed
        }

        emptyList<LyricLine>() to false
    }

    private fun extractEmbeddedLrcBlock(file: File): String? {
        if (!file.exists() || !file.canRead()) return null
        return runCatching {
            RandomAccessFile(file, "r").use { raf ->
                val readLen = minOf(raf.length(), 384 * 1024L).toInt()
                if (readLen <= 64) return@use null
                val header = ByteArray(readLen)
                raf.readFully(header)
                extractLrcTimestampsFromBytes(header, readLen)
            }
        }.getOrNull()
    }

    private fun extractLrcTimestampsFromBytes(bytes: ByteArray, length: Int): String? {
        // 1. Standard UTF-8 / ASCII LRC timestamp scan
        scanLrcInDecodedString(String(bytes, 0, length, Charsets.UTF_8))?.let { return it }

        // 2. Fallback UTF-16LE & UTF-16BE scans (check both even and odd byte alignments for ID3v2 USLT frames)
        val utf16Charsets = arrayOf(Charsets.UTF_16LE, Charsets.UTF_16BE)
        for (cs in utf16Charsets) {
            for (offset in 0..1) {
                val alignedLen = ((length - offset) / 2) * 2
                if (alignedLen >= 16) {
                    decodeAndScanLrc(bytes, offset, alignedLen, cs)?.let { return it }
                }
            }
        }
        return null
    }

    private fun decodeAndScanLrc(bytes: ByteArray, offset: Int, length: Int, charset: Charset): String? {
        val decoded = runCatching { String(bytes, offset, length, charset) }.getOrNull() ?: return null
        return scanLrcInDecodedString(decoded)
    }

    private fun scanLrcInDecodedString(text: String): String? {
        val matchIdx = LRC_TAG_REGEX.find(text)?.range?.first ?: return null
        val slice = text.substring(matchIdx, minOf(text.length, matchIdx + 16_384))
            .takeWhile { it != '\u0000' }
        val lines = slice.lines().filter { LRC_TAG_REGEX.containsMatchIn(it) }
        return if (lines.size >= 3) lines.joinToString("\n") else null
    }

    suspend fun inspectAudioStream(track: Track): AudioStreamInfo = withContext(Dispatchers.IO) {
        val extractor = MediaExtractor()
        try {
            val initialized = runCatching {
                extractor.setDataSource(context, track.contentUri, null)
                true
            }.getOrDefault(false)

            if (!initialized && track.filePath.isNotBlank()) {
                runCatching { extractor.setDataSource(track.filePath) }
            }

            var audioFormat: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val fmt = extractor.getTrackFormat(i)
                val mime = fmt.getString(MediaFormat.KEY_MIME).orEmpty()
                if (mime.startsWith("audio/", ignoreCase = true)) {
                    audioFormat = fmt
                    break
                }
            }

            if (audioFormat == null) {
                return@withContext AudioStreamInfo(codecProfile = track.codecLabel)
            }

            val sampleRateHz = if (audioFormat.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                audioFormat.getInteger(MediaFormat.KEY_SAMPLE_RATE)
            } else {
                0
            }

            val channelCount = if (audioFormat.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                audioFormat.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
            } else {
                0
            }

            val mime = audioFormat.getString(MediaFormat.KEY_MIME).orEmpty().lowercase()
            val codecProfile = when {
                mime.contains("alac") -> "ALAC"
                mime.contains("flac") -> "FLAC"
                mime.contains("raw") || mime.contains("wav") -> "PCM WAV"
                mime.contains("mp4a") || mime.contains("aac") -> "AAC"
                mime.contains("opus") -> "OPUS"
                mime.contains("vorbis") -> "OGG Vorbis"
                mime.contains("mpeg") -> "MP3"
                mime.contains("ac3") || mime.contains("eac3") -> "Dolby Audio"
                mime.contains("dsd") || mime.contains("dsf") -> "DSD"
                else -> track.codecLabel
            }

            var bitDepth = 0
            if (audioFormat.containsKey("bits-per-sample")) {
                bitDepth = runCatching { audioFormat.getInteger("bits-per-sample") }.getOrDefault(0)
            }
            if (bitDepth <= 0 && audioFormat.containsKey(MediaFormat.KEY_PCM_ENCODING)) {
                bitDepth = when (runCatching { audioFormat.getInteger(MediaFormat.KEY_PCM_ENCODING) }.getOrDefault(0)) {
                    AudioFormat.ENCODING_PCM_8BIT -> 8
                    AudioFormat.ENCODING_PCM_16BIT -> 16
                    AudioFormat.ENCODING_PCM_24BIT_PACKED -> 24
                    AudioFormat.ENCODING_PCM_32BIT, AudioFormat.ENCODING_PCM_FLOAT -> 32
                    else -> 0
                }
            }
            val isLosslessStream = codecProfile == "FLAC" || codecProfile == "ALAC" || codecProfile == "PCM WAV"
            if (bitDepth <= 0 && isLosslessStream) {
                bitDepth = 16
            }

            val isHiRes = (bitDepth >= 24) || (sampleRateHz > 48_000)

            AudioStreamInfo(
                sampleRateHz = sampleRateHz,
                bitDepth = bitDepth,
                channelCount = channelCount,
                codecProfile = codecProfile,
                isHiRes = isHiRes
            )
        } catch (_: Throwable) {
            AudioStreamInfo(codecProfile = track.codecLabel)
        } finally {
            runCatching { extractor.release() }
        }
    }

    companion object {
        private val LRC_TAG_REGEX = Regex("""\[(\d{1,2}):(\d{2})(?:[.:](\d{1,3}))?]""")

        fun parseLrc(raw: String): Pair<List<LyricLine>, Boolean> {
            val synced = ArrayList<LyricLine>()
            val plain = ArrayList<LyricLine>()

            raw.lineSequence().forEach { rawLine ->
                val trimmed = rawLine.trim().trim('\u0000')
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
