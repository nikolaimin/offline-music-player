package com.offlineplayer.music.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FolderGroupsTest {
    private val wa = "Android/media/com.whatsapp/WhatsApp/Media/WhatsApp Voice Notes/"
    private val counts = mapOf(
        "Music/" to 10,
        "${wa}202449/" to 3,
        "${wa}202450/" to 2,
        "${wa}202451/" to 1,
        "Download/" to 4
    )

    @Test fun groupsRepeatedSubfolders() {
        val groups = groupFolders(counts, emptySet())
        assertEquals(3, groups.size)
        val g = groups.single { it.parent == wa }
        assertEquals(3, g.entries.size)
        assertEquals(6, g.trackCount)
    }

    @Test fun treeExclusionCoversFutureFolders() {
        val ex = toggleFolderTree(emptySet(), wa, exclude = true)
        assertTrue(isFolderExcluded("${wa}202452/", ex))
        assertFalse(isFolderExcluded("Music/", ex))
        val back = toggleFolderTree(ex + "${wa}202449/", wa, exclude = false)
        assertTrue(back.isEmpty())
    }

    @Test fun exactEntriesStayExact() {
        val ex = setOf("Music/")
        assertTrue(isFolderExcluded("Music/", ex))
        assertFalse(isFolderExcluded("Music/Sub/", ex))
    }
}
