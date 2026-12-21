package com.kyawzinlinn.sonora.feature.player

import android.content.Intent
import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream

@Composable
actual fun rememberStoryCardShareAction(
    onResult: (String) -> Unit,
): (fileName: String, image: ImageBitmap) -> Unit {
    val context = LocalContext.current
    return remember(context, onResult) {
        { fileName, image ->
            runCatching {
                val safeName = fileName.ifBlank { "sonora-story.png" }
                val dir = File(context.cacheDir, "shared").apply { mkdirs() }
                val outFile = File(dir, safeName)
                FileOutputStream(outFile).use { fos ->
                    image.asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, fos)
                }
                val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "image/png"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(
                    Intent.createChooser(intent, "Share Story Card").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                )
            }.onFailure {
                onResult("Could not share story card.")
            }
        }
    }
}
