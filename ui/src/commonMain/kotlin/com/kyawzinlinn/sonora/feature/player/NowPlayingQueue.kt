package com.kyawzinlinn.sonora.feature.player

import com.kyawzinlinn.sonora.core.designsystem.resources.Res
import com.kyawzinlinn.sonora.core.designsystem.resources.player_clear_up_next
import com.kyawzinlinn.sonora.core.designsystem.resources.player_history
import com.kyawzinlinn.sonora.core.designsystem.resources.player_now_playing
import com.kyawzinlinn.sonora.core.designsystem.resources.player_queue
import com.kyawzinlinn.sonora.core.designsystem.resources.player_queue_empty
import com.kyawzinlinn.sonora.core.designsystem.resources.player_remove_from_queue
import com.kyawzinlinn.sonora.core.designsystem.resources.player_up_next
import com.kyawzinlinn.sonora.core.designsystem.resources.queue_drag_to_reorder
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.ui.semantics.contentDescription
import com.kyawzinlinn.sonora.data.local.entity.DownloadStatus
import com.kyawzinlinn.sonora.domain.repository.DownloadItem
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import com.kyawzinlinn.sonora.core.designsystem.component.verticalFadingEdge
import com.kyawzinlinn.sonora.ui.components.SonoraGlassEdgeBox
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import com.kyawzinlinn.sonora.ui.components.LocalHazeState
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.materials.HazeMaterials
import dev.chrisbanes.haze.rememberHazeState
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.foundation.gestures.scrollBy
import kotlinx.coroutines.isActive
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kyawzinlinn.sonora.core.designsystem.component.ArtworkThumbnail
import com.kyawzinlinn.sonora.core.designsystem.component.EmptyState
import com.kyawzinlinn.sonora.core.designsystem.component.SonoraSeekBar
import com.kyawzinlinn.sonora.core.designsystem.component.TrackRow
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraMotion
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraShapes
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraSpacing
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraTheme
import com.kyawzinlinn.sonora.core.designsystem.theme.tabularNums
import com.kyawzinlinn.sonora.playback.model.PlaybackPosition
import com.kyawzinlinn.sonora.playback.model.PlaybackSnapshot
import com.kyawzinlinn.sonora.playback.model.PlaybackStatus
import com.kyawzinlinn.sonora.playback.model.PlaybackTrack
import com.kyawzinlinn.sonora.playback.model.RepeatModeConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.TextButton
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.zIndex
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.LazyListScope
import com.kyawzinlinn.sonora.domain.model.SongItem
import com.kyawzinlinn.sonora.ui.components.BlurredArtworkBackdrop
import com.kyawzinlinn.sonora.ui.components.LightSystemBarIconsWhile
import com.kyawzinlinn.sonora.ui.components.PlatformBackHandler
import com.kyawzinlinn.sonora.ui.components.ImmersiveArtworkTheme
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import com.kyawzinlinn.sonora.ui.components.ImmersiveArtworkBackground

/** What the drag in progress may do: its first and last allowed slots and how to move a song. */
class QueueDragSpec(
    val min: () -> Int,
    val max: () -> Int,
    val move: (Int, Int) -> Unit,
)

