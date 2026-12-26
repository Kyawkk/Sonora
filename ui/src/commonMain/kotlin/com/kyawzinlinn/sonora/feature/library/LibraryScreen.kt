package com.kyawzinlinn.sonora.feature.library

import com.kyawzinlinn.sonora.core.designsystem.resources.Res
import com.kyawzinlinn.sonora.core.designsystem.resources.action_cancel
import com.kyawzinlinn.sonora.core.designsystem.resources.action_create
import com.kyawzinlinn.sonora.core.designsystem.resources.action_delete
import com.kyawzinlinn.sonora.core.designsystem.resources.action_more
import com.kyawzinlinn.sonora.core.designsystem.resources.action_pin
import com.kyawzinlinn.sonora.core.designsystem.resources.action_unlike
import com.kyawzinlinn.sonora.core.designsystem.resources.action_unpin
import com.kyawzinlinn.sonora.core.designsystem.resources.download_cancel_pending
import com.kyawzinlinn.sonora.core.designsystem.resources.download_retry_failed
import com.kyawzinlinn.sonora.core.designsystem.resources.download_status_cancelled
import com.kyawzinlinn.sonora.core.designsystem.resources.download_status_completed
import com.kyawzinlinn.sonora.core.designsystem.resources.download_status_downloading
import com.kyawzinlinn.sonora.core.designsystem.resources.download_status_failed
import com.kyawzinlinn.sonora.core.designsystem.resources.download_status_queued
import com.kyawzinlinn.sonora.core.designsystem.resources.library_add_local_files
import com.kyawzinlinn.sonora.core.designsystem.resources.library_artists_empty_subtitle
import com.kyawzinlinn.sonora.core.designsystem.resources.library_empty_subtitle
import com.kyawzinlinn.sonora.core.designsystem.resources.library_empty_title
import com.kyawzinlinn.sonora.core.designsystem.resources.library_new_playlist
import com.kyawzinlinn.sonora.core.designsystem.resources.library_no_results
import com.kyawzinlinn.sonora.core.designsystem.resources.library_playlist_name_hint
import com.kyawzinlinn.sonora.core.designsystem.resources.library_scan_device
import com.kyawzinlinn.sonora.core.designsystem.resources.library_search_clear
import com.kyawzinlinn.sonora.core.designsystem.resources.library_search_hint
import com.kyawzinlinn.sonora.core.designsystem.resources.library_tab_artists
import com.kyawzinlinn.sonora.core.designsystem.resources.library_tab_downloads
import com.kyawzinlinn.sonora.core.designsystem.resources.library_tab_history
import com.kyawzinlinn.sonora.core.designsystem.resources.library_tab_liked
import com.kyawzinlinn.sonora.core.designsystem.resources.library_tab_local
import com.kyawzinlinn.sonora.core.designsystem.resources.library_tab_playlists
import com.kyawzinlinn.sonora.core.designsystem.resources.library_title
import com.kyawzinlinn.sonora.core.designsystem.resources.recap_title
import com.kyawzinlinn.sonora.core.designsystem.theme.sonoraClickable
import com.kyawzinlinn.sonora.ui.motion.rememberSharedArtworkClick
import com.kyawzinlinn.sonora.ui.motion.sharedArtwork
import com.kyawzinlinn.sonora.ui.motion.sharedTitle
import androidx.compose.foundation.layout.statusBarsPadding
import com.kyawzinlinn.sonora.core.designsystem.resources.smart_mix_liked_subtitle
import com.kyawzinlinn.sonora.core.designsystem.resources.smart_mix_most_played
import com.kyawzinlinn.sonora.core.designsystem.resources.smart_mix_most_played_subtitle
import com.kyawzinlinn.sonora.core.designsystem.resources.smart_mix_offline_ready
import com.kyawzinlinn.sonora.core.designsystem.resources.smart_mix_offline_subtitle
import com.kyawzinlinn.sonora.core.designsystem.resources.smart_mix_recently_added
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import com.kyawzinlinn.sonora.core.designsystem.component.horizontalFadingEdge
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kyawzinlinn.sonora.ui.components.sonoraTopBarGlass
import dev.chrisbanes.haze.HazeProgressive
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import org.koin.compose.viewmodel.koinViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kyawzinlinn.sonora.core.designsystem.component.ArtworkThumbnail
import com.kyawzinlinn.sonora.core.designsystem.component.EmptyState
import com.kyawzinlinn.sonora.core.designsystem.component.SonoraAnimatedListItem
import com.kyawzinlinn.sonora.core.designsystem.component.SonoraPillTab
import com.kyawzinlinn.sonora.core.designsystem.component.SonoraSearchBar
import com.kyawzinlinn.sonora.data.importexport.PlaylistImportManager
import com.kyawzinlinn.sonora.domain.repository.playlistSourceOf
import com.kyawzinlinn.sonora.ui.components.LocalMiniPlayerBottomPadding
import com.kyawzinlinn.sonora.ui.components.PlaylistSourceBadge
import com.kyawzinlinn.sonora.ui.components.SonoraTextInputSheet
import org.koin.mp.KoinPlatform
import com.kyawzinlinn.sonora.core.designsystem.component.TrackRow
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraIconSize
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraShapes
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraSpacing
import com.kyawzinlinn.sonora.data.local.entity.DownloadStatus
import com.kyawzinlinn.sonora.feature.player.formatDurationMs

