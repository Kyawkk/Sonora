package com.kyawzinlinn.sonora.common

import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class DiagnosticLogTest {
    @Before
    fun setUp() {
        DiagnosticLog.clear()
    }

    @After
    fun tearDown() {
        DiagnosticLog.clear()
    }

    @Test
    fun `redacts sensitive query parameters and tokens`() {
        DiagnosticLog.record(
            tag = "Sonora.Playback",
            message = "Failed url https://example.com/videoplayback?itag=250&sig=SECRET123&lsig=ANOTHER&token=abc&ip=1.2.3.4",
        )
        val dump = DiagnosticLog.dump()
        assertFalse(dump.contains("SECRET123"))
        assertFalse(dump.contains("ANOTHER"))
        assertFalse(dump.contains("abc"))
        assertFalse(dump.contains("1.2.3.4"))
        assertTrue(dump.contains("sig=<redacted>"))
        assertTrue(dump.contains("lsig=<redacted>"))
        assertTrue(dump.contains("token=<redacted>"))
        assertTrue(dump.contains("ip=<redacted>"))
    }

    @Test
    fun `keeps only newest 120 entries in ring buffer`() {
        for (i in 1..150) {
            DiagnosticLog.record("Sonora.Test", "entry-$i")
        }
        val lines = DiagnosticLog.dump().lines()
        assertTrue(lines.size == 120)
        assertFalse(lines.any { it.contains("entry-1 ") || it.endsWith("entry-1") })
        assertTrue(lines.first().endsWith("entry-31"))
        assertTrue(lines.last().endsWith("entry-150"))
    }
}
