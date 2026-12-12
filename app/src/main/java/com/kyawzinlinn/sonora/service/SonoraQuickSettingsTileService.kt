package com.kyawzinlinn.sonora.service

import com.kyawzinlinn.sonora.R
import android.annotation.SuppressLint
import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import androidx.annotation.RequiresApi
import com.kyawzinlinn.sonora.MainActivity
import com.kyawzinlinn.sonora.playback.PlaybackController
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@RequiresApi(Build.VERSION_CODES.N)
@AndroidEntryPoint
class SonoraQuickSettingsTileService : TileService() {

    @Inject
    lateinit var playbackController: PlaybackController

    override fun onStartListening() {
        super.onStartListening()
        updateTile()
    }

    override fun onClick() {
        super.onClick()
        val snapshot = playbackController.snapshot.value
        if (snapshot.currentTrack != null) {
            playbackController.togglePlayPause()
            updateTile()
        } else {
            val launchIntent = Intent(this, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                startActivityAndCollapse(
                    android.app.PendingIntent.getActivity(
                        this,
                        0,
                        launchIntent,
                        android.app.PendingIntent.FLAG_IMMUTABLE,
                    ),
                )
            } else {
                launchActivityLegacy(launchIntent)
            }
        }
    }

    @Suppress("DEPRECATION")
    @SuppressLint("StartActivityAndCollapseDeprecated")
    private fun launchActivityLegacy(intent: Intent) {
        startActivityAndCollapse(intent)
    }

    private fun updateTile() {
        val tile = qsTile ?: return
        val snapshot = playbackController.snapshot.value
        val track = snapshot.currentTrack
        tile.label = track?.title ?: "Sonora"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            tile.subtitle = track?.artist ?: getString(if (snapshot.isPlaying) R.string.tile_playing else R.string.tile_tap_to_open)
        }
        tile.state = when {
            snapshot.isPlaying -> Tile.STATE_ACTIVE
            track != null -> Tile.STATE_INACTIVE
            else -> Tile.STATE_INACTIVE
        }
        tile.updateTile()
    }
}
