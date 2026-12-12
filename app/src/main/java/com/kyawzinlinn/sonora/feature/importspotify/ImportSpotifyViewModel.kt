package com.kyawzinlinn.sonora.feature.importspotify

import com.kyawzinlinn.sonora.R
import com.kyawzinlinn.sonora.common.AppText
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kyawzinlinn.sonora.data.importexport.SpotifyCsvImporter
import com.kyawzinlinn.sonora.domain.model.AppResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ImportSpotifyUiState(
    val playlistName: String = "",
    val csvContent: String = "",
    val isImporting: Boolean = false,
    val processedCount: Int = 0,
    val totalCount: Int = 0,
    val errorMessage: String? = null,
    val completedMessage: String? = null,
)

@HiltViewModel
class ImportSpotifyViewModel @Inject constructor(
    private val importer: SpotifyCsvImporter,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ImportSpotifyUiState())
    val uiState: StateFlow<ImportSpotifyUiState> = _uiState.asStateFlow()

    fun onPlaylistNameChange(name: String) {
        _uiState.update { it.copy(playlistName = name, errorMessage = null) }
    }

    fun onCsvContentChange(content: String) {
        _uiState.update { it.copy(csvContent = content, errorMessage = null) }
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
            )
        }

        viewModelScope.launch {
            val result = importer.importCsv(
                playlistName = current.playlistName,
                csvContent = current.csvContent,
            ) { processed, total ->
                _uiState.update {
                    it.copy(processedCount = processed, totalCount = total)
                }
            }

            when (result) {
                is AppResult.Success -> _uiState.update {
                    it.copy(
                        isImporting = false,
                        completedMessage = AppText.get(R.string.msg_imported_tracks, result.data.matchedCount, result.data.totalCount),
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
