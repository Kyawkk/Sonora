package com.kyawzinlinn.sonora.feature.player

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color

// No palette extraction on this platform yet: the accent stays the fallback colour.
@Composable
actual fun rememberArtworkAccentColor(imageUrl: String?, fallbackColor: Color): Color {
    val animated by animateColorAsState(fallbackColor, tween(450), label = "artworkAccentColor")
    return animated
}
