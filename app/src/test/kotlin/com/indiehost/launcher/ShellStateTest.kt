package com.indiehost.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ShellStateTest {

    @Test
    fun `home has nothing for the shell to handle`() {
        val state = ShellState()
        assertEquals(ShellScreen.HOME, state.screen)
        assertFalse(state.canGoBack)
        assertNull(state.back())
    }

    @Test
    fun `back from library returns home`() {
        val state = ShellState(screen = ShellScreen.LIBRARY)
        assertTrue(state.canGoBack)
        assertEquals(ShellScreen.HOME, state.back()?.screen)
    }

    @Test
    fun `settings remembers the screen it came from`() {
        val fromLibrary = ShellState(screen = ShellScreen.LIBRARY)
            .select(ShellScreen.SETTINGS)
        assertEquals(ShellScreen.LIBRARY, fromLibrary.settingsReturn)
        assertEquals(ShellScreen.LIBRARY, fromLibrary.back()?.screen)

        val fromHome = ShellState()
            .select(ShellScreen.SETTINGS)
        assertEquals(ShellScreen.HOME, fromHome.settingsReturn)
        assertEquals(ShellScreen.HOME, fromHome.back()?.screen)
    }

    @Test
    fun `apps and detail close before the screen changes`() {
        val detail = ShellState(screen = ShellScreen.LIBRARY, detailGameId = "game-1")
        val closedDetail = detail.back()
        assertNull(closedDetail?.detailGameId)
        assertEquals(ShellScreen.LIBRARY, closedDetail?.screen)

        val apps = ShellState(screen = ShellScreen.LIBRARY).openApps()
        assertTrue(apps.appsOpen)
        assertFalse(apps.back()?.appsOpen ?: true)
        assertEquals(ShellScreen.LIBRARY, apps.back()?.screen)
    }

    @Test
    fun `home key resets every layer`() {
        val busy = ShellState(
            screen = ShellScreen.SETTINGS,
            appsOpen = true,
            detailGameId = "game-1",
            settingsReturn = ShellScreen.LIBRARY,
        ).homeKey()
        assertEquals(ShellState(), busy)
    }

    @Test
    fun `restore ignores unknown names and a settings return of settings`() {
        val restored = ShellState.restore(
            screen = "LIBRARY",
            appsOpen = true,
            detailGameId = "game-2",
            settingsReturn = "SETTINGS",
        )
        assertEquals(ShellScreen.LIBRARY, restored.screen)
        assertTrue(restored.appsOpen)
        assertEquals("game-2", restored.detailGameId)
        assertEquals(ShellScreen.HOME, restored.settingsReturn)

        val fallback = ShellState.restore("NOPE", false, null, "ALSO_NOPE")
        assertEquals(ShellState(), fallback)
    }
}