@Composable
fun QueuePane(
    queue: List<PlaybackTrack>,
    currentIndex: Int,
    onQueueItemClick: (Int) -> Unit,
    onRemoveQueueItem: (Int) -> Unit,
    onMoveQueueItem: (Int, Int) -> Unit,
    modifier: Modifier = Modifier,
    upcoming: List<SongItem> = emptyList(),
    onUpcomingClick: (Int) -> Unit = {},
    onRemoveUpcoming: (Int) -> Unit = {},
    onMoveUpcoming: (Int, Int) -> Unit = { _, _ -> },
    onClearUpNext: (() -> Unit)? = null,
    showCurrentTrack: Boolean = true,
) {
    if (queue.isEmpty() && upcoming.isEmpty()) {
        EmptyState(
            title = stringResource(Res.string.player_queue),
            subtitle = stringResource(Res.string.player_queue_empty),
            icon = Icons.AutoMirrored.Rounded.QueueMusic,
            modifier = modifier,
        )
        return
    }

    // Stable keys (song id + occurrence) so moves and removals animate instead of every row
    // below being treated as a brand-new item.
    val entries = remember(queue) {
        val seen = HashMap<String, Int>()
        queue.map { track ->
            val n = (seen[track.id] ?: 0) + 1
            seen[track.id] = n
            QueueEntry(key = "q:${track.id}#$n", track = track)
        }
    }
    // Playlist songs not loaded into the player yet; they continue "Up next".
    val waitingKeys = remember(upcoming) {
        val seen = HashMap<String, Int>()
        upcoming.map { song ->
            val n = (seen[song.id] ?: 0) + 1
            seen[song.id] = n
            "w:${song.id}#$n"
        }
    }
    val safeCurrent = currentIndex.coerceIn(0, (queue.size - 1).coerceAtLeast(0))
    val loadedUpNext = (queue.lastIndex - safeCurrent).coerceAtLeast(0)
    val upNextCount = loadedUpNext + upcoming.size
    val upNextMinutes = remember(queue, safeCurrent, upcoming) {
        (queue.drop(safeCurrent + 1).sumOf { it.durationMs } + upcoming.sumOf { it.durationMs }) / 60_000
    }

    val listState = rememberLazyListState()
    // Open on the song that's playing (history above it is one scroll away).
    LaunchedEffect(showCurrentTrack) {
        val targetIndex = if (showCurrentTrack) {
            (safeCurrent + if (safeCurrent > 0) 1 else 0).coerceAtLeast(0)
        } else {
            0
        }
        listState.scrollToItem(index = targetIndex)
    }

    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()

    // --- Drag to reorder -------------------------------------------------------------------
    // The row follows the finger exactly: its offset is "where the finger wants it" minus "where
    // the list has actually laid it out", so it never jumps when it swaps places or the list
    // scrolls. Moves are counted locally ([virtualPos]) because the player confirms each move a
    // moment later; reading the row's index from the list mid-drag could repeat a move or move
    // the wrong song when dragging fast.
    var draggingKey by remember { mutableStateOf<String?>(null) }
    var dragSpec by remember { mutableStateOf<QueueDragSpec?>(null) }
    var fingerTravel by remember { mutableFloatStateOf(0f) }
    var scrolledDuring by remember { mutableFloatStateOf(0f) }
    var dragStartOffset by remember { mutableIntStateOf(0) }
    var dragStartPos by remember { mutableIntStateOf(0) }
    var virtualPos by remember { mutableIntStateOf(0) }
    var dragRowPx by remember { mutableFloatStateOf(0f) }
    var releasedKey by remember { mutableStateOf<String?>(null) }
    val releaseOffset = remember { Animatable(0f) }

    fun itemInfo(key: String) = listState.layoutInfo.visibleItemsInfo.firstOrNull { it.key == key }

    /** Vertical offset to draw [key] at: follows the finger while dragged, eases home after release. */
    fun dragOffset(key: String): Float = when (key) {
        draggingKey -> itemInfo(key)?.let { dragStartOffset + fingerTravel - it.offset } ?: 0f
        releasedKey -> releaseOffset.value
        else -> 0f
    }

    /** Swaps the dragged song with its neighbour each time it is more than ~60 % of a row past it. */
    fun settleDrag() {
        val spec = dragSpec ?: return
        val rowPx = dragRowPx.takeIf { it > 0f } ?: return
        val desiredTop = dragStartOffset + fingerTravel + scrolledDuring
        var guard = 0
        while (guard++ < 12) {
            val currentTop = dragStartOffset + (virtualPos - dragStartPos) * rowPx
            val diff = desiredTop - currentTop
            if (diff > rowPx * 0.6f && virtualPos < spec.max()) {
                spec.move(virtualPos, virtualPos + 1)
                virtualPos++
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            } else if (diff < -rowPx * 0.6f && virtualPos > spec.min()) {
                spec.move(virtualPos, virtualPos - 1)
                virtualPos--
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            } else {
                break
            }
        }
    }

    fun endDrag() {
        val key = draggingKey ?: return
        val residual = dragOffset(key)
        draggingKey = null
        dragSpec = null
        fingerTravel = 0f
        scrolledDuring = 0f
        releasedKey = key
        scope.launch {
            releaseOffset.snapTo(residual)
            releaseOffset.animateTo(0f, spring(dampingRatio = 0.8f, stiffness = 500f))
            if (releasedKey == key) releasedKey = null
        }
    }

    // Near the top or bottom edge the list scrolls on its own, faster the closer the row gets,
    // so a song can be carried through a long queue in one drag.
    LaunchedEffect(draggingKey) {
        val key = draggingKey ?: return@LaunchedEffect
        val edge = with(density) { 72.dp.toPx() }
        while (isActive && draggingKey == key) {
            withFrameNanos { }
            val info = itemInfo(key) ?: continue
            val layout = listState.layoutInfo
            val top = dragStartOffset + fingerTravel
            val bottom = top + info.size
            val speed = when {
                bottom > layout.viewportEndOffset - edge ->
                    ((bottom - (layout.viewportEndOffset - edge)) / edge).coerceIn(0f, 1f) * 24f
                top < layout.viewportStartOffset + edge ->
                    -((layout.viewportStartOffset + edge - top) / edge).coerceIn(0f, 1f) * 24f
                else -> 0f
            }
            if (speed != 0f) {
                scrolledDuring += listState.scrollBy(speed)
                settleDrag()
            }
        }
    }

    /** Drag-handle gesture for one row. */
    fun dragHandle(
        key: String,
        position: () -> Int,
        minPosition: () -> Int,
        maxPosition: () -> Int,
        move: (Int, Int) -> Unit,
    ): Modifier = Modifier.pointerInput(key) {
        detectVerticalDragGestures(
            onDragStart = {
                val info = itemInfo(key) ?: return@detectVerticalDragGestures
                dragRowPx = info.size.toFloat()
                dragStartOffset = info.offset
                dragStartPos = position()
                virtualPos = dragStartPos
                fingerTravel = 0f
                scrolledDuring = 0f
                dragSpec = QueueDragSpec(minPosition, maxPosition, move)
                releasedKey = null
                draggingKey = key
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            },
            onDragEnd = { if (draggingKey == key) endDrag() },
            onDragCancel = { if (draggingKey == key) endDrag() },
            onVerticalDrag = { change, dragAmount ->
                change.consume()
                if (draggingKey == key) {
                    fingerTravel += dragAmount
                    settleDrag()
                }
            },
        )
    }

    val upNextHeader: LazyListScope.() -> Unit = {
        if (upNextCount > 0) {
            item(key = "hdr_next", contentType = "queue_header") {
                QueueHeader(
                    title = stringResource(Res.string.player_up_next),
                    detail = buildString {
                        append(if (upNextCount == 1) "1 song" else "$upNextCount songs")
                        if (upNextMinutes > 0) append(" · $upNextMinutes min")
                    },
                    actionLabel = stringResource(Res.string.player_clear_up_next),
                    onAction = onClearUpNext ?: {
                        // Remove from the end so indices stay valid.
                        for (i in queue.lastIndex downTo safeCurrent + 1) onRemoveQueueItem(i)
                    },
                    modifier = Modifier.animateItem(),
                )
            }
            item(key = "hdr_mood_filter", contentType = "queue_mood_filter") {
                QueueMoodFilterRow(modifier = Modifier.animateItem())
            }
        }
    }

    SonoraGlassEdgeBox(
        listState = listState,
        modifier = modifier,
    ) { edgeSourceModifier ->
    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .then(edgeSourceModifier)
            .verticalFadingEdge(listState = listState, topEdgeLength = 44.dp, bottomEdgeLength = 44.dp),
    ) {
        if (queue.isEmpty() || !showCurrentTrack) upNextHeader()
        if (showCurrentTrack && safeCurrent > 0) {
            item(key = "hdr_history", contentType = "queue_header") {
                QueueHeader(title = stringResource(Res.string.player_history), modifier = Modifier.animateItem())
            }
        }
        entries.forEachIndexed { index, entry ->
            if (!showCurrentTrack && index <= safeCurrent) return@forEachIndexed
            if (showCurrentTrack && index == safeCurrent) {
                item(key = "hdr_now", contentType = "queue_header") {
                    QueueHeader(title = stringResource(Res.string.player_now_playing), modifier = Modifier.animateItem())
                }
            }
            item(key = entry.key, contentType = "queue_track_row") {
                val position by rememberUpdatedState(index)
                // Read inside the drag gesture, which outlives individual recompositions.
                val lastPosition by rememberUpdatedState(queue.lastIndex)
                val firstMovablePosition by rememberUpdatedState(safeCurrent + 1)
                val isUpNext = index > safeCurrent
                com.kyawzinlinn.sonora.core.designsystem.component.SonoraAnimatedListItem(index = index) {
                    QueueRow(
                        title = entry.track.title,
                        artist = entry.track.artist,
                        artworkUrl = entry.track.artworkUrl,
                        durationMs = entry.track.durationMs,
                        isCurrent = index == safeCurrent,
                        isHistory = index < safeCurrent,
                        isDragging = draggingKey == entry.key,
                        isLifted = draggingKey == entry.key || releasedKey == entry.key,
                        dragOffsetY = { dragOffset(entry.key) },
                        onClick = { onQueueItemClick(position) },
                        onRemove = if (index == safeCurrent) null else ({ onRemoveQueueItem(position) }),
                        dragHandle = if (isUpNext) {
                            dragHandle(
                                key = entry.key,
                                position = { position },
                                minPosition = { firstMovablePosition },
                                maxPosition = { lastPosition },
                                move = onMoveQueueItem,
                            )
                        } else {
                            null
                        },
                    )
                }
            }
            if (index == safeCurrent) upNextHeader()
        }
        if (loadedUpNext > 0 && upcoming.isNotEmpty()) {
            item(key = "upcoming_source_divider", contentType = "queue_sub_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = SonoraSpacing.lg, vertical = SonoraSpacing.xs),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(SonoraSpacing.sm),
                ) {
                    androidx.compose.material3.HorizontalDivider(
                        modifier = Modifier.weight(1f),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                    )
                    Text(
                        text = "Continuing from playlist",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                    )
                    androidx.compose.material3.HorizontalDivider(
                        modifier = Modifier.weight(1f),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                    )
                }
            }
        }
        // The rest of the playlist, loaded into the player a few songs at a time as it plays.
        upcoming.forEachIndexed { pos, song ->
            val key = waitingKeys[pos]
            item(key = key, contentType = "queue_track_row") {
                val position by rememberUpdatedState(pos)
                val lastPosition by rememberUpdatedState(upcoming.lastIndex)
                QueueRow(
                    title = song.title,
                    artist = song.artist,
                    artworkUrl = song.artworkUrl,
                    durationMs = song.durationMs,
                    isCurrent = false,
                    isHistory = false,
                    isDragging = draggingKey == key,
                    isLifted = draggingKey == key || releasedKey == key,
                    dragOffsetY = { dragOffset(key) },
                    onClick = { onUpcomingClick(position) },
                    onRemove = { onRemoveUpcoming(position) },
                    dragHandle = dragHandle(
                        key = key,
                        position = { position },
                        minPosition = { 0 },
                        maxPosition = { lastPosition },
                        move = onMoveUpcoming,
                    ),
                )
            }
        }
    }
    }
}

