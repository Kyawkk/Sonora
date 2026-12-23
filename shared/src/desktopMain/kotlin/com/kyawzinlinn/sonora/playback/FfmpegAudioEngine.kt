package com.kyawzinlinn.sonora.playback

import com.kyawzinlinn.sonora.common.logWarn
import org.bytedeco.ffmpeg.global.avutil
import org.bytedeco.javacv.FFmpegFrameGrabber
import java.nio.ShortBuffer
import javax.sound.sampled.AudioFormat
import javax.sound.sampled.AudioSystem
import javax.sound.sampled.SourceDataLine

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

            val format = AudioFormat(sampleRate.toFloat(), 16, 2, true, false)
            val sdl = AudioSystem.getSourceDataLine(format)
            sdl.open(format, sampleRate * 4) // about one second buffered
            out = sdl
            line = sdl
            val eq = BiquadEqualizer(sampleRate = sampleRate)
            baseFrames = sdl.longFramePosition
            if (!paused) sdl.start()
            listener?.onBuffering(false)
            listener?.onReady(length)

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
                val bytes = ByteArray(count * 2)
                val vol = volume
                val preset = DesktopEqController.preset
                eq.updatePreset(preset)
                val applyEq = preset != DesktopEqPreset.FLAT
                for (i in 0 until count) {
                    val raw = samples.get().toInt()
                    val filtered = if (applyEq) {
                        (eq.process(raw / 32_768f, i % 2) * 32_768f).toInt()
                    } else {
                        raw
                    }
                    val v = (if (vol >= 0.999f) filtered else (filtered * vol).toInt()).coerceIn(-32_768, 32_767)
                    bytes[2 * i] = v.toByte()
                    bytes[2 * i + 1] = (v shr 8).toByte()
                }
                sdl.write(bytes, 0, bytes.size)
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

    override fun setVolume(volume: Float) {
        this.volume = volume.coerceIn(0f, 1f)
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
