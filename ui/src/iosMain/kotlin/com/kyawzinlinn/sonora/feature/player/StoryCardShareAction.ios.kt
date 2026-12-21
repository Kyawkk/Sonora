package com.kyawzinlinn.sonora.feature.player

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asSkiaBitmap
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import platform.Foundation.NSData
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSURL
import platform.Foundation.create
import platform.Foundation.writeToFile
import platform.UIKit.UIActivityViewController
import platform.UIKit.UIApplication
import platform.UIKit.UIViewController

@OptIn(ExperimentalForeignApi::class, kotlinx.cinterop.BetaInteropApi::class)
@Composable
actual fun rememberStoryCardShareAction(
    onResult: (String) -> Unit,
): (fileName: String, image: ImageBitmap) -> Unit = remember(onResult) {
    { fileName, image ->
        runCatching {
            val safeName = fileName.ifBlank { "sonora-story.png" }
            val pngBytes = Image.makeFromBitmap(image.asSkiaBitmap())
                .encodeToData(EncodedImageFormat.PNG)
                ?.bytes
                ?: error("PNG encode failed")
            val path = NSTemporaryDirectory() + safeName
            val nsData = pngBytes.usePinned { pinned ->
                NSData.create(bytes = pinned.addressOf(0), length = pngBytes.size.toULong())
            }
            nsData.writeToFile(path, atomically = true)
            val url = NSURL.fileURLWithPath(path)
            val controller = UIActivityViewController(activityItems = listOf(url), applicationActivities = null)
            val root = currentStoryRootViewController()
            if (root != null) {
                root.presentViewController(controller, animated = true, completion = null)
            } else {
                onResult("Could not present share sheet.")
            }
        }.onFailure {
            onResult("Could not share story card.")
        }
    }
}

private fun currentStoryRootViewController(): UIViewController? {
    val keyWindow = UIApplication.sharedApplication.keyWindow
        ?: UIApplication.sharedApplication.windows.firstOrNull() as? platform.UIKit.UIWindow
    var top = keyWindow?.rootViewController
    while (top?.presentedViewController != null) {
        top = top.presentedViewController
    }
    return top
}
