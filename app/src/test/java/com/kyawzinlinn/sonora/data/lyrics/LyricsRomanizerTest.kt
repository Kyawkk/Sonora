package com.kyawzinlinn.sonora.data.lyrics

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LyricsRomanizerTest {
    @Test
    fun `detects hangul and kana scripts`() {
        assertTrue(LyricsRomanizer.hasRomanizableScript("사랑해"))
        assertTrue(LyricsRomanizer.hasRomanizableScript("ありがとう"))
        assertTrue(LyricsRomanizer.hasRomanizableScript("カタカナ"))
        assertFalse(LyricsRomanizer.hasRomanizableScript("Hello World"))
    }

    @Test
    fun `romanizes korean hangul and japanese kana`() {
        assertEquals("saranghae", LyricsRomanizer.romanize("사랑해"))
        assertEquals("arigatou", LyricsRomanizer.romanize("ありがとう"))
        assertEquals("tokyo", LyricsRomanizer.romanize("とうきょう").replace("ou", "o"))
    }
}
