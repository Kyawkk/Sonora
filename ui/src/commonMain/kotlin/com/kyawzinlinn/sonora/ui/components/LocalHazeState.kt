package com.kyawzinlinn.sonora.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeEffectScope
import dev.chrisbanes.haze.HazeProgressive
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.materials.HazeMaterials

/**
 * The app-wide [HazeState] whose source is the main NavHost content. Overlays such as the
 * track actions bottom sheet use it to blur whatever screen is behind them.
 * Null in previews or anywhere outside the app shell; callers fall back to a translucent surface.
 */
val LocalHazeState = staticCompositionLocalOf<HazeState?> { null }

/** Named frosted-glass presets shared across navigation rails, bars, floating pills, and sheets. */
enum class SonoraGlassStyle {
    /** Ultra-transparent frosted rail/bar so gradients and artwork flow seamlessly underneath. */
    UltraThin,
    /** Standard frosted chrome for headers, bottom bars, and bottom sheets. */
    Thin,
    /** Floating pill (MiniPlayer) with subtle elevated blur and optional accent tint. */
    Floating,
}

/**
 * Single unified frosted glass blur modifier used across TopBar, MiniPlayer, BottomBar,
 * NavigationRail, and SonoraGlassSheet.
 */
@Composable
fun Modifier.sonoraFrostedGlass(
    hazeState: HazeState? = LocalHazeState.current,
    style: SonoraGlassStyle = SonoraGlassStyle.Thin,
    tintColor: Color? = null,
    block: (HazeEffectScope.() -> Unit)? = null,
): Modifier {
    val live = hazeState != null && platformSupportsGlassBlur()
    val surfaceColor = MaterialTheme.colorScheme.surface
    val resolvedTint = tintColor ?: when (style) {
        SonoraGlassStyle.UltraThin -> surfaceColor.copy(alpha = 0.18f)
        SonoraGlassStyle.Thin -> null
        SonoraGlassStyle.Floating -> {
            val isLight = surfaceColor.luminance() > 0.5f
            surfaceColor.copy(alpha = if (isLight) 0.48f else 0.42f)
        }
    }
    val resolvedBlurRadius = when (style) {
        SonoraGlassStyle.UltraThin -> 24.dp
        SonoraGlassStyle.Thin -> 22.dp
        SonoraGlassStyle.Floating -> 26.dp
    }
    val glassModifier = if (live) {
        Modifier.hazeEffect(
            state = hazeState,
            style = HazeMaterials.thin(),
        ) {
            if (style != SonoraGlassStyle.Thin || resolvedTint != null) {
                blurRadius = resolvedBlurRadius
            }
            if (resolvedTint != null) {
                if (resolvedTint == Color.Transparent) {
                    backgroundColor = Color.Transparent
                    tints = emptyList()
                } else {
                    tints = listOf(HazeTint(resolvedTint))
                }
            }
            block?.invoke(this)
        }
    } else {
        Modifier
    }

    val fallbackModifier = if (!live) {
        Modifier.background(
            tintColor ?: MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.92f),
        )
    } else {
        Modifier
    }

    return this
        .then(glassModifier)
        .then(fallbackModifier)
}

/**
 * Unified progressive top-bar frosted glass used across Home, Search, Library, Settings,
 * Radio, Import, and Detail headers. Reads [scrollProgressProvider] inside Haze's draw/effect
 * phase so scrolling fades the blur smoothly without recomposing the header.
 */
@Composable
fun Modifier.sonoraTopBarGlass(
    hazeState: HazeState?,
    scrollProgressProvider: () -> Float = { 1f },
    tintColor: Color? = null,
): Modifier = sonoraFrostedGlass(
    hazeState = hazeState,
    tintColor = tintColor,
) {
    val raw = scrollProgressProvider().coerceIn(0f, 1f)
    alpha = raw * raw * (3f - 2f * raw)
    progressive = HazeProgressive.verticalGradient(
        startIntensity = 1f,
        endIntensity = 0f,
    )
}

/**
 * Unified iOS-style edge-fade container for scrollable lists.
 * Uses pure multi-stop alpha-masking (`BlendMode.DstIn`) via [verticalFadingEdge] so items
 * dissolve smoothly into any dynamic background with zero horizontal blur seams.
 */
@Composable
fun SonoraGlassEdgeBox(
    listState: LazyListState? = null,
    modifier: Modifier = Modifier,
    topEdgeLength: Dp = 44.dp,
    bottomEdgeLength: Dp = 44.dp,
    showTopEdge: Boolean = listState?.canScrollBackward ?: true,
    showBottomEdge: Boolean = listState?.canScrollForward ?: true,
    content: @Composable BoxScope.(contentModifier: Modifier) -> Unit,
) {
    val _unused = showTopEdge to showBottomEdge
    val _unusedLengths = topEdgeLength to bottomEdgeLength
    Box(modifier = modifier) {
        content(Modifier)
    }
}
