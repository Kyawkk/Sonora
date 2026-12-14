package com.kyawzinlinn.sonora.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import com.kyawzinlinn.sonora.data.update.NoteBlock
import com.kyawzinlinn.sonora.data.update.NoteSpan
import com.kyawzinlinn.sonora.data.update.ReleaseNotesParser

/** GitHub release notes (Markdown) drawn with real headings, bullets, bold, code and tappable links. */
@Composable
fun ReleaseNotesText(
    markdown: String,
    modifier: Modifier = Modifier,
    textColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
) {
    val blocks = remember(markdown) { ReleaseNotesParser.parse(markdown) }
    val accent = MaterialTheme.colorScheme.primary
    val codeBackground = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f)
    val body = MaterialTheme.typography.bodyMedium

    fun styled(spans: List<NoteSpan>): AnnotatedString = buildAnnotatedString {
        for (span in spans) {
            val style = SpanStyle(
                fontWeight = if (span.bold) FontWeight.SemiBold else null,
                fontStyle = if (span.italic) FontStyle.Italic else null,
                fontFamily = if (span.code) FontFamily.Monospace else null,
                fontSize = if (span.code) 0.92.em else androidx.compose.ui.unit.TextUnit.Unspecified,
                background = if (span.code) codeBackground else Color.Unspecified,
            )
            val url = span.url
            if (url != null) {
                withLink(
                    LinkAnnotation.Url(
                        url,
                        TextLinkStyles(SpanStyle(color = accent, textDecoration = TextDecoration.Underline)),
                    ),
                ) { withStyle(style) { append(span.text) } }
            } else {
                withStyle(style) { append(span.text) }
            }
        }
    }

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        blocks.forEachIndexed { index, block ->
            when (block) {
                is NoteBlock.Heading -> Text(
                    text = styled(block.spans),
                    style = if (block.level <= 1) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = accent,
                    modifier = Modifier.padding(top = if (index == 0) 0.dp else 10.dp),
                )
                is NoteBlock.Bullet -> Row(modifier = Modifier.padding(start = (block.depth * 14).dp)) {
                    Text(
                        text = block.marker,
                        style = body,
                        color = if (block.marker == "•") accent else textColor,
                        modifier = Modifier.width(if (block.marker == "•") 16.dp else 24.dp),
                    )
                    Text(text = styled(block.spans), style = body, color = textColor, modifier = Modifier.weight(1f))
                }
                is NoteBlock.Paragraph -> Text(text = styled(block.spans), style = body, color = textColor)
            }
        }
    }
}
