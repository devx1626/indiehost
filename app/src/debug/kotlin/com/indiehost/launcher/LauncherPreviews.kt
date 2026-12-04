package com.indiehost.launcher

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.indiehost.detect.Engine
import com.indiehost.library.Game
import com.indiehost.library.GameSource

/**
 * Device-less previews for the states that are easiest to regress. Open them in
 * Android Studio's Compose preview pane; nothing here is shipped in the APK.
 */

private fun game(
    id: String,
    title: String,
    blocker: String? = null,
) = Game(
    id = id,
    title = title,
    folderPath = "content://doc/$id",
    engine = Engine.GAMEMAKER_VM,
    source = GameSource.SCANNED,
    treeUri = "content://tree",
    runnable = blocker == null,
    blocker = blocker,
)

private fun item(
    title: String,
    reason: LibraryReason? = null,
    game: Game? = null,
) = LibraryItem(
    key = title,
    title = title,
    game = game,
    shortcutId = if (game == null) title else null,
    launchable = reason == null,
    reason = reason,
    coverPath = null,
)

private val recents = listOf(
    LauncherApp("com.example.signal", ".Main", "Signal", icon = null),
    LauncherApp("com.example.camera", ".Main", "Camera", icon = null),
    LauncherApp("com.example.notes", ".Main", "Notes", icon = null),
)

@Preview(name = "Home - empty library", showBackground = true)
@Composable
private fun HomeEmptyPreview() {
    IndieTheme {
        HomeScreen(
            items = emptyList(),
            games = emptyList(),
            recents = emptyList(),
            loadingApps = false,
            usageAccess = false,
            status = "",
            covers = emptyMap(),
            scanning = false,
            scanMessage = "",
            showRecents = true,
            canListGames = true,
            onAddFolder = {},
            onLaunchItem = {},
            onOpenLibrary = {},
            onSelectGame = {},
            onLaunchApp = {},
            onChooseHomeApp = {},
            onAllowUsage = {},
        )
    }
}

@Preview(name = "Home - continue and preview", showBackground = true)
@Composable
private fun HomePopulatedPreview() {
    val playable = game("hollow", "Hollow Knight")
    val blocked = game("yyc", "YYC Build", blocker = "No CODE chunk")
    IndieTheme {
        HomeScreen(
            items = listOf(
                item("Hollow Knight", game = playable),
                item("Café Manager", game = game("cafe", "Café Manager")),
                item("YYC Build", reason = LibraryReason.DETECTOR_BLOCKED, game = blocked),
            ),
            games = emptyList(),
            recents = recents,
            loadingApps = false,
            usageAccess = true,
            status = "Imported 3 games.",
            covers = emptyMap(),
            scanning = false,
            scanMessage = "",
            showRecents = true,
            canListGames = true,
            onAddFolder = {},
            onLaunchItem = {},
            onOpenLibrary = {},
            onSelectGame = {},
            onLaunchApp = {},
            onChooseHomeApp = {},
            onAllowUsage = {},
        )
    }
}

@Preview(name = "Library - readiness groups", showBackground = true)
@Composable
private fun LibraryGroupsPreview() {
    val playable = game("hollow", "Hollow Knight")
    IndieTheme {
        LibraryScreen(
            items = listOf(
                item("Hollow Knight", game = playable),
                item("Café Manager", game = game("cafe", "Café Manager")),
                item("Needs a pin", reason = LibraryReason.NEEDS_PIN),
                item("Missing folder", reason = LibraryReason.MISSING),
            ),
            games = emptyList(),
            covers = emptyMap(),
            folderRoots = listOf(
                FolderRoot("content://tree/games", "Games", granted = true),
                FolderRoot("content://tree/old", "Old games", granted = false),
            ),
            scanning = false,
            scanMessage = "",
            onAddFolder = {},
            onReconnectFolder = { _, _ -> },
            onLaunchItem = {},
            onSelectGame = {},
            onOpenSettings = {},
        )
    }
}

@Preview(name = "Library - no matches", showBackground = true)
@Composable
private fun LibraryNoMatchesPreview() {
    IndieTheme {
        LibraryScreen(
            items = listOf(item("Hollow Knight", game = game("hollow", "Hollow Knight"))),
            games = emptyList(),
            covers = emptyMap(),
            folderRoots = emptyList(),
            scanning = false,
            scanMessage = "",
            onAddFolder = {},
            onReconnectFolder = { _, _ -> },
            onLaunchItem = {},
            onSelectGame = {},
            onOpenSettings = {},
            initialQuery = "zzzz",
        )
    }
}

@Preview(name = "Apps - alphabetical", showBackground = true)
@Composable
private fun AppsListPreview() {
    IndieTheme {
        AppsScreen(
            apps = recents + listOf(
                LauncherApp("com.example.browser", ".Main", "Browser", icon = null),
                LauncherApp("com.example.cafe", ".Main", "Café", icon = null),
            ),
            loading = false,
            onBack = {},
            onLaunch = {},
            onAppInfo = {},
        )
    }
}

@Preview(name = "Apps - no matches", showBackground = true)
@Composable
private fun AppsNoMatchesPreview() {
    IndieTheme {
        AppsScreen(
            apps = recents,
            loading = false,
            onBack = {},
            onLaunch = {},
            onAppInfo = {},
            initialQuery = "zzzz",
        )
    }
}

@Preview(name = "Settings - grouped", showBackground = true)
@Composable
private fun SettingsPreview() {
    IndieTheme {
        SettingsScreen(
            state = SettingsState(
                schemaVersion = 1,
                folderCount = 2,
                folderRoots = listOf(
                    FolderRoot("content://tree/games", "Games", granted = true),
                    FolderRoot("content://tree/old", "Old games", granted = false),
                ),
                scanning = false,
                scanMessage = "",
                isHome = true,
                usageAccess = true,
                runnerInstalled = true,
                reducedMotion = false,
                coverCount = 2,
                recentCount = 3,
                libraryCount = 4,
                scansRecorded = true,
                showRecents = true,
            ),
            onAddFolder = {},
            onReconnectFolder = { _, _ -> },
            onRescan = {},
            onForgetFolders = {},
            onHomeResult = {},
            onHomeFallback = {},
            onAllowUsage = {},
            onOpenRunner = {},
            onToggleRecents = {},
            onClearRecents = {},
            onClearCovers = {},
            onCopyReport = { true },
            onReplaySetup = {},
        )
    }
}

/** One preview, with a stable file-safe key used by the host PNG render test. */
internal data class PreviewCase(
    val key: String,
    val label: String,
    val content: @Composable () -> Unit,
)

/**
 * The single source of truth for the device-less states. Android Studio reads the
 * @Preview annotations above; the host test reads this list, so adding a state
 * cannot silently drop it from either path.
 */
internal val previewCases: List<PreviewCase> = listOf(
    PreviewCase("home-empty", "Home - empty library", { HomeEmptyPreview() }),
    PreviewCase("home-populated", "Home - continue and preview", { HomePopulatedPreview() }),
    PreviewCase("library-groups", "Library - readiness groups", { LibraryGroupsPreview() }),
    PreviewCase("library-no-matches", "Library - no matches", { LibraryNoMatchesPreview() }),
    PreviewCase("apps-list", "Apps - alphabetical", { AppsListPreview() }),
    PreviewCase("apps-no-matches", "Apps - no matches", { AppsNoMatchesPreview() }),
    PreviewCase("settings", "Settings - grouped", { SettingsPreview() }),
)
