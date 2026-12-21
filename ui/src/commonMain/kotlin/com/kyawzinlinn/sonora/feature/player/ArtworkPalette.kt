package com.kyawzinlinn.sonora.feature.player

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

private val GOOGLE_USER_CONTENT_SIZE_REGEX = Regex("""=w\d+-h\d+[^/\s]*|=s\d+[^/\s]*""")

fun highResArtworkUrl(url: String?): String? {
    if (url.isNullOrBlank()) return url
    if (url.contains("googleusercontent.com") || url.contains("ggpht.com")) {
        return if (GOOGLE_USER_CONTENT_SIZE_REGEX.containsMatchIn(url)) {
            url.replace(GOOGLE_USER_CONTENT_SIZE_REGEX, "=w1200-h1200-l95-rj")
        } else {
            "$url=w1200-h1200-l95-rj"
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

/** The artwork's dominant colour, animated; [fallbackColor] where it can't be extracted. */
@Composable
expect fun rememberArtworkAccentColor(
    imageUrl: String?,
    fallbackColor: Color,
): Color

fun contrastingContentColor(background: Color): Color =
    if (background.luminance() > 0.52f) Color(0xFF101218) else Color.White
