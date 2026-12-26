package com.kyawzinlinn.sonora.feature.player

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.CloseFullscreen
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import com.kyawzinlinn.sonora.ui.components.SonoraGlassSheet
import com.kyawzinlinn.sonora.ui.components.rememberCopyToClipboard
import com.kyawzinlinn.sonora.ui.components.rememberReadClipboard
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.kyawzinlinn.sonora.data.lyrics.LyricsRomanizer
import com.kyawzinlinn.sonora.data.lyrics.LyricsSource
import com.kyawzinlinn.sonora.playback.model.AudioDspSettings
import kotlinx.coroutines.flow.StateFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyawzinlinn.sonora.core.designsystem.component.EmptyState
import com.kyawzinlinn.sonora.core.designsystem.component.ErrorState
import com.kyawzinlinn.sonora.core.designsystem.component.verticalFadingEdge
import com.kyawzinlinn.sonora.core.designsystem.resources.Res
import com.kyawzinlinn.sonora.core.designsystem.resources.lyrics_close_full_screen
import com.kyawzinlinn.sonora.core.designsystem.resources.action_retry
import com.kyawzinlinn.sonora.core.designsystem.resources.lyrics_full_screen
import com.kyawzinlinn.sonora.core.designsystem.resources.lyrics_not_synced
import com.kyawzinlinn.sonora.core.designsystem.resources.lyrics_search_web
import com.kyawzinlinn.sonora.core.designsystem.resources.lyrics_share_card
import com.kyawzinlinn.sonora.core.designsystem.resources.lyrics_title
import com.kyawzinlinn.sonora.core.designsystem.resources.lyrics_unavailable
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraSpacing
import com.kyawzinlinn.sonora.playback.model.PlaybackPosition
import kotlinx.coroutines.flow.Flow
import org.jetbrains.compose.resources.stringResource
import kotlin.math.abs

data class LyricsOffsetStore(
    val offsetFor: (String) -> Long,
    val saveOffset: (String, Long) -> Unit,
)

val LocalLyricsOffsetStore = androidx.compose.runtime.staticCompositionLocalOf<LyricsOffsetStore?> { null }

class LyricsSourceController(
    val selectedSource: StateFlow<LyricsSource>,
    val selectSource: (LyricsSource) -> Unit,
    val onSaveCustomLrc: (String) -> Unit = {},
    val onClearCustomLrc: () -> Unit = {},
)

val LocalLyricsSourceController = androidx.compose.runtime.staticCompositionLocalOf<LyricsSourceController?> { null }

