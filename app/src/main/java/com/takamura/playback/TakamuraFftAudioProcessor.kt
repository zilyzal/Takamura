package com.takamura.playback

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import java.nio.ByteBuffer
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Lock-free shared audio telemetry and stereo DSP control bridge between ExoPlayer's
 * audio rendering thread and Compose's 120Hz draw/shader passes.
 *
 * Requires ZERO runtime permissions (no RECORD_AUDIO) because PCM is tapped directly
 * inside our own Media3 AudioProcessor pipeline.
 */
object TakamuraAudioTap {
    const val BAND_COUNT: Int = 32

    @Volatile
    var balance: Float = 0f

    @Volatile
    var monoDownmix: Boolean = false

    @Volatile
    var fftEnabled: Boolean = true

    val bands: FloatArray = FloatArray(BAND_COUNT)
    val peaks: FloatArray = FloatArray(BAND_COUNT)

    @Volatile
    var bassEnergy: Float = 0f

    @Volatile
    var hasLiveSignal: Boolean = false

    @Volatile
    var lastUpdateMs: Long = 0L

    fun isSignalFresh(nowMs: Long = System.currentTimeMillis()): Boolean {
        return fftEnabled && hasLiveSignal && (nowMs - lastUpdateMs) <= 450L
    }

    fun clearSignal() {
        for (i in 0 until BAND_COUNT) {
            bands[i] = 0f
            peaks[i] = 0f
        }
        bassEnergy = 0f
        hasLiveSignal = false
    }
}

/**
 * Allocation-free real-time PCM AudioProcessor providing:
 * 1. Studio L/R stereo balance (-1.0..+1.0) & optional mono downmix directly on 16-bit PCM.
 * 2. Zero-permission 512-point in-place radix-2 Cooley-Tukey FFT mapped to 32 log-spaced bands
 *    with fast-attack / smooth-decay envelopes, gravity peak caps, and sub-bass energy tracking.
 */
@UnstableApi
class TakamuraFftAudioProcessor : BaseAudioProcessor() {

    private val fftSize = 512
    private val halfSize = fftSize / 2

    private val sampleRing = FloatArray(fftSize)
    private var ringPos = 0

    private val fftReal = FloatArray(fftSize)
    private val fftImag = FloatArray(fftSize)
    private val hannWindow = FloatArray(fftSize)
    private val bitRev = IntArray(fftSize)
    private val cosTable = FloatArray(halfSize)
    private val sinTable = FloatArray(halfSize)

    private val bandStartBin = IntArray(TakamuraAudioTap.BAND_COUNT)
    private val bandEndBin = IntArray(TakamuraAudioTap.BAND_COUNT)
    private val peakVelocity = FloatArray(TakamuraAudioTap.BAND_COUNT)

    private var smoothedBass = 0f

    init {
        // Precompute Hann window
        val nMinus1 = (fftSize - 1).toDouble()
        for (i in 0 until fftSize) {
            hannWindow[i] = (0.5 * (1.0 - cos(2.0 * PI * i / nMinus1))).toFloat()
        }

        // Precompute 9-bit reversal table for 512-point FFT
        val bits = 9
        for (i in 0 until fftSize) {
            var x = i
            var rev = 0
            for (b in 0 until bits) {
                rev = (rev shl 1) or (x and 1)
                x = x ushr 1
            }
            bitRev[i] = rev
        }

        // Precompute radix-2 twiddle tables
        for (i in 0 until halfSize) {
            val angle = -2.0 * PI * i / fftSize
            cosTable[i] = cos(angle).toFloat()
            sinTable[i] = sin(angle).toFloat()
        }

        // Precompute 32 logarithmically spaced FFT bin ranges covering bins 1..255
        val minBin = 1.0
        val maxBin = (halfSize - 1).toDouble()
        val count = TakamuraAudioTap.BAND_COUNT
        var prevEnd = 0
        for (b in 0 until count) {
            val f0 = minBin * (maxBin / minBin).pow(b.toDouble() / count)
            val f1 = minBin * (maxBin / minBin).pow((b + 1).toDouble() / count)
            val start = f0.roundToInt().coerceIn(maxOf(1, prevEnd), halfSize - 1)
            val end = f1.roundToInt().coerceIn(start, halfSize - 1)
            bandStartBin[b] = start
            bandEndBin[b] = end
            prevEnd = end
        }
    }

