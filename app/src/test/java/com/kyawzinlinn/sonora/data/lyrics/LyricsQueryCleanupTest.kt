package com.kyawzinlinn.sonora.data.lyrics

import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import org.junit.Assert.assertEquals
import org.junit.Test

/** The title/artist clean-up used to turn YouTube names into LRCLIB search terms. */
class LyricsQueryCleanupTest {

    private val repository = LrclibLyricsRepository(OkHttpClient(), Json { ignoreUnknownKeys = true })

    @Test
    fun `cleanArtist strips topic and vevo suffixes and featured artists`() {
        assertEquals("Adele", repository.cleanArtist("Adele - Topic"))
        assertEquals("Adele", repository.cleanArtist("AdeleVEVO"))
        assertEquals("Daft Punk", repository.cleanArtist("Daft Punk, Pharrell Williams"))
        assertEquals("Drake", repository.cleanArtist("Drake feat. Rihanna"))
        assertEquals("AC/DC", repository.cleanArtist("AC/DC"))
    }

    @Test
    fun `cleanTitle removes YouTube labels and the artist prefix`() {
        assertEquals("Hello", repository.cleanTitle("Adele - Hello (Official Music Video)", "Adele"))
        assertEquals("Thunderstruck", repository.cleanTitle("AC/DC - Thunderstruck (Official Video)", "AC/DC"))
        assertEquals("Lose Yourself", repository.cleanTitle("Lose Yourself [Lyrics]", "Eminem"))
        assertEquals("Work", repository.cleanTitle("Work ft. Drake", "Rihanna"))
        assertEquals("Blinding Lights", repository.cleanTitle("Blinding Lights | Live at the Grammys", "The Weeknd"))
    }

    @Test
    fun `cleanTitle keeps real titles that look like labels`() {
        assertEquals("Video Games", repository.cleanTitle("Video Games", "Lana Del Rey"))
        assertEquals("Music", repository.cleanTitle("Music", "Madonna"))
        // A dash that is part of the song name, not an artist prefix, stays.
        assertEquals("Ob-La-Di, Ob-La-Da", repository.cleanTitle("Ob-La-Di, Ob-La-Da", "The Beatles"))
    }
}
