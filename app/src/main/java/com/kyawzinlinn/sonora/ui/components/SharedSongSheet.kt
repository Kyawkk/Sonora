@file:OptIn(ExperimentalMaterial3Api::class)

package com.kyawzinlinn.sonora.ui.components

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kyawzinlinn.sonora.R
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraSpacing
import com.kyawzinlinn.sonora.domain.model.SongItem

/** Shown when a song link is opened in Sonora: nothing plays until the listener chooses. */
@Composable
fun SharedSongSheet(
    song: SongItem,
    onPlay: () -> Unit,
    onAddToQueue: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val addedMessage = stringResource(R.string.msg_added_to_queue, song.title)
    SonoraGlassSheet(onDismiss = onDismiss) {
        Column(modifier = Modifier.navigationBarsPadding().padding(bottom = SonoraSpacing.md)) {
            Text(
                text = stringResource(R.string.shared_song_title),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = SonoraSpacing.lg, vertical = SonoraSpacing.xs),
            )
            SongHeader(song)
            Row(
                horizontalArrangement = Arrangement.spacedBy(SonoraSpacing.sm),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = SonoraSpacing.lg, vertical = SonoraSpacing.sm),
            ) {
                Button(onClick = onPlay, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                    Text(
                        text = stringResource(R.string.shared_song_play),
                        modifier = Modifier.padding(start = 6.dp),
                    )
                }
                OutlinedButton(
                    onClick = {
                        onAddToQueue()
                        Toast.makeText(context.applicationContext, addedMessage, Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.weight(1f),
                ) {
                    Text(stringResource(R.string.action_add_to_queue))
                }
            }
        }
    }
}
