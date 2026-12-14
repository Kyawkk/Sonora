package com.kyawzinlinn.sonora.ui.components

/** Whether real-time blur effects are available (Android 12+; always on Desktop and iOS). */
expect fun platformSupportsBlur(): Boolean

/**
 * Whether each lyric line may carry its own blur. Cheap on Android's RenderEffect, but on Skia
 * (Desktop, iOS) one blur layer per line makes scrolling stutter, so depth there is opacity and scale only.
 */
expect fun platformSupportsLineBlur(): Boolean
