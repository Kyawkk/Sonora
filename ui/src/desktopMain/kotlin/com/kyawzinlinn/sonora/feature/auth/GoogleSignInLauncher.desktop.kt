package com.kyawzinlinn.sonora.feature.auth

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.kyawzinlinn.sonora.data.auth.extractSapisid
import com.kyawzinlinn.sonora.ui.components.SonoraTextInputSheet

@Composable
actual fun rememberGoogleSignInLauncher(
    onCookieCaptured: (String) -> Unit,
    onError: (String) -> Unit,
): () -> Unit {
    var open by remember { mutableStateOf(false) }

    if (open) {
        SonoraTextInputSheet(
            title = "Sign in with Google (YouTube Music)",
            label = "Paste music.youtube.com Cookie (or sync from Mobile)",
            confirmLabel = "Sign In",
            cancelLabel = "Cancel",
            onConfirm = { raw ->
                val trimmed = raw.trim()
                if (extractSapisid(trimmed) != null) {
                    open = false
                    onCookieCaptured(trimmed)
                } else {
                    onError("Cookie must include SAPISID from music.youtube.com (or use Sync to Desktop on Android/iOS)")
                }
            },
            onDismiss = { open = false },
        )
    }

    return { open = true }
}
