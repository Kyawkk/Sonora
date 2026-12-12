package com.kyawzinlinn.sonora.feature.radio

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kyawzinlinn.sonora.domain.model.RadioStation
import com.kyawzinlinn.sonora.domain.repository.RadioRepository
import com.kyawzinlinn.sonora.playback.PlaybackController
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class RadioViewModel @Inject constructor(
    private val radioRepository: RadioRepository,
    private val playbackController: PlaybackController,
) : ViewModel() {

    /** null until the first list arrives, so the screen can show a skeleton instead of an empty page. */
    val stations: StateFlow<List<RadioStation>?> = radioRepository.observeStations()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = null,
        )

    fun playStation(station: RadioStation) {
        playbackController.playTrack(station.toPlaybackTrack())
    }

    fun toggleLike(stationId: String) {
        viewModelScope.launch {
            radioRepository.toggleLike(stationId)
        }
    }
}
