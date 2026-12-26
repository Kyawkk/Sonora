package com.kyawzinlinn.sonora.ui.components

/** Whether real-time blur effects are available (Android 12+; always on Desktop and iOS). */
expect fun platformSupportsBlur(): Boolean

/**
 * Whether each lyric line may carry its own blur. Cheap on Android's RenderEffect, but on Skia
 * (Desktop, iOS) one blur layer per line makes scrolling stutter, so depth there is opacity and scale only.
 */
expect fun platformSupportsLineBlur(): Boolean

/**
 * Whether bars and the mini player may blur the content behind them live. On iPhone the per-frame
 * background blur is the biggest energy cost, so there they use a flat translucent surface instead.
 */
expect fun platformSupportsGlassBlur(): Boolean

/** True on Skia targets (iOS/Desktop) where a single blurred backdrop layer keeps 120Hz smooth. */
expect fun platformPrefersSingleBackdropLayer(): Boolean
