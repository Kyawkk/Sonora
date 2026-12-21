package com.kyawzinlinn.sonora.data.network

import com.kyawzinlinn.sonora.domain.model.AudioQualityConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class AudioQualityOption(
    val quality: AudioQualityConfig,
    val bitrateKbps: Int,
)

/**
 * Records the resolved audio stream bitrate (in kbps) and available bitrate options per track
 * so the Now Playing UI can display the live bitrate and actual available choices.
 */
object StreamQualityRegistry {
    private val _byUrl = MutableStateFlow<Map<String, Int>>(emptyMap())
    val byUrl: StateFlow<Map<String, Int>> = _byUrl.asStateFlow()

    private val _byVideoId = MutableStateFlow<Map<String, Int>>(emptyMap())
    val byVideoId: StateFlow<Map<String, Int>> = _byVideoId.asStateFlow()

    private val _optionsByVideoId = MutableStateFlow<Map<String, List<AudioQualityOption>>>(emptyMap())
    val optionsByVideoId: StateFlow<Map<String, List<AudioQualityOption>>> = _optionsByVideoId.asStateFlow()

    fun record(url: String, videoId: String?, bitrateBps: Int?) {
        val kbps = (bitrateBps ?: 0) / 1000
        if (kbps <= 0) return
        _byUrl.update { current ->
            if (current[url] == kbps) current else (if (current.size > 200) emptyMap() else current) + (url to kbps)
        }
        if (!videoId.isNullOrBlank()) {
            _byVideoId.update { current ->
                if (current[videoId] == kbps) current else (if (current.size > 200) emptyMap() else current) + (videoId to kbps)
            }
        }
    }

    fun recordOptions(videoId: String?, options: List<AudioQualityOption>) {
        if (videoId.isNullOrBlank() || options.isEmpty()) return
        _optionsByVideoId.update { current ->
            if (current[videoId] == options) current else (if (current.size > 200) emptyMap() else current) + (videoId to options)
        }
    }
}
