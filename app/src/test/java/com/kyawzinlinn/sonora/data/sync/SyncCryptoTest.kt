package com.kyawzinlinn.sonora.data.sync

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.security.GeneralSecurityException

class SyncCryptoTest {

    @Test
    fun sealAndOpen_roundtripRestoresPlaintext() {
        val pin = SyncCrypto.generatePairingPin()
        assertEquals(SyncCrypto.PIN_LENGTH, pin.length)
        assertTrue(pin.all { it.isDigit() })

        val salt = SyncCrypto.generateSalt()
        val key = SyncCrypto.deriveKeyFromPin(pin, salt)
        val payload = """{"schemaVersion":1,"likedTracks":["track1","track2"]}"""
        val aad = "sonora-sync-v1"

        val envelope = SyncCrypto.seal(
            keyBytes = key,
            plaintext = payload,
            contextAad = aad,
            salt = salt
        )

        val restored = SyncCrypto.open(
            keyBytes = key,
            envelope = envelope,
            contextAad = aad
        )

        assertEquals(payload, restored)
    }

    @Test(expected = GeneralSecurityException::class)
    fun open_wrongPin_throwsSecurityException() {
        val salt = SyncCrypto.generateSalt()
        val correctKey = SyncCrypto.deriveKeyFromPin("123456", salt)
        val wrongKey = SyncCrypto.deriveKeyFromPin("654321", salt)

        val envelope = SyncCrypto.seal(
            keyBytes = correctKey,
            plaintext = "secret-library-state",
            contextAad = "sonora-sync-v1",
            salt = salt
        )

        SyncCrypto.open(
            keyBytes = wrongKey,
            envelope = envelope,
            contextAad = "sonora-sync-v1"
        )
    }

    @Test(expected = GeneralSecurityException::class)
    fun open_wrongAad_throwsSecurityException() {
        val salt = SyncCrypto.generateSalt()
        val key = SyncCrypto.deriveKeyFromPin("987654", salt)

        val envelope = SyncCrypto.seal(
            keyBytes = key,
            plaintext = "secret-library-state",
            contextAad = "sonora-sync-v1",
            salt = salt
        )

        SyncCrypto.open(
            keyBytes = key,
            envelope = envelope,
            contextAad = "tampered-aad"
        )
    }
}
