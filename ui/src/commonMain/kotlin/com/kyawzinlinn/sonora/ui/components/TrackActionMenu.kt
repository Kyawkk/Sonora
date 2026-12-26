package com.kyawzinlinn.sonora.ui.components

import org.jetbrains.compose.resources.stringResource
import com.kyawzinlinn.sonora.core.designsystem.resources.Res
import com.kyawzinlinn.sonora.feature.player.LocalPlayerPlatformActions
import com.kyawzinlinn.sonora.core.designsystem.resources.action_add_to_playlist
import com.kyawzinlinn.sonora.core.designsystem.resources.action_add_to_queue_short
import com.kyawzinlinn.sonora.core.designsystem.resources.action_back
import com.kyawzinlinn.sonora.core.designsystem.resources.action_cancel
import com.kyawzinlinn.sonora.core.designsystem.resources.action_copy_link
import com.kyawzinlinn.sonora.core.designsystem.resources.action_create
import com.kyawzinlinn.sonora.core.designsystem.resources.action_download
import com.kyawzinlinn.sonora.core.designsystem.resources.action_go_to_album
import com.kyawzinlinn.sonora.core.designsystem.resources.action_go_to_artist
import com.kyawzinlinn.sonora.core.designsystem.resources.action_like
import com.kyawzinlinn.sonora.core.designsystem.resources.action_liked_short
import com.kyawzinlinn.sonora.core.designsystem.resources.action_more
import com.kyawzinlinn.sonora.core.designsystem.resources.action_play_next
import com.kyawzinlinn.sonora.core.designsystem.resources.action_share
import com.kyawzinlinn.sonora.core.designsystem.resources.action_song_details
import com.kyawzinlinn.sonora.core.designsystem.resources.action_start_radio
import com.kyawzinlinn.sonora.core.designsystem.resources.detail_album
import com.kyawzinlinn.sonora.core.designsystem.resources.detail_artist
import com.kyawzinlinn.sonora.core.designsystem.resources.detail_availability
import com.kyawzinlinn.sonora.core.designsystem.resources.detail_duration
import com.kyawzinlinn.sonora.core.designsystem.resources.detail_offline_no
import com.kyawzinlinn.sonora.core.designsystem.resources.detail_offline_yes
import com.kyawzinlinn.sonora.core.designsystem.resources.detail_source
import com.kyawzinlinn.sonora.core.designsystem.resources.detail_source_live
import com.kyawzinlinn.sonora.core.designsystem.resources.detail_source_local
import com.kyawzinlinn.sonora.core.designsystem.resources.detail_source_youtube
import com.kyawzinlinn.sonora.core.designsystem.resources.detail_title
import com.kyawzinlinn.sonora.core.designsystem.resources.detail_video_id
import com.kyawzinlinn.sonora.core.designsystem.resources.download_status_completed
import com.kyawzinlinn.sonora.core.designsystem.resources.library_new_playlist
import com.kyawzinlinn.sonora.core.designsystem.resources.library_playlist_name_hint
import com.kyawzinlinn.sonora.core.designsystem.resources.track_action_added_to_playlist
import com.kyawzinlinn.sonora.core.designsystem.resources.track_action_link_copied
import com.kyawzinlinn.sonora.core.designsystem.resources.track_action_no_playlists
import com.kyawzinlinn.sonora.core.designsystem.resources.track_action_playing_next
import com.kyawzinlinn.sonora.core.designsystem.resources.track_action_radio_started
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.foundation.BorderStroke
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.koin.compose.viewmodel.koinViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kyawzinlinn.sonora.core.designsystem.component.ArtworkThumbnail
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraMotion
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraShapes
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraSpacing
import com.kyawzinlinn.sonora.data.importexport.NearbyHandoffTrack
import com.kyawzinlinn.sonora.data.importexport.NearbyPlaybackOffer
import com.kyawzinlinn.sonora.data.importexport.WifiNearbyHub
import com.kyawzinlinn.sonora.domain.model.SongItem
import com.kyawzinlinn.sonora.domain.repository.LibraryPlaylist
import com.kyawzinlinn.sonora.feature.player.PlaybackHandoffSheet
import com.kyawzinlinn.sonora.feature.player.formatDurationMs

