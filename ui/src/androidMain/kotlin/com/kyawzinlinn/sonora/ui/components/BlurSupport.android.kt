package com.kyawzinlinn.sonora.ui.components

import android.os.Build

actual fun platformSupportsBlur(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

actual fun platformSupportsLineBlur(): Boolean = platformSupportsBlur()

actual fun platformSupportsGlassBlur(): Boolean = platformSupportsBlur()

actual fun platformPrefersSingleBackdropLayer(): Boolean = false