/** One queue row: swipe left to remove, optional drag handle, lifted while dragged. */
@Composable
fun LazyItemScope.QueueRow(
    title: String,
    artist: String,
    artworkUrl: String?,
    durationMs: Long,
    isCurrent: Boolean,
    isHistory: Boolean,
    isDragging: Boolean,
    isLifted: Boolean,
    dragOffsetY: () -> Float,
    onClick: () -> Unit,
    onRemove: (() -> Unit)?,
    dragHandle: Modifier?,
) {
    val elevation by animateDpAsState(if (isDragging) 10.dp else 0.dp, label = "queueDragElevation")
    val removeLabel = stringResource(Res.string.player_remove_from_queue)
    QueueSwipeToRemove(
        enabled = onRemove != null && !isDragging,
        onRemove = { onRemove?.invoke() },
        // While dragging, the row follows the finger instead of animating into place.
        modifier = if (isLifted) Modifier.zIndex(1f) else Modifier.animateItem(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    if (isLifted) translationY = dragOffsetY()
                    if (isDragging) {
                        scaleX = 1.02f
                        scaleY = 1.02f
                    }
                    alpha = if (isHistory) 0.55f else 1f
                }
                .shadow(elevation, SonoraShapes.medium)
                .clip(SonoraShapes.medium)
                .background(
                    when {
                        isDragging -> MaterialTheme.colorScheme.surfaceContainerHighest
                        isCurrent -> MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                        else -> Color.Transparent
                    },
                )
                .semantics {
                    if (onRemove != null) {
                        customActions = listOf(
                            CustomAccessibilityAction(removeLabel) {
                                onRemove()
                                true
                            },
                        )
                    }
                },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TrackRow(
                title = title,
                artist = artist,
                artworkUrl = artworkUrl,
                durationText = durationMs.takeIf { it > 0L }?.let(::formatDurationMs),
                isPlaying = isCurrent,
                onClick = onClick,
                modifier = Modifier.weight(1f),
            )
            if (dragHandle != null) {
                Icon(
                    imageVector = Icons.Rounded.DragHandle,
                    contentDescription = stringResource(Res.string.queue_drag_to_reorder),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .padding(end = SonoraSpacing.sm)
                        .size(40.dp)
                        .padding(10.dp)
                        .then(dragHandle),
                )
            }
        }
    }
}

