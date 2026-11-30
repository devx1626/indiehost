package com.indiehost.launcher

import java.security.SecureRandom

/**
 * One-shot, short-lived handoff between the launcher and its own WebView host.
 *
 * An Activity's extras are not a trust boundary: another app can supply them to
 * an exported Activity. The id used by [GameWebViewActivity] therefore comes
 * from this in-process registry, keyed by a random token, rather than directly
 * from the Intent. The token is consumed on first use and expires after [TTL_MS].
 *
 * Pure JVM/Kotlin on purpose: no Android imports, no dependencies.
 */
object LaunchHandoff {

    const val TTL_MS = 10_000L

    private val random = SecureRandom()
    private val pending = HashMap<String, Pair<String, Long>>()

    /** Stores [id] and returns the single token that can redeem it. */
    @Synchronized
    fun put(id: String, nowMs: Long = System.currentTimeMillis()): String {
        val bytes = ByteArray(16)
        var token: String
        do {
            random.nextBytes(bytes)
            token = bytes.joinToString("") { "%02x".format(it) }
        } while (pending.containsKey(token))
        pending[token] = id to nowMs
        return token
    }

    /** Returns the id for [token] once, or null if it is unknown or too old. */
    @Synchronized
    fun take(token: String, nowMs: Long = System.currentTimeMillis()): String? {
        val expired = pending.entries.iterator()
        while (expired.hasNext()) {
            val entry = expired.next()
            if (nowMs - entry.value.second >= TTL_MS) expired.remove()
        }
        val issued = pending.remove(token) ?: return null
        return issued.first
    }

    /** Drops every pending token. Intended for tests. */
    @Synchronized
    fun clear() {
        pending.clear()
    }
}
