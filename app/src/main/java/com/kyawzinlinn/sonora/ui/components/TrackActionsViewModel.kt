package com.kyawzinlinn.sonora.ui.components

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kyawzinlinn.sonora.domain.model.SongItem
import com.kyawzinlinn.sonora.domain.playback.TrackPlaybackLauncher
import com.kyawzinlinn.sonora.domain.repository.LibraryPlaylist
import com.kyawzinlinn.sonora.domain.repository.LibraryRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Shared actions for the per-track overflow menu that don't belong to any single screen:
 * play next, add to playlist, create a playlist from a track.
 */
@HiltViewModel
class TrackActionsViewModel @Inject constructor(
    private val trackPlaybackLauncher: TrackPlaybackLauncher,
    private val libraryRepository: LibraryRepository,
) : ViewModel() {

    /** User-created playlists that a song can be added to. */
    val customPlaylists: StateFlow<List<LibraryPlaylist>> =
        libraryRepository.observePlaylists()
            .map { list -> list.filter { it.isCustom && !it.isLiked } }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun playNext(song: SongItem, onResult: (TrackActionEvent) -> Unit) {
        viewModelScope.launch {
            val error = trackPlaybackLauncher.playNext(song)
            onResult(
                if (error != null) TrackActionEvent.Error(error.userMessage) else TrackActionEvent.PlayingNext,
            )
        }
    }

    /** Plays [song] with YouTube Music's endless radio queued after it. */
    fun startRadio(song: SongItem, onResult: (TrackActionEvent) -> Unit) {
        viewModelScope.launch {
            val error = trackPlaybackLauncher.startRadio(song)
            onResult(if (error != null) TrackActionEvent.Error(error.userMessage) else TrackActionEvent.RadioStarted)
        }
    }

    fun addToPlaylist(playlist: LibraryPlaylist, song: SongItem, onResult: (TrackActionEvent) -> Unit) {
        viewModelScope.launch {
            libraryRepository.addSongToPlaylist(playlist.id, song)
            onResult(TrackActionEvent.AddedToPlaylist(playlist.title))
        }
    }

    fun createPlaylistWithSong(title: String, song: SongItem, onResult: (TrackActionEvent) -> Unit) {
        val name = title.trim()
        if (name.isEmpty()) return
        viewModelScope.launch {
            libraryRepository.createCustomPlaylist(name, listOf(song))
            onResult(TrackActionEvent.AddedToPlaylist(name))
        }
    }
}

sealed interface TrackActionEvent {
    data object PlayingNext : TrackActionEvent
    data object RadioStarted : TrackActionEvent
    data class AddedToPlaylist(val playlistTitle: String) : TrackActionEvent
    data class Error(val message: String) : TrackActionEvent
}
