package com.kyawzinlinn.sonora.playback.equalizer

import android.content.Context
import android.media.AudioManager
import android.media.Spatializer
import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer
import android.media.audiofx.Virtualizer
import android.os.Build
import com.kyawzinlinn.sonora.playback.AudioSessionHolder
import com.kyawzinlinn.sonora.playback.model.AudioDspSettings
import dagger.hilt.android.qualifiers.ApplicationContext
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
    FLAT("flat", "Flat Reference"),
    HARMAN("harman", "Harman Target"),
    IEM_CLARITY("iemClarity", "IEM Clarity"),
    BASS_BOOST("bassBoost", "Bass Boost"),
    TREBLE_BOOST("trebleBoost", "Treble Boost"),
    VOCAL("vocal", "Vocal"),
    ROCK("rock", "Rock"),
    POP("pop", "Pop"),
    ELECTRONIC("electronic", "Electronic"),
    JAZZ("jazz", "Jazz"),
    CLASSICAL("classical", "Classical"),
    HIP_HOP("hipHop", "Hip-Hop"),
    ACOUSTIC("acoustic", "Acoustic"),
    LOUDNESS("loudness", "Loudness"),
    NIGHT("night", "Night"),
    SPATIAL("spatial", "Spatial Surround"),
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
    val minLevelDb: Float = -15f,
    val maxLevelDb: Float = 15f,
    val isBassBoostSupported: Boolean = false,
    val bassBoostStrength: Float = 0f, // 0.0 .. 1.0
    val isVirtualizerSupported: Boolean = false,
    val virtualizerStrength: Float = 0f, // 0.0 .. 1.0
    val loudnessGainDb: Float = 0f, // 0.0 .. 10.0 dB
    val isSpatialModeEnabled: Boolean = false,
    val isSystemSpatializerAvailable: Boolean = false,
    val isSystemSpatializerEnabled: Boolean = false,
    val audioSessionId: Int = 0,
)

