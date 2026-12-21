package com.kyawzinlinn.sonora.data.importexport

import com.kyawzinlinn.sonora.common.SharedText
import com.kyawzinlinn.sonora.common.SharedTexts
import com.kyawzinlinn.sonora.domain.model.AppResult
import com.kyawzinlinn.sonora.feature.importspotify.ImportSpotifyUiState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Application-scoped manager that runs playlist imports in the background so navigating
 * away from the import screen never cancels an active import.
 */
class PlaylistImportManager(
    private val importer: SpotifyCsvImporter,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var activeJob: Job? = null

    private val _uiState = MutableStateFlow(ImportSpotifyUiState())
    val uiState: StateFlow<ImportSpotifyUiState> = _uiState.asStateFlow()

    fun onPlaylistNameChange(name: String) {
        _uiState.update { it.copy(playlistName = name, errorMessage = null) }
    }

    fun onPlaylistUrlChange(url: String) {
        _uiState.update { it.copy(playlistUrl = url, errorMessage = null) }
    }

    fun onCsvContentChange(content: String) {
        val bundle = SonoraPlaylistCodec.decode(content)
        _uiState.update {
            it.copy(
                csvContent = content,
                selectedFileName = null,
                selectedFileTrackCount = null,
                playlistName = if (it.playlistName.isBlank() && bundle != null && bundle.title.isNotBlank()) {
                    bundle.title
                } else {
                    it.playlistName
                },
                errorMessage = null,
            )
        }
    }

    fun onFileSelected(fileName: String, content: String) {
        val bundle = SonoraPlaylistCodec.decode(content)
        val suggestedName = bundle?.title?.takeIf { it.isNotBlank() }
            ?: fileName.substringBeforeLast('.').replace('_', ' ').trim()
        _uiState.update {
            it.copy(
                csvContent = content,
                selectedFileName = fileName,
                selectedFileTrackCount = bundle?.songs?.size,
                playlistName = suggestedName.ifBlank { it.playlistName },
                errorMessage = null,
            )
        }
    }

    fun clearSelectedFile() {
        _uiState.update {
            it.copy(
                csvContent = "",
                selectedFileName = null,
                selectedFileTrackCount = null,
                errorMessage = null,
            )
        }
    }

    fun clearMessages() {
        _uiState.update { it.copy(errorMessage = null, completedMessage = null, importedPlaylistId = null) }
    }

    fun consumeImportedPlaylist() {
        _uiState.update { it.copy(importedPlaylistId = null) }
    }

    fun importExternalPayload(
        payload: String,
        onDone: (playlistId: String?, message: String) -> Unit = { _, _ -> },
    ) {
        val bundle = SonoraPlaylistCodec.decodeSharePayload(payload)
        if (bundle == null) {
            onDone(null, "Invalid Sonora playlist link.")
            return
        }
        scope.launch {
            when (val res = importer.importBundle(bundle)) {
                is AppResult.Success -> onDone(
                    res.data.playlistId,
                    "Imported \"${bundle.title}\" (${res.data.matchedCount} tracks)",
                )
                is AppResult.Failure -> onDone(null, res.error.userMessage)
            }
        }
    }

    fun importExternalWifiUrl(
        url: String,
        onDone: (playlistId: String?, message: String) -> Unit = { _, _ -> },
    ) {
        scope.launch {
            when (val res = importer.importFromWifiUrl(url)) {
                is AppResult.Success -> onDone(
                    res.data.playlistId,
                    "Imported ${res.data.matchedCount} tracks over Wi-Fi",
                )
                is AppResult.Failure -> onDone(null, res.error.userMessage)
            }
        }
    }

    fun importInlineJson(
        jsonContent: String,
        onDone: (playlistId: String?, message: String) -> Unit = { _, _ -> },
    ) {
        val current = _uiState.value
        if (current.isImporting) return
        val bundle = SonoraPlaylistCodec.decode(jsonContent) ?: return
        _uiState.update {
            it.copy(
                isImporting = true,
                processedCount = bundle.songs.size,
                totalCount = bundle.songs.size,
                errorMessage = null,
                completedMessage = null,
                importedPlaylistId = null,
            )
        }
        activeJob = scope.launch {
            when (val res = importer.importBundle(bundle, current.playlistName)) {
                is AppResult.Success -> {
                    val msg = SharedTexts.get(
                        SharedText.MSG_IMPORTED_TRACKS,
                        res.data.matchedCount,
                        res.data.totalCount,
                    )
                    _uiState.update {
                        it.copy(
                            isImporting = false,
                            completedMessage = msg,
                            importedPlaylistId = res.data.playlistId,
                        )
                    }
                    onDone(res.data.playlistId, msg)
                }
                is AppResult.Failure -> {
                    _uiState.update {
                        it.copy(
                            isImporting = false,
                            errorMessage = res.error.userMessage,
                        )
                    }
                    onDone(null, res.error.userMessage)
                }
            }
        }
    }

    fun startImport() {
        val current = _uiState.value
        if (current.isImporting) return

        _uiState.update {
            it.copy(
                isImporting = true,
                processedCount = 0,
                totalCount = 0,
                errorMessage = null,
                completedMessage = null,
                importedPlaylistId = null,
            )
        }

        activeJob = scope.launch {
            val onProgress: (Int, Int) -> Unit = { processed, total ->
                _uiState.update {
                    it.copy(processedCount = processed, totalCount = total)
                }
            }
            val result = if (current.playlistUrl.isNotBlank()) {
                importer.importFromUrl(
                    playlistUrl = current.playlistUrl,
                    customPlaylistName = current.playlistName,
                    onProgress = onProgress,
                )
            } else {
                importer.importCsv(
                    playlistName = current.playlistName,
                    csvContent = current.csvContent,
                    onProgress = onProgress,
                )
            }

            when (result) {
                is AppResult.Success -> _uiState.update {
                    it.copy(
                        isImporting = false,
                        completedMessage = SharedTexts.get(
                            SharedText.MSG_IMPORTED_TRACKS,
                            result.data.matchedCount,
                            result.data.totalCount,
                        ),
                        importedPlaylistId = result.data.playlistId,
                    )
                }
                is AppResult.Failure -> _uiState.update {
                    it.copy(
                        isImporting = false,
                        errorMessage = result.error.userMessage,
                    )
                }
            }
        }
    }
}
