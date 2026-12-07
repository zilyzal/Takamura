package com.takamura.domain.model

import android.net.Uri
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

enum class SortOrder(val label: String) {
    TITLE("Title"),
    ARTIST("Artist"),
    ALBUM("Album"),
    RECENTLY_ADDED("Recent"),
    MOST_PLAYED("Top Played"),
    DURATION("Length")
}

enum class RepeatModeUi {
    OFF,
    ALL,
    ONE
}

enum class ArtworkStageMode {
    COVERFLOW,
    VINYL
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

    val codecLabel: String
        get() = when {
            mimeType.contains("flac", ignoreCase = true) || filePath.endsWith(".flac", true) -> "FLAC"
            mimeType.contains("wav", ignoreCase = true) || filePath.endsWith(".wav", true) -> "WAV"
            mimeType.contains("alac", ignoreCase = true) -> "ALAC"
            mimeType.contains("opus", ignoreCase = true) || filePath.endsWith(".opus", true) -> "OPUS"
            mimeType.contains("mp4", ignoreCase = true) || mimeType.contains("m4a", ignoreCase = true) ||
                filePath.endsWith(".m4a", true) -> "AAC"
            mimeType.contains("ogg", ignoreCase = true) || filePath.endsWith(".ogg", true) -> "OGG"
            else -> "MP3"
        }

    val isLossless: Boolean
        get() = codecLabel == "FLAC" || codecLabel == "WAV" || codecLabel == "ALAC"

    val formatBadge: String
        get() = if (bitrateKbps > 0) "$codecLabel · $bitrateKbps kbps" else codecLabel
}

@Immutable
data class Album(
    val id: Long,
    val name: String,
    val artist: String,
    val artworkUri: Uri,
    val representativeTrackUri: Uri,
    val representativeFilePath: String,
    val year: Int,
    val trackCount: Int,
    val totalDurationMs: Long
)

@Immutable
data class Artist(
    val name: String,
    val artworkUri: Uri?,
    val representativeTrack: Track?,
    val albumCount: Int,
    val trackCount: Int
)

@Immutable
data class MusicFolder(
    val name: String,
    val path: String,
    val trackCount: Int,
    val representativeTrack: Track?
)

@Immutable
data class Playlist(
    val id: Long,
    val name: String,
    val trackIds: List<Long>,
    val representativeTrack: Track? = null
)

@Immutable
data class LyricLine(
    val timeMs: Long,
    val text: String
)

@Immutable
data class ArtworkPalette(
    val primary: Color = Color(0xFF7DD3FC),
    val secondary: Color = Color(0xFFC084FC),
    val tertiary: Color = Color(0xFF38BDF8),
    val glow: Color = Color(0xFF2563EB),
    val surfaceTint: Color = Color(0xFF0A101D),
    val onAccent: Color = Color(0xFF04101C)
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
    val presetNames: List<String> = listOf(
        "Flat",
        "Sub Bass",
        "Studio Vocal",
        "Electronic",
        "Acoustic",
        "Rock",
        "Late Night"
    ),
    val bands: List<EqualizerBandUi> = emptyList(),
    val bassBoostStrength: Int = 0, // 0..1000
    val loudnessGainMb: Int = 0     // 0..1000 mB (+0..+10 dB)
)

@Immutable
data class UserPrefs(
    val amoledBlack: Boolean = true,
    val fluidShaderEnabled: Boolean = true,
    val wavySeekbarEnabled: Boolean = true,
    val vinylModeDefault: Boolean = false,
    val pitchLockedSpeed: Boolean = true,
    val audioOffloadEnabled: Boolean = false,
    val minDurationSec: Int = 20,
    val sortOrder: SortOrder = SortOrder.TITLE
)

@Immutable
data class PlaybackMetaState(
    val currentTrack: Track? = null,
    val queue: List<Track> = emptyList(),
    val currentIndex: Int = -1,
    val isPlaying: Boolean = false,
    val shuffleEnabled: Boolean = false,
    val repeatMode: RepeatModeUi = RepeatModeUi.OFF,
    val playbackSpeed: Float = 1.0f,
    val pitchLocked: Boolean = true,
    val sleepTimerRemainingMs: Long = 0L,
    val sleepAfterCurrentTrack: Boolean = false,
    val lyrics: List<LyricLine> = emptyList(),
    val isSyncedLyrics: Boolean = false
)

@Immutable
data class PlaybackProgressState(
    val positionMs: Long = 0L,
    val durationMs: Long = 0L
) {
    val fraction: Float
        get() = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f
}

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
