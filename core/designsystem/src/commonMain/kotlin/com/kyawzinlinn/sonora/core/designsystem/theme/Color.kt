package com.kyawzinlinn.sonora.core.designsystem.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

val DefaultAccentColor = Color(0xFF8BE9FD)
val SonoraGoldAccent = Color(0xFFE5C07B)

// Modern dark-first obsidian & graphite streaming palette
val ObsidianCanvas = Color(0xFF08090C)
val ObsidianSurfaceLow = Color(0xFF101218)
val ObsidianSurface = Color(0xFF151821)
val ObsidianSurfaceHigh = Color(0xFF1E222D)
val ObsidianSurfaceHighest = Color(0xFF282D3B)
val ObsidianHairline = Color(0xFF232734) // Refined cool graphite hairline for dark theme
val LightHairline = Color(0xFFE2E6EF)    // Soft cool mist hairline for light theme

// Pure Black AMOLED surface tokens
val PureBlack = Color(0xFF000000)
val PureBlackElevated = Color(0xFF090A0D)
val PureBlackContainer = Color(0xFF111318)
val PureBlackContainerHigh = Color(0xFF1A1D24)

val SonoraLightColorScheme = lightColorScheme(
    primary = Color(0xFF0A0D14),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFE2E8F4),
    onPrimaryContainer = Color(0xFF0A0D14),
    secondary = Color(0xFF475569),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE2E8F0),
    onSecondaryContainer = Color(0xFF1E293B),
    tertiary = Color(0xFF0284C7),
    onTertiary = Color(0xFFFFFFFF),
    background = Color(0xFFFAFAFC),
    onBackground = Color(0xFF0F172A),
    surface = Color(0xFFFAFAFC),
    onSurface = Color(0xFF0F172A),
    surfaceVariant = Color(0xFFE2E8F0),
    onSurfaceVariant = Color(0xFF64748B),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF4F6FA),
    surfaceContainer = Color(0xFFEDF0F5),
    surfaceContainerHigh = Color(0xFFE5E9F0),
    surfaceContainerHighest = Color(0xFFDCE2EC),
    outline = Color(0xFF94A3B8),
    outlineVariant = LightHairline,
)

val SonoraDarkColorScheme = darkColorScheme(
    primary = Color(0xFFF4F6FA),
    onPrimary = Color(0xFF08090C),
    primaryContainer = Color(0xFF232836),
    onPrimaryContainer = Color(0xFFF4F6FA),
    secondary = DefaultAccentColor,
    onSecondary = Color(0xFF062029),
    secondaryContainer = Color(0xFF172B36),
    onSecondaryContainer = Color(0xFFC5F4FF),
    tertiary = DefaultAccentColor,
    onTertiary = Color(0xFF062029),
    background = ObsidianCanvas,
    onBackground = Color(0xFFF4F6FA),
    surface = ObsidianCanvas,
    onSurface = Color(0xFFF4F6FA),
    surfaceVariant = ObsidianSurfaceHigh,
    onSurfaceVariant = Color(0xFF949BAE),
    surfaceContainerLowest = ObsidianCanvas,
    surfaceContainerLow = ObsidianSurfaceLow,
    surfaceContainer = ObsidianSurface,
    surfaceContainerHigh = ObsidianSurfaceHigh,
    surfaceContainerHighest = ObsidianSurfaceHighest,
    outline = Color(0xFF4B5263),
    outlineVariant = ObsidianHairline,
)

fun ColorScheme.withPureBlackSurfaces(): ColorScheme = copy(
    background = PureBlack,
    surface = PureBlack,
    surfaceDim = PureBlack,
    surfaceContainerLowest = PureBlack,
    surfaceContainerLow = PureBlackElevated,
    surfaceContainer = PureBlackContainer,
    surfaceContainerHigh = PureBlackContainerHigh,
    surfaceContainerHighest = PureBlackContainerHigh,
    outlineVariant = Color(0xFF1D202A),
)
