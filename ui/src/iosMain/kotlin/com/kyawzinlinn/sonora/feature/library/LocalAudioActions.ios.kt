package com.kyawzinlinn.sonora.feature.library

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import com.kyawzinlinn.sonora.data.preferences.iosDocumentsDirectory
import okio.FileSystem
import okio.Path.Companion.toPath
import platform.Foundation.NSURL
import platform.UIKit.UIApplication
import platform.UIKit.UIDocumentPickerDelegateProtocol
import platform.UIKit.UIDocumentPickerViewController
import platform.UIKit.UIViewController
import platform.UniformTypeIdentifiers.UTTypeAudio
import platform.darwin.NSObject

/**
 * iOS: the Files picker copies the chosen songs into the app's Documents/local folder (so they keep
 * working after the picker closes). "Scan" looks through the app's Documents folder, which is where
 * files put there from the Files app end up; iOS has no public music-library folder to scan.
 */
@Composable
actual fun rememberLocalAudioActions(
    onFilesPicked: (List<String>) -> Unit,
    onScanAllowed: () -> Unit,
): LocalAudioActions {
    val picked by rememberUpdatedState(onFilesPicked)
    val scan by rememberUpdatedState(onScanAllowed)
    // The picker only keeps a weak reference to its delegate, so hold it here.
    val delegate = remember {
        object : NSObject(), UIDocumentPickerDelegateProtocol {
            override fun documentPicker(controller: UIDocumentPickerViewController, didPickDocumentsAtURLs: List<*>) {
                val copied = didPickDocumentsAtURLs.filterIsInstance<NSURL>().mapNotNull { copyIntoLibrary(it) }
                if (copied.isNotEmpty()) picked(copied)
            }
        }
    }
    return remember(delegate) {
        LocalAudioActions(
            pickFiles = {
                val picker = UIDocumentPickerViewController(forOpeningContentTypes = listOf(UTTypeAudio), asCopy = true)
                picker.allowsMultipleSelection = true
                picker.delegate = delegate
                topViewController()?.presentViewController(picker, animated = true, completion = null)
            },
            scanDevice = { scan() },
        )
    }
}

private fun copyIntoLibrary(source: NSURL): String? = runCatching {
    val from = source.path?.toPath() ?: return null
    val folder = (iosDocumentsDirectory() + "/local").toPath()
    val fs = FileSystem.SYSTEM
    fs.createDirectories(folder)
    var target = folder / from.name
    var n = 1
    while (fs.exists(target)) {
        target = folder / "${from.name.substringBeforeLast('.')} ($n).${from.name.substringAfterLast('.', "m4a")}"
        n++
    }
    fs.copy(from, target)
    target.toString()
}.getOrNull()

private fun topViewController(): UIViewController? {
    var top = UIApplication.sharedApplication.keyWindow?.rootViewController
    while (top?.presentedViewController != null) top = top.presentedViewController
    return top
}
