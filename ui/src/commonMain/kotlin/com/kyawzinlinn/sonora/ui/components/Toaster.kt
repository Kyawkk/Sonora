package com.kyawzinlinn.sonora.ui.components

import androidx.compose.runtime.compositionLocalOf

/** Shows a short message to the user. Android: Toast; Desktop and iOS: the app's snackbar. */
val LocalToaster = compositionLocalOf<(String) -> Unit> { {} }
