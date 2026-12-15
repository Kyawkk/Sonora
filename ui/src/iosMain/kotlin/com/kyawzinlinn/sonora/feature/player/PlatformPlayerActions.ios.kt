package com.kyawzinlinn.sonora.feature.player

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.kyawzinlinn.sonora.link.ShareLink
import platform.UIKit.UIActivityViewController
import platform.UIKit.UIApplication

/** iOS: the system share sheet. */
@Composable
actual fun rememberPlayerPlatformActions(): PlayerPlatformActions = remember {
    PlayerPlatformActions(
        shareTrack = { id, title, artist ->
            val text = "$title - $artist\n${ShareLink.urlFor(id) ?: "https://music.youtube.com/watch?v=$id"}"
            val controller = UIActivityViewController(activityItems = listOf(text), applicationActivities = null)
            UIApplication.sharedApplication.keyWindow?.rootViewController
                ?.presentViewController(controller, animated = true, completion = null)
        },
    )
}