@Composable
fun LyricsPane(
    uiState: LyricsUiState,
    positionFlow: Flow<PlaybackPosition>,
    onSeekTo: (Long) -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    trackId: String? = null,
    onShareLyric: ((List<String>, Int) -> Unit)? = null,
    /** Large, centred lyrics for the full-screen mode. */
    fullScreen: Boolean = false,
    /** Shows an expand button that opens full-screen lyrics. */
    onExpand: (() -> Unit)? = null,
    /** Highlight colour for the current line (the artwork accent); defaults to the theme primary. */
    accentColor: Color = Color.Unspecified,
    /** Web search text ("title artist lyrics") offered when no lyrics were found. */
    searchQuery: String? = null,
) {
    val uriHandler = androidx.compose.ui.platform.LocalUriHandler.current
    val sourceController = LocalLyricsSourceController.current
    val copyToClipboard = rememberCopyToClipboard()
    val selectedSource by (sourceController?.selectedSource?.collectAsState()
        ?: remember { mutableStateOf(LyricsSource.AUTO) })
    var showSourcePicker by remember { mutableStateOf(false) }
    var showPasteLrcSheet by remember { mutableStateOf(false) }
    var copiedFeedback by remember { mutableStateOf(false) }
    LaunchedEffect(copiedFeedback) {
        if (copiedFeedback) {
            kotlinx.coroutines.delay(2000)
            copiedFeedback = false
        }
    }
    val lrcFilePicker = com.kyawzinlinn.sonora.feature.importspotify.rememberPlaylistFilePicker { _, content ->
        sourceController?.onSaveCustomLrc?.invoke(content)
    }
    val currentLyrics = (uiState as? LyricsUiState.Content)?.lyrics
    val currentCopyableLyrics = remember(currentLyrics) {
        currentLyrics?.let(::formatLyricsForCopy)?.takeIf { it.isNotBlank() }
    }

    if (showSourcePicker && sourceController != null) {
        LyricsSourcePickerSheet(
            selected = selectedSource,
            activeSourceName = currentLyrics?.source,
            hasCustomOrOffline = currentLyrics?.isOffline == true,
            canCopyLyrics = currentCopyableLyrics != null,
            onCopyLyrics = {
                currentCopyableLyrics?.let {
                    copyToClipboard(it)
                    copiedFeedback = true
                }
                showSourcePicker = false
            },
            onSelect = { source ->
                showSourcePicker = false
                sourceController.selectSource(source)
            },
            onImportFile = {
                showSourcePicker = false
                lrcFilePicker()
            },
            onPasteLrc = {
                showSourcePicker = false
                showPasteLrcSheet = true
            },
            onClearSaved = {
                showSourcePicker = false
                sourceController.onClearCustomLrc()
            },
            onDismiss = { showSourcePicker = false },
        )
    }
    if (showPasteLrcSheet && sourceController != null) {
        PasteLrcSheet(
            currentLyricsText = currentCopyableLyrics,
            onSave = { raw ->
                showPasteLrcSheet = false
                sourceController.onSaveCustomLrc(raw)
            },
            onDismiss = { showPasteLrcSheet = false },
        )
    }

    // Loading, empty and content cross-fade into each other instead of switching abruptly. The key is
    // the kind of state, so a state of the same kind never replays the transition.
    AnimatedContent(
        targetState = uiState,
        modifier = modifier,
        contentKey = { it::class },
        transitionSpec = {
            fadeIn(tween(380, delayMillis = 120)) togetherWith fadeOut(tween(160))
        },
        label = "lyricsState",
    ) { state ->
    when (state) {
        LyricsUiState.Loading -> LyricsSkeleton(modifier = Modifier.fillMaxSize())
        LyricsUiState.Empty -> Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                EmptyState(
                    title = stringResource(Res.string.lyrics_title),
                    subtitle = stringResource(Res.string.lyrics_unavailable),
                    icon = Icons.Rounded.Lyrics,
                    actionLabel = searchQuery?.let { stringResource(Res.string.lyrics_search_web) },
                    onAction = searchQuery?.let { q ->
                        {
                            runCatching {
                                uriHandler.openUri("https://www.google.com/search?q=" + encodeUrlComponent(q))
                            }
                        }
                    },
                )
                if (sourceController != null) {
                    Spacer(Modifier.height(SonoraSpacing.xs))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(SonoraSpacing.xs),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        androidx.compose.material3.OutlinedButton(onClick = { lrcFilePicker() }) {
                            Text("Import .lrc")
                        }
                        androidx.compose.material3.FilledTonalButton(onClick = { showPasteLrcSheet = true }) {
                            Text("Paste / Edit LRC")
                        }
                    }
                }
            }
            if (sourceController != null) {
                LyricsSourcePill(
                    selected = selectedSource,
                    activeSourceName = null,
                    onClick = { showSourcePicker = true },
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(SonoraSpacing.sm),
                )
            }
        }
        is LyricsUiState.Error -> Box(modifier = Modifier.fillMaxSize()) {
            ErrorState(
                title = stringResource(Res.string.lyrics_title),
                message = state.message,
                retryLabel = stringResource(Res.string.action_retry),
                onRetry = onRetry,
                modifier = Modifier.fillMaxSize(),
            )
            if (sourceController != null) {
                LyricsSourcePill(
                    selected = selectedSource,
                    activeSourceName = null,
                    onClick = { showSourcePicker = true },
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(SonoraSpacing.sm),
                )
            }
        }
        is LyricsUiState.Content -> {
            val canRomanize = remember(state.lyrics) {
                if (state.lyrics.isSynced) {
                    state.lyrics.syncedLines.any { LyricsRomanizer.hasRomanizableScript(it.text) }
                } else {
                    LyricsRomanizer.hasRomanizableScript(state.lyrics.plainText)
                }
            }
            val offsetStore = LocalLyricsOffsetStore.current
            val savedOffsetMs = remember(trackId, offsetStore) {
                trackId?.let { offsetStore?.offsetFor(it) } ?: 0L
            }
            var showRomanized by rememberSaveable(state.lyrics) { mutableStateOf(false) }
            var offsetMs by rememberSaveable(state.lyrics, savedOffsetMs) { mutableLongStateOf(savedOffsetMs) }
            var showOffsetControls by rememberSaveable(state.lyrics) { mutableStateOf(false) }
            val karaokeState by AudioDspSettings.karaokeState.collectAsState()
            var showKaraokeControls by remember { mutableStateOf(false) }
            val displayedSyncedLines = remember(state.lyrics, showRomanized) {
                if (!showRomanized || !state.lyrics.isSynced) {
                    state.lyrics.syncedLines
                } else {
                    state.lyrics.syncedLines.map { line ->
                        line.copy(text = LyricsRomanizer.romanize(line.text))
                    }
                }
            }
            val displayedPlainText = remember(state.lyrics, showRomanized) {
                if (!showRomanized || state.lyrics.isSynced) {
                    state.lyrics.plainText
                } else {
                    state.lyrics.plainText.lines().joinToString("\n") { LyricsRomanizer.romanize(it) }
                }
            }
            Column(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                ) {
                    if (state.lyrics.isSynced) {
                        SyncedLyricsView(
                            lines = displayedSyncedLines,
                            source = state.lyrics.source,
                            positionFlow = positionFlow,
                            onSeekTo = onSeekTo,
                            onShareLyric = onShareLyric,
                            fullScreen = fullScreen,
                            offsetMs = offsetMs,
                            accentColor = accentColor,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        PlainLyricsView(
                            text = displayedPlainText,
                            source = state.lyrics.source,
                            onShareLyric = onShareLyric,
                            fullScreen = fullScreen,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
                val hasBottomControls = state.lyrics.isOffline || canRomanize || state.lyrics.isSynced ||
                    sourceController != null || onExpand != null
                if (hasBottomControls) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = SonoraSpacing.sm, vertical = SonoraSpacing.xs),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(SonoraSpacing.xs),
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(SonoraSpacing.xs),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (state.lyrics.isOffline) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.72f),
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .clickable(onClick = onRetry)
                                            .padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.DownloadDone,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(14.dp),
                                        )
                                        Text(
                                            text = "Offline",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        Icon(
                                            imageVector = Icons.Rounded.Refresh,
                                            contentDescription = stringResource(Res.string.action_retry),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(14.dp),
                                        )
                                    }
                                }
                            }
                            if (canRomanize) {
                                Surface(
                                    shape = CircleShape,
                                    color = if (showRomanized) {
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.24f)
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.72f)
                                    },
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .clickable { showRomanized = !showRomanized }
                                            .padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Translate,
                                            contentDescription = "Romanize lyrics",
                                            tint = if (showRomanized) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(14.dp),
                                        )
                                        Text(
                                            text = "Romanize",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (showRomanized) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                            if (state.lyrics.isSynced) {
                                LyricsOffsetPill(
                                    offsetMs = offsetMs,
                                    expanded = showOffsetControls,
                                    onToggleExpanded = { showOffsetControls = !showOffsetControls },
                                    onOffsetChange = { delta ->
                                        val next = (offsetMs + delta).coerceIn(-10_000L, 10_000L)
                                        offsetMs = next
                                        trackId?.let { offsetStore?.saveOffset(it, next) }
                                    },
                                    onReset = {
                                        offsetMs = 0L
                                        trackId?.let { offsetStore?.saveOffset(it, 0L) }
                                    },
                                )
                            }
                            if (sourceController != null) {
                                LyricsSourcePill(
                                    selected = selectedSource,
                                    activeSourceName = state.lyrics.source,
                                    onClick = { showSourcePicker = true },
                                )
                            }
                            Surface(
                                shape = CircleShape,
                                color = if (karaokeState.enabled) {
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.24f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.72f)
                                },
                            ) {
                                Row(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .clickable { AudioDspSettings.setKaraokeEnabled(!karaokeState.enabled) }
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Mic,
                                        contentDescription = "Karaoke vocal reduction",
                                        tint = if (karaokeState.enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(14.dp),
                                    )
                                    Text(
                                        text = "Karaoke",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (karaokeState.enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    if (karaokeState.enabled) {
                                        Icon(
                                            imageVector = Icons.Rounded.Tune,
                                            contentDescription = "Adjust karaoke settings",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier
                                                .size(16.dp)
                                                .clip(CircleShape)
                                                .clickable { showKaraokeControls = true }
                                                .padding(1.dp),
                                        )
                                    }
                                }
                            }
                            if (currentCopyableLyrics != null) {
                                Surface(
                                    shape = CircleShape,
                                    color = if (copiedFeedback) {
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.24f)
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.72f)
                                    },
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .clickable {
                                                copyToClipboard(currentCopyableLyrics)
                                                copiedFeedback = true
                                            }
                                            .padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    ) {
                                        Icon(
                                            imageVector = if (copiedFeedback) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                                            contentDescription = "Copy lyrics",
                                            tint = if (copiedFeedback) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(14.dp),
                                        )
                                        Text(
                                            text = if (copiedFeedback) "Copied" else "Copy",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (copiedFeedback) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                        if (onExpand != null) {
                            IconButton(
                                onClick = onExpand,
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.85f)),
                            ) {
                                Icon(
                                    imageVector = if (fullScreen) Icons.Rounded.CloseFullscreen else Icons.Rounded.OpenInFull,
                                    contentDescription = stringResource(
                                        if (fullScreen) Res.string.lyrics_close_full_screen else Res.string.lyrics_full_screen,
                                    ),
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                }
                if (showKaraokeControls) {
                    KaraokeSettingsSheet(
                        onDismiss = { showKaraokeControls = false },
                    )
                }
            }
        }
    }
    }
}

