package com.kyawzinlinn.sonora.feature.player

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.kyawzinlinn.sonora.core.designsystem.resources.Res
import com.kyawzinlinn.sonora.core.designsystem.resources.track_action_link_copied
import com.kyawzinlinn.sonora.link.ShareLink
import com.kyawzinlinn.sonora.ui.components.LocalToaster
import java.awt.Toolkit
import java.awt.datatransfer.StringSelection
import org.jetbrains.compose.resources.stringResource

/** Desktop has no share sheet: "Share" copies the song link to the clipboard. */
@Composable
actual fun rememberPlayerPlatformActions(): PlayerPlatformActions {
    val toast = LocalToaster.current
    val copied = stringResource(Res.string.track_action_link_copied)
    return remember(toast, copied) {
        PlayerPlatformActions(
            shareTrack = { id, _, _ ->
                runCatching {
                    Toolkit.getDefaultToolkit().systemClipboard
                        .setContents(StringSelection(ShareLink.urlFor(id) ?: "https://music.youtube.com/watch?v=$id"), null)
                }
                toast(copied)
            },
        )
    }
}
