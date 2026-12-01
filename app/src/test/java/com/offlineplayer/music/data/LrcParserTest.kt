package com.offlineplayer.music.data

import org.junit.Assert.assertEquals
import org.junit.Test

class LrcParserTest {
    @Test fun parsesLinesAndSorts() {
        val lines = parseLrc("[ar:Someone]\n[00:12.50] second\n[00:01.5] first\n[01:02.123]third")
        assertEquals(listOf("first", "second", "third"), lines.map { it.text })
        assertEquals(listOf(1500L, 12500L, 62123L), lines.map { it.timeMs })
    }

    @Test fun multipleStampsPerLine() {
        val lines = parseLrc("[00:05.00][00:20.00] chorus")
        assertEquals(listOf(5000L, 20000L), lines.map { it.timeMs })
        assertEquals(listOf("chorus", "chorus"), lines.map { it.text })
    }

    @Test fun currentIndex() {
        val lines = parseLrc("[00:05.00]a\n[00:10.00]b")
        assertEquals(-1, currentLrcIndex(lines, 1000))
        assertEquals(0, currentLrcIndex(lines, 5000))
        assertEquals(1, currentLrcIndex(lines, 99999))
    }
}
