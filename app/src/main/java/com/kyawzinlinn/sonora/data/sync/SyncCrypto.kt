package com.kyawzinlinn.sonora.data.sync

import kotlinx.serialization.Serializable
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.nio.charset.StandardCharsets
import java.security.SecureRandom
import kotlin.io.encoding.Base64
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

@Serializable
data class EncryptedSyncEnvelope(
    val apiVersion: Int = SyncCrypto.API_VERSION,
    val ivBase64: String,
    val ciphertextBase64: String,
    val saltBase64: String? = null,
)

object SyncCrypto {

    const val API_VERSION = 1
    const val MAX_SYNC_BYTES = 64 * 1024 * 1024 // 64 MB cap
    private const val GCM_IV_BYTES = 12
    private const val GCM_TAG_BITS = 128
    private const val PBKDF2_ITERATIONS = 50_000

    private val secureRandom = SecureRandom()

    /** Digits in a pairing code. 8 digits (not 6) so a recorded session is far harder to brute-force. */
    const val PIN_LENGTH = 8

    fun generatePairingPin(): String {
        val code = secureRandom.nextInt(90_000_000) + 10_000_000
        return code.toString()
    }

    fun generateSalt(): ByteArray = ByteArray(16).also { secureRandom.nextBytes(it) }

    fun deriveKeyFromPin(pin: String, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(pin.toCharArray(), salt, PBKDF2_ITERATIONS, 256)
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        return factory.generateSecret(spec).encoded
    }

    fun seal(
        keyBytes: ByteArray,
        plaintext: String,
        contextAad: String,
        salt: ByteArray? = null,
    ): EncryptedSyncEnvelope {
        val clearBytes = plaintext.toByteArray(StandardCharsets.UTF_8)
        require(clearBytes.size <= MAX_SYNC_BYTES) { "Sync payload exceeds size limit" }

        val compressed = gzipCompress(clearBytes)
        val iv = ByteArray(GCM_IV_BYTES).also { secureRandom.nextBytes(it) }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(
            Cipher.ENCRYPT_MODE,
            SecretKeySpec(keyBytes, "AES"),
            GCMParameterSpec(GCM_TAG_BITS, iv),
        )
        cipher.updateAAD(contextAad.toByteArray(StandardCharsets.UTF_8))
        val cipherBytes = cipher.doFinal(compressed)

        return EncryptedSyncEnvelope(
            apiVersion = API_VERSION,
            ivBase64 = Base64.encode(iv),
            ciphertextBase64 = Base64.encode(cipherBytes),
            saltBase64 = salt?.let { Base64.encode(it) },
        )
    }

    fun open(
        keyBytes: ByteArray,
        envelope: EncryptedSyncEnvelope,
        contextAad: String,
    ): String {
        require(envelope.apiVersion == API_VERSION) { "Unsupported sync API version" }
        val iv = Base64.decode(envelope.ivBase64)
        require(iv.size == GCM_IV_BYTES) { "Invalid IV size" }
        val cipherBytes = Base64.decode(envelope.ciphertextBase64)

        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(
            Cipher.DECRYPT_MODE,
            SecretKeySpec(keyBytes, "AES"),
            GCMParameterSpec(GCM_TAG_BITS, iv),
        )
        cipher.updateAAD(contextAad.toByteArray(StandardCharsets.UTF_8))
        val compressed = cipher.doFinal(cipherBytes)
        val decompressed = gzipDecompressCapped(compressed)
        return String(decompressed, StandardCharsets.UTF_8)
    }

    private fun gzipCompress(input: ByteArray): ByteArray {
        val baos = ByteArrayOutputStream()
        GZIPOutputStream(baos).use { it.write(input) }
        return baos.toByteArray()
    }

    private fun gzipDecompressCapped(input: ByteArray): ByteArray {
        val baos = ByteArrayOutputStream()
        GZIPInputStream(ByteArrayInputStream(input)).use { gzip ->
            val buffer = ByteArray(8192)
            var total = 0
            while (true) {
                val read = gzip.read(buffer)
                if (read == -1) break
                total += read
                require(total <= MAX_SYNC_BYTES) { "Decompressed sync payload exceeds size limit" }
                baos.write(buffer, 0, read)
            }
        }
        return baos.toByteArray()
    }
}
