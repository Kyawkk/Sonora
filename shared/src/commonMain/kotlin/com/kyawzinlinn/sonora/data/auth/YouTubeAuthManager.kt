package com.kyawzinlinn.sonora.data.auth

import com.kyawzinlinn.sonora.common.TextFileStore
import com.kyawzinlinn.sonora.common.currentTimeMillis
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class YouTubeAuthSession(
    val cookie: String,
    val accountName: String = "",
    val accountHandle: String? = null,
    val avatarUrl: String? = null,
    val isPremium: Boolean = false,
) {
    val isValid: Boolean
        get() = extractSapisid(cookie) != null
}

/**
 * Manages the signed-in Google / YouTube Music session across Android, iOS, and Desktop,
 * persisting cookies locally and computing `SAPISIDHASH` authorization headers for InnerTube.
 */
class YouTubeAuthManager(
    private val store: TextFileStore,
) {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val _session = MutableStateFlow<YouTubeAuthSession?>(null)
    val session: StateFlow<YouTubeAuthSession?> = _session.asStateFlow()

    val isSignedIn: Boolean
        get() = _session.value?.isValid == true

    init {
        scope.launch {
            val loaded = runCatching {
                val raw = PlatformCredentialStore.read(store)?.takeIf { it.isNotBlank() }
                    ?: return@runCatching null
                json.decodeFromString<YouTubeAuthSession>(raw).takeIf { it.isValid }
            }.getOrNull()
            if (loaded != null && _session.value == null) {
                _session.value = loaded
            }
        }
    }

    fun saveCookie(cookie: String, accountName: String = "", accountHandle: String? = null, avatarUrl: String? = null): Boolean {
        val cleaned = cookie.trim()
        if (extractSapisid(cleaned) == null) return false
        val next = YouTubeAuthSession(
            cookie = cleaned,
            accountName = accountName.ifBlank { _session.value?.accountName.orEmpty() },
            accountHandle = accountHandle ?: _session.value?.accountHandle,
            avatarUrl = avatarUrl ?: _session.value?.avatarUrl,
        )
        _session.value = next
        scope.launch { runCatching { PlatformCredentialStore.write(store, json.encodeToString(next)) } }
        return true
    }

    fun saveSession(session: YouTubeAuthSession): Boolean {
        if (!session.isValid) return false
        _session.value = session
        scope.launch { runCatching { PlatformCredentialStore.write(store, json.encodeToString(session)) } }
        return true
    }

    fun updateProfile(
        accountName: String,
        accountHandle: String?,
        avatarUrl: String?,
        isPremium: Boolean = _session.value?.isPremium == true,
    ) {
        val current = _session.value ?: return
        val updated = current.copy(
            accountName = accountName.ifBlank { current.accountName },
            accountHandle = accountHandle ?: current.accountHandle,
            avatarUrl = avatarUrl ?: current.avatarUrl,
            isPremium = isPremium || current.isPremium,
        )
        _session.value = updated
        scope.launch { runCatching { PlatformCredentialStore.write(store, json.encodeToString(updated)) } }
    }

    fun signOut() {
        _session.value = null
        clearWebAuthCookies()
        scope.launch { runCatching { PlatformCredentialStore.clear(store) } }
    }

    fun authHeaders(origin: String = YOUTUBE_MUSIC_ORIGIN): Map<String, String> {
        val current = _session.value ?: return emptyMap()
        val pairs = parseCookiePairs(current.cookie)
        val ts = (currentTimeMillis() / 1000L).coerceAtLeast(1L)
        val authParts = buildList {
            pairs["SAPISID"]?.let { add("SAPISIDHASH ${ts}_${sha1Hex("$ts $it $origin")}") }
            pairs["__Secure-1PAPISID"]?.let { add("SAPISID1PHASH ${ts}_${sha1Hex("$ts $it $origin")}") }
            pairs["__Secure-3PAPISID"]?.let { add("SAPISID3PHASH ${ts}_${sha1Hex("$ts $it $origin")}") }
            if (isEmpty()) {
                extractSapisid(current.cookie)?.let { add("SAPISIDHASH ${ts}_${sha1Hex("$ts $it $origin")}") }
            }
        }
        if (authParts.isEmpty()) return emptyMap()
        return mapOf(
            "Cookie" to current.cookie,
            "Authorization" to authParts.joinToString(" "),
            "X-Origin" to origin,
            "Referer" to "$origin/",
            "X-Goog-AuthUser" to "0",
            "X-Youtube-Bootstrap-Logged-In" to "true",
        )
    }

    companion object {
        private const val FILE_NAME = "youtube_auth.json"
        const val YOUTUBE_MUSIC_ORIGIN = "https://music.youtube.com"
    }
}

