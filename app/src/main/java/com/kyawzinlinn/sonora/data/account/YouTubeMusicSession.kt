package com.kyawzinlinn.sonora.data.account

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.security.MessageDigest
import javax.inject.Inject
import javax.inject.Singleton

/** Who is signed in to YouTube Music (the cookies themselves are never exposed here). */
data class AccountState(
    val signedIn: Boolean = false,
    val name: String? = null,
    val handle: String? = null,
    val avatarUrl: String? = null,
)

/**
 * Optional, unofficial YouTube Music sign-in. The user signs in on the real YouTube Music web
 * page; the resulting session cookies are kept encrypted (Android Keystore) and used to sign the
 * app's own YouTube Music requests, so Home can show that person's picks. Nothing is stored
 * until the user signs in, and [signOut] removes everything.
 */
@Singleton
class YouTubeMusicSession @Inject constructor(
    @ApplicationContext context: Context,
) {
    private val store = SecureStore(context)

    @Volatile
    private var cookie: String? = store.get(KEY_COOKIE)?.takeIf { sapisid(it) != null }

    private val _state = MutableStateFlow(
        if (cookie != null) {
            AccountState(
                signedIn = true,
                name = store.get(KEY_NAME),
                handle = store.get(KEY_HANDLE),
                avatarUrl = store.get(KEY_AVATAR),
            )
        } else {
            AccountState()
        },
    )
    val state: StateFlow<AccountState> = _state.asStateFlow()

    val isSignedIn: Boolean get() = cookie != null

    /** Saves the cookies captured from the sign-in page. False when they hold no usable session. */
    fun signIn(cookies: String): Boolean {
        if (sapisid(cookies) == null) return false
        store.put(KEY_COOKIE, cookies)
        cookie = cookies
        _state.value = AccountState(signedIn = true)
        return true
    }

    fun setProfile(name: String?, handle: String?, avatarUrl: String?) {
        if (cookie == null) return
        store.put(KEY_NAME, name)
        store.put(KEY_HANDLE, handle)
        store.put(KEY_AVATAR, avatarUrl)
        _state.value = AccountState(signedIn = true, name = name, handle = handle, avatarUrl = avatarUrl)
    }

    fun signOut() {
        cookie = null
        store.clear()
        _state.value = AccountState()
    }

    /** Headers that sign a request to [origin], or null when nobody is signed in. */
    fun authHeaders(origin: String, nowSeconds: Long = System.currentTimeMillis() / 1000): Map<String, String>? {
        val cookies = cookie ?: return null
        val id = sapisid(cookies) ?: return null
        return mapOf(
            "Cookie" to cookies,
            "Authorization" to "SAPISIDHASH ${nowSeconds}_${sapisidHash(nowSeconds, id, origin)}",
            "X-Goog-AuthUser" to "0",
            "X-Origin" to origin,
        )
    }

    companion object {
        private const val KEY_COOKIE = "ytm_cookie"
        private const val KEY_NAME = "ytm_name"
        private const val KEY_HANDLE = "ytm_handle"
        private const val KEY_AVATAR = "ytm_avatar"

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
