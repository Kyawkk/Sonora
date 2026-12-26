package com.kyawzinlinn.sonora.playback.audio

import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor.AudioFormat
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import com.kyawzinlinn.sonora.playback.model.AudioDspSettings
import java.nio.ByteBuffer
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Stereo DSP processor applying:
 * 1) Optional Karaoke Vocal Cut (band-limited mid-channel attenuation preserving bass & treble)
 * 2) Optional Mono downmix
 * 3) Continuous left/right channel balance
 * across 32-bit float and 16-bit PCM buffers with zero per-buffer allocations.
 */
@OptIn(UnstableApi::class)
class ChannelBalanceAudioProcessor : BaseAudioProcessor() {

    // 2nd-order Butterworth low-pass at bassCutoffHz (preserves kick/bass)
    // and 1-pole low-pass at ~5.8 kHz (preserves cymbals/air above core vocal band).
    private var configuredSampleRate = 48_000
    private var configuredCutoffHz = 180
    private var b0 = 0f
    private var b1 = 0f
    private var b2 = 0f
    private var a1 = 0f
    private var a2 = 0f
    private var x1 = 0f
    private var x2 = 0f
    private var y1 = 0f
    private var y2 = 0f
    private var lpVocalTop = 0f
    private var lpSide1 = 0f
    private var lpSide2 = 0f
    private var xfLpL = 0f
    private var xfLpR = 0f
    private var xfCoeff = 0.085f

    // Per-sample smoothed DSP parameters to prevent zipper noise / clicks on slider drags & toggles.
    private var curKaraokeMix = 0f
    private var curKeepMid = 0.05f
    private var curInstBoost = 1.15f
    private var curInstMidBoost = 1.05f
    private var curAirTrim = 0.25f
    private var curCrossfeed = 0f
    private var curLeftGain = 1f
    private var curRightGain = 1f
    private var frameCounter = 0
    private var smoothedEnergy = 0f
    private var slowRms = 0.20f
    private var curNormGain = 1f

    override fun onConfigure(inputAudioFormat: AudioFormat): AudioFormat {
        val supportedEncoding = inputAudioFormat.encoding == C.ENCODING_PCM_16BIT ||
            inputAudioFormat.encoding == C.ENCODING_PCM_FLOAT
        if (!supportedEncoding || inputAudioFormat.channelCount != 2) {
            return AudioFormat.NOT_SET
        }
        configuredSampleRate = inputAudioFormat.sampleRate.coerceAtLeast(8_000)
        configuredCutoffHz = AudioDspSettings.karaokeBassCutoffHz.coerceIn(100, 340)
        // ~700 Hz 1-pole head-shadowing low-pass for natural headphone crossfeed.
        xfCoeff = (1.0 - kotlin.math.exp(-2.0 * PI * 700.0 / configuredSampleRate)).toFloat().coerceIn(0.02f, 0.35f)
        configureBassLowPass(configuredSampleRate, configuredCutoffHz)
        resetFilterState()
        return inputAudioFormat
    }

    override fun onReset() {
        resetFilterState()
    }

    private fun configureBassLowPass(sampleRate: Int, cutoffHz: Int) {
        val q = 0.7071
        val w0 = 2.0 * PI * cutoffHz.toDouble() / sampleRate
        val cosW0 = cos(w0)
        val alpha = sin(w0) / (2.0 * q)
        val a0 = 1.0 + alpha
        b0 = (((1.0 - cosW0) / 2.0) / a0).toFloat()
        b1 = ((1.0 - cosW0) / a0).toFloat()
        b2 = (((1.0 - cosW0) / 2.0) / a0).toFloat()
        a1 = ((-2.0 * cosW0) / a0).toFloat()
        a2 = ((1.0 - alpha) / a0).toFloat()
    }

    private fun resetFilterState() {
        x1 = 0f
        x2 = 0f
        y1 = 0f
        y2 = 0f
        lpVocalTop = 0f
        lpSide1 = 0f
        lpSide2 = 0f
        xfLpL = 0f
        xfLpR = 0f
    }

    private fun softLimit(x: Float): Float {
        val ax = kotlin.math.abs(x)
        if (ax <= 0.92f) return x
        val excess = ax - 0.92f
        val limited = 0.92f + 0.078f * (excess / (0.078f + excess))
        return if (x < 0f) -limited else limited
    }

