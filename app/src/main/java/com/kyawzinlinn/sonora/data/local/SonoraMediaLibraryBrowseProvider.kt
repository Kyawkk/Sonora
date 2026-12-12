package com.kyawzinlinn.sonora.data.local

import com.kyawzinlinn.sonora.R
import com.kyawzinlinn.sonora.common.AppText
import com.kyawzinlinn.sonora.domain.model.AppResult
import com.kyawzinlinn.sonora.domain.model.AudioQualityConfig
import com.kyawzinlinn.sonora.domain.model.SongItem
import com.kyawzinlinn.sonora.domain.model.toPlaybackTrack
import com.kyawzinlinn.sonora.domain.repository.DownloadRepository
import com.kyawzinlinn.sonora.domain.repository.LibraryRepository
import com.kyawzinlinn.sonora.domain.repository.MusicDiscoveryRepository
import com.kyawzinlinn.sonora.playback.BrowseMediaNode
import com.kyawzinlinn.sonora.playback.MediaLibraryBrowseProvider
import com.kyawzinlinn.sonora.playback.model.PlaybackTrack
import kotlinx.coroutines.flow.first
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow

@Singleton
class SonoraMediaLibraryBrowseProvider @Inject constructor(
    private val libraryRepository: LibraryRepository,
    private val downloadRepository: DownloadRepository,
    private val discoveryRepository: MusicDiscoveryRepository,
) : MediaLibraryBrowseProvider {

    override suspend fun getChildren(parentId: String): List<BrowseMediaNode> = when (parentId) {
        MediaLibraryBrowseProvider.ROOT_ID -> listOf(
            BrowseMediaNode(
                id = MediaLibraryBrowseProvider.LIKED_SONGS_ID,
                title = AppText.get(R.string.auto_liked_songs),
                isBrowsable = true,
                isPlayable = false,
            ),
            BrowseMediaNode(
                id = MediaLibraryBrowseProvider.DOWNLOADS_ID,
                title = AppText.get(R.string.auto_downloads),
                isBrowsable = true,
                isPlayable = false,
            ),
            BrowseMediaNode(
                id = MediaLibraryBrowseProvider.RECENTLY_PLAYED_ID,
                title = AppText.get(R.string.auto_recently_played),
                isBrowsable = true,
                isPlayable = false,
            ),
            BrowseMediaNode(
                id = MediaLibraryBrowseProvider.PLAYLISTS_ID,
                title = AppText.get(R.string.search_filter_playlists),
                isBrowsable = true,
                isPlayable = false,
            ),
        )
        MediaLibraryBrowseProvider.LIKED_SONGS_ID -> {
            libraryRepository.observeLikedSongs().first().map { it.toBrowseNode() }
        }
        MediaLibraryBrowseProvider.DOWNLOADS_ID -> {
            downloadRepository.observeCompletedDownloads().first().map { it.song.toBrowseNode() }
        }
        MediaLibraryBrowseProvider.RECENTLY_PLAYED_ID -> {
            libraryRepository.observeListeningHistory(30).first().map { it.toBrowseNode() }
        }
        MediaLibraryBrowseProvider.PLAYLISTS_ID -> {
            libraryRepository.observePlaylists().first().map { playlist ->
                BrowseMediaNode(
                    id = "$PLAYLIST_PREFIX${playlist.id}",
                    title = playlist.title,
                    subtitle = playlist.subtitle,
                    artworkUrl = playlist.artworkUrl,
                    isBrowsable = true,
                    isPlayable = false,
                )
            }
        }
        else -> {
            if (parentId.startsWith(PLAYLIST_PREFIX)) {
                val playlistId = parentId.removePrefix(PLAYLIST_PREFIX)
                libraryRepository.observePlaylistTracks(playlistId).first().map { it.toBrowseNode() }
            } else {
                emptyList()
            }
        }
    }

    override suspend fun getItem(mediaId: String): BrowseMediaNode? {
        val song = findSongById(mediaId) ?: return null
        return song.toBrowseNode()
    }

    override suspend fun search(query: String): List<BrowseMediaNode> {
        return when (val res = discoveryRepository.search(query)) {
            is AppResult.Success -> res.data.songs.map { it.toBrowseNode() }
            is AppResult.Failure -> emptyList()
        }
    }

    override suspend fun resolvePlayableTracks(mediaIds: List<String>): List<PlaybackTrack> {
        return mediaIds.mapNotNull { id ->
            val cleanId = id.removePrefix(SONG_PREFIX)
            val song = findSongById(id) ?: SongItem(id = cleanId, title = "Track", artist = "")
            val downloadedPath = downloadRepository.getCompletedLocalPath(cleanId)
            if (!downloadedPath.isNullOrBlank()) {
                song.toPlaybackTrack(File(downloadedPath).toURI().toString()).copy(isLocal = true)
            } else {
                when (val stream = discoveryRepository.resolveStreamUrl(cleanId, AudioQualityConfig.HIGH)) {
                    is AppResult.Success -> song.toPlaybackTrack(stream.data)
                    is AppResult.Failure -> null
                }
            }
        }
    }

    override suspend fun toggleLikeTrack(
        trackId: String,
        title: String,
        artist: String,
        artworkUrl: String?,
    ): Boolean {
        val cleanId = trackId.removePrefix(SONG_PREFIX)
        val song = SongItem(
            id = cleanId,
            title = title,
            artist = artist,
            artworkUrl = artworkUrl,
        )
        libraryRepository.toggleLikeSong(song)
        return cleanId in libraryRepository.observeLikedSongIds().first()
    }

    override fun observeLikedTrackIds(): Flow<Set<String>> = libraryRepository.observeLikedSongIds()

    private suspend fun findSongById(mediaId: String): SongItem? {
        val cleanId = mediaId.removePrefix(SONG_PREFIX)
        val liked = libraryRepository.observeLikedSongs().first().firstOrNull { it.id == cleanId }
        if (liked != null) return liked
        val downloaded = downloadRepository.observeCompletedDownloads().first().firstOrNull { it.song.id == cleanId }?.song
        if (downloaded != null) return downloaded
        return libraryRepository.observeListeningHistory(50).first().firstOrNull { it.id == cleanId }
    }

    private fun SongItem.toBrowseNode() = BrowseMediaNode(
        id = "$SONG_PREFIX$id",
        title = title,
        subtitle = artist,
        artworkUrl = artworkUrl,
        isBrowsable = false,
        isPlayable = true,
    )

    private companion object {
        const val SONG_PREFIX = "song:"
        const val PLAYLIST_PREFIX = "playlist:"
    }
}
