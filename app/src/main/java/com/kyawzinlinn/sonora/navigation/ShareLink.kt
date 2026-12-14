package com.kyawzinlinn.sonora.navigation

import java.security.MessageDigest
import javax.crypto.Cipher
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

/**
 * Sonora's own song links: https://<landing host>/s/<code>.
 *
 * The code is the YouTube video id, encrypted (AES-128, one block) and signed (HMAC-SHA256,
 * truncated), so a link never shows the id and a changed or made-up code is rejected. The key is
 * built into the app, so this hides the id from a casual reader; it is not secret from someone who
 * takes the key out of the APK. Anyone can still share the song by its YouTube link.
 */
object ShareLink {
    const val HOST = "sonora-landing-djh5.vercel.app"
    const val PATH_PREFIX = "/s/"

    private const val VERSION: Byte = 1
    private const val ID_LENGTH = 11
    private const val TAG_LENGTH = 6
    private val ID_REGEX = Regex("^[A-Za-z0-9_-]{11}$")
    private val ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-_"

    private val encKey: ByteArray by lazy { derive("enc").copyOf(16) }
    private val macKey: ByteArray by lazy { derive("mac") }

    private fun derive(label: String): ByteArray =
        Mac.getInstance("HmacSHA256").run {
            init(SecretKeySpec("sonora.share.link.v1".toByteArray(), "HmacSHA256"))
            doFinal(label.toByteArray())
        }

    /** The share link for a YouTube video id, or null for ids that can't be shared this way (local files, odd ids). */
    fun urlFor(videoId: String): String? = encode(videoId)?.let { "https://$HOST$PATH_PREFIX$it" }

    fun encode(videoId: String): String? {
        if (!ID_REGEX.matches(videoId)) return null
        val block = ByteArray(16)
        block[0] = VERSION
        videoId.toByteArray(Charsets.US_ASCII).copyInto(block, destinationOffset = 1)
        val cipher = Cipher.getInstance("AES/ECB/NoPadding").apply {
            init(Cipher.ENCRYPT_MODE, SecretKeySpec(encKey, "AES"))
        }
        val encrypted = cipher.doFinal(block)
        return base64Url(encrypted + tag(encrypted))
    }

    /** The video id inside [code], or null if it is malformed, altered or not made by Sonora. */
    fun decode(code: String): String? {
        val bytes = fromBase64Url(code) ?: return null
        if (bytes.size != 16 + TAG_LENGTH) return null
        val encrypted = bytes.copyOfRange(0, 16)
        if (!MessageDigest.isEqual(bytes.copyOfRange(16, bytes.size), tag(encrypted))) return null
        val block = Cipher.getInstance("AES/ECB/NoPadding").run {
            init(Cipher.DECRYPT_MODE, SecretKeySpec(encKey, "AES"))
            doFinal(encrypted)
        }
        if (block[0] != VERSION) return null
        if (block.copyOfRange(1 + ID_LENGTH, 16).any { it != 0.toByte() }) return null
        val id = String(block, 1, ID_LENGTH, Charsets.US_ASCII)
        return id.takeIf { ID_REGEX.matches(it) }
    }

    private fun tag(encrypted: ByteArray): ByteArray =
        Mac.getInstance("HmacSHA256").run {
            init(SecretKeySpec(macKey, "HmacSHA256"))
            doFinal(encrypted).copyOf(TAG_LENGTH)
        }

    // Base64url without padding, written out because java.util.Base64 needs API 26 and minSdk is 24.
    private fun base64Url(data: ByteArray): String {
        val out = StringBuilder()
        var i = 0
        while (i < data.size) {
            val b0 = data[i].toInt() and 0xFF
            val b1 = if (i + 1 < data.size) data[i + 1].toInt() and 0xFF else -1
            val b2 = if (i + 2 < data.size) data[i + 2].toInt() and 0xFF else -1
            out.append(ALPHABET[b0 shr 2])
            out.append(ALPHABET[((b0 and 3) shl 4) or (if (b1 >= 0) b1 shr 4 else 0)])
            if (b1 >= 0) out.append(ALPHABET[((b1 and 15) shl 2) or (if (b2 >= 0) b2 shr 6 else 0)])
            if (b2 >= 0) out.append(ALPHABET[b2 and 63])
            i += 3
        }
        return out.toString()
    }

    private fun fromBase64Url(text: String): ByteArray? {
        if (text.isEmpty() || text.length > 64) return null
        var buffer = 0
        var bits = 0
        val out = java.io.ByteArrayOutputStream()
        for (ch in text) {
            val v = ALPHABET.indexOf(ch)
            if (v < 0) return null
            buffer = (buffer shl 6) or v
            bits += 6
            if (bits >= 8) {
                bits -= 8
                out.write((buffer shr bits) and 0xFF)
            }
        }
        return out.toByteArray()
    }
}
