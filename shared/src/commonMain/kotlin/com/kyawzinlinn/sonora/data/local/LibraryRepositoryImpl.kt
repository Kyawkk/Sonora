package com.kyawzinlinn.sonora.data.local

import com.kyawzinlinn.sonora.common.currentTimeMillis
import com.kyawzinlinn.sonora.common.randomId
import com.kyawzinlinn.sonora.data.local.dao.LibraryDao
import com.kyawzinlinn.sonora.data.local.entity.FavoriteArtistEntity
import com.kyawzinlinn.sonora.data.local.entity.LikedSongEntity
import com.kyawzinlinn.sonora.data.local.entity.ListeningHistoryEntity
import com.kyawzinlinn.sonora.data.local.entity.PlaylistEntity
import com.kyawzinlinn.sonora.data.local.entity.PlaylistFolderEntity
import com.kyawzinlinn.sonora.data.local.entity.PlaylistTrackEntity
import com.kyawzinlinn.sonora.domain.model.SongItem
import com.kyawzinlinn.sonora.domain.repository.FavoriteArtist
import com.kyawzinlinn.sonora.domain.repository.LibraryFolder
import com.kyawzinlinn.sonora.domain.repository.LibraryPlaylist
import com.kyawzinlinn.sonora.domain.repository.LibraryRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class LibraryRepositoryImpl(
    private val dao: LibraryDao,
) : LibraryRepository {

    override fun observeLikedSongs(): Flow<List<SongItem>> =
        dao.observeLikedSongs().map { list ->
            list.map {
                SongItem(
                    id = it.id,
                    title = it.title,
                    artist = it.artist,
                    album = it.album,
                    artistId = it.artistId,
                    albumId = it.albumId,
                    artworkUrl = it.artworkUrl,
                    durationMs = it.durationMs,
                )
            }
        }

    override fun observeLikedSongIds(): Flow<Set<String>> =
        dao.observeLikedSongIds().map { it.toSet() }

    override suspend fun toggleLikeSong(song: SongItem) {
        if (dao.isSongLiked(song.id)) {
            dao.deleteLikedSong(song.id)
        } else {
            dao.upsertLikedSong(
                LikedSongEntity(
                    id = song.id,
                    title = song.title,
                    artist = song.artist,
                    album = song.album,
                    artistId = song.artistId,
                    albumId = song.albumId,
                    artworkUrl = song.artworkUrl,
                    durationMs = song.durationMs,
                    likedAt = currentTimeMillis(),
                ),
            )
        }
    }

    override fun observePlaylists(): Flow<List<LibraryPlaylist>> =
        dao.observePlaylists().map { list ->
            list.map { it.toDomain() }
        }

    override fun observeSavedPlaylistIds(): Flow<Set<String>> =
        dao.observeSavedPlaylistIds().map { it.toSet() }

    override fun observePlaylist(playlistId: String): Flow<LibraryPlaylist?> =
        dao.observePlaylist(playlistId).map { it?.toDomain() }

    override fun observePlaylistTracks(playlistId: String): Flow<List<SongItem>> =
        dao.observePlaylistTracks(playlistId).map { list ->
            list.map {
                SongItem(
                    id = it.trackId,
                    title = it.title,
                    artist = it.artist,
                    album = it.album,
                    artistId = it.artistId,
                    albumId = it.albumId,
                    artworkUrl = it.artworkUrl,
                    durationMs = it.durationMs,
                )
            }
        }

    override suspend fun createCustomPlaylist(
        title: String,
        songs: List<SongItem>,
        sourcePrefix: String,
    ): String {
        val prefix = sourcePrefix.trim().ifEmpty { "custom" }
        val id = "${prefix}_${randomId()}"
        val now = currentTimeMillis()
        val playlist = PlaylistEntity(
            id = id,
            title = title.trim(),
            subtitle = "${songs.size} tracks",
            artworkUrl = songs.firstOrNull()?.artworkUrl,
            isCustom = true,
            isLiked = false,
            isPinned = false,
            folderId = null,
            createdAt = now,
            updatedAt = now,
        )
        val trackEntities = songs.mapIndexed { index, song ->
            PlaylistTrackEntity(
                playlistId = id,
                trackId = song.id,
                position = index,
                title = song.title,
                artist = song.artist,
                album = song.album,
                artistId = song.artistId,
                albumId = song.albumId,
                artworkUrl = song.artworkUrl,
                durationMs = song.durationMs,
            )
        }
        dao.createPlaylistWithTracks(playlist, trackEntities)
        return id
    }

    override suspend fun renamePlaylist(playlistId: String, newTitle: String) {
        dao.renamePlaylist(playlistId, newTitle.trim(), currentTimeMillis())
    }

    override suspend fun deletePlaylist(playlistId: String) {
        dao.deletePlaylist(playlistId)
    }

    override suspend fun togglePinPlaylist(playlistId: String, currentlyPinned: Boolean) {
        dao.setPlaylistPinned(playlistId, !currentlyPinned, currentTimeMillis())
    }

    override suspend fun toggleSavePlaylist(playlist: LibraryPlaylist, songs: List<SongItem>) {
        val existing = dao.getPlaylistById(playlist.id)
        val now = currentTimeMillis()
        if (existing != null) {
            if (!existing.isCustom) {
                dao.deletePlaylist(playlist.id)
            }
            return
        }
        dao.upsertPlaylist(
            PlaylistEntity(
                id = playlist.id,
                title = playlist.title,
                subtitle = playlist.subtitle,
                artworkUrl = playlist.artworkUrl ?: songs.firstOrNull()?.artworkUrl,
                isCustom = false,
                isLiked = true,
                isPinned = false,
                folderId = null,
                createdAt = now,
                updatedAt = now,
            ),
        )
        if (songs.isNotEmpty()) {
            dao.upsertPlaylistTracks(
                songs.mapIndexed { index, song ->
                    PlaylistTrackEntity(
                        playlistId = playlist.id,
                        trackId = song.id,
                        position = index,
                        title = song.title,
                        artist = song.artist,
                        album = song.album,
                        artistId = song.artistId,
                        albumId = song.albumId,
                        artworkUrl = song.artworkUrl,
                        durationMs = song.durationMs,
                    )
                },
            )
        }
    }

    override suspend fun addSongToPlaylist(playlistId: String, song: SongItem) {
        val nextPos = dao.getMaxPlaylistPosition(playlistId) + 1
        dao.upsertPlaylistTracks(
            listOf(
                PlaylistTrackEntity(
                    playlistId = playlistId,
                    trackId = song.id,
                    position = nextPos,
                    title = song.title,
                    artist = song.artist,
                    album = song.album,
                    artistId = song.artistId,
                    albumId = song.albumId,
                    artworkUrl = song.artworkUrl,
                    durationMs = song.durationMs,
                ),
            ),
        )
    }

    override suspend fun removeSongFromPlaylist(playlistId: String, trackId: String) {
        dao.deleteTrackFromPlaylist(playlistId, trackId)
    }

    override fun observeFolders(): Flow<List<LibraryFolder>> =
        dao.observeFolders().map { list ->
            list.map { LibraryFolder(id = it.id, name = it.name) }
        }

    override suspend fun createFolder(name: String) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        dao.upsertFolder(
            PlaylistFolderEntity(
                id = "folder_${randomId()}",
                name = trimmed,
                createdAt = currentTimeMillis(),
            ),
        )
    }

    override suspend fun deleteFolder(folderId: String) {
        dao.deleteFolder(folderId)
    }

    override fun observeListeningHistory(limit: Int): Flow<List<SongItem>> =
        dao.observeListeningHistory(limit).map { list ->
            list.map {
                SongItem(
                    id = it.trackId,
                    title = it.title,
                    artist = it.artist,
                    album = it.album,
                    artistId = it.artistId,
                    albumId = it.albumId,
                    artworkUrl = it.artworkUrl,
                    durationMs = it.durationMs,
                )
            }
        }

    override fun observeMostPlayed(limit: Int): Flow<List<SongItem>> =
        dao.observeMostPlayed(limit).map { list ->
            list.map {
                SongItem(
                    id = it.trackId,
                    title = it.title,
                    artist = it.artist,
                    album = it.album,
                    artistId = it.artistId,
                    albumId = it.albumId,
                    artworkUrl = it.artworkUrl,
                    durationMs = it.durationMs,
                )
            }
        }

    override suspend fun clearListeningHistory() {
        dao.clearListeningHistory()
    }

    override suspend fun recordPlay(song: SongItem) {
        val nextCount = (dao.getPlayCount(song.id) ?: 0) + 1
        dao.upsertListeningHistory(
            ListeningHistoryEntity(
                trackId = song.id,
                title = song.title,
                artist = song.artist,
                album = song.album,
                artistId = song.artistId,
                albumId = song.albumId,
                artworkUrl = song.artworkUrl,
                durationMs = song.durationMs,
                playedAt = currentTimeMillis(),
                playCount = nextCount,
            ),
        )
    }

    override fun observeFavoriteArtists(): Flow<List<FavoriteArtist>> =
        dao.observeFavoriteArtists().map { list ->
            list.map {
                FavoriteArtist(
                    id = it.id,
                    name = it.name,
                    artworkUrl = it.artworkUrl,
                    subscriberCount = it.subscriberCount,
                )
            }
        }

    override fun observeFavoriteArtistIds(): Flow<Set<String>> =
        dao.observeFavoriteArtistIds().map { it.toSet() }

    override suspend fun toggleFavoriteArtist(artist: FavoriteArtist) {
        if (dao.isFavoriteArtist(artist.id)) {
            dao.deleteFavoriteArtist(artist.id)
        } else {
            dao.upsertFavoriteArtist(
                FavoriteArtistEntity(
                    id = artist.id,
                    name = artist.name,
                    artworkUrl = artist.artworkUrl,
                    subscriberCount = artist.subscriberCount,
                    addedAt = currentTimeMillis(),
                ),
            )
        }
    }

    private fun PlaylistEntity.toDomain(): LibraryPlaylist = LibraryPlaylist(
        id = id,
        title = title,
        subtitle = subtitle,
        artworkUrl = artworkUrl,
        isCustom = isCustom,
        isLiked = isLiked,
        isPinned = isPinned,
        folderId = folderId,
    )
}
