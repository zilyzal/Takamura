package com.takamura.playback

import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import com.takamura.domain.model.EqualizerBandUi
import com.takamura.domain.model.EqualizerState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class AudioEffectsController {
    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var currentSessionId: Int = 0

    private val _state = MutableStateFlow(EqualizerState())
    val state: StateFlow<EqualizerState> = _state.asStateFlow()

    // Curated 5-band preset curves in millibels (range typically -1500..1500)
    private val presetCurves = listOf(
        intArrayOf(0, 0, 0, 0, 0),             // Flat
        intArrayOf(550, 350, 0, 100, 200),     // Bass Boost
        intArrayOf(-150, 100, 400, 350, 100),  // Vocal
        intArrayOf(450, 200, -100, 250, 450),  // Electronic
        intArrayOf(350, 150, -150, 200, 400),  // Rock
        intArrayOf(200, 150, 100, 200, 250)    // Acoustic
    )

    fun attachToSession(audioSessionId: Int) {
        if (audioSessionId <= 0 || audioSessionId == currentSessionId) return
        release()
        currentSessionId = audioSessionId

        runCatching {
            val eq = Equalizer(0, audioSessionId).apply {
                enabled = _state.value.enabled
            }
            equalizer = eq

            val bb = BassBoost(0, audioSessionId).apply {
                enabled = _state.value.enabled && _state.value.bassBoostStrength > 0
                if (strengthSupported) {
                    setStrength(_state.value.bassBoostStrength.toShort())
                }
            }
            bassBoost = bb

            val range = eq.bandLevelRange
            val minMb = range[0].toInt()
            val maxMb = range[1].toInt()
            val numBands = eq.numberOfBands.toInt().coerceAtMost(5)

            val bands = (0 until numBands).map { i ->
                val hz = eq.getCenterFreq(i.toShort()) / 1000
                val label = if (hz >= 1000) "${hz / 1000}kHz" else "${hz}Hz"
                EqualizerBandUi(
                    index = i,
                    centerFreqLabel = label,
                    levelMb = eq.getBandLevel(i.toShort()).toInt(),
                    minMb = minMb,
                    maxMb = maxMb
                )
            }
            _state.update { it.copy(bands = bands) }
        }
    }

    fun setEnabled(enabled: Boolean) {
        runCatching {
            equalizer?.enabled = enabled
            bassBoost?.enabled = enabled && _state.value.bassBoostStrength > 0
        }
        _state.update { it.copy(enabled = enabled) }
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
                bands = updatedBands
            )
        }
        runCatching { equalizer?.enabled = true }
    }

    fun setBassBoost(strength: Int) {
        val clamped = strength.coerceIn(0, 1000)
        runCatching {
            bassBoost?.let { bb ->
                if (bb.strengthSupported) {
                    bb.setStrength(clamped.toShort())
                }
                bb.enabled = _state.value.enabled && clamped > 0
            }
        }
        _state.update { it.copy(bassBoostStrength = clamped) }
    }

    fun release() {
        runCatching { equalizer?.release() }
        runCatching { bassBoost?.release() }
        equalizer = null
        bassBoost = null
        currentSessionId = 0
    }
}
