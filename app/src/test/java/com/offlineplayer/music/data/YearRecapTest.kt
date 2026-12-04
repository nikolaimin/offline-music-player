package com.offlineplayer.music.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class YearRecapTest {
    private val tracks = mapOf(
        1L to RecapTrack(1, "Song A", "Artist X", "Album 1", 180_000),
        2L to RecapTrack(2, "Song B", "Artist X", "Album 1", 120_000),
        3L to RecapTrack(3, "Song C", "Artist Y", "Album 2", 240_000)
    )

    @Test fun recap() {
        val hours = MutableList(24) { 0 }.also { it[21] = 5; it[9] = 2 }
        val stats = YearStats(2026, mapOf(1L to 3, 2L to 2, 3L to 4, 99L to 1), hours, setOf(10, 11, 12))
        val r = buildYearRecap(stats) { tracks[it] }
        assertEquals(10, r.totalPlays)
        assertEquals((180_000L * 3 + 120_000L * 2 + 240_000L * 4) / 60_000, r.minutes)
        assertEquals("Song C", r.topTracks.first().title)
        assertEquals("Artist X", r.topArtists.first().title)
        assertEquals(5, r.topArtists.first().plays)
        assertEquals("Album 1", r.topAlbum?.title)
        assertEquals(DayPart.Evening, r.favoriteTime)
        assertEquals(3, r.activeDays)
    }

    @Test fun empty() {
        assertTrue(buildYearRecap(YearStats(2026)) { null }.isEmpty)
    }
}
