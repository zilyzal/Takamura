package com.takamura.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.takamura.domain.model.SortOrder
import com.takamura.domain.model.UserPrefs
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.takamuraPrefs: DataStore<Preferences> by preferencesDataStore("takamura_prefs")

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val AMOLED_BLACK = booleanPreferencesKey("amoled_black")
        val FLUID_SHADER = booleanPreferencesKey("fluid_shader")
        val WAVY_SEEKBAR = booleanPreferencesKey("wavy_seekbar")
        val AUDIO_OFFLOAD = booleanPreferencesKey("audio_offload")
        val MIN_DURATION_SEC = intPreferencesKey("min_duration_sec")
        val SORT_ORDER = stringPreferencesKey("sort_order")
    }

    val prefs: Flow<UserPrefs> = context.takamuraPrefs.data.map { p ->
        val sort = runCatching {
            SortOrder.valueOf(p[Keys.SORT_ORDER] ?: SortOrder.TITLE.name)
        }.getOrDefault(SortOrder.TITLE)

        UserPrefs(
            amoledBlack = p[Keys.AMOLED_BLACK] ?: false,
            fluidShaderEnabled = p[Keys.FLUID_SHADER] ?: true,
            wavySeekbarEnabled = p[Keys.WAVY_SEEKBAR] ?: true,
            audioOffloadEnabled = p[Keys.AUDIO_OFFLOAD] ?: false,
            minDurationSec = p[Keys.MIN_DURATION_SEC] ?: 30,
            sortOrder = sort
        )
    }

    suspend fun setAmoledBlack(enabled: Boolean) {
        context.takamuraPrefs.edit { it[Keys.AMOLED_BLACK] = enabled }
    }

    suspend fun setFluidShader(enabled: Boolean) {
        context.takamuraPrefs.edit { it[Keys.FLUID_SHADER] = enabled }
    }

    suspend fun setWavySeekbar(enabled: Boolean) {
        context.takamuraPrefs.edit { it[Keys.WAVY_SEEKBAR] = enabled }
    }

    suspend fun setAudioOffload(enabled: Boolean) {
        context.takamuraPrefs.edit { it[Keys.AUDIO_OFFLOAD] = enabled }
    }

    suspend fun setMinDurationSec(seconds: Int) {
        context.takamuraPrefs.edit { it[Keys.MIN_DURATION_SEC] = seconds.coerceIn(0, 120) }
    }

    suspend fun setSortOrder(order: SortOrder) {
        context.takamuraPrefs.edit { it[Keys.SORT_ORDER] = order.name }
    }
}
