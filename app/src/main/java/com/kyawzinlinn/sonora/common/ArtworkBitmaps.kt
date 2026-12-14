package com.kyawzinlinn.sonora.common

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import androidx.core.graphics.ColorUtils
import androidx.palette.graphics.Palette
import coil3.SingletonImageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Artwork helpers for surfaces that cannot use Compose blur (the home-screen widget and the
 * floating lyrics bar): loading, accent colour, rounded thumbnails and a blurred, gradient-washed
 * backdrop.
 */
object ArtworkBitmaps {
    const val FALLBACK_ACCENT = 0xFF5B46C9.toInt()

    suspend fun load(context: Context, url: String?, sizePx: Int): Bitmap? = withContext(Dispatchers.IO) {
        if (url.isNullOrBlank()) return@withContext null
        runCatchingCancellable {
            val request = ImageRequest.Builder(context)
                .data(url)
                .size(sizePx)
                .allowHardware(false)
                .build()
            (SingletonImageLoader.get(context).execute(request) as? SuccessResult)?.image?.toBitmap()
        }.getOrNull()
    }

    fun accentOf(bitmap: Bitmap?): Int {
        if (bitmap == null) return FALLBACK_ACCENT
        return runCatchingCancellable {
            val palette = Palette.from(bitmap).maximumColorCount(12).generate()
            palette.vibrantSwatch?.rgb
                ?: palette.lightVibrantSwatch?.rgb
                ?: palette.mutedSwatch?.rgb
                ?: palette.dominantSwatch?.rgb
        }.getOrNull() ?: FALLBACK_ACCENT
    }

    /** Same hue, darker, for backgrounds that must keep white text readable. */
    fun darken(color: Int, value: Float): Int {
        val hsv = FloatArray(3)
        Color.colorToHSV(color, hsv)
        hsv[1] = (hsv[1] * 1.05f).coerceAtMost(1f)
        hsv[2] = (hsv[2] * value).coerceIn(0f, 1f)
        return Color.HSVToColor(hsv)
    }

    /** Centre-cropped square with rounded corners. */
    fun rounded(src: Bitmap, sizePx: Int, radiusPx: Float): Bitmap {
        val out = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val side = minOf(src.width, src.height)
        val srcRect = Rect((src.width - side) / 2, (src.height - side) / 2, (src.width + side) / 2, (src.height + side) / 2)
        val dst = RectF(0f, 0f, sizePx.toFloat(), sizePx.toFloat())
        val clip = Path().apply { addRoundRect(dst, radiusPx, radiusPx, Path.Direction.CW) }
        canvas.clipPath(clip)
        canvas.drawBitmap(src, srcRect, dst, Paint(Paint.FILTER_BITMAP_FLAG))
        return out
    }

