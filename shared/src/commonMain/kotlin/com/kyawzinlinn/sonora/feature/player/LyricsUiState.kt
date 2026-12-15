package com.kyawzinlinn.sonora.feature.player

import com.kyawzinlinn.sonora.data.lyrics.TrackLyrics

sealed interface LyricsUiState {
    data object Loading : LyricsUiState
    data object Empty : LyricsUiState
    data class Content(val lyrics: TrackLyrics) : LyricsUiState
    data class Error(val message: String) : LyricsUiState
}
