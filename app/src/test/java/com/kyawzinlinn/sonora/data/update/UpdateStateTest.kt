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