    /**
     * Blurred artwork wash with a left-to-right dark gradient (text sits on the left) and a
     * hairline border, cut to rounded corners.
     */
    fun backdrop(art: Bitmap?, accent: Int, width: Int, height: Int, radiusPx: Float): Bitmap {
        val out = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val bounds = RectF(0f, 0f, width.toFloat(), height.toFloat())
        canvas.clipPath(Path().apply { addRoundRect(bounds, radiusPx, radiusPx, Path.Direction.CW) })

        val base = darken(accent, 0.42f)
        if (art != null) {
            val sw = (width / 8).coerceAtLeast(16)
            val sh = (height / 8).coerceAtLeast(8)
            val small = Bitmap.createBitmap(sw, sh, Bitmap.Config.ARGB_8888)
            // Cover-crop the artwork into the small canvas (a horizontal band of its middle).
            val targetAspect = sw.toFloat() / sh
            val srcW = art.width
            val srcH = (srcW / targetAspect).toInt().coerceAtMost(art.height)
            val top = (art.height - srcH) / 2
            Canvas(small).drawBitmap(
                art,
                Rect(0, top, srcW, top + srcH),
                RectF(0f, 0f, sw.toFloat(), sh.toFloat()),
                Paint(Paint.FILTER_BITMAP_FLAG),
            )
            boxBlur(small, radius = 3, passes = 2)
            canvas.drawBitmap(small, null, bounds, Paint(Paint.FILTER_BITMAP_FLAG))
        } else {
            canvas.drawColor(base)
        }

        canvas.drawColor(ColorUtils.setAlphaComponent(base, 110))
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.shader = LinearGradient(
            0f, 0f, width.toFloat(), 0f,
            intArrayOf(
                ColorUtils.setAlphaComponent(darken(accent, 0.22f), 0xF2),
                ColorUtils.setAlphaComponent(darken(accent, 0.28f), 0xB4),
                ColorUtils.setAlphaComponent(darken(accent, 0.35f), 0x38),
            ),
            floatArrayOf(0f, 0.55f, 1f),
            Shader.TileMode.CLAMP,
        )
        canvas.drawRect(bounds, paint)

        val border = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2f
            color = ColorUtils.setAlphaComponent(Color.WHITE, 40)
        }
        canvas.drawRoundRect(RectF(1f, 1f, width - 1f, height - 1f), radiusPx, radiusPx, border)
        return out
    }

    /** Artwork cover-cropped to [width] x [height] and heavily blurred, with no overlay. */
    fun blurredFill(art: Bitmap, width: Int, height: Int): Bitmap {
        val sw = (width / 10).coerceAtLeast(24)
        val sh = (height / 10).coerceAtLeast(24)
        val small = Bitmap.createBitmap(sw, sh, Bitmap.Config.ARGB_8888)
        val targetAspect = sw.toFloat() / sh
        val srcAspect = art.width.toFloat() / art.height
        val src = if (srcAspect > targetAspect) {
            val w = (art.height * targetAspect).toInt()
            Rect((art.width - w) / 2, 0, (art.width + w) / 2, art.height)
        } else {
            val h = (art.width / targetAspect).toInt()
            Rect(0, (art.height - h) / 2, art.width, (art.height + h) / 2)
        }
        Canvas(small).drawBitmap(art, src, RectF(0f, 0f, sw.toFloat(), sh.toFloat()), Paint(Paint.FILTER_BITMAP_FLAG))
        boxBlur(small, radius = 4, passes = 3)
        val out = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        Canvas(out).drawBitmap(small, null, RectF(0f, 0f, width.toFloat(), height.toFloat()), Paint(Paint.FILTER_BITMAP_FLAG))
        small.recycle()
        return out
    }

    private fun boxBlur(bitmap: Bitmap, radius: Int, passes: Int) {
        val w = bitmap.width
        val h = bitmap.height
        var a = IntArray(w * h)
        var b = IntArray(w * h)
        bitmap.getPixels(a, 0, w, 0, 0, w, h)
        repeat(passes) {
            blurPass(a, b, w, h, radius, horizontal = true)
            blurPass(b, a, w, h, radius, horizontal = false)
        }
        bitmap.setPixels(a, 0, w, 0, 0, w, h)
    }

    private fun blurPass(src: IntArray, dst: IntArray, w: Int, h: Int, radius: Int, horizontal: Boolean) {
        val lines = if (horizontal) h else w
        val length = if (horizontal) w else h
        for (line in 0 until lines) {
            for (i in 0 until length) {
                var sa = 0
                var sr = 0
                var sg = 0
                var sb = 0
                var n = 0
                for (k in -radius..radius) {
                    val j = (i + k).coerceIn(0, length - 1)
                    val c = src[if (horizontal) line * w + j else j * w + line]
                    sa += c ushr 24
                    sr += (c shr 16) and 0xFF
                    sg += (c shr 8) and 0xFF
                    sb += c and 0xFF
                    n++
                }
                dst[if (horizontal) line * w + i else i * w + line] =
                    ((sa / n) shl 24) or ((sr / n) shl 16) or ((sg / n) shl 8) or (sb / n)
            }
        }
    }
}
