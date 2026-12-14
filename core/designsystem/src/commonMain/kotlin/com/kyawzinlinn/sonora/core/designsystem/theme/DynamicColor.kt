package com.kyawzinlinn.sonora.core.designsystem.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Composable

/** The system's wallpaper-based colors (Android 12+), or null where there are none. */
@Composable
internal expect fun platformDynamicColorScheme(darkTheme: Boolean): ColorScheme?
