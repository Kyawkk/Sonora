package com.kyawzinlinn.sonora.feature.player

import org.junit.Assert.assertEquals
import org.junit.Test

class TimeFormatterTest {

    @Test
    fun `formatDurationMs formats zero, seconds, minutes, and hours`() {
        assertEquals("0:00", formatDurationMs(-500L))
        assertEquals("0:00", formatDurationMs(0L))
        assertEquals("0:09", formatDurationMs(9_000L))
        assertEquals("3:45", formatDurationMs(225_000L))
        assertEquals("1:02:05", formatDurationMs(3_725_000L))
    }
}
