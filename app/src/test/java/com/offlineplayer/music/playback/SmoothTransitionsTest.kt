package com.offlineplayer.music.playback

import org.junit.Assert.assertEquals
import org.junit.Test

class SmoothTransitionsTest {
    @Test fun fadeFactor() {
        assertEquals(1f, fadeFactor(50_000, 200_000, 0), 0.001f)
        assertEquals(0.5f, fadeFactor(2_000, 200_000, 4_000), 0.001f)
        assertEquals(1f, fadeFactor(100_000, 200_000, 4_000), 0.001f)
        assertEquals(0.25f, fadeFactor(199_000, 200_000, 4_000), 0.001f)
        // Короткий трек: переход не длиннее трети.
        assertEquals(0.5f, fadeFactor(1_000, 6_000, 10_000), 0.001f)
    }

    @Test fun gain() {
        assertEquals(-7.23f, parseGain("-7.23 dB")!!, 0.001f)
        assertEquals(2.5f, parseGain("+2,5 dB")!!, 0.001f)
        assertEquals(0.5f, gainToVolume(-6.0206f), 0.001f)
        assertEquals(1f, gainToVolume(3f), 0.001f)
    }
}
