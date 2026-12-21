package com.kyawzinlinn.sonora.data.auth

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import android.webkit.CookieManager
import com.kyawzinlinn.sonora.common.TextFileStore
import com.kyawzinlinn.sonora.common.runCatchingCancellable
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

actual object PlatformCredentialStore {
    private const val KEY_ALIAS = "sonora_ytm_auth_key"
    private const val ANDROID_KEYSTORE = "AndroidKeyStore"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val ENCRYPTED_FILE = "youtube_auth.enc"
    private const val LEGACY_FILE = "youtube_auth.json"
    private const val IV_LEN = 12
    private const val TAG_BITS = 128

    private fun getOrCreateKey(): SecretKey {
        val ks = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        (ks.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }
        val gen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        gen.init(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build(),
        )
        return gen.generateKey()
    }

    actual suspend fun read(fallbackStore: TextFileStore): String? {
        val encoded = fallbackStore.read(ENCRYPTED_FILE)?.takeIf { it.isNotBlank() }
        if (encoded != null) {
            return runCatchingCancellable {
                val raw = Base64.decode(encoded, Base64.NO_WRAP)
                if (raw.size <= IV_LEN) return null
                val iv = raw.copyOfRange(0, IV_LEN)
                val cipherBytes = raw.copyOfRange(IV_LEN, raw.size)
                val cipher = Cipher.getInstance(TRANSFORMATION)
                cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(TAG_BITS, iv))
                cipher.doFinal(cipherBytes).decodeToString()
            }.getOrNull()
        }
        // Migrate any legacy plaintext session into Keystore-encrypted storage.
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
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
            val iv = cipher.iv
            val encrypted = cipher.doFinal(secret.encodeToByteArray())
            val combined = ByteArray(iv.size + encrypted.size)
            iv.copyInto(combined, 0)
            encrypted.copyInto(combined, iv.size)
            fallbackStore.write(ENCRYPTED_FILE, Base64.encodeToString(combined, Base64.NO_WRAP))
            fallbackStore.write(LEGACY_FILE, "")
        }
    }

    actual suspend fun clear(fallbackStore: TextFileStore) {
        fallbackStore.write(ENCRYPTED_FILE, "")
        fallbackStore.write(LEGACY_FILE, "")
    }
}

actual fun clearWebAuthCookies() {
    runCatching {
        val cm = CookieManager.getInstance()
        cm.removeAllCookies(null)
        cm.flush()
    }
}
