package com.offlineplayer.music.ui

import com.offlineplayer.music.data.Track
import org.junit.Assert.assertEquals
import org.junit.Test

class SmartListsTest {
    // В модульных тестах android.net.Uri — заглушка (Uri.EMPTY == null), поэтому Track создаётся
    // без конструктора, а нужные поля выставляются напрямую.
    private fun track(id: Long, dur: Long = 200_000, added: Long = 0): Track {
        val unsafeClass = Class.forName("sun.misc.Unsafe")
        val unsafe = unsafeClass.getDeclaredField("theUnsafe").also { it.isAccessible = true }.get(null)
        val t = unsafeClass.getMethod("allocateInstance", Class::class.java).invoke(unsafe, Track::class.java) as Track
        fun set(name: String, value: Any) = Track::class.java.getDeclaredField(name)
            .also { it.isAccessible = true }.set(t, value)
        set("id", id); set("title", "t$id"); set("durationMs", dur); set("dateAddedSec", added)
        return t
    }

    @Test fun buildsLists() {
        val now = 100L * 86_400
        val all = listOf(
            track(1, added = now - 86_400),          // новый, слушал недавно
            track(2, dur = 120_000, added = 0),      // короткий, не слушал
            track(3, added = 0)                       // слушал давно
        )
        val counts = mapOf(1L to 5, 3L to 2)
        val lists = buildSmartLists(all, counts, recentPlayedIds = setOf(1L), nowSec = now).associateBy { it.id }
        assertEquals(listOf(1L, 3L), lists.getValue(SmartTopId).tracks.map { it.id })
        assertEquals(listOf(3L), lists.getValue(SmartForgottenId).tracks.map { it.id })
        assertEquals(listOf(2L), lists.getValue(SmartUnplayedId).tracks.map { it.id })
        assertEquals(listOf(1L), lists.getValue(SmartNewId).tracks.map { it.id })
        assertEquals(listOf(2L), lists.getValue(SmartShortId).tracks.map { it.id })
    }
}
