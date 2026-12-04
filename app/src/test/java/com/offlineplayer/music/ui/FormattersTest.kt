package com.offlineplayer.music.ui

import com.offlineplayer.music.ui.util.formatDuration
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
}
