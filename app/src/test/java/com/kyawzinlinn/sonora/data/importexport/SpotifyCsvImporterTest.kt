package com.kyawzinlinn.sonora.data.importexport

import com.kyawzinlinn.sonora.domain.model.AppResult
import com.kyawzinlinn.sonora.domain.model.ArtistDetail
import com.kyawzinlinn.sonora.domain.model.AudioQualityConfig
import com.kyawzinlinn.sonora.domain.model.PlaylistDetail
import com.kyawzinlinn.sonora.domain.model.SearchResults
import com.kyawzinlinn.sonora.domain.model.SongItem
import com.kyawzinlinn.sonora.domain.repository.CategoryPage
import com.kyawzinlinn.sonora.domain.repository.HomeFeed
import com.kyawzinlinn.sonora.domain.repository.LibraryFolder
import com.kyawzinlinn.sonora.domain.repository.LibraryPlaylist
import com.kyawzinlinn.sonora.domain.repository.LibraryRepository
import com.kyawzinlinn.sonora.domain.repository.MusicDiscoveryRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SpotifyCsvImporterTest {

    private val importer = SpotifyCsvImporter(FakeDiscoveryRepo, FakeLibraryRepo)

    @Test
    fun `parseSpotifyCsv handles BOM, quoted commas, and standard headers`() {
        val csv = """
            ${"\uFEFF"}Track URI,Track Name,Artist Name(s),Album Name
            spotify:track:1,"Hello, World","Artist A, Artist B",Album 1
            spotify:track:2,Midnight City,M83,Hurry Up
        """.trimIndent()

        val rows = importer.parseSpotifyCsv(csv)
        assertEquals(2, rows.size)
        assertEquals("Hello, World", rows[0].title)
        assertEquals("Artist A, Artist B", rows[0].artist)
        assertEquals("Midnight City", rows[1].title)
        assertEquals("M83", rows[1].artist)
    }

    @Test
    fun `parseSpotifyCsv returns empty for invalid headers`() {
        val csv = "ColA,ColB\n1,2"
        assertTrue(importer.parseSpotifyCsv(csv).isEmpty())
    }

    private object FakeDiscoveryRepo : MusicDiscoveryRepository {
        override suspend fun getHomeFeed() = AppResult.Success(HomeFeed())
        override suspend fun search(query: String) = AppResult.Success(SearchResults())
        override suspend fun getSearchSuggestions(query: String) = AppResult.Success(emptyList<String>())
        override suspend fun getPlaylistDetail(playlistId: String) = AppResult.Success(PlaylistDetail(playlistId, ""))
        override suspend fun getArtistDetail(artistId: String) = AppResult.Success(ArtistDetail(artistId, ""))
        override suspend fun getCategoryPage(
            browseId: String?,
            params: String?,
            title: String,
            continuation: String?,
        ) = AppResult.Success(CategoryPage(title = title))
        override suspend fun resolveStreamUrl(videoId: String, quality: AudioQualityConfig) = AppResult.Success("")
    }

    private object FakeLibraryRepo : LibraryRepository {
        override fun observeLikedSongs(): Flow<List<SongItem>> = flowOf(emptyList())
        override fun observeLikedSongIds(): Flow<Set<String>> = flowOf(emptySet())
        override suspend fun toggleLikeSong(song: SongItem) {}
        override fun observePlaylists(): Flow<List<LibraryPlaylist>> = flowOf(emptyList())
        override fun observeSavedPlaylistIds(): Flow<Set<String>> = flowOf(emptySet())
        override fun observePlaylist(playlistId: String): Flow<LibraryPlaylist?> = flowOf(null)
        override fun observePlaylistTracks(playlistId: String): Flow<List<SongItem>> = flowOf(emptyList())
        override suspend fun createCustomPlaylist(title: String, songs: List<SongItem>) = "id"
        override suspend fun toggleSavePlaylist(playlist: LibraryPlaylist, songs: List<SongItem>) {}
        override suspend fun renamePlaylist(playlistId: String, newTitle: String) {}
        override suspend fun deletePlaylist(playlistId: String) {}
        override suspend fun togglePinPlaylist(playlistId: String, currentlyPinned: Boolean) {}
        override suspend fun addSongToPlaylist(playlistId: String, song: SongItem) {}
        override suspend fun removeSongFromPlaylist(playlistId: String, trackId: String) {}
        override fun observeFolders(): Flow<List<LibraryFolder>> = flowOf(emptyList())
        override suspend fun createFolder(name: String) {}
        override suspend fun deleteFolder(folderId: String) {}
        override fun observeListeningHistory(limit: Int): Flow<List<SongItem>> = flowOf(emptyList())
        override suspend fun recordPlay(song: SongItem) {}
        override fun observeFavoriteArtists(): Flow<List<com.kyawzinlinn.sonora.domain.repository.FavoriteArtist>> = flowOf(emptyList())
        override fun observeFavoriteArtistIds(): Flow<Set<String>> = flowOf(emptySet())
        override suspend fun toggleFavoriteArtist(artist: com.kyawzinlinn.sonora.domain.repository.FavoriteArtist) {}
    }
}
