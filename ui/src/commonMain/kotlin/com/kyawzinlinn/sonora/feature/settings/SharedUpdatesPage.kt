package com.kyawzinlinn.sonora.feature.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraSpacing
import com.kyawzinlinn.sonora.core.designsystem.resources.Res
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_summary_updates_available
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_summary_updates_current
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_updates_auto
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_updates_auto_desc
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_updates_available
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_updates_check
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_updates_checking
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_updates_current
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_updates_download
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_updates_failed
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_updates_no_notes
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_updates_notes_title
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_updates_up_to_date
import com.kyawzinlinn.sonora.data.update.ReleaseNotesFormatter
import com.kyawzinlinn.sonora.data.update.ReleaseSummary
import com.kyawzinlinn.sonora.data.update.SharedUpdateState
import com.kyawzinlinn.sonora.data.update.SharedUpdateTracker
import com.kyawzinlinn.sonora.ui.components.ReleaseNotesText
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

/** The one-line summary shown on the Updates row of Settings. */
@Composable
fun sharedUpdatesSummary(update: SharedUpdateState): String {
    val latest = update.latest
    return if (update.updateAvailable && latest != null) {
        stringResource(Res.string.settings_summary_updates_available, latest.version)
    } else {
        stringResource(Res.string.settings_summary_updates_current, update.currentVersion)
    }
}

/** Updates page for Desktop and iOS: checks GitHub and opens the download (apps here update by download). */
@Composable
fun ColumnScope.SharedUpdatesPage(
    update: SharedUpdateState,
    tracker: SharedUpdateTracker,
    autoCheck: Boolean,
    onAutoCheckChanged: (Boolean) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val uriHandler = LocalUriHandler.current
    val latest = update.latest

    SettingsGroupCard {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = SonoraSpacing.md, vertical = SonoraSpacing.lg),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            val tint = if (update.failed) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
            if (update.checking) {
                CircularProgressIndicator(modifier = Modifier.size(36.dp), strokeWidth = 3.dp, color = tint)
            } else {
                Icon(
                    imageVector = when {
                        update.failed -> Icons.Rounded.ErrorOutline
                        update.updateAvailable -> Icons.Rounded.SystemUpdate
                        else -> Icons.Rounded.CheckCircle
                    },
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(40.dp),
                )
            }
            Spacer(Modifier.height(SonoraSpacing.sm))
            Text(
                text = when {
                    update.checking -> stringResource(Res.string.settings_updates_checking)
                    update.failed -> stringResource(Res.string.settings_updates_failed)
                    update.updateAvailable && latest != null ->
                        stringResource(Res.string.settings_updates_available, latest.version)
                    else -> stringResource(Res.string.settings_updates_up_to_date)
                },
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
            )
            Text(
                text = stringResource(Res.string.settings_updates_current) + " · " + update.currentVersion,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(SonoraSpacing.md))
            Row(horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(SonoraSpacing.sm)) {
                if (update.updateAvailable && latest != null) {
                    Button(onClick = { uriHandler.openUri(latest.downloadUrl ?: latest.pageUrl) }) {
                        Text(stringResource(Res.string.settings_updates_download))
                    }
                }
                OutlinedButton(onClick = { scope.launch { tracker.check() } }, enabled = !update.checking) {
                    Text(stringResource(Res.string.settings_updates_check))
                }
            }
        }
    }
    SettingsGroupCard {
        SettingsSwitchRow(
            title = stringResource(Res.string.settings_updates_auto),
            subtitle = stringResource(Res.string.settings_updates_auto_desc),
            checked = autoCheck,
            onCheckedChange = onAutoCheckChanged,
        )
    }
    if (update.releases.isNotEmpty()) {
        Text(
            text = stringResource(Res.string.settings_updates_notes_title),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(start = SonoraSpacing.lg, top = SonoraSpacing.md, bottom = SonoraSpacing.xxs),
        )
        update.releases.take(5).forEach { release -> ReleaseCard(release) }
    }
}

@Composable
private fun ReleaseCard(release: ReleaseSummary) {
    val hasNotes = remember(release.notes, release.tag) {
        ReleaseNotesFormatter.hasRealNotes(release.notes, release.tag)
    }
    SettingsGroupCard {
        Column(Modifier.fillMaxWidth().padding(SonoraSpacing.md)) {
            Text(release.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(SonoraSpacing.xxs))
            if (hasNotes) {
                ReleaseNotesText(markdown = release.notes)
            } else {
                Text(
                    text = stringResource(Res.string.settings_updates_no_notes),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
