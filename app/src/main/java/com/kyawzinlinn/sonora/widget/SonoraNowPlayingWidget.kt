package com.kyawzinlinn.sonora.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.widget.RemoteViews
import com.kyawzinlinn.sonora.MainActivity
import com.kyawzinlinn.sonora.R
import com.kyawzinlinn.sonora.common.AppText
import com.kyawzinlinn.sonora.common.ArtworkBitmaps
import com.kyawzinlinn.sonora.domain.model.SongItem
import com.kyawzinlinn.sonora.domain.repository.LibraryRepository
import com.kyawzinlinn.sonora.playback.PlaybackController
import com.kyawzinlinn.sonora.playback.model.PlaybackSnapshot
import com.kyawzinlinn.sonora.playback.model.PlaybackTrack
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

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

        scope.launch { runCatching { SonoraWidgetRenderer.update(context) } }
    }
}

/** Artwork pieces for the widget, rebuilt only when the artwork changes. */
private class WidgetArt(val url: String?, val thumb: Bitmap?, val backdrop: Bitmap)

private object WidgetArtCache {
    @Volatile private var cached: WidgetArt? = null

    suspend fun get(context: Context, url: String?): WidgetArt {
        cached?.takeIf { it.url == url }?.let { return it }
        val density = context.resources.displayMetrics.density
        val art = ArtworkBitmaps.load(context, url, 400)
        val accent = ArtworkBitmaps.accentOf(art)
        val thumb = art?.let { ArtworkBitmaps.rounded(it, (56 * density).toInt().coerceAtLeast(96), 14 * density) }
        val backdrop = ArtworkBitmaps.backdrop(art, accent, 720, 200, 24 * density)
        return WidgetArt(url, thumb, backdrop).also { cached = it }
    }
}

/** Builds the widget's RemoteViews from the stored state and pushes them to every widget. */
internal object SonoraWidgetRenderer {
    const val ACTION_PLAY_PAUSE = "com.kyawzinlinn.sonora.widget.PLAY_PAUSE"
    const val ACTION_NEXT = "com.kyawzinlinn.sonora.widget.NEXT"
    const val ACTION_LIKE = "com.kyawzinlinn.sonora.widget.LIKE"

    suspend fun update(context: Context) {
        val manager = AppWidgetManager.getInstance(context)
        val ids = manager.getAppWidgetIds(ComponentName(context, SonoraWidgetReceiver::class.java))
        if (ids.isEmpty()) return
        val state = SonoraWidgetStateStore.read(context)
        val art = runCatching { WidgetArtCache.get(context, state.artworkUrl) }.getOrNull()
        val views = build(context, state, art)
        manager.updateAppWidget(ids, views)
    }

    private fun build(context: Context, state: SonoraWidgetStateStore.WidgetState, art: WidgetArt?): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_now_playing)
        views.setTextViewText(R.id.widget_title, state.title)
        views.setTextViewText(R.id.widget_artist, state.artist)
        if (art != null) {
            views.setImageViewBitmap(R.id.widget_backdrop, art.backdrop)
        }
        if (art?.thumb != null) {
            views.setImageViewBitmap(R.id.widget_art, art.thumb)
        } else {
            views.setImageViewResource(R.id.widget_art, R.mipmap.ic_launcher)
        }
        views.setViewVisibility(R.id.widget_like, if (state.trackId != null) android.view.View.VISIBLE else android.view.View.GONE)
        views.setImageViewResource(
            R.id.widget_like,
            if (state.isLiked) R.drawable.ic_widget_heart_liked else R.drawable.ic_widget_heart,
        )
        views.setImageViewResource(
            R.id.widget_play,
            if (state.isPlaying) R.drawable.ic_widget_pause_dark else R.drawable.ic_widget_play_dark,
        )

        val open = PendingIntent.getActivity(
            context, 0, Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        views.setOnClickPendingIntent(R.id.widget_root, open)
        views.setOnClickPendingIntent(R.id.widget_like, actionIntent(context, ACTION_LIKE, 1))
        views.setOnClickPendingIntent(R.id.widget_play, actionIntent(context, ACTION_PLAY_PAUSE, 2))
        views.setOnClickPendingIntent(R.id.widget_next, actionIntent(context, ACTION_NEXT, 3))
        return views
    }

    private fun actionIntent(context: Context, action: String, requestCode: Int): PendingIntent =
        PendingIntent.getBroadcast(
            context,
            requestCode,
            Intent(context, SonoraWidgetReceiver::class.java).setAction(action),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
}

/**
 * A tap can start the app process cold, before the media controller has connected to the playback
 * service and the current track is known. Wait briefly for it instead of treating it as "nothing playing".
 */
private suspend fun PlaybackController.awaitCurrentTrack(): PlaybackTrack? =
    snapshot.value.currentTrack ?: withTimeoutOrNull(3_000L) {
        snapshot.first { it.currentTrack != null }.currentTrack
    }

class SonoraWidgetReceiver : AppWidgetProvider() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val pending = goAsync()
        scope.launch {
            try {
                SonoraWidgetRenderer.update(context)
            } finally {
                pending.finish()
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            SonoraWidgetRenderer.ACTION_PLAY_PAUSE,
            SonoraWidgetRenderer.ACTION_NEXT,
            SonoraWidgetRenderer.ACTION_LIKE -> {
                val pending = goAsync()
                val action = intent.action
                scope.launch {
                    try {
                        runCatching { handleAction(context.applicationContext, action) }
                    } finally {
                        pending.finish()
                    }
                }
            }
            else -> super.onReceive(context, intent)
        }
    }

    private suspend fun handleAction(context: Context, action: String?) {
        val entryPoint = EntryPointAccessors.fromApplication(context, SonoraWidgetEntryPoint::class.java)
        val controller = entryPoint.playbackController()
        when (action) {
            SonoraWidgetRenderer.ACTION_PLAY_PAUSE -> {
                if (controller.awaitCurrentTrack() == null) {
                    context.startActivity(
                        Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                    )
                    return
                }
                val before = controller.snapshot.value.isPlaying
                controller.togglePlayPause()
                withTimeoutOrNull(1_500L) { controller.snapshot.first { it.isPlaying != before } }
                SonoraWidgetStateStore.sync(
                    context, controller.snapshot.value, SonoraWidgetStateStore.read(context).isLiked,
                )
            }
            SonoraWidgetRenderer.ACTION_NEXT -> {
                val before = controller.awaitCurrentTrack() ?: return
                controller.skipToNext()
                withTimeoutOrNull(2_500L) { controller.snapshot.first { it.currentTrack?.id != before.id } }
                SonoraWidgetStateStore.sync(context, controller.snapshot.value, false)
            }
            SonoraWidgetRenderer.ACTION_LIKE -> {
                val track = controller.awaitCurrentTrack() ?: return
                entryPoint.libraryRepository().toggleLikeSong(
                    SongItem(
                        id = track.id,
                        title = track.title,
                        artist = track.artist,
                        album = track.album,
                        artworkUrl = track.artworkUrl,
                        durationMs = track.durationMs,
                    ),
                )
                SonoraWidgetStateStore.sync(
                    context, controller.snapshot.value, !SonoraWidgetStateStore.read(context).isLiked,
                )
            }
        }
    }
}