import kotlinx.coroutines.launch
import androidx.compose.material.icons.rounded.Radio

/**
 * Overflow ("⋮") button shown on every track row. Tapping it opens [TrackActionsSheet], a
 * frosted-glass bottom sheet that blurs the screen behind it.
 *
 * Like / Download / Add to queue stay screen-owned callbacks. Play next, Add to playlist,
 * Share and Copy link are handled via [TrackActionsViewModel]. Go to artist / album only
 * appear when the song has the id and the caller passes a navigation callback.
 */
@Composable
fun PlatformTrackOverflowMenuButton(
    song: SongItem,
    isLiked: Boolean,
    isDownloaded: Boolean,
    onToggleLike: () -> Unit,
    onDownloadClick: () -> Unit,
    onAddToQueueClick: () -> Unit,
    onGoToArtist: ((String) -> Unit)? = null,
    onGoToAlbum: ((String) -> Unit)? = null,
) {
    var showSheet by remember { mutableStateOf(false) }

    IconButton(onClick = { showSheet = true }) {
        Icon(
            imageVector = Icons.Rounded.MoreVert,
            contentDescription = stringResource(Res.string.action_more),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }

    if (showSheet) {
        TrackActionsSheet(
            song = song,
            isLiked = isLiked,
            isDownloaded = isDownloaded,
            onToggleLike = onToggleLike,
            onDownloadClick = onDownloadClick,
            onAddToQueueClick = onAddToQueueClick,
            onGoToArtist = onGoToArtist,
            onGoToAlbum = onGoToAlbum,
            onDismiss = { showSheet = false },
        )
    }
}

private enum class SheetPage { Actions, Playlists, Details }

private val SheetShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TrackActionsSheet(
    song: SongItem,
    isLiked: Boolean,
    isDownloaded: Boolean,
    onToggleLike: () -> Unit,
    onDownloadClick: () -> Unit,
    onAddToQueueClick: () -> Unit,
    onGoToArtist: ((String) -> Unit)?,
    onGoToAlbum: ((String) -> Unit)?,
    onDismiss: () -> Unit,
) {
    val hazeState = LocalHazeState.current
    val actions: TrackActionsViewModel? =
        if (LocalInspectionMode.current) null else koinViewModel<TrackActionsViewModel>()

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    var page by remember { mutableStateOf(SheetPage.Actions) }
    var showHandoffSheet by remember { mutableStateOf(false) }

    val isLocal = song.id.startsWith("local:")
    val canShare = !isLocal && !song.isLive
    val artistId = song.artistId?.takeIf { it.isNotBlank() }
    val albumId = song.albumId?.takeIf { it.isNotBlank() }

    val toast = LocalToaster.current
    val msgPlayingNext = stringResource(Res.string.track_action_playing_next)
    val msgRadioStarted = stringResource(Res.string.track_action_radio_started)
    val msgAddedTemplate = stringResource(Res.string.track_action_added_to_playlist)
    val msgLinkCopied = stringResource(Res.string.track_action_link_copied)
    val platform = LocalPlayerPlatformActions.current
    val copyToClipboard = rememberCopyToClipboard()
    val onResult: (TrackActionEvent) -> Unit = { event ->
        val message = when (event) {
            TrackActionEvent.PlayingNext -> msgPlayingNext
            TrackActionEvent.RadioStarted -> msgRadioStarted
            is TrackActionEvent.AddedToPlaylist ->
                msgAddedTemplate.replace(Regex("%(1\\$)?s"), event.playlistTitle)
            is TrackActionEvent.Error -> event.message
        }
        toast(message)
    }

    // Animate the sheet away, then run the action (so navigation happens after it's gone).
    fun closeThen(action: () -> Unit = {}) {
        scope.launch { sheetState.hide() }.invokeOnCompletion {
            onDismiss()
            action()
        }
    }

    SonoraGlassSheet(onDismiss = onDismiss, sheetState = sheetState) {
            SongHeader(song)

            AnimatedContent(
                targetState = page,
                transitionSpec = {
                    val forward = targetState != SheetPage.Actions
                    val duration = SonoraMotion.MEDIUM_DURATION_MS
                    val enter = slideInHorizontally(
                        tween(duration, easing = SonoraMotion.EmphasizedDecelerateEasing),
                    ) { if (forward) it / 4 else -it / 4 } + fadeIn(tween(duration))
                    val exit = slideOutHorizontally(
                        tween(duration, easing = SonoraMotion.StandardEasing),
                    ) { if (forward) -it / 4 else it / 4 } + fadeOut(tween(SonoraMotion.FAST_DURATION_MS))
                    (enter togetherWith exit) using SizeTransform(clip = false)
                },
                label = "trackSheetPage",
            ) { current ->
                when (current) {
                    SheetPage.Actions -> Column {
                        // Quick actions row
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(SonoraSpacing.xs),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = SonoraSpacing.md, vertical = SonoraSpacing.sm),
                        ) {
                            if (!song.isLive) {
                                QuickActionTile(
                                    icon = Icons.AutoMirrored.Rounded.PlaylistPlay,
                                    label = stringResource(Res.string.action_play_next),
                                    onClick = { closeThen { actions?.playNext(song, onResult) } },
                                )
                            }
                            QuickActionTile(
                                icon = Icons.AutoMirrored.Rounded.QueueMusic,
                                label = stringResource(Res.string.action_add_to_queue_short),
                                onClick = { closeThen(onAddToQueueClick) },
                            )
                            QuickActionTile(
                                icon = if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                label = stringResource(if (isLiked) Res.string.action_liked_short else Res.string.action_like),
                                tint = if (isLiked) MaterialTheme.colorScheme.secondary else null,
                                onClick = { closeThen(onToggleLike) },
                            )
                            if (!isLocal && !song.isLive) {
                                QuickActionTile(
                                    icon = if (isDownloaded) Icons.Rounded.DownloadDone else Icons.Rounded.Download,
                                    label = stringResource(
                                        if (isDownloaded) Res.string.download_status_completed else Res.string.action_download,
                                    ),
                                    enabled = !isDownloaded,
                                    onClick = { closeThen(onDownloadClick) },
                                )
                            }
                        }

                        val secondaryRows = buildList<Triple<ImageVector, String, () -> Unit>> {
                            if (!song.isLive && !isLocal && actions != null) {
                                add(Triple(Icons.Rounded.Radio, stringResource(Res.string.action_start_radio)) {
                                    closeThen { actions.startRadio(song, onResult) }
                                })
                            }
                            if (!song.isLive && actions != null) {
                                add(Triple(Icons.AutoMirrored.Rounded.PlaylistAdd, stringResource(Res.string.action_add_to_playlist)) {
                                    page = SheetPage.Playlists
                                })
                            }
                            if (artistId != null && onGoToArtist != null) {
                                add(Triple(Icons.Rounded.Person, stringResource(Res.string.action_go_to_artist)) {
                                    closeThen { onGoToArtist(artistId) }
                                })
                            }
                            if (albumId != null && onGoToAlbum != null) {
                                add(Triple(Icons.Rounded.Album, stringResource(Res.string.action_go_to_album)) {
                                    closeThen { onGoToAlbum(albumId) }
                                })
                            }
                            add(Triple(Icons.Rounded.Info, stringResource(Res.string.action_song_details)) {
                                page = SheetPage.Details
                            })
                            if (!isLocal) {
                                add(Triple(Icons.Rounded.Devices, "Play on another device") {
                                    showHandoffSheet = true
                                })
                            }
                            if (canShare) {
                                add(Triple(Icons.Rounded.Share, stringResource(Res.string.action_share)) {
                                    closeThen { platform.shareTrack(song.id, song.title, song.artist) }
                                })
                                add(Triple(Icons.Rounded.Link, stringResource(Res.string.action_copy_link)) {
                                    closeThen {
                                        copyToClipboard(platform.trackLink(song.id))
                                        toast(msgLinkCopied)
                                    }
                                })
                            }
                        }
                        Surface(
                            shape = SonoraShapes.large,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f),
                            border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = SonoraSpacing.md, vertical = SonoraSpacing.xs),
                        ) {
                            Column {
                                secondaryRows.forEachIndexed { index, (icon, label, onClick) ->
                                    SheetRow(
                                        icon = icon,
                                        text = label,
                                        onClick = onClick,
                                    )
                                    if (index < secondaryRows.lastIndex) {
                                        HorizontalDivider(
                                            modifier = Modifier.padding(start = 48.dp),
                                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f),
                                        )
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(SonoraSpacing.sm))
                    }

                    SheetPage.Details -> {
                        PlatformBackHandler { page = SheetPage.Actions }
                        SongDetailsPage(
                            song = song,
                            isLocal = isLocal,
                            isDownloaded = isDownloaded,
                            onBack = { page = SheetPage.Actions },
                        )
                    }

                    SheetPage.Playlists -> {
                        PlatformBackHandler { page = SheetPage.Actions }
                        if (actions != null) {
                            val playlists by actions.customPlaylists.collectAsStateWithLifecycle()
                            PlaylistPickerPage(
                                playlists = playlists,
                                onBack = { page = SheetPage.Actions },
                                onPlaylistSelected = { playlist ->
                                    closeThen { actions.addToPlaylist(playlist, song, onResult) }
                                },
                                onCreatePlaylist = { name ->
                                    closeThen { actions.createPlaylistWithSong(name, song, onResult) }
                                },
                            )
                        }
                    }
                }
            }
    }

    if (showHandoffSheet) {
        PlaybackHandoffSheet(
            offerProvider = {
                NearbyPlaybackOffer(
                    tracks = listOf(
                        NearbyHandoffTrack(
                            id = song.id,
                            title = song.title,
                            artist = song.artist,
                            album = song.album,
                            artworkUrl = song.artworkUrl,
                            durationMs = song.durationMs,
                            isLiveStream = song.isLive,
                            artistId = song.artistId,
                        ),
                    ),
                    currentIndex = 0,
                    positionMs = 0L,
                    isPlaying = true,
                    deviceName = "Sonora",
                    senderId = WifiNearbyHub.instanceId,
                )
            },
            onHandoffAccepted = {
                showHandoffSheet = false
                closeThen {}
            },
            onShowMessage = { msg -> toast(msg) },
            onDismiss = { showHandoffSheet = false },
        )
    }
}

