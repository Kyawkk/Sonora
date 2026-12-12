package com.kyawzinlinn.sonora.data.update

/** Minimal semantic-version helpers for release tags such as "v1.2.3" or "1.2.3-beta". */
object Semver {

    private data class Parsed(val core: List<Int>, val preRelease: Boolean)

    private fun parse(raw: String): Parsed? {
        val clean = raw.trim().removePrefix("v").removePrefix("V")
        if (clean.isEmpty()) return null
        val core = clean.substringBefore('-').substringBefore('+')
        val parts = core.split('.').map { it.toIntOrNull() ?: return null }
        if (parts.isEmpty()) return null
        return Parsed(parts, preRelease = clean.contains('-'))
    }

    /** "v1.0.1" -> "1.0.1"; anything unparseable is returned trimmed as-is. */
    fun normalize(raw: String): String = raw.trim().removePrefix("v").removePrefix("V")

    /** Negative when [a] is older than [b], 0 when equal, positive when newer. Unparseable sorts lowest. */
    fun compare(a: String, b: String): Int {
        val pa = parse(a)
        val pb = parse(b)
        if (pa == null || pb == null) {
            return when {
                pa == null && pb == null -> 0
                pa == null -> -1
                else -> 1
            }
        }
        val size = maxOf(pa.core.size, pb.core.size)
        for (i in 0 until size) {
            val diff = pa.core.getOrElse(i) { 0 }.compareTo(pb.core.getOrElse(i) { 0 })
            if (diff != 0) return diff
        }
        // Same numbers: a pre-release ("1.0.0-beta") is older than the final release.
        return when {
            pa.preRelease == pb.preRelease -> 0
            pa.preRelease -> -1
            else -> 1
        }
    }

    fun isNewer(remote: String, installed: String): Boolean =
        parse(remote) != null && compare(remote, installed) > 0
}
