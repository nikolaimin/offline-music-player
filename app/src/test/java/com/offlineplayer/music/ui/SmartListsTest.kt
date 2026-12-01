package com.offlineplayer.music.ui

import android.net.Uri
import com.offlineplayer.music.data.Track
import org.junit.Assert.assertEquals
import org.junit.Test

class SmartListsTest {
    private fun track(id: Long, dur: Long = 200_000, added: Long = 0) = Track(
        id = id, title = "t$id", artist = "a", album = "b", albumId = 1,
        durationMs = dur, dateAddedSec = added, uri = Uri.EMPTY
    )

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
