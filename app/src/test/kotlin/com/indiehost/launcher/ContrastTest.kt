package com.indiehost.launcher

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ContrastTest {

    @Test
    fun `black on white is the maximum ratio`() {
        assertEquals(21.0, Contrast.ratio(Color.White, Color.Black), 0.01)
    }

    @Test
    fun `primary and secondary text clear the contrast floor on every surface`() {
        val surfaces = listOf(Indie.Base, Indie.Surface, Indie.Raised, Indie.High)
        for (surface in surfaces) {
            assertTrue("Text on $surface", Contrast.ratio(Indie.Text, surface) >= MIN)
            assertTrue("Secondary on $surface", Contrast.ratio(Indie.TextSecondary, surface) >= MIN)
            assertTrue("Muted on $surface", Contrast.ratio(Indie.TextMuted, surface) >= MIN)
        }
    }

    @Test
    fun `accent and button ink clear the contrast floor`() {
        val surfaces = listOf(Indie.Base, Indie.Surface, Indie.Raised, Indie.High)
        for (surface in surfaces) {
            assertTrue("Accent on $surface", Contrast.ratio(Indie.Accent, surface) >= MIN)
        }
        assertTrue(Contrast.ratio(Indie.OnAccent, Indie.Accent) >= MIN)
    }

    @Test
    fun `status colours stay readable on every surface`() {
        val surfaces = listOf(Indie.Base, Indie.Surface, Indie.Raised, Indie.High)
        for (surface in surfaces) {
            assertTrue("Success on $surface", Contrast.ratio(Indie.Success, surface) >= MIN)
            assertTrue("Warning on $surface", Contrast.ratio(Indie.Warning, surface) >= MIN)
            assertTrue("Error on $surface", Contrast.ratio(Indie.Error, surface) >= MIN)
        }
    }

    private companion object {
        const val MIN = 4.5
    }
}
