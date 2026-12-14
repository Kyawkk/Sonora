package com.kyawzinlinn.sonora.data.network

import com.kyawzinlinn.sonora.common.runCatchingCancellable
import com.kyawzinlinn.sonora.data.preferences.UserPreferencesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import android.content.Context
import android.telephony.TelephonyManager
import dagger.hilt.android.qualifiers.ApplicationContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Language (hl) and region (gl) sent to YouTube Music, so charts, moods & genres and
 * recommendations match where the listener actually is instead of always the US in English.
 *
 * Region comes from the mobile network / SIM first (a phone set to English in Vietnam should
 * still get Vietnamese charts), then the device locale, then "US".
 *
 * Both can be overridden in Settings → Region & language.
 */
@Singleton
class InnerTubeClientLocale @Inject constructor(
    @ApplicationContext private val context: Context,
    private val preferencesRepository: UserPreferencesRepository? = null,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile private var regionOverride: String? = null
    @Volatile private var languageOverride: String? = null
    @Volatile private var overridesLoaded = preferencesRepository == null

    init {
        preferencesRepository?.let { repo ->
            scope.launch {
                repo.preferences.collect { prefs ->
                    regionOverride = prefs.contentRegion
                    languageOverride = prefs.contentLanguage
                    overridesLoaded = true
                }
            }
        }
    }

    /** The very first request can race the collector above; read the saved choice directly once. */
    private fun ensureOverridesLoaded() {
        if (overridesLoaded) return
        val repo = preferencesRepository ?: return
        // Never block the main thread (it caused a visible stutter); the collector fills the
        // values in moments later. Network requests run on background threads, where a short
        // wait is fine.
        if (android.os.Looper.myLooper() == android.os.Looper.getMainLooper()) return
        runCatchingCancellable {
            val prefs = runBlocking(Dispatchers.IO) { withTimeoutOrNull(500) { repo.preferences.first() } }
            if (prefs != null && !overridesLoaded) {
                regionOverride = prefs.contentRegion
                languageOverride = prefs.contentLanguage
                overridesLoaded = true
            }
        }
    }

    private val detectedRegion: String by lazy { detectRegion(context) }

    val hl: String
        get() {
            ensureOverridesLoaded()
            return languageOverride ?: languageTag(Locale.getDefault())
        }

    val gl: String
        get() {
            ensureOverridesLoaded()
            return regionOverride ?: detectedRegion
        }

    /** The region YouTube Music would get without an override (shown as "Automatic (VN)"). */
    val automaticRegion: String get() = detectedRegion

    companion object {
        /** Fallback when no context is available (e.g. unit tests). */
        fun defaultHl(): String = languageTag(Locale.getDefault())

        fun defaultGl(): String = Locale.getDefault().country.uppercase().takeIf { it.length == 2 } ?: "US"

        /**
         * YouTube uses plain language codes ("vi", "my", "en"), plus a region for a few languages
         * whose variants differ ("zh-TW", "pt-BR", "en-GB").
         */
        internal fun languageTag(locale: Locale): String {
            // Android still reports a few legacy ISO codes that YouTube rejects with HTTP 400.
            val language = when (val code = locale.language.lowercase()) {
                "", "und" -> "en"
                "in" -> "id"
                "iw" -> "he"
                "ji" -> "yi"
                else -> code
            }
            val country = locale.country
            return if (language in REGIONAL_LANGUAGES && country.isNotBlank()) "$language-$country" else language
        }

        private fun detectRegion(context: Context): String {
            val telephony = context.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager
            val fromNetwork = runCatchingCancellable { telephony?.networkCountryIso }.getOrNull()
            val fromSim = runCatchingCancellable { telephony?.simCountryIso }.getOrNull()
            return listOf(fromNetwork, fromSim, Locale.getDefault().country)
                .firstOrNull { !it.isNullOrBlank() && it.length == 2 }
                ?.uppercase()
                ?: "US"
        }

        private val REGIONAL_LANGUAGES = setOf("zh", "pt", "en", "es", "fr")

        /**
         * WEB_REMIX client version. YouTube Music's own web client is "1.<yyyyMMdd>.01.00"; using a
         * recent date (yesterday, UTC) keeps us from being rejected as an outdated client, without
         * a hard-coded string that silently goes stale.
         */
        fun webRemixClientVersion(now: Long = System.currentTimeMillis()): String {
            val format = SimpleDateFormat("yyyyMMdd", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }
            return "1.${format.format(Date(now - ONE_DAY_MS))}.01.00"
        }

        private const val ONE_DAY_MS = 24L * 60 * 60 * 1000
    }
}
