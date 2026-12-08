package com.takamura.playback

import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer
import android.media.audiofx.PresetReverb
import com.takamura.data.local.PreferencesRepository
import com.takamura.domain.model.EqualizerBandUi
import com.takamura.domain.model.EqualizerState
import com.takamura.domain.model.PersistedDspSettings
import com.takamura.domain.model.ReverbPresetUi
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class AudioEffectsController(
    private val prefsRepo: PreferencesRepository
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var loudnessEnhancer: LoudnessEnhancer? = null
    private var presetReverb: PresetReverb? = null
    private var currentSessionId: Int = 0

    private val defaultBands = listOf(
        EqualizerBandUi(0, "60Hz", 0, -1500, 1500),
        EqualizerBandUi(1, "230Hz", 0, -1500, 1500),
        EqualizerBandUi(2, "910Hz", 0, -1500, 1500),
        EqualizerBandUi(3, "3.6kHz", 0, -1500, 1500),
        EqualizerBandUi(4, "14kHz", 0, -1500, 1500)
    )

    private val _state = MutableStateFlow(EqualizerState(bands = defaultBands))
    val state: StateFlow<EqualizerState> = _state.asStateFlow()

    // 10 studio-voiced 5-band audiophile curves in millibels (-1500..+1500)
    private val presetCurves = listOf(
        intArrayOf(0, 0, 0, 0, 0),              // 0 Flat
        intArrayOf(120, 60, 0, 140, 220),       // 1 Reference
        intArrayOf(340, 260, 80, -80, -140),    // 2 Warm Vinyl
        intArrayOf(680, 440, -60, 120, 220),    // 3 Sub Bass
        intArrayOf(-180, 140, 480, 400, 140),   // 4 Studio Vocal
        intArrayOf(280, 320, 120, 220, 360),    // 5 Jazz Kissa
        intArrayOf(540, 240, -140, 320, 520),   // 6 Electronic
        intArrayOf(240, 200, 120, 280, 360),    // 7 Acoustic
        intArrayOf(440, 180, -160, 280, 460),   // 8 Rock
        intArrayOf(340, 140, -120, -100, 140)   // 9 Late Night
    )

    init {
        // Restore persisted DSP configuration on cold start
        scope.launch {
            runCatching {
                val saved = prefsRepo.loadDspSettings()
                val restoredBands = _state.value.bands.mapIndexed { idx, b ->
                    val lvl = saved.bandLevelsMb.getOrElse(idx) { 0 }.coerceIn(b.minMb, b.maxMb)
                    b.copy(levelMb = lvl)
                }
                _state.update {
                    it.copy(
                        enabled = saved.enabled,
                        presetIndex = saved.presetIndex,
                        bands = restoredBands,
                        bassBoostStrength = saved.bassBoostStrength,
                        loudnessGainMb = saved.loudnessGainMb,
                        reverbPreset = saved.reverbPreset
                    )
                }
                applyCurrentStateToHardware()
            }
        }
    }

    fun attachToSession(audioSessionId: Int) {
        if (audioSessionId <= 0 || audioSessionId == currentSessionId) return
        releaseHardwareOnly()
        currentSessionId = audioSessionId

        val desired = _state.value
        runCatching {
            val eq = Equalizer(0, audioSessionId).apply {
                enabled = desired.enabled
            }
            equalizer = eq

            val range = eq.bandLevelRange
            val minMb = range[0].toInt()
            val maxMb = range[1].toInt()
            val numBands = eq.numberOfBands.toInt().coerceAtMost(5)

            val syncedBands = (0 until numBands).map { i ->
                val hz = eq.getCenterFreq(i.toShort()) / 1000
                val label = if (hz >= 1000) {
                    val khz = hz / 1000f
                    if (khz % 1f == 0f) "${khz.toInt()}kHz" else "${"%.1f".format(khz)}kHz"
                } else {
                    "${hz}Hz"
                }
                val savedMb = desired.bands.getOrNull(i)?.levelMb ?: 0
                val clamped = savedMb.coerceIn(minMb, maxMb)
                runCatching { eq.setBandLevel(i.toShort(), clamped.toShort()) }
                EqualizerBandUi(
                    index = i,
                    centerFreqLabel = label,
                    levelMb = clamped,
                    minMb = minMb,
                    maxMb = maxMb
                )
            }
            _state.update { it.copy(bands = syncedBands) }
        }

        runCatching {
            bassBoost = BassBoost(0, audioSessionId).apply {
                if (strengthSupported) setStrength(desired.bassBoostStrength.toShort())
                enabled = desired.enabled && desired.bassBoostStrength > 0
            }
        }

        runCatching {
            loudnessEnhancer = LoudnessEnhancer(audioSessionId).apply {
                setTargetGain(desired.loudnessGainMb)
                enabled = desired.enabled && desired.loudnessGainMb > 0
            }
        }

        runCatching {
            presetReverb = PresetReverb(0, audioSessionId).apply {
                preset = desired.reverbPreset.toHardwarePreset()
                enabled = desired.enabled && desired.reverbPreset != ReverbPresetUi.OFF
            }
        }
    }

    fun setEnabled(enabled: Boolean) {
        _state.update { it.copy(enabled = enabled) }
        applyCurrentStateToHardware()
        persistCurrentState()
    }

    fun applyPreset(presetIndex: Int) {
        val curve = presetCurves.getOrNull(presetIndex) ?: return
        val updatedBands = _state.value.bands.mapIndexed { idx, band ->
            val target = curve.getOrElse(idx) { 0 }.coerceIn(band.minMb, band.maxMb)
            band.copy(levelMb = target)
        }
        _state.update {
            it.copy(
                enabled = true,
                presetIndex = presetIndex,
                bands = updatedBands
            )
        }
        applyCurrentStateToHardware()
        persistCurrentState()
    }

    fun setBandLevel(bandIndex: Int, levelMb: Int) {
        val updatedBands = _state.value.bands.map { band ->
            if (band.index == bandIndex) {
                band.copy(levelMb = levelMb.coerceIn(band.minMb, band.maxMb))
            } else {
                band
            }
        }
        _state.update {
            it.copy(
                enabled = true,
                presetIndex = -1,
                bands = updatedBands
            )
        }
        applyCurrentStateToHardware()
        persistCurrentState()
    }

    fun setBassBoost(strength: Int) {
        val clamped = strength.coerceIn(0, 1000)
        _state.update { it.copy(enabled = if (clamped > 0) true else it.enabled, bassBoostStrength = clamped) }
        applyCurrentStateToHardware()
        persistCurrentState()
    }

    fun setLoudnessGain(gainMb: Int) {
        val clamped = gainMb.coerceIn(0, 1000)
        _state.update { it.copy(enabled = if (clamped > 0) true else it.enabled, loudnessGainMb = clamped) }
        applyCurrentStateToHardware()
        persistCurrentState()
    }

    fun setReverbPreset(preset: ReverbPresetUi) {
        _state.update {
            it.copy(
                enabled = if (preset != ReverbPresetUi.OFF) true else it.enabled,
                reverbPreset = preset
            )
        }
        applyCurrentStateToHardware()
        persistCurrentState()
    }

    private fun applyCurrentStateToHardware() {
        val st = _state.value
        runCatching {
            equalizer?.let { eq ->
                st.bands.forEach { b ->
                    runCatching { eq.setBandLevel(b.index.toShort(), b.levelMb.toShort()) }
                }
                eq.enabled = st.enabled
            }
        }
        runCatching {
            bassBoost?.let { bb ->
                if (bb.strengthSupported) bb.setStrength(st.bassBoostStrength.toShort())
                bb.enabled = st.enabled && st.bassBoostStrength > 0
            }
        }
        runCatching {
            loudnessEnhancer?.let { le ->
                le.setTargetGain(st.loudnessGainMb)
                le.enabled = st.enabled && st.loudnessGainMb > 0
            }
        }
        runCatching {
            presetReverb?.let { rv ->
                rv.preset = st.reverbPreset.toHardwarePreset()
                rv.enabled = st.enabled && st.reverbPreset != ReverbPresetUi.OFF
            }
        }
    }

    private fun persistCurrentState() {
        val st = _state.value
        scope.launch {
            runCatching {
                prefsRepo.saveDspSettings(
                    PersistedDspSettings(
                        enabled = st.enabled,
                        presetIndex = st.presetIndex,
                        bandLevelsMb = st.bands.map { it.levelMb },
                        bassBoostStrength = st.bassBoostStrength,
                        loudnessGainMb = st.loudnessGainMb,
                        reverbPreset = st.reverbPreset
                    )
                )
            }
        }
    }

    private fun ReverbPresetUi.toHardwarePreset(): Short = when (this) {
        ReverbPresetUi.OFF -> PresetReverb.PRESET_NONE
        ReverbPresetUi.SMALL_ROOM -> PresetReverb.PRESET_SMALLROOM
        ReverbPresetUi.STUDIO -> PresetReverb.PRESET_MEDIUMROOM
        ReverbPresetUi.CONCERT_HALL -> PresetReverb.PRESET_LARGEHALL
        ReverbPresetUi.PLATE -> PresetReverb.PRESET_PLATE
    }

    private fun releaseHardwareOnly() {
        runCatching { equalizer?.release() }
        runCatching { bassBoost?.release() }
        runCatching { loudnessEnhancer?.release() }
        runCatching { presetReverb?.release() }
        equalizer = null
        bassBoost = null
        loudnessEnhancer = null
        presetReverb = null
    }

    fun release() {
        releaseHardwareOnly()
        currentSessionId = 0
    }
}
