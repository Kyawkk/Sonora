package com.kyawzinlinn.sonora.feature.player

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toAwtImage
import java.awt.FileDialog
import java.awt.Frame
import java.io.File
import javax.imageio.ImageIO

@Composable
actual fun rememberStoryCardShareAction(
    onResult: (String) -> Unit,
): (fileName: String, image: ImageBitmap) -> Unit = remember(onResult) {
    { fileName, image ->
        runCatching {
            val safeName = fileName.ifBlank { "sonora-story.png" }
            val dialog = FileDialog(null as Frame?, "Save Story Card", FileDialog.SAVE).apply {
                file = safeName
                isVisible = true
            }
            val dir = dialog.directory
            val chosen = dialog.file
            if (dir != null && chosen != null) {
                val target = File(dir, if (chosen.endsWith(".png", ignoreCase = true)) chosen else "$chosen.png")
                ImageIO.write(image.toAwtImage(), "png", target)
                onResult("Saved ${target.name}")
            }
        }.onFailure {
            onResult("Could not save story card.")
        }
    }
}
