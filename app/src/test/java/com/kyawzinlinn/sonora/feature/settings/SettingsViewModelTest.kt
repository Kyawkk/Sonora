package com.kyawzinlinn.sonora.feature.settings

import com.kyawzinlinn.sonora.core.designsystem.theme.ThemeModeConfig
import com.kyawzinlinn.sonora.data.preferences.AppPreferences
import com.kyawzinlinn.sonora.data.preferences.UserPreferencesRepository
import com.kyawzinlinn.sonora.domain.model.AudioQualityConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var fakeRepo: FakeUserPreferencesRepository
    private lateinit var viewModel: SettingsViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        fakeRepo = FakeUserPreferencesRepository()
        viewModel = SettingsViewModel(fakeRepo)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `updating theme, pure black, dynamic color, and offline mode updates uiState`() = runTest {
        val collectorJob = backgroundScope.launch { viewModel.uiState.collect() }

        viewModel.onThemeModeSelected(ThemeModeConfig.DARK)
        viewModel.onPureBlackChanged(true)
        viewModel.onDynamicColorChanged(false)
        viewModel.onOfflineModeChanged(true)
        viewModel.onSponsorBlockChanged(true)
        viewModel.onAudioQualitySelected(AudioQualityConfig.LOW)
        viewModel.onShowAudioQualityBadgeChanged(true)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(ThemeModeConfig.DARK, state.themeMode)
        assertTrue(state.usePureBlack)
        assertFalse(state.useDynamicColor)
        assertTrue(state.offlineMode)
        assertTrue(state.sponsorBlockEnabled)
        assertEquals(AudioQualityConfig.LOW, state.audioQuality)
        assertTrue(state.showAudioQualityBadge)

        collectorJob.cancel()
    }

    private class FakeUserPreferencesRepository : UserPreferencesRepository {
        private val state = MutableStateFlow(AppPreferences())
        override val preferences: Flow<AppPreferences> = state

        override suspend fun setThemeMode(mode: ThemeModeConfig) {
            state.update { it.copy(themeMode = mode) }
        }

        override suspend fun setUseDynamicColor(enabled: Boolean) {
            state.update { it.copy(useDynamicColor = enabled) }
        }

        override suspend fun setUsePureBlack(enabled: Boolean) {
            state.update { it.copy(usePureBlack = enabled) }
        }

        override suspend fun setAnimatedAlbumArt(enabled: Boolean) {
            state.update { it.copy(animatedAlbumArt = enabled) }
        }

        override suspend fun setOfflineMode(enabled: Boolean) {
            state.update { it.copy(offlineMode = enabled) }
        }

        override suspend fun setSponsorBlockEnabled(enabled: Boolean) {
            state.update { it.copy(sponsorBlockEnabled = enabled) }
        }

        override suspend fun setCrossfadeSeconds(seconds: Int) {
            state.update { it.copy(crossfadeSeconds = seconds) }
        }

        override suspend fun setNormalizeVolume(enabled: Boolean) {
            state.update { it.copy(normalizeVolume = enabled) }
        }

        override suspend fun setDesktopEqPreset(preset: com.kyawzinlinn.sonora.playback.DesktopEqPreset) {
            state.update { it.copy(desktopEqPreset = preset) }
        }

        override suspend fun setAudioQuality(quality: AudioQualityConfig) {
            state.update { it.copy(audioQuality = quality) }
        }

        override suspend fun setShowAudioQualityBadge(enabled: Boolean) {
            state.update { it.copy(showAudioQualityBadge = enabled) }
        }
    }
}
