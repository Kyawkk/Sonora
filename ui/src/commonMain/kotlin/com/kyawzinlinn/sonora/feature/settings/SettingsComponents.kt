package com.kyawzinlinn.sonora.feature.settings

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import com.kyawzinlinn.sonora.core.designsystem.theme.sonoraClickable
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.SystemUpdate
import com.kyawzinlinn.sonora.ui.components.SonoraConfirmSheet
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kyawzinlinn.sonora.core.designsystem.component.ArtworkThumbnail
import com.kyawzinlinn.sonora.core.designsystem.component.SonoraAnimatedListItem
import com.kyawzinlinn.sonora.core.designsystem.component.SonoraPillTab
import com.kyawzinlinn.sonora.core.designsystem.component.SonoraSegment
import com.kyawzinlinn.sonora.core.designsystem.component.SonoraSegmentedControl
import com.kyawzinlinn.sonora.core.designsystem.resources.Res
import com.kyawzinlinn.sonora.core.designsystem.resources.action_back
import com.kyawzinlinn.sonora.core.designsystem.resources.action_cancel
import com.kyawzinlinn.sonora.core.designsystem.resources.action_clear_all
import com.kyawzinlinn.sonora.core.designsystem.resources.download_status_cancelled
import com.kyawzinlinn.sonora.core.designsystem.resources.download_status_completed
import com.kyawzinlinn.sonora.core.designsystem.resources.download_status_downloading
import com.kyawzinlinn.sonora.core.designsystem.resources.download_status_failed
import com.kyawzinlinn.sonora.core.designsystem.resources.download_status_queued
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_audio_quality_high
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_audio_quality_low
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_audio_quality_medium
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_automatic_value
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_device_language
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_downloaded_tracks_title
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_no_downloads
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_remove_download
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_summary_storage
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraMotion
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraShapes
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraSpacing
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraTheme
import com.kyawzinlinn.sonora.core.designsystem.theme.ThemeModeConfig
import com.kyawzinlinn.sonora.data.local.entity.DownloadStatus
import com.kyawzinlinn.sonora.data.preferences.AppPreferences
import com.kyawzinlinn.sonora.domain.model.AudioQualityConfig
import com.kyawzinlinn.sonora.domain.repository.DownloadItem
import com.kyawzinlinn.sonora.ui.components.LocalMiniPlayerBottomPadding
import com.kyawzinlinn.sonora.ui.components.PlatformBackHandler
import com.kyawzinlinn.sonora.ui.components.SonoraGlassSheet
import com.kyawzinlinn.sonora.ui.components.sonoraTopBarGlass
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

/** Centred, width-limited scrolling column that clears the mini player. */
@Composable
fun SettingsScrollColumn(
    modifier: Modifier = Modifier,
    scrollState: ScrollState = rememberScrollState(),
    topPadding: Dp = 0.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = SonoraSpacing.contentMaxWidth)
                .fillMaxWidth()
                .padding(
                    top = SonoraSpacing.sm + topPadding,
                    bottom = SonoraSpacing.lg + LocalMiniPlayerBottomPadding.current,
                ),
            content = content,
        )
    }
}

@Composable
fun SettingsSubPage(
    title: String,
    onBack: (() -> Unit)?,
    grouped: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    val haze = rememberHazeState()
    val scroll = rememberScrollState()
    val density = LocalDensity.current
    val glassAfterPx = with(density) { 40.dp.toPx() }
    var headerHeight by remember { mutableStateOf(64.dp) }
    val hairline = MaterialTheme.colorScheme.outlineVariant

    Box(modifier = Modifier.fillMaxSize()) {
        SettingsScrollColumn(
            modifier = Modifier.hazeSource(haze),
            scrollState = scroll,
            topPadding = headerHeight,
        ) {
            if (grouped) SettingsGroupCard(content = content) else content()
        }
        // Stays put; turns into progressive frosted blur once content scrolls under it.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .sonoraTopBarGlass(
                    hazeState = haze,
                    scrollProgressProvider = { scroll.value / glassAfterPx },
                )
                .onSizeChanged { headerHeight = with(density) { it.height.toDp() } }
                .statusBarsPadding()
                .padding(start = SonoraSpacing.xs, end = SonoraSpacing.xs, top = SonoraSpacing.xs, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (onBack != null) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(Res.string.action_back),
                    )
                }
                Spacer(modifier = Modifier.width(SonoraSpacing.xs))
            } else {
                Spacer(modifier = Modifier.width(SonoraSpacing.md).height(48.dp))
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** Rounded container that groups a few rows on the Settings home. */
@Composable
fun SettingsGroupCard(content: @Composable ColumnScope.() -> Unit) {
    Surface(
        shape = SonoraShapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.68f),
        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = SonoraSpacing.md, vertical = SonoraSpacing.xs),
    ) {
        Column(modifier = Modifier.padding(vertical = SonoraSpacing.xxs), content = content)
    }
}

