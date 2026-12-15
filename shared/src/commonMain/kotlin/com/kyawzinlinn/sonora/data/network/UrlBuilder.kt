package com.kyawzinlinn.sonora.data.network

private const val HEX = "0123456789ABCDEF"

/** Percent-encodes [value] as UTF-8, leaving only letters, digits and `-._~` as they are. */
fun percentEncode(value: String): String {
    val out = StringBuilder()
    for (byte in value.encodeToByteArray()) {
        val c = byte.toInt() and 0xFF
        val plain = (c in 'A'.code..'Z'.code) || (c in 'a'.code..'z'.code) || (c in '0'.code..'9'.code) ||
            c == '-'.code || c == '.'.code || c == '_'.code || c == '~'.code
        if (plain) {
            out.append(c.toChar())
        } else {
            out.append('%').append(HEX[c shr 4]).append(HEX[c and 0x0F])
        }
    }
    return out.toString()
}

/** [base] with [params] appended as an encoded query string. */
fun buildUrl(base: String, params: List<Pair<String, String>>): String {
    if (params.isEmpty()) return base
    val separator = if (base.contains('?')) "&" else "?"
    return base + separator + params.joinToString("&") { (k, v) -> percentEncode(k) + "=" + percentEncode(v) }
}

/**
 * YouTube Music's web client version: "1.<yyyyMMdd>.01.00" with yesterday's date (UTC), so the
 * client never looks outdated and no hard-coded string goes stale.
 */
fun webRemixClientVersion(nowMs: Long): String =
    "1." + utcDateDigits(nowMs - 24L * 60 * 60 * 1000) + ".01.00"

/** The UTC date of [epochMs] as yyyyMMdd (civil-from-days, no date library needed). */
fun utcDateDigits(epochMs: Long): String {
    val z = epochMs.floorDiv(86_400_000L) + 719_468L
    val era = (if (z >= 0) z else z - 146_096L) / 146_097L
    val doe = z - era * 146_097L
    val yoe = (doe - doe / 1_460L + doe / 36_524L - doe / 146_096L) / 365L
    val doy = doe - (365L * yoe + yoe / 4L - yoe / 100L)
    val mp = (5L * doy + 2L) / 153L
    val day = doy - (153L * mp + 2L) / 5L + 1L
    val month = if (mp < 10L) mp + 3L else mp - 9L
    val year = yoe + era * 400L + (if (month <= 2L) 1L else 0L)
    return year.toString().padStart(4, '0') + month.toString().padStart(2, '0') + day.toString().padStart(2, '0')
}

/** Unicode code point as text (surrogate pair above U+FFFF); empty for invalid values. */
fun codePointToString(codePoint: Int): String = when {
    codePoint < 0 || codePoint > 0x10FFFF -> ""
    codePoint < 0x10000 -> codePoint.toChar().toString()
    else -> {
        val v = codePoint - 0x10000
        charArrayOf((0xD800 + (v shr 10)).toChar(), (0xDC00 + (v and 0x3FF)).toChar()).concatToString()
    }
}
