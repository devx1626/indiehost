package com.indiehost.launcher

import android.content.Context

/**
 * Small, versioned preferences for the launcher surfaces.
 *
 * The upgrade is deliberately additive: a new schema writes a version marker
 * and fills keys that are missing, but never clears or rewrites keys it does not
 * know. Unknown future keys therefore survive a downgrade/upgrade round trip,
 * and a fresh install gets the same defaults through the getters below.
 *
 * Only switches and local setup progress live here. Folder grants stay in
 * [GameFolderStore] and recents stay in their own store; no game data, paths or
 * identifiers are written by this class.
 */
internal class LauncherPrefs(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    val schemaVersion: Int get() = prefs.getInt(KEY_SCHEMA, 0)

    var showRecents: Boolean
        get() = prefs.getBoolean(KEY_SHOW_RECENTS, true)
        set(value) = prefs.edit().putBoolean(KEY_SHOW_RECENTS, value).apply()

    var showDataWinChecker: Boolean
        get() = prefs.getBoolean(KEY_SHOW_CHECKER, true)
        set(value) = prefs.edit().putBoolean(KEY_SHOW_CHECKER, value).apply()

    /** True once onboarding was finished or skipped; setup then stays out of the way. */
    var onboardingDone: Boolean
        get() = prefs.getBoolean(KEY_ONBOARDING_DONE, false)
        set(value) = prefs.edit().putBoolean(KEY_ONBOARDING_DONE, value).apply()

    /** Keeps "Get started" from sending a resumed app back to the welcome page. */
    var welcomeSeen: Boolean
        get() = prefs.getBoolean(KEY_WELCOME_SEEN, false)
        set(value) = prefs.edit().putBoolean(KEY_WELCOME_SEEN, value).apply()

    /** Set by a completed scan; drives the scan step of first-run setup. */
    var scanCompleted: Boolean
        get() = prefs.getBoolean(KEY_SCAN_COMPLETED, false)
        set(value) = prefs.edit().putBoolean(KEY_SCAN_COMPLETED, value).apply()

    init {
        if (schemaVersion < VERSION) {
            val editor = prefs.edit().putInt(KEY_SCHEMA, VERSION)
            if (!prefs.contains(KEY_SHOW_RECENTS)) editor.putBoolean(KEY_SHOW_RECENTS, true)
            if (!prefs.contains(KEY_SHOW_CHECKER)) editor.putBoolean(KEY_SHOW_CHECKER, true)
            if (!prefs.contains(KEY_ONBOARDING_DONE)) editor.putBoolean(KEY_ONBOARDING_DONE, false)
            if (!prefs.contains(KEY_WELCOME_SEEN)) editor.putBoolean(KEY_WELCOME_SEEN, false)
            if (!prefs.contains(KEY_SCAN_COMPLETED)) editor.putBoolean(KEY_SCAN_COMPLETED, false)
            editor.apply()
        }
    }

    private companion object {
        const val VERSION = 1
        const val PREFS = "indiehost.settings"
        const val KEY_SCHEMA = "schema_version"
        const val KEY_SHOW_RECENTS = "show_recents"
        const val KEY_SHOW_CHECKER = "show_datawin_checker"
        const val KEY_ONBOARDING_DONE = "onboarding_done"
        const val KEY_WELCOME_SEEN = "welcome_seen"
        const val KEY_SCAN_COMPLETED = "scan_completed"
    }
}
