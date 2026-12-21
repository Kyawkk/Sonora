package com.kyawzinlinn.sonora.data.auth

import com.kyawzinlinn.sonora.common.TextFileStore
import com.kyawzinlinn.sonora.common.runCatchingCancellable
import java.security.SecureRandom
import java.util.Base64
import java.util.prefs.Preferences
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

actual object PlatformCredentialStore {
    private const val PREF_NODE = "com/kyawzinlinn/sonora/auth"
    private const val PREF_KEY = "ytm_aes_key_v1"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val ENCRYPTED_FILE = "youtube_auth.enc"
    private const val LEGACY_FILE = "youtube_auth.json"
    private const val IV_LEN = 12
    private const val TAG_BITS = 128

    private fun getOrCreateKey(): SecretKey {
        val prefs = Preferences.userRoot().node(PREF_NODE)
        val existing = prefs.get(PREF_KEY, null)?.takeIf { it.isNotBlank() }
        if (existing != null) {
            val decoded = Base64.getDecoder().decode(existing)
            return SecretKeySpec(decoded, "AES")
        }
        val gen = KeyGenerator.getInstance("AES")
        gen.init(256, SecureRandom())
        val key = gen.generateKey()
        prefs.put(PREF_KEY, Base64.getEncoder().encodeToString(key.encoded))
        prefs.flush()
        return key
    }

    actual suspend fun read(fallbackStore: TextFileStore): String? {
        val encoded = fallbackStore.read(ENCRYPTED_FILE)?.takeIf { it.isNotBlank() }
        if (encoded != null) {
            return runCatchingCancellable {
                val raw = Base64.getDecoder().decode(encoded)
                if (raw.size <= IV_LEN) return null
                val iv = raw.copyOfRange(0, IV_LEN)
                val cipherBytes = raw.copyOfRange(IV_LEN, raw.size)
                val cipher = Cipher.getInstance(TRANSFORMATION)
                cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(TAG_BITS, iv))
                cipher.doFinal(cipherBytes).decodeToString()
            }.getOrNull()
        }
        val legacy = fallbackStore.read(LEGACY_FILE)?.takeIf { it.isNotBlank() } ?: return null
        write(fallbackStore, legacy)
        fallbackStore.write(LEGACY_FILE, "")
        return legacy
    }

    actual suspend fun write(fallbackStore: TextFileStore, secret: String) {
        if (secret.isBlank()) {
            clear(fallbackStore)
            return
        }
        runCatchingCancellable {
            val iv = ByteArray(IV_LEN).also { SecureRandom().nextBytes(it) }
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey(), GCMParameterSpec(TAG_BITS, iv))
            val encrypted = cipher.doFinal(secret.encodeToByteArray())
            val combined = ByteArray(iv.size + encrypted.size)
            iv.copyInto(combined, 0)
            encrypted.copyInto(combined, iv.size)
            fallbackStore.write(ENCRYPTED_FILE, Base64.getEncoder().encodeToString(combined))
            fallbackStore.write(LEGACY_FILE, "")
        }
    }

    actual suspend fun clear(fallbackStore: TextFileStore) {
        fallbackStore.write(ENCRYPTED_FILE, "")
        fallbackStore.write(LEGACY_FILE, "")
    }
}

actual fun clearWebAuthCookies() = Unit
