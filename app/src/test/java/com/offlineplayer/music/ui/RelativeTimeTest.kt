package com.offlineplayer.music.ui

import com.offlineplayer.music.ui.profile.formatPlayedAt
import com.offlineplayer.music.ui.profile.timesText
import org.junit.Assert.assertEquals
import org.junit.Test

class RelativeTimeTest {

    private val now = 1_700_000_000_000L
    private val minute = 60_000L
    private val hour = 60 * minute

    @Test
    fun recentPlaysAreDescribedRelativelyToNow() {
        assertEquals("только что", formatPlayedAt(now - 30_000, now))
        assertEquals("5 мин назад", formatPlayedAt(now - 5 * minute, now))
        assertEquals("3 ч назад", formatPlayedAt(now - 3 * hour, now))
        assertEquals("вчера", formatPlayedAt(now - 30 * hour, now))
    }

    @Test
    fun timeInTheFutureIsTreatedAsJustNow() {
        assertEquals("только что", formatPlayedAt(now + hour, now))
    }

    @Test
    fun timesTextUsesCorrectRussianForm() {
        assertEquals("1 раз", timesText(1))
        assertEquals("2 раза", timesText(2))
        assertEquals("5 раз", timesText(5))
        assertEquals("11 раз", timesText(11))
        assertEquals("12 раз", timesText(12))
        assertEquals("21 раз", timesText(21))
        assertEquals("22 раза", timesText(22))
    }
}