    private fun lowPassBass(mid: Float): Float {
        val y = b0 * mid + b1 * x1 + b2 * x2 - a1 * y1 - a2 * y2
        x2 = x1
        x1 = mid
        y2 = y1
        y1 = y
        return y
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val remaining = inputBuffer.remaining()
        if (remaining == 0) return

        val bal = AudioDspSettings.channelBalance.coerceIn(-1f, 1f)
        val mono = AudioDspSettings.monoAudio
        val karaoke = AudioDspSettings.karaokeMode
        val normalize = AudioDspSettings.normalizeVolume
        val targetCrossfeed = if (mono) 0f else AudioDspSettings.crossfeedAmount.coerceIn(0f, 0.5f)
        val limiter = AudioDspSettings.peakLimiterEnabled
        val targetKeepMid = (1f - AudioDspSettings.karaokeVocalCut.coerceIn(0f, 1f))
        val targetInstBoost = AudioDspSettings.karaokeInstrumentalBoost.coerceIn(1f, 3f)
        val targetInstMidBoost = 1f + (targetInstBoost - 1f) * 0.35f
        val targetAirTrim = AudioDspSettings.karaokeAirTrim.coerceIn(0f, 1f)
        val targetCutoff = AudioDspSettings.karaokeBassCutoffHz.coerceIn(100, 340)
        if (karaoke && targetCutoff != configuredCutoffHz) {
            configuredCutoffHz = targetCutoff
            configureBassLowPass(configuredSampleRate, targetCutoff)
        }
        val out = replaceOutputBuffer(remaining)

        val targetKaraokeMix = if (karaoke && !mono) 1f else 0f
        val targetLeftGain = if (bal > 0f) 1f - bal else 1f
        val targetRightGain = if (bal < 0f) 1f + bal else 1f
        val smooth = 0.0025f

        val isBypassed = targetKaraokeMix == 0f && curKaraokeMix < 0.001f &&
            targetCrossfeed == 0f && curCrossfeed < 0.001f &&
            !normalize && kotlin.math.abs(curNormGain - 1f) < 0.001f &&
            !limiter && !mono && bal == 0f &&
            kotlin.math.abs(curLeftGain - 1f) < 0.001f && kotlin.math.abs(curRightGain - 1f) < 0.001f
        if (isBypassed) {
            smoothedEnergy *= 0.85f
            AudioDspSettings.audioEnergy = smoothedEnergy
            out.put(inputBuffer)
            out.flip()
            return
        }

        val targetNormGain = if (normalize) {
            (0.20f / slowRms.coerceAtLeast(0.05f)).coerceIn(0.60f, 1.55f)
        } else {
            1f
        }
        val normSmooth = 0.00025f

        var energyAccum = 0f
        var energySamples = 0
        var rmsAccum = 0f

        when (inputAudioFormat.encoding) {
            C.ENCODING_PCM_FLOAT -> {
                while (inputBuffer.remaining() >= 8) {
                    var outL = inputBuffer.float
                    var outR = inputBuffer.float
                    if ((frameCounter++ and 31) == 0) {
                        val amp = (kotlin.math.abs(outL) + kotlin.math.abs(outR)) * 0.5f
                        energyAccum += amp
                        rmsAccum += amp * amp
                        energySamples++
                    }
                    curNormGain += normSmooth * (targetNormGain - curNormGain)
                    curKaraokeMix += smooth * (targetKaraokeMix - curKaraokeMix)
                    curKeepMid += smooth * (targetKeepMid - curKeepMid)
                    curInstBoost += smooth * (targetInstBoost - curInstBoost)
                    curInstMidBoost += smooth * (targetInstMidBoost - curInstMidBoost)
                    curAirTrim += smooth * (targetAirTrim - curAirTrim)
                    curCrossfeed += smooth * (targetCrossfeed - curCrossfeed)
                    curLeftGain += smooth * (targetLeftGain - curLeftGain)
                    curRightGain += smooth * (targetRightGain - curRightGain)

                    if (curKaraokeMix > 0.001f && !mono) {
                        val mid = (outL + outR) * 0.5f
                        val rawSide = (outL - outR) * 0.5f * curInstBoost
                        lpSide1 += 0.28f * (rawSide - lpSide1)
                        lpSide2 += 0.28f * (lpSide1 - lpSide2)
                        val side = rawSide + (lpSide2 - rawSide) * (curAirTrim * 0.90f)
                        val bassMid = lowPassBass(mid)
                        lpVocalTop += 0.54f * (mid - lpVocalTop)
                        val vocalMid = lpVocalTop - bassMid
                        val sparkleMid = mid - lpVocalTop
                        val reducedMid = (bassMid + sparkleMid * 0.65f) * curInstMidBoost + vocalMid * curKeepMid
                        val kL = reducedMid + side
                        val kR = reducedMid - side
                        outL += (kL - outL) * curKaraokeMix
                        outR += (kR - outR) * curKaraokeMix
                    }
                    if (curCrossfeed > 0.001f && !mono) {
                        xfLpL += xfCoeff * (outL - xfLpL)
                        xfLpR += xfCoeff * (outR - xfLpR)
                        val norm = 1f / (1f + curCrossfeed)
                        outL = (outL + curCrossfeed * xfLpR) * norm
                        outR = (outR + curCrossfeed * xfLpL) * norm
                    }
                    if (mono) {
                        val mid = (outL + outR) * 0.5f
                        outL = mid
                        outR = mid
                    }
                    val finalL = outL * curLeftGain * curNormGain
                    val finalR = outR * curRightGain * curNormGain
                    out.putFloat((if (limiter) softLimit(finalL) else finalL).coerceIn(-1f, 1f))
                    out.putFloat((if (limiter) softLimit(finalR) else finalR).coerceIn(-1f, 1f))
                }
            }
            C.ENCODING_PCM_16BIT -> {
                while (inputBuffer.remaining() >= 4) {
                    var outL = inputBuffer.short.toFloat() / 32768f
                    var outR = inputBuffer.short.toFloat() / 32768f
                    if ((frameCounter++ and 31) == 0) {
                        val amp = (kotlin.math.abs(outL) + kotlin.math.abs(outR)) * 0.5f
                        energyAccum += amp
                        rmsAccum += amp * amp
                        energySamples++
                    }
                    curNormGain += normSmooth * (targetNormGain - curNormGain)
                    curKaraokeMix += smooth * (targetKaraokeMix - curKaraokeMix)
                    curKeepMid += smooth * (targetKeepMid - curKeepMid)
                    curInstBoost += smooth * (targetInstBoost - curInstBoost)
                    curInstMidBoost += smooth * (targetInstMidBoost - curInstMidBoost)
                    curAirTrim += smooth * (targetAirTrim - curAirTrim)
                    curCrossfeed += smooth * (targetCrossfeed - curCrossfeed)
                    curLeftGain += smooth * (targetLeftGain - curLeftGain)
                    curRightGain += smooth * (targetRightGain - curRightGain)

                    if (curKaraokeMix > 0.001f && !mono) {
                        val mid = (outL + outR) * 0.5f
                        val rawSide = (outL - outR) * 0.5f * curInstBoost
                        lpSide1 += 0.28f * (rawSide - lpSide1)
                        lpSide2 += 0.28f * (lpSide1 - lpSide2)
                        val side = rawSide + (lpSide2 - rawSide) * (curAirTrim * 0.90f)
                        val bassMid = lowPassBass(mid)
                        lpVocalTop += 0.54f * (mid - lpVocalTop)
                        val vocalMid = lpVocalTop - bassMid
                        val sparkleMid = mid - lpVocalTop
                        val reducedMid = (bassMid + sparkleMid * 0.65f) * curInstMidBoost + vocalMid * curKeepMid
                        val kL = reducedMid + side
                        val kR = reducedMid - side
                        outL += (kL - outL) * curKaraokeMix
                        outR += (kR - outR) * curKaraokeMix
                    }
                    if (curCrossfeed > 0.001f && !mono) {
                        xfLpL += xfCoeff * (outL - xfLpL)
                        xfLpR += xfCoeff * (outR - xfLpR)
                        val norm = 1f / (1f + curCrossfeed)
                        outL = (outL + curCrossfeed * xfLpR) * norm
                        outR = (outR + curCrossfeed * xfLpL) * norm
                    }
                    if (mono) {
                        val mid = (outL + outR) * 0.5f
                        outL = mid
                        outR = mid
                    }
                    val finalL = outL * curLeftGain * curNormGain
                    val finalR = outR * curRightGain * curNormGain
                    val limitedL = if (limiter) softLimit(finalL) else finalL
                    val limitedR = if (limiter) softLimit(finalR) else finalR
                    out.putShort((limitedL * 32767f).roundToInt().coerceIn(-32768, 32767).toShort())
                    out.putShort((limitedR * 32767f).roundToInt().coerceIn(-32768, 32767).toShort())
                }
            }
            else -> out.put(inputBuffer)
        }
        if (energySamples > 0) {
            val instant = (energyAccum / energySamples * 2.2f).coerceIn(0f, 1f)
            val rate = if (instant > smoothedEnergy) 0.35f else 0.14f
            smoothedEnergy += rate * (instant - smoothedEnergy)
            AudioDspSettings.audioEnergy = smoothedEnergy
            val blockRms = kotlin.math.sqrt((rmsAccum / energySamples).toDouble()).toFloat()
            if (blockRms > 0.015f) {
                slowRms += 0.03f * (blockRms - slowRms)
            }
        }
        out.flip()
    }
}
