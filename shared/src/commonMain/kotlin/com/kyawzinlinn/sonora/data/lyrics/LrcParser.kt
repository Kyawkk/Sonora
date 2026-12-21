package com.kyawzinlinn.sonora.data.lyrics

import kotlinx.serialization.Serializable

@Serializable
data class LyricsLine(
    val timestampMs: Long,
    val text: String,
)

@Serializable
data class TrackLyrics(
    val plainText: String,
    val syncedLines: List<LyricsLine>,
    val source: String,
    val isOffline: Boolean = false,
) {
    val isSynced: Boolean get() = syncedLines.isNotEmpty()
}

object LrcParser {

    private val TIMESTAMP_REGEX = Regex("""\[(\d{1,3}):(\d{2})(?:[.:](\d{1,3}))?]""")

    fun parse(lrcContent: String): List<LyricsLine> {
        if (lrcContent.isBlank()) return emptyList()

        val result = mutableListOf<LyricsLine>()
        for (rawLine in lrcContent.lineSequence()) {
            val matches = TIMESTAMP_REGEX.findAll(rawLine).toList()
            if (matches.isEmpty()) continue

            val text = TIMESTAMP_REGEX.replace(rawLine, "").trim()
            if (text.isEmpty()) continue

            for (match in matches) {
                val minutes = match.groupValues[1].toLongOrNull() ?: continue
                val seconds = match.groupValues[2].toLongOrNull() ?: continue
                val fractionRaw = match.groupValues[3]
                val millis = when (fractionRaw.length) {
                    0 -> 0L
                    1 -> (fractionRaw.toLongOrNull() ?: 0L) * 100L
                    2 -> (fractionRaw.toLongOrNull() ?: 0L) * 10L
                    else -> fractionRaw.take(3).toLongOrNull() ?: 0L
                }
                val totalMs = minutes * 60_000L + seconds * 1_000L + millis
                result.add(LyricsLine(timestampMs = totalMs, text = text))
            }
        }
        return result.sortedBy { it.timestampMs }
    }

    fun activeLineIndex(lines: List<LyricsLine>, positionMs: Long): Int {
        if (lines.isEmpty()) return -1
        var active = -1
        for (i in lines.indices) {
            if (lines[i].timestampMs <= positionMs) {
                active = i
            } else {
                break
            }
        }
        return active
    }
}
