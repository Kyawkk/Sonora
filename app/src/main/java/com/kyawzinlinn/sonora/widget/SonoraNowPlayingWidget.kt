package com.kyawzinlinn.sonora.widget

import com.kyawzinlinn.sonora.common.AppText
import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.action.ActionParameters
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.kyawzinlinn.sonora.MainActivity
import com.kyawzinlinn.sonora.R
import com.kyawzinlinn.sonora.domain.model.SongItem
import com.kyawzinlinn.sonora.domain.repository.LibraryRepository
import com.kyawzinlinn.sonora.playback.PlaybackController
import com.kyawzinlinn.sonora.playback.model.PlaybackSnapshot
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

@EntryPoint
@InstallIn(SingletonComponent::class)
interface SonoraWidgetEntryPoint {
    fun playbackController(): PlaybackController
    fun libraryRepository(): LibraryRepository
}

object SonoraWidgetStateStore {
    private const val PREFS_NAME = "sonora_widget_prefs"
    private const val KEY_TRACK_ID = "track_id"
    private const val KEY_TITLE = "title"
    private const val KEY_ARTIST = "artist"
    private const val KEY_ARTWORK_URL = "artwork_url"
    private const val KEY_DURATION_MS = "duration_ms"
    private const val KEY_IS_PLAYING = "is_playing"
    private const val KEY_IS_LIKED = "is_liked"

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    data class WidgetState(
        val trackId: String? = null,
        val title: String = "Sonora",
        val artist: String = AppText.get(R.string.widget_tap_to_open),
        val artworkUrl: String? = null,
        val durationMs: Long = 0L,
        val isPlaying: Boolean = false,
        val isLiked: Boolean = false,
    )

    fun read(context: Context): WidgetState {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return WidgetState(
            trackId = prefs.getString(KEY_TRACK_ID, null),
            title = prefs.getString(KEY_TITLE, null) ?: "Sonora",
            artist = prefs.getString(KEY_ARTIST, null) ?: context.getString(R.string.widget_tap_to_open),
            artworkUrl = prefs.getString(KEY_ARTWORK_URL, null),
            durationMs = prefs.getLong(KEY_DURATION_MS, 0L),
            isPlaying = prefs.getBoolean(KEY_IS_PLAYING, false),
            isLiked = prefs.getBoolean(KEY_IS_LIKED, false),
        )
    }

    fun sync(context: Context, snapshot: PlaybackSnapshot, isLiked: Boolean) {
        val track = snapshot.currentTrack
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(KEY_TRACK_ID, track?.id)
            .putString(KEY_TITLE, track?.title ?: "Sonora")
            .putString(KEY_ARTIST, track?.artist ?: context.getString(R.string.widget_tap_to_open))
            .putString(KEY_ARTWORK_URL, track?.artworkUrl)
            .putLong(KEY_DURATION_MS, track?.durationMs ?: 0L)
            .putBoolean(KEY_IS_PLAYING, snapshot.isPlaying)
            .putBoolean(KEY_IS_LIKED, isLiked)
            .apply()

        scope.launch {
            runCatching { SonoraNowPlayingWidget().updateAll(context) }
        }
    }
}

class SonoraNowPlayingWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val state = SonoraWidgetStateStore.read(context)
        provideContent {
            GlanceTheme {
                SonoraWidgetContent(state = state)
            }
        }
    }
}

@Composable
private fun SonoraWidgetContent(state: SonoraWidgetStateStore.WidgetState) {
    val bgColor = ColorProvider(Color(0xFF151821))
    val primaryText = ColorProvider(Color.White)
    val secondaryText = ColorProvider(Color(0xFF9EA6B8))
    val accentBg = ColorProvider(Color(0xFF232836))

    val context = LocalContext.current
    Row(
        modifier = GlanceModifier
            .fillMaxSize()
            .cornerRadius(20.dp)
            .background(bgColor)
            .clickable(actionStartActivity(Intent(context, MainActivity::class.java)))
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = GlanceModifier
                .size(44.dp)
                .cornerRadius(12.dp)
                .background(accentBg),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                provider = ImageProvider(R.mipmap.ic_launcher),
                contentDescription = state.title,
                modifier = GlanceModifier.size(34.dp).cornerRadius(8.dp),
            )
        }

        Spacer(modifier = GlanceModifier.width(12.dp))

        Column(
            modifier = GlanceModifier.defaultWeight(),
        ) {
            Text(
                text = state.title,
                style = TextStyle(
                    color = primaryText,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                ),
                maxLines = 1,
            )
            Text(
                text = state.artist,
                style = TextStyle(
                    color = secondaryText,
                    fontSize = 12.sp,
                ),
                maxLines = 1,
            )
        }

        Spacer(modifier = GlanceModifier.width(8.dp))

        if (state.trackId != null) {
            Box(
                modifier = GlanceModifier
                    .size(36.dp)
                    .cornerRadius(18.dp)
                    .clickable(actionRunCallback<ToggleLikeWidgetAction>()),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = if (state.isLiked) "♥" else "♡",
                    style = TextStyle(
                        color = if (state.isLiked) ColorProvider(Color(0xFF64D2FF)) else secondaryText,
                        fontSize = 18.sp,
                    ),
                )
            }
        }

        Spacer(modifier = GlanceModifier.width(4.dp))

        Box(
            modifier = GlanceModifier
                .size(38.dp)
                .cornerRadius(19.dp)
                .background(ColorProvider(Color.White))
                .clickable(actionRunCallback<TogglePlayPauseWidgetAction>()),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = if (state.isPlaying) "❚❚" else "▶",
                style = TextStyle(
                    color = ColorProvider(Color(0xFF0B0D12)),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                ),
            )
        }

        Spacer(modifier = GlanceModifier.width(4.dp))

        Box(
            modifier = GlanceModifier
                .size(36.dp)
                .cornerRadius(18.dp)
                .clickable(actionRunCallback<SkipNextWidgetAction>()),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "⏭",
                style = TextStyle(
                    color = primaryText,
                    fontSize = 16.sp,
                ),
            )
        }
    }
}

class TogglePlayPauseWidgetAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters,
    ) {
        val entryPoint = EntryPointAccessors.fromApplication(
            context.applicationContext,
            SonoraWidgetEntryPoint::class.java,
        )
        val controller = entryPoint.playbackController()
        if (controller.snapshot.value.currentTrack == null) {
            val intent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
        } else {
            controller.togglePlayPause()
        }
    }
}

class SkipNextWidgetAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters,
    ) {
        val entryPoint = EntryPointAccessors.fromApplication(
            context.applicationContext,
            SonoraWidgetEntryPoint::class.java,
        )
        entryPoint.playbackController().skipToNext()
    }
}

class ToggleLikeWidgetAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters,
    ) {
        val entryPoint = EntryPointAccessors.fromApplication(
            context.applicationContext,
            SonoraWidgetEntryPoint::class.java,
        )
        val track = entryPoint.playbackController().snapshot.value.currentTrack ?: return
        val song = SongItem(
            id = track.id,
            title = track.title,
            artist = track.artist,
            album = track.album,
            artworkUrl = track.artworkUrl,
            durationMs = track.durationMs,
        )
        entryPoint.libraryRepository().toggleLikeSong(song)
        val state = SonoraWidgetStateStore.read(context)
        SonoraWidgetStateStore.sync(
            context = context,
            snapshot = entryPoint.playbackController().snapshot.value,
            isLiked = !state.isLiked,
        )
    }
}

class SonoraWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = SonoraNowPlayingWidget()
}
