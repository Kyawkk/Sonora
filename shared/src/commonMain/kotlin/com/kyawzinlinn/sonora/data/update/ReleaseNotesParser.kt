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
    data class Table(val headers: List<List<NoteSpan>>, val rows: List<List<List<NoteSpan>>>) : NoteBlock
    data class CodeBlock(val code: String) : NoteBlock
}

/**
 * Reads the subset of Markdown that GitHub release notes use (headings, bullets, numbered lists,
 * tables, fenced code blocks, bold, italic, `code`, links and bare URLs) into styled blocks.
 */
object ReleaseNotesParser {

    private val headingRe = Regex("""^\s{0,3}(#{1,6})\s+(.*?)(?:\s+#+)?\s*$""")
    private val bulletRe = Regex("""^(\s*)[-*+]\s+(.*)$""")
    private val numberedRe = Regex("""^(\s*)(\d{1,3})[.)]\s+(.*)$""")
    private val ruleRe = Regex("""^\s*([-*_])(\s*\1){2,}\s*$""")
    private val tableSepRe = Regex("""^\s*\|?\s*:?-{2,}:?\s*(\|\s*:?-{2,}:?\s*)+\|?\s*$""")
    private val inlineRe = Regex(
        """\*\*(.+?)\*\*|__(.+?)__|`([^`]+)`|\[([^\]]+)]\(([^)\s]+)\)|(https?://[^\s)<>]+)|\*([^*\s][^*]*?)\*""",
    )

    fun parse(markdown: String): List<NoteBlock> {
        val blocks = mutableListOf<NoteBlock>()
        val lines = markdown.replace("\r\n", "\n").lines()
        var i = 0
        while (i < lines.size) {
            val raw = lines[i].trimEnd()
            val trimmedStart = raw.trimStart()

            if (trimmedStart.startsWith("```")) {
                val codeLines = mutableListOf<String>()
                i++
                while (i < lines.size && !lines[i].trimStart().startsWith("```")) {
                    codeLines += lines[i]
                    i++
                }
                if (i < lines.size) i++
                val code = codeLines.joinToString("\n").trimEnd()
                if (code.isNotEmpty()) blocks += NoteBlock.CodeBlock(code)
                continue
            }

            if (isTableStart(lines, i)) {
                val headers = splitTableCells(lines[i]).map(::inline)
                i += 2 // skip header + separator
                val rows = mutableListOf<List<List<NoteSpan>>>()
                while (i < lines.size) {
                    val rowLine = lines[i].trim()
                    if (!rowLine.contains('|') || rowLine.isBlank()) break
                    if (!tableSepRe.matches(rowLine)) {
                        rows += splitTableCells(rowLine).map(::inline)
                    }
                    i++
                }
                blocks += NoteBlock.Table(headers = headers, rows = rows)
                continue
            }

            // Block quotes read as ordinary lines.
            val line = if (trimmedStart.startsWith(">")) trimmedStart.removePrefix(">").trimStart() else raw
            if (line.isBlank() || ruleRe.matches(line)) {
                i++
                continue
            }
            headingRe.matchEntire(line)?.let { m ->
                blocks += NoteBlock.Heading(m.groupValues[1].length, inline(m.groupValues[2]))
                i++
                continue
            }
            bulletRe.matchEntire(line)?.let { m ->
                blocks += NoteBlock.Bullet("•", depth(m.groupValues[1]), inline(m.groupValues[2]))
                i++
                continue
            }
            numberedRe.matchEntire(line)?.let { m ->
                blocks += NoteBlock.Bullet(m.groupValues[2] + ".", depth(m.groupValues[1]), inline(m.groupValues[3]))
                i++
                continue
            }
            blocks += NoteBlock.Paragraph(inline(line.trim()))
            i++
        }
        return blocks
    }

    private fun isTableStart(lines: List<String>, index: Int): Boolean {
        if (index + 1 >= lines.size) return false
        val header = lines[index].trim()
        val sep = lines[index + 1].trim()
        return header.contains('|') && tableSepRe.matches(sep)
    }

    private fun splitTableCells(line: String): List<String> =
        line.trim().trim('|').split('|').map { it.trim() }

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
