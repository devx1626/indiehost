package com.indiehost.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LibraryGroupingTest {

    private fun item(title: String, reason: LibraryReason? = null) = LibraryItem(
        key = title,
        title = title,
        game = null,
        shortcutId = title,
        launchable = reason == null,
        reason = reason,
        coverPath = null,
    )

    @Test
    fun `reasons map to readiness groups`() {
        assertEquals(LibraryGroup.READY, groupFor(null))
        assertEquals(LibraryGroup.SETUP, groupFor(LibraryReason.NEEDS_PIN))
        assertEquals(LibraryGroup.SETUP, groupFor(LibraryReason.RUNTIME_M3))
        assertEquals(LibraryGroup.SETUP, groupFor(LibraryReason.DUPLICATE))
        assertEquals(LibraryGroup.UNAVAILABLE, groupFor(LibraryReason.MISSING))
        assertEquals(LibraryGroup.UNAVAILABLE, groupFor(LibraryReason.DETECTOR_BLOCKED))
    }

    @Test
    fun `sections keep readiness order and drop empty groups`() {
        val items = listOf(
            item("Broken", LibraryReason.MISSING),
            item("Playable"),
            item("Needs pin", LibraryReason.NEEDS_PIN),
        )
        val sections = librarySections(items, query = "")
        assertEquals(
            listOf(LibraryGroup.READY, LibraryGroup.SETUP, LibraryGroup.UNAVAILABLE),
            sections.map { it.group },
        )
        assertEquals(listOf("Playable"), sections[0].items.map { it.title })
        assertEquals(listOf("Needs pin"), sections[1].items.map { it.title })
        assertEquals(listOf("Broken"), sections[2].items.map { it.title })
    }

    @Test
    fun `search folds accents and hides non-matches`() {
        val items = listOf(item("Café"), item("Signal"))
        val sections = librarySections(items, query = "cafe")
        assertEquals(1, sections.size)
        assertEquals(listOf("Café"), sections.single().items.map { it.title })
        assertTrue(librarySections(items, query = "zzzz").isEmpty())
    }
}
