@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class, kotlinx.cinterop.BetaInteropApi::class)

package com.kyawzinlinn.sonora.feature.importspotify

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import platform.Foundation.NSString
import platform.Foundation.NSURL
import platform.Foundation.NSUTF8StringEncoding
import platform.Foundation.stringWithContentsOfURL
import platform.UIKit.UIApplication
import platform.UIKit.UIDocumentPickerDelegateProtocol
import platform.UIKit.UIDocumentPickerViewController
import platform.UIKit.UIViewController
import platform.UniformTypeIdentifiers.UTTypeData
import platform.UniformTypeIdentifiers.UTTypeJSON
import platform.UniformTypeIdentifiers.UTTypePlainText
import platform.darwin.NSObject

@Composable
actual fun rememberPlaylistFilePicker(
    onFileLoaded: (fileName: String, content: String) -> Unit,
): () -> Unit {
    val currentOnLoaded by rememberUpdatedState(onFileLoaded)
    val delegate = remember {
        object : NSObject(), UIDocumentPickerDelegateProtocol {
            override fun documentPicker(
                controller: UIDocumentPickerViewController,
                didPickDocumentsAtURLs: List<*>,
            ) {
                val url = didPickDocumentsAtURLs.firstOrNull() as? NSURL ?: return
                val accessed = url.startAccessingSecurityScopedResource()
                try {
                    val text = NSString.stringWithContentsOfURL(
                        url = url,
                        encoding = NSUTF8StringEncoding,
                        error = null,
                    )
                    if (!text.isNullOrBlank()) {
                        val name = url.lastPathComponent?.takeIf { it.isNotBlank() } ?: "playlist.sonora"
                        currentOnLoaded(name, text)
                    }
                } finally {
                    if (accessed) {
                        url.stopAccessingSecurityScopedResource()
                    }
                }
            }
        }
    }

    return remember(delegate) {
        {
            val picker = UIDocumentPickerViewController(
                forOpeningContentTypes = listOf(UTTypeJSON, UTTypePlainText, UTTypeData),
                asCopy = true,
            )
            picker.delegate = delegate
            picker.allowsMultipleSelection = false
            topMostViewController()?.presentViewController(picker, animated = true, completion = null)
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
