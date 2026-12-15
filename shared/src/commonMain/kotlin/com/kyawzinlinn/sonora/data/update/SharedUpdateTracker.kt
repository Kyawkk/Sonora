package com.kyawzinlinn.sonora.data.update

import com.kyawzinlinn.sonora.common.currentTimeMillis
import com.kyawzinlinn.sonora.common.runCatchingCancellable
import com.kyawzinlinn.sonora.data.network.HttpRequest
import com.kyawzinlinn.sonora.data.network.HttpTransport
import com.kyawzinlinn.sonora.data.preferences.UserPreferencesRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

/** One published release, as Desktop and iOS show it. */
data class ReleaseSummary(
    val tag: String,
    val version: String,
    val title: String,
    val notes: String,
    val pageUrl: String,
    /** A download for this platform's installer when the release has one; otherwise the page is opened. */
    val downloadUrl: String?,
    val prerelease: Boolean,
)

data class SharedUpdateState(
    val currentVersion: String = "",
    val releases: List<ReleaseSummary> = emptyList(),
    val checking: Boolean = false,
    val failed: Boolean = false,
    val checkedAtMs: Long = 0L,
) {
    val latest: ReleaseSummary? get() = releases.firstOrNull { !it.prerelease }
    val updateAvailable: Boolean
        get() = latest?.let { Semver.isNewer(it.version, currentVersion) } == true
}

/** File endings of this platform's installer on a release page, best match first. */
expect fun updateAssetExtensions(): List<String>

@Serializable
private data class GhAsset(
    val name: String = "",
    @SerialName("browser_download_url") val url: String = "",
)

@Serializable
private data class GhRelease(
    @SerialName("tag_name") val tagName: String = "",
    val name: String? = null,
    val body: String? = null,
    val draft: Boolean = false,
    val prerelease: Boolean = false,
    @SerialName("html_url") val htmlUrl: String = "",
    val assets: List<GhAsset> = emptyList(),
)

/**
 * Looks at the public GitHub releases of Sonora (read-only; nothing about the user or device is
 * sent). Android has its own installer-aware version of this; Desktop and iOS use this one and
 * hand the user to the release download.
 */
class SharedUpdateTracker(
    private val transport: HttpTransport,
    private val json: Json,
    private val preferences: UserPreferencesRepository,
    currentVersion: String,
) {
    private val mutex = Mutex()
    private val _state = MutableStateFlow(SharedUpdateState(currentVersion = currentVersion))
    val state: StateFlow<SharedUpdateState> = _state.asStateFlow()

    /** Once a day, and only when the user allows it. */
    suspend fun maybeAutoCheck() {
        val prefs = preferences.preferences.first()
        if (!prefs.autoCheckUpdates || prefs.offlineMode) return
        if (currentTimeMillis() - prefs.lastUpdateCheckMs < DAY_MS) return
        check()
    }

    suspend fun check() = mutex.withLock {
        _state.value = _state.value.copy(checking = true, failed = false)
        val result = runCatchingCancellable { fetch() }
        result.onSuccess { releases ->
            val now = currentTimeMillis()
            preferences.setLastUpdateCheckMs(now)
            _state.value = _state.value.copy(releases = releases, checking = false, failed = false, checkedAtMs = now)
        }.onFailure {
            _state.value = _state.value.copy(checking = false, failed = true)
        }
    }

    private suspend fun fetch(): List<ReleaseSummary> {
        val response = transport.execute(
            HttpRequest(
                url = RELEASES_API,
                headers = mapOf("Accept" to "application/vnd.github+json"),
            ),
        )
        check(response.isSuccessful) { "HTTP ${response.code}" }
        val extensions = updateAssetExtensions()
        return json.decodeFromString(ListSerializer(GhRelease.serializer()), response.body)
            .filter { !it.draft && it.tagName.isNotBlank() }
            .map { release ->
                val asset = extensions.firstNotNullOfOrNull { ext ->
                    release.assets.firstOrNull { it.name.endsWith(ext, ignoreCase = true) }
                }
                ReleaseSummary(
                    tag = release.tagName,
                    version = Semver.normalize(release.tagName),
                    title = release.name?.takeIf { it.isNotBlank() } ?: release.tagName,
                    notes = release.body.orEmpty(),
                    pageUrl = release.htmlUrl,
                    downloadUrl = asset?.url?.takeIf { it.isNotBlank() },
                    prerelease = release.prerelease,
                )
            }
    }

    private companion object {
        const val RELEASES_API = "https://api.github.com/repos/Kyawkk/Sonora/releases?per_page=15"
        const val DAY_MS = 24L * 60 * 60 * 1000
    }
}
