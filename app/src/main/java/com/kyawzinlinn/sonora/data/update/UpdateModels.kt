package com.kyawzinlinn.sonora.data.update

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** One published Sonora release, ready for the UI. */
@Serializable
data class ReleaseInfo(
    val tag: String,
    val version: String,
    val title: String,
    val notes: String,
    val publishedAt: String,
    val pageUrl: String,
    val apkUrl: String? = null,
    val apkSizeBytes: Long = 0L,
    val prerelease: Boolean = false,
)

data class UpdateState(
    val currentVersion: String = "",
    val releases: List<ReleaseInfo> = emptyList(),
    val checking: Boolean = false,
    val failed: Boolean = false,
    val checkedAtMs: Long = 0L,
) {
    /** Newest stable release. */
    val latest: ReleaseInfo? get() = releases.firstOrNull { !it.prerelease }

    val updateAvailable: Boolean
        get() = latest?.let { Semver.isNewer(it.version, currentVersion) } == true
}

@Serializable
internal data class GitHubAsset(
    val name: String = "",
    @SerialName("browser_download_url") val browserDownloadUrl: String = "",
    val size: Long = 0L,
)

@Serializable
internal data class GitHubRelease(
    @SerialName("tag_name") val tagName: String = "",
    val name: String? = null,
    val body: String? = null,
    val draft: Boolean = false,
    val prerelease: Boolean = false,
    @SerialName("published_at") val publishedAt: String? = null,
    @SerialName("html_url") val htmlUrl: String = "",
    val assets: List<GitHubAsset> = emptyList(),
)

internal fun GitHubRelease.toReleaseInfo(): ReleaseInfo? {
    if (draft || tagName.isBlank()) return null
    val apk = assets.firstOrNull { it.name.endsWith(".apk", ignoreCase = true) }
    return ReleaseInfo(
        tag = tagName,
        version = Semver.normalize(tagName),
        title = name?.takeIf { it.isNotBlank() } ?: tagName,
        notes = body.orEmpty(),
        publishedAt = publishedAt.orEmpty(),
        pageUrl = htmlUrl,
        apkUrl = apk?.browserDownloadUrl?.takeIf { it.isNotBlank() },
        apkSizeBytes = apk?.size ?: 0L,
        prerelease = prerelease,
    )
}
