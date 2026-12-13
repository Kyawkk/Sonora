package com.kyawzinlinn.sonora.feature.library

import com.kyawzinlinn.sonora.domain.model.ArtistSummary
import com.kyawzinlinn.sonora.domain.model.PlaylistSummary
import com.kyawzinlinn.sonora.domain.model.SongItem
import com.kyawzinlinn.sonora.domain.repository.FavoriteArtist
import com.kyawzinlinn.sonora.domain.repository.LibraryPlaylist

/**
 * Local library first, then whatever the signed-in account adds. An item that exists on both
 * sides is shown once, as the local one (so pins, deletes and likes keep working on it).
 */
internal object LibraryMerge {

    fun playlists(local: List<LibraryPlaylist>, account: List<PlaylistSummary>): List<LibraryPlaylist> {
        if (account.isEmpty()) return local
        val have = local.map { it.id.removePrefix("VL") }.toSet()
        val added = account
            .filter { !it.isAlbum && it.id.removePrefix("VL") !in have }
            .map {
                LibraryPlaylist(
                    id = it.id.removePrefix("VL"),
                    title = it.title,
                    subtitle = it.subtitle,
                    artworkUrl = it.artworkUrl,
                    isCustom = false,
                    fromAccount = true,
                )
            }
        return local + added
    }

    fun artists(local: List<FavoriteArtist>, account: List<ArtistSummary>): List<FavoriteArtist> {
        if (account.isEmpty()) return local
        val have = local.map { it.id }.toSet()
        val added = account.filter { it.id !in have }.map {
            FavoriteArtist(
                id = it.id,
                name = it.name,
                artworkUrl = it.artworkUrl,
                subscriberCount = it.subscriberCount,
                fromAccount = true,
            )
        }
        return local + added
    }

    /** Liked songs or history: local order first, then the account's songs not already listed. */
    fun songs(local: List<SongItem>, account: List<SongItem>): List<SongItem> =
        if (account.isEmpty()) local else (local + account).distinctBy { it.id }
}