/**
 * Placeholder lines shown while lyrics load: soft bars that breathe together. One animated value
 * drives every bar, read inside graphicsLayer, so the animation only redraws, never recomposes.
 */
@Composable
private fun LyricsSkeleton(modifier: Modifier = Modifier) {
    val pulse by rememberInfiniteTransition(label = "lyricsSkeleton").animateFloat(
        initialValue = 0.55f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(900, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "lyricsSkeletonPulse",
    )
    val widths = listOf(0.62f, 0.86f, 0.74f, 0.92f, 0.58f, 0.8f, 0.66f)
    val barColor = MaterialTheme.colorScheme.onSurface
    Column(
        modifier = modifier.padding(horizontal = SonoraSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterVertically),
    ) {
        widths.forEachIndexed { index, width ->
            // Brightest in the middle, like the line that would be active.
            val depth = 1f - abs(index - widths.size / 2) * 0.22f
            Box(
                modifier = Modifier
                    .fillMaxWidth(width)
                    .height(22.dp)
                    .graphicsLayer { alpha = pulse * depth.coerceAtLeast(0.25f) }
                    .clip(RoundedCornerShape(12.dp))
                    .background(barColor.copy(alpha = 0.16f)),
            )
        }
    }
}

@Composable
fun PlainLyricsView(
    text: String,
    source: String,
    modifier: Modifier = Modifier,
    onShareLyric: ((List<String>, Int) -> Unit)? = null,
    fullScreen: Boolean = false,
) {
    val plainLines = remember(text) {
        text.lines().map { it.trim() }.filter { it.isNotEmpty() }
    }
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalFadingEdge(topFraction = 0.08f, bottomFraction = 0.10f)
            .verticalScroll(rememberScrollState())
            .padding(SonoraSpacing.md),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Plain lyrics are the fallback when no timed version exists.
            Text(
                text = stringResource(Res.string.lyrics_not_synced),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
                    .padding(horizontal = SonoraSpacing.sm, vertical = SonoraSpacing.xxs),
            )
            Spacer(modifier = Modifier.weight(1f))
            if (onShareLyric != null && plainLines.isNotEmpty()) {
                IconButton(onClick = { onShareLyric(plainLines, 0) }) {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = stringResource(Res.string.lyrics_share_card),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(SonoraSpacing.sm))
        Text(
            text = text,
            style = if (fullScreen) {
                MaterialTheme.typography.headlineSmall.copy(lineHeight = 40.sp, fontWeight = FontWeight.SemiBold)
            } else {
                MaterialTheme.typography.titleMedium.copy(lineHeight = 30.sp)
            },
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(modifier = Modifier.height(SonoraSpacing.md))
        Text(
            text = source,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun LyricsOffsetPill(
    offsetMs: Long,
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
    onOffsetChange: (Long) -> Unit,
    onReset: () -> Unit,
) {
    val active = offsetMs != 0L
    val contentColor = if (active || expanded) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    Surface(
        shape = CircleShape,
        color = if (active || expanded) {
            MaterialTheme.colorScheme.primary.copy(alpha = 0.24f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.72f)
        },
        modifier = Modifier.animateContentSize(tween(220, easing = FastOutSlowInEasing)),
    ) {
        if (!expanded) {
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable(onClick = onToggleExpanded)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Tune,
                    contentDescription = "Adjust lyrics timing",
                    tint = contentColor,
                    modifier = Modifier.size(14.dp),
                )
                Text(
                    text = if (active) formatLyricsOffset(offsetMs) else "Sync",
                    style = MaterialTheme.typography.labelSmall,
                    color = contentColor,
                )
            }
        } else {
            Row(
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Remove,
                    contentDescription = "Delay lyrics by 0.25s",
                    tint = contentColor,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .clickable { onOffsetChange(-250L) }
                        .padding(9.dp),
                )
                Text(
                    text = formatLyricsOffset(offsetMs),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = contentColor,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(onClick = onReset)
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                )
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "Advance lyrics by 0.25s",
                    tint = contentColor,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .clickable { onOffsetChange(250L) }
                        .padding(9.dp),
                )
                Icon(
                    imageVector = Icons.Rounded.Tune,
                    contentDescription = "Close lyrics timing",
                    tint = contentColor,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onToggleExpanded)
                        .padding(9.dp),
                )
            }
        }
    }
}

