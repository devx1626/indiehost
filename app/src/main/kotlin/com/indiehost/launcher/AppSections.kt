package com.indiehost.launcher

/** One alphabetical block in the Apps overlay. An empty key means search results. */
data class AppSection(
    val key: String,
    val apps: List<LauncherApp>,
)

/**
 * Blank query: alphabetical sections, the way a desktop menu is scanned.
 * Active query: one ranked result list, because letter sections add noise when
 * the user is looking for one app.
 */
fun appSections(apps: List<LauncherApp>, query: String): List<AppSection> {
    val visible = apps.filter { AppSearch.matches(it.label, it.packageName, query) }
    if (visible.isEmpty()) return emptyList()

    if (query.isBlank()) {
        return visible
            .sortedWith(compareBy({ AppSearch.normalize(it.label) }, { it.packageName }))
            .groupBy { sectionKey(it.label) }
            .map { (key, grouped) -> AppSection(key, grouped) }
    }

    return listOf(
        AppSection(
            key = "",
            apps = visible.sortedWith(
                compareBy(
                    { AppSearch.rank(it.label, it.packageName, query) },
                    { AppSearch.normalize(it.label) },
                ),
            ),
        ),
    )
}

private fun sectionKey(label: String): String {
    val first = AppSearch.normalize(label).firstOrNull() ?: return "#"
    return if (first.isLetterOrDigit()) first.uppercase() else "#"
}
