package com.kyawzinlinn.sonora.data.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateStateTest {

    private fun release(version: String, pre: Boolean = false, draft: Boolean = false) = GitHubRelease(
        tagName = "v$version",
        body = "notes",
        draft = draft,
        prerelease = pre,
        htmlUrl = "https://github.com/Kyawkk/Sonora/releases/tag/v$version",
        assets = listOf(GitHubAsset("app-release.apk", "https://example.com/app-release.apk", 1234L)),
    )

    @Test
    fun `drafts are dropped and the apk asset is picked`() {
        assertNull(release("1.0.2", draft = true).toReleaseInfo())
        val info = release("1.0.1").toReleaseInfo()!!
        assertEquals("1.0.1", info.version)
        assertEquals("https://example.com/app-release.apk", info.apkUrl)
        assertEquals(1234L, info.apkSizeBytes)
    }

    @Test
    fun `latest ignores pre-releases`() {
        val state = UpdateState(
            currentVersion = "1.0.0",
            releases = listOf(release("1.1.0-beta", pre = true), release("1.0.1")).mapNotNull { it.toReleaseInfo() },
        )
        assertEquals("1.0.1", state.latest?.version)
        assertTrue(state.updateAvailable)
    }

    @Test
    fun `no update when installed version is the latest`() {
        val state = UpdateState(
            currentVersion = "1.0.1",
            releases = listOfNotNull(release("1.0.1").toReleaseInfo()),
        )
        assertFalse(state.updateAvailable)
    }
}

class ApkDownloadStateTest {
    @org.junit.Test
    fun `fraction is clamped and unknown size is negative`() {
        org.junit.Assert.assertEquals(0.5f, ApkDownloadState.Downloading("1.0.1", 50, 100).fraction, 0.001f)
        org.junit.Assert.assertEquals(1f, ApkDownloadState.Downloading("1.0.1", 150, 100).fraction, 0.001f)
        org.junit.Assert.assertTrue(ApkDownloadState.Downloading("1.0.1", 10, 0).fraction < 0f)
    }

    @org.junit.Test
    fun `checksum asset is picked up from the release`() {
        val release = GitHubRelease(
            tagName = "v1.0.2",
            assets = listOf(
                GitHubAsset("Sonora-1.0.2.apk", "https://x/a.apk", 10),
                GitHubAsset("Sonora-1.0.2.apk.sha256", "https://x/a.sha256", 1),
            ),
        ).toReleaseInfo()!!
        org.junit.Assert.assertEquals("https://x/a.apk", release.apkUrl)
        org.junit.Assert.assertEquals("https://x/a.sha256", release.checksumUrl)
    }
}
