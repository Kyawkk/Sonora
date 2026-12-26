package com.kyawzinlinn.sonora.feature.player

import android.app.Activity
import android.app.Application
import android.content.Context
import android.content.Intent
import android.graphics.Color
import com.kyawzinlinn.sonora.common.ArtworkBitmaps
import androidx.core.graphics.ColorUtils
import androidx.core.content.res.ResourcesCompat
import android.widget.ImageView
import android.view.ViewOutlineProvider
import android.graphics.Outline
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.view.animation.AccelerateInterpolator
import android.view.animation.DecelerateInterpolator
import android.widget.LinearLayout
import android.widget.TextView
import com.kyawzinlinn.sonora.domain.model.AppResult
import com.kyawzinlinn.sonora.data.lyrics.LrcParser
import com.kyawzinlinn.sonora.data.lyrics.LyricsLine
import com.kyawzinlinn.sonora.data.lyrics.LyricsRepository
import com.kyawzinlinn.sonora.data.preferences.UserPreferencesRepository
import com.kyawzinlinn.sonora.playback.PlaybackController
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Floating lyrics bar shown above other apps while a song with synced lyrics plays and Sonora
 * itself is in the background. Needs the "Display over other apps" permission and the Settings
 * toggle; drag it to move it, tap it to open Sonora.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@Singleton
