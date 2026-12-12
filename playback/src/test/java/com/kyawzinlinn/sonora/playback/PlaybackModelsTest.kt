package com.kyawzinlinn.sonora.playback

import androidx.media3.common.Player
import com.kyawzinlinn.sonora.playback.mapper.toMedia3RepeatMode
import com.kyawzinlinn.sonora.playback.mapper.toRepeatModeConfig
import com.kyawzinlinn.sonora.playback.model.PlaybackSnapshot
import com.kyawzinlinn.sonora.playback.model.PlaybackTrack
import com.kyawzinlinn.sonora.playback.model.RepeatModeConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaybackModelsTest {

    private fun track(id: String) = PlaybackTrack(
        id = id,
        title = "Title $id",
        artist = "Artist",
        mediaUri = "https://example.com/$id.m4a",
    )

    @Test
    fun `hasNext and hasPrevious respect queue bounds and repeat mode`() {
        val empty = PlaybackSnapshot()
        assertFalse(empty.hasNext)
        assertFalse(empty.hasPrevious)

        val queue = listOf(track("1"), track("2"))
        val atStart = PlaybackSnapshot(
            currentTrack = queue[0],
            queue = queue,
            currentIndex = 0,
            repeatMode = RepeatModeConfig.OFF,
        )
        assertTrue(atStart.hasNext)
        assertFalse(atStart.hasPrevious)

        val atEndOff = atStart.copy(currentTrack = queue[1], currentIndex = 1)
        assertFalse(atEndOff.hasNext)
        assertTrue(atEndOff.hasPrevious)

        val atEndRepeatAll = atEndOff.copy(repeatMode = RepeatModeConfig.ALL)
        assertTrue(atEndRepeatAll.hasNext)
        assertTrue(atEndRepeatAll.hasPrevious)
    }

    @Test
    fun `repeat mode maps cleanly between domain and Media3`() {
        assertEquals(Player.REPEAT_MODE_OFF, RepeatModeConfig.OFF.toMedia3RepeatMode())
        assertEquals(Player.REPEAT_MODE_ONE, RepeatModeConfig.ONE.toMedia3RepeatMode())
        assertEquals(Player.REPEAT_MODE_ALL, RepeatModeConfig.ALL.toMedia3RepeatMode())

        assertEquals(RepeatModeConfig.OFF, Player.REPEAT_MODE_OFF.toRepeatModeConfig())
        assertEquals(RepeatModeConfig.ONE, Player.REPEAT_MODE_ONE.toRepeatModeConfig())
        assertEquals(RepeatModeConfig.ALL, Player.REPEAT_MODE_ALL.toRepeatModeConfig())
    }
}
