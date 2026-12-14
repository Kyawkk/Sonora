package com.kyawzinlinn.sonora.ui.components

import androidx.compose.foundation.background
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import dev.chrisbanes.haze.HazeEffectScope
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.materials.HazeMaterials

/**
 * The app-wide [HazeState] whose source is the main NavHost content. Overlays such as the
 * track actions bottom sheet use it to blur whatever screen is behind them.
 * Null in previews or anywhere outside the app shell; callers fall back to a translucent surface.
 */
val LocalHazeState = staticCompositionLocalOf<HazeState?> { null }

/**
 * Single unified frosted glass blur modifier used across TopBar, MiniPlayer, BottomBar,
 * NavigationRail, and TrackActionMenu.
 * Modifying this function updates the frosted glass effect across the entire application.
 */
@Composable
fun Modifier.sonoraFrostedGlass(
    hazeState: HazeState? = LocalHazeState.current,
    block: (HazeEffectScope.() -> Unit)? = null,
): Modifier {
    val live = hazeState != null && platformSupportsGlassBlur()
    val glassModifier = if (live && hazeState != null) {
        if (block != null) {
            Modifier.hazeEffect(
                state = hazeState,
                style = HazeMaterials.thin(),
                block = block,
            )
        } else {
            Modifier.hazeEffect(
                state = hazeState,
                style = HazeMaterials.thin(),
            )
        }
    } else {
        Modifier
    }

    val fallbackModifier = if (!live) {
        Modifier.background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.92f))
    } else {
        Modifier
    }

    return this
        .then(glassModifier)
        .then(fallbackModifier)
}