class LyricsOverlayController @Inject constructor(
    @ApplicationContext private val context: Context,
    private val playbackController: PlaybackController,
    private val lyricsRepository: LyricsRepository,
    private val preferencesRepository: UserPreferencesRepository,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val startedActivities = MutableStateFlow(0)
    private val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager

    private var root: LinearLayout? = null
    private var artView: ImageView? = null
    private var currentView: KaraokeTextView? = null
    private var nextView: TextView? = null
    private var params: WindowManager.LayoutParams? = null
    private var lastShownIndex = Int.MIN_VALUE
    private var savedY: Int? = null

    fun start(app: Application) {
        app.registerActivityLifecycleCallbacks(object : Application.ActivityLifecycleCallbacks {
            override fun onActivityStarted(activity: Activity) { startedActivities.update { it + 1 } }
            override fun onActivityStopped(activity: Activity) { startedActivities.update { max(0, it - 1) } }
            override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = Unit
            override fun onActivityResumed(activity: Activity) = Unit
            override fun onActivityPaused(activity: Activity) = Unit
            override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit
            override fun onActivityDestroyed(activity: Activity) = Unit
        })

        val syncedLines = playbackController.snapshot
            .map { it.currentTrack }
            .distinctUntilChangedBy { it?.id }
            .mapLatest { track ->
                if (track == null) {
                    null
                } else {
                    val res = lyricsRepository.fetchLyrics(track.title, track.artist, track.durationMs, track.id)
                    (res as? AppResult.Success)?.data?.takeIf { it.isSynced }?.syncedLines
                }
            }

        scope.launch {
            combine(
                preferencesRepository.preferences.map { it.lyricsOverlayEnabled }.distinctUntilChanged(),
                startedActivities.map { it == 0 }.distinctUntilChanged(),
                playbackController.snapshot.map { it.isPlaying }.distinctUntilChanged(),
                syncedLines,
            ) { enabled, appInBackground, playing, lines ->
                val canDraw = canDrawOverlays()
                android.util.Log.d(
                    TAG,
                    "enabled=$enabled background=$appInBackground playing=$playing permission=$canDraw lyrics=${lines?.size}",
                )
                if (enabled && appInBackground && playing && canDraw) lines else null
            }.distinctUntilChanged().collectLatest { lines ->
                if (lines == null) {
                    withContext(Dispatchers.Main) { removeOverlay() }
                } else {
                    try {
                        withContext(Dispatchers.Main) { showOverlay() }
                        kotlinx.coroutines.coroutineScope {
                            launch {
                                playbackController.snapshot
                                    .map { it.currentTrack?.artworkUrl }
                                    .distinctUntilChanged()
                                    .collectLatest { url ->
                                        val bitmap = ArtworkBitmaps.load(context, url, 256)
                                        val accent = ArtworkBitmaps.accentOf(bitmap)
                                        withContext(Dispatchers.Main) { applyArtwork(bitmap, accent) }
                                    }
                            }
                            // The media controller may only be read on the main thread.
                            playbackController.positionFlow.flowOn(Dispatchers.Main).collect { position ->
                                val now = position.positionMs + LEAD_MS
                                val index = LrcParser.activeLineIndex(lines, now)
                                val start = lines.getOrNull(index)?.timestampMs ?: 0L
                                val end = lines.getOrNull(index + 1)?.timestampMs ?: (start + DEFAULT_LINE_MS)
                                val progress = ((now - start).toFloat() / (end - start).coerceAtLeast(1L)).coerceIn(0f, 1f)
                                withContext(Dispatchers.Main) { render(lines, index, progress) }
                            }

                        }
                    } finally {
                        withContext(kotlinx.coroutines.NonCancellable + Dispatchers.Main) { removeOverlay() }
                    }
                }
            }
        }
    }

    private fun canDrawOverlays(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.M || Settings.canDrawOverlays(context)

    private fun dp(value: Float): Int =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value, context.resources.displayMetrics).roundToInt()

    private fun showOverlay() {
        if (root != null) return
        val metrics = context.resources.displayMetrics
        val statusBar = context.resources.getIdentifier("status_bar_height", "dimen", "android")
            .takeIf { it > 0 }?.let { context.resources.getDimensionPixelSize(it) } ?: dp(24f)
        val bold = runCatching {
            android.graphics.Typeface.createFromAsset(
                context.assets,
                "composeResources/com.kyawzinlinn.sonora.core.designsystem.resources/font/plus_jakarta_sans_bold.ttf",
            )
        }.getOrNull() ?: android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
        val medium = runCatching {
            android.graphics.Typeface.createFromAsset(
                context.assets,
                "composeResources/com.kyawzinlinn.sonora.core.designsystem.resources/font/plus_jakarta_sans_medium.ttf",
            )
        }.getOrNull() ?: android.graphics.Typeface.DEFAULT

        val art = ImageView(context).apply {
            scaleType = ImageView.ScaleType.CENTER_CROP
            outlineProvider = object : ViewOutlineProvider() {
                override fun getOutline(view: View, outline: Outline) {
                    outline.setRoundRect(0, 0, view.width, view.height, dp(12f).toFloat())
                }
            }
            clipToOutline = true
            setBackgroundColor(Color.argb(60, 255, 255, 255))
        }
        val current = KaraokeTextView(context).apply {
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
            typeface = bold ?: android.graphics.Typeface.DEFAULT_BOLD
            gravity = Gravity.START or Gravity.CENTER_VERTICAL
            maxLines = 2
            ellipsize = android.text.TextUtils.TruncateAt.END
        }
        val next = TextView(context).apply {
            setTextColor(Color.argb(150, 255, 255, 255))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f)
            typeface = medium ?: android.graphics.Typeface.DEFAULT
            gravity = Gravity.START
            maxLines = 1
            ellipsize = android.text.TextUtils.TruncateAt.END
            setPadding(0, dp(3f), 0, 0)
        }
        val texts = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL
            addView(current)
            addView(next)
        }
        val container = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(10f), dp(10f), dp(18f), dp(10f))
            background = GradientDrawable().apply {
                cornerRadius = dp(24f).toFloat()
                setColor(Color.argb(225, 18, 18, 22))
                setStroke(dp(1f), Color.argb(40, 255, 255, 255))
            }
            addView(art, LinearLayout.LayoutParams(dp(46f), dp(46f)))
            addView(
                texts,
                LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                    marginStart = dp(12f)
                },
            )
            elevation = dp(8f).toFloat()
        }
        val overlayType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }
        val layoutParams = WindowManager.LayoutParams(
            min((metrics.widthPixels * 0.92f).roundToInt(), dp(620f)),
            WindowManager.LayoutParams.WRAP_CONTENT,
            overlayType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            y = savedY ?: (statusBar + dp(8f))
        }
        container.setOnTouchListener(DragListener(layoutParams))
        try {
            windowManager.addView(container, layoutParams)
        } catch (t: Throwable) {
            android.util.Log.w(TAG, "Could not add the lyrics overlay", t)
            return
        }
        android.util.Log.d(TAG, "overlay shown")
        // Slide down and fade in.
        container.alpha = 0f
        container.translationY = -dp(16f).toFloat()
        container.animate().alpha(1f).translationY(0f).setDuration(280)
            .setInterpolator(DecelerateInterpolator(1.5f)).start()
        root = container
        artView = art
        currentView = current
        nextView = next
        params = layoutParams
        lastShownIndex = Int.MIN_VALUE
    }

    /** Cover thumbnail plus a background washed with the artwork's colour. */
    private fun applyArtwork(bitmap: Bitmap?, accent: Int) {
        val container = root ?: return
        artView?.setImageBitmap(bitmap)
        val deep = ArtworkBitmaps.darken(accent, 0.30f)
        val edge = ArtworkBitmaps.darken(accent, 0.16f)
        container.background = GradientDrawable(
            GradientDrawable.Orientation.LEFT_RIGHT,
            intArrayOf(
                ColorUtils.setAlphaComponent(deep, 238),
                ColorUtils.setAlphaComponent(edge, 232),
            ),
        ).apply {
            cornerRadius = dp(24f).toFloat()
            setStroke(dp(1f), Color.argb(46, 255, 255, 255))
        }
    }

    private fun removeOverlay() {
        val view = root ?: return
        root = null
        artView = null
        currentView = null
        nextView = null
        params = null
        // Slide up and fade out, then take the window away.
        view.animate().cancel()
        view.animate().alpha(0f).translationY(-dp(12f).toFloat()).setDuration(180)
            .setInterpolator(AccelerateInterpolator())
            .withEndAction {
                try { windowManager.removeView(view) } catch (_: Throwable) {}
            }.start()
    }

    private fun render(lines: List<LyricsLine>, index: Int, progress: Float) {
        if (index == lastShownIndex) {
            // Same line: let the light sweep on as it is sung.
            currentView?.glideFillTo(progress)
            return
        }
        val first = lastShownIndex == Int.MIN_VALUE
        lastShownIndex = index
        val current = currentView ?: return
        val next = nextView ?: return
        val currentText = lines.getOrNull(index)?.text?.takeIf { it.isNotBlank() } ?: "♪"
        val nextText = lines.getOrNull(index + 1)?.text.orEmpty()
        val rise = dp(14f).toFloat()

        current.animate().cancel()
        next.animate().cancel()
        if (first) {
            current.setFillNow(progress)
            current.text = currentText
            next.text = nextText
            current.alpha = 1f
            current.translationY = 0f
            next.alpha = 1f
            return
        }
        // Old line lifts away and fades; the new line rises into place from below, and the
        // preview line below it follows a beat later.
        current.animate().alpha(0f).translationY(-rise).setDuration(130)
            .setInterpolator(AccelerateInterpolator())
            .withEndAction {
                // The line that just ended stays fully lit while it leaves; the new one starts empty.
                current.setFillNow(progress)
                current.text = currentText
                current.translationY = rise
                current.animate().alpha(1f).translationY(0f).setDuration(320)
                    .setInterpolator(DecelerateInterpolator(1.6f)).start()
            }.start()
        next.animate().alpha(0f).setDuration(110)
            .withEndAction {
                next.text = nextText
                next.animate().alpha(1f).setStartDelay(120).setDuration(260).start()
            }.start()
    }

    /** A text line that lights up from left to right as it is sung (a dim copy under a bright, clipped one). */
    private inner class KaraokeTextView(context: Context) : androidx.appcompat.widget.AppCompatTextView(context) {
        private var fill = 1f
        private var animator: android.animation.ValueAnimator? = null
        private val dimColor = Color.argb(110, 255, 255, 255)

        fun setFillNow(value: Float) {
            animator?.cancel()
            fill = value.coerceIn(0f, 1f)
            invalidate()
        }

        fun glideFillTo(value: Float) {
            val target = value.coerceIn(0f, 1f)
            animator?.cancel()
            // Position updates arrive a few times a second; a linear glide between them keeps the sweep smooth.
            animator = android.animation.ValueAnimator.ofFloat(fill, target).apply {
                duration = GLIDE_MS
                interpolator = android.view.animation.LinearInterpolator()
                addUpdateListener { fill = it.animatedValue as Float; invalidate() }
                start()
            }
        }

        override fun onDraw(canvas: android.graphics.Canvas) {
            val textLayout = layout
            if (textLayout == null || fill >= 0.999f) {
                super.onDraw(canvas)
                return
            }
            canvas.save()
            canvas.translate(compoundPaddingLeft.toFloat(), extendedPaddingTop.toFloat())
            textLayout.paint.color = dimColor
            textLayout.draw(canvas)
            // Light up the sung part, line by line.
            val lineCount = textLayout.lineCount
            var total = 0f
            for (i in 0 until lineCount) total += textLayout.getLineWidth(i)
            var remaining = fill * total
            textLayout.paint.color = Color.WHITE
            for (i in 0 until lineCount) {
                if (remaining <= 0f) break
                val width = textLayout.getLineWidth(i)
                val left = textLayout.getLineLeft(i)
                canvas.save()
                canvas.clipRect(
                    left, textLayout.getLineTop(i).toFloat(),
                    left + min(width, remaining), textLayout.getLineBottom(i).toFloat(),
                )
                textLayout.draw(canvas)
                canvas.restore()
                remaining -= width
            }
            canvas.restore()
        }
    }

    private inner class DragListener(private val lp: WindowManager.LayoutParams) : View.OnTouchListener {
        private var downRawY = 0f
        private var startY = 0
        private var moved = false

        override fun onTouch(v: View, event: MotionEvent): Boolean {
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downRawY = event.rawY
                    startY = lp.y
                    moved = false
                }
                MotionEvent.ACTION_MOVE -> {
                    val dy = event.rawY - downRawY
                    if (abs(dy) > dp(6f)) moved = true
                    if (moved) {
                        val maxY = (context.resources.displayMetrics.heightPixels - v.height).coerceAtLeast(0)
                        lp.y = (startY + dy.roundToInt()).coerceIn(0, maxY)
                        savedY = lp.y
                        try { windowManager.updateViewLayout(v, lp) } catch (_: Throwable) {}
                    }
                }
                MotionEvent.ACTION_UP -> if (!moved) {
                    context.packageManager.getLaunchIntentForPackage(context.packageName)?.let { launch ->
                        launch.putExtra("com.kyawzinlinn.sonora.OPEN_NOW_PLAYING", true)
                        launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                        context.startActivity(launch)
                    }
                }
            }
            return true
        }
    }

    private companion object {
        /** Show the next line a hair early so the bar leads the voice. */
        const val LEAD_MS = 150L
        const val DEFAULT_LINE_MS = 4000L
        const val GLIDE_MS = 260L
        const val TAG = "LyricsOverlay"
    }
}
