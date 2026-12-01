package com.offlineplayer.music.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class ListenThresholdTest {

    @Test
    fun normalTracksNeedTenSeconds() {
        assertEquals(10_000L, listenThresholdMs(180_000))
        assertEquals(10_000L, listenThresholdMs(20_000))
    }

    @Test
    fun unknownDurationUsesDefaultThreshold() {
        assertEquals(10_000L, listenThresholdMs(0))
    }

    @Test
    fun shortTracksNeedHalfOfTheirLength() {
        assertEquals(5_000L, listenThresholdMs(10_000))
        assertEquals(1_000L, listenThresholdMs(1_500))
    }

    @Test
    fun thresholdIsNeverBelowOneSecond() {
        assertEquals(1_000L, listenThresholdMs(500))
    }
}
