package com.indiehost.launcher

import org.junit.Assert.assertEquals
import org.junit.Test

class FolderRootsTest {

    @Test
    fun `reads the folder name from a primary storage tree`() {
        assertEquals(
            "Games",
            folderDisplayName(
                "content://com.android.externalstorage.documents/tree/primary%3AGames",
                "Games folder",
            ),
        )
    }

    @Test
    fun `keeps the last segment of a nested tree`() {
        assertEquals(
            "RPG Maker",
            folderDisplayName(
                "content://com.android.externalstorage.documents/tree/primary%3AGames%2FRPG%20Maker",
                "Games folder",
            ),
        )
    }

    @Test
    fun `accepts a lower-case encoded colon`() {
        assertEquals(
            "Undertale",
            folderDisplayName(
                "content://com.android.externalstorage.documents/tree/1A2B-3C4D%3aUndertale",
                "Games folder",
            ),
        )
    }

    @Test
    fun `falls back for a tree root or a non-tree uri`() {
        assertEquals(
            "Games folder",
            folderDisplayName(
                "content://com.android.externalstorage.documents/tree/primary%3A",
                "Games folder",
            ),
        )
        assertEquals("Games folder", folderDisplayName("content://example/1", "Games folder"))
    }
}
