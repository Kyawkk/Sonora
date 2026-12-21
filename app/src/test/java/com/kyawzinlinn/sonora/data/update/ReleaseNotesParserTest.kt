package com.kyawzinlinn.sonora.data.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReleaseNotesParserTest {

    @Test
    fun `headings bullets and paragraphs become blocks`() {
        val blocks = ReleaseNotesParser.parse(
            "## What's new\n\n- First **bold** thing\n  - nested\n1. Step one\nPlain line\n---\n",
        )
        assertEquals(5, blocks.size)
        assertEquals(NoteBlock.Heading(2, listOf(NoteSpan("What's new"))), blocks[0])
        val first = blocks[1] as NoteBlock.Bullet
        assertEquals("•", first.marker)
        assertEquals(0, first.depth)
        assertEquals(listOf(NoteSpan("First "), NoteSpan("bold", bold = true), NoteSpan(" thing")), first.spans)
        assertEquals(1, (blocks[2] as NoteBlock.Bullet).depth)
        assertEquals("1.", (blocks[3] as NoteBlock.Bullet).marker)
        assertTrue(blocks[4] is NoteBlock.Paragraph)
    }

    @Test
    fun `inline code italic and links`() {
        val spans = ReleaseNotesParser.inline("Use `adb` and *care*, see [docs](https://example.com/x) or https://example.org.")
        assertEquals(NoteSpan("adb", code = true), spans[1])
        assertEquals(NoteSpan("care", italic = true), spans[3])
        assertEquals(NoteSpan("docs", url = "https://example.com/x"), spans[5])
        assertEquals(NoteSpan("https://example.org", url = "https://example.org"), spans[7])
    }

    @Test
    fun `only web links become tappable`() {
        val spans = ReleaseNotesParser.inline("[bad](javascript:alert(1)) text")
        assertNull(spans.first().url)
    }

    @Test
    fun `blank input gives no blocks`() {
        assertTrue(ReleaseNotesParser.parse("\n \n---\n").isEmpty())
    }

    @Test
    fun `markdown tables and code blocks become structured blocks`() {
        val md = """
            ## Downloads
            | Platform | File |
            |---|---|
            | Android | `Sonora-1.0.4.apk` |
            | iOS | `Sonora-1.0.4.ipa` |

            ```sh
            ./gradlew :desktopApp:run
            ```
        """.trimIndent()
        val blocks = ReleaseNotesParser.parse(md)
        assertEquals(3, blocks.size)
        assertTrue(blocks[0] is NoteBlock.Heading)
        val table = blocks[1] as NoteBlock.Table
        assertEquals(listOf(listOf(NoteSpan("Platform")), listOf(NoteSpan("File"))), table.headers)
        assertEquals(2, table.rows.size)
        assertEquals(listOf(NoteSpan("Sonora-1.0.4.apk", code = true)), table.rows[0][1])
        val code = blocks[2] as NoteBlock.CodeBlock
        assertEquals("./gradlew :desktopApp:run", code.code)
    }
}