@Singleton
class SonoraEqualizerManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val audioSessionHolder: AudioSessionHolder,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var virtualizer: Virtualizer? = null
    private var loudnessEnhancer: LoudnessEnhancer? = null
    private var minLevelMb: Short = -1500
    private var maxLevelMb: Short = 1500

    private val _state = MutableStateFlow(EqualizerState())
    val state: StateFlow<EqualizerState> = _state.asStateFlow()

    private val prefs by lazy {
        context.getSharedPreferences("sonora_equalizer", Context.MODE_PRIVATE)
    }

    private var desiredEnabled = false
    private var desiredActivePreset: EqualizerPreset? = EqualizerPreset.BALANCED
    private var desiredBandGains = emptyList<Float>()
    private var desiredBassBoost = 0f
    private var desiredVirtualizer = 0f
    private var desiredLoudnessGainDb = 0f
    private var desiredNormalizeVolume = false
    private var desiredSpatialMode = false

    init {
        loadPrefs()
        refreshSystemSpatializerState()
        scope.launch {
            audioSessionHolder.audioSessionId.collect { sessionId ->
                if (sessionId > 0) {
                    attachToSession(sessionId)
                }
            }
        }
    }

    private fun loadPrefs() {
        runCatching {
            desiredEnabled = prefs.getBoolean("enabled", false)
            desiredSpatialMode = prefs.getBoolean("spatial_mode", false)
            desiredBassBoost = prefs.getFloat("bass_boost", 0f).coerceIn(0f, 1f)
            desiredVirtualizer = prefs.getFloat("virtualizer", 0f).coerceIn(0f, 1f)
            desiredLoudnessGainDb = prefs.getFloat("loudness_db", 0f).coerceIn(0f, 10f)
            val presetId = prefs.getString("preset_id", EqualizerPreset.BALANCED.id)
            desiredActivePreset = presetId?.let { id -> EqualizerPreset.entries.firstOrNull { it.id == id } }
            val rawGains = prefs.getString("band_gains", null)
            if (!rawGains.isNullOrBlank()) {
                desiredBandGains = rawGains.split(',').mapNotNull { it.toFloatOrNull()?.coerceIn(-1f, 1f) }
            }
            _state.update {
                it.copy(
                    isEnabled = desiredEnabled,
                    activePreset = desiredActivePreset,
                    bassBoostStrength = desiredBassBoost,
                    virtualizerStrength = desiredVirtualizer,
                    loudnessGainDb = desiredLoudnessGainDb,
                    isSpatialModeEnabled = desiredSpatialMode,
                )
            }
            AudioDspSettings.equalizerEnabled = desiredEnabled
            AudioDspSettings.preampDb = desiredLoudnessGainDb
        }
    }

    private fun savePrefs() {
        runCatching {
            prefs.edit()
                .putBoolean("enabled", desiredEnabled)
                .putBoolean("spatial_mode", desiredSpatialMode)
                .putFloat("bass_boost", desiredBassBoost)
                .putFloat("virtualizer", desiredVirtualizer)
                .putFloat("loudness_db", desiredLoudnessGainDb)
                .putString("preset_id", desiredActivePreset?.id)
                .putString("band_gains", desiredBandGains.joinToString(","))
                .apply()
        }
    }

    fun refreshSystemSpatializerState() {
        val (available, enabled) = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            runCatching {
                val am = context.getSystemService(AudioManager::class.java)
                val sp = am?.spatializer
                val avail = sp != null && sp.immersiveAudioLevel != Spatializer.SPATIALIZER_IMMERSIVE_LEVEL_NONE && sp.isAvailable
                val on = sp != null && sp.isEnabled
                avail to on
            }.getOrElse { false to false }
        } else {
            false to false
        }
        _state.update {
            it.copy(
                isSystemSpatializerAvailable = available,
                isSystemSpatializerEnabled = enabled,
            )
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
                    minLevelDb = minLevelMb / 100f,
                    maxLevelDb = maxLevelMb / 100f,
                )
            }
        } catch (_: Throwable) {
            equalizer = null
            _state.update { it.copy(isSupported = false, isEnabled = false) }
        }

        val bassOk = runCatching {
            val bb = BassBoost(0, sessionId)
            bb.enabled = desiredEnabled && desiredBassBoost > 0.01f
            if (bb.strengthSupported) {
                bb.setStrength((desiredBassBoost * 1000f).roundToInt().coerceIn(0, 1000).toShort())
            }
            bassBoost = bb
            bb.strengthSupported
        }.getOrElse {
            bassBoost = null
            false
        }

        val virtOk = runCatching {
            val virt = Virtualizer(0, sessionId)
            virt.enabled = desiredEnabled && desiredVirtualizer > 0.01f
            if (virt.strengthSupported) {
                virt.setStrength((desiredVirtualizer * 1000f).roundToInt().coerceIn(0, 1000).toShort())
            }
            virtualizer = virt
            virt.strengthSupported
        }.getOrElse {
            virtualizer = null
            false
        }

        runCatching {
            val enhancer = LoudnessEnhancer(sessionId)
            applyLoudnessToEngine(enhancer)
            loudnessEnhancer = enhancer
        }.onFailure {
            loudnessEnhancer = null
        }

        _state.update {
            it.copy(
                isBassBoostSupported = bassOk,
                bassBoostStrength = desiredBassBoost,
                isVirtualizerSupported = virtOk,
                virtualizerStrength = desiredVirtualizer,
                loudnessGainDb = desiredLoudnessGainDb,
                isSpatialModeEnabled = desiredSpatialMode,
                audioSessionId = sessionId,
            )
        }
        refreshSystemSpatializerState()
    }

    fun setNormalizeVolume(enabled: Boolean) {
        desiredNormalizeVolume = enabled
        loudnessEnhancer?.let { applyLoudnessToEngine(it) }
    }

    fun setEnabled(enabled: Boolean) {
        desiredEnabled = enabled
        AudioDspSettings.equalizerEnabled = enabled
        runCatching { equalizer?.enabled = enabled }
        runCatching { bassBoost?.enabled = enabled && desiredBassBoost > 0.01f }
        runCatching { virtualizer?.enabled = enabled && desiredVirtualizer > 0.01f }
        loudnessEnhancer?.let { applyLoudnessToEngine(it) }
        _state.update { it.copy(isEnabled = enabled) }
        savePrefs()
    }

    fun setBandLevel(bandIndex: Int, normalized: Float) {
        val clamped = normalized.coerceIn(-1f, 1f)
        val updated = desiredBandGains.toMutableList()
        if (bandIndex in updated.indices) {
            updated[bandIndex] = clamped
            desiredBandGains = updated
            desiredActivePreset = null
            runCatching { equalizer?.setBandLevel(bandIndex.toShort(), normalizedToMillibels(clamped)) }
            _state.update { current ->
                current.copy(
                    activePreset = null,
                    bands = current.bands.map {
                        if (it.index == bandIndex) it.copy(levelNormalized = clamped) else it
                    },
                )
            }
            savePrefs()
        }
    }

    fun setBassBoostStrength(strength: Float) {
        val clamped = strength.coerceIn(0f, 1f)
        desiredBassBoost = clamped
        runCatching {
            bassBoost?.let { bb ->
                bb.enabled = desiredEnabled && clamped > 0.01f
                if (bb.strengthSupported) {
                    bb.setStrength((clamped * 1000f).roundToInt().coerceIn(0, 1000).toShort())
                }
            }
        }
        _state.update { it.copy(bassBoostStrength = clamped) }
        savePrefs()
    }

    fun setVirtualizerStrength(strength: Float) {
        val clamped = strength.coerceIn(0f, 1f)
        desiredVirtualizer = clamped
        runCatching {
            virtualizer?.let { virt ->
                virt.enabled = desiredEnabled && clamped > 0.01f
                if (virt.strengthSupported) {
                    virt.setStrength((clamped * 1000f).roundToInt().coerceIn(0, 1000).toShort())
                }
            }
        }
        _state.update { it.copy(virtualizerStrength = clamped) }
        savePrefs()
    }

    fun setLoudnessGainDb(gainDb: Float) {
        val clamped = gainDb.coerceIn(0f, 10f)
        desiredLoudnessGainDb = clamped
        AudioDspSettings.preampDb = clamped
        loudnessEnhancer?.let { applyLoudnessToEngine(it) }
        _state.update { it.copy(loudnessGainDb = clamped) }
        savePrefs()
    }

    fun applyPreset(preset: EqualizerPreset) {
        val bandCount = desiredBandGains.size.takeIf { it > 0 } ?: 5
        val gains = presetGains(preset, bandCount)
        desiredBandGains = gains
        desiredEnabled = true
        desiredActivePreset = preset
        if (preset != EqualizerPreset.SPATIAL) {
            desiredSpatialMode = false
        }
        runCatching {
            equalizer?.let { eq ->
                eq.enabled = true
                gains.forEachIndexed { idx, norm ->
                    eq.setBandLevel(idx.toShort(), normalizedToMillibels(norm))
                }
            }
            bassBoost?.enabled = desiredBassBoost > 0.01f
            virtualizer?.enabled = desiredVirtualizer > 0.01f
        }
        loudnessEnhancer?.let { applyLoudnessToEngine(it) }
        _state.update { current ->
            current.copy(
                isEnabled = true,
                isSpatialModeEnabled = desiredSpatialMode,
                activePreset = preset,
                bands = current.bands.mapIndexed { idx, band ->
                    band.copy(levelNormalized = gains.getOrElse(idx) { 0f })
                },
            )
        }
        savePrefs()
    }

    fun setSpatialModeEnabled(enabled: Boolean) {
        desiredSpatialMode = enabled
        if (enabled) {
            desiredEnabled = true
            setVirtualizerStrength(desiredVirtualizer.coerceAtLeast(0.85f))
            setBassBoostStrength(desiredBassBoost.coerceAtLeast(0.35f))
            setLoudnessGainDb(desiredLoudnessGainDb.coerceAtLeast(2.0f))
            applyPreset(EqualizerPreset.SPATIAL)
            _state.update { it.copy(isSpatialModeEnabled = true) }
        } else {
            desiredBassBoost = 0f
            desiredVirtualizer = 0f
            desiredLoudnessGainDb = 0f
            runCatching {
                bassBoost?.let {
                    it.setStrength(0)
                    it.enabled = false
                }
                virtualizer?.let {
                    it.setStrength(0)
                    it.enabled = false
                }
            }
            loudnessEnhancer?.let { applyLoudnessToEngine(it) }
            applyPreset(EqualizerPreset.BALANCED)
            _state.update {
                it.copy(
                    isSpatialModeEnabled = false,
                    bassBoostStrength = 0f,
                    virtualizerStrength = 0f,
                    loudnessGainDb = 0f,
                )
            }
        }
        savePrefs()
    }

    fun reset() {
        desiredSpatialMode = false
        desiredBassBoost = 0f
        desiredVirtualizer = 0f
        desiredLoudnessGainDb = 0f
        runCatching {
            bassBoost?.let {
                it.setStrength(0)
                it.enabled = false
            }
            virtualizer?.let {
                it.setStrength(0)
                it.enabled = false
            }
        }
        loudnessEnhancer?.let { applyLoudnessToEngine(it) }
        applyPreset(EqualizerPreset.BALANCED)
        _state.update {
            it.copy(
                isSpatialModeEnabled = false,
                bassBoostStrength = 0f,
                virtualizerStrength = 0f,
                loudnessGainDb = 0f,
            )
        }
        savePrefs()
    }

    fun release() {
        releaseEqualizer()
    }

    private fun releaseEqualizer() {
        runCatching { equalizer?.release() }
        equalizer = null
        runCatching { bassBoost?.release() }
        bassBoost = null
        runCatching { virtualizer?.release() }
        virtualizer = null
        runCatching { loudnessEnhancer?.release() }
        loudnessEnhancer = null
    }

    private fun applyLoudnessToEngine(enhancer: LoudnessEnhancer) {
        runCatching {
            val eqBoostMb = if (desiredEnabled) (desiredLoudnessGainDb * 100f).roundToInt() else 0
            val normBoostMb = if (desiredNormalizeVolume) 400 else 0
            val totalMb = (eqBoostMb + normBoostMb).coerceIn(0, 1400)
            enhancer.setTargetGain(totalMb)
            enhancer.enabled = totalMb > 0
        }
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
            EqualizerPreset.FLAT -> listOf(0f, 0f, 0f, 0f, 0f)
            EqualizerPreset.HARMAN -> listOf(0.30f, 0.12f, -0.05f, 0.22f, 0.18f)
            EqualizerPreset.IEM_CLARITY -> listOf(0.15f, -0.15f, 0.10f, 0.35f, 0.40f)
            EqualizerPreset.BASS_BOOST -> listOf(0.75f, 0.5f, 0.1f, -0.1f, -0.1f)
            EqualizerPreset.TREBLE_BOOST -> listOf(-0.1f, 0f, 0.2f, 0.55f, 0.75f)
            EqualizerPreset.VOCAL -> listOf(-0.2f, 0.1f, 0.6f, 0.5f, 0.1f)
            EqualizerPreset.ROCK -> listOf(0.55f, 0.25f, -0.15f, 0.3f, 0.55f)
            EqualizerPreset.POP -> listOf(-0.15f, 0.25f, 0.5f, 0.25f, -0.15f)
            EqualizerPreset.ELECTRONIC -> listOf(0.65f, 0.35f, -0.1f, 0.35f, 0.6f)
            EqualizerPreset.JAZZ -> listOf(0.35f, 0.15f, -0.2f, 0.2f, 0.4f)
            EqualizerPreset.CLASSICAL -> listOf(0.4f, 0.2f, -0.1f, 0.25f, 0.45f)
            EqualizerPreset.HIP_HOP -> listOf(0.7f, 0.45f, 0f, 0.15f, 0.3f)
            EqualizerPreset.ACOUSTIC -> listOf(0.35f, 0.2f, 0.15f, 0.3f, 0.25f)
            EqualizerPreset.LOUDNESS -> listOf(0.55f, 0.2f, -0.15f, 0.2f, 0.5f)
            EqualizerPreset.NIGHT -> listOf(-0.35f, 0.1f, 0.35f, 0.15f, -0.3f)
            EqualizerPreset.SPATIAL -> listOf(0.35f, 0.10f, -0.05f, 0.25f, 0.45f)
        }
        return List(bandCount) { idx ->
            val mapped = (idx.toFloat() / (bandCount - 1).coerceAtLeast(1)) * (template.lastIndex)
            template[mapped.roundToInt().coerceIn(0, template.lastIndex)]
        }
    }
}
