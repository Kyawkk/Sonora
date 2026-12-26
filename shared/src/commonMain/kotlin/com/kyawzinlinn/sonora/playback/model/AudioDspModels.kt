package com.kyawzinlinn.sonora.playback.model

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.concurrent.Volatile

data class AudioSignalInfo(
    val codec: String? = null,
    val bitrateKbps: Int? = null,
    val sampleRateHz: Int? = null,
    val channelCount: Int? = null,
    val outputFormat: String = "32-bit Float PCM",
)

data class KaraokeState(
    val enabled: Boolean = false,
    val vocalCut: Float = 0.95f,
    val bassCutoffHz: Int = 180,
    val instrumentalBoost: Float = 1.15f,
    val vocalAirTrim: Float = 0.25f,
)

object AudioSignalHolder {
    private val _signalInfo = MutableStateFlow<AudioSignalInfo?>(null)
    val signalInfo: StateFlow<AudioSignalInfo?> = _signalInfo.asStateFlow()

    fun update(info: AudioSignalInfo?) {
        _signalInfo.value = info
    }
}

/**
 * Lock-free DSP parameter holder read directly by the audio render pipeline on each PCM buffer.
 */
object AudioDspSettings {
    @Volatile var channelBalance: Float = 0f
    @Volatile var monoAudio: Boolean = false
    @Volatile var normalizeVolume: Boolean = false
    @Volatile var equalizerEnabled: Boolean = false
    @Volatile var preampDb: Float = 0f
    @Volatile var crossfeedAmount: Float = 0f
    @Volatile var peakLimiterEnabled: Boolean = true
    @Volatile var audioEnergy: Float = 0f
    @Volatile var karaokeMode: Boolean = false
    @Volatile var karaokeVocalCut: Float = 0.95f
        private set
    @Volatile var karaokeBassCutoffHz: Int = 180
        private set
    @Volatile var karaokeInstrumentalBoost: Float = 1.15f
        private set
    @Volatile var karaokeAirTrim: Float = 0.25f
        private set

    private val _karaokeState = MutableStateFlow(KaraokeState())
    val karaokeState: StateFlow<KaraokeState> = _karaokeState.asStateFlow()

    fun setKaraokeEnabled(enabled: Boolean) {
        karaokeMode = enabled
        _karaokeState.value = _karaokeState.value.copy(enabled = enabled)
    }

    fun setKaraokeVocalCut(cut: Float) {
        val clamped = cut.coerceIn(0f, 1f)
        karaokeVocalCut = clamped
        _karaokeState.value = _karaokeState.value.copy(vocalCut = clamped)
    }

    fun setKaraokeBassCutoffHz(hz: Int) {
        val clamped = hz.coerceIn(100, 340)
        karaokeBassCutoffHz = clamped
        _karaokeState.value = _karaokeState.value.copy(bassCutoffHz = clamped)
    }

    fun setKaraokeInstrumentalBoost(boost: Float) {
        val clamped = boost.coerceIn(1f, 3f)
        karaokeInstrumentalBoost = clamped
        _karaokeState.value = _karaokeState.value.copy(instrumentalBoost = clamped)
    }

    fun setKaraokeAirTrim(trim: Float) {
        val clamped = trim.coerceIn(0f, 1f)
        karaokeAirTrim = clamped
        _karaokeState.value = _karaokeState.value.copy(vocalAirTrim = clamped)
    }

    fun applyKaraokePreset(vocalCut: Float, bassCutoffHz: Int, instrumentalBoost: Float, vocalAirTrim: Float) {
        val cut = vocalCut.coerceIn(0f, 1f)
        val hz = bassCutoffHz.coerceIn(100, 340)
        val boost = instrumentalBoost.coerceIn(1f, 3f)
        val trim = vocalAirTrim.coerceIn(0f, 1f)
        karaokeMode = true
        karaokeVocalCut = cut
        karaokeBassCutoffHz = hz
        karaokeInstrumentalBoost = boost
        karaokeAirTrim = trim
        _karaokeState.value = KaraokeState(
            enabled = true,
            vocalCut = cut,
            bassCutoffHz = hz,
            instrumentalBoost = boost,
            vocalAirTrim = trim,
        )
    }
}
