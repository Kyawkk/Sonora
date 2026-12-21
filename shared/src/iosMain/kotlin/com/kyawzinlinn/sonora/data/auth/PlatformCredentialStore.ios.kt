package com.kyawzinlinn.sonora.data.auth

import com.kyawzinlinn.sonora.common.TextFileStore
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.value
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import platform.CoreFoundation.CFDictionaryAddValue
import platform.CoreFoundation.CFDictionaryCreateMutable
import platform.CoreFoundation.CFTypeRefVar
import platform.CoreFoundation.kCFBooleanTrue
import platform.Foundation.CFBridgingRelease
import platform.Foundation.CFBridgingRetain
import platform.Foundation.NSData
import platform.Foundation.NSString
import platform.Foundation.NSUTF8StringEncoding
import platform.Foundation.create
import platform.Foundation.dataUsingEncoding
import platform.Security.SecItemAdd
import platform.Security.SecItemCopyMatching
import platform.Security.SecItemDelete
import platform.Security.errSecSuccess
import platform.Security.kSecAttrAccessible
import platform.Security.kSecAttrAccessibleAfterFirstUnlockThisDeviceOnly
import platform.Security.kSecAttrAccount
import platform.Security.kSecAttrService
import platform.Security.kSecClass
import platform.Security.kSecClassGenericPassword
import platform.Security.kSecMatchLimit
import platform.Security.kSecMatchLimitOne
import platform.Security.kSecReturnData
import platform.Security.kSecValueData
import platform.WebKit.WKWebsiteDataStore

@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
actual object PlatformCredentialStore {
    private const val SERVICE = "com.kyawzinlinn.sonora.auth"
    private const val ACCOUNT = "youtube_music_session"
    private const val LEGACY_FILE = "youtube_auth.json"

    actual suspend fun read(fallbackStore: TextFileStore): String? = withContext(Dispatchers.Default) {
        val fromKeychain = readKeychain()
        if (!fromKeychain.isNullOrBlank()) return@withContext fromKeychain
        val legacy = fallbackStore.read(LEGACY_FILE)?.takeIf { it.isNotBlank() } ?: return@withContext null
        writeKeychain(legacy)
        fallbackStore.write(LEGACY_FILE, "")
        legacy
    }

    actual suspend fun write(fallbackStore: TextFileStore, secret: String) {
        if (secret.isBlank()) {
            clear(fallbackStore)
            return
        }
        withContext(Dispatchers.Default) {
            writeKeychain(secret)
            fallbackStore.write(LEGACY_FILE, "")
        }
    }

    actual suspend fun clear(fallbackStore: TextFileStore) {
        withContext(Dispatchers.Default) {
            deleteKeychain()
            fallbackStore.write(LEGACY_FILE, "")
        }
    }

    private fun readKeychain(): String? = memScoped {
        val query = CFDictionaryCreateMutable(null, 5, null, null) ?: return null
        val svc = CFBridgingRetain(SERVICE)
        val acc = CFBridgingRetain(ACCOUNT)
        try {
            CFDictionaryAddValue(query, kSecClass, kSecClassGenericPassword)
            CFDictionaryAddValue(query, kSecAttrService, svc)
            CFDictionaryAddValue(query, kSecAttrAccount, acc)
            CFDictionaryAddValue(query, kSecReturnData, kCFBooleanTrue)
            CFDictionaryAddValue(query, kSecMatchLimit, kSecMatchLimitOne)
            val result = alloc<CFTypeRefVar>()
            val status = SecItemCopyMatching(query, result.ptr)
            if (status != errSecSuccess || result.value == null) return null
            val data = CFBridgingRelease(result.value) as? NSData ?: return null
            NSString.create(data = data, encoding = NSUTF8StringEncoding) as? String
        } finally {
            CFBridgingRelease(svc)
            CFBridgingRelease(acc)
            CFBridgingRelease(query)
        }
    }

    private fun writeKeychain(secret: String) {
        deleteKeychain()
        val nsString = NSString.create(string = secret)
        val data = nsString.dataUsingEncoding(NSUTF8StringEncoding) ?: return
        val query = CFDictionaryCreateMutable(null, 5, null, null) ?: return
        val svc = CFBridgingRetain(SERVICE)
        val acc = CFBridgingRetain(ACCOUNT)
        val dataRef = CFBridgingRetain(data)
        try {
            CFDictionaryAddValue(query, kSecClass, kSecClassGenericPassword)
            CFDictionaryAddValue(query, kSecAttrService, svc)
            CFDictionaryAddValue(query, kSecAttrAccount, acc)
            CFDictionaryAddValue(query, kSecValueData, dataRef)
            CFDictionaryAddValue(query, kSecAttrAccessible, kSecAttrAccessibleAfterFirstUnlockThisDeviceOnly)
            SecItemAdd(query, null)
        } finally {
            CFBridgingRelease(svc)
            CFBridgingRelease(acc)
            CFBridgingRelease(dataRef)
            CFBridgingRelease(query)
        }
    }

    private fun deleteKeychain() {
        val query = CFDictionaryCreateMutable(null, 3, null, null) ?: return
        val svc = CFBridgingRetain(SERVICE)
        val acc = CFBridgingRetain(ACCOUNT)
        try {
            CFDictionaryAddValue(query, kSecClass, kSecClassGenericPassword)
            CFDictionaryAddValue(query, kSecAttrService, svc)
            CFDictionaryAddValue(query, kSecAttrAccount, acc)
            SecItemDelete(query)
        } finally {
            CFBridgingRelease(svc)
            CFBridgingRelease(acc)
            CFBridgingRelease(query)
        }
    }
}

actual fun clearWebAuthCookies() {
    val store = WKWebsiteDataStore.defaultDataStore()
    val types = WKWebsiteDataStore.allWebsiteDataTypes()
    store.removeDataOfTypes(types, modifiedSince = platform.Foundation.NSDate(timeIntervalSinceReferenceDate = -1_000_000_000.0)) {}
}
