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
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.DownloadForOffline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shuffle
import com.kyawzinlinn.sonora.ui.components.SonoraTextInputSheet
import com.kyawzinlinn.sonora.ui.components.LocalMiniPlayerBottomPadding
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
import com.kyawzinlinn.sonora.ui.components.playlistSourceLabel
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
                            val songKeys = remember(visibleSongs) {
                                val seen = HashMap<String, Int>()
                                visibleSongs.map { song ->
                                    val n = (seen[song.id] ?: 0) + 1
                                    seen[song.id] = n
                                    "${song.id}#$n"
                                }
                            }
                            val shouldLoadMore by remember(hasMoreSongs, visibleSongs.size) {
                                derivedStateOf {
                                    if (!hasMoreSongs) return@derivedStateOf false
                                    val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
                                    lastVisible >= visibleSongs.size - 4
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
                            Box(modifier = Modifier.fillMaxSize()) {
                            DetailMotionScaffold(
                                title = detail.title,
                                subtitle = detailSubtitle,
                                artworkUrl = detail.artworkUrl,
                                artworkShape = SonoraShapes.large,
                                artworkSize = 216.dp,
                                sharedKey = handoff?.key,
                                listState = listState,
                                onBackClick = onBackClick,
                                isRefreshing = isRefreshing,
                                onRefresh = if (viewModel.canRefresh) viewModel::refresh else null,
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
                                                .fillMaxWidth()
                                                .padding(horizontal = SonoraSpacing.xs),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            // Secondary actions: quiet icons on the left.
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
                                            Spacer(modifier = Modifier.weight(1f))
                                            // Primary actions: Shuffle and a big Play in the artwork colour.
                                            FilledTonalIconButton(
                                                onClick = { viewModel.playAt(0, shuffled = true) },
                                                enabled = detail.songs.isNotEmpty(),
                                                modifier = Modifier.size(44.dp),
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
                                if (detail.songs.isNotEmpty()) {
                                    item(key = "playlist_meta") {
                                        Row(
                                            modifier = Modifier
                                                .contentColumn()
                                                .fillMaxWidth()
                                                .padding(horizontal = SonoraSpacing.md, vertical = SonoraSpacing.xs),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            Text(
                                                text = playlistMetaLine(detail.songs),
                                                style = MaterialTheme.typography.labelLarge,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                            TextButton(
                                                onClick = {
                                                    selectionMode = !selectionMode
                                                    if (!selectionMode) selectedIds = emptySet()
                                                },
                                            ) {
                                                Text(if (selectionMode) "Done" else "Select")
                                            }
                                        }
                                    }
                                }
                                itemsIndexed(
                                    items = visibleSongs,
                                    // Stable per-song keys: sorting animates rows into place.
                                    key = { index, _ -> songKeys[index] },
                                    contentType = { _, _ -> "track_row" },
                                ) { index, song ->
                                    val isSelected = song.id in selectedIds
                                    SonoraAnimatedListItem(
                                        index = index,
                                        modifier = Modifier.animateItem(),
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .contentColumn()
                                                .fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            if (selectionMode) {
                                                Checkbox(
                                                    checked = isSelected,
                                                    onCheckedChange = { checked ->
                                                        selectedIds = if (checked) selectedIds + song.id else selectedIds - song.id
                                                    },
                                                    modifier = Modifier.padding(start = SonoraSpacing.xs),
                                                )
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
                                            if (!selectionMode) {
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
                                        horizontal = SonoraSpacing.md,
                                        vertical = SonoraSpacing.md + LocalMiniPlayerBottomPadding.current,
                                    ),
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                                    tonalElevation = 4.dp,
                                    shadowElevation = 8.dp,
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
