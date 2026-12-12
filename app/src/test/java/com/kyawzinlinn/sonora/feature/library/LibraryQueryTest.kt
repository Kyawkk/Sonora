package com.kyawzinlinn.sonora.feature.library

import com.kyawzinlinn.sonora.domain.model.SongItem
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LibraryQueryTest {
    private val song = SongItem(id = "1", title = "Dynamite", artist = "BTS")

    @Test
    fun blankQueryMatchesEverything() {
        assertTrue(song.matchesQuery(""))
        assertTrue(song.matchesQuery("   "))
    }

    @Test
    fun matchesTitleAndArtistIgnoringCase() {
        assertTrue(song.matchesQuery("dyna"))
        assertTrue(song.matchesQuery("bts"))
        assertTrue(song.matchesQuery("  BTS "))
    }

    @Test
    fun nonMatchingQueryIsRejected() {
        assertFalse(song.matchesQuery("blackpink"))
    }
}
