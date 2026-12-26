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


@Composable
internal fun ColumnScope.AndroidPlaybackExtras(state: AppPreferences, actions: SettingsActions) {
    val context = LocalContext.current
    var overlayGranted by remember { mutableStateOf(android.provider.Settings.canDrawOverlays(context)) }
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    androidx.compose.runtime.DisposableEffect(lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                overlayGranted = android.provider.Settings.canDrawOverlays(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    SettingsSwitchRow(
        title = stringResource(R.string.settings_lyrics_overlay),
        subtitle = stringResource(R.string.settings_lyrics_overlay_desc),
        checked = state.lyricsOverlayEnabled,
        onCheckedChange = actions.onLyricsOverlayChanged,
    )
    if (state.lyricsOverlayEnabled && !overlayGranted) {
        SettingsNavRow(
            title = stringResource(R.string.settings_lyrics_overlay_grant),
            subtitle = stringResource(R.string.settings_lyrics_overlay_grant_desc),
            onClick = { openOverlayPermission(context) },
        )
    }
    if (state.lyricsOverlayEnabled && isXiaomiFamily()) {
        SettingsNavRow(
            title = stringResource(R.string.settings_lyrics_overlay_popup),
            subtitle = stringResource(R.string.settings_lyrics_overlay_popup_desc),
            onClick = { openBackgroundPopupPermission(context) },
        )
    }
    if (isXiaomiFamily()) {
        SettingsNavRow(
            title = stringResource(R.string.settings_keep_alive_autostart),
            subtitle = stringResource(R.string.settings_keep_alive_autostart_desc),
            onClick = { openXiaomiAutostart(context) },
        )
        SettingsNavRow(
            title = stringResource(R.string.settings_keep_alive_battery),
            subtitle = stringResource(R.string.settings_keep_alive_battery_desc),
            onClick = { openXiaomiBattery(context) },
        )
    }
}

@Composable
internal fun ColumnScope.AndroidStorageExtras(actions: SettingsActions) {
    val context = LocalContext.current
    val restartMessage = stringResource(R.string.settings_stream_cache_restart)
    var streamCacheMb by remember { mutableStateOf(com.kyawzinlinn.sonora.playback.StreamCache.maxMb(context)) }
    ChoiceRow(
        title = stringResource(R.string.settings_stream_cache),
        options = listOf(
            0 to stringResource(R.string.settings_stream_cache_off),
            250 to "250 MB",
            1000 to "1 GB",
            2000 to "2 GB",
        ),
        selected = streamCacheMb,
        onSelect = { mb ->
            streamCacheMb = mb
            com.kyawzinlinn.sonora.playback.StreamCache.setMaxMb(context, mb)
            if (mb == 0) com.kyawzinlinn.sonora.playback.StreamCache.clear(context)
            actions.onShowMessage(restartMessage)
        },
    )
}

@Composable
internal fun ColumnScope.AndroidAboutExtras(actions: SettingsActions) {
    val context = LocalContext.current
    val crashReport = remember { com.kyawzinlinn.sonora.common.CrashLog.read(context) }
    if (crashReport != null) {
        SettingsNavRow(
            title = stringResource(R.string.settings_share_crash),
            subtitle = stringResource(R.string.settings_share_crash_desc),
            onClick = {
                val send = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_SUBJECT, "Sonora crash report")
                    putExtra(Intent.EXTRA_TEXT, crashReport)
                }
                runCatching {
                    context.startActivity(
                        Intent.createChooser(send, null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                    )
                }
            },
            showChevron = false,
        )
    }

}
