package com.offlineplayer.music.ui

import com.offlineplayer.music.ui.util.formatDuration
import com.offlineplayer.music.ui.util.tracksCountText
import org.junit.Assert.assertEquals
import org.junit.Test

class FormattersTest {

    @Test
    fun durationIsShownAsMinutesAndSeconds() {
        assertEquals("0:00", formatDuration(0))
        assertEquals("0:09", formatDuration(9_000))
        assertEquals("1:05", formatDuration(65_000))
        assertEquals("60:00", formatDuration(3_600_000))
    }

    @Test
    fun durationIgnoresMillisecondsAndNegativeValues() {
        assertEquals("0:01", formatDuration(1_999))
        assertEquals("0:00", formatDuration(-5_000))
    }

    @Test
    fun trackCountUsesCorrectRussianForm() {
        assertEquals("0 треков", tracksCountText(0))
        assertEquals("1 трек", tracksCountText(1))
        assertEquals("2 трека", tracksCountText(2))
        assertEquals("4 трека", tracksCountText(4))
        assertEquals("5 треков", tracksCountText(5))
        assertEquals("11 треков", tracksCountText(11))
        assertEquals("14 треков", tracksCountText(14))
        assertEquals("21 трек", tracksCountText(21))
        assertEquals("22 трека", tracksCountText(22))
        assertEquals("111 треков", tracksCountText(111))
    }
}
