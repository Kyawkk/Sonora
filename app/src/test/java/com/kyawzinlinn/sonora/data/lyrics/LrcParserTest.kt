package com.kyawzinlinn.sonora.data.lyrics

import org.junit.Assert.assertEquals
import org.junit.Test

class LrcParserTest {

    @Test
    fun `parse extracts sorted timestamps and activeLineIndex tracks position`() {
        val lrc = """
            [00:12.50] Second line
            [00:04.00] First line
            [00:25.120] Third line
        """.trimIndent()

        val lines = LrcParser.parse(lrc)
        assertEquals(3, lines.size)
        assertEquals(4_000L, lines[0].timestampMs)
        assertEquals("First line", lines[0].text)
        assertEquals(12_500L, lines[1].timestampMs)
        assertEquals(25_120L, lines[2].timestampMs)

        assertEquals(-1, LrcParser.activeLineIndex(lines, 1_000L))
        assertEquals(0, LrcParser.activeLineIndex(lines, 4_000L))
        assertEquals(1, LrcParser.activeLineIndex(lines, 15_000L))
        assertEquals(2, LrcParser.activeLineIndex(lines, 30_000L))
    }
}
