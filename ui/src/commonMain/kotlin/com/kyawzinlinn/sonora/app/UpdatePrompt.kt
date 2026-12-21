package com.kyawzinlinn.sonora.app

import com.kyawzinlinn.sonora.ui.components.SonoraConfirmSheet
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalUriHandler
import com.kyawzinlinn.sonora.core.designsystem.resources.Res
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_updates_available
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_updates_download
import com.kyawzinlinn.sonora.core.designsystem.resources.update_prompt_later
import com.kyawzinlinn.sonora.core.designsystem.resources.update_prompt_title
import com.kyawzinlinn.sonora.data.update.SharedUpdateTracker
import org.jetbrains.compose.resources.stringResource
import org.koin.mp.KoinPlatform

/** Checks for a new release once when the app opens (when allowed) and offers it once per run. */
@Composable
fun UpdatePrompt() {
    val tracker = remember { KoinPlatform.getKoin().getOrNull<SharedUpdateTracker>() } ?: return
    val state by tracker.state.collectAsState()
    var dismissed by remember { mutableStateOf(false) }
    LaunchedEffect(tracker) { tracker.maybeAutoCheck() }
    val latest = state.latest
    if (dismissed || !state.updateAvailable || latest == null) return
    val uriHandler = LocalUriHandler.current
    SonoraConfirmSheet(
        title = stringResource(Res.string.update_prompt_title),
        message = stringResource(Res.string.settings_updates_available, latest.version),
        confirmLabel = stringResource(Res.string.settings_updates_download),
        cancelLabel = stringResource(Res.string.update_prompt_later),
        onConfirm = {
            uriHandler.openUri(latest.downloadUrl ?: latest.pageUrl)
            dismissed = true
        },
        onDismiss = { dismissed = true },
    )
}
