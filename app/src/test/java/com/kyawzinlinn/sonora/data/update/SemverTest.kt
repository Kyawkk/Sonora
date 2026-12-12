package com.kyawzinlinn.sonora.data.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SemverTest {

    @Test
    fun `newer patch, minor and major versions are detected`() {
        assertTrue(Semver.isNewer("v1.0.1", "1.0.0"))
        assertTrue(Semver.isNewer("1.1.0", "1.0.9"))
        assertTrue(Semver.isNewer("2.0.0", "1.99.99"))
    }

    @Test
    fun `same or older versions are not updates`() {
        assertFalse(Semver.isNewer("v1.0.0", "1.0.0"))
        assertFalse(Semver.isNewer("1.0.0", "1.0.1"))
        assertFalse(Semver.isNewer("1.9.0", "1.10.0"))
    }

    @Test
    fun `missing parts count as zero`() {
        assertEquals(0, Semver.compare("1.2", "1.2.0"))
    }

    @Test
    fun `pre-release is older than its final release`() {
        assertTrue(Semver.compare("1.0.0-beta", "1.0.0") < 0)
        assertTrue(Semver.isNewer("1.0.1-beta", "1.0.0"))
    }

    @Test
    fun `garbage tags never count as updates`() {
        assertFalse(Semver.isNewer("nightly", "1.0.0"))
        assertFalse(Semver.isNewer("", "1.0.0"))
    }

    @Test
    fun `normalize strips the v prefix`() {
        assertEquals("1.0.1", Semver.normalize("v1.0.1"))
        assertEquals("1.0.1", Semver.normalize(" V1.0.1 "))
    }
}
