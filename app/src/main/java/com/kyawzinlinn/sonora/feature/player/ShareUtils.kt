package com.kyawzinlinn.sonora.feature.player

import androidx.annotation.StringRes
import com.kyawzinlinn.sonora.R
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextUtils
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.kyawzinlinn.sonora.common.ArtworkBitmaps
import androidx.core.graphics.ColorUtils
import coil3.imageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

enum class LyricCardTheme(@StringRes val labelRes: Int) {
    ACCENT(R.string.lyric_card_vibrant),
    DARK(R.string.lyric_card_obsidian),
    LIGHT(R.string.lyric_card_minimal),
}

object ShareUtils {
    fun shareTrack(
        context: Context,
        trackId: String,
        title: String,
        artist: String,
    ) {
        val url = com.kyawzinlinn.sonora.navigation.ShareLink.urlFor(trackId)
            ?: "https://music.youtube.com/watch?v=$trackId"
        val shareText = "$title — $artist\n$url"
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "$title — $artist")
            putExtra(Intent.EXTRA_TEXT, shareText)
        }
        context.startActivity(Intent.createChooser(intent, title))
    }

    suspend fun shareLyricCard(
        context: Context,
        lyricLines: List<String>,
        title: String,
        artist: String,
        artworkUrl: String?,
        accentColorInt: Int,
        theme: LyricCardTheme = LyricCardTheme.ACCENT,
    ) {
        val artworkBitmap = withContext(Dispatchers.IO) {
            loadArtworkBitmap(context, artworkUrl)
        }

        val shareFile = withContext(Dispatchers.Default) {
            renderLyricCardPng(
                context = context,
                lyricLines = lyricLines,
                title = title,
                artist = artist,
                artworkBitmap = artworkBitmap,
                accentColorInt = accentColorInt,
                theme = theme,
            )
        }

        withContext(Dispatchers.Main) {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", shareFile)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_TEXT, "$title — $artist")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, title))
        }
    }

    private suspend fun loadArtworkBitmap(context: Context, artworkUrl: String?): Bitmap? {
        if (artworkUrl.isNullOrBlank()) return null
        return runCatching {
            val request = ImageRequest.Builder(context)
                .data(highResArtworkUrl(artworkUrl))
                .size(1080)
                .allowHardware(false)
                .build()
            val result = context.imageLoader.execute(request)
            (result as? SuccessResult)?.image?.toBitmap()
        }.getOrNull()
    }

    /** Card layout is drawn in a 1080 x 1350 space and rendered at 4/3 scale (1440 x 1800). */
    private const val DESIGN_W = 1080f
    private const val DESIGN_H = 1350f
    private const val RENDER_SCALE = 4f / 3f

    private fun renderLyricCardPng(
        context: Context,
        lyricLines: List<String>,
        title: String,
        artist: String,
        artworkBitmap: Bitmap?,
        accentColorInt: Int,
        theme: LyricCardTheme,
    ): File {
        val outW = (DESIGN_W * RENDER_SCALE).toInt()
        val outH = (DESIGN_H * RENDER_SCALE).toInt()
        val bitmap = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.scale(RENDER_SCALE, RENDER_SCALE)
        val width = DESIGN_W.toInt()
        val height = DESIGN_H.toInt()

        val boldFace = runCatching {
            Typeface.createFromAsset(
                context.assets,
                "composeResources/com.kyawzinlinn.sonora.core.designsystem.resources/font/plus_jakarta_sans_bold.ttf",
            )
        }.getOrNull() ?: Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        val mediumFace = runCatching {
            Typeface.createFromAsset(
                context.assets,
                "composeResources/com.kyawzinlinn.sonora.core.designsystem.resources/font/plus_jakarta_sans_medium.ttf",
            )
        }.getOrNull() ?: Typeface.DEFAULT

        val dark = theme != LyricCardTheme.LIGHT
        val primary = if (dark) Color.WHITE else 0xFF101118.toInt()
        val secondary = if (dark) ColorUtils.setAlphaComponent(Color.WHITE, 190) else 0xFF4A4F63.toInt()

        // ---- Background: blurred artwork (or an accent gradient) with a theme wash.
        val fill = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        val blurred = artworkBitmap?.let { ArtworkBitmaps.blurredFill(it, width, height) }
        if (blurred != null) {
            canvas.drawBitmap(blurred, 0f, 0f, fill)
            blurred.recycle()
        } else {
            fill.shader = LinearGradient(
                0f, 0f, DESIGN_W, DESIGN_H,
                intArrayOf(ColorUtils.blendARGB(accentColorInt, Color.BLACK, 0.4f), ColorUtils.blendARGB(accentColorInt, Color.BLACK, 0.85f)),
                null, Shader.TileMode.CLAMP,
            )
            canvas.drawRect(0f, 0f, DESIGN_W, DESIGN_H, fill)
            fill.shader = null
        }
        val wash = when (theme) {
            LyricCardTheme.ACCENT -> ColorUtils.setAlphaComponent(ColorUtils.blendARGB(accentColorInt, Color.BLACK, 0.55f), 150)
            LyricCardTheme.DARK -> ColorUtils.setAlphaComponent(0xFF07070B.toInt(), 214)
            LyricCardTheme.LIGHT -> ColorUtils.setAlphaComponent(Color.WHITE, 222)
        }
        canvas.drawColor(wash)
        // Depth: darker toward the bottom (lighter for the minimal theme).
        val vignette = Paint().apply {
            shader = LinearGradient(
                0f, 0f, 0f, DESIGN_H,
                intArrayOf(
                    Color.TRANSPARENT,
                    ColorUtils.setAlphaComponent(if (dark) Color.BLACK else Color.WHITE, if (dark) 130 else 90),
                ),
                null, Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRect(0f, 0f, DESIGN_W, DESIGN_H, vignette)

        // ---- Glass panel
        val margin = 56f
        val panel = RectF(margin, margin, DESIGN_W - margin, DESIGN_H - margin)
        val panelRadius = 56f
        canvas.drawRoundRect(
            panel, panelRadius, panelRadius,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (dark) ColorUtils.setAlphaComponent(Color.WHITE, 22) else ColorUtils.setAlphaComponent(Color.WHITE, 150)
            },
        )
        canvas.drawRoundRect(
            panel, panelRadius, panelRadius,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 2f
                color = ColorUtils.setAlphaComponent(primary, 46)
            },
        )

        // ---- Header: cover with soft shadow, title, artist
        val pad = 104f
        val artSize = 168f
        val artTop = 104f
        val artRect = RectF(pad, artTop, pad + artSize, artTop + artSize)
        val artRadius = 32f
        canvas.drawRoundRect(
            artRect, artRadius, artRadius,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.BLACK
                setShadowLayer(36f, 0f, 14f, ColorUtils.setAlphaComponent(Color.BLACK, 110))
            },
        )
        if (artworkBitmap != null) {
            val shader = BitmapShader(artworkBitmap, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
            val side = minOf(artworkBitmap.width, artworkBitmap.height)
            val scale = artSize / side
            shader.setLocalMatrix(
                Matrix().apply {
                    setScale(scale, scale)
                    postTranslate(
                        artRect.left - (artworkBitmap.width - side) / 2f * scale,
                        artRect.top - (artworkBitmap.height - side) / 2f * scale,
                    )
                },
            )
            canvas.drawRoundRect(
                artRect, artRadius, artRadius,
                Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply { this.shader = shader },
            )
        } else {
            canvas.drawRoundRect(
                artRect, artRadius, artRadius,
                Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ColorUtils.setAlphaComponent(accentColorInt, 160) },
            )
        }

        val textLeft = artRect.right + 32f
        val metaWidth = (DESIGN_W - pad - textLeft).coerceAtLeast(200f)
        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primary
            textSize = 42f
            typeface = boldFace
        }
        canvas.drawText(
            TextUtils.ellipsize(title, titlePaint, metaWidth, TextUtils.TruncateAt.END).toString(),
            textLeft, artTop + 78f, titlePaint,
        )
        val artistPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = secondary
            textSize = 31f
            typeface = mediumFace
        }
        canvas.drawText(
            TextUtils.ellipsize(artist, artistPaint, metaWidth, TextUtils.TruncateAt.END).toString(),
            textLeft, artTop + 126f, artistPaint,
        )

        // ---- Quote mark + lyrics, auto-sized to fit
        val quoteAccent = if (theme == LyricCardTheme.LIGHT) accentColorInt else ColorUtils.blendARGB(accentColorInt, Color.WHITE, 0.35f)
        val markPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ColorUtils.setAlphaComponent(quoteAccent, 200)
            textSize = 190f
            typeface = boldFace
        }
        val markTop = artRect.bottom + 70f
        canvas.drawText("\u201C", pad - 6f, markTop + 120f, markPaint)

        val body = lyricLines.joinToString("\n").ifBlank { title }
        val contentWidth = (DESIGN_W - pad * 2).toInt()
        val bodyTop = markTop + 150f
        val footerTop = DESIGN_H - 196f
        val maxBodyHeight = (footerTop - 40f - bodyTop).toInt()
        val quotePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primary
            typeface = boldFace
        }
        var size = 76f
        lateinit var layout: StaticLayout
        while (true) {
            quotePaint.textSize = size
            layout = StaticLayout.Builder
                .obtain(body, 0, body.length, quotePaint, contentWidth)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setLineSpacing(size * 0.16f, 1.0f)
                .setBreakStrategy(
                    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                        android.graphics.text.LineBreaker.BREAK_STRATEGY_BALANCED
                    } else {
                        Layout.BREAK_STRATEGY_BALANCED
                    },
                )
                .build()
            if (layout.height <= maxBodyHeight || size <= 34f) break
            size -= 2f
        }
        canvas.save()
        canvas.translate(pad, bodyTop + ((maxBodyHeight - layout.height) / 2f).coerceAtLeast(0f) * 0.35f)
        layout.draw(canvas)
        canvas.restore()

        // ---- Footer: divider, waveform, brand
        canvas.drawLine(
            pad, footerTop, DESIGN_W - pad, footerTop,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                strokeWidth = 2f
                color = ColorUtils.setAlphaComponent(primary, 40)
            },
        )
        val footerMid = footerTop + 68f
        val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (theme == LyricCardTheme.LIGHT) accentColorInt else primary
        }
        listOf(20f, 38f, 26f, 46f, 22f).forEachIndexed { idx, h ->
            val bx = pad + idx * 14f
            canvas.drawRoundRect(RectF(bx, footerMid - h / 2f, bx + 7f, footerMid + h / 2f), 3.5f, 3.5f, barPaint)
        }
        val brandPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = secondary
            textSize = 30f
            typeface = boldFace
            letterSpacing = 0.18f
        }
        canvas.drawText("SONORA", pad + 94f, footerMid + 11f, brandPaint)

        val dir = File(context.cacheDir, "shared").apply { mkdirs() }
        val file = File(dir, "lyric_card.png")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        bitmap.recycle()
        return file
    }
}
