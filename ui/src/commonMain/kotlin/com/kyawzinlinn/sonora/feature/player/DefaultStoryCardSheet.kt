package com.kyawzinlinn.sonora.feature.player

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyawzinlinn.sonora.core.designsystem.component.ArtworkThumbnail
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraSpacing
import com.kyawzinlinn.sonora.ui.components.LocalToaster
import com.kyawzinlinn.sonora.ui.components.SonoraGlassSheet
import kotlinx.coroutines.launch

/**
 * 9:16 TikTok / Instagram Story Card generator shared across Android, Desktop, and iOS.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DefaultStoryCardSheet(params: ShareLyricCardParams) {
    val toaster = LocalToaster.current
    val shareImage = rememberStoryCardShareAction(onResult = toaster)
    val graphicsLayer = rememberGraphicsLayer()
    val scope = rememberCoroutineScope()
    var isCapturing by remember { mutableStateOf(false) }

    val selectedLines = remember(params.allLines, params.initialIndex) {
        if (params.allLines.isEmpty()) {
            emptyList()
        } else {
            val start = params.initialIndex.coerceIn(0, params.allLines.lastIndex)
            val end = (start + 3).coerceAtMost(params.allLines.lastIndex)
            params.allLines.subList(start, end + 1).filter { it.isNotBlank() }
        }
    }

    SonoraGlassSheet(onDismiss = params.onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = SonoraSpacing.lg, vertical = SonoraSpacing.sm),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(SonoraSpacing.md),
        ) {
            Text(
                text = "Story Card (9:16)",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            )

            Box(
                modifier = Modifier
                    .widthIn(max = 240.dp)
                    .fillMaxWidth(0.7f)
                    .aspectRatio(9f / 16f)
                    .clip(RoundedCornerShape(24.dp))
                    .drawWithContent {
                        graphicsLayer.record {
                            this@drawWithContent.drawContent()
                        }
                        drawLayer(graphicsLayer)
                    },
            ) {
                StoryCardArtworkCanvas(
                    trackTitle = params.trackTitle,
                    trackArtist = params.trackArtist,
                    artworkUrl = params.artworkUrl,
                    accentColor = params.accentColor,
                    lyricLines = selectedLines,
                )
            }

            Button(
                onClick = {
                    if (isCapturing) return@Button
                    isCapturing = true
                    scope.launch {
                        runCatching { graphicsLayer.toImageBitmap() }
                            .onSuccess { bitmap ->
                                val slug = params.trackTitle
                                    .lowercase()
                                    .replace(Regex("[^a-z0-9]+"), "-")
                                    .trim('-')
                                    .ifBlank { "sonora-story" }
                                shareImage("$slug-story.png", bitmap)
                            }
                            .onFailure {
                                toaster("Could not render story card.")
                            }
                        isCapturing = false
                    }
                },
                enabled = !isCapturing,
                shape = CircleShape,
                modifier = Modifier.fillMaxWidth().height(48.dp),
            ) {
                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(SonoraSpacing.xs))
                Text(if (isCapturing) "Rendering…" else "Share Story Card")
            }
        }
    }
}

@Composable
private fun StoryCardArtworkCanvas(
    trackTitle: String,
    trackArtist: String,
    artworkUrl: String?,
    accentColor: Color,
    lyricLines: List<String>,
) {
    val bgBrush = Brush.verticalGradient(
        colors = listOf(
            accentColor.copy(alpha = 0.85f),
            Color(0xFF151722),
            Color(0xFF0A0B10),
        ),
    )
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(bgBrush)
            .padding(20.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            ArtworkThumbnail(
                imageUrl = artworkUrl,
                contentDescription = trackTitle,
                size = 44.dp,
                shape = RoundedCornerShape(10.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = trackTitle,
                    color = Color.White,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = trackArtist,
                    color = Color.White.copy(alpha = 0.78f),
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (lyricLines.isNotEmpty()) {
                lyricLines.forEach { line ->
                    Text(
                        text = line,
                        color = Color.White,
                        fontSize = 16.sp,
                        lineHeight = 21.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(18.dp))
                        .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(18.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    ArtworkThumbnail(
                        imageUrl = artworkUrl,
                        contentDescription = trackTitle,
                        size = 180.dp,
                        shape = RoundedCornerShape(18.dp),
                    )
                }
            }
        }

        Surface(
            shape = CircleShape,
            color = Color.White.copy(alpha = 0.14f),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.GraphicEq,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(14.dp),
                )
                Text(
                    text = "SONORA",
                    color = Color.White,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.2.sp,
                    ),
                )
            }
        }
    }
}