data class QueueEntry(val key: String, val track: PlaybackTrack)

@Composable
fun QueueHeader(
    title: String,
    modifier: Modifier = Modifier,
    detail: String? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = SonoraSpacing.md, end = SonoraSpacing.xs, top = SonoraSpacing.md, bottom = SonoraSpacing.xxs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            if (detail != null) {
                Text(
                    text = detail,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (actionLabel != null && onAction != null) {
            TextButton(onClick = onAction) { Text(actionLabel) }
        }
    }
}

/** Swipe left to remove, with a red "remove" background that fades in as you swipe. */
@Composable
fun QueueSwipeToRemove(
    enabled: Boolean,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val dismissState = rememberSwipeToDismissBoxState()
    LaunchedEffect(dismissState.currentValue) {
        if (dismissState.currentValue == SwipeToDismissBoxValue.EndToStart) onRemove()
    }
    SwipeToDismissBox(
        state = dismissState,
        enableDismissFromStartToEnd = false,
        enableDismissFromEndToStart = enabled,
        modifier = modifier,
        backgroundContent = swipeBackground@{
            // Rows are transparent (the blurred backdrop shows through), so only draw the red
            // "remove" layer while the user is actually swiping left — never at rest.
            if (dismissState.dismissDirection != SwipeToDismissBoxValue.EndToStart) return@swipeBackground
            val active = dismissState.targetValue == SwipeToDismissBoxValue.EndToStart
            val bg by animateColorAsState(
                if (active) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.errorContainer,
                label = "queueSwipeBg",
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(SonoraShapes.medium)
                    .background(bg)
                    .padding(horizontal = SonoraSpacing.lg),
                contentAlignment = Alignment.CenterEnd,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Delete,
                    contentDescription = null,
                    tint = if (active) MaterialTheme.colorScheme.onError else MaterialTheme.colorScheme.onErrorContainer,
                )
            }
        },
    ) {
        content()
    }
}

@Composable
private fun QueueMoodFilterRow(modifier: Modifier = Modifier) {
    val viewModel = remember {
        runCatching {
            org.koin.mp.KoinPlatform.getKoin().getOrNull<com.kyawzinlinn.sonora.feature.player.PlaybackViewModel>()
        }.getOrNull()
    } ?: return
    var selectedMood by remember { mutableStateOf<com.kyawzinlinn.sonora.domain.playback.QueueMood?>(null) }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(androidx.compose.foundation.rememberScrollState())
            .padding(horizontal = SonoraSpacing.md, vertical = SonoraSpacing.xs),
        horizontalArrangement = Arrangement.spacedBy(SonoraSpacing.xs),
    ) {
        com.kyawzinlinn.sonora.domain.playback.QueueMood.entries.forEach { mood ->
            val selected = selectedMood == mood
            Surface(
                shape = CircleShape,
                color = if (selected) {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.45f)
                },
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable {
                        selectedMood = mood
                        viewModel.steerQueueMood(mood)
                    },
            ) {
                Text(
                    text = mood.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                )
            }
        }
    }
}
