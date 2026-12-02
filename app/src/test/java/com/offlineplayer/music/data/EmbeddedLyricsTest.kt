package com.offlineplayer.music.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EmbeddedLyricsTest {
    @Test fun usltUtf8() {
        val data = byteArrayOf(3) + "eng".toByteArray() + "desc".toByteArray() + 0 + "Line one\nLine two".toByteArray()
        assertEquals("Line one\nLine two", EmbeddedLyrics.usltText(data))
    }

    @Test fun usltCp1251() {
        val text = "Привет".toByteArray(charset("windows-1251"))
        val data = byteArrayOf(0) + "rus".toByteArray() + 0 + text
        assertEquals("Привет", EmbeddedLyrics.usltText(data))
    }

    @Test fun usltUtf16() {
        val data = byteArrayOf(1) + "eng".toByteArray() + byteArrayOf(0xFF.toByte(), 0xFE.toByte(), 0, 0) +
            "Hi".toByteArray(Charsets.UTF_16)
        assertEquals("Hi", EmbeddedLyrics.usltText(data))
    }

    @Test fun syltToLrc() {
        fun time(ms: Int) = byteArrayOf((ms ushr 24).toByte(), (ms ushr 16).toByte(), (ms ushr 8).toByte(), ms.toByte())
        val data = byteArrayOf(3) + "eng".toByteArray() + byteArrayOf(2, 1) + 0 +
            "first".toByteArray() + 0 + time(1500) + "second".toByteArray() + 0 + time(62_000)
        val lines = parseLrc(EmbeddedLyrics.syltToLrc(data))
        assertEquals(listOf(1500L, 62000L), lines.map { it.timeMs })
        assertEquals(listOf("first", "second"), lines.map { it.text })
    }

    @Test fun lrcInPlainBecomesSynced() {
        val found = EmbeddedLyrics.toFound("[00:01.00]a\n[00:02.00]b\n[00:03.00]c", "")!!
        assertTrue(found.synced.isNotBlank())
        assertEquals("a\nb\nc", found.plain)
    }
}
