package com.kyawzinlinn.sonora.data.update

/** Turns GitHub release markdown into short plain text that reads well in a Compose Text. */
object ReleaseNotesFormatter {

    private val link = Regex("""\[([^\]]+)]\([^)]*\)""")
    private val bullet = Regex("""^\s*[-*+]\s+""")
    private val heading = Regex("""^\s{0,3}#{1,6}\s*""")

    fun toPlainText(markdown: String): String {
        val lines = markdown.replace("\r\n", "\n").lines().map { raw ->
            var line = raw.trimEnd()
            line = link.replace(line) { it.groupValues[1] }
            line = line.replace("**", "").replace("__", "").replace("`", "")
            when {
                heading.containsMatchIn(line) -> heading.replace(line, "").trim().uppercase()
                bullet.containsMatchIn(line) -> "• " + bullet.replace(line, "")
                else -> line
            }
        }
        // Collapse runs of blank lines and trim the ends.
        val out = StringBuilder()
        var blank = 0
        for (line in lines) {
            if (line.isBlank()) {
                blank++
                if (blank <= 1 && out.isNotEmpty()) out.append('\n')
            } else {
                blank = 0
                out.append(line).append('\n')
            }
        }
        return out.toString().trim()
    }

    /** GitHub fills an empty body with just the tag name; treat that as "no notes". */
    fun hasRealNotes(markdown: String, tag: String): Boolean {
        val text = toPlainText(markdown)
        return text.isNotBlank() && !text.equals(tag.trim(), ignoreCase = true)
    }
}
