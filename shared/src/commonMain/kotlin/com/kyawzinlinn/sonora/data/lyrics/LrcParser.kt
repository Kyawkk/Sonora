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

    fun parse(lrcContent: String): List<LyricsLine> {
        val len = lrcContent.length
        if (len == 0) return emptyList()
        var pos = if (lrcContent[0] == '\uFEFF') 1 else 0
        if (pos >= len) return emptyList()

        var offsetMs = 0L
        val result = ArrayList<LyricsLine>(64)
        val timestamps = LongArray(8)
        val tsOut = LongArray(1)
        var extraTimestamps: MutableList<Long>? = null
        val textBuf = StringBuilder(96)

        while (pos < len) {
            var lineEnd = pos
            while (lineEnd < len) {
                val c = lrcContent[lineEnd]
                if (c == '\n' || c == '\r') break
                lineEnd++
            }

            if (lineEnd > pos) {
                val parsedOffset = parseOffsetTag(lrcContent, pos, lineEnd)
                if (parsedOffset != null) {
                    offsetMs = parsedOffset
                } else {
                    var tsCount = 0
                    extraTimestamps?.clear()
                    textBuf.setLength(0)
                    var lastWasSpace = true // trims leading spaces automatically
                    var i = pos

                    while (i < lineEnd) {
                        val ch = lrcContent[i]
                        if (ch == '[') {
                            val end = parseTimestamp(lrcContent, i + 1, lineEnd, ']', tsOut)
                            if (end >= 0) {
                                val ts = tsOut[0]
                                if (tsCount < timestamps.size) {
                                    timestamps[tsCount] = ts
                                } else {
                                    val list = extraTimestamps ?: ArrayList<Long>(4).also { extraTimestamps = it }
                                    list.add(ts)
                                }
                                tsCount++
                                i = end + 1
                                continue
                            }
                        } else if (ch == '<') {
                            val end = parseTimestamp(lrcContent, i + 1, lineEnd, '>', null)
                            if (end >= 0) {
                                i = end + 1
                                continue
                            }
                        }
                        if (ch.isWhitespace()) {
                            if (!lastWasSpace) {
                                textBuf.append(' ')
                                lastWasSpace = true
                            }
                        } else {
                            textBuf.append(ch)
                            lastWasSpace = false
                        }
                        i++
                    }

                    if (tsCount > 0) {
                        if (textBuf.isNotEmpty() && textBuf[textBuf.length - 1] == ' ') {
                            textBuf.setLength(textBuf.length - 1)
                        }
                        if (textBuf.isNotEmpty()) {
                            val text = textBuf.toString()
                            val inlineCount = minOf(tsCount, timestamps.size)
                            for (t in 0 until inlineCount) {
                                val totalMs = (timestamps[t] - offsetMs).coerceAtLeast(0L)
                                result.add(LyricsLine(timestampMs = totalMs, text = text))
                            }
                            extraTimestamps?.let { extras ->
                                for (t in 0 until extras.size) {
                                    val totalMs = (extras[t] - offsetMs).coerceAtLeast(0L)
                                    result.add(LyricsLine(timestampMs = totalMs, text = text))
                                }
                            }
                        }
                    }
                }
            }

            pos = lineEnd + 1
            if (lineEnd < len && lrcContent[lineEnd] == '\r' && pos < len && lrcContent[pos] == '\n') {
                pos++
            }
        }
        result.sortBy { it.timestampMs }
        return result
    }

    /**
     * Parses `(\d{1,3}):(\d{2})(?:[.:](\d{1,3}))?` terminated by [closeChar].
     * Returns the index of [closeChar] on success (and stores ms in [tsOut]`[0]` if non-null), or -1.
     */
    private fun parseTimestamp(src: String, start: Int, lineEnd: Int, closeChar: Char, tsOut: LongArray?): Int {
        var i = start
        var minutes = 0L
        var minDigits = 0
        while (i < lineEnd && minDigits < 3) {
            val d = src[i] - '0'
            if (d in 0..9) {
                minutes = minutes * 10L + d
                minDigits++
                i++
            } else {
                break
            }
        }
        if (minDigits == 0 || i >= lineEnd || src[i] != ':') return -1
        i++ // skip ':'

        if (i + 1 >= lineEnd) return -1
        val s1 = src[i] - '0'
        val s2 = src[i + 1] - '0'
        if (s1 !in 0..9 || s2 !in 0..9) return -1
        val seconds = s1 * 10L + s2
        i += 2

        var millis = 0L
        if (i < lineEnd && (src[i] == '.' || src[i] == ':')) {
            i++
            var frac = 0L
            var fracDigits = 0
            while (i < lineEnd && fracDigits < 3) {
                val d = src[i] - '0'
                if (d in 0..9) {
                    frac = frac * 10L + d
                    fracDigits++
                    i++
                } else {
                    break
                }
            }
            if (fracDigits == 0) return -1
            millis = when (fracDigits) {
                1 -> frac * 100L
                2 -> frac * 10L
                else -> frac
            }
        }
        if (i >= lineEnd || src[i] != closeChar) return -1
        if (tsOut != null) {
            tsOut[0] = minutes * 60_000L + seconds * 1_000L + millis
        }
        return i
    }

    /** Matches `[offset:\s*([+-]?\d+)\s*]` anywhere in the line (case-insensitive). */
    private fun parseOffsetTag(src: String, start: Int, lineEnd: Int): Long? {
        val tag = "[offset:"
        var i = start
        while (i + tag.length < lineEnd) {
            val idx = src.indexOf('[', i)
            if (idx < 0 || idx + tag.length >= lineEnd) return null
            if (src.regionMatches(idx, tag, 0, tag.length, ignoreCase = true)) {
                var j = idx + tag.length
                while (j < lineEnd && src[j].isWhitespace()) j++
                var sign = 1L
                if (j < lineEnd && (src[j] == '+' || src[j] == '-')) {
                    if (src[j] == '-') sign = -1L
                    j++
                }
                var value = 0L
                var digits = 0
                while (j < lineEnd) {
                    val d = src[j] - '0'
                    if (d in 0..9) {
                        value = value * 10L + d
                        digits++
                        j++
                    } else {
                        break
                    }
                }
                if (digits > 0) {
                    while (j < lineEnd && src[j].isWhitespace()) j++
                    if (j < lineEnd && src[j] == ']') {
                        return value * sign
                    }
                }
            }
            i = idx + 1
        }
        return null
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
