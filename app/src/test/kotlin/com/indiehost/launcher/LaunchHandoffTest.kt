package com.indiehost.launcher

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LaunchHandoffTest {

    @After
    fun tearDown() = LaunchHandoff.clear()

    @Test
    fun `put then take returns the id`() {
        val token = LaunchHandoff.put("game-1", nowMs = 0L)
        assertEquals("game-1", LaunchHandoff.take(token, nowMs = 1L))
    }

    @Test
    fun `token is consumed by the first take`() {
        val token = LaunchHandoff.put("game-1", nowMs = 0L)
        assertEquals("game-1", LaunchHandoff.take(token, nowMs = 1L))
        assertNull(LaunchHandoff.take(token, nowMs = 2L))
    }

    @Test
    fun `wrong token cannot redeem an id`() {
        val token = LaunchHandoff.put("game-1", nowMs = 0L)
        assertNotEquals(token, "forged")
        assertNull(LaunchHandoff.take("forged", nowMs = 1L))
        assertEquals("game-1", LaunchHandoff.take(token, nowMs = 1L))
    }

    @Test
    fun `expired token cannot be redeemed`() {
        val token = LaunchHandoff.put("game-1", nowMs = 0L)
        assertNull(LaunchHandoff.take(token, nowMs = LaunchHandoff.TTL_MS))
        assertNull(LaunchHandoff.take(token, nowMs = LaunchHandoff.TTL_MS + 1L))
    }

    @Test
    fun `clear drops pending tokens`() {
        val token = LaunchHandoff.put("game-1", nowMs = 0L)
        LaunchHandoff.clear()
        assertNull(LaunchHandoff.take(token, nowMs = 1L))
    }
}
