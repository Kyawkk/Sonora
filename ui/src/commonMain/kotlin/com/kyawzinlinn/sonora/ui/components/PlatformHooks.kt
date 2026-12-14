package com.kyawzinlinn.sonora.ui.components

import androidx.compose.runtime.Composable

/** System back (Android back button / gesture). Other platforms have no system back. */
@Composable
expect fun PlatformBackHandler(enabled: Boolean = true, onBack: () -> Unit)

/** Switches status/navigation bar icons to white while composed (Android only). */
@Composable
expect fun LightSystemBarIconsWhile()
