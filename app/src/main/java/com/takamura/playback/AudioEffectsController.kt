package com.takamura.playback

import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer
import android.media.audiofx.PresetReverb
import com.takamura.domain.model.EqualizerBandUi
import com.takamura.domain.model.EqualizerState
import com.takamura.domain.model.ReverbPresetUi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class AudioEffectsController {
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
        intArrayOf(340, 260, 80, -80, -140),    // 1 Warm Vinyl
        intArrayOf(680, 440, -60, 120, 220),    // 2 Sub Bass
        intArrayOf(-180, 140, 480, 400, 140),   // 3 Studio Vocal
        intArrayOf(280, 320, 120, 220, 360),    // 4 Jazz Kissa
        intArrayOf(540, 240, -140, 320, 520),   // 5 Electronic
        intArrayOf(240, 200, 120, 280, 360),    // 6 Acoustic
        intArrayOf(440, 180, -160, 280, 460),   // 7 Rock
        intArrayOf(340, 140, -120, -100, 140),  // 8 Late Night
        intArrayOf(-80, 40, 160, 420, 620)      // 9 Treble Air
    )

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
                if (strengthSupported) {
                    setStrength(desired.bassBoostStrength.toShort())
                }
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
                val hwPreset = desired.reverbPreset.toHardwarePreset()
                preset = hwPreset
                enabled = desired.enabled && desired.reverbPreset != ReverbPresetUi.OFF
            }
        }
    }

    fun setEnabled(enabled: Boolean) {
        _state.update { it.copy(enabled = enabled) }
        val st = _state.value
        runCatching { equalizer?.enabled = enabled }
        runCatching { bassBoost?.enabled = enabled && st.bassBoostStrength > 0 }
        runCatching { loudnessEnhancer?.enabled = enabled && st.loudnessGainMb > 0 }
        runCatching { presetReverb?.enabled = enabled && st.reverbPreset != ReverbPresetUi.OFF }
    }

    fun applyPreset(presetIndex: Int) {
        val curve = presetCurves.getOrNull(presetIndex) ?: return
        val eq = equalizer
        val updatedBands = _state.value.bands.mapIndexed { idx, band ->
            val target = curve.getOrElse(idx) { 0 }.coerceIn(band.minMb, band.maxMb)
            runCatching { eq?.setBandLevel(idx.toShort(), target.toShort()) }
            band.copy(levelMb = target)
        }
        _state.update {
            it.copy(
                enabled = true,
                presetIndex = presetIndex,
                bands = updatedBands
            )
        }
        runCatching { equalizer?.enabled = true }
    }

    fun setBandLevel(bandIndex: Int, levelMb: Int) {
        val eq = equalizer
        val updatedBands = _state.value.bands.map { band ->
            if (band.index == bandIndex) {
                val clamped = levelMb.coerceIn(band.minMb, band.maxMb)
                runCatching { eq?.setBandLevel(bandIndex.toShort(), clamped.toShort()) }
                band.copy(levelMb = clamped)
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
        runCatching { equalizer?.enabled = true }
    }

    fun setBassBoost(strength: Int) {
        val clamped = strength.coerceIn(0, 1000)
        _state.update { it.copy(enabled = if (clamped > 0) true else it.enabled, bassBoostStrength = clamped) }
        val active = _state.value.enabled
        runCatching {
            equalizer?.enabled = active
            bassBoost?.let { bb ->
                if (bb.strengthSupported) bb.setStrength(clamped.toShort())
                bb.enabled = active && clamped > 0
            }
        }
    }

    fun setLoudnessGain(gainMb: Int) {
        val clamped = gainMb.coerceIn(0, 1000)
        _state.update { it.copy(enabled = if (clamped > 0) true else it.enabled, loudnessGainMb = clamped) }
        val active = _state.value.enabled
        runCatching {
            equalizer?.enabled = active
            loudnessEnhancer?.let { le ->
                le.setTargetGain(clamped)
                le.enabled = active && clamped > 0
            }
        }
    }

    fun setReverbPreset(preset: ReverbPresetUi) {
        _state.update {
            it.copy(
                enabled = if (preset != ReverbPresetUi.OFF) true else it.enabled,
                reverbPreset = preset
            )
        }
        val active = _state.value.enabled
        runCatching {
            equalizer?.enabled = active
            presetReverb?.let { rv ->
                rv.preset = preset.toHardwarePreset()
                rv.enabled = active && preset != ReverbPresetUi.OFF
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
