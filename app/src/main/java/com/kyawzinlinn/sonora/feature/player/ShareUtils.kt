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
        val url = "https://music.youtube.com/watch?v=$trackId"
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
                .data(artworkUrl)
                .size(256)
                .allowHardware(false)
                .build()
            val result = context.imageLoader.execute(request)
            (result as? SuccessResult)?.image?.toBitmap()
        }.getOrNull()
    }

    private fun renderLyricCardPng(
        context: Context,
        lyricLines: List<String>,
        title: String,
        artist: String,
        artworkBitmap: Bitmap?,
        accentColorInt: Int,
        theme: LyricCardTheme,
    ): File {
        val width = 1080
        val height = 1350
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val (gradTop, gradBottom, primaryTextColor, secondaryTextColor, cardSurfaceColor) = when (theme) {
            LyricCardTheme.ACCENT -> listOf(
                ColorUtils.blendARGB(accentColorInt, Color.BLACK, 0.35f),
                ColorUtils.blendARGB(accentColorInt, Color.BLACK, 0.86f),
                Color.WHITE,
                ColorUtils.setAlphaComponent(Color.WHITE, 195),
                ColorUtils.setAlphaComponent(Color.WHITE, 26),
            )
            LyricCardTheme.DARK -> listOf(
                0xFF16161E.toInt(),
                0xFF09090D.toInt(),
                Color.WHITE,
                ColorUtils.setAlphaComponent(Color.WHITE, 175),
                ColorUtils.setAlphaComponent(accentColorInt, 38),
            )
            LyricCardTheme.LIGHT -> listOf(
                ColorUtils.blendARGB(accentColorInt, Color.WHITE, 0.86f),
                0xFFF5F6FA.toInt(),
                0xFF101118.toInt(),
                0xFF555A6E.toInt(),
                ColorUtils.setAlphaComponent(Color.WHITE, 210),
            )
        }

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f,
                0f,
                width.toFloat(),
                height.toFloat(),
                intArrayOf(gradTop, gradBottom),
                null,
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        // Inner glass container
        val cardMargin = 64f
        val cardRect = RectF(cardMargin, cardMargin, width - cardMargin, height - cardMargin)
        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = cardSurfaceColor
        }
        canvas.drawRoundRect(cardRect, 48f, 48f, cardPaint)

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2f
            color = ColorUtils.setAlphaComponent(primaryTextColor, 36)
        }
        canvas.drawRoundRect(cardRect, 48f, 48f, borderPaint)

        // Top Header: Album Art + Track Title & Artist
        val innerPad = 112f
        val artSize = 136f
        val artTop = 120f
        val artRect = RectF(innerPad, artTop, innerPad + artSize, artTop + artSize)
        if (artworkBitmap != null) {
            val scaledShader = BitmapShader(artworkBitmap, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
            val matrix = Matrix().apply {
                val scale = maxOf(artSize / artworkBitmap.width, artSize / artworkBitmap.height)
                setScale(scale, scale)
                postTranslate(artRect.left, artRect.top)
            }
            scaledShader.setLocalMatrix(matrix)
            val artPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = scaledShader }
            canvas.drawRoundRect(artRect, 24f, 24f, artPaint)
        } else {
            val placeholderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = ColorUtils.setAlphaComponent(accentColorInt, 140)
            }
            canvas.drawRoundRect(artRect, 24f, 24f, placeholderPaint)
        }

        val textLeft = artRect.right + 28f
        val maxMetaWidth = (width - innerPad - textLeft).toInt().coerceAtLeast(200)
        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primaryTextColor
            textSize = 36f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val ellipsizedTitle = TextUtils.ellipsize(title, titlePaint, maxMetaWidth.toFloat(), TextUtils.TruncateAt.END)
        canvas.drawText(ellipsizedTitle.toString(), textLeft, artTop + 56f, titlePaint)

        val artistPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = secondaryTextColor
            textSize = 28f
        }
        val ellipsizedArtist = TextUtils.ellipsize(artist, artistPaint, maxMetaWidth.toFloat(), TextUtils.TruncateAt.END)
        canvas.drawText(ellipsizedArtist.toString(), textLeft, artTop + 102f, artistPaint)

        // Center Lyric Quote
        val lyricBody = lyricLines.joinToString("\n").ifBlank { title }
        val fontSize = when {
            lyricBody.length > 160 -> 44f
            lyricBody.length > 90 -> 52f
            else -> 60f
        }
        val quotePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primaryTextColor
            textSize = fontSize
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val contentWidth = (width - innerPad * 2).toInt()
        val quoteLayout = StaticLayout.Builder
            .obtain(lyricBody, 0, lyricBody.length, quotePaint, contentWidth)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(16f, 1.12f)
            .build()

        val quoteTop = ((height - quoteLayout.height) / 2f + 24f)
            .coerceIn(artRect.bottom + 64f, height - 220f - quoteLayout.height)
        canvas.save()
        canvas.translate(innerPad, quoteTop)
        quoteLayout.draw(canvas)
        canvas.restore()

        // Footer: Waveform Accent + SONORA Brand
        val footerY = height - 122f
        val barHeights = listOf(18f, 34f, 24f, 40f, 20f)
        val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (theme == LyricCardTheme.LIGHT) accentColorInt else primaryTextColor
        }
        barHeights.forEachIndexed { idx, h ->
            val bx = innerPad + idx * 12f
            val by = footerY - h / 2f - 8f
            canvas.drawRoundRect(RectF(bx, by, bx + 6f, by + h), 3f, 3f, barPaint)
        }

        val brandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = secondaryTextColor
            textSize = 28f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            letterSpacing = 0.14f
        }
        canvas.drawText("SONORA", innerPad + 76f, footerY, brandPaint)

        val dir = File(context.cacheDir, "shared").apply { mkdirs() }
        val file = File(dir, "lyric_card.png")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 96, out)
        }
        bitmap.recycle()
        return file
    }
}
