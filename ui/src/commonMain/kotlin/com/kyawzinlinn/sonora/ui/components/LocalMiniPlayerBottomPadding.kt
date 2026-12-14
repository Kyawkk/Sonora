package com.kyawzinlinn.sonora.ui.components

import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Extra bottom clearance for scrollable lists when the floating MiniPlayer / bottom bar is overlaid over [NavHost].
 */
val LocalMiniPlayerBottomPadding = compositionLocalOf<Dp> { 0.dp }

/**
 * Start clearance for full-bleed detail foreground content when the frosted NavigationRail is overlaid on the left.
 */
val LocalNavRailStartPadding = compositionLocalOf<Dp> { 0.dp }
