package com.offlineplayer.music.ui

import com.offlineplayer.music.ui.util.dominantHue
import com.offlineplayer.music.ui.util.rgbToHsv
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CoverColorsTest {
    @Test fun hsv() {
        val red = rgbToHsv(0xFF0000)
        assertEquals(0f, red.h, 0.5f)
        assertEquals(1f, red.s, 0.01f)
        assertEquals(240f, rgbToHsv(0x0000FF).h, 0.5f)
    }

    @Test fun picksMainColor() {
        // 70% тёмно-синего фона, 20% чёрного, 10% белого.
        val pixels = IntArray(100) { i ->
            when {
                i < 70 -> 0x1E3A8A
                i < 90 -> 0x000000
                else -> 0xFFFFFF
            }
        }
        val tone = dominantHue(pixels)!!
        assertTrue(tone.h in 210f..240f)
    }

    @Test fun grayscaleGivesNull() {
        assertNull(dominantHue(IntArray(100) { if (it % 2 == 0) 0x808080 else 0x202020 }))
    }
}
