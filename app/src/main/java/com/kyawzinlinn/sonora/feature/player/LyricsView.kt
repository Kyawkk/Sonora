package com.kyawzinlinn.sonora.feature.player

import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kyawzinlinn.sonora.R
import com.kyawzinlinn.sonora.core.designsystem.component.EmptyState
import com.kyawzinlinn.sonora.core.designsystem.component.ErrorState
import com.kyawzinlinn.sonora.core.designsystem.component.LoadingState
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraMotion
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraShapes
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraSpacing
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraTheme
import com.kyawzinlinn.sonora.data.lyrics.LrcParser
import com.kyawzinlinn.sonora.data.lyrics.LyricsLine
import com.kyawzinlinn.sonora.data.lyrics.TrackLyrics
import com.kyawzinlinn.sonora.playback.model.PlaybackPosition
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlin.math.abs
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.rounded.OpenInFull

sealed interface LyricsUiState {
    data object Loading : LyricsUiState
    data object Empty : LyricsUiState
    data class Content(val lyrics: TrackLyrics) : LyricsUiState
    data class Error(val message: String) : LyricsUiState
}

@Composable
fun LyricsPane(
    uiState: LyricsUiState,
    positionFlow: Flow<PlaybackPosition>,
    onSeekTo: (Long) -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    onShareLyric: ((List<String>, Int) -> Unit)? = null,
    /** Large, centred lyrics for the full-screen mode. */
    fullScreen: Boolean = false,
    /** Shows an expand button that opens full-screen lyrics. */
    onExpand: (() -> Unit)? = null,
) {
    when (uiState) {
        LyricsUiState.Loading -> LoadingState(modifier = modifier)
        LyricsUiState.Empty -> EmptyState(
            title = stringResource(R.string.lyrics_title),
            subtitle = stringResource(R.string.lyrics_unavailable),
            icon = Icons.Rounded.Lyrics,
            modifier = modifier,
        )
        is LyricsUiState.Error -> ErrorState(
            title = stringResource(R.string.lyrics_title),
            message = uiState.message,
            retryLabel = stringResource(R.string.action_retry),
            onRetry = onRetry,
            modifier = modifier,
        )
        is LyricsUiState.Content -> Box(modifier = modifier) {
            if (uiState.lyrics.isSynced) {
                SyncedLyricsView(
                    lines = uiState.lyrics.syncedLines,
                    source = uiState.lyrics.source,
                    positionFlow = positionFlow,
                    onSeekTo = onSeekTo,
                    onShareLyric = onShareLyric,
                    fullScreen = fullScreen,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                PlainLyricsView(
                    text = uiState.lyrics.plainText,
                    source = uiState.lyrics.source,
                    onShareLyric = onShareLyric,
                    fullScreen = fullScreen,
                    modifier = Modifier.fillMaxSize(),
                )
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
                        contentDescription = stringResource(R.string.lyrics_full_screen),
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SyncedLyricsView(
    lines: List<LyricsLine>,
    source: String,
    positionFlow: Flow<PlaybackPosition>,
    onSeekTo: (Long) -> Unit,
    modifier: Modifier = Modifier,
    onShareLyric: ((List<String>, Int) -> Unit)? = null,
    fullScreen: Boolean = false,
) {
    val positionState = positionFlow.collectAsStateWithLifecycle(initialValue = PlaybackPosition())
    // Recompose only when the current line changes, not on every position tick.
    val activeIndex by androidx.compose.runtime.remember(lines) {
        androidx.compose.runtime.derivedStateOf {
            LrcParser.activeLineIndex(lines, positionState.value.positionMs)
        }
    }
    val listState = rememberLazyListState()
    val viewportHeight = listState.layoutInfo.viewportSize.height

    LaunchedEffect(activeIndex) {
        if (activeIndex in lines.indices) {
            listState.animateScrollToItem(
                index = activeIndex,
                // Full screen: keep the current line about a third of the way down.
                scrollOffset = if (fullScreen && viewportHeight > 0) -(viewportHeight / 3) else -180,
            )
        }
    }

    val allTextLines = androidx.compose.runtime.remember(lines) { lines.map { it.text } }

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            horizontal = if (fullScreen) SonoraSpacing.lg else SonoraSpacing.md,
            vertical = if (fullScreen) SonoraSpacing.xxl * 2 else SonoraSpacing.xl,
        ),
        verticalArrangement = Arrangement.spacedBy(if (fullScreen) SonoraSpacing.lg else SonoraSpacing.md),
    ) {
        itemsIndexed(
            items = lines,
            key = { index, line -> "${index}_${line.timestampMs}" },
        ) { index, line ->
            val distance = if (activeIndex >= 0) abs(index - activeIndex) else 1
            val isActive = index == activeIndex

            val targetScale = if (isActive) 1.0f else 0.94f
            val scale by animateFloatAsState(
                targetValue = targetScale,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessLow,
                ),
                label = "lyricScale",
            )

            val targetAlpha = when {
                isActive -> 1f
                distance == 1 -> 0.50f
                else -> 0.28f
            }
            val alpha by animateFloatAsState(
                targetValue = targetAlpha,
                animationSpec = tween(SonoraMotion.MEDIUM_DURATION_MS),
                label = "lyricAlpha",
            )

            val textColor by animateColorAsState(
                targetValue = if (isActive) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                animationSpec = tween(SonoraMotion.MEDIUM_DURATION_MS),
                label = "lyricColor",
            )

            val blurRadius = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !isActive && distance > 1) {
                1.5.dp
            } else {
                0.dp
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(SonoraShapes.medium)
                    .combinedClickable(
                        onClick = { onSeekTo(line.timestampMs) },
                        onLongClick = { onShareLyric?.invoke(allTextLines, index) },
                    )
                    .padding(vertical = SonoraSpacing.xxs, horizontal = SonoraSpacing.xs),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = line.text,
                    style = (if (fullScreen) MaterialTheme.typography.headlineLarge else MaterialTheme.typography.headlineSmall).copy(
                        fontWeight = if (isActive) FontWeight.Bold else FontWeight.SemiBold,
                    ),
                    color = textColor,
                    modifier = Modifier
                        .weight(1f)
                        .then(if (blurRadius > 0.dp) Modifier.blur(blurRadius) else Modifier)
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                            this.alpha = alpha
                            transformOrigin = TransformOrigin(0f, 0.5f)
                        },
                )
                if (isActive && onShareLyric != null) {
                    IconButton(
                        onClick = { onShareLyric(allTextLines, index) },
                        modifier = Modifier.size(32.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = stringResource(R.string.action_share),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
        item(key = "source") {
            Spacer(modifier = Modifier.height(SonoraSpacing.sm))
            Text(
                text = source,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = SonoraSpacing.xs),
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
    val plainLines = androidx.compose.runtime.remember(text) {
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
                text = stringResource(R.string.lyrics_not_synced),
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
                        contentDescription = stringResource(R.string.lyrics_share_card),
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

@Preview(showBackground = true)
@Composable
private fun SyncedLyricsViewPreview() {
    SonoraTheme(useDynamicColor = false) {
        Surface {
            SyncedLyricsView(
                lines = listOf(
                    LyricsLine(0L, "Waiting in a car"),
                    LyricsLine(4_000L, "Waiting for a ride in the dark"),
                    LyricsLine(8_000L, "The night city grows"),
                    LyricsLine(12_000L, "Look at the horizon glow"),
                ),
                source = "lrclib.net",
                positionFlow = flowOf(PlaybackPosition(positionMs = 4_500L, durationMs = 20_000L)),
                onSeekTo = {},
            )
        }
    }
}
