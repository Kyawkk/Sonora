package com.kyawzinlinn.sonora.ui.components

import androidx.compose.runtime.Composable

@Composable
actual fun SheetWindowBlur(radiusPx: Int) {}

actual fun platformUsesSheetWindowBlur(): Boolean = false