@Composable
fun SettingsGroupRow(
    icon: ImageVector,
    title: String,
    summary: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .sonoraClickable(pressedScale = 0.985f, onClick = onClick)
            .padding(horizontal = SonoraSpacing.md, vertical = SonoraSpacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp),
            )
        }
        Spacer(modifier = Modifier.width(SonoraSpacing.md))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (summary.isNotBlank()) {
                Text(
                    text = summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
fun SettingsNavRow(
    title: String,
    onClick: () -> Unit,
    subtitle: String? = null,
    showChevron: Boolean = true,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 56.dp)
            .sonoraClickable(pressedScale = 0.985f, onClick = onClick)
            .padding(horizontal = SonoraSpacing.md, vertical = SonoraSpacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (showChevron) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
fun SettingsSwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    subtitle: String? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 56.dp)
            .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange)
            .padding(horizontal = SonoraSpacing.md, vertical = SonoraSpacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(modifier = Modifier.width(SonoraSpacing.sm))
        // The whole row toggles; the switch only mirrors the state.
        Switch(checked = checked, onCheckedChange = null)
    }
}

/** A titled row of pill chips for picking one value. */
@Composable
fun <T> ChoiceRow(
    title: String,
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    subtitle: String? = null,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = SonoraSpacing.md, vertical = SonoraSpacing.sm),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        if (!subtitle.isNullOrBlank()) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(modifier = Modifier.height(SonoraSpacing.xs))
        val segments = remember(options) {
            options.map { (value, label) -> SonoraSegment(value, label) }
        }
        SonoraSegmentedControl(
            segments = segments,
            selectedValue = selected,
            onSelect = onSelect,
            containerColor = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.55f),
            borderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
            indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.24f),
            selectedContentColor = MaterialTheme.colorScheme.onSurface,
            unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            equalWidth = true,
            segmentHeight = 36.dp,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
fun FooterNote(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = SonoraSpacing.md, vertical = SonoraSpacing.sm),
    )
}

@Composable
fun ConfirmDialog(
    title: String,
    text: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    SonoraConfirmSheet(
        title = title,
        message = text,
        confirmLabel = confirmLabel,
        cancelLabel = stringResource(Res.string.action_cancel),
        onConfirm = onConfirm,
        onDismiss = onDismiss,
    )
}

