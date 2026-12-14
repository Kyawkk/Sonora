package com.kyawzinlinn.sonora.app

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
    AlertDialog(
        onDismissRequest = { dismissed = true },
        title = { Text(stringResource(Res.string.update_prompt_title)) },
        text = { Text(stringResource(Res.string.settings_updates_available, latest.version)) },
        confirmButton = {
            TextButton(onClick = {
                uriHandler.openUri(latest.downloadUrl ?: latest.pageUrl)
                dismissed = true
            }) { Text(stringResource(Res.string.settings_updates_download)) }
        },
        dismissButton = {
            TextButton(onClick = { dismissed = true }) { Text(stringResource(Res.string.update_prompt_later)) }
        },
    )
}
