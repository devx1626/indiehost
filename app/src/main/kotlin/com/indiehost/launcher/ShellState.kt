package com.indiehost.launcher

/** The three screens that live inside the panel + dock shell. */
enum class ShellScreen { HOME, LIBRARY, SETTINGS }

/**
 * One source of truth for the shell's navigation.
 *
 * The Apps overlay is a layer above the current screen rather than a fourth
 * tab, so Back can return to exactly where it was opened. Settings is a tab,
 * but it remembers the screen it was opened from so its back arrow returns
 * there instead of always dumping the user on Home.
 *
 * Pure Kotlin on purpose: the whole back chain is host-testable.
 */
data class ShellState(
    val screen: ShellScreen = ShellScreen.HOME,
    val appsOpen: Boolean = false,
    val detailGameId: String? = null,
    val settingsReturn: ShellScreen = ShellScreen.HOME,
) {
    /** True when Back is handled by the shell instead of the system. */
    val canGoBack: Boolean
        get() = detailGameId != null || appsOpen || screen != ShellScreen.HOME

    /** A dock destination. Tapping the current tab closes overlays and stays put. */
    fun select(destination: ShellScreen): ShellState = when (destination) {
        ShellScreen.SETTINGS -> copy(
            screen = ShellScreen.SETTINGS,
            settingsReturn = if (screen == ShellScreen.SETTINGS) settingsReturn else screen,
            appsOpen = false,
            detailGameId = null,
        )

        else -> copy(
            screen = destination,
            appsOpen = false,
            detailGameId = null,
        )
    }

    fun openApps(): ShellState = copy(appsOpen = true, detailGameId = null)

    fun openDetail(gameId: String): ShellState = copy(detailGameId = gameId)

    /**
     * Unwinds one layer. Null means the shell is on Home with nothing open, so
     * the system should handle Back (which is a no-op for a home app).
     */
    fun back(): ShellState? = when {
        detailGameId != null -> copy(detailGameId = null)
        appsOpen -> copy(appsOpen = false)
        screen == ShellScreen.SETTINGS -> copy(
            screen = settingsReturn,
            settingsReturn = ShellScreen.HOME,
            appsOpen = false,
            detailGameId = null,
        )

        screen == ShellScreen.LIBRARY -> copy(screen = ShellScreen.HOME)
        else -> null
    }

    /** Pressing Home always returns to the top-level Home screen. */
    fun homeKey(): ShellState = ShellState()

    companion object {
        /**
         * Rebuilds state from the saved names. Unknown or corrupt names fall
         * back to the defaults rather than crashing after a process restart.
         */
        fun restore(
            screen: String?,
            appsOpen: Boolean,
            detailGameId: String?,
            settingsReturn: String?,
        ): ShellState {
            val restoredScreen = screenName(screen, ShellScreen.HOME)
            return ShellState(
                screen = restoredScreen,
                appsOpen = appsOpen,
                detailGameId = detailGameId?.takeIf { it.isNotBlank() },
                settingsReturn = screenName(settingsReturn, ShellScreen.HOME)
                    .takeUnless { it == ShellScreen.SETTINGS }
                    ?: ShellScreen.HOME,
            )
        }

        private fun screenName(value: String?, fallback: ShellScreen): ShellScreen =
            ShellScreen.entries.firstOrNull { it.name == value } ?: fallback
    }
}
