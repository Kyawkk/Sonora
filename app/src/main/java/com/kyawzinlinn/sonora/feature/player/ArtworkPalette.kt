package com.kyawzinlinn.sonora.feature.player

import com.kyawzinlinn.sonora.common.runCatchingCancellable
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.palette.graphics.Palette
import coil3.SingletonImageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Collections

private val GOOGLE_USER_CONTENT_SIZE_REGEX = Regex("""=w\d+-h\d+[^/\s]*|=s\d+[^/\s]*""")

private val paletteColorCache: MutableMap<String, Color> =
    Collections.synchronizedMap(
        object : LinkedHashMap<String, Color>(32, 0.75f, true) {
            override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Color>?): Boolean =
                size > 32
        },
    )

fun highResArtworkUrl(url: String?): String? {
    if (url.isNullOrBlank()) return url
    if (url.contains("googleusercontent.com") || url.contains("ggpht.com")) {
        return if (GOOGLE_USER_CONTENT_SIZE_REGEX.containsMatchIn(url)) {
            url.replace(GOOGLE_USER_CONTENT_SIZE_REGEX, "=w1080-h1080-l90-rj")
        } else {
            "$url=w1080-h1080-l90-rj"
        }
    }
    if (url.contains("ytimg.com/vi")) {
        // Signed thumbnails (?sqp=...&rs=...) only work for the exact path they were issued for,
        // and sddefault does not exist for many videos, so never rewrite them. Plain URLs are
        // upgraded to hqdefault, which every video has.
        if (url.contains("?")) return url
        return url
            .replace("/default.jpg", "/hqdefault.jpg")
            .replace("/mqdefault.jpg", "/hqdefault.jpg")
    }
    return url
}

@Composable
fun rememberArtworkAccentColor(
    imageUrl: String?,
    fallbackColor: Color,
): Color {
    val context = LocalContext.current
    var targetColor by remember(imageUrl) {
        mutableStateOf(
            if (imageUrl.isNullOrBlank()) fallbackColor else paletteColorCache[imageUrl] ?: fallbackColor,
        )
    }

    LaunchedEffect(imageUrl, fallbackColor) {
        if (imageUrl.isNullOrBlank()) {
            targetColor = fallbackColor
            return@LaunchedEffect
        }
        paletteColorCache[imageUrl]?.let { cached ->
            targetColor = cached
            return@LaunchedEffect
        }

        val extracted = withContext(Dispatchers.Default) {
            runCatchingCancellable {
                val request = ImageRequest.Builder(context)
                    .data(imageUrl)
                    .size(192)
                    .allowHardware(false)
                    .build()
                val result = SingletonImageLoader.get(context).execute(request) as? SuccessResult
                    ?: return@runCatchingCancellable null
                val bitmap = result.image.toBitmap()
                val palette = Palette.from(bitmap).maximumColorCount(12).generate()
                val argb = palette.vibrantSwatch?.rgb
                    ?: palette.lightVibrantSwatch?.rgb
                    ?: palette.mutedSwatch?.rgb
                    ?: palette.dominantSwatch?.rgb
                    ?: return@runCatchingCancellable null
                Color(argb)
            }.getOrNull()
        }

        if (extracted != null) {
            paletteColorCache[imageUrl] = extracted
            targetColor = extracted
        } else {
            targetColor = fallbackColor
        }
    }

    val animated by animateColorAsState(
        targetValue = targetColor,
        animationSpec = tween(durationMillis = 450),
        label = "artworkAccentColor",
    )
    return animated
}

fun contrastingContentColor(background: Color): Color =
    if (background.luminance() > 0.52f) Color(0xFF101218) else Color.White
