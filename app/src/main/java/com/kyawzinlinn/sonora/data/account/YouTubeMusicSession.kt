package com.kyawzinlinn.sonora.data.account

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.security.MessageDigest
import javax.inject.Inject
import javax.inject.Singleton

/** Who is signed in to YouTube Music (the cookies themselves are never exposed here). */
data class AccountState(
    val signedIn: Boolean = false,
    val name: String? = null,
    val handle: String? = null,
    val avatarUrl: String? = null,
    /** True after YouTube rejected the saved session, so the user is asked to sign in again. */
    val expired: Boolean = false,
)

/**
 * Optional, unofficial YouTube Music sign-in. The user signs in on the real YouTube Music web
 * page; only the few cookies needed to sign requests are kept, encrypted with an Android Keystore
 * key, and used to sign the app's own requests to music.youtube.com. Nothing is stored until the
 * user signs in, and [signOut] removes the data and the key.
 *
 * Keystore work (slow on some phones) always happens off the main thread: the state shown in the
 * UI comes from a cheap "is something stored" check, and the cookies are decrypted on first use by
 * a background network call.
 */
@Singleton
class YouTubeMusicSession @Inject constructor(
    @ApplicationContext context: Context,
) {
    private val store = SecureStore(context)
    // One thread, so a sign-out never races with a sign-in that follows it.
    private val io = CoroutineScope(SupervisorJob() + java.util.concurrent.Executors.newSingleThreadExecutor().asCoroutineDispatcher())
    private val lock = Any()

    /** Decrypted (cookies, sapisid), filled on first use. */
    private var credentials: Pair<String, String>? = null
    private var credentialsLoaded = false

    private val _state = MutableStateFlow(AccountState(signedIn = store.has(KEY_COOKIE)))
    val state: StateFlow<AccountState> = _state.asStateFlow()

    val isSignedIn: Boolean get() = _state.value.signedIn

    init {
        if (_state.value.signedIn) {
            io.launch {
                val name = store.get(KEY_NAME)
                val handle = store.get(KEY_HANDLE)
                val avatar = store.get(KEY_AVATAR)
                _state.update { if (it.signedIn) it.copy(name = name, handle = handle, avatarUrl = avatar) else it }
            }
        }
    }

    /** Saves the session from the sign-in page. False when the cookies hold no usable session. */
    fun signIn(cookies: String): Boolean {
        val kept = filterCookies(cookies)
        val id = sapisid(kept) ?: return false
        synchronized(lock) {
            credentials = kept to id
            credentialsLoaded = true
        }
        _state.value = AccountState(signedIn = true)
        io.launch { store.put(KEY_COOKIE, kept) }
        return true
    }

    fun setProfile(name: String?, handle: String?, avatarUrl: String?) {
        if (!isSignedIn) return
        _state.update { it.copy(name = name, handle = handle, avatarUrl = avatarUrl, expired = false) }
        io.launch {
            store.put(KEY_NAME, name)
            store.put(KEY_HANDLE, handle)
            store.put(KEY_AVATAR, avatarUrl)
        }
    }

    fun signOut() = clearSession(expired = false)

    /** YouTube answered 401 to a signed request: the session is gone, so forget it. */
    fun onUnauthorized() {
        if (isSignedIn) clearSession(expired = true)
    }

    private fun clearSession(expired: Boolean) {
        synchronized(lock) {
            credentials = null
            credentialsLoaded = true
        }
        _state.value = AccountState(expired = expired)
        io.launch {
            store.clear()
            store.destroyKey()
        }
    }

    /** Headers that sign a request to [origin], or null when nobody is signed in. Call off the main thread. */
    fun authHeaders(origin: String, nowSeconds: Long = System.currentTimeMillis() / 1000): Map<String, String>? {
        val (cookies, id) = loadCredentials() ?: return null
        return mapOf(
            "Cookie" to cookies,
            "Authorization" to "SAPISIDHASH ${nowSeconds}_${sapisidHash(nowSeconds, id, origin)}",
            "X-Goog-AuthUser" to "0",
            "X-Origin" to origin,
        )
    }

    private fun loadCredentials(): Pair<String, String>? = synchronized(lock) {
        if (!credentialsLoaded) {
            credentials = store.get(KEY_COOKIE)?.let { saved -> sapisid(saved)?.let { saved to it } }
            credentialsLoaded = true
            // Stored but unreadable (e.g. restored onto another phone): behave as signed out.
            if (credentials == null && _state.value.signedIn) _state.value = AccountState()
        }
        credentials
    }

    companion object {
        private const val KEY_COOKIE = "ytm_cookie"
        private const val KEY_NAME = "ytm_name"
        private const val KEY_HANDLE = "ytm_handle"
        private const val KEY_AVATAR = "ytm_avatar"

        /** The only cookies needed to sign requests; everything else on the page is dropped. */
        private val KEPT_COOKIES = setOf(
            "SID", "HSID", "SSID", "APISID", "SAPISID", "LOGIN_INFO",
            "__Secure-1PSID", "__Secure-3PSID", "__Secure-1PAPISID", "__Secure-3PAPISID",
            "__Secure-1PSIDTS", "__Secure-3PSIDTS", "__Secure-1PSIDCC", "__Secure-3PSIDCC", "SIDCC",
        )

        /** Keeps only the signing cookies from a cookie header string. */
        fun filterCookies(cookies: String): String = cookies.split(';')
            .map { it.trim() }
            .filter { part -> part.substringBefore('=') in KEPT_COOKIES && part.contains('=') }
            .joinToString("; ")

        /** The SAPISID value inside a cookie header string, or null. */
        fun sapisid(cookies: String): String? {
            val parts = cookies.split(';').map { it.trim() }
            fun value(name: String) = parts.firstOrNull { it.startsWith("$name=") }
                ?.substringAfter('=')?.takeIf { it.isNotEmpty() }
            return value("SAPISID") ?: value("__Secure-3PAPISID")
        }

        /** sha1("<time> <SAPISID> <origin>") as lowercase hex, the signature Google's web apps send. */
        fun sapisidHash(timeSeconds: Long, sapisid: String, origin: String): String =
            MessageDigest.getInstance("SHA-1")
                .digest("$timeSeconds $sapisid $origin".toByteArray(Charsets.UTF_8))
                .joinToString("") { "%02x".format(it) }
    }
}
