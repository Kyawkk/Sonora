package com.kyawzinlinn.sonora.playback

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class BiquadEqualizerTest {
    @Test
    fun `flat preset leaves samples unchanged`() {
        val eq = BiquadEqualizer(sampleRate = 48000)
        eq.updatePreset(DesktopEqPreset.FLAT)
        val input = 0.42f
        assertEquals(input, eq.process(input, 0), 0.0001f)
    }

    @Test
    fun `bass boost amplifies low frequency signal and stays bounded`() {
        val eq = BiquadEqualizer(sampleRate = 48000)
        eq.updatePreset(DesktopEqPreset.BASS_BOOST)
        var peak = 0f
        for (i in 0 until 4000) {
            val s = kotlin.math.sin(2.0 * kotlin.math.PI * 60.0 * i / 48000.0).toFloat() * 0.4f
            val out = eq.process(s, 0)
            assertTrue(out in -1f..1f)
            if (i > 1000) peak = maxOf(peak, abs(out))
        }
        assertTrue("Expected 60Hz boost > 0.4, got $peak", peak > 0.55f)
    }
}
