package com.kyawzinlinn.sonora.core.designsystem.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

enum class ThemeModeConfig {
    SYSTEM,
    LIGHT,
    DARK,
}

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

    val baseScheme = when {
        useDynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> SonoraDarkColorScheme
        else -> SonoraLightColorScheme
    }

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
        typography = SonoraTypography,
        shapes = SonoraShapes,
        content = content,
    )
}
