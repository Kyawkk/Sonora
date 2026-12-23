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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.kyawzinlinn.sonora.data.lyrics.LyricsRomanizer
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
import com.kyawzinlinn.sonora.core.designsystem.resources.Res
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
        LyricsUiState.Empty -> EmptyState(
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
            modifier = Modifier.fillMaxSize(),
        )
        is LyricsUiState.Error -> ErrorState(
            title = stringResource(Res.string.lyrics_title),
            message = state.message,
            retryLabel = stringResource(Res.string.action_retry),
            onRetry = onRetry,
            modifier = Modifier.fillMaxSize(),
        )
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
            Box(modifier = Modifier.fillMaxSize()) {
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
            Row(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(SonoraSpacing.sm),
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
            }
            if (onExpand != null) {
                IconButton(
                    onClick = onExpand,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(SonoraSpacing.sm)
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.85f)),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.OpenInFull,
                        contentDescription = stringResource(Res.string.lyrics_full_screen),
                        modifier = Modifier.size(20.dp),
                    )
                }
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
                        .size(22.dp)
                        .clip(CircleShape)
                        .clickable { onOffsetChange(-250L) }
                        .padding(3.dp),
                )
                Text(
                    text = formatLyricsOffset(offsetMs),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = contentColor,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(onClick = onReset)
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                )
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "Advance lyrics by 0.25s",
                    tint = contentColor,
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .clickable { onOffsetChange(250L) }
                        .padding(3.dp),
                )
                Icon(
                    imageVector = Icons.Rounded.Tune,
                    contentDescription = "Close lyrics timing",
                    tint = contentColor,
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onToggleExpanded)
                        .padding(3.dp),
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
