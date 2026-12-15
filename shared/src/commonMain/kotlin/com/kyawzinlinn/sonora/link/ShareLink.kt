package com.kyawzinlinn.sonora.link

import okio.ByteString
import okio.ByteString.Companion.toByteString

/**
 * Sonora's own song links: https://<landing host>/s/<code> (also sonora://s/<code>).
 * Same format as the Android app's `ShareLink`, so a link made on any platform opens on every one:
 * the code is the YouTube video id, AES-128 encrypted and signed (HMAC-SHA256, truncated).
 */
object ShareLink {
    const val HOST = "sonora-landing-djh5.vercel.app"
    const val PATH_PREFIX = "/s/"
    const val APP_SCHEME = "sonora"

    private const val VERSION: Byte = 1
    private const val ID_LENGTH = 11
    private const val TAG_LENGTH = 6
    private val ID_REGEX = Regex("^[A-Za-z0-9_-]{11}$")
    private const val ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-_"

    private val encKey: ByteArray by lazy { derive("enc").copyOf(16) }
    private val macKey: ByteArray by lazy { derive("mac") }

    private fun derive(label: String): ByteArray =
        label.encodeToByteArray().toByteString().hmacSha256("sonora.share.link.v1".encodeToByteArray().toByteString()).toByteArray()

    private fun tag(encrypted: ByteArray): ByteArray =
        encrypted.toByteString().hmacSha256(macKey.toByteString()).toByteArray().copyOf(TAG_LENGTH)

    fun urlFor(videoId: String): String? = encode(videoId)?.let { "https://$HOST$PATH_PREFIX$it" }

    fun encode(videoId: String): String? {
        if (!ID_REGEX.matches(videoId)) return null
        val block = ByteArray(16)
        block[0] = VERSION
        videoId.encodeToByteArray().copyInto(block, destinationOffset = 1)
        val encrypted = Aes128.encrypt(encKey, block)
        return base64Url(encrypted + tag(encrypted))
    }

    fun decode(code: String): String? {
        val bytes = fromBase64Url(code) ?: return null
        if (bytes.size != 16 + TAG_LENGTH) return null
        val encrypted = bytes.copyOfRange(0, 16)
        val given = bytes.copyOfRange(16, bytes.size)
        val expected = tag(encrypted)
        var diff = 0
        for (i in given.indices) diff = diff or (given[i].toInt() xor expected[i].toInt())
        if (diff != 0) return null
        val block = Aes128.decrypt(encKey, encrypted)
        if (block[0] != VERSION) return null
        if (block.copyOfRange(1 + ID_LENGTH, 16).any { it != 0.toByte() }) return null
        val id = block.copyOfRange(1, 1 + ID_LENGTH).decodeToString()
        return id.takeIf { ID_REGEX.matches(it) }
    }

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
        val out = ArrayList<Byte>()
        for (ch in text) {
            val v = ALPHABET.indexOf(ch)
            if (v < 0) return null
            buffer = (buffer shl 6) or v
            bits += 6
            if (bits >= 8) {
                bits -= 8
                out.add(((buffer shr bits) and 0xFF).toByte())
            }
        }
        return out.toByteArray()
    }
}