private fun formatLyricsOffset(offsetMs: Long): String {
    if (offsetMs == 0L) return "0.0s"
    val sign = if (offsetMs > 0L) "+" else "-"
    val absMs = abs(offsetMs)
    val whole = absMs / 1000L
    val hundredths = (absMs % 1000L) / 10L
    val frac = when {
        hundredths == 0L -> "0"
        hundredths % 10L == 0L -> "${hundredths / 10L}"
        else -> hundredths.toString().padStart(2, '0')
    }
    return "$sign$whole.${frac}s"
}

@Composable
private fun LyricsSourcePill(
    selected: LyricsSource,
    activeSourceName: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val label = when {
        selected != LyricsSource.AUTO -> selected.displayName
        !activeSourceName.isNullOrBlank() -> activeSourceName
        else -> LyricsSource.AUTO.displayName
    }
    Surface(
        shape = CircleShape,
        color = if (selected != LyricsSource.AUTO) {
            MaterialTheme.colorScheme.primary.copy(alpha = 0.24f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.72f)
        },
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier
                .clip(CircleShape)
                .clickable(onClick = onClick)
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            val contentColor = if (selected != LyricsSource.AUTO) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = contentColor,
                maxLines = 1,
            )
            Icon(
                imageVector = Icons.Rounded.ExpandMore,
                contentDescription = "Select lyrics source",
                tint = contentColor,
                modifier = Modifier.size(14.dp),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LyricsSourcePickerSheet(
    selected: LyricsSource,
    activeSourceName: String?,
    hasCustomOrOffline: Boolean,
    canCopyLyrics: Boolean,
    onCopyLyrics: () -> Unit,
    onSelect: (LyricsSource) -> Unit,
    onImportFile: () -> Unit,
    onPasteLrc: () -> Unit,
    onClearSaved: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    SonoraGlassSheet(
        onDismiss = onDismiss,
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = SonoraSpacing.lg, vertical = SonoraSpacing.sm),
            verticalArrangement = Arrangement.spacedBy(SonoraSpacing.xs),
        ) {
            Text(
                text = "Lyrics source",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            )
            if (!activeSourceName.isNullOrBlank()) {
                Text(
                    text = "Currently showing: $activeSourceName",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(SonoraSpacing.xs))
            LyricsSource.entries.forEach { source ->
                val isSelected = source == selected
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (isSelected) {
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                    } else {
                        Color.Transparent
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onSelect(source) },
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = SonoraSpacing.md, vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = if (source == LyricsSource.AUTO) "Auto (Recommended)" else source.displayName,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                            ),
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                        )
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(SonoraSpacing.xs))
            Text(
                text = "Local LRC",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = SonoraSpacing.xs),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(SonoraSpacing.sm),
            ) {
                androidx.compose.material3.OutlinedButton(
                    onClick = onImportFile,
                    modifier = Modifier.weight(1f),
                ) {
                    Text("Import .lrc file")
                }
                androidx.compose.material3.FilledTonalButton(
                    onClick = onPasteLrc,
                    modifier = Modifier.weight(1f),
                ) {
                    Text("Paste / Edit LRC")
                }
            }
            if (canCopyLyrics || hasCustomOrOffline) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (canCopyLyrics) {
                        androidx.compose.material3.TextButton(onClick = onCopyLyrics) {
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.size(6.dp))
                            Text("Copy lyrics")
                        }
                    } else {
                        Spacer(Modifier.size(1.dp))
                    }
                    if (hasCustomOrOffline) {
                        androidx.compose.material3.TextButton(onClick = onClearSaved) {
                            Text("Remove saved lyrics", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
            Spacer(Modifier.height(SonoraSpacing.lg))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PasteLrcSheet(
    currentLyricsText: String?,
    onSave: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val readClipboard = rememberReadClipboard()
    var lrcText by remember { mutableStateOf("") }
    SonoraGlassSheet(
        onDismiss = onDismiss,
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = SonoraSpacing.lg, vertical = SonoraSpacing.sm),
            verticalArrangement = Arrangement.spacedBy(SonoraSpacing.sm),
        ) {
            Text(
                text = "Paste or edit LRC lyrics",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            )
            Text(
                text = "Paste synced [mm:ss.xx] LRC lines or load the current lyrics to add timestamps and save locally.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(SonoraSpacing.sm),
            ) {
                androidx.compose.material3.OutlinedButton(
                    onClick = {
                        readClipboard()?.takeIf { it.isNotBlank() }?.let { lrcText = it }
                    },
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ContentPaste,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.size(6.dp))
                    Text("Paste")
                }
                if (!currentLyricsText.isNullOrBlank()) {
                    androidx.compose.material3.FilledTonalButton(
                        onClick = { lrcText = currentLyricsText },
                    ) {
                        Text("Load current")
                    }
                }
            }
            val parsedCount = remember(lrcText) {
                if (lrcText.isBlank()) 0 else com.kyawzinlinn.sonora.data.lyrics.LrcParser.parse(lrcText).size
            }
            androidx.compose.material3.OutlinedTextField(
                value = lrcText,
                onValueChange = { lrcText = it },
                placeholder = { Text("[00:12.34] First line of lyrics...") },
                minLines = 6,
                maxLines = 12,
                modifier = Modifier.fillMaxWidth(),
            )
            if (lrcText.isNotBlank()) {
                Text(
                    text = if (parsedCount > 0) {
                        "Detected $parsedCount synced LRC lines"
                    } else {
                        "Plain text lyrics (no [mm:ss] timestamps detected)"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (parsedCount > 0) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(SonoraSpacing.sm, Alignment.End),
            ) {
                androidx.compose.material3.TextButton(onClick = onDismiss) {
                    Text("Cancel")
                }
                androidx.compose.material3.Button(
                    onClick = { onSave(lrcText) },
                    enabled = lrcText.isNotBlank(),
                ) {
                    Text("Save locally")
                }
            }
            Spacer(Modifier.height(SonoraSpacing.md))
        }
    }
}

private fun formatLyricsForCopy(lyrics: com.kyawzinlinn.sonora.data.lyrics.TrackLyrics): String {
    if (!lyrics.isSynced) return lyrics.plainText.trim()
    return lyrics.syncedLines.joinToString("\n") { line ->
        val totalMs = line.timestampMs.coerceAtLeast(0L)
        val minutes = totalMs / 60_000L
        val seconds = (totalMs % 60_000L) / 1_000L
        val centiseconds = (totalMs % 1_000L) / 10L
        val mm = minutes.toString().padStart(2, '0')
        val ss = seconds.toString().padStart(2, '0')
        val cc = centiseconds.toString().padStart(2, '0')
        "[$mm:$ss.$cc] ${line.text}"
    }
}

private fun encodeUrlComponent(text: String): String = buildString {
    for (byte in text.encodeToByteArray()) {
        val b = byte.toInt() and 0xFF
        val c = b.toChar()
        if (c in 'a'..'z' || c in 'A'..'Z' || c in '0'..'9' || c == '-' || c == '_' || c == '.' || c == '~') {
            append(c)
        } else {
            append('%')
            append("0123456789ABCDEF"[b shr 4])
            append("0123456789ABCDEF"[b and 15])
        }
    }
}
