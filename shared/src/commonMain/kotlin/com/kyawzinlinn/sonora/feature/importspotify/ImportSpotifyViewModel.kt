package com.kyawzinlinn.sonora.feature.importspotify

import androidx.lifecycle.ViewModel
import com.kyawzinlinn.sonora.data.importexport.PlaylistImportManager
import kotlinx.coroutines.flow.StateFlow

data class ImportSpotifyUiState(
    val playlistName: String = "",
    val playlistUrl: String = "",
    val csvContent: String = "",
    val selectedFileName: String? = null,
    val selectedFileTrackCount: Int? = null,
    val isImporting: Boolean = false,
    val processedCount: Int = 0,
    val totalCount: Int = 0,
    val errorMessage: String? = null,
    val completedMessage: String? = null,
    val importedPlaylistId: String? = null,
)

class ImportSpotifyViewModel(
    private val manager: PlaylistImportManager,
) : ViewModel() {

    val uiState: StateFlow<ImportSpotifyUiState> = manager.uiState

    fun onPlaylistNameChange(name: String) = manager.onPlaylistNameChange(name)

    fun onPlaylistUrlChange(url: String) = manager.onPlaylistUrlChange(url)

    fun onCsvContentChange(content: String) = manager.onCsvContentChange(content)

    fun onFileSelected(fileName: String, content: String) = manager.onFileSelected(fileName, content)

    fun clearSelectedFile() = manager.clearSelectedFile()

    fun consumeImportedPlaylist() = manager.consumeImportedPlaylist()

    fun startImport() = manager.startImport()
}
