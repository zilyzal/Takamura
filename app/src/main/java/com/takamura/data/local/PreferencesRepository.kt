package com.takamura.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.takamura.domain.model.PersistedDspSettings
import com.takamura.domain.model.PersistedPlaybackSession
import com.takamura.domain.model.PlayerStageStyle
import com.takamura.domain.model.ReverbPresetUi
import com.takamura.domain.model.ScrubberStyle
import com.takamura.domain.model.SortOrder
import com.takamura.domain.model.ThemePreset
import com.takamura.domain.model.UiFontScale
import com.takamura.domain.model.UserPrefs
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.takamuraPrefs: DataStore<Preferences> by preferencesDataStore("takamura_prefs_v4")

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val AMOLED_BLACK = booleanPreferencesKey("amoled_black")
        val THEME_PRESET = stringPreferencesKey("theme_preset")
        val UI_FONT_SCALE = stringPreferencesKey("ui_font_scale")
        val FLUID_SHADER = booleanPreferencesKey("fluid_shader")
        val WAVY_SEEKBAR = booleanPreferencesKey("wavy_seekbar")
        val SCRUBBER_STYLE = stringPreferencesKey("scrubber_style")
        val DATE_HEADERS = booleanPreferencesKey("date_headers_enabled")
        val STAGE_STYLE = stringPreferencesKey("stage_style")
        val PITCH_LOCKED = booleanPreferencesKey("pitch_locked_speed")
        val AUDIO_OFFLOAD = booleanPreferencesKey("audio_offload")
        val SKIP_SILENCE = booleanPreferencesKey("skip_silence")
        val SMOOTH_FADE = booleanPreferencesKey("smooth_fade")
        val MIN_DURATION_SEC = intPreferencesKey("min_duration_sec")
        val EXCLUDED_FOLDERS = stringSetPreferencesKey("excluded_folders")
        val SORT_ORDER = stringPreferencesKey("sort_order")

        // Playback session restore keys
        val LAST_QUEUE_IDS = stringPreferencesKey("last_queue_ids")
        val LAST_QUEUE_INDEX = intPreferencesKey("last_queue_index")
        val LAST_POSITION_MS = longPreferencesKey("last_position_ms")
        val LAST_SHUFFLE = booleanPreferencesKey("last_shuffle")
        val LAST_REPEAT = stringPreferencesKey("last_repeat")

        // Persisted DSP Studio keys
        val DSP_ENABLED = booleanPreferencesKey("dsp_enabled")
        val DSP_PRESET = intPreferencesKey("dsp_preset")
        val DSP_BANDS_CSV = stringPreferencesKey("dsp_bands_csv")
        val DSP_BASS = intPreferencesKey("dsp_bass")
        val DSP_LOUDNESS = intPreferencesKey("dsp_loudness")
        val DSP_REVERB = stringPreferencesKey("dsp_reverb")
    }

    val prefs: Flow<UserPrefs> = context.takamuraPrefs.data.map { p ->
        val sort = runCatching {
            SortOrder.valueOf(p[Keys.SORT_ORDER] ?: SortOrder.TITLE.name)
        }.getOrDefault(SortOrder.TITLE)

        val theme = runCatching {
            ThemePreset.valueOf(p[Keys.THEME_PRESET] ?: ThemePreset.SUMI_SHU.name)
        }.getOrDefault(ThemePreset.SUMI_SHU)

        val fontScale = runCatching {
            UiFontScale.valueOf(p[Keys.UI_FONT_SCALE] ?: UiFontScale.AUTO.name)
        }.getOrDefault(UiFontScale.AUTO)

        val scrubber = runCatching {
            ScrubberStyle.valueOf(p[Keys.SCRUBBER_STYLE] ?: ScrubberStyle.WAVEFORM.name)
        }.getOrDefault(ScrubberStyle.WAVEFORM)

        val stage = runCatching {
            PlayerStageStyle.valueOf(p[Keys.STAGE_STYLE] ?: PlayerStageStyle.ARTWORK.name)
        }.getOrDefault(PlayerStageStyle.ARTWORK)

        UserPrefs(
            amoledBlack = p[Keys.AMOLED_BLACK] ?: true,
            themePreset = theme,
            uiFontScale = fontScale,
            fluidShaderEnabled = p[Keys.FLUID_SHADER] ?: true,
            wavySeekbarEnabled = p[Keys.WAVY_SEEKBAR] ?: true,
            scrubberStyle = scrubber,
            dateHeadersEnabled = p[Keys.DATE_HEADERS] ?: true,
            defaultStageStyle = stage,
            pitchLockedSpeed = p[Keys.PITCH_LOCKED] ?: true,
            audioOffloadEnabled = p[Keys.AUDIO_OFFLOAD] ?: false,
            skipSilenceEnabled = p[Keys.SKIP_SILENCE] ?: false,
            smoothFadeEnabled = p[Keys.SMOOTH_FADE] ?: true,
            minDurationSec = p[Keys.MIN_DURATION_SEC] ?: 20,
            excludedFolders = p[Keys.EXCLUDED_FOLDERS] ?: emptySet(),
            sortOrder = sort
        )
    }

    suspend fun loadPlaybackSession(): PersistedPlaybackSession {
        val p = context.takamuraPrefs.data.first()
        val idsRaw = p[Keys.LAST_QUEUE_IDS].orEmpty()
        val ids = if (idsRaw.isBlank()) {
            emptyList()
        } else {
            idsRaw.split(',').mapNotNull { it.toLongOrNull() }
        }
        val rep = runCatching {
            com.takamura.domain.model.RepeatModeUi.valueOf(p[Keys.LAST_REPEAT] ?: com.takamura.domain.model.RepeatModeUi.OFF.name)
        }.getOrDefault(com.takamura.domain.model.RepeatModeUi.OFF)

        return PersistedPlaybackSession(
            queueTrackIds = ids,
            currentIndex = (p[Keys.LAST_QUEUE_INDEX] ?: 0).coerceAtLeast(0),
            positionMs = (p[Keys.LAST_POSITION_MS] ?: 0L).coerceAtLeast(0L),
            shuffleEnabled = p[Keys.LAST_SHUFFLE] ?: false,
            repeatMode = rep
        )
    }

    suspend fun savePlaybackSession(
        queueIds: List<Long>,
        index: Int,
        positionMs: Long,
        shuffleEnabled: Boolean = false,
        repeatMode: com.takamura.domain.model.RepeatModeUi = com.takamura.domain.model.RepeatModeUi.OFF
    ) {
        val trimmed = queueIds.take(400)
        context.takamuraPrefs.edit {
            it[Keys.LAST_QUEUE_IDS] = trimmed.joinToString(",")
            it[Keys.LAST_QUEUE_INDEX] = index.coerceAtLeast(0)
            it[Keys.LAST_POSITION_MS] = positionMs.coerceAtLeast(0L)
            it[Keys.LAST_SHUFFLE] = shuffleEnabled
            it[Keys.LAST_REPEAT] = repeatMode.name
        }
    }

    suspend fun loadDspSettings(): PersistedDspSettings {
        val p = context.takamuraPrefs.data.first()
        val bands = p[Keys.DSP_BANDS_CSV]
            ?.split(',')
            ?.mapNotNull { it.toIntOrNull() }
            ?.takeIf { it.isNotEmpty() }
            ?: listOf(0, 0, 0, 0, 0)
        val reverb = runCatching {
            ReverbPresetUi.valueOf(p[Keys.DSP_REVERB] ?: ReverbPresetUi.OFF.name)
        }.getOrDefault(ReverbPresetUi.OFF)

        return PersistedDspSettings(
            enabled = p[Keys.DSP_ENABLED] ?: false,
            presetIndex = p[Keys.DSP_PRESET] ?: 0,
            bandLevelsMb = bands,
            bassBoostStrength = (p[Keys.DSP_BASS] ?: 0).coerceIn(0, 1000),
            loudnessGainMb = (p[Keys.DSP_LOUDNESS] ?: 0).coerceIn(0, 1000),
            reverbPreset = reverb
        )
    }

    suspend fun saveDspSettings(settings: PersistedDspSettings) {
        context.takamuraPrefs.edit {
            it[Keys.DSP_ENABLED] = settings.enabled
            it[Keys.DSP_PRESET] = settings.presetIndex
            it[Keys.DSP_BANDS_CSV] = settings.bandLevelsMb.joinToString(",")
            it[Keys.DSP_BASS] = settings.bassBoostStrength
            it[Keys.DSP_LOUDNESS] = settings.loudnessGainMb
            it[Keys.DSP_REVERB] = settings.reverbPreset.name
        }
    }

    suspend fun setAmoledBlack(enabled: Boolean) {
        context.takamuraPrefs.edit { it[Keys.AMOLED_BLACK] = enabled }
    }

    suspend fun setThemePreset(preset: ThemePreset) {
        context.takamuraPrefs.edit { it[Keys.THEME_PRESET] = preset.name }
    }

    suspend fun setUiFontScale(scale: UiFontScale) {
        context.takamuraPrefs.edit { it[Keys.UI_FONT_SCALE] = scale.name }
    }

    suspend fun setFluidShader(enabled: Boolean) {
        context.takamuraPrefs.edit { it[Keys.FLUID_SHADER] = enabled }
    }

    suspend fun setWavySeekbar(enabled: Boolean) {
        context.takamuraPrefs.edit { it[Keys.WAVY_SEEKBAR] = enabled }
    }

    suspend fun setScrubberStyle(style: ScrubberStyle) {
        context.takamuraPrefs.edit { it[Keys.SCRUBBER_STYLE] = style.name }
    }

    suspend fun setDateHeadersEnabled(enabled: Boolean) {
        context.takamuraPrefs.edit { it[Keys.DATE_HEADERS] = enabled }
    }

    suspend fun setDefaultStageStyle(style: PlayerStageStyle) {
        context.takamuraPrefs.edit { it[Keys.STAGE_STYLE] = style.name }
    }

    suspend fun setPitchLockedSpeed(enabled: Boolean) {
        context.takamuraPrefs.edit { it[Keys.PITCH_LOCKED] = enabled }
    }

    suspend fun setAudioOffload(enabled: Boolean) {
        context.takamuraPrefs.edit { it[Keys.AUDIO_OFFLOAD] = enabled }
    }

    suspend fun setSkipSilence(enabled: Boolean) {
        context.takamuraPrefs.edit { it[Keys.SKIP_SILENCE] = enabled }
    }

    suspend fun setSmoothFade(enabled: Boolean) {
        context.takamuraPrefs.edit { it[Keys.SMOOTH_FADE] = enabled }
    }

    suspend fun setMinDurationSec(seconds: Int) {
        context.takamuraPrefs.edit { it[Keys.MIN_DURATION_SEC] = seconds.coerceIn(0, 120) }
    }

    suspend fun toggleExcludedFolder(folderPath: String) {
        context.takamuraPrefs.edit { prefs ->
            val current = prefs[Keys.EXCLUDED_FOLDERS] ?: emptySet()
            prefs[Keys.EXCLUDED_FOLDERS] = if (folderPath in current) {
                current - folderPath
            } else {
                current + folderPath
            }
        }
    }

    suspend fun setSortOrder(order: SortOrder) {
        context.takamuraPrefs.edit { it[Keys.SORT_ORDER] = order.name }
    }
}
