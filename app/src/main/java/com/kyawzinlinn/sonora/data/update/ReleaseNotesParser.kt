package com.kyawzinlinn.sonora.data.update

/** One run of text in a release note line, with the inline style it carries. */
data class NoteSpan(
    val text: String,
    val bold: Boolean = false,
    val italic: Boolean = false,
    val code: Boolean = false,
    val url: String? = null,
)

sealed interface NoteBlock {
    data class Heading(val level: Int, val spans: List<NoteSpan>) : NoteBlock
    /** [marker] is "•" or the list number ("1."); [depth] is the nesting level (0 = top). */
    data class Bullet(val marker: String, val depth: Int, val spans: List<NoteSpan>) : NoteBlock
    data class Paragraph(val spans: List<NoteSpan>) : NoteBlock
}

/**
 * Reads the small part of Markdown that GitHub release notes use (headings, bullets, numbered
 * lists, bold, italic, `code`, links and bare URLs) into blocks the app can style itself.
 */
object ReleaseNotesParser {

    private val headingRe = Regex("""^\s{0,3}(#{1,6})\s+(.*?)(?:\s+#+)?\s*$""")
    private val bulletRe = Regex("""^(\s*)[-*+]\s+(.*)$""")
    private val numberedRe = Regex("""^(\s*)(\d{1,3})[.)]\s+(.*)$""")
    private val ruleRe = Regex("""^\s*([-*_])(\s*\1){2,}\s*$""")
    private val inlineRe = Regex(
        """\*\*(.+?)\*\*|__(.+?)__|`([^`]+)`|\[([^\]]+)]\(([^)\s]+)\)|(https?://[^\s)<>]+)|\*([^*\s][^*]*?)\*""",
    )

    fun parse(markdown: String): List<NoteBlock> {
        val blocks = mutableListOf<NoteBlock>()
        for (raw in markdown.replace("\r\n", "\n").lines()) {
            val trimmed = raw.trimEnd()
            // Block quotes read as ordinary lines.
            val line = if (trimmed.trimStart().startsWith(">")) trimmed.trimStart().removePrefix(">").trimStart() else trimmed
            if (line.isBlank() || ruleRe.matches(line)) continue
            headingRe.matchEntire(line)?.let { m ->
                blocks += NoteBlock.Heading(m.groupValues[1].length, inline(m.groupValues[2]))
                continue
            }
            bulletRe.matchEntire(line)?.let { m ->
                blocks += NoteBlock.Bullet("•", depth(m.groupValues[1]), inline(m.groupValues[2]))
                continue
            }
            numberedRe.matchEntire(line)?.let { m ->
                blocks += NoteBlock.Bullet(m.groupValues[2] + ".", depth(m.groupValues[1]), inline(m.groupValues[3]))
                continue
            }
            blocks += NoteBlock.Paragraph(inline(line.trim()))
        }
        return blocks
    }

    private fun depth(indent: String): Int = (indent.replace("\t", "    ").length / 2).coerceAtMost(3)

    fun inline(text: String): List<NoteSpan> {
        val spans = mutableListOf<NoteSpan>()
        var last = 0
        for (m in inlineRe.findAll(text)) {
            if (m.range.first > last) spans += NoteSpan(text.substring(last, m.range.first))
            val g = m.groupValues
            spans += when {
                g[1].isNotEmpty() -> NoteSpan(g[1], bold = true)
                g[2].isNotEmpty() -> NoteSpan(g[2], bold = true)
                g[3].isNotEmpty() -> NoteSpan(g[3], code = true)
                g[4].isNotEmpty() -> NoteSpan(g[4], url = safeUrl(g[5]))
                g[6].isNotEmpty() -> g[6].trimEnd('.', ',', ';').let { url ->
                    last = m.range.first + url.length // trailing punctuation stays ordinary text
                    NoteSpan(url, url = safeUrl(url))
                }
                else -> NoteSpan(g[7], italic = true)
            }
            if (g[6].isEmpty()) last = m.range.last + 1
        }
        if (last < text.length) spans += NoteSpan(text.substring(last))
        return spans.filter { it.text.isNotEmpty() }
    }

    /** Only web links are made tappable. */
    private fun safeUrl(url: String): String? =
        url.takeIf { it.startsWith("https://", ignoreCase = true) || it.startsWith("http://", ignoreCase = true) }
}
