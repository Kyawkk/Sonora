package com.kyawzinlinn.sonora.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString

/** System back (Android back button / gesture). Other platforms have no system back. */
@Composable
expect fun PlatformBackHandler(enabled: Boolean = true, onBack: () -> Unit)

/** Switches status/navigation bar icons to white while composed (Android only). */
@Composable
expect fun LightSystemBarIconsWhile()

/** Copies plain text to the system clipboard across KMP targets. */
@Suppress("DEPRECATION")
@Composable
fun rememberCopyToClipboard(): (String) -> Unit {
    val clipboard = LocalClipboardManager.current
    return remember(clipboard) { { text -> clipboard.setText(AnnotatedString(text)) } }
}

/** Reads plain text from the system clipboard across KMP targets. */
@Suppress("DEPRECATION")
@Composable
fun rememberReadClipboard(): () -> String? {
    val clipboard = LocalClipboardManager.current
    return remember(clipboard) { { clipboard.getText()?.text } }
}
