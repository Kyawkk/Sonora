package com.kyawzinlinn.sonora.common

import android.app.LocaleManager
import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import android.os.Build
import android.os.LocaleList
import androidx.annotation.StringRes
import java.util.Locale

/**
 * The app's own language, driven by Settings → Region & language → Language (the same setting
 * also picks YouTube Music's content language).
 *
 * - Android 13+: uses the system per-app language, so Android recreates screens itself and the
 *   choice also shows in system Settings → Apps → Sonora → Language.
 * - Android 12 and older: every Activity (and the Application) wraps its context with the saved
 *   locale; changing it recreates the current Activity.
 */
object AppLocale {
    private const val PREFS = "sonora_locale"
    private const val KEY_TAG = "language_tag"

    /** The saved language tag ("ko", "zh-TW", …), or null for the device language. */
    fun savedTag(context: Context): String? =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_TAG, null)

    /**
     * Applies [tag] (null = device language). Returns true when the caller should recreate the
     * current Activity to show the new language (Android 12 and older only).
     */
    fun apply(context: Context, tag: String?): Boolean {
        val app = context.applicationContext
        val changed = savedTag(app) != tag
        app.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().apply {
            if (tag == null) remove(KEY_TAG) else putString(KEY_TAG, tag)
        }.apply()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val manager = app.getSystemService(LocaleManager::class.java) ?: return false
            val wanted = if (tag == null) LocaleList.getEmptyLocaleList() else LocaleList.forLanguageTags(tag)
            if (manager.applicationLocales != wanted) manager.applicationLocales = wanted
            return false
        }

        val locale = tag?.let(Locale::forLanguageTag) ?: systemLocale()
        Locale.setDefault(locale)
        // Strings read through the application context (messages, notifications) follow too.
        val config = Configuration(app.resources.configuration).apply { setLocale(locale) }
        @Suppress("DEPRECATION")
        app.resources.updateConfiguration(config, app.resources.displayMetrics)
        return changed
    }

    /** Use in attachBaseContext of the Application and every Activity. */
    fun wrap(base: Context): Context {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) return base
        val tag = savedTag(base) ?: return base
        val locale = Locale.forLanguageTag(tag)
        Locale.setDefault(locale)
        val config = Configuration(base.resources.configuration).apply { setLocale(locale) }
        return base.createConfigurationContext(config)
    }

    private fun systemLocale(): Locale = Resources.getSystem().configuration.locales[0]
}

/**
 * Localised text for code that has no Compose context: ViewModel messages, error messages,
 * notifications. Initialised by the Application; returns "" in plain unit tests.
 */
object AppText {
    @Volatile
    private var context: Context? = null

    fun init(context: Context) {
        this.context = context.applicationContext
    }

    fun get(@StringRes id: Int, vararg args: Any): String {
        val ctx = context ?: return ""
        return runCatching {
            if (args.isEmpty()) ctx.getString(id) else ctx.getString(id, *args)
        }.getOrDefault("")
    }
}
