package com.kyawzinlinn.sonora.core.designsystem.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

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
        colorScheme = finalScheme,
        typography = rememberSonoraTypography(),
        shapes = SonoraShapes,
        content = content,
    )
}
