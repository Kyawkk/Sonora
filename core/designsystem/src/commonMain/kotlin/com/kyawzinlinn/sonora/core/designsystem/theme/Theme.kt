package com.kyawzinlinn.sonora.core.designsystem.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color

private val ThemeColorTransitionSpec = tween<Color>(
    durationMillis = 420,
    easing = FastOutSlowInEasing,
)

@Composable
private fun animColor(target: Color, label: String): Color {
    val animated by animateColorAsState(
        targetValue = target,
        animationSpec = ThemeColorTransitionSpec,
        label = label,
    )
    return animated
}

@Composable
private fun rememberAnimatedColorScheme(target: ColorScheme): ColorScheme = target.copy(
    primary = animColor(target.primary, "primary"),
    onPrimary = animColor(target.onPrimary, "onPrimary"),
    primaryContainer = animColor(target.primaryContainer, "primaryContainer"),
    onPrimaryContainer = animColor(target.onPrimaryContainer, "onPrimaryContainer"),
    inversePrimary = animColor(target.inversePrimary, "inversePrimary"),
    secondary = animColor(target.secondary, "secondary"),
    onSecondary = animColor(target.onSecondary, "onSecondary"),
    secondaryContainer = animColor(target.secondaryContainer, "secondaryContainer"),
    onSecondaryContainer = animColor(target.onSecondaryContainer, "onSecondaryContainer"),
    tertiary = animColor(target.tertiary, "tertiary"),
    onTertiary = animColor(target.onTertiary, "onTertiary"),
    tertiaryContainer = animColor(target.tertiaryContainer, "tertiaryContainer"),
    onTertiaryContainer = animColor(target.onTertiaryContainer, "onTertiaryContainer"),
    background = animColor(target.background, "background"),
    onBackground = animColor(target.onBackground, "onBackground"),
    surface = animColor(target.surface, "surface"),
    onSurface = animColor(target.onSurface, "onSurface"),
    surfaceVariant = animColor(target.surfaceVariant, "surfaceVariant"),
    onSurfaceVariant = animColor(target.onSurfaceVariant, "onSurfaceVariant"),
    surfaceTint = animColor(target.surfaceTint, "surfaceTint"),
    inverseSurface = animColor(target.inverseSurface, "inverseSurface"),
    inverseOnSurface = animColor(target.inverseOnSurface, "inverseOnSurface"),
    error = animColor(target.error, "error"),
    onError = animColor(target.onError, "onError"),
    errorContainer = animColor(target.errorContainer, "errorContainer"),
    onErrorContainer = animColor(target.onErrorContainer, "onErrorContainer"),
    outline = animColor(target.outline, "outline"),
    outlineVariant = animColor(target.outlineVariant, "outlineVariant"),
    scrim = animColor(target.scrim, "scrim"),
    surfaceBright = animColor(target.surfaceBright, "surfaceBright"),
    surfaceDim = animColor(target.surfaceDim, "surfaceDim"),
    surfaceContainer = animColor(target.surfaceContainer, "surfaceContainer"),
    surfaceContainerHigh = animColor(target.surfaceContainerHigh, "surfaceContainerHigh"),
    surfaceContainerHighest = animColor(target.surfaceContainerHighest, "surfaceContainerHighest"),
    surfaceContainerLow = animColor(target.surfaceContainerLow, "surfaceContainerLow"),
    surfaceContainerLowest = animColor(target.surfaceContainerLowest, "surfaceContainerLowest"),
)

@Composable
fun SonoraTheme(
    themeMode: ThemeModeConfig = ThemeModeConfig.DARK,
    useDynamicColor: Boolean = false,
    usePureBlack: Boolean = false,
    accentColor: Color? = null,
    content: @Composable () -> Unit,
) {
    val darkTheme = when (themeMode) {
        ThemeModeConfig.SYSTEM -> isSystemInDarkTheme()
        ThemeModeConfig.LIGHT -> false
        ThemeModeConfig.DARK -> true
    }

    val dynamicScheme = if (useDynamicColor) platformDynamicColorScheme(darkTheme) else null
    val baseScheme = dynamicScheme ?: if (darkTheme) SonoraDarkColorScheme else SonoraLightColorScheme

    val accentedScheme = if (!useDynamicColor && accentColor != null) {
        baseScheme.copy(primary = accentColor)
    } else {
        baseScheme
    }

    val finalScheme = if (darkTheme && usePureBlack) {
        accentedScheme.withPureBlackSurfaces()
    } else {
        accentedScheme
    }

    MaterialTheme(
        colorScheme = rememberAnimatedColorScheme(finalScheme),
        typography = rememberSonoraTypography(),
        shapes = SonoraShapes,
        content = content,
    )
}
