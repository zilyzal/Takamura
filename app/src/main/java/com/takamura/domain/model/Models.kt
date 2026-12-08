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

enum class PlayerStageStyle(val label: String, val subtitle: String) {
    EDITORIAL("Editorial", "Full-bleed sleeve with warm ambient aura"),
    VINYL("Turntable", "33⅓ RPM micro-grooved vinyl & pivoting tonearm"),
    EXPRESSIVE("Sculpted", "Material 3 Expressive polygon sleeve & VU pulse")
}

enum class ThemePreset(
    val label: String,
    val subtitle: String,
    val primaryPreview: Color,
    val secondaryPreview: Color,
    val baseBg: Color
) {
    ADAPTIVE(
        label = "Adaptive Vinyl",
        subtitle = "Blooms from your album art",
        primaryPreview = Color(0xFFF2B866),
        secondaryPreview = Color(0xFFE87A64),
        baseBg = Color(0xFF0A0908)
    ),
    AMBER_KISSA(
        label = "Amber Kissa",
        subtitle = "Warm Tokyo jazz-bar tungsten",
        primaryPreview = Color(0xFFF2B866),
        secondaryPreview = Color(0xFFE07A5F),
        baseBg = Color(0xFF0B0907)
    ),
    SAKURA_DUSK(
        label = "Sakura Dusk",
        subtitle = "Soft nocturnal rose & plum",
        primaryPreview = Color(0xFFF5A3B7),
        secondaryPreview = Color(0xFFD8B4FE),
        baseBg = Color(0xFF0C080B)
    ),
    JADE_STUDIO(
        label = "Jade Studio",
        subtitle = "Acoustic monitor sage & pine",
        primaryPreview = Color(0xFF6EE7B7),
        secondaryPreview = Color(0xFF5EEAD4),
        baseBg = Color(0xFF070C0A)
    ),
    CRIMSON_VELVET(
        label = "Crimson Velvet",
        subtitle = "Editorial vermilion & gold",
        primaryPreview = Color(0xFFFB7185),
        secondaryPreview = Color(0xFFFBBF24),
        baseBg = Color(0xFF0D0809)
    ),
    MONOCHROME(
        label = "Monochrome Ink",
        subtitle = "Pure ivory & graphite minimal",
        primaryPreview = Color(0xFFF6F1E7),
        secondaryPreview = Color(0xFFC2B9AC),
        baseBg = Color(0xFF090909)
    )
}

enum class ReverbPresetUi(val label: String) {
    OFF("Off"),
    SMALL_ROOM("Small Room"),
    STUDIO("Studio"),
    CONCERT_HALL("Hall"),
    PLATE("Plate")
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
        get() = if (bitrateKbps > 0) "$codecLabel · $bitrateKbps KBPS" else codecLabel

    val sizeMbLabel: String
        get() {
            if (sizeBytes <= 0L) return "—"
            val mb = sizeBytes / (1024.0 * 1024.0)
            return "%.1f MB".format(mb)
        }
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
    val primary: Color = Color(0xFFF2B866),
    val secondary: Color = Color(0xFFE87A64),
    val tertiary: Color = Color(0xFFD4A373),
    val glow: Color = Color(0xFF9C5B2D),
    val surfaceTint: Color = Color(0xFF14110E),
    val onAccent: Color = Color(0xFF140D06)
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
        "Warm Vinyl",
        "Sub Bass",
        "Studio Vocal",
        "Jazz Kissa",
        "Electronic",
        "Acoustic",
        "Rock",
        "Late Night",
        "Treble Air"
    ),
    val bands: List<EqualizerBandUi> = emptyList(),
    val bassBoostStrength: Int = 0,
    val loudnessGainMb: Int = 0,
    val reverbPreset: ReverbPresetUi = ReverbPresetUi.OFF
)

@Immutable
data class UserPrefs(
    val amoledBlack: Boolean = false,
    val themePreset: ThemePreset = ThemePreset.ADAPTIVE,
    val fluidShaderEnabled: Boolean = true,
    val wavySeekbarEnabled: Boolean = true,
    val defaultStageStyle: PlayerStageStyle = PlayerStageStyle.EDITORIAL,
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
    val loopPointAMs: Long? = null,
    val loopPointBMs: Long? = null,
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
