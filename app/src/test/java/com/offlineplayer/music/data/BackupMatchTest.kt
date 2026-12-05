package com.offlineplayer.music.data

import org.junit.Assert.assertEquals
import org.junit.Test

class BackupMatchTest {
    @Test fun matchesBySizeThenByName() {
        val old = listOf(
            TrackFingerprint(1, "Song A", "X", 200_000, 5_000_000),
            TrackFingerprint(2, "Song B", "Y", 180_000, 4_000_000),
            TrackFingerprint(3, "Gone", "Z", 100_000, 1_000)
        )
        val current = listOf(
            TrackFingerprint(101, "song a", "x", 200_400, 5_000_000), // тот же файл
            TrackFingerprint(102, "Song B", "Y", 181_000, 3_000_000)  // пережатый файл
        )
        assertEquals(mapOf(1L to 101L, 2L to 102L), matchTracks(old, current))
    }

    @Test fun oneCurrentTrackIsUsedOnce() {
        val old = listOf(TrackFingerprint(1, "A", "X", 100_000, 10), TrackFingerprint(2, "A", "X", 100_000, 11))
        val current = listOf(TrackFingerprint(9, "A", "X", 100_000, 10))
        assertEquals(mapOf(1L to 9L), matchTracks(old, current))
    }
}
