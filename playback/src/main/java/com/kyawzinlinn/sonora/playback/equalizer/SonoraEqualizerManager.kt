package com.kyawzinlinn.sonora.playback.equalizer

import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer
import com.kyawzinlinn.sonora.playback.AudioSessionHolder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.roundToInt

enum class EqualizerPreset(val id: String, val label: String) {
    BALANCED("balanced", "Balanced"),
    BASS_BOOST("bassBoost", "Bass Boost"),
    TREBLE_BOOST("trebleBoost", "Treble Boost"),
    VOCAL("vocal", "Vocal"),
    ROCK("rock", "Rock"),
    POP("pop", "Pop"),
    ELECTRONIC("electronic", "Electronic"),
}

data class EqualizerBandUi(
    val index: Int,
    val centerFreqHz: Int,
    val levelNormalized: Float, // -1.0 .. 1.0
)

data class EqualizerState(
    val isSupported: Boolean = true,
    val isEnabled: Boolean = false,
    val bands: List<EqualizerBandUi> = emptyList(),
    val activePreset: EqualizerPreset? = EqualizerPreset.BALANCED,
)

@Singleton
class SonoraEqualizerManager @Inject constructor(
    private val audioSessionHolder: AudioSessionHolder,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var equalizer: Equalizer? = null
    private var loudnessEnhancer: LoudnessEnhancer? = null
    private var minLevelMb: Short = -1500
    private var maxLevelMb: Short = 1500

    private val _state = MutableStateFlow(EqualizerState())
    val state: StateFlow<EqualizerState> = _state.asStateFlow()

    private var desiredEnabled = false
    private var desiredBandGains = emptyList<Float>()
    private var desiredNormalizeVolume = false

    init {
        scope.launch {
            audioSessionHolder.audioSessionId.collect { sessionId ->
                if (sessionId > 0) {
                    attachToSession(sessionId)
                }
            }
        }
    }

    private fun attachToSession(sessionId: Int) {
        releaseEqualizer()
        try {
            val eq = Equalizer(0, sessionId)
            val range = eq.bandLevelRange
            minLevelMb = range[0]
            maxLevelMb = range[1]
            val bandCount = eq.numberOfBands.toInt()
            if (desiredBandGains.size != bandCount) {
                desiredBandGains = List(bandCount) { 0f }
            }
            eq.enabled = desiredEnabled
            desiredBandGains.forEachIndexed { idx, norm ->
                eq.setBandLevel(idx.toShort(), normalizedToMillibels(norm))
            }
            equalizer = eq

            val bands = List(bandCount) { idx ->
                val centerHz = eq.getCenterFreq(idx.toShort()) / 1000
                EqualizerBandUi(
                    index = idx,
                    centerFreqHz = centerHz,
                    levelNormalized = desiredBandGains.getOrElse(idx) { 0f },
                )
            }
            _state.update {
                it.copy(
                    isSupported = true,
                    isEnabled = desiredEnabled,
                    bands = bands,
                )
            }
        } catch (_: Throwable) {
            equalizer = null
            _state.update { it.copy(isSupported = false, isEnabled = false) }
        }
        runCatching {
            val enhancer = LoudnessEnhancer(sessionId)
            enhancer.setTargetGain(400)
            enhancer.enabled = desiredNormalizeVolume
            loudnessEnhancer = enhancer
        }.onFailure {
            loudnessEnhancer = null
        }
    }

    fun setNormalizeVolume(enabled: Boolean) {
        desiredNormalizeVolume = enabled
        runCatching { loudnessEnhancer?.enabled = enabled }
    }

    fun setEnabled(enabled: Boolean) {
        desiredEnabled = enabled
        runCatching { equalizer?.enabled = enabled }
        _state.update { it.copy(isEnabled = enabled) }
    }

    fun setBandLevel(bandIndex: Int, normalized: Float) {
        val clamped = normalized.coerceIn(-1f, 1f)
        val updated = desiredBandGains.toMutableList()
        if (bandIndex in updated.indices) {
            updated[bandIndex] = clamped
            desiredBandGains = updated
            runCatching { equalizer?.setBandLevel(bandIndex.toShort(), normalizedToMillibels(clamped)) }
            _state.update { current ->
                current.copy(
                    activePreset = null,
                    bands = current.bands.map {
                        if (it.index == bandIndex) it.copy(levelNormalized = clamped) else it
                    },
                )
            }
        }
    }

    fun applyPreset(preset: EqualizerPreset) {
        val bandCount = desiredBandGains.size.takeIf { it > 0 } ?: 5
        val gains = presetGains(preset, bandCount)
        desiredBandGains = gains
        desiredEnabled = true
        runCatching {
            equalizer?.let { eq ->
                eq.enabled = true
                gains.forEachIndexed { idx, norm ->
                    eq.setBandLevel(idx.toShort(), normalizedToMillibels(norm))
                }
            }
        }
        _state.update { current ->
            current.copy(
                isEnabled = true,
                activePreset = preset,
                bands = current.bands.mapIndexed { idx, band ->
                    band.copy(levelNormalized = gains.getOrElse(idx) { 0f })
                },
            )
        }
    }

    fun release() {
        releaseEqualizer()
    }

    private fun releaseEqualizer() {
        runCatching { equalizer?.release() }
        equalizer = null
        runCatching { loudnessEnhancer?.release() }
        loudnessEnhancer = null
    }

    private fun normalizedToMillibels(norm: Float): Short {
        val mid = (maxLevelMb + minLevelMb) / 2f
        val halfSpan = (maxLevelMb - minLevelMb) / 2f
        return (mid + norm * halfSpan).roundToInt()
            .coerceIn(minLevelMb.toInt(), maxLevelMb.toInt())
            .toShort()
    }

    internal fun presetGains(preset: EqualizerPreset, bandCount: Int): List<Float> {
        val template = when (preset) {
            EqualizerPreset.BALANCED -> listOf(0f, 0f, 0f, 0f, 0f)
            EqualizerPreset.BASS_BOOST -> listOf(0.75f, 0.5f, 0.1f, -0.1f, -0.1f)
            EqualizerPreset.TREBLE_BOOST -> listOf(-0.1f, 0f, 0.2f, 0.55f, 0.75f)
            EqualizerPreset.VOCAL -> listOf(-0.2f, 0.1f, 0.6f, 0.5f, 0.1f)
            EqualizerPreset.ROCK -> listOf(0.55f, 0.25f, -0.15f, 0.3f, 0.55f)
            EqualizerPreset.POP -> listOf(-0.15f, 0.25f, 0.5f, 0.25f, -0.15f)
            EqualizerPreset.ELECTRONIC -> listOf(0.65f, 0.35f, -0.1f, 0.35f, 0.6f)
        }
        return List(bandCount) { idx ->
            val mapped = (idx.toFloat() / (bandCount - 1).coerceAtLeast(1)) * (template.lastIndex)
            template[mapped.roundToInt().coerceIn(0, template.lastIndex)]
        }
    }
}