@Composable
fun SongHeader(song: SongItem) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = SonoraSpacing.md, vertical = SonoraSpacing.xs),
    ) {
        ArtworkThumbnail(
            imageUrl = song.artworkUrl,
            contentDescription = null,
            shape = SonoraShapes.medium,
        )
        Spacer(Modifier.width(SonoraSpacing.sm))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = song.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (song.artist.isNotBlank()) {
                Text(
                    text = song.artist,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun RowScope.QuickActionTile(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    tint: Color? = null,
    enabled: Boolean = true,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .weight(1f)
            .clip(SonoraShapes.large)
            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f))
            .clickable(enabled = enabled, onClick = onClick)
            .alpha(if (enabled) 1f else 0.5f)
            .padding(vertical = SonoraSpacing.sm, horizontal = SonoraSpacing.xxs),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint ?: MaterialTheme.colorScheme.onSurface,
        )
        Spacer(Modifier.size(SonoraSpacing.xxs))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun SheetRow(
    icon: ImageVector,
    text: String,
    onClick: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(SonoraSpacing.md),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = SonoraSpacing.md, vertical = 12.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp),
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
            modifier = Modifier.size(18.dp),
        )
    }
}

@Composable
fun PlaylistPickerPage(
    playlists: List<LibraryPlaylist>,
    onBack: () -> Unit,
    onPlaylistSelected: (LibraryPlaylist) -> Unit,
    onCreatePlaylist: (String) -> Unit,
) {
    var creating by remember { mutableStateOf(false) }
    var newName by remember { mutableStateOf("") }

    Column {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = SonoraSpacing.xs, vertical = SonoraSpacing.xxs),
        ) {
            IconButton(onClick = { if (creating) creating = false else onBack() }) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(Res.string.action_back),
                )
            }
            Text(
                text = stringResource(if (creating) Res.string.library_new_playlist else Res.string.action_add_to_playlist),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
        }

        if (creating) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = SonoraSpacing.md),
            ) {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    singleLine = true,
                    placeholder = { Text(stringResource(Res.string.library_playlist_name_hint)) },
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    horizontalArrangement = Arrangement.End,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = SonoraSpacing.xs),
                ) {
                    TextButton(onClick = { creating = false }) {
                        Text(stringResource(Res.string.action_cancel))
                    }
                    TextButton(
                        onClick = { onCreatePlaylist(newName) },
                        enabled = newName.isNotBlank(),
                    ) {
                        Text(stringResource(Res.string.action_create))
                    }
                }
            }
        } else {
            SheetRow(
                icon = Icons.Rounded.Add,
                text = stringResource(Res.string.library_new_playlist),
                onClick = { creating = true },
            )
            if (playlists.isEmpty()) {
                Text(
                    text = stringResource(Res.string.track_action_no_playlists),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = SonoraSpacing.lg, vertical = SonoraSpacing.sm),
                )
            } else {
                LazyColumn(modifier = Modifier.heightIn(max = 360.dp)) {
                    items(playlists.size, key = { playlists[it].id }) { index ->
                        val playlist = playlists[index]
                        com.kyawzinlinn.sonora.core.designsystem.component.SonoraAnimatedListItem(
                            index = index,
                            modifier = Modifier.animateItem(),
                        ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onPlaylistSelected(playlist) }
                                .padding(horizontal = SonoraSpacing.md, vertical = SonoraSpacing.xs),
                        ) {
                            if (playlist.artworkUrl.isNullOrBlank()) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(SonoraShapes.small)
                                        .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.LibraryMusic,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            } else {
                                ArtworkThumbnail(
                                    imageUrl = playlist.artworkUrl,
                                    contentDescription = null,
                                    size = 48.dp,
                                )
                            }
                            Spacer(Modifier.width(SonoraSpacing.sm))
                            Text(
                                text = playlist.title,
                                style = MaterialTheme.typography.bodyLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SongDetailsPage(
    song: SongItem,
    isLocal: Boolean,
    isDownloaded: Boolean,
    onBack: () -> Unit,
) {
    Column {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = SonoraSpacing.xs, vertical = SonoraSpacing.xxs),
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(Res.string.action_back),
                )
            }
            Text(
                text = stringResource(Res.string.action_song_details),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
        }
        val source = when {
            isLocal -> stringResource(Res.string.detail_source_local)
            song.isLive -> stringResource(Res.string.detail_source_live)
            else -> stringResource(Res.string.detail_source_youtube)
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = SonoraSpacing.lg, vertical = SonoraSpacing.xs),
            verticalArrangement = Arrangement.spacedBy(SonoraSpacing.sm),
        ) {
            DetailLine(stringResource(Res.string.detail_title), song.title)
            DetailLine(stringResource(Res.string.detail_artist), song.artist.takeIf { it.isNotBlank() })
            DetailLine(stringResource(Res.string.detail_album), song.album?.takeIf { it.isNotBlank() })
            if (!song.isLive && song.durationMs > 0L) {
                DetailLine(stringResource(Res.string.detail_duration), formatDurationMs(song.durationMs))
            }
            DetailLine(stringResource(Res.string.detail_source), source)
            if (!isLocal && !song.isLive) {
                DetailLine(
                    stringResource(Res.string.detail_availability),
                    stringResource(if (isDownloaded) Res.string.detail_offline_yes else Res.string.detail_offline_no),
                )
                DetailLine(stringResource(Res.string.detail_video_id), song.id)
            }
        }
        Spacer(Modifier.size(SonoraSpacing.sm))
    }
}

@Composable
private fun DetailLine(label: String, value: String?) {
    if (value.isNullOrBlank()) return
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        androidx.compose.foundation.text.selection.SelectionContainer {
            Text(
                text = value,
                style = MaterialTheme.typography.bodyLarge,
            )
        }
    }
}
