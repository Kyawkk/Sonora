package com.kyawzinlinn.sonora.feature.settings

import com.kyawzinlinn.sonora.ui.components.UpdateDownloadAction
import com.kyawzinlinn.sonora.data.update.ApkDownloadState
import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.text.format.Formatter
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.rounded.Check
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import com.kyawzinlinn.sonora.ui.components.sonoraFrostedGlass
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import com.kyawzinlinn.sonora.ui.components.SonoraGlassSheet
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kyawzinlinn.sonora.R
import com.kyawzinlinn.sonora.common.AppLocale
import com.kyawzinlinn.sonora.core.designsystem.component.ArtworkThumbnail
import com.kyawzinlinn.sonora.core.designsystem.component.SonoraAnimatedListItem
import com.kyawzinlinn.sonora.core.designsystem.component.SonoraPillTab
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraMotion
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraShapes
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraSpacing
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraTheme
import com.kyawzinlinn.sonora.core.designsystem.theme.ThemeModeConfig
import com.kyawzinlinn.sonora.data.local.entity.DownloadStatus
import com.kyawzinlinn.sonora.data.preferences.AppPreferences
import com.kyawzinlinn.sonora.data.update.ReleaseInfo
import com.kyawzinlinn.sonora.data.update.ReleaseNotesFormatter
import com.kyawzinlinn.sonora.data.update.Semver
import com.kyawzinlinn.sonora.data.update.UpdateState
import com.kyawzinlinn.sonora.domain.model.AudioQualityConfig
import com.kyawzinlinn.sonora.domain.repository.DownloadItem
import com.kyawzinlinn.sonora.ui.components.LocalMiniPlayerBottomPadding
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale

/** The update-related actions (Android only: APK download and install). */
internal class UpdateActions(
    val onCheckForUpdates: () -> Unit = {},
    val onAutoCheckUpdatesChanged: (Boolean) -> Unit = {},
    val onDownloadUpdate: (ReleaseInfo) -> Unit = {},
    val onCancelUpdateDownload: () -> Unit = {},
    val onInstallUpdate: () -> Unit = {},
)

internal enum class UpdateStatus { IDLE, CHECKING, FAILED, AVAILABLE, CURRENT }

internal fun UpdateState.status(): UpdateStatus = when {
    checking -> UpdateStatus.CHECKING
    failed -> UpdateStatus.FAILED
    updateAvailable -> UpdateStatus.AVAILABLE
    checkedAtMs > 0L || releases.isNotEmpty() -> UpdateStatus.CURRENT
    else -> UpdateStatus.IDLE
}

@Composable
internal fun ColumnScope.UpdatesPage(
    state: AppPreferences,
    actions: UpdateActions,
    update: UpdateState,
    apkState: ApkDownloadState,
) {
    val context = LocalContext.current
    val latest = update.latest
    val openUrl: (String) -> Unit = { url ->
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }

    SettingsGroupCard {
        UpdateHero(
            update = update,
            apkState = apkState,
            onCheck = actions.onCheckForUpdates,
            onDownload = {
                // No APK attached to the release: fall back to its page.
                latest?.let { if (it.apkUrl != null) actions.onDownloadUpdate(it) else openUrl(it.pageUrl) }
            },
            onCancel = actions.onCancelUpdateDownload,
            onInstall = actions.onInstallUpdate,
        )
    }
    SettingsGroupCard {
        SettingsSwitchRow(
            title = stringResource(R.string.settings_updates_auto),
            subtitle = stringResource(R.string.settings_updates_auto_desc),
            checked = state.autoCheckUpdates,
            onCheckedChange = actions.onAutoCheckUpdatesChanged,
        )
    }

    AnimatedVisibility(
        visible = update.releases.isNotEmpty(),
        enter = fadeIn(tween(SonoraMotion.MEDIUM_DURATION_MS)) + expandVertically(tween(SonoraMotion.MEDIUM_DURATION_MS)),
    ) {
        Column {
            Text(
                text = stringResource(R.string.settings_updates_notes_title),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(
                    start = SonoraSpacing.lg,
                    end = SonoraSpacing.md,
                    top = SonoraSpacing.md,
                    bottom = SonoraSpacing.xxs,
                ),
            )
            update.releases.forEach { release ->
                val installed = Semver.compare(release.version, update.currentVersion) == 0
                ReleaseNotesCard(
                    release = release,
                    installed = installed,
                    isLatest = release == latest,
                    initiallyExpanded = release == latest || installed,
                )
            }
        }
    }
}

