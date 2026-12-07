package com.takamura.domain.model

import android.net.Uri
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

enum class SortOrder(val label: String) {
    TITLE("Title"),
    ARTIST("Artist"),
    RECENTLY_ADDED("Recent"),
    DURATION("Duration"),
    MOST_PLAYED("Top Played")
}

enum class RepeatModeUi {
    OFF,
    ALL,
    ONE
}

@Immutable
data class Track(
    val id: Long,
    val contentUri: Uri,
    val artworkUri: Uri,
    val title: String,
    val artist: String,
    val album: String,
    val albumId: Long,
    val durationMs: Long,
    val trackNumber: Int,
    val year: Int,
    val dateAddedSec: Long,
    val bitrateKbps: Int,
    val mimeType: String,
    val sizeBytes: Long,
    val folderName: String,
    val folderPath: String,
    val filePath: String,
    val isFavorite: Boolean = false,
    val playCount: Int = 0,
    val lastPlayedMs: Long = 0L
) {
    val sortLetter: String
        get() {
            val ch = title.trim().firstOrNull()?.uppercaseChar() ?: '#'
            return if (ch in 'A'..'Z') ch.toString() else "#"
        }

    val formatBadge: String
        get() {
            val ext = when {
                mimeType.contains("flac", ignoreCase = true) -> "FLAC"
                mimeType.contains("mp4", ignoreCase = true) || mimeType.contains("m4a", ignoreCase = true) -> "AAC"
                mimeType.contains("opus", ignoreCase = true) -> "OPUS"
                mimeType.contains("ogg", ignoreCase = true) -> "OGG"
                mimeType.contains("wav", ignoreCase = true) -> "WAV"
                else -> "MP3"
            }
            return if (bitrateKbps > 0) "$ext · $bitrateKbps kbps" else ext
        }
}

@Immutable
data class Album(
    val id: Long,
    val name: String,
    val artist: String,
    val artworkUri: Uri,
    val year: Int,
    val trackCount: Int,
    val totalDurationMs: Long
)

@Immutable
data class Artist(
    val name: String,
    val artworkUri: Uri?,
    val albumCount: Int,
    val trackCount: Int
)

@Immutable
data class MusicFolder(
    val name: String,
    val path: String,
    val trackCount: Int,
    val previewArtUri: Uri?
)

@Immutable
data class Playlist(
    val id: Long,
    val name: String,
    val trackIds: List<Long>,
    val previewArtUri: Uri? = null
)

@Immutable
data class LyricLine(
    val timeMs: Long,
    val text: String
)

@Immutable
data class ArtworkPalette(
    val primary: Color = Color(0xFF38BDF8),
    val secondary: Color = Color(0xFF818CF8),
    val glow: Color = Color(0xFF0EA5E9),
    val surfaceTint: Color = Color(0xFF0D1526),
    val onAccent: Color = Color(0xFF031524)
)

@Immutable
data class EqualizerBandUi(
    val index: Int,
    val centerFreqLabel: String,
    val levelMb: Int,
    val minMb: Int,
    val maxMb: Int
)

@Immutable
data class EqualizerState(
    val enabled: Boolean = false,
    val presetIndex: Int = 0,
    val presetNames: List<String> = listOf("Flat", "Bass Boost", "Vocal", "Electronic", "Rock", "Acoustic"),
    val bands: List<EqualizerBandUi> = emptyList(),
    val bassBoostStrength: Int = 0 // 0..1000
)

@Immutable
data class UserPrefs(
    val amoledBlack: Boolean = false,
    val fluidShaderEnabled: Boolean = true,
    val wavySeekbarEnabled: Boolean = true,
    val audioOffloadEnabled: Boolean = false,
    val minDurationSec: Int = 30,
    val sortOrder: SortOrder = SortOrder.TITLE
)

@Immutable
data class PlaybackUiState(
    val currentTrack: Track? = null,
    val queue: List<Track> = emptyList(),
    val currentIndex: Int = -1,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val shuffleEnabled: Boolean = false,
    val repeatMode: RepeatModeUi = RepeatModeUi.OFF,
    val playbackSpeed: Float = 1.0f,
    val sleepTimerRemainingMs: Long = 0L,
    val sleepAfterCurrentTrack: Boolean = false,
    val lyrics: List<LyricLine> = emptyList(),
    val isSyncedLyrics: Boolean = false
)

fun formatDuration(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val hours = totalSec / 3600L
    val mins = (totalSec % 3600L) / 60L
    val secs = totalSec % 60L
    return if (hours > 0) {
        "%d:%02d:%02d".format(hours, mins, secs)
    } else {
        "%d:%02d".format(mins, secs)
    }
}
