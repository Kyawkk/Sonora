package com.kyawzinlinn.sonora.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Album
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.koin.compose.viewmodel.koinViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kyawzinlinn.sonora.R
import com.kyawzinlinn.sonora.core.designsystem.component.ArtworkThumbnail
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraMotion
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraShapes
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraSpacing
import com.kyawzinlinn.sonora.domain.model.SongItem
import com.kyawzinlinn.sonora.domain.repository.LibraryPlaylist
import com.kyawzinlinn.sonora.feature.player.ShareUtils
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
            contentDescription = stringResource(R.string.action_more),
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
    val context = LocalContext.current
    val hazeState = LocalHazeState.current
    val actions: TrackActionsViewModel? =
        if (LocalInspectionMode.current) null else koinViewModel<TrackActionsViewModel>()

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    var page by remember { mutableStateOf(SheetPage.Actions) }

    val isLocal = song.id.startsWith("local:")
    val canShare = !isLocal && !song.isLive
    val artistId = song.artistId?.takeIf { it.isNotBlank() }
    val albumId = song.albumId?.takeIf { it.isNotBlank() }

    val onResult: (TrackActionEvent) -> Unit = { event ->
        val message = when (event) {
            TrackActionEvent.PlayingNext -> context.getString(R.string.track_action_playing_next)
            TrackActionEvent.RadioStarted -> context.getString(R.string.track_action_radio_started)
            is TrackActionEvent.AddedToPlaylist ->
                context.getString(R.string.track_action_added_to_playlist, event.playlistTitle)
            is TrackActionEvent.Error -> event.message
        }
        Toast.makeText(context.applicationContext, message, Toast.LENGTH_SHORT).show()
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
                                    label = stringResource(R.string.action_play_next),
                                    onClick = { closeThen { actions?.playNext(song, onResult) } },
                                )
                            }
                            QuickActionTile(
                                icon = Icons.AutoMirrored.Rounded.QueueMusic,
                                label = stringResource(R.string.action_add_to_queue_short),
                                onClick = { closeThen(onAddToQueueClick) },
                            )
                            QuickActionTile(
                                icon = if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                label = stringResource(if (isLiked) R.string.action_liked_short else R.string.action_like),
                                tint = if (isLiked) MaterialTheme.colorScheme.secondary else null,
                                onClick = { closeThen(onToggleLike) },
                            )
                            if (!isLocal && !song.isLive) {
                                QuickActionTile(
                                    icon = if (isDownloaded) Icons.Rounded.DownloadDone else Icons.Rounded.Download,
                                    label = stringResource(
                                        if (isDownloaded) R.string.download_status_completed else R.string.action_download,
                                    ),
                                    enabled = !isDownloaded,
                                    onClick = { closeThen(onDownloadClick) },
                                )
                            }
                        }

                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = SonoraSpacing.xxs),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                        )

                        if (!song.isLive && !isLocal && actions != null) {
                            SheetRow(
                                icon = Icons.Rounded.Radio,
                                text = stringResource(R.string.action_start_radio),
                                onClick = { closeThen { actions.startRadio(song, onResult) } },
                            )
                        }
                        if (!song.isLive && actions != null) {
                            SheetRow(
                                icon = Icons.AutoMirrored.Rounded.PlaylistAdd,
                                text = stringResource(R.string.action_add_to_playlist),
                                onClick = { page = SheetPage.Playlists },
                            )
                        }
                        if (artistId != null && onGoToArtist != null) {
                            SheetRow(
                                icon = Icons.Rounded.Person,
                                text = stringResource(R.string.action_go_to_artist),
                                onClick = { closeThen { onGoToArtist(artistId) } },
                            )
                        }
                        if (albumId != null && onGoToAlbum != null) {
                            SheetRow(
                                icon = Icons.Rounded.Album,
                                text = stringResource(R.string.action_go_to_album),
                                onClick = { closeThen { onGoToAlbum(albumId) } },
                            )
                        }
                        SheetRow(
                            icon = Icons.Rounded.Info,
                            text = stringResource(R.string.action_song_details),
                            onClick = { page = SheetPage.Details },
                        )
                        if (canShare) {
                            SheetRow(
                                icon = Icons.Rounded.Share,
                                text = stringResource(R.string.action_share),
                                onClick = {
                                    closeThen { ShareUtils.shareTrack(context, song.id, song.title, song.artist) }
                                },
                            )
                            SheetRow(
                                icon = Icons.Rounded.Link,
                                text = stringResource(R.string.action_copy_link),
                                onClick = { closeThen { copyTrackLink(context, song) } },
                            )
                        }
                    }

                    SheetPage.Details -> {
                        BackHandler { page = SheetPage.Actions }
                        SongDetailsPage(
                            song = song,
                            isLocal = isLocal,
                            isDownloaded = isDownloaded,
                            onBack = { page = SheetPage.Actions },
                        )
                    }

                    SheetPage.Playlists -> {
                        BackHandler { page = SheetPage.Actions }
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
}

