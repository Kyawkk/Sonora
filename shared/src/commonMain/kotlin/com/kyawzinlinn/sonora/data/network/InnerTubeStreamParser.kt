package com.kyawzinlinn.sonora.data.network

import com.kyawzinlinn.sonora.common.platformPlaysOpus
import com.kyawzinlinn.sonora.domain.model.AudioQualityConfig
import kotlinx.serialization.json.JsonObject

internal fun selectBestAudioStreamUrl(root: JsonObject, quality: AudioQualityConfig): String? {
    val streamingData = root["streamingData"]?.asObjectOrNull() ?: return null
    val adaptive = streamingData["adaptiveFormats"]?.asArrayOrNull().orEmpty()
        .mapNotNull { it.asObjectOrNull() }
        .filter { format ->
            val mimeType = format["mimeType"]?.asStringOrNull().orEmpty()
            val url = format["url"]?.asStringOrNull()
            mimeType.startsWith("audio/") && !url.isNullOrBlank()
        }

    val minScore = if (platformPlaysOpus()) 2 else 3
    val compatibleAdaptive = adaptive.filter { audioCompatibilityScore(it) >= minScore }
    val pool = when {
        compatibleAdaptive.isNotEmpty() -> compatibleAdaptive
        adaptive.isNotEmpty() && platformPlaysOpus() ->
            adaptive.filter { audioCompatibilityScore(it) > 0 }
        adaptive.isNotEmpty() -> emptyList()
        else -> streamingData["formats"]?.asArrayOrNull().orEmpty()
            .mapNotNull { it.asObjectOrNull() }
            .filter { !it["url"]?.asStringOrNull().isNullOrBlank() }
    }

    if (pool.isEmpty()) return null

    val sorted = pool.sortedBy { it["bitrate"]?.asIntOrNull() ?: 0 }
    val lowFormat = sorted.first()
    val medFormat = sorted[sorted.lastIndex / 2]
    val maxScore = sorted.maxOf { audioCompatibilityScore(it) }
    val highFormat = sorted.lastOrNull { audioCompatibilityScore(it) == maxScore } ?: sorted.last()

    val chosen = when (quality) {
        AudioQualityConfig.LOW -> lowFormat
        AudioQualityConfig.MEDIUM -> medFormat
        AudioQualityConfig.HIGH -> highFormat
    }
    val chosenUrl = chosen["url"]?.asStringOrNull()
    val bitrateBps = chosen["bitrate"]?.asIntOrNull()
    val videoId = root["videoDetails"]?.asObjectOrNull()?.get("videoId")?.asStringOrNull()
    if (!chosenUrl.isNullOrBlank()) {
        StreamQualityRegistry.record(chosenUrl, videoId, bitrateBps)
    }
    val options = listOf(
        AudioQualityConfig.LOW to ((lowFormat["bitrate"]?.asIntOrNull() ?: 0) / 1000),
        AudioQualityConfig.MEDIUM to ((medFormat["bitrate"]?.asIntOrNull() ?: 0) / 1000),
        AudioQualityConfig.HIGH to ((highFormat["bitrate"]?.asIntOrNull() ?: 0) / 1000),
    )
        .filter { it.second > 0 }
        .distinctBy { it.second }
        .map { (tier, kbps) -> AudioQualityOption(tier, kbps) }
    StreamQualityRegistry.recordOptions(videoId, options)
    println(
        "Sonora: stream mime=${chosen["mimeType"]?.asStringOrNull()} bitrate=$bitrateBps " +
            "rate=${chosen["audioSampleRate"]?.asStringOrNull()} approxMs=${chosen["approxDurationMs"]?.asStringOrNull()} quality=$quality",
    )
    return chosenUrl
}

private fun audioCompatibilityScore(format: JsonObject): Int {
    val mime = format["mimeType"]?.asStringOrNull().orEmpty().lowercase()
    if (mime.contains("ec-3") ||
        mime.contains("ac-3") ||
        mime.contains("eac3") ||
        mime.contains("dolby") ||
        mime.contains("iamf")
    ) {
        return 0
    }
    // HE-AAC (mp4a.40.5 / .29, the 48-50 kbps stream): AVPlayer misreads its sample rate and
    // YouTube CDN frequently returns 403 on chunked range reads for it, so prefer Opus/AAC-LC.
    if (mime.contains("mp4a.40.5") || mime.contains("mp4a.40.29")) {
        return 1
    }
    if ((mime.contains("mp4a") || mime.contains("aac")) && mime.contains("mp4")) {
        return 3
    }
    if (mime.contains("opus") || mime.contains("vorbis")) {
        return 2
    }
    return 1
}
