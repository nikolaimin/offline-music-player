package com.offlineplayer.music.ui

import com.offlineplayer.music.ui.profile.PlayedAgo
import com.offlineplayer.music.ui.profile.playedAgo
import org.junit.Assert.assertEquals
import org.junit.Test

class RelativeTimeTest {
    private val minute = 60_000L
    private val hour = 60 * minute
    private val now = 1_700_000_000_000L

    @Test
    fun relativeSteps() {
        assertEquals(PlayedAgo.JustNow, playedAgo(now - 30_000, now))
        assertEquals(PlayedAgo.Minutes(5), playedAgo(now - 5 * minute, now))
        assertEquals(PlayedAgo.Hours(3), playedAgo(now - 3 * hour, now))
        assertEquals(PlayedAgo.Yesterday, playedAgo(now - 30 * hour, now))
        assertEquals(PlayedAgo.OnDate(now - 72 * hour), playedAgo(now - 72 * hour, now))
    }

    @Test
    fun futureTimeIsJustNow() {
        assertEquals(PlayedAgo.JustNow, playedAgo(now + hour, now))
    }
}