@Composable
fun LibraryScreen(
    currentPlayingTrackId: String?,
    onPlaylistClick: (String) -> Unit,
    onArtistClick: (String) -> Unit = {},
    onImportSpotifyClick: () -> Unit,
    onRecapClick: () -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: LibraryViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val accountLibrary by viewModel.accountLibrary.collectAsStateWithLifecycle()
    val isSignedIn by viewModel.isSignedIn.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()
    val importManager = remember { KoinPlatform.getKoin().getOrNull<PlaylistImportManager>() }
    val importState = importManager?.uiState?.collectAsStateWithLifecycle()?.value
    var showNewPlaylistDialog by remember { mutableStateOf(false) }

    val audioActions = rememberLocalAudioActions(
        onFilesPicked = { viewModel.importLocalUris(it) },
        onScanAllowed = { viewModel.scanDeviceAudio() },
    )

    LaunchedEffect(message) {
        val msg = message
        if (msg != null) {
            onShowMessage(msg)
            viewModel.clearMessage()
        }
    }

    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        val playlistColumns = if (maxWidth >= 640.dp) 2 else 1
        val headerHazeState = rememberHazeState()
        val density = LocalDensity.current
        var headerHeightPx by remember { mutableStateOf(0) }
        val headerHeightDp = with(density) { headerHeightPx.toDp() }
        Box(
            modifier = Modifier
                .widthIn(max = SonoraSpacing.contentMaxWidth)
                .fillMaxSize(),
        ) {
            androidx.compose.animation.AnimatedContent(
                targetState = state.selectedTab,
                transitionSpec = {
                    androidx.compose.animation.ContentTransform(
                        targetContentEnter = androidx.compose.animation.fadeIn(
                            androidx.compose.animation.core.tween(com.kyawzinlinn.sonora.core.designsystem.theme.SonoraMotion.MEDIUM_DURATION_MS),
                        ),
                        initialContentExit = androidx.compose.animation.fadeOut(
                            androidx.compose.animation.core.tween(com.kyawzinlinn.sonora.core.designsystem.theme.SonoraMotion.FAST_DURATION_MS),
                        ),
                    )
                },
                label = "libraryTabTransition",
                modifier = Modifier
                    .fillMaxSize()
                    .hazeSource(state = headerHazeState),
            ) { activeTab ->
            when (activeTab) {
                LibraryTab.PLAYLISTS -> {
                    val offlineCount = state.downloads.count { it.status == DownloadStatus.COMPLETED }
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            top = headerHeightDp,
                            bottom = LocalMiniPlayerBottomPadding.current,
                        ),
                    ) {
                        item(key = "smart_most_played") {
                            SmartMixRow(
                                title = stringResource(Res.string.smart_mix_most_played),
                                subtitle = stringResource(Res.string.smart_mix_most_played_subtitle),
                                icon = Icons.AutoMirrored.Rounded.TrendingUp,
                                onClick = { onPlaylistClick("smart_most_played") },
                            )
                        }
                        item(key = "smart_recently_added") {
                            SmartMixRow(
                                title = stringResource(Res.string.smart_mix_recently_added),
                                subtitle = stringResource(Res.string.smart_mix_liked_subtitle, state.likedSongs.size),
                                icon = Icons.Rounded.Favorite,
                                onClick = { onPlaylistClick("smart_recently_added") },
                            )
                        }
                        item(key = "smart_offline_ready") {
                            SmartMixRow(
                                title = stringResource(Res.string.smart_mix_offline_ready),
                                subtitle = stringResource(Res.string.smart_mix_offline_subtitle, offlineCount),
                                icon = Icons.Rounded.DownloadDone,
                                onClick = { onPlaylistClick("smart_offline_ready") },
                            )
                        }
                        item(key = "import_playlist_row") {
                            SmartMixRow(
                                title = "Import playlist",
                                subtitle = "Spotify, Deezer, Wi-Fi or .sonora",
                                icon = Icons.Rounded.FileUpload,
                                onClick = onImportSpotifyClick,
                            )
                        }

                        val accountPlaylists = accountLibrary?.playlists.orEmpty()
                        val accountAlbums = accountLibrary?.albums.orEmpty()
                        if (state.playlists.isEmpty() && accountPlaylists.isEmpty() && accountAlbums.isEmpty()) {
                            item(key = "playlists_empty_hint") {
                                EmptyState(
                                    title = stringResource(Res.string.library_empty_title),
                                    subtitle = stringResource(Res.string.library_empty_subtitle),
                                    icon = Icons.Rounded.LibraryMusic,
                                    modifier = Modifier.padding(top = SonoraSpacing.lg),
                                )
                            }
                        } else if (state.playlists.isNotEmpty()) {
                            val playlistRows = state.playlists.chunked(playlistColumns)
                            itemsIndexed(
                                items = playlistRows,
                                key = { _, row -> row.joinToString("_") { it.id } },
                            ) { index, rowItems ->
                                SonoraAnimatedListItem(
                                    index = index,
                                    modifier = Modifier.animateItem(),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        rowItems.forEach { playlist ->
                                            Row(
                                                modifier = Modifier.weight(1f),
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                TrackRow(
                                                    title = playlist.title,
                                                    artist = playlist.subtitle,
                                                    artworkUrl = playlist.artworkUrl,
                                                    onClick = { onPlaylistClick(playlist.id) },
                                                    modifier = Modifier.weight(1f),
                                                )
                                                PlaylistSourceBadge(
                                                    source = playlistSourceOf(playlist.id, playlist.isCustom),
                                                    modifier = Modifier.padding(end = SonoraSpacing.xs),
                                                )
                                                IconButton(onClick = { viewModel.togglePinPlaylist(playlist) }) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.PushPin,
                                                        contentDescription = stringResource(
                                                            if (playlist.isPinned) Res.string.action_unpin else Res.string.action_pin,
                                                        ),
                                                        tint = if (playlist.isPinned) {
                                                            MaterialTheme.colorScheme.primary
                                                        } else {
                                                            MaterialTheme.colorScheme.onSurfaceVariant
                                                        },
                                                    )
                                                }
                                                IconButton(onClick = { viewModel.deletePlaylist(playlist.id) }) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.DeleteOutline,
                                                        contentDescription = stringResource(Res.string.action_delete),
                                                    )
                                                }
                                            }
                                        }
                                        repeat(playlistColumns - rowItems.size) {
                                            Spacer(modifier = Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                        }

                        if (accountPlaylists.isNotEmpty()) {
                            item(key = "ytm_playlists_header") {
                                Text(
                                    text = "YouTube Music Playlists",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(
                                        horizontal = SonoraSpacing.md,
                                        vertical = SonoraSpacing.sm,
                                    ),
                                )
                            }
                            val ytmPlaylistRows = accountPlaylists.chunked(playlistColumns)
                            itemsIndexed(
                                items = ytmPlaylistRows,
                                key = { _, row -> "ytm_pl_" + row.joinToString("_") { it.id } },
                            ) { index, rowItems ->
                                SonoraAnimatedListItem(
                                    index = index,
                                    modifier = Modifier.animateItem(),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        rowItems.forEach { playlist ->
                                            TrackRow(
                                                title = playlist.title,
                                                artist = playlist.subtitle,
                                                artworkUrl = playlist.artworkUrl,
                                                onClick = { onPlaylistClick(playlist.id) },
                                                modifier = Modifier.weight(1f),
                                            )
                                        }
                                        repeat(playlistColumns - rowItems.size) {
                                            Spacer(modifier = Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                        }

                        if (accountAlbums.isNotEmpty()) {
                            item(key = "ytm_albums_header") {
                                Text(
                                    text = "YouTube Music Albums",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(
                                        horizontal = SonoraSpacing.md,
                                        vertical = SonoraSpacing.sm,
                                    ),
                                )
                            }
                            val ytmAlbumRows = accountAlbums.chunked(playlistColumns)
                            itemsIndexed(
                                items = ytmAlbumRows,
                                key = { _, row -> "ytm_al_" + row.joinToString("_") { it.id } },
                            ) { index, rowItems ->
                                SonoraAnimatedListItem(
                                    index = index,
                                    modifier = Modifier.animateItem(),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        rowItems.forEach { album ->
                                            TrackRow(
                                                title = album.title,
                                                artist = album.subtitle,
                                                artworkUrl = album.artworkUrl,
                                                onClick = { onPlaylistClick(album.id) },
                                                modifier = Modifier.weight(1f),
                                            )
                                        }
                                        repeat(playlistColumns - rowItems.size) {
                                            Spacer(modifier = Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                LibraryTab.ARTISTS -> {
                    val accountArtists = accountLibrary?.artists.orEmpty()
                    if (state.favoriteArtists.isEmpty() && accountArtists.isEmpty()) {
                        EmptyState(
                            title = stringResource(Res.string.library_tab_artists),
                            subtitle = stringResource(Res.string.library_artists_empty_subtitle),
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(
                                top = headerHeightDp,
                                bottom = LocalMiniPlayerBottomPadding.current,
                            ),
                        ) {
                            itemsIndexed(
                                items = state.favoriteArtists,
                                key = { _, it -> it.id },
                                contentType = { _, _ -> "favorite_artist_row" },
                            ) { index, artist ->
                                SonoraAnimatedListItem(
                                    index = index,
                                    modifier = Modifier.animateItem(),
                                ) {
                                    val sharedKey = "ar:lib_fav:${artist.id}"
                                    val handleClick = rememberSharedArtworkClick(
                                        targetId = artist.id,
                                        sharedKey = sharedKey,
                                        artworkUrl = artist.artworkUrl,
                                        title = artist.name,
                                        onClick = { onArtistClick(artist.id) },
                                    )
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable(onClick = handleClick)
                                            .padding(horizontal = SonoraSpacing.md, vertical = SonoraSpacing.xs),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        ArtworkThumbnail(
                                            imageUrl = artist.artworkUrl,
                                            contentDescription = artist.name,
                                            size = SonoraIconSize.artworkSmall,
                                            shape = CircleShape,
                                            modifier = Modifier.sharedArtwork(sharedKey, CircleShape),
                                        )
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .padding(horizontal = SonoraSpacing.sm),
                                        ) {
                                            Text(
                                                text = artist.name,
                                                style = MaterialTheme.typography.titleSmall,
                                                maxLines = 1,
                                                modifier = Modifier.sharedTitle(sharedKey),
                                            )
                                            artist.subscriberCount?.let { subs ->
                                                Text(
                                                    text = subs,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                )
                                            }
                                        }
                                        IconButton(onClick = { viewModel.toggleFavoriteArtist(artist) }) {
                                            Icon(
                                                imageVector = Icons.Rounded.Favorite,
                                                contentDescription = stringResource(Res.string.action_unlike),
                                                tint = MaterialTheme.colorScheme.secondary,
                                            )
                                        }
                                    }
                                }
                            }
                            if (accountArtists.isNotEmpty()) {
                                item(key = "ytm_artists_header") {
                                    Text(
                                        text = "YouTube Music Artists",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(
                                            horizontal = SonoraSpacing.md,
                                            vertical = SonoraSpacing.sm,
                                        ),
                                    )
                                }
                                itemsIndexed(
                                    items = accountArtists,
                                    key = { _, it -> "ytm_artist_${it.id}" },
                                    contentType = { _, _ -> "ytm_artist_row" },
                                ) { index, artist ->
                                    SonoraAnimatedListItem(
                                        index = index,
                                        modifier = Modifier.animateItem(),
                                    ) {
                                        val sharedKey = "ar:lib_ytm:${artist.id}"
                                        val handleClick = rememberSharedArtworkClick(
                                            targetId = artist.id,
                                            sharedKey = sharedKey,
                                            artworkUrl = artist.artworkUrl,
                                            title = artist.name,
                                            onClick = { onArtistClick(artist.id) },
                                        )
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable(onClick = handleClick)
                                                .padding(horizontal = SonoraSpacing.md, vertical = SonoraSpacing.xs),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            ArtworkThumbnail(
                                                imageUrl = artist.artworkUrl,
                                                contentDescription = artist.name,
                                                size = SonoraIconSize.artworkSmall,
                                                shape = CircleShape,
                                                modifier = Modifier.sharedArtwork(sharedKey, CircleShape),
                                            )
                                            Column(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .padding(horizontal = SonoraSpacing.sm),
                                            ) {
                                                Text(
                                                    text = artist.name,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    maxLines = 1,
                                                    modifier = Modifier.sharedTitle(sharedKey),
                                                )
                                                artist.subscriberCount?.let { subs ->
                                                    Text(
                                                        text = subs,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        maxLines = 1,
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

                LibraryTab.LIKED -> {
                    val accountLiked = remember(accountLibrary?.likedSongs, state.query) {
                        accountLibrary?.likedSongs.orEmpty().filter { it.matchesQuery(state.query) }
                    }
                    if (state.likedSongs.isEmpty() && accountLiked.isEmpty()) {
                        EmptyState(
                            title = stringResource(
                                if (state.query.isBlank()) Res.string.library_tab_liked else Res.string.library_no_results,
                            ),
                            subtitle = stringResource(Res.string.library_empty_subtitle),
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(
                                top = headerHeightDp,
                                bottom = LocalMiniPlayerBottomPadding.current,
                            ),
                        ) {
                            itemsIndexed(
                                state.likedSongs,
                                key = { _, it -> it.id },
                                contentType = { _, _ -> "track_row" },
                            ) { index, song ->
                                SonoraAnimatedListItem(
                                    index = index,
                                    modifier = Modifier.animateItem(),
                                ) {
                                    TrackRow(
                                        title = song.title,
                                        artist = song.artist,
                                        artworkUrl = song.artworkUrl,
                                        durationText = song.durationMs.takeIf { it > 0L }?.let(::formatDurationMs),
                                        isPlaying = song.id == currentPlayingTrackId,
                                        onClick = { viewModel.playSong(song) },
                                    )
                                }
                            }
                            if (isSignedIn && accountLiked.isNotEmpty()) {
                                item(key = "ytm_liked_header") {
                                    Text(
                                        text = "YouTube Music Liked Songs",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(
                                            horizontal = SonoraSpacing.md,
                                            vertical = SonoraSpacing.sm,
                                        ),
                                    )
                                }
                                itemsIndexed(
                                    accountLiked,
                                    key = { _, it -> "ytm_liked_${it.id}" },
                                    contentType = { _, _ -> "track_row" },
                                ) { index, song ->
                                    SonoraAnimatedListItem(
                                        index = index,
                                        modifier = Modifier.animateItem(),
                                    ) {
                                        TrackRow(
                                            title = song.title,
                                            artist = song.artist,
                                            artworkUrl = song.artworkUrl,
                                            durationText = song.durationMs.takeIf { it > 0L }?.let(::formatDurationMs),
                                            isPlaying = song.id == currentPlayingTrackId,
                                            onClick = { viewModel.playSongList(song, accountLiked) },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                LibraryTab.DOWNLOADS -> {
                    if (state.downloads.isEmpty()) {
                        EmptyState(
                            title = stringResource(
                                if (state.query.isBlank()) Res.string.library_tab_downloads else Res.string.library_no_results,
                            ),
                            subtitle = stringResource(Res.string.library_empty_subtitle),
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(
                                top = headerHeightDp,
                                bottom = LocalMiniPlayerBottomPadding.current,
                            ),
                        ) {
                            val failedCount = state.downloads.count {
                                it.status == DownloadStatus.FAILED || it.status == DownloadStatus.CANCELLED
                            }
                            val pendingCount = state.downloads.count {
                                it.status == DownloadStatus.QUEUED || it.status == DownloadStatus.DOWNLOADING
                            }
                            if (failedCount > 0 || pendingCount > 0) {
                                item(key = "download_actions") {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = SonoraSpacing.md),
                                        horizontalArrangement = Arrangement.spacedBy(SonoraSpacing.xs),
                                    ) {
                                        if (failedCount > 0) {
                                            FilledTonalButton(onClick = viewModel::retryFailedDownloads) {
                                                Text(stringResource(Res.string.download_retry_failed, failedCount))
                                            }
                                        }
                                        if (pendingCount > 0) {
                                            TextButton(onClick = viewModel::cancelPendingDownloads) {
                                                Text(stringResource(Res.string.download_cancel_pending, pendingCount))
                                            }
                                        }
                                    }
                                }
                            }
                            itemsIndexed(state.downloads, key = { _, it -> it.song.id }) { index, item ->
                                SonoraAnimatedListItem(
                                    index = index,
                                    modifier = Modifier.animateItem(),
                                ) {
                                    val statusText = when (item.status) {
                                        DownloadStatus.QUEUED -> stringResource(Res.string.download_status_queued)
                                        DownloadStatus.DOWNLOADING -> stringResource(
                                            Res.string.download_status_downloading,
                                            item.progressPercent,
                                        )
                                        DownloadStatus.COMPLETED -> stringResource(Res.string.download_status_completed)
                                        DownloadStatus.FAILED -> stringResource(Res.string.download_status_failed)
                                        DownloadStatus.CANCELLED -> stringResource(Res.string.download_status_cancelled)
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        TrackRow(
                                            title = item.song.title,
                                            artist = "${item.song.artist} • $statusText",
                                            artworkUrl = item.song.artworkUrl,
                                            isDownloaded = item.status == DownloadStatus.COMPLETED,
                                            isPlaying = item.song.id == currentPlayingTrackId,
                                            onClick = {
                                                if (item.status == DownloadStatus.COMPLETED) {
                                                    viewModel.playSong(item.song)
                                                }
                                            },
                                            modifier = Modifier.weight(1f),
                                        )
                                        IconButton(onClick = { viewModel.removeDownload(item.song.id) }) {
                                            Icon(
                                                imageVector = Icons.Rounded.DeleteOutline,
                                                contentDescription = stringResource(Res.string.action_delete),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                LibraryTab.LOCAL -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(top = headerHeightDp),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = SonoraSpacing.md, vertical = SonoraSpacing.xs),
                            horizontalArrangement = Arrangement.spacedBy(SonoraSpacing.xs),
                        ) {
                            Button(onClick = { audioActions.pickFiles() }) {
                                Icon(Icons.Rounded.FolderOpen, contentDescription = null)
                                Text(
                                    text = stringResource(Res.string.library_add_local_files),
                                    modifier = Modifier.padding(start = SonoraSpacing.xxs),
                                )
                            }
                            FilledTonalButton(
                                onClick = { audioActions.scanDevice() },
                            ) {
                                Text(stringResource(Res.string.library_scan_device))
                            }
                        }

                        if (state.localTracks.isEmpty()) {
                            EmptyState(
                                title = stringResource(Res.string.library_tab_local),
                                subtitle = stringResource(Res.string.library_empty_subtitle),
                                modifier = Modifier.weight(1f),
                            )
                        } else {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                                contentPadding = PaddingValues(
                                    bottom = LocalMiniPlayerBottomPadding.current,
                                ),
                            ) {
                            itemsIndexed(state.localTracks, key = { _, it -> it.id }) { index, local ->
                                SonoraAnimatedListItem(
                                    index = index,
                                    modifier = Modifier.animateItem(),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        TrackRow(
                                            title = local.title,
                                            artist = local.artist,
                                            artworkUrl = local.artworkUri,
                                            durationText = local.durationMs.takeIf { it > 0L }?.let(::formatDurationMs),
                                            isDownloaded = true,
                                            isPlaying = local.id == currentPlayingTrackId,
                                            onClick = { viewModel.playSong(local.toSongItem()) },
                                            modifier = Modifier.weight(1f),
                                        )
                                        IconButton(onClick = { viewModel.removeLocalTrack(local.id) }) {
                                            Icon(
                                                imageVector = Icons.Rounded.DeleteOutline,
                                                contentDescription = stringResource(Res.string.action_delete),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                    }
                }

                LibraryTab.HISTORY -> {
                    val accountHistory = remember(accountLibrary?.historySongs, state.query) {
                        accountLibrary?.historySongs.orEmpty().filter { it.matchesQuery(state.query) }
                    }
                    if (state.history.isEmpty() && accountHistory.isEmpty()) {
                        EmptyState(
                            title = stringResource(Res.string.library_tab_history),
                            subtitle = stringResource(Res.string.library_empty_subtitle),
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(
                                top = headerHeightDp,
                                bottom = LocalMiniPlayerBottomPadding.current,
                            ),
                        ) {
                            itemsIndexed(state.history, key = { _, it -> it.id }) { index, song ->
                                SonoraAnimatedListItem(
                                    index = index,
                                    modifier = Modifier.animateItem(),
                                ) {
                                    TrackRow(
                                        title = song.title,
                                        artist = song.artist,
                                        artworkUrl = song.artworkUrl,
                                        durationText = song.durationMs.takeIf { it > 0L }?.let(::formatDurationMs),
                                        isPlaying = song.id == currentPlayingTrackId,
                                        onClick = { viewModel.playSong(song) },
                                    )
                                }
                            }
                            if (isSignedIn && accountHistory.isNotEmpty()) {
                                item(key = "ytm_history_header") {
                                    Text(
                                        text = "YouTube Music History",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(
                                            horizontal = SonoraSpacing.md,
                                            vertical = SonoraSpacing.sm,
                                        ),
                                    )
                                }
                                itemsIndexed(
                                    accountHistory,
                                    key = { _, it -> "ytm_history_${it.id}" },
                                    contentType = { _, _ -> "track_row" },
                                ) { index, song ->
                                    SonoraAnimatedListItem(
                                        index = index,
                                        modifier = Modifier.animateItem(),
                                    ) {
                                        TrackRow(
                                            title = song.title,
                                            artist = song.artist,
                                            artworkUrl = song.artworkUrl,
                                            durationText = song.durationMs.takeIf { it > 0L }?.let(::formatDurationMs),
                                            isPlaying = song.id == currentPlayingTrackId,
                                            onClick = { viewModel.playSongList(song, accountHistory) },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            }

            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .onSizeChanged { headerHeightPx = it.height }
                    .sonoraTopBarGlass(hazeState = headerHazeState)
                    .statusBarsPadding()
                    .padding(bottom = 12.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            start = SonoraSpacing.md,
                            end = SonoraSpacing.xs,
                            top = SonoraSpacing.md,
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = stringResource(Res.string.library_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onImportSpotifyClick) {
                            Icon(
                                imageVector = Icons.Rounded.FileUpload,
                                contentDescription = "Import playlist",
                            )
                        }
                        IconButton(onClick = { showNewPlaylistDialog = true }) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = stringResource(Res.string.library_new_playlist),
                            )
                        }
                        IconButton(onClick = onRecapClick) {
                            Icon(
                                imageVector = Icons.Rounded.AutoGraph,
                                contentDescription = stringResource(Res.string.recap_title),
                            )
                        }
                    }
                }

                val tabRowState = rememberLazyListState()
                LazyRow(
                    state = tabRowState,
                    modifier = Modifier.horizontalFadingEdge(tabRowState),
                    contentPadding = PaddingValues(
                        horizontal = SonoraSpacing.md,
                        vertical = SonoraSpacing.sm,
                    ),
                    horizontalArrangement = Arrangement.spacedBy(SonoraSpacing.xs),
                ) {
                    items(LibraryTab.entries, key = { it.name }, contentType = { "lib_tab" }) { tab ->
                        val labelRes = when (tab) {
                            LibraryTab.PLAYLISTS -> Res.string.library_tab_playlists
                            LibraryTab.ARTISTS -> Res.string.library_tab_artists
                            LibraryTab.LIKED -> Res.string.library_tab_liked
                            LibraryTab.DOWNLOADS -> Res.string.library_tab_downloads
                            LibraryTab.LOCAL -> Res.string.library_tab_local
                            LibraryTab.HISTORY -> Res.string.library_tab_history
                        }
                        SonoraPillTab(
                            selected = state.selectedTab == tab,
                            onClick = { viewModel.selectTab(tab) },
                            label = stringResource(labelRes),
                        )
                    }
                }

                androidx.compose.animation.AnimatedVisibility(visible = importState?.isImporting == true) {
                    importState?.let { activeImport ->
                        val importLabel = when {
                            activeImport.playlistUrl.contains("deezer", ignoreCase = true) -> "Deezer"
                            activeImport.playlistUrl.contains("spotify", ignoreCase = true) -> "Spotify"
                            else -> "playlist"
                        }
                        val progressText = if (activeImport.totalCount > 0) {
                            "Importing $importLabel: ${activeImport.processedCount}/${activeImport.totalCount}"
                        } else {
                            "Fetching $importLabel playlist..."
                        }
                        androidx.compose.material3.Surface(
                            onClick = onImportSpotifyClick,
                            shape = SonoraShapes.medium,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = SonoraSpacing.md, vertical = SonoraSpacing.xs),
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = SonoraSpacing.md, vertical = SonoraSpacing.sm),
                                verticalArrangement = Arrangement.spacedBy(SonoraSpacing.xs),
                            ) {
                                Text(
                                    text = progressText,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                if (activeImport.totalCount > 0) {
                                    androidx.compose.material3.LinearProgressIndicator(
                                        progress = {
                                            (activeImport.processedCount.toFloat() / activeImport.totalCount.toFloat())
                                                .coerceIn(0f, 1f)
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                } else {
                                    androidx.compose.material3.LinearProgressIndicator(
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                            }
                        }
                    }
                }

                val searchable = state.selectedTab == LibraryTab.LIKED ||
                    state.selectedTab == LibraryTab.DOWNLOADS ||
                    state.selectedTab == LibraryTab.LOCAL ||
                    state.selectedTab == LibraryTab.HISTORY
                androidx.compose.animation.AnimatedVisibility(visible = searchable) {
                    SonoraSearchBar(
                        query = state.query,
                        onQueryChange = viewModel::setQuery,
                        onSearch = {},
                        placeholder = stringResource(Res.string.library_search_hint),
                        clearContentDescription = stringResource(Res.string.library_search_clear),
                        modifier = Modifier.padding(
                            horizontal = SonoraSpacing.md,
                            vertical = SonoraSpacing.xs,
                        ),
                    )
                }
            }
        }
    }

    if (showNewPlaylistDialog) {
        SonoraTextInputSheet(
            title = stringResource(Res.string.library_new_playlist),
            confirmLabel = stringResource(Res.string.action_create),
            cancelLabel = stringResource(Res.string.action_cancel),
            label = stringResource(Res.string.library_playlist_name_hint),
            onConfirm = { title ->
                viewModel.createPlaylist(title)
                showNewPlaylistDialog = false
            },
            onDismiss = { showNewPlaylistDialog = false },
        )
    }
}

@Composable
private fun SmartMixRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .sonoraClickable(pressedScale = 0.985f, onClick = onClick)
            .padding(horizontal = SonoraSpacing.md, vertical = SonoraSpacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(SonoraIconSize.artworkMedium)
                .clip(SonoraShapes.small)
                .background(MaterialTheme.colorScheme.secondaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.size(22.dp),
            )
        }
        Spacer(modifier = Modifier.width(SonoraSpacing.sm))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
