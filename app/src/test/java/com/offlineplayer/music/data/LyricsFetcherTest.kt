package com.offlineplayer.music.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LyricsFetcherTest {
    @Test fun cleansNoise() {
        assertEquals("Love Story", LyricsFetcher.cleanTitle("01. Love Story (Official Video)"))
        assertEquals("Song", LyricsFetcher.cleanTitle("Song feat. Someone"))
        assertEquals("Название", LyricsFetcher.cleanTitle("Название [muz-tv.ru].mp3"))
    }

    @Test fun splitsArtistFromTitle() {
        val v = LyricsFetcher.variants("Queen - Bohemian Rhapsody", "")
        assertTrue(("Bohemian Rhapsody" to "Queen") in v)
    }
}
