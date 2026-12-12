package com.kyawzinlinn.sonora.data.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReleaseNotesFormatterTest {

    @Test
    fun `headings bullets bold and links become plain text`() {
        val md = "## What's new\n\n- **Faster** search\n* See [the docs](https://x.y) and `code`\n"
        assertEquals(
            "WHAT'S NEW\n\n• Faster search\n• See the docs and code",
            ReleaseNotesFormatter.toPlainText(md),
        )
    }

    @Test
    fun `blank lines are collapsed`() {
        assertEquals("a\n\nb", ReleaseNotesFormatter.toPlainText("a\n\n\n\n\nb"))
    }

    @Test
    fun `a body that only repeats the tag is not real notes`() {
        assertFalse(ReleaseNotesFormatter.hasRealNotes("v1.0.0", "v1.0.0"))
        assertFalse(ReleaseNotesFormatter.hasRealNotes("", "v1.0.0"))
        assertTrue(ReleaseNotesFormatter.hasRealNotes("- Fixed a crash", "v1.0.1"))
    }
}
