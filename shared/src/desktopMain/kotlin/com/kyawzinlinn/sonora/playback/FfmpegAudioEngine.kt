package com.kyawzinlinn.sonora.playback

import com.kyawzinlinn.sonora.common.logWarn
import com.kyawzinlinn.sonora.playback.model.AudioDspSettings
import com.kyawzinlinn.sonora.playback.model.AudioOutputDeviceUi
import com.kyawzinlinn.sonora.playback.model.AudioOutputHolder
import com.kyawzinlinn.sonora.playback.model.AudioOutputKind
import com.kyawzinlinn.sonora.playback.model.AudioSignalHolder
import com.kyawzinlinn.sonora.playback.model.AudioSignalInfo
import org.bytedeco.ffmpeg.global.avutil
import org.bytedeco.javacv.FFmpegFrameGrabber
import java.nio.ShortBuffer
import javax.sound.sampled.AudioFormat
import javax.sound.sampled.AudioSystem
import javax.sound.sampled.DataLine
import javax.sound.sampled.FloatControl
import javax.sound.sampled.Mixer
import javax.sound.sampled.SourceDataLine
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.log10
import kotlin.math.sin

/**
 * Desktop audio with nothing to install: FFmpeg (bundled through JavaCV) decodes the stream and
 * Java Sound plays it. Handles the m4a and webm/opus streams YouTube serves, with the request
 * headers they need.
 */
class FfmpegAudioEngine : AudioEngine {
    override var listener: AudioEngine.Listener? = null

    private val lock = Any()
    @Volatile private var generation = 0
    @Volatile private var paused = false
    @Volatile private var seekRequestMs = -1L
    @Volatile private var line: SourceDataLine? = null
    @Volatile private var baseMs = 0L
    @Volatile private var baseFrames = 0L
    @Volatile private var length = 0L
    @Volatile private var sampleRate = 44_100
    @Volatile private var volume = 1f
    @Volatile private var selectedMixerIndex: Int? = null

    init {
        AudioOutputHolder.onRefreshDevices = { refreshOutputDevices() }
        AudioOutputHolder.onSelectDevice = { id ->
            selectedMixerIndex = id
            AudioOutputHolder.updateSelectedDevice(id)
        }
        refreshOutputDevices()
    }

    private fun refreshOutputDevices() {
        runCatching {
            val lineInfo = DataLine.Info(SourceDataLine::class.java, AudioFormat(44_100f, 16, 2, true, false))
            val mixers = AudioSystem.getMixerInfo()
            val devices = mixers.mapIndexedNotNull { idx, info ->
                val mixer = runCatching { AudioSystem.getMixer(info) }.getOrNull()
                if (mixer != null && mixer.isLineSupported(lineInfo)) {
                    val lower = info.name.lowercase()
                    val kind = when {
                        lower.contains("usb") || lower.contains("dac") -> AudioOutputKind.USB_DAC
                        lower.contains("bluetooth") || lower.contains("airpods") -> AudioOutputKind.BLUETOOTH
                        lower.contains("hdmi") || lower.contains("display") -> AudioOutputKind.HDMI
                        lower.contains("headphone") -> AudioOutputKind.WIRED
                        lower.contains("speaker") || lower.contains("built-in") -> AudioOutputKind.SPEAKER
                        else -> AudioOutputKind.OTHER
                    }
                    val typeLabel = when (kind) {
                        AudioOutputKind.USB_DAC -> "USB DAC"
                        AudioOutputKind.BLUETOOTH -> "Bluetooth"
                        AudioOutputKind.HDMI -> "HDMI / Display"
                        AudioOutputKind.WIRED -> "Wired"
                        AudioOutputKind.SPEAKER -> "System Speaker"
                        AudioOutputKind.OTHER -> "Audio Output"
                    }
                    AudioOutputDeviceUi(
                        id = idx,
                        name = info.name,
                        typeLabel = typeLabel,
                        kind = kind,
                        sampleRatesHz = listOf(44_100, 48_000, 96_000),
                    )
                } else {
                    null
                }
            }
            AudioOutputHolder.updateDevices(devices)
        }
    }

    override fun load(uri: String, headers: Map<String, String>, autoPlay: Boolean, startPositionMs: Long) {
        val gen = synchronized(lock) {
            generation += 1
            generation
        }
        paused = !autoPlay
        seekRequestMs = -1L
        length = 0L
        baseMs = startPositionMs
        baseFrames = 0L
        Thread({ decode(gen, uri, headers, startPositionMs) }, "sonora-ffmpeg-$gen").apply {
            isDaemon = true
            start()
        }
    }

