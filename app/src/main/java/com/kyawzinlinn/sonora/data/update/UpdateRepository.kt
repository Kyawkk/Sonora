package com.kyawzinlinn.sonora.data.update

import com.kyawzinlinn.sonora.common.runCatchingCancellable
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.SystemClock
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import java.security.MessageDigest
import java.util.concurrent.TimeUnit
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

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var downloadJob: Job? = null
    private val _apkState = MutableStateFlow<ApkDownloadState>(ApkDownloadState.Idle)

    /** In-app APK download progress. Lives here (not in a screen) so it survives closing the sheet. */
    val apkState: StateFlow<ApkDownloadState> = _apkState.asStateFlow()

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
        val result = withContext(Dispatchers.IO) { runCatchingCancellable { fetch() } }
        val now = System.currentTimeMillis()
        result.onSuccess { releases ->
            runCatchingCancellable { cacheFile.writeText(json.encodeToString(ListSerializer(ReleaseInfo.serializer()), releases)) }
            preferences.setLastUpdateCheckMs(now)
            _state.value = _state.value.copy(releases = releases, checking = false, failed = false, checkedAtMs = now)
        }.onFailure {
            _state.value = _state.value.copy(checking = false, failed = true)
        }
    }

    /** Downloads the release APK to the cache, verifying its SHA-256 when the release ships one. */
    fun downloadApk(release: ReleaseInfo) {
        val url = release.apkUrl ?: return
        if (downloadJob?.isActive == true) return
        val version = release.version
        downloadJob = scope.launch {
            val dir = File(context.cacheDir, UPDATE_DIR).apply { mkdirs() }
            dir.listFiles()?.forEach { if (!it.name.contains(version)) it.delete() }
            val target = File(dir, "Sonora-$version.apk")
            val part = File(dir, target.name + ".part")
            try {
                if (target.exists() && release.apkSizeBytes > 0 && target.length() == release.apkSizeBytes) {
                    _apkState.value = ApkDownloadState.Ready(version, target)
                    return@launch
                }
                _apkState.value = ApkDownloadState.Downloading(version, 0L, release.apkSizeBytes)
                // Downloads can take longer than the 25s call limit of the shared client.
                val downloadClient = client.newBuilder().callTimeout(0, TimeUnit.SECONDS).build()
                val digest = MessageDigest.getInstance("SHA-256")
                downloadClient.newCall(Request.Builder().url(url).build()).execute().use { response ->
                    check(response.isSuccessful) { "HTTP ${response.code}" }
                    val body = checkNotNull(response.body)
                    val total = body.contentLength().takeIf { it > 0 } ?: release.apkSizeBytes
                    body.byteStream().use { input ->
                        part.outputStream().buffered().use { out ->
                            val buffer = ByteArray(64 * 1024)
                            var done = 0L
                            var lastEmit = 0L
                            while (true) {
                                ensureActive()
                                val read = input.read(buffer)
                                if (read < 0) break
                                out.write(buffer, 0, read)
                                digest.update(buffer, 0, read)
                                done += read
                                // At most ~8 updates a second: the UI smooths between them.
                                val now = SystemClock.elapsedRealtime()
                                if (now - lastEmit >= 120L) {
                                    lastEmit = now
                                    _apkState.value = ApkDownloadState.Downloading(version, done, total)
                                }
                            }
                            _apkState.value = ApkDownloadState.Downloading(version, done, total.coerceAtLeast(done))
                        }
                    }
                }
                _apkState.value = ApkDownloadState.Verifying(version)
                // A release that lists a checksum must match it (a checksum we can't fetch is a failure).
                val expected = release.checksumUrl?.let { checkNotNull(fetchChecksum(it)) { "Checksum unavailable" } }
                val actual = digest.digest().joinToString("") { "%02x".format(it) }
                check(expected == null || expected.equals(actual, ignoreCase = true)) { "Checksum mismatch" }
                target.delete()
                check(part.renameTo(target)) { "Could not save the update" }
                // Only offer an APK that is this app, signed with the same key as the installed one.
                if (!isSignedLikeThisApp(target)) {
                    target.delete()
                    error("Signature mismatch")
                }
                _apkState.value = ApkDownloadState.Ready(version, target)
            } catch (cancelled: CancellationException) {
                part.delete()
                _apkState.value = ApkDownloadState.Idle
                throw cancelled
            } catch (_: Throwable) {
                part.delete()
                _apkState.value = ApkDownloadState.Failed(version)
            }
        }
    }

    fun cancelDownload() {
        downloadJob?.cancel()
    }

    /** The intent that installs [file]; first asks for "install unknown apps" when it is not allowed yet. */
    fun installIntent(file: File): Intent {
        val canInstall = Build.VERSION.SDK_INT < Build.VERSION_CODES.O ||
            context.packageManager.canRequestPackageInstalls()
        if (!canInstall) {
            return Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        return Intent(Intent.ACTION_VIEW)
            .setDataAndType(uri, "application/vnd.android.package-archive")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    /**
     * True when [apk] is this app's package and shares a signing certificate with the installed
     * app. Android would refuse a differently signed update anyway; this catches it before the
     * user is sent to the installer. Before Android 9 archives don't expose their certificates,
     * so there the check relies on the installer alone.
     */
    @Suppress("DEPRECATION")
    private fun isSignedLikeThisApp(apk: File): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return true
        val pm = context.packageManager
        val flags = android.content.pm.PackageManager.GET_SIGNING_CERTIFICATES
        val archive = pm.getPackageArchiveInfo(apk.absolutePath, flags) ?: return false
        if (archive.packageName != context.packageName) return false
        val installed = runCatchingCancellable { pm.getPackageInfo(context.packageName, flags) }.getOrNull()
            ?: return false
        fun certs(info: android.content.pm.PackageInfo): Set<String> {
            val signing = info.signingInfo ?: return emptySet()
            val sigs = if (signing.hasMultipleSigners()) signing.apkContentsSigners else signing.signingCertificateHistory
            return sigs.orEmpty().map { sig ->
                MessageDigest.getInstance("SHA-256").digest(sig.toByteArray()).joinToString("") { "%02x".format(it) }
            }.toSet()
        }
        val mine = certs(installed)
        return mine.isNotEmpty() && certs(archive).any { it in mine }
    }

    private fun fetchChecksum(url: String): String? = runCatchingCancellable {
        client.newCall(Request.Builder().url(url).build()).execute().use { response ->
            if (!response.isSuccessful) return@use null
            response.body?.string()?.trim()?.split(Regex("\\s+"))?.firstOrNull()?.takeIf { it.length == 64 }
        }
    }.getOrNull()

    private fun restoreCache(checkedAtMs: Long) {
        if (_state.value.releases.isNotEmpty()) return
        val cached = runCatchingCancellable {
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

    private fun installedVersion(): String = runCatchingCancellable {
        context.packageManager.getPackageInfo(context.packageName, 0).versionName
    }.getOrNull().orEmpty().ifBlank { "1.0.0" }

    private companion object {
        const val RELEASES_API = "https://api.github.com/repos/Kyawkk/Sonora/releases?per_page=15"
        const val UPDATE_DIR = "updates"
        const val CACHE_FILE = "releases_cache.json"
        const val CHECK_INTERVAL_MS = 24L * 60 * 60 * 1000
    }
}
