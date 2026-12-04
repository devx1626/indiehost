package com.indiehost.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AppSectionsTest {

    private fun app(label: String) = LauncherApp(
        packageName = "com.example.${label.lowercase().replace(" ", "")}",
        activityName = ".Main",
        label = label,
        icon = null,
    )

    @Test
    fun `blank query makes alphabetical sections`() {
        val sections = appSections(
            listOf(app("Signal"), app("Browser"), app("Café"), app("1Password")),
            query = "",
        )
        assertEquals(listOf("1", "B", "C", "S"), sections.map { it.key })
        assertEquals(listOf("Café"), sections.first { it.key == "C" }.apps.map { it.label })
    }

    @Test
    fun `a query returns one ranked result list`() {
        val sections = appSections(
            listOf(app("Signal"), app("Café"), app("Camera")),
            query = "caf",
        )
        assertEquals(1, sections.size)
        assertEquals("", sections.single().key)
        assertEquals(listOf("Café"), sections.single().apps.map { it.label })
    }

    @Test
    fun `no match returns no sections`() {
        assertTrue(appSections(listOf(app("Signal")), query = "zzzz").isEmpty())
    }
}
