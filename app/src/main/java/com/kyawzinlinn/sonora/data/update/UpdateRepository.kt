package com.kyawzinlinn.sonora.data.update

import android.content.Context
import com.kyawzinlinn.sonora.data.preferences.UserPreferencesRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Looks at the GitHub releases of Sonora. Only a public, read-only request is made and nothing
 * about the user or device is sent. The result is cached on disk so the list also works offline.
 */
@Singleton
class UpdateRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val client: OkHttpClient,
    private val json: Json,
    private val preferences: UserPreferencesRepository,
) {
    private val mutex = Mutex()
    private val cacheFile get() = File(context.filesDir, CACHE_FILE)

    private val _state = MutableStateFlow(UpdateState(currentVersion = installedVersion()))
    val state: StateFlow<UpdateState> = _state.asStateFlow()

    /** Runs the daily check when the user allows it; otherwise only restores the cached list. */
    suspend fun maybeAutoCheck(nowMs: Long = System.currentTimeMillis()) {
        val prefs = preferences.preferences.first()
        restoreCache(prefs.lastUpdateCheckMs)
        if (!prefs.autoCheckUpdates || prefs.offlineMode) return
        if (nowMs - prefs.lastUpdateCheckMs < CHECK_INTERVAL_MS) return
        check()
    }

    /** Fetches the release list now (used by the "Check for updates" button). */
    suspend fun check() = mutex.withLock {
        _state.value = _state.value.copy(checking = true, failed = false)
        val result = withContext(Dispatchers.IO) { runCatching { fetch() } }
        val now = System.currentTimeMillis()
        result.onSuccess { releases ->
            runCatching { cacheFile.writeText(json.encodeToString(ListSerializer(ReleaseInfo.serializer()), releases)) }
            preferences.setLastUpdateCheckMs(now)
            _state.value = _state.value.copy(releases = releases, checking = false, failed = false, checkedAtMs = now)
        }.onFailure {
            _state.value = _state.value.copy(checking = false, failed = true)
        }
    }

    private fun restoreCache(checkedAtMs: Long) {
        if (_state.value.releases.isNotEmpty()) return
        val cached = runCatching {
            json.decodeFromString(ListSerializer(ReleaseInfo.serializer()), cacheFile.readText())
        }.getOrNull() ?: return
        _state.value = _state.value.copy(releases = cached, checkedAtMs = checkedAtMs)
    }

    private fun fetch(): List<ReleaseInfo> {
        val request = Request.Builder()
            .url(RELEASES_API)
            .header("Accept", "application/vnd.github+json")
            .build()
        client.newCall(request).execute().use { response ->
            check(response.isSuccessful) { "GitHub returned ${response.code}" }
            val body = response.body?.string().orEmpty()
            return json.decodeFromString(ListSerializer(GitHubRelease.serializer()), body)
                .mapNotNull { it.toReleaseInfo() }
                .sortedWith { a, b -> Semver.compare(b.version, a.version) }
        }
    }

    private fun installedVersion(): String = runCatching {
        context.packageManager.getPackageInfo(context.packageName, 0).versionName
    }.getOrNull().orEmpty().ifBlank { "1.0.0" }

    private companion object {
        const val RELEASES_API = "https://api.github.com/repos/Kyawkk/Sonora/releases?per_page=15"
        const val CACHE_FILE = "releases_cache.json"
        const val CHECK_INTERVAL_MS = 24L * 60 * 60 * 1000
    }
}
