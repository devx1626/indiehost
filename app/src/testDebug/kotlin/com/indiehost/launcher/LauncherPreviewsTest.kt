package com.indiehost.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Device-less coverage check for the debug previews.
 *
 * Robolectric PNG rendering was attempted and is documented in
 * docs/compose-previews.md: on this aarch64 host it could not resolve
 * androidx.activity.ComponentActivity for createComposeRule(), so it is not
 * part of the default gate. This test still guarantees the key states remain
 * represented when UI code is edited.
 */
class LauncherPreviewsTest {

    @Test
    fun `key UI states have debug previews`() {
        val methods = Class.forName("com.indiehost.launcher.LauncherPreviewsKt")
            .declaredMethods
            .map { it.name }
            .toSet()

        val cases = previewCases.map { it.key }.toSet()
        assertEquals(7, previewCases.size)
        listOf(
            "home-empty",
            "home-populated",
            "library-groups",
            "library-no-matches",
            "apps-list",
            "apps-no-matches",
            "settings",
        ).forEach { assertTrue("Missing preview: $it", it in cases) }
        assertTrue(methods.isNotEmpty())
    }
}
