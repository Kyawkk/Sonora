package com.kyawzinlinn.sonora.playback.model

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.concurrent.Volatile

enum class AudioOutputKind {
    SPEAKER,
    WIRED,
    USB_DAC,
    BLUETOOTH,
    HDMI,
    OTHER,
}

data class AudioOutputDeviceUi(
    val id: Int,
    val name: String,
    val typeLabel: String,
    val kind: AudioOutputKind,
    val sampleRatesHz: List<Int> = emptyList(),
)

object AudioOutputHolder {
    private val _devices = MutableStateFlow<List<AudioOutputDeviceUi>>(emptyList())
    val devices: StateFlow<List<AudioOutputDeviceUi>> = _devices.asStateFlow()

    private val _selectedDeviceId = MutableStateFlow<Int?>(null)
    val selectedDeviceId: StateFlow<Int?> = _selectedDeviceId.asStateFlow()

    @Volatile var onRefreshDevices: (() -> Unit)? = null
    @Volatile var onSelectDevice: ((Int?) -> Unit)? = null

    fun updateDevices(list: List<AudioOutputDeviceUi>) {
        _devices.value = list
    }

    fun updateSelectedDevice(id: Int?) {
        _selectedDeviceId.value = id
    }

    fun refresh() {
        onRefreshDevices?.invoke()
    }

    fun selectDevice(id: Int?) {
        _selectedDeviceId.value = id
        onSelectDevice?.invoke(id)
    }
}
