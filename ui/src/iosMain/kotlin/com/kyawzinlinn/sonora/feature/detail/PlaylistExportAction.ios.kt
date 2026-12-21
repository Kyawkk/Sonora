@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package com.kyawzinlinn.sonora.feature.detail

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import platform.Foundation.NSString
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSURL
import platform.Foundation.NSUTF8StringEncoding
import platform.Foundation.create
import platform.Foundation.writeToFile
import platform.UIKit.UIActivityViewController
import platform.UIKit.UIApplication
import platform.UIKit.UIViewController

@Composable
actual fun rememberPlaylistExportAction(
    onResult: (String) -> Unit,
): (fileName: String, content: String) -> Unit {
    return remember(onResult) {
        { fileName, content ->
            val safeName = fileName.replace(Regex("""[^A-Za-z0-9._-]"""), "_")
                .trim('_').ifEmpty { "sonora_playlist" }
            val path = "${NSTemporaryDirectory()}$safeName.sonora"
            val nsText = NSString.create(string = content)
            val wrote = nsText.writeToFile(path, atomically = true, encoding = NSUTF8StringEncoding, error = null)
            if (wrote) {
                val url = NSURL.fileURLWithPath(path)
                val activity = UIActivityViewController(activityItems = listOf(url), applicationActivities = null)
                val presenter = topMostViewController()
                if (presenter != null) {
                    presenter.presentViewController(activity, animated = true, completion = null)
                } else {
                    onResult("Saved $safeName.sonora")
                }
            } else {
                onResult("Failed to export playlist file.")
            }
        }
    }
}

private fun topMostViewController(): UIViewController? {
    var root = UIApplication.sharedApplication.keyWindow?.rootViewController ?: return null
    while (root.presentedViewController != null) {
        root = root.presentedViewController ?: break
    }
    return root
}