    override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
        // Process standard 16-bit PCM; bypass all other encodings safely without touching them.
        if (inputAudioFormat.encoding != C.ENCODING_PCM_16BIT) {
            return AudioProcessor.AudioFormat.NOT_SET
        }
        return inputAudioFormat
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val remaining = inputBuffer.remaining()
        if (remaining <= 0) return

        val outBuffer = replaceOutputBuffer(remaining)
        val channels = inputAudioFormat.channelCount.coerceAtLeast(1)
        val bal = TakamuraAudioTap.balance.coerceIn(-1f, 1f)
        val mono = TakamuraAudioTap.monoDownmix
        val doFft = TakamuraAudioTap.fftEnabled

        val leftGain = if (bal > 0f) 1f - bal else 1f
        val rightGain = if (bal < 0f) 1f + bal else 1f
        val needsGain = (bal != 0f) || mono

        val frameBytes = channels * 2
        val frameCount = remaining / frameBytes

        if (channels == 2) {
            for (f in 0 until frameCount) {
                val rawL = inputBuffer.short.toInt()
                val rawR = inputBuffer.short.toInt()

                val outL: Int
                val outR: Int
                if (needsGain) {
                    if (mono) {
                        val mid = (rawL + rawR) * 0.5f
                        outL = (mid * leftGain).toInt().coerceIn(-32768, 32767)
                        outR = (mid * rightGain).toInt().coerceIn(-32768, 32767)
                    } else {
                        outL = (rawL * leftGain).toInt().coerceIn(-32768, 32767)
                        outR = (rawR * rightGain).toInt().coerceIn(-32768, 32767)
                    }
                } else {
                    outL = rawL
                    outR = rawR
                }

                outBuffer.putShort(outL.toShort())
                outBuffer.putShort(outR.toShort())

                if (doFft) {
                    sampleRing[ringPos++] = (outL + outR) * (0.5f / 32768f)
                    if (ringPos >= fftSize) {
                        ringPos = 0
                        computeFftAndPublish()
                    }
                }
            }
        } else {
            for (f in 0 until frameCount) {
                var sum = 0f
                if (mono && channels > 1) {
                    for (c in 0 until channels) {
                        sum += inputBuffer.short.toInt()
                    }
                    val mid = sum / channels
                    for (c in 0 until channels) {
                        val g = when (c) {
                            0 -> leftGain
                            1 -> rightGain
                            else -> 1f
                        }
                        val sample = (mid * g).toInt().coerceIn(-32768, 32767)
                        outBuffer.putShort(sample.toShort())
                    }
                    if (doFft) {
                        sampleRing[ringPos++] = mid / 32768f
                        if (ringPos >= fftSize) {
                            ringPos = 0
                            computeFftAndPublish()
                        }
                    }
                } else {
                    for (c in 0 until channels) {
                        val raw = inputBuffer.short.toInt()
                        val g = when (c) {
                            0 -> if (channels >= 2) leftGain else 1f
                            1 -> rightGain
                            else -> 1f
                        }
                        val sample = if (g != 1f) (raw * g).toInt().coerceIn(-32768, 32767) else raw
                        outBuffer.putShort(sample.toShort())
                        sum += sample
                    }
                    if (doFft) {
                        sampleRing[ringPos++] = (sum / channels) / 32768f
                        if (ringPos >= fftSize) {
                            ringPos = 0
                            computeFftAndPublish()
                        }
                    }
                }
            }
        }

        // Preserve any trailing bytes safely
        while (inputBuffer.hasRemaining()) {
            outBuffer.put(inputBuffer.get())
        }

        if (!doFft && TakamuraAudioTap.hasLiveSignal) {
            TakamuraAudioTap.clearSignal()
        }

