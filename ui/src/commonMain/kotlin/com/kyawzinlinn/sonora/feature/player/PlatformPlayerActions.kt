package com.kyawzinlinn.sonora.feature.player

import androidx.compose.runtime.Composable

/** The OS-level actions (share, cast) for Desktop and iOS. Android supplies its own from MainActivity. */
@Composable
expect fun rememberPlayerPlatformActions(): PlayerPlatformActions