    private fun isCurrent(gen: Int) = gen == generation

    private fun decode(gen: Int, uri: String, headers: Map<String, String>, startPositionMs: Long) {
        var grabber: FFmpegFrameGrabber? = null
        var out: SourceDataLine? = null
        try {
            listener?.onBuffering(true)
            // FFmpeg doesn't decode %20 and friends in file:// URLs, so hand it a plain path.
            val source = if (uri.startsWith("file:")) {
                runCatching { java.io.File(java.net.URI(uri)).path }.getOrDefault(uri)
            } else {
                uri
            }
            val g = FFmpegFrameGrabber(source)
            grabber = g
            headers["User-Agent"]?.let { g.setOption("user_agent", it) }
            val extra = headers.filterKeys { it != "User-Agent" }
            if (extra.isNotEmpty()) {
                g.setOption("headers", extra.entries.joinToString("") { "${it.key}: ${it.value}\r\n" })
            }
            g.setOption("icy", "0")
            g.setOption("reconnect", "1")
            g.setOption("reconnect_streamed", "1")
            g.setOption("reconnect_delay_max", "5")
            g.audioChannels = 2
            g.sampleRate = 44_100
            g.sampleFormat = avutil.AV_SAMPLE_FMT_S16
            g.start()
            if (!isCurrent(gen)) return
            sampleRate = g.sampleRate.takeIf { it > 0 } ?: 44_100
            length = (g.lengthInTime / 1_000L).coerceAtLeast(0L)
            if (startPositionMs > 0L) g.setAudioTimestamp(startPositionMs * 1_000L)

            AudioSignalHolder.update(
                AudioSignalInfo(
                    codec = g.audioCodecName?.takeIf { it.isNotBlank() }?.uppercase() ?: "PCM Stream",
                    sampleRateHz = sampleRate,
                    channelCount = 2,
                    outputFormat = "Float32 DSP · 16-bit PCM",
                ),
            )

            val format = AudioFormat(sampleRate.toFloat(), 16, 2, true, false)
            val chosenMixerInfo = selectedMixerIndex?.let { idx -> AudioSystem.getMixerInfo().getOrNull(idx) }
            val sdl = if (chosenMixerInfo != null) {
                runCatching {
                    AudioSystem.getMixer(chosenMixerInfo).getLine(DataLine.Info(SourceDataLine::class.java, format)) as SourceDataLine
                }.getOrElse { AudioSystem.getSourceDataLine(format) }
            } else {
                AudioSystem.getSourceDataLine(format)
            }
            sdl.open(format, sampleRate * 4) // about one second buffered
            out = sdl
            line = sdl
            val hasHardwareGain = applyLineGain(sdl, volume)
            val eq = BiquadEqualizer(sampleRate = sampleRate)
            val xfCoeff = (1.0 - kotlin.math.exp(-2.0 * kotlin.math.PI * 700.0 / sampleRate)).toFloat().coerceIn(0.02f, 0.35f)
            var xfLpL = 0f
            var xfLpR = 0f
            var curCrossfeed = 0f
            var curLeftGain = 1f
            var curRightGain = 1f
            var slowRms = 0.20f
            var curNormGain = 1f
            var smoothedEnergy = 0f
            var frameCounter = 0
            // Karaoke 2nd-order Butterworth bass low-pass + vocal band-split state
            var configuredCutoffHz = AudioDspSettings.karaokeBassCutoffHz.coerceIn(100, 340)
            var b0 = 0f
            var b1 = 0f
            var b2 = 0f
            var a1 = 0f
            var a2 = 0f
            fun updateBassLp(hz: Int) {
                val w0 = 2.0 * PI * hz.toDouble() / sampleRate
                val cosW0 = cos(w0)
                val alpha = sin(w0) / (2.0 * 0.7071)
                val a0 = 1.0 + alpha
                b0 = (((1.0 - cosW0) / 2.0) / a0).toFloat()
                b1 = ((1.0 - cosW0) / a0).toFloat()
                b2 = (((1.0 - cosW0) / 2.0) / a0).toFloat()
                a1 = ((-2.0 * cosW0) / a0).toFloat()
                a2 = ((1.0 - alpha) / a0).toFloat()
            }
            updateBassLp(configuredCutoffHz)
            var kx1 = 0f
            var kx2 = 0f
            var ky1 = 0f
            var ky2 = 0f
            var lpVocalTop = 0f
            var lpSide1 = 0f
            var lpSide2 = 0f
            var curKaraokeMix = 0f
            var curKeepMid = 0.05f
            var curInstBoost = 1.15f
            var curInstMidBoost = 1.05f
            var curAirTrim = 0.25f
            baseFrames = sdl.longFramePosition
            if (!paused) sdl.start()
            listener?.onBuffering(false)
            listener?.onReady(length)

            var pcmBytes = ByteArray(8192)
            while (isCurrent(gen)) {
                val seek = seekRequestMs
                if (seek >= 0L) {
                    seekRequestMs = -1L
                    g.setAudioTimestamp(seek * 1_000L)
                    sdl.flush()
                    baseMs = seek
                    baseFrames = sdl.longFramePosition
                }
                if (paused) {
                    if (sdl.isRunning) sdl.stop()
                    Thread.sleep(40)
                    continue
                }
                if (!sdl.isRunning) sdl.start()
                val frame = g.grabSamples()
                if (frame == null) {
                    sdl.drain()
                    if (isCurrent(gen)) listener?.onEnded()
                    return
                }
                val samples = frame.samples?.firstOrNull() as? ShortBuffer ?: continue
                samples.rewind()
                val count = samples.remaining()
                val byteLen = count * 2
                if (pcmBytes.size < byteLen) pcmBytes = ByteArray(byteLen)
                val bytes = pcmBytes
                val vol = if (hasHardwareGain) 1f else volume
                val preset = DesktopEqController.preset
                eq.updatePreset(preset)
                val applyEq = preset != DesktopEqPreset.FLAT
                val bal = AudioDspSettings.channelBalance.coerceIn(-1f, 1f)
                val mono = AudioDspSettings.monoAudio
                val normalize = AudioDspSettings.normalizeVolume
                val karaoke = AudioDspSettings.karaokeMode
                val targetKeepMid = 1f - AudioDspSettings.karaokeVocalCut.coerceIn(0f, 1f)
                val targetInstBoost = AudioDspSettings.karaokeInstrumentalBoost.coerceIn(1f, 3f)
                val targetInstMidBoost = 1f + (targetInstBoost - 1f) * 0.35f
                val targetAirTrim = AudioDspSettings.karaokeAirTrim.coerceIn(0f, 1f)
                val targetCutoff = AudioDspSettings.karaokeBassCutoffHz.coerceIn(100, 340)
                if (karaoke && targetCutoff != configuredCutoffHz) {
                    configuredCutoffHz = targetCutoff
                    updateBassLp(targetCutoff)
                }
                val targetKaraokeMix = if (karaoke && !mono) 1f else 0f
                val targetCrossfeed = if (mono) 0f else AudioDspSettings.crossfeedAmount.coerceIn(0f, 0.5f)
                val limiter = AudioDspSettings.peakLimiterEnabled
                val targetLeftGain = if (bal > 0f) 1f - bal else 1f
                val targetRightGain = if (bal < 0f) 1f + bal else 1f
                val targetNormGain = if (normalize) {
                    (0.20f / slowRms.coerceAtLeast(0.05f)).coerceIn(0.60f, 1.55f)
                } else {
                    1f
                }
                var energyAccum = 0f
                var rmsAccum = 0f
                var energySamples = 0
                val pairs = count / 2
                for (p in 0 until pairs) {
                    val rawL = samples.get().toFloat() / 32_768f
                    val rawR = samples.get().toFloat() / 32_768f
                    var outL = if (applyEq) eq.process(rawL, 0) else rawL
                    var outR = if (applyEq) eq.process(rawR, 1) else rawR

                    if ((frameCounter++ and 31) == 0) {
                        val amp = (kotlin.math.abs(outL) + kotlin.math.abs(outR)) * 0.5f
                        energyAccum += amp
                        rmsAccum += amp * amp
                        energySamples++
                    }

                    curCrossfeed += 0.0025f * (targetCrossfeed - curCrossfeed)
                    curLeftGain += 0.0025f * (targetLeftGain - curLeftGain)
                    curRightGain += 0.0025f * (targetRightGain - curRightGain)
                    curNormGain += 0.00025f * (targetNormGain - curNormGain)
                    curKaraokeMix += 0.0025f * (targetKaraokeMix - curKaraokeMix)
                    curKeepMid += 0.0025f * (targetKeepMid - curKeepMid)
                    curInstBoost += 0.0025f * (targetInstBoost - curInstBoost)
                    curInstMidBoost += 0.0025f * (targetInstMidBoost - curInstMidBoost)
                    curAirTrim += 0.0025f * (targetAirTrim - curAirTrim)

                    if (curKaraokeMix > 0.001f && !mono) {
                        val mid = (outL + outR) * 0.5f
                        val rawSide = (outL - outR) * 0.5f * curInstBoost
                        lpSide1 += 0.28f * (rawSide - lpSide1)
                        lpSide2 += 0.28f * (lpSide1 - lpSide2)
                        val side = rawSide + (lpSide2 - rawSide) * (curAirTrim * 0.90f)
                        val bassMid = b0 * mid + b1 * kx1 + b2 * kx2 - a1 * ky1 - a2 * ky2
                        kx2 = kx1; kx1 = mid; ky2 = ky1; ky1 = bassMid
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

                    var finalL = outL * curLeftGain * curNormGain * vol
                    var finalR = outR * curRightGain * curNormGain * vol
                    if (limiter) {
                        val axL = kotlin.math.abs(finalL)
                        if (axL > 0.92f) {
                            val ex = axL - 0.92f
                            val lim = 0.92f + 0.078f * (ex / (0.078f + ex))
                            finalL = if (finalL < 0f) -lim else lim
                        }
                        val axR = kotlin.math.abs(finalR)
                        if (axR > 0.92f) {
                            val ex = axR - 0.92f
                            val lim = 0.92f + 0.078f * (ex / (0.078f + ex))
                            finalR = if (finalR < 0f) -lim else lim
                        }
                    }

                    val sL = (finalL * 32_767f).toInt().coerceIn(-32_768, 32_767)
                    val sR = (finalR * 32_767f).toInt().coerceIn(-32_768, 32_767)
                    val idx = p * 4
                    bytes[idx] = sL.toByte()
                    bytes[idx + 1] = (sL shr 8).toByte()
                    bytes[idx + 2] = sR.toByte()
                    bytes[idx + 3] = (sR shr 8).toByte()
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
                sdl.write(bytes, 0, pairs * 4)
            }
        } catch (e: Throwable) {
            if (isCurrent(gen)) {
                logWarn("Sonora.Playback", "FFmpeg playback failed", e)
                listener?.onError("This track could not be played.")
            }
        } finally {
            runCatching { out?.stop(); out?.close() }
            if (line === out) line = null
            runCatching { grabber?.stop(); grabber?.release() }
        }
    }

    override fun play() {
        paused = false
    }

    override fun pause() {
        paused = true
        runCatching { line?.stop() }
    }

    override fun stop() {
        synchronized(lock) { generation += 1 }
        paused = true
    }

    override fun seekTo(positionMs: Long) {
        seekRequestMs = positionMs.coerceAtLeast(0L)
        baseMs = seekRequestMs
    }

    // Speed changes need a resampler; playback stays at normal speed for now.
    override fun setSpeed(speed: Float) = Unit

    private fun applyLineGain(sdl: SourceDataLine?, vol: Float): Boolean {
        val target = sdl ?: return false
        return runCatching {
            if (target.isControlSupported(FloatControl.Type.MASTER_GAIN)) {
                val ctrl = target.getControl(FloatControl.Type.MASTER_GAIN) as FloatControl
                val db = if (vol <= 0.0001f) {
                    ctrl.minimum
                } else {
                    (20f * log10(vol.toDouble()).toFloat()).coerceIn(ctrl.minimum, ctrl.maximum)
                }
                ctrl.value = db
                true
            } else {
                false
            }
        }.getOrDefault(false)
    }

    override fun setVolume(volume: Float) {
        val clamped = volume.coerceIn(0f, 1f)
        this.volume = clamped
        applyLineGain(line, clamped)
    }

    override val positionMs: Long
        get() {
            val l = line ?: return baseMs
            val frames = (l.longFramePosition - baseFrames).coerceAtLeast(0L)
            return baseMs + frames * 1_000L / sampleRate
        }
    override val bufferedPositionMs: Long get() = positionMs
    override val durationMs: Long get() = length

    override fun release() {
        stop()
    }
}