/** Region / language picker in the app's frosted sheet; tapping an option picks it. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OptionPickerDialog(
    title: String,
    options: List<String?>,
    selected: String?,
    label: @Composable (String?) -> String,
    onSelect: (String?) -> Unit,
    onDismiss: () -> Unit,
) {
    SonoraGlassSheet(onDismiss = onDismiss) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = SonoraSpacing.md, vertical = SonoraSpacing.xs),
        )
        val listState = rememberLazyListState(
            initialFirstVisibleItemIndex = options.indexOf(selected).coerceAtLeast(0).let { (it - 2).coerceAtLeast(0) },
        )
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 480.dp),
        ) {
            items(options, key = { it ?: "auto" }) { option ->
                val isSelected = option == selected
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .selectable(selected = isSelected, role = Role.RadioButton, onClick = { onSelect(option) })
                        .padding(horizontal = SonoraSpacing.lg, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = label(option),
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DownloadsSheet(
    downloads: List<DownloadItem>,
    storageStats: StorageStats,
    onRemoveDownload: (String) -> Unit,
    onClearAll: () -> Unit,
    onDismiss: () -> Unit,
) {
    SonoraGlassSheet(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = SonoraSpacing.md)
                .padding(bottom = SonoraSpacing.lg),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(Res.string.settings_downloaded_tracks_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = stringResource(
                            Res.string.settings_summary_storage,
                            downloads.size,
                            storageStats.formattedDownloads(),
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (downloads.isNotEmpty()) {
                    TextButton(onClick = onClearAll) {
                        Text(stringResource(Res.string.action_clear_all))
                    }
                }
            }
            Spacer(modifier = Modifier.height(SonoraSpacing.sm))
            if (downloads.isEmpty()) {
                Text(
                    text = stringResource(Res.string.settings_no_downloads),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = SonoraSpacing.lg),
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp),
                    verticalArrangement = Arrangement.spacedBy(SonoraSpacing.xs),
                ) {
                    itemsIndexed(downloads, key = { _, it -> it.song.id }) { index, item ->
                        SonoraAnimatedListItem(index = index, modifier = Modifier.animateItem()) {
                            DownloadRow(item = item, onRemove = { onRemoveDownload(item.song.id) })
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DownloadRow(item: DownloadItem, onRemove: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = SonoraSpacing.xxs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ArtworkThumbnail(
            imageUrl = item.song.artworkUrl,
            contentDescription = item.song.title,
            size = 48.dp,
        )
        Spacer(modifier = Modifier.width(SonoraSpacing.sm))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.song.title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            val size = remember(item.localFilePath, item.status) {
                item.localFilePath?.let { fileSizeBytes(it) } ?: 0L
            }
            val statusText = when (item.status) {
                DownloadStatus.QUEUED -> stringResource(Res.string.download_status_queued)
                DownloadStatus.DOWNLOADING -> stringResource(Res.string.download_status_downloading, item.progressPercent)
                DownloadStatus.COMPLETED -> if (size > 0L) {
                    "${item.song.artist} • ${formatShortFileSize(size)}"
                } else {
                    "${item.song.artist} • ${stringResource(Res.string.download_status_completed)}"
                }
                DownloadStatus.FAILED -> "${item.song.artist} • ${stringResource(Res.string.download_status_failed)}"
                DownloadStatus.CANCELLED -> "${item.song.artist} • ${stringResource(Res.string.download_status_cancelled)}"
            }
            Text(
                text = statusText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (item.status == DownloadStatus.DOWNLOADING) {
                Spacer(modifier = Modifier.height(4.dp))
                LinearProgressIndicator(
                    progress = { (item.progressPercent / 100f).coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        IconButton(onClick = onRemove) {
            Icon(
                imageVector = Icons.Rounded.DeleteOutline,
                contentDescription = stringResource(Res.string.settings_remove_download),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Labels
// ---------------------------------------------------------------------------------------------

@Composable
fun qualityLabel(quality: AudioQualityConfig): String = when (quality) {
    AudioQualityConfig.LOW -> stringResource(Res.string.settings_audio_quality_low)
    AudioQualityConfig.MEDIUM -> stringResource(Res.string.settings_audio_quality_medium)
    AudioQualityConfig.HIGH -> stringResource(Res.string.settings_audio_quality_high)
}

/** "Automatic (Vietnam)" or the country's name in the device language. */
@Composable
fun regionLabel(region: String?, automaticRegion: String): String =
    if (region == null) {
        stringResource(Res.string.settings_automatic_value, countryName(automaticRegion))
    } else {
        countryName(region)
    }

/** "Device language" or the language's own name ("한국어", "Tiếng Việt"). */
@Composable
fun languageLabel(language: String?): String =
    if (language == null) {
        stringResource(Res.string.settings_device_language)
    } else {
        platformLanguageName(language)
    }

fun countryName(code: String): String = platformCountryName(code).takeIf { it.isNotBlank() } ?: code

/** Regions offered in Settings (YouTube Music "gl" codes). */
val CONTENT_REGIONS = listOf(
    "US", "GB", "CA", "AU", "IN", "KR", "JP", "VN", "TH", "MM", "ID", "PH", "MY", "SG",
    "TW", "HK", "BR", "MX", "ES", "FR", "DE", "IT", "NL", "TR", "SA", "AE", "NG", "ZA",
)

/** Languages offered in Settings (YouTube Music "hl" codes). */
val CONTENT_LANGUAGES = listOf(
    "en", "en-GB", "ko", "ja", "vi", "th", "my", "hi", "id", "ms", "fil",
    "zh-CN", "zh-TW", "es", "pt-BR", "fr", "de", "it", "tr", "ar",
)
