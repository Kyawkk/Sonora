package com.kyawzinlinn.sonora.data.auth

import com.kyawzinlinn.sonora.common.TextFileStore

/**
 * Platform-secured storage for [YouTubeAuthSession] credentials:
 * - Android: AES-256-GCM via Android Keystore (`sonora_ytm_auth_key`).
 * - iOS: Hardware-backed iOS Keychain (`SecItem*`).
 * - Desktop: AES-256-GCM with a per-user key stored in JVM Preferences.
 */
expect object PlatformCredentialStore {
    suspend fun read(fallbackStore: TextFileStore): String?
    suspend fun write(fallbackStore: TextFileStore, secret: String)
    suspend fun clear(fallbackStore: TextFileStore)
}

/** Clears web login cookies on platforms with an embedded WebView/WKWebView so sign-out allows switching accounts. */
expect fun clearWebAuthCookies()
