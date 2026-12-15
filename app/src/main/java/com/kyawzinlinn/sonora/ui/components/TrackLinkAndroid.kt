package com.kyawzinlinn.sonora.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import com.kyawzinlinn.sonora.R
import com.kyawzinlinn.sonora.domain.model.SongItem

internal fun copyTrackLink(context: Context, song: SongItem) {
    val url = com.kyawzinlinn.sonora.navigation.ShareLink.urlFor(song.id)
        ?: "https://music.youtube.com/watch?v=${song.id}"
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    clipboard.setPrimaryClip(ClipData.newPlainText(song.title, url))
    Toast.makeText(context.applicationContext, R.string.track_action_link_copied, Toast.LENGTH_SHORT).show()
}
