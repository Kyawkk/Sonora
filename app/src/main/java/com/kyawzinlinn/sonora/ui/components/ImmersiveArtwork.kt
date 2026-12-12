package com.kyawzinlinn.sonora.ui.components

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import com.kyawzinlinn.sonora.feature.player.contrastingContentColor
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

/*
 * The immersive "album art" look shared by Now Playing and the artist / album / category pages:
 * a dark colour scheme tinted by the artwork, the blurred cover behind everything, an artwork
 * colour glow, and a transparent dark gradient for readable text.
 */

/**
 * Dark colour scheme tinted by [accent] (the artwork colour): deep background, white text, and a
 * bright version of the artwork colour for highlights. Applies whatever the app theme is.
 */
@Composable
fun ImmersiveArtworkTheme(accent: Color, content: @Composable () -> Unit) {
    val base = MaterialTheme.colorScheme
    val background = lerp(Color(0xFF09090D), accent, 0.2f)
    val contentColor = contrastingContentColor(background)
    val contentVariantColor = contentColor.copy(alpha = 0.72f)
    // Dark artwork colours are lifted so highlights stay visible on the dark background.
    val vivid = if (accent.luminance() < 0.35f) lerp(accent, Color.White, 0.35f) else accent
    val onVivid = if (vivid.luminance() > 0.52f) Color(0xFF101218) else Color.White
    val scheme = base.copy(
        primary = vivid,
        onPrimary = onVivid,
        secondary = vivid,
        onSecondary = onVivid,
        primaryContainer = lerp(background, vivid, 0.35f),
        onPrimaryContainer = contentColor,
        secondaryContainer = lerp(background, vivid, 0.3f),
        onSecondaryContainer = contentColor,
        background = background,
        onBackground = contentColor,
        surface = background,
        onSurface = contentColor,
        surfaceVariant = lerp(background, contentColor, 0.12f),
        onSurfaceVariant = contentVariantColor,
        surfaceContainerLowest = lerp(background, Color.Black, 0.3f),
        surfaceContainerLow = lerp(background, contentColor, 0.04f),
        surfaceContainer = lerp(background, contentColor, 0.07f),
        surfaceContainerHigh = lerp(background, contentColor, 0.10f),
        surfaceContainerHighest = lerp(background, contentColor, 0.14f),
        outline = contentColor.copy(alpha = 0.38f),
        outlineVariant = contentColor.copy(alpha = 0.16f),
        errorContainer = Color(0xFF5C1A1A),
        onErrorContainer = Color(0xFFFFDAD6),
    )
    MaterialTheme(
        colorScheme = scheme,
        typography = MaterialTheme.typography,
        shapes = MaterialTheme.shapes,
    ) {
        CompositionLocalProvider(LocalContentColor provides contentColor) {
            content()
        }
    }
}

/**
 * Full-screen album-art background: deep base, the cover blurred at [artworkAlpha], an artwork
 * colour glow from the top, and a transparent dark gradient that deepens toward the bottom
 * ([bottomShade]) so text and controls stay readable. Use inside [ImmersiveArtworkTheme].
 */
@Composable
fun ImmersiveArtworkBackground(
    artworkUrl: String?,
    accent: Color,
    modifier: Modifier = Modifier,
    artworkAlpha: Float = 0.9f,
    bottomShade: Float = 0.68f,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        BlurredArtworkBackdrop(imageUrl = artworkUrl, alpha = artworkAlpha)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to accent.copy(alpha = 0.42f),
                        0.45f to accent.copy(alpha = 0.14f),
                        0.85f to Color.Transparent,
                    ),
                ),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color.Black.copy(alpha = 0.28f),
                        0.32f to Color.Black.copy(alpha = 0.06f),
                        0.6f to Color.Black.copy(alpha = bottomShade * 0.45f),
                        1f to Color.Black.copy(alpha = bottomShade),
                    ),
                ),
        )
    }
}

/** Switches status/navigation bar icons to white while composed, and restores them afterwards. */
@Composable
fun LightSystemBarIconsWhile() {
    val view = LocalView.current
    if (view.isInEditMode) return
    DisposableEffect(view) {
        val window = view.context.findActivity()?.window
        if (window == null) {
            onDispose { }
        } else {
            val controller = WindowCompat.getInsetsController(window, view)
            val lightStatus = controller.isAppearanceLightStatusBars
            val lightNav = controller.isAppearanceLightNavigationBars
            controller.isAppearanceLightStatusBars = false
            controller.isAppearanceLightNavigationBars = false
            onDispose {
                controller.isAppearanceLightStatusBars = lightStatus
                controller.isAppearanceLightNavigationBars = lightNav
            }
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
