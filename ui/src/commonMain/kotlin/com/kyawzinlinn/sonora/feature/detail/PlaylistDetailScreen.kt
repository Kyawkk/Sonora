package com.kyawzinlinn.sonora.feature.detail

import org.jetbrains.compose.resources.StringResource
import com.kyawzinlinn.sonora.core.designsystem.resources.Res
import com.kyawzinlinn.sonora.core.designsystem.resources.action_back
import com.kyawzinlinn.sonora.core.designsystem.resources.action_cancel
import com.kyawzinlinn.sonora.core.designsystem.resources.action_download_all
import com.kyawzinlinn.sonora.core.designsystem.resources.action_play_all
import com.kyawzinlinn.sonora.core.designsystem.resources.action_retry
import com.kyawzinlinn.sonora.core.designsystem.resources.action_save_playlist
import com.kyawzinlinn.sonora.core.designsystem.resources.action_saved_playlist
import com.kyawzinlinn.sonora.core.designsystem.resources.action_shuffle
import com.kyawzinlinn.sonora.core.designsystem.resources.playlist_rename
import com.kyawzinlinn.sonora.core.designsystem.resources.playlist_sort_tracks
import com.kyawzinlinn.sonora.core.designsystem.resources.search_section_playlists
import com.kyawzinlinn.sonora.core.designsystem.resources.sort_artist
import com.kyawzinlinn.sonora.core.designsystem.resources.sort_default
import com.kyawzinlinn.sonora.core.designsystem.resources.sort_duration
import com.kyawzinlinn.sonora.core.designsystem.resources.sort_title
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.DownloadForOffline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shuffle
import com.kyawzinlinn.sonora.ui.components.SonoraGlassStyle
import com.kyawzinlinn.sonora.ui.components.SonoraTextInputSheet
import com.kyawzinlinn.sonora.ui.components.LocalMiniPlayerBottomPadding
import com.kyawzinlinn.sonora.ui.components.sonoraFrostedGlass
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kyawzinlinn.sonora.core.designsystem.component.DetailLoadingSkeleton
import com.kyawzinlinn.sonora.core.designsystem.component.ErrorState
import com.kyawzinlinn.sonora.core.designsystem.component.SonoraAnimatedListItem
import com.kyawzinlinn.sonora.core.designsystem.component.TrackRow
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraMotion
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraShapes
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraSpacing
import com.kyawzinlinn.sonora.domain.repository.playlistSourceOf
import com.kyawzinlinn.sonora.feature.player.formatDurationMs
import com.kyawzinlinn.sonora.ui.components.LocalNavRailStartPadding
import com.kyawzinlinn.sonora.ui.components.TrackOverflowMenuButton
import com.kyawzinlinn.sonora.ui.components.adaptiveTrackItems
import com.kyawzinlinn.sonora.ui.components.playlistSourceLabel
import com.kyawzinlinn.sonora.ui.components.rememberTrackColumns
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import com.kyawzinlinn.sonora.domain.repository.HomeShelf
import com.kyawzinlinn.sonora.ui.components.browseSectionItems
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.foundation.layout.width
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.unit.Dp
import com.kyawzinlinn.sonora.domain.model.SongItem
import com.kyawzinlinn.sonora.feature.player.contrastingContentColor
import com.kyawzinlinn.sonora.ui.components.contentColumn
import com.kyawzinlinn.sonora.ui.motion.rememberArtworkHandoff

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlaylistDetailScreen(
    currentPlayingTrackId: String?,
    onBackClick: () -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
    onPlaylistClick: (String) -> Unit = {},
    onArtistClick: (String) -> Unit = {},
    onSeeAllClick: (HomeShelf) -> Unit = {},
    viewModel: PlaylistDetailViewModel,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val likedIds by viewModel.likedSongIds.collectAsStateWithLifecycle()
    val downloadedIds by viewModel.downloadedSongIds.collectAsStateWithLifecycle()
    val isPlaylistSaved by viewModel.isPlaylistSaved.collectAsStateWithLifecycle()
    val sortOrder by viewModel.sortOrder.collectAsStateWithLifecycle()
    val playbackMessage by viewModel.playbackMessage.collectAsStateWithLifecycle()
    val isRefreshing by viewModel.isRefreshing.collectAsStateWithLifecycle()
    var showRenameDialog by remember { mutableStateOf(false) }
    var renameText by remember { mutableStateOf("") }
    var showShareSheet by remember { mutableStateOf(false) }

    LaunchedEffect(playbackMessage) {
        val msg = playbackMessage
        if (msg != null) {
            onShowMessage(msg)
            viewModel.clearPlaybackMessage()
        }
    }

    // Cover handed over by the card that opened this page (shared-element transition).
    val handoff = rememberArtworkHandoff(viewModel.playlistId)
    val contentArtworkUrl = (uiState as? PlaylistDetailUiState.Content)?.detail?.artworkUrl
        ?: (uiState as? PlaylistDetailUiState.Content)?.detail?.songs
            ?.firstOrNull { !it.artworkUrl.isNullOrBlank() }?.artworkUrl
        ?: handoff?.artworkUrl

    DetailAtmosphericBackdrop(
        artworkUrl = contentArtworkUrl,
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = LocalNavRailStartPadding.current),
        ) {
            if (uiState !is PlaylistDetailUiState.Content && (handoff == null || uiState is PlaylistDetailUiState.Error)) {
                TopAppBar(
                    title = { },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = Color.Transparent,
                    ),
                    navigationIcon = {
                        IconButton(onClick = onBackClick) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = stringResource(Res.string.action_back),
                            )
                        }
                    },
                )
            }
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.TopCenter,
            ) {
                AnimatedContent(
                    targetState = uiState,
                    transitionSpec = {
                        fadeIn(tween(SonoraMotion.MEDIUM_DURATION_MS)) togetherWith
                            fadeOut(tween(SonoraMotion.FAST_DURATION_MS))
                    },
                    // Animate only between Loading / Content / Error, so a refresh doesn't
                    // cross-fade the page or reset the scroll position.
                    // With a handoff, Loading → Content keeps the same header in place (no
                    // cross-fade), so the shared cover never has two targets.
                    contentKey = { if (handoff != null && it !is PlaylistDetailUiState.Error) "page" else it::class },
                    label = "playlistDetailTransition",
                ) { state ->
                    when (state) {
                        PlaylistDetailUiState.Loading -> if (handoff != null) {
                            DetailHandoffLoading(
                                handoff = handoff,
                                artworkShape = SonoraShapes.large,
                                artworkSize = 216.dp,
                                onBackClick = onBackClick,
                                heroStyle = !handoff.artworkUrl.isNullOrBlank(),
                            )
                        } else {
                            DetailLoadingSkeleton()
                        }
                        is PlaylistDetailUiState.Error -> ErrorState(
                            title = stringResource(Res.string.search_section_playlists),
                            message = state.message,
                            retryLabel = stringResource(Res.string.action_retry),
                            onRetry = viewModel::load,
                        )
                        is PlaylistDetailUiState.Content -> {
                            val detail = state.detail
                            val listState = rememberLazyListState()
                            var songPageSize by remember(detail.songs) { mutableIntStateOf(25) }
                            val visibleSongs = remember(detail.songs, songPageSize) {
                                detail.songs.take(songPageSize)
                            }
                            val hasMoreSongs = visibleSongs.size < detail.songs.size
                            val trackColumns = rememberTrackColumns()
                            val shouldLoadMore by remember(hasMoreSongs, visibleSongs.size, trackColumns) {
                                derivedStateOf {
                                    if (!hasMoreSongs) return@derivedStateOf false
                                    val totalItems = listState.layoutInfo.totalItemsCount
                                    val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
                                    totalItems > 0 && lastVisible >= totalItems - 4
                                }
                            }
                            LaunchedEffect(shouldLoadMore) {
                                if (shouldLoadMore) {
                                    songPageSize = (songPageSize + 25).coerceAtMost(detail.songs.size)
                                }
                            }

                            val source = remember(detail.id) { playlistSourceOf(detail.id) }
                            val detailSubtitle = remember(source, detail.subtitle) {
                                listOfNotNull(
                                    playlistSourceLabel(source),
                                    detail.subtitle.takeIf { it.isNotBlank() },
                                ).joinToString(" • ").takeIf { it.isNotBlank() }
                            }
                            var selectionMode by remember(detail.id) { mutableStateOf(false) }
                            var selectedIds by remember(detail.id) { mutableStateOf(emptySet<String>()) }
                            val collageUrls = remember(detail.artworkUrl, detail.songs) {
                                if (!detail.artworkUrl.isNullOrBlank()) {
                                    emptyList()
                                } else {
                                    val distinct = detail.songs.mapNotNull { it.artworkUrl?.takeIf { u -> u.isNotBlank() } }
                                        .distinct()
                                        .take(4)
                                    if (distinct.size >= 2) List(4) { distinct[it % distinct.size] } else emptyList()
                                }
                            }
                            val effectiveArtworkUrl = remember(detail.artworkUrl, collageUrls, detail.songs) {
                                detail.artworkUrl?.takeIf { it.isNotBlank() }
                                    ?: if (collageUrls.size >= 4) null else detail.songs.firstNotNullOfOrNull { it.artworkUrl?.takeIf { u -> u.isNotBlank() } }
                            }
                            val hasHeroVisual = !effectiveArtworkUrl.isNullOrBlank() || collageUrls.size >= 4
                            val detailHaze = LocalDetailHazeState.current
                            Box(modifier = Modifier.fillMaxSize()) {
                            DetailMotionScaffold(
                                title = detail.title,
                                subtitle = detailSubtitle,
                                artworkUrl = effectiveArtworkUrl,
                                collageArtworkUrls = collageUrls,
                                artworkShape = SonoraShapes.large,
                                artworkSize = 216.dp,
                                sharedKey = handoff?.key,
                                listState = listState,
                                onBackClick = onBackClick,
                                isRefreshing = isRefreshing,
                                onRefresh = if (viewModel.canRefresh) viewModel::refresh else null,
                                heroStyle = hasHeroVisual,
                                actionsContent = { progress ->
                                    val allDownloaded = detail.songs.isNotEmpty() &&
                                        detail.songs.all { it.id in downloadedIds }
                                    var sortMenuExpanded by remember { mutableStateOf(false) }
                                    val accent = LocalDetailAccentColor.current
                                        .takeOrElse { MaterialTheme.colorScheme.primary }
                                    val onAccent = contrastingContentColor(accent)
                                    val canSave = !viewModel.isCustomPlaylist && !viewModel.isSmartPlaylist
                                    val collapsed = progress > 0.65f

                                    @Composable
                                    fun SaveButton(asCircle: Boolean = false) {
                                        FilledIconButton(
                                            onClick = viewModel::toggleSavePlaylist,
                                            colors = IconButtonDefaults.filledIconButtonColors(
                                                // In the collapsed bar it matches the Play circle.
                                                containerColor = if (asCircle) accent.copy(alpha = 0.22f) else Color.Transparent,
                                                contentColor = MaterialTheme.colorScheme.onSurface,
                                            ),
                                        ) {
                                            Icon(
                                                imageVector = if (isPlaylistSaved) {
                                                    Icons.Rounded.Bookmark
                                                } else {
                                                    Icons.Rounded.BookmarkBorder
                                                },
                                                contentDescription = stringResource(
                                                    if (isPlaylistSaved) {
                                                        Res.string.action_saved_playlist
                                                    } else {
                                                        Res.string.action_save_playlist
                                                    },
                                                ),
                                                tint = if (isPlaylistSaved) accent else MaterialTheme.colorScheme.onSurface,
                                            )
                                        }
                                    }

                                    @Composable
                                    fun DownloadButton() {
                                        IconButton(
                                            onClick = viewModel::downloadAll,
                                            enabled = detail.songs.isNotEmpty() && !allDownloaded,
                                        ) {
                                            Icon(
                                                imageVector = if (allDownloaded) {
                                                    Icons.Rounded.DownloadDone
                                                } else {
                                                    Icons.Rounded.DownloadForOffline
                                                },
                                                contentDescription = stringResource(Res.string.action_download_all),
                                                tint = if (allDownloaded) accent else LocalContentColor.current,
                                            )
                                        }
                                    }

                                    @Composable
                                    fun PlayButton(size: Dp) {
                                        FilledIconButton(
                                            onClick = { viewModel.playAt(0, shuffled = false) },
                                            enabled = detail.songs.isNotEmpty(),
                                            colors = IconButtonDefaults.filledIconButtonColors(
                                                containerColor = accent,
                                                contentColor = onAccent,
                                            ),
                                            modifier = Modifier.size(size),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.PlayArrow,
                                                contentDescription = stringResource(Res.string.action_play_all),
                                                modifier = Modifier.size(size * 0.58f),
                                            )
                                        }
                                    }

                                    if (collapsed) {
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(SonoraSpacing.xxs),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            if (canSave) SaveButton(asCircle = true)
                                            PlayButton(40.dp)
                                        }
                                    } else {
                                        Row(
                                            modifier = Modifier
                                                .contentColumn()
                                                .padding(horizontal = SonoraSpacing.md),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            // Secondary actions grouped in a frosted glass pill on the left.
                                            Surface(
                                                shape = CircleShape,
                                                color = Color.Transparent,
                                                border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.16f)),
                                                modifier = Modifier
                                                    .clip(CircleShape)
                                                    .sonoraFrostedGlass(
                                                        hazeState = detailHaze,
                                                        style = SonoraGlassStyle.UltraThin,
                                                    ),
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                ) {
                                                    if (canSave) SaveButton()
                                                    DownloadButton()
                                                    Box {
                                                        IconButton(onClick = { sortMenuExpanded = true }) {
                                                            Icon(
                                                                imageVector = Icons.AutoMirrored.Rounded.Sort,
                                                                contentDescription = stringResource(Res.string.playlist_sort_tracks),
                                                            )
                                                        }
                                                        DropdownMenu(
                                                            expanded = sortMenuExpanded,
                                                            onDismissRequest = { sortMenuExpanded = false },
                                                        ) {
                                                            PlaylistSortOrder.entries.forEach { order ->
                                                                DropdownMenuItem(
                                                                    text = { Text(stringResource(order.labelRes())) },
                                                                    onClick = {
                                                                        sortMenuExpanded = false
                                                                        viewModel.setSortOrder(order)
                                                                    },
                                                                )
                                                            }
                                                        }
                                                    }
                                                    if (viewModel.isCustomPlaylist) {
                                                        IconButton(
                                                            onClick = {
                                                                renameText = detail.title
                                                                showRenameDialog = true
                                                            },
                                                        ) {
                                                            Icon(
                                                                imageVector = Icons.Rounded.Edit,
                                                                contentDescription = stringResource(Res.string.playlist_rename),
                                                            )
                                                        }
                                                    }
                                                    if (detail.songs.isNotEmpty()) {
                                                        IconButton(onClick = { showShareSheet = true }) {
                                                            Icon(
                                                                imageVector = Icons.Rounded.Share,
                                                                contentDescription = "Share playlist",
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                            Spacer(modifier = Modifier.weight(1f))
                                            // Primary actions: Shuffle and a big Play in the artwork colour.
                                            FilledTonalIconButton(
                                                onClick = { viewModel.playAt(0, shuffled = true) },
                                                enabled = detail.songs.isNotEmpty(),
                                                colors = IconButtonDefaults.filledTonalIconButtonColors(
                                                    containerColor = Color.Transparent,
                                                    contentColor = MaterialTheme.colorScheme.onSurface,
                                                ),
                                                modifier = Modifier
                                                    .size(44.dp)
                                                    .clip(CircleShape)
                                                    .border(0.5.dp, Color.White.copy(alpha = 0.16f), CircleShape)
                                                    .sonoraFrostedGlass(
                                                        hazeState = detailHaze,
                                                        style = SonoraGlassStyle.UltraThin,
                                                    ),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Shuffle,
                                                    contentDescription = stringResource(Res.string.action_shuffle),
                                                )
                                            }
                                            Spacer(modifier = Modifier.width(SonoraSpacing.sm))
                                            PlayButton(52.dp)
                                        }
                                    }
                                },
                            ) {
                                val effectiveColumns = if (visibleSongs.size <= 2) 1 else trackColumns
                                if (detail.songs.isNotEmpty()) {
                                    item(key = "playlist_meta") {
                                        val rowWidthModifier = if (effectiveColumns == 1) {
                                            Modifier.widthIn(max = 720.dp).fillMaxWidth()
                                        } else {
                                            Modifier.contentColumn().fillMaxWidth()
                                        }
                                        Row(
                                            modifier = rowWidthModifier
                                                .padding(horizontal = SonoraSpacing.md, vertical = SonoraSpacing.xs),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            Text(
                                                text = playlistMetaLine(detail.songs),
                                                style = MaterialTheme.typography.labelLarge,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(SonoraSpacing.xs),
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                AnimatedVisibility(
                                                    visible = selectionMode,
                                                    enter = expandHorizontally(tween(220, easing = FastOutSlowInEasing)) + fadeIn(tween(180)),
                                                    exit = shrinkHorizontally(tween(180, easing = FastOutSlowInEasing)) + fadeOut(tween(140)),
                                                ) {
                                                    val allSelected = selectedIds.size == detail.songs.size
                                                    Surface(
                                                        onClick = {
                                                            selectedIds = if (allSelected) emptySet() else detail.songs.map { it.id }.toSet()
                                                        },
                                                        shape = CircleShape,
                                                        color = Color.Transparent,
                                                        border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.16f)),
                                                        modifier = Modifier
                                                            .clip(CircleShape)
                                                            .sonoraFrostedGlass(
                                                                hazeState = detailHaze,
                                                                style = SonoraGlassStyle.UltraThin,
                                                            ),
                                                    ) {
                                                        Text(
                                                            text = if (allSelected) "Clear" else "Select all",
                                                            style = MaterialTheme.typography.labelMedium,
                                                            color = MaterialTheme.colorScheme.onSurface,
                                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                                        )
                                                    }
                                                }
                                                Surface(
                                                    onClick = {
                                                        selectionMode = !selectionMode
                                                        if (!selectionMode) selectedIds = emptySet()
                                                    },
                                                    shape = CircleShape,
                                                    color = if (selectionMode) {
                                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
                                                    } else {
                                                        Color.Transparent
                                                    },
                                                    border = BorderStroke(
                                                        0.5.dp,
                                                        if (selectionMode) {
                                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                                                        } else {
                                                            Color.White.copy(alpha = 0.16f)
                                                        },
                                                    ),
                                                    modifier = Modifier
                                                        .clip(CircleShape)
                                                        .sonoraFrostedGlass(
                                                            hazeState = detailHaze,
                                                            style = SonoraGlassStyle.UltraThin,
                                                        ),
                                                ) {
                                                    Text(
                                                        text = if (selectionMode) "Done" else "Select",
                                                        style = MaterialTheme.typography.labelMedium,
                                                        color = if (selectionMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                                adaptiveTrackItems(
                                    songs = visibleSongs,
                                    keyPrefix = "pl_song",
                                    columns = effectiveColumns,
                                ) { index, song, rowModifier ->
                                    val isSelected = song.id in selectedIds
                                    val selectionAccent = LocalDetailAccentColor.current
                                        .takeOrElse { MaterialTheme.colorScheme.primary }
                                    val rowBg by animateColorAsState(
                                        targetValue = if (selectionMode && isSelected) {
                                            selectionAccent.copy(alpha = 0.14f)
                                        } else {
                                            Color.Transparent
                                        },
                                        animationSpec = tween(200),
                                        label = "selectionRowBg",
                                    )
                                    val badgeFill by animateColorAsState(
                                        targetValue = if (isSelected) selectionAccent else Color.Transparent,
                                        animationSpec = tween(180),
                                        label = "selectionBadgeFill",
                                    )
                                    val itemModifier = if (effectiveColumns == 1) {
                                        Modifier.widthIn(max = 720.dp).fillMaxWidth()
                                    } else {
                                        rowModifier
                                    }
                                    SonoraAnimatedListItem(
                                        index = index,
                                        modifier = itemModifier,
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(SonoraShapes.medium)
                                                .background(rowBg),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            AnimatedVisibility(
                                                visible = selectionMode,
                                                enter = expandHorizontally(tween(220, easing = FastOutSlowInEasing)) + fadeIn(tween(180)),
                                                exit = shrinkHorizontally(tween(180, easing = FastOutSlowInEasing)) + fadeOut(tween(140)),
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .padding(start = SonoraSpacing.md)
                                                        .size(22.dp)
                                                        .clip(CircleShape)
                                                        .background(badgeFill)
                                                        .border(
                                                            width = 1.5.dp,
                                                            color = if (isSelected) selectionAccent else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                                                            shape = CircleShape,
                                                        )
                                                        .clickable {
                                                            selectedIds = if (isSelected) selectedIds - song.id else selectedIds + song.id
                                                        },
                                                    contentAlignment = Alignment.Center,
                                                ) {
                                                    if (isSelected) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.Check,
                                                            contentDescription = null,
                                                            tint = contrastingContentColor(selectionAccent),
                                                            modifier = Modifier.size(14.dp),
                                                        )
                                                    }
                                                }
                                            }
                                            TrackRow(
                                                title = song.title,
                                                artist = song.artist,
                                                artworkUrl = song.artworkUrl,
                                                durationText = song.durationMs.takeIf { it > 0L }?.let(::formatDurationMs),
                                                isPlaying = song.id == currentPlayingTrackId,
                                                isDownloaded = song.id in downloadedIds,
                                                onClick = {
                                                    if (selectionMode) {
                                                        selectedIds = if (isSelected) selectedIds - song.id else selectedIds + song.id
                                                    } else {
                                                        viewModel.playAt(index)
                                                    }
                                                },
                                                modifier = Modifier.weight(1f),
                                                // Albums: numbered tracks instead of the same cover on every row.
                                                trackNumber = if (detail.isAlbum) index + 1 else null,
                                            )
                                            AnimatedVisibility(
                                                visible = !selectionMode,
                                                enter = expandHorizontally(tween(180, easing = FastOutSlowInEasing)) + fadeIn(tween(160)),
                                                exit = shrinkHorizontally(tween(160, easing = FastOutSlowInEasing)) + fadeOut(tween(120)),
                                            ) {
                                                TrackOverflowMenuButton(
                                                    song = song,
                                                    isLiked = song.id in likedIds,
                                                    isDownloaded = song.id in downloadedIds,
                                                    onToggleLike = { viewModel.toggleLike(song) },
                                                    onDownloadClick = { viewModel.downloadSong(song) },
                                                    onAddToQueueClick = { viewModel.addToQueue(song) },
                                                    onGoToArtist = onArtistClick,
                                                )
                                            }
                                        }
                                    }
                                }

                                // Extra shelves (e.g. an album's "Other versions"), once every track is shown.
                                if (!hasMoreSongs && detail.sections.isNotEmpty()) {
                                    item(key = "playlist_sections_spacer") {
                                        Spacer(modifier = Modifier.height(SonoraSpacing.md))
                                    }
                                    browseSectionItems(
                                        sections = detail.sections,
                                        keyPrefix = "playlist_section",
                                        currentPlayingTrackId = currentPlayingTrackId,
                                        onPlaylistClick = onPlaylistClick,
                                        onArtistClick = onArtistClick,
                                        onSongClick = viewModel::playSongInList,
                                        onSeeAllClick = onSeeAllClick,
                                    )
                                }
                            }

                            androidx.compose.animation.AnimatedVisibility(
                                visible = selectionMode && selectedIds.isNotEmpty(),
                                enter = slideInVertically { it } + fadeIn(),
                                exit = slideOutVertically { it } + fadeOut(),
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(
                                        start = SonoraSpacing.md,
                                        end = SonoraSpacing.md,
                                        bottom = SonoraSpacing.md + LocalMiniPlayerBottomPadding.current,
                                    ),
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = Color.Transparent,
                                    border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.16f)),
                                    shadowElevation = 10.dp,
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .sonoraFrostedGlass(
                                            hazeState = detailHaze,
                                            style = SonoraGlassStyle.Floating,
                                        ),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = SonoraSpacing.md, vertical = SonoraSpacing.xs),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(SonoraSpacing.xs),
                                    ) {
                                        Text(
                                            text = "${selectedIds.size} selected",
                                            style = MaterialTheme.typography.labelLarge,
                                            modifier = Modifier.padding(end = SonoraSpacing.xs),
                                        )
                                        IconButton(
                                            onClick = {
                                                detail.songs.filter { it.id in selectedIds }.forEach { song ->
                                                    viewModel.addToQueue(song)
                                                }
                                                onShowMessage("Added ${selectedIds.size} songs to queue")
                                                selectionMode = false
                                                selectedIds = emptySet()
                                            },
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
                                                contentDescription = "Add to queue",
                                            )
                                        }
                                        IconButton(
                                            onClick = {
                                                detail.songs.filter { it.id in selectedIds }.forEach { song ->
                                                    viewModel.downloadSong(song)
                                                }
                                                onShowMessage("Downloading ${selectedIds.size} songs")
                                                selectionMode = false
                                                selectedIds = emptySet()
                                            },
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Download,
                                                contentDescription = "Download selected",
                                            )
                                        }
                                        IconButton(
                                            onClick = {
                                                selectionMode = false
                                                selectedIds = emptySet()
                                            },
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Close,
                                                contentDescription = "Cancel selection",
                                            )
                                        }
                                    }
                                }
                            }
                            }
                        }
                    }
                }
            }
        }
        if (showShareSheet) {
            val contentState = uiState as? PlaylistDetailUiState.Content
            if (contentState != null) {
                PlaylistShareSheet(
                    playlistTitle = contentState.detail.title,
                    source = playlistSourceOf(contentState.detail.id),
                    songs = contentState.detail.songs,
                    onShowMessage = onShowMessage,
                    onDismiss = { showShareSheet = false },
                )
            }
        }
        if (showRenameDialog) {
            SonoraTextInputSheet(
                title = stringResource(Res.string.playlist_rename),
                confirmLabel = stringResource(Res.string.action_save_playlist),
                cancelLabel = stringResource(Res.string.action_cancel),
                initialValue = renameText,
                requireNonBlank = false,
                onConfirm = { newName ->
                    viewModel.renameCustomPlaylist(newName)
                    showRenameDialog = false
                },
                onDismiss = { showRenameDialog = false },
            )
        }
    }
}

/** "12 songs · 45 min" (or "1 hr 5 min"). */
private fun playlistMetaLine(songs: List<SongItem>): String {
    val count = if (songs.size == 1) "1 song" else "${songs.size} songs"
    val totalMin = songs.sumOf { it.durationMs } / 60_000
    if (totalMin <= 0) return count
    val length = if (totalMin >= 60) "${totalMin / 60} hr ${totalMin % 60} min" else "$totalMin min"
    return "$count · $length"
}

private fun PlaylistSortOrder.labelRes(): StringResource = when (this) {
    PlaylistSortOrder.DEFAULT -> Res.string.sort_default
    PlaylistSortOrder.TITLE -> Res.string.sort_title
    PlaylistSortOrder.ARTIST -> Res.string.sort_artist
    PlaylistSortOrder.DURATION -> Res.string.sort_duration
}
