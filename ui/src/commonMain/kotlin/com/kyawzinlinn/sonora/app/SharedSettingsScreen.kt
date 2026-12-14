package com.kyawzinlinn.sonora.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.kyawzinlinn.sonora.core.designsystem.resources.Res
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_title
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_theme_mode
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_theme_system
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_theme_light
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_theme_dark
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_pure_black
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_pure_black_desc
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_audio_quality
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_audio_quality_low
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_audio_quality_medium
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_audio_quality_high
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_autoplay_radio
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_autoplay_radio_desc
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_normalize_volume
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_normalize_volume_desc
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_sponsorblock
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_sponsorblock_desc
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_genius_lyrics
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_genius_lyrics_desc
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraSpacing
import com.kyawzinlinn.sonora.core.designsystem.theme.ThemeModeConfig
import com.kyawzinlinn.sonora.data.preferences.AppPreferences
import com.kyawzinlinn.sonora.data.preferences.UserPreferencesRepository
import com.kyawzinlinn.sonora.domain.model.AudioQualityConfig
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

/** The settings Desktop and iOS have so far: theme, audio and lyrics. Android keeps its fuller screen. */
@Composable
fun SharedSettingsScreen(repository: UserPreferencesRepository, modifier: Modifier = Modifier) {
    val prefs by remember(repository) { repository.preferences }.collectAsState(AppPreferences())
    val scope = rememberCoroutineScope()

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(SonoraSpacing.md),
        verticalArrangement = Arrangement.spacedBy(SonoraSpacing.md),
    ) {
        Text(stringResource(Res.string.settings_title), style = MaterialTheme.typography.headlineMedium)

        Text(stringResource(Res.string.settings_theme_mode), style = MaterialTheme.typography.titleMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(
                ThemeModeConfig.SYSTEM to Res.string.settings_theme_system,
                ThemeModeConfig.LIGHT to Res.string.settings_theme_light,
                ThemeModeConfig.DARK to Res.string.settings_theme_dark,
            ).forEach { (mode, label) ->
                FilterChip(
                    selected = prefs.themeMode == mode,
                    onClick = { scope.launch { repository.setThemeMode(mode) } },
                    label = { Text(stringResource(label)) },
                )
            }
        }
        SwitchRow(
            title = stringResource(Res.string.settings_pure_black),
            subtitle = stringResource(Res.string.settings_pure_black_desc),
            checked = prefs.usePureBlack,
        ) { scope.launch { repository.setUsePureBlack(it) } }

        Text(stringResource(Res.string.settings_audio_quality), style = MaterialTheme.typography.titleMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(
                AudioQualityConfig.LOW to Res.string.settings_audio_quality_low,
                AudioQualityConfig.MEDIUM to Res.string.settings_audio_quality_medium,
                AudioQualityConfig.HIGH to Res.string.settings_audio_quality_high,
            ).forEach { (quality, label) ->
                FilterChip(
                    selected = prefs.audioQuality == quality,
                    onClick = { scope.launch { repository.setAudioQuality(quality) } },
                    label = { Text(stringResource(label)) },
                )
            }
        }
        SwitchRow(
            title = stringResource(Res.string.settings_autoplay_radio),
            subtitle = stringResource(Res.string.settings_autoplay_radio_desc),
            checked = prefs.autoplayRadio,
        ) { scope.launch { repository.setAutoplayRadio(it) } }
        SwitchRow(
            title = stringResource(Res.string.settings_normalize_volume),
            subtitle = stringResource(Res.string.settings_normalize_volume_desc),
            checked = prefs.normalizeVolume,
        ) { scope.launch { repository.setNormalizeVolume(it) } }
        SwitchRow(
            title = stringResource(Res.string.settings_sponsorblock),
            subtitle = stringResource(Res.string.settings_sponsorblock_desc),
            checked = prefs.sponsorBlockEnabled,
        ) { scope.launch { repository.setSponsorBlockEnabled(it) } }
        SwitchRow(
            title = stringResource(Res.string.settings_genius_lyrics),
            subtitle = stringResource(Res.string.settings_genius_lyrics_desc),
            checked = prefs.geniusLyricsEnabled,
        ) { scope.launch { repository.setGeniusLyricsEnabled(it) } }
    }
}

@Composable
private fun SwitchRow(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
