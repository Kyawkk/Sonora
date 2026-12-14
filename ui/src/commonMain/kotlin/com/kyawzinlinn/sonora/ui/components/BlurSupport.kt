package com.kyawzinlinn.sonora.ui.components

/** Whether real-time blur effects are available (Android 12+; always on Desktop and iOS). */
expect fun platformSupportsBlur(): Boolean
