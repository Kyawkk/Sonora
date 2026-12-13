package com.kyawzinlinn.sonora.feature.library

import com.kyawzinlinn.sonora.domain.model.ArtistSummary
import com.kyawzinlinn.sonora.domain.model.PlaylistSummary
import com.kyawzinlinn.sonora.domain.model.SongItem
import com.kyawzinlinn.sonora.domain.repository.FavoriteArtist
import com.kyawzinlinn.sonora.domain.repository.LibraryPlaylist
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LibraryMergeTest {

    @Test
    fun `account playlists are added after local ones and shown once`() {
        val local = listOf(LibraryPlaylist(id = "PLsame", title = "Mine", isCustom = false))
        val account = listOf(
            PlaylistSummary(id = "VLPLsame", title = "Mine on YouTube"),
            PlaylistSummary(id = "VLPLnew", title = "Only online"),
            PlaylistSummary(id = "MPREbAlbum", title = "An album", isAlbum = true),
        )
        val merged = LibraryMerge.playlists(local, account)
        assertEquals(listOf("PLsame", "PLnew"), merged.map { it.id })
        assertFalse(merged[0].fromAccount)
        assertTrue(merged[1].fromAccount)
        assertEquals("Mine", merged[0].title)
    }

    @Test
    fun `artists merge without duplicates and keep local first`() {
        val local = listOf(FavoriteArtist(id = "UC1", name = "Local one"))
        val account = listOf(ArtistSummary(id = "UC1", name = "Same"), ArtistSummary(id = "UC2", name = "Online"))
        val merged = LibraryMerge.artists(local, account)
        assertEquals(listOf("UC1", "UC2"), merged.map { it.id })
        assertEquals("Local one", merged[0].name)
        assertTrue(merged[1].fromAccount)
    }

    @Test
    fun `songs merge by id and signed out changes nothing`() {
        val a = SongItem(id = "a", title = "A", artist = "x")
        val b = SongItem(id = "b", title = "B", artist = "x")
        assertEquals(listOf("a", "b"), LibraryMerge.songs(listOf(a), listOf(a, b)).map { it.id })
        assertEquals(listOf(a), LibraryMerge.songs(listOf(a), emptyList()))
    }
}
