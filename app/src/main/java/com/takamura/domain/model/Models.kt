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

enum class PlayerStageStyle(val label: String, val jpLabel: String, val subtitle: String) {
    ARTWORK("Sleeve", "盤面", "3D perspective album deck with swipe queue"),
    VINYL("Turntable", "円盤", "Interactive finger-scratchable 33⅓ RPM vinyl"),
    VISUALIZER("Waves", "音波", "Live 32-bar symmetrical kinetic soundwave"),
    AURORA("Aurora", "絹波", "Live AGSL flowing silk acoustic ribbon shader"),
    KINTSUGI("Kintsugi", "金継", "Live AGSL molten gold lacquer resonance field")
}

enum class ThemePreset(
    val label: String,
    val jpLabel: String,
    val subtitle: String,
    val primaryPreview: Color,
    val secondaryPreview: Color
) {
    SUMI_SHU(
        label = "Sumi & Shu",
        jpLabel = "墨・朱",
        subtitle = "Ink black & Japanese vermilion",
        primaryPreview = Color(0xFFE63946),
        secondaryPreview = Color(0xFFFF6B6B)
    ),
    ADAPTIVE_OBI(
        label = "Adaptive Obi",
        jpLabel = "帯色",
        subtitle = "Album accent on pure sumi ink",
        primaryPreview = Color(0xFFF8F8FA),
        secondaryPreview = Color(0xFFA1A1AA)
    ),
    AI_IRO(
        label = "Ai-iro",
        jpLabel = "藍色",
        subtitle = "Traditional Kyoto indigo",
        primaryPreview = Color(0xFF5B8DEF),
        secondaryPreview = Color(0xFF818CF8)
    ),
    MATCHA(
        label = "Matcha",
        jpLabel = "抹茶",
        subtitle = "Crisp Uji botanical green",
        primaryPreview = Color(0xFF4ADE80),
        secondaryPreview = Color(0xFF34D399)
    ),
    SAKURA(
        label = "Sakura",
        jpLabel = "桜色",
        subtitle = "Pale spring blossom pink",
        primaryPreview = Color(0xFFF49BB0),
        secondaryPreview = Color(0xFFFBCFE8)
    ),
    KINTSUGI(
        label = "Kintsugi",
        jpLabel = "金継",
        subtitle = "Architectural brushed gold",
        primaryPreview = Color(0xFFE5B85C),
        secondaryPreview = Color(0xFFF59E0B)
    ),
    WASHI_LIGHT(
        label = "Washi Paper",
        jpLabel = "和紙",
        subtitle = "Crisp Japanese light paper & ink",
        primaryPreview = Color(0xFFD92D3A),
        secondaryPreview = Color(0xFFF7F6F2)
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
data class PersistedPlaybackSession(
    val queueTrackIds: List<Long> = emptyList(),
    val currentIndex: Int = 0,
    val positionMs: Long = 0L,
    val shuffleEnabled: Boolean = false,
    val repeatMode: RepeatModeUi = RepeatModeUi.OFF
)

@Immutable
data class PersistedDspSettings(
    val enabled: Boolean = false,
    val presetIndex: Int = 0,
    val bandLevelsMb: List<Int> = listOf(0, 0, 0, 0, 0),
    val bassBoostStrength: Int = 0,
    val loudnessGainMb: Int = 0,
    val reverbPreset: ReverbPresetUi = ReverbPresetUi.OFF,
    val virtualizerStrength: Int = 0
)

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
    val lastPlayedMs: Long = 0L,
    val isPinned: Boolean = false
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
    val primary: Color = Color(0xFFE63946),
    val secondary: Color = Color(0xFFFF6B6B),
    val tertiary: Color = Color(0xFFA1A1AA),
    val glow: Color = Color(0xFF9E1F2A),
    val surfaceTint: Color = Color(0xFF101013),
    val onAccent: Color = Color(0xFFFAFAFA)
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
        "Reference",
        "Warm Vinyl",
        "Sub Bass",
        "Studio Vocal",
        "Jazz Kissa",
        "Electronic",
        "Acoustic",
        "Rock",
        "Late Night"
    ),
    val bands: List<EqualizerBandUi> = emptyList(),
    val bassBoostStrength: Int = 0,
    val loudnessGainMb: Int = 0,
    val reverbPreset: ReverbPresetUi = ReverbPresetUi.OFF,
    val virtualizerStrength: Int = 0
)

enum class UiFontScale(val label: String, val scaleOverride: Float?) {
    AUTO("Auto", null),
    COMPACT("Compact", 0.90f),
    STANDARD("Standard", 1.00f),
    LARGE("Large", 1.14f)
}

enum class ScrubberStyle(val label: String, val jpLabel: String) {
    WAVEFORM("Studio Bars", "波形"),
    HARMONIC("Harmonic", "音波"),
    MINIMAL("Clean Line", "静線")
}

@Immutable
data class ArtistStat(
    val name: String,
    val playCount: Int,
    val trackCount: Int,
    val representativeTrack: Track?
)

@Immutable
data class AudioStreamInfo(
    val sampleRateHz: Int = 0,
    val bitDepth: Int = 0,
    val channelCount: Int = 0,
    val codecProfile: String = "",
    val isHiRes: Boolean = false
)

@Immutable
data class QueueBookmark(
    val id: Long,
    val name: String,
    val trackIds: List<Long>,
    val currentIndex: Int,
    val positionMs: Long,
    val createdAtMs: Long
)

@Immutable
data class DailyListeningPoint(
    val dayEpoch: Long,
    val playCount: Int,
    val listenedMs: Long
)

@Immutable
data class ListeningArchetype(
    val title: String,
    val jpTitle: String,
    val summary: String
)

@Immutable
data class AlbumStat(
    val album: Album,
    val playCount: Int
)

@Immutable
data class UserPrefs(
    val amoledBlack: Boolean = true,
    val themePreset: ThemePreset = ThemePreset.SUMI_SHU,
    val uiFontScale: UiFontScale = UiFontScale.AUTO,
    val fluidShaderEnabled: Boolean = true,
    val wavySeekbarEnabled: Boolean = true,
    val scrubberStyle: ScrubberStyle = ScrubberStyle.WAVEFORM,
    val dateHeadersEnabled: Boolean = true,
    val defaultStageStyle: PlayerStageStyle = PlayerStageStyle.ARTWORK,
    val pitchLockedSpeed: Boolean = true,
    val audioOffloadEnabled: Boolean = false,
    val skipSilenceEnabled: Boolean = false,
    val smoothFadeEnabled: Boolean = true,
    val minDurationSec: Int = 20,
    val excludedFolders: Set<String> = emptySet(),
    val sortOrder: SortOrder = SortOrder.TITLE,
    val audioBalance: Float = 0f,
    val monoDownmix: Boolean = false,
    val liveFftEnabled: Boolean = true,
    val sleepFadeSec: Int = 10,
    val sleepShakeToExtend: Boolean = false,
    val insertAfterLastQueued: Boolean = true,
    val holographicTiltEnabled: Boolean = true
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
    val lyricOffsetMs: Long = 0L,
    val lyrics: List<LyricLine> = emptyList(),
    val isSyncedLyrics: Boolean = false,
    val hasSavedLoop: Boolean = false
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