        outBuffer.flip()
    }

    private fun computeFftAndPublish() {
        // 1. Apply Hann window & bit-reversal permutation
        for (i in 0 until fftSize) {
            val j = bitRev[i]
            fftReal[j] = sampleRing[i] * hannWindow[i]
            fftImag[j] = 0f
        }

        // 2. Iterative in-place radix-2 Cooley-Tukey FFT
        var size = 2
        while (size <= fftSize) {
            val half = size ushr 1
            val step = fftSize / size
            var i = 0
            while (i < fftSize) {
                var k = 0
                for (j in i until i + half) {
                    val wr = cosTable[k]
                    val wi = sinTable[k]
                    val idx2 = j + half
                    val tr = fftReal[idx2] * wr - fftImag[idx2] * wi
                    val ti = fftReal[idx2] * wi + fftImag[idx2] * wr
                    fftReal[idx2] = fftReal[j] - tr
                    fftImag[idx2] = fftImag[j] - ti
                    fftReal[j] += tr
                    fftImag[j] += ti
                    k += step
                }
                i += size
            }
            size = size shl 1
        }

        // 3. Map bins 1..255 into 32 log-spaced bands with asymmetric envelope & peak gravity
        val invNorm = 2f / fftSize
        val bands = TakamuraAudioTap.bands
        val peaks = TakamuraAudioTap.peaks

        for (b in 0 until TakamuraAudioTap.BAND_COUNT) {
            val start = bandStartBin[b]
            val end = bandEndBin[b]
            var peakMag = 0f
            var sumSq = 0f
            var count = 0
            for (bin in start..end) {
                val re = fftReal[bin] * invNorm
                val im = fftImag[bin] * invNorm
                val mag = sqrt(re * re + im * im)
                if (mag > peakMag) peakMag = mag
                sumSq += mag * mag
                count++
            }
            val rms = if (count > 0) sqrt(sumSq / count) else 0f
            val combined = peakMag * 0.55f + rms * 0.45f
            val tilt = 1f + b * 0.032f
            val target = (ln(1f + combined * 18f * tilt) / 3.4f).coerceIn(0f, 1f)

            val prev = bands[b]
            val smooth = if (target > prev) {
                prev + (target - prev) * 0.65f
            } else {
                prev + (target - prev) * 0.14f
            }
            bands[b] = smooth

            val prevPeak = peaks[b]
            if (smooth >= prevPeak) {
                peaks[b] = smooth
                peakVelocity[b] = 0f
            } else {
                peakVelocity[b] = (peakVelocity[b] + 0.0024f).coerceAtMost(0.038f)
                peaks[b] = (prevPeak - peakVelocity[b]).coerceAtLeast(smooth)
            }
        }

        // 4. Bass energy (bins 1..6 ~ 86Hz..516Hz at 44.1kHz)
        var bassSum = 0f
        for (bin in 1..6) {
            val re = fftReal[bin] * invNorm
            val im = fftImag[bin] * invNorm
            bassSum += sqrt(re * re + im * im)
        }
        val bassRaw = (ln(1f + (bassSum / 6f) * 14f) / 2.9f).coerceIn(0f, 1f)
        smoothedBass = if (bassRaw > smoothedBass) {
            smoothedBass + (bassRaw - smoothedBass) * 0.65f
        } else {
            smoothedBass + (bassRaw - smoothedBass) * 0.16f
        }

        TakamuraAudioTap.bassEnergy = smoothedBass
        TakamuraAudioTap.lastUpdateMs = System.currentTimeMillis()
        TakamuraAudioTap.hasLiveSignal = true
    }

    @Suppress("OVERRIDE_DEPRECATION")
    override fun onFlush() {
        ringPos = 0
        smoothedBass = 0f
        for (i in peakVelocity.indices) peakVelocity[i] = 0f
        TakamuraAudioTap.clearSignal()
    }

    override fun onReset() {
        ringPos = 0
        smoothedBass = 0f
        for (i in peakVelocity.indices) peakVelocity[i] = 0f
        TakamuraAudioTap.clearSignal()
    }
}
