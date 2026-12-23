package com.kyawzinlinn.sonora.playback

import kotlin.concurrent.Volatile
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

enum class DesktopEqPreset(
    val label: String,
    /** 5-band gains in dB: 60 Hz, 230 Hz, 910 Hz, 3.6 kHz, 14 kHz. */
    val gainsDb: FloatArray,
) {
    FLAT("Flat", floatArrayOf(0f, 0f, 0f, 0f, 0f)),
    BASS_BOOST("Bass Boost", floatArrayOf(6f, 4f, 0f, -1f, 0f)),
    VOCAL("Vocal", floatArrayOf(-2f, 0f, 4f, 4.5f, 1.5f)),
    ACOUSTIC("Acoustic", floatArrayOf(3f, 2f, 1f, 3f, 3.5f)),
    ELECTRONIC("Electronic", floatArrayOf(5.5f, 3f, -1.5f, 2.5f, 5f)),
    LATE_NIGHT("Late Night", floatArrayOf(2f, 2.5f, 3f, 1.5f, -2f)),
}

object DesktopEqController {
    @Volatile
    var preset: DesktopEqPreset = DesktopEqPreset.FLAT
}

/**
 * Lightweight 5-band stereo peaking IIR equalizer for Desktop PCM playback.
 */
class BiquadEqualizer(
    private val sampleRate: Int,
) {
    private val centerFreqs = floatArrayOf(60f, 230f, 910f, 3600f, 14000f)
    private val bands = Array(5) { PeakingBand() }
    private var appliedPreset: DesktopEqPreset? = null

    fun updatePreset(preset: DesktopEqPreset) {
        if (appliedPreset == preset) return
        appliedPreset = preset
        for (i in centerFreqs.indices) {
            bands[i].configure(
                freq = centerFreqs[i].toDouble(),
                sampleRate = sampleRate.toDouble().coerceAtLeast(8000.0),
                gainDb = preset.gainsDb[i].toDouble(),
                q = 1.1,
            )
        }
    }

    fun process(sample: Float, channel: Int): Float {
        if (appliedPreset == null || appliedPreset == DesktopEqPreset.FLAT) return sample
        var x = sample
        val ch = channel.coerceIn(0, 1)
        for (band in bands) {
            x = band.process(x, ch)
        }
        return x.coerceIn(-1f, 1f)
    }

    private class PeakingBand {
        private var b0 = 1.0
        private var b1 = 0.0
        private var b2 = 0.0
        private var a1 = 0.0
        private var a2 = 0.0

        private val x1 = DoubleArray(2)
        private val x2 = DoubleArray(2)
        private val y1 = DoubleArray(2)
        private val y2 = DoubleArray(2)

        fun configure(freq: Double, sampleRate: Double, gainDb: Double, q: Double) {
            if (gainDb == 0.0) {
                b0 = 1.0; b1 = 0.0; b2 = 0.0; a1 = 0.0; a2 = 0.0
                return
            }
            val a = 10.0.pow(gainDb / 40.0)
            val w0 = 2.0 * PI * (freq / sampleRate).coerceIn(0.001, 0.45)
            val cosW0 = cos(w0)
            val alpha = sin(w0) / (2.0 * q)

            val b0Raw = 1.0 + alpha * a
            val b1Raw = -2.0 * cosW0
            val b2Raw = 1.0 - alpha * a
            val a0Raw = 1.0 + alpha / a
            val a1Raw = -2.0 * cosW0
            val a2Raw = 1.0 - alpha / a

            b0 = b0Raw / a0Raw
            b1 = b1Raw / a0Raw
            b2 = b2Raw / a0Raw
            a1 = a1Raw / a0Raw
            a2 = a2Raw / a0Raw
        }

        fun process(input: Float, ch: Int): Float {
            val x = input.toDouble()
            val y = b0 * x + b1 * x1[ch] + b2 * x2[ch] - a1 * y1[ch] - a2 * y2[ch]
            x2[ch] = x1[ch]
            x1[ch] = x
            y2[ch] = y1[ch]
            y1[ch] = y
            return y.toFloat()
        }
    }
}