fun parseCookiePairs(cookie: String): Map<String, String> {
    if (cookie.isBlank()) return emptyMap()
    return cookie.split(';').mapNotNull { part ->
        val idx = part.indexOf('=')
        if (idx <= 0) null
        else part.substring(0, idx).trim() to part.substring(idx + 1).trim()
    }.toMap()
}

fun extractSapisid(cookie: String): String? {
    val pairs = parseCookiePairs(cookie)
    if (pairs.isEmpty()) return null
    return pairs["SAPISID"]
        ?: pairs["__Secure-3PAPISID"]
        ?: pairs["__Secure-1PAPISID"]
        ?: pairs["APISID"]
}

/** Pure-Kotlin SHA-1 hex digest for `SAPISIDHASH` across Android, iOS, and Desktop. */
internal fun sha1Hex(input: String): String {
    val bytes = input.encodeToByteArray()
    val bitLen = bytes.size.toLong() * 8L
    val paddedLen = (((bytes.size + 8) / 64) + 1) * 64
    val padded = ByteArray(paddedLen)
    bytes.copyInto(padded)
    padded[bytes.size] = 0x80.toByte()
    for (i in 0 until 8) {
        padded[paddedLen - 1 - i] = ((bitLen ushr (i * 8)) and 0xFFL).toByte()
    }

    var h0 = 0x67452301
    var h1 = 0xEFCDAB89.toInt()
    var h2 = 0x98BADCFE.toInt()
    var h3 = 0x10325476
    var h4 = 0xC3D2E1F0.toInt()

    val w = IntArray(80)
    var offset = 0
    while (offset < paddedLen) {
        for (i in 0 until 16) {
            val idx = offset + i * 4
            w[i] = ((padded[idx].toInt() and 0xFF) shl 24) or
                ((padded[idx + 1].toInt() and 0xFF) shl 16) or
                ((padded[idx + 2].toInt() and 0xFF) shl 8) or
                (padded[idx + 3].toInt() and 0xFF)
        }
        for (i in 16 until 80) {
            val v = w[i - 3] xor w[i - 8] xor w[i - 14] xor w[i - 16]
            w[i] = (v shl 1) or (v ushr 31)
        }

        var a = h0
        var b = h1
        var c = h2
        var d = h3
        var e = h4

        for (i in 0 until 80) {
            val (f, k) = when (i) {
                in 0..19 -> ((b and c) or (b.inv() and d)) to 0x5A827999
                in 20..39 -> (b xor c xor d) to 0x6ED9EBA1
                in 40..59 -> ((b and c) or (b and d) or (c and d)) to 0x8F1BBCDC.toInt()
                else -> (b xor c xor d) to 0xCA62C1D6.toInt()
            }
            val temp = ((a shl 5) or (a ushr 27)) + f + e + k + w[i]
            e = d
            d = c
            c = (b shl 30) or (b ushr 2)
            b = a
            a = temp
        }

        h0 += a
        h1 += b
        h2 += c
        h3 += d
        h4 += e
        offset += 64
    }

    val hexChars = "0123456789abcdef"
    val out = StringBuilder(40)
    for (h in intArrayOf(h0, h1, h2, h3, h4)) {
        for (shift in 28 downTo 0 step 4) {
            out.append(hexChars[(h ushr shift) and 0xF])
        }
    }
    return out.toString()
}