@Composable
internal fun SongHeader(song: SongItem) {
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
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = SonoraSpacing.lg, vertical = 14.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.width(SonoraSpacing.md))
        Text(
            text = text,
            style = MaterialTheme.typography.bodyLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
internal fun PlaylistPickerPage(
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
                    contentDescription = stringResource(R.string.action_back),
                )
            }
            Text(
                text = stringResource(if (creating) R.string.library_new_playlist else R.string.action_add_to_playlist),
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
                    placeholder = { Text(stringResource(R.string.library_playlist_name_hint)) },
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    horizontalArrangement = Arrangement.End,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = SonoraSpacing.xs),
                ) {
                    TextButton(onClick = { creating = false }) {
                        Text(stringResource(R.string.action_cancel))
                    }
                    TextButton(
                        onClick = { onCreatePlaylist(newName) },
                        enabled = newName.isNotBlank(),
                    ) {
                        Text(stringResource(R.string.action_create))
                    }
                }
            }
        } else {
            SheetRow(
                icon = Icons.Rounded.Add,
                text = stringResource(R.string.library_new_playlist),
                onClick = { creating = true },
            )
            if (playlists.isEmpty()) {
                Text(
                    text = stringResource(R.string.track_action_no_playlists),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = SonoraSpacing.lg, vertical = SonoraSpacing.sm),
                )
            } else {
                LazyColumn(modifier = Modifier.heightIn(max = 360.dp)) {
                    items(playlists, key = { it.id }) { playlist ->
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

@Composable
private fun SongDetailsPage(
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
                    contentDescription = stringResource(R.string.action_back),
                )
            }
            Text(
                text = stringResource(R.string.action_song_details),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
        }
        val source = when {
            isLocal -> stringResource(R.string.detail_source_local)
            song.isLive -> stringResource(R.string.detail_source_live)
            else -> stringResource(R.string.detail_source_youtube)
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = SonoraSpacing.lg, vertical = SonoraSpacing.xs),
            verticalArrangement = Arrangement.spacedBy(SonoraSpacing.sm),
        ) {
            DetailLine(stringResource(R.string.detail_title), song.title)
            DetailLine(stringResource(R.string.detail_artist), song.artist.takeIf { it.isNotBlank() })
            DetailLine(stringResource(R.string.detail_album), song.album?.takeIf { it.isNotBlank() })
            if (!song.isLive && song.durationMs > 0L) {
                DetailLine(stringResource(R.string.detail_duration), formatDurationMs(song.durationMs))
            }
            DetailLine(stringResource(R.string.detail_source), source)
            if (!isLocal && !song.isLive) {
                DetailLine(
                    stringResource(R.string.detail_availability),
                    stringResource(if (isDownloaded) R.string.detail_offline_yes else R.string.detail_offline_no),
                )
                DetailLine(stringResource(R.string.detail_video_id), song.id)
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

internal fun copyTrackLink(context: Context, song: SongItem) {
    val url = com.kyawzinlinn.sonora.navigation.ShareLink.urlFor(song.id)
        ?: "https://music.youtube.com/watch?v=${song.id}"
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    clipboard.setPrimaryClip(ClipData.newPlainText(song.title, url))
    Toast.makeText(context.applicationContext, R.string.track_action_link_copied, Toast.LENGTH_SHORT).show()
}

/** The Android "more actions" menu, plugged into the shared screens through [LocalTrackOverflowMenu]. */
val AndroidTrackOverflowMenu: @Composable (TrackMenuParams) -> Unit = { p ->
    PlatformTrackOverflowMenuButton(
        song = p.song,
        isLiked = p.isLiked,
        isDownloaded = p.isDownloaded,
        onToggleLike = p.onToggleLike,
        onDownloadClick = p.onDownloadClick,
        onAddToQueueClick = p.onAddToQueueClick,
        onGoToArtist = p.onGoToArtist,
        onGoToAlbum = p.onGoToAlbum,
    )
}