@Composable
internal fun UpdateHero(
    update: UpdateState,
    apkState: ApkDownloadState,
    onCheck: () -> Unit,
    onDownload: () -> Unit,
    onCancel: () -> Unit,
    onInstall: () -> Unit,
) {
    val status = update.status()
    val latest = update.latest
    val context = LocalContext.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = SonoraSpacing.md, vertical = SonoraSpacing.lg),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        val tint = if (status == UpdateStatus.FAILED) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(tint.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center,
        ) {
            Crossfade(targetState = status, animationSpec = tween(SonoraMotion.MEDIUM_DURATION_MS), label = "updateIcon") { st ->
                Box(contentAlignment = Alignment.Center, modifier = Modifier.size(72.dp)) {
                    if (st == UpdateStatus.CHECKING) {
                        CircularProgressIndicator(modifier = Modifier.size(30.dp), strokeWidth = 3.dp, color = tint)
                    } else {
                        Icon(
                            imageVector = when (st) {
                                UpdateStatus.AVAILABLE -> Icons.Rounded.SystemUpdate
                                UpdateStatus.FAILED -> Icons.Rounded.ErrorOutline
                                else -> Icons.Rounded.CheckCircle
                            },
                            contentDescription = null,
                            tint = tint,
                            modifier = Modifier.size(34.dp),
                        )
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(SonoraSpacing.md))
        AnimatedContent(
            targetState = status,
            transitionSpec = { fadeIn(tween(220, delayMillis = 90)) togetherWith fadeOut(tween(90)) },
            label = "updateTitle",
        ) { st ->
            Text(
                text = when (st) {
                    UpdateStatus.CHECKING -> stringResource(R.string.settings_updates_checking)
                    UpdateStatus.FAILED -> stringResource(R.string.settings_updates_failed)
                    UpdateStatus.AVAILABLE -> stringResource(R.string.settings_updates_available, latest?.version.orEmpty())
                    UpdateStatus.CURRENT -> stringResource(R.string.settings_updates_up_to_date)
                    UpdateStatus.IDLE -> stringResource(R.string.settings_updates_check)
                },
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
        }
        Spacer(modifier = Modifier.height(SonoraSpacing.xxs))
        Text(
            text = stringResource(R.string.settings_updates_current) + " · v" + update.currentVersion +
                if (status == UpdateStatus.AVAILABLE && latest != null && latest.apkSizeBytes > 0L) {
                    " · " + Formatter.formatShortFileSize(context, latest.apkSizeBytes)
                } else {
                    ""
                },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(SonoraSpacing.md))
        if (status == UpdateStatus.AVAILABLE) {
            UpdateDownloadAction(
                version = latest?.version.orEmpty(),
                state = apkState,
                onDownload = onDownload,
                onCancel = onCancel,
                onInstall = onInstall,
                modifier = Modifier.widthIn(max = 360.dp),
            )
            if (apkState !is ApkDownloadState.Downloading) {
                Spacer(modifier = Modifier.height(SonoraSpacing.xs))
                TextButton(onClick = onCheck) { Text(stringResource(R.string.settings_updates_check)) }
            }
        } else {
            FilledTonalButton(
                onClick = onCheck,
                enabled = status != UpdateStatus.CHECKING,
                modifier = Modifier.fillMaxWidth().widthIn(max = 360.dp),
            ) {
                Text(stringResource(R.string.settings_updates_check))
            }
        }
    }
}

@Composable
internal fun ReleaseNotesCard(
    release: ReleaseInfo,
    installed: Boolean,
    isLatest: Boolean,
    initiallyExpanded: Boolean,
) {
    var expanded by rememberSaveable(release.tag) { mutableStateOf(initiallyExpanded) }
    val arrow by animateFloatAsState(if (expanded) 180f else 0f, tween(SonoraMotion.MEDIUM_DURATION_MS), label = "arrow")
    val notes = remember(release.notes, release.tag) {
        if (ReleaseNotesFormatter.hasRealNotes(release.notes, release.tag)) {
            release.notes
        } else {
            null
        }
    }
    Surface(
        shape = SonoraShapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.72f),
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = SonoraSpacing.md, vertical = SonoraSpacing.xs),
    ) {
        Column(modifier = Modifier.clickable { expanded = !expanded }.padding(SonoraSpacing.md)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(SonoraSpacing.xs),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "v${release.version}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        if (isLatest) ReleasePill(stringResource(R.string.settings_updates_latest_badge), MaterialTheme.colorScheme.primary)
                        if (installed) ReleasePill(stringResource(R.string.settings_updates_installed_badge), MaterialTheme.colorScheme.tertiary)
                    }
                    release.publishedAt.take(10).takeIf { it.isNotBlank() }?.let {
                        Text(
                            text = it,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.rotate(arrow),
                )
            }
            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(tween(SonoraMotion.MEDIUM_DURATION_MS, easing = SonoraMotion.StandardEasing)) +
                    fadeIn(tween(SonoraMotion.MEDIUM_DURATION_MS)),
                exit = shrinkVertically(tween(SonoraMotion.MEDIUM_DURATION_MS, easing = SonoraMotion.StandardEasing)) +
                    fadeOut(tween(SonoraMotion.MEDIUM_DURATION_MS / 2)),
            ) {
                if (notes != null) {
                    com.kyawzinlinn.sonora.ui.components.ReleaseNotesText(
                        markdown = notes,
                        modifier = Modifier.padding(top = SonoraSpacing.sm),
                    )
                } else {
                    Text(
                        text = stringResource(R.string.settings_updates_no_notes),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = SonoraSpacing.sm),
                    )
                }
            }
        }
    }
}

@Composable
internal fun ReleasePill(text: String, color: Color) {
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(color.copy(alpha = 0.16f))
            .padding(horizontal = 8.dp, vertical = 2.dp),
    ) {
        Text(text = text, style = MaterialTheme.typography.labelSmall, color = color, maxLines = 1)
    }
}

