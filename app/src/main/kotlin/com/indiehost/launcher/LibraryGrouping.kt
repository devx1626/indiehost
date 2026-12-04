package com.indiehost.launcher

/** Readiness groups used by the Library screen. */
enum class LibraryGroup { READY, SETUP, UNAVAILABLE }

data class LibrarySection(
    val group: LibraryGroup,
    val items: List<LibraryItem>,
)

/**
 * Readiness is derived from the same [LibraryReason] the row shows, so the
 * group and the badge can never disagree. Order is deliberate: playable games
 * first, fixable setups second, hard stops last.
 */
fun groupFor(reason: LibraryReason?): LibraryGroup = when (reason) {
    null -> LibraryGroup.READY
    LibraryReason.DETECTOR_BLOCKED,
    LibraryReason.MISSING,
    -> LibraryGroup.UNAVAILABLE

    LibraryReason.NEEDS_PIN,
    LibraryReason.WEBVIEW_M2,
    LibraryReason.RUNTIME_M3,
    LibraryReason.RENPY_M3,
    LibraryReason.LOVE_M3,
    LibraryReason.SCUMMVM_M3,
    LibraryReason.DUPLICATE,
    -> LibraryGroup.SETUP
}

/**
 * Filters by the same accent-folding search used by the Apps screen, then
 * groups without reordering the merged library (pins first, then scans).
 */
fun librarySections(items: List<LibraryItem>, query: String): List<LibrarySection> {
    val visible = items.filter { item ->
        AppSearch.rank(item.title, packageName = "", query = query) != AppSearch.NO_MATCH
    }
    return LibraryGroup.entries.mapNotNull { group ->
        val grouped = visible.filter { groupFor(it.reason) == group }
        if (grouped.isEmpty()) null else LibrarySection(group, grouped)
    }
}
