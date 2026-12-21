package com.kyawzinlinn.sonora.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import coil3.request.crossfade
import coil3.size.Scale
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraIconSize
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraShapes

private val GOOGLE_ARTWORK_SIZE_REGEX = Regex("""=w\d+-h\d+[^/\s]*|=s\d+[^/\s]*""")
private val YTIMG_VIDEO_ID_REGEX = Regex("""ytimg\.com/vi(?:_webp)?/([^/?#]+)""")

private fun buildArtworkCandidates(imageUrl: String, targetPx: Int): List<String> {
    if (imageUrl.contains("googleusercontent.com") || imageUrl.contains("ggpht.com")) {
        val targetSize = when {
            targetPx >= 500 -> 1200
            targetPx >= 200 -> 720
            else -> 400
        }
        val upgraded = if (GOOGLE_ARTWORK_SIZE_REGEX.containsMatchIn(imageUrl)) {
            imageUrl.replace(GOOGLE_ARTWORK_SIZE_REGEX, "=w$targetSize-h$targetSize-l95-rj")
        } else {
            "$imageUrl=w$targetSize-h$targetSize-l95-rj"
        }
        return if (upgraded == imageUrl) listOf(imageUrl) else listOf(upgraded, imageUrl)
    }

    val ytVideoId = YTIMG_VIDEO_ID_REGEX.find(imageUrl)?.groupValues?.getOrNull(1)
    if (ytVideoId != null) {
        val preferred = if (targetPx >= 240) {
            "https://i.ytimg.com/vi/$ytVideoId/maxresdefault.jpg"
        } else {
            "https://i.ytimg.com/vi/$ytVideoId/mqdefault.jpg"
        }
        return buildList {
            add(preferred)
            if (imageUrl != preferred) add(imageUrl)
        }
    }

    return listOf(imageUrl)
}

private fun isLetterboxedYtimgFallback(url: String): Boolean =
    url.contains("ytimg.com/vi") &&
        (url.contains("/hqdefault.") || url.contains("/sddefault.") || url.contains("/default."))

@Composable
fun ArtworkThumbnail(
    imageUrl: String?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    size: Dp = SonoraIconSize.artworkMedium,
    shape: Shape = SonoraShapes.small,
) {
    val context = LocalPlatformContext.current
    val sizePx = with(LocalDensity.current) { size.roundToPx().coerceAtLeast(1) }

    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh),
        contentAlignment = Alignment.Center,
    ) {
        if (imageUrl.isNullOrBlank()) {
            FallbackArtworkIcon(size = size)
        } else {
            val candidates = remember(imageUrl, sizePx) { buildArtworkCandidates(imageUrl, sizePx) }
            var candidateIndex by remember(imageUrl, sizePx) { mutableIntStateOf(0) }
            val activeUrl = candidates.getOrNull(candidateIndex)
            if (activeUrl == null) {
                FallbackArtworkIcon(size = size)
            } else {
                val cropLetterbox = remember(activeUrl) { isLetterboxedYtimgFallback(activeUrl) }
                val request = remember(activeUrl, sizePx) {
                    ImageRequest.Builder(context)
                        .data(activeUrl)
                        .size(sizePx)
                        .scale(Scale.FILL)
                        .crossfade(150)
                        .build()
                }
                AsyncImage(
                    model = request,
                    contentDescription = contentDescription,
                    contentScale = ContentScale.Crop,
                    onError = {
                        if (candidateIndex + 1 < candidates.size) {
                            candidateIndex += 1
                        }
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .then(
                            if (cropLetterbox) {
                                Modifier.graphicsLayer {
                                    // 4:3 hqdefault/sddefault thumbnails bake 45px black bars top/bottom.
                                    scaleX = 1.35f
                                    scaleY = 1.35f
                                }
                            } else {
                                Modifier
                            },
                        ),
                )
            }
        }
    }
}

@Composable
private fun FallbackArtworkIcon(size: Dp) {
    Icon(
        imageVector = Icons.Rounded.MusicNote,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size((size * 0.42f).coerceAtLeast(SonoraIconSize.small)),
    )
}
