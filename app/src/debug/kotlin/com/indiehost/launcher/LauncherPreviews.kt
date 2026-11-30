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

@Preview(name = "Home - empty library", showBackground = true)
@Composable
private fun HomeEmptyPreview() {
    IndieTheme {
        HomeScreen(
            games = emptyList(),
            canListGames = true,
            recents = emptyList(),
            loadingApps = false,
            usageAccess = false,
            status = "",
            library = emptyList(),
            covers = emptyMap(),
            scanning = false,
            scanMessage = "",
            showRecents = true,
            showChecker = true,
            onAddFolder = {},
            onLaunchItem = {},
            onLinkPin = { _, _ -> },
            onPickCover = { _, _ -> },
            onRemoveCover = {},
            onRemoveGame = {},
            onOpenDrawer = {},
            onLaunchApp = {},
            onOpenRunner = {},
            onChooseHomeApp = {},
            onAllowUsage = {},
            onOpenSettings = {},
        )
    }
}

@Preview(name = "Home - scanning with blocked game", showBackground = true)
@Composable
private fun HomeScanningPreview() {
    val blocked = Game(
        id = "scan-blocked",
        title = "YYC Build",
        folderPath = "content://doc/yyc",
        engine = Engine.GAMEMAKER_VM,
        source = GameSource.SCANNED,
        treeUri = "content://tree",
        runnable = false,
        blocker = "No CODE chunk",
    )
    IndieTheme {
        HomeScreen(
            games = emptyList(),
            canListGames = true,
            recents = emptyList(),
            loadingApps = false,
            usageAccess = true,
            status = "",
            library = listOf(blocked),
            covers = emptyMap(),
            scanning = true,
            scanMessage = "Imported 3 games; 1 folder skipped.",
            showRecents = true,
            showChecker = true,
            onAddFolder = {},
            onLaunchItem = {},
            onLinkPin = { _, _ -> },
            onPickCover = { _, _ -> },
            onRemoveCover = {},
            onRemoveGame = {},
            onOpenDrawer = {},
            onLaunchApp = {},
            onOpenRunner = {},
            onChooseHomeApp = {},
            onAllowUsage = {},
            onOpenSettings = {},
        )
    }
}

@Preview(name = "Drawer - no matches", showBackground = true)
@Composable
private fun DrawerNoMatchesPreview() {
    IndieTheme {
        AppDrawer(
            apps = listOf(
                LauncherApp("com.example.signal", ".Main", "Signal", icon = null),
                LauncherApp("com.example.cafe", ".Main", "Café", icon = null),
            ),
            loading = false,
            onClose = {},
            onLaunch = {},
            onAppInfo = {},
            initialQuery = "zzzz",
        )
    }
}

@Preview(name = "Drawer - loading", showBackground = true)
@Composable
private fun DrawerLoadingPreview() {
    IndieTheme {
        AppDrawer(
            apps = emptyList(),
            loading = true,
            onClose = {},
            onLaunch = {},
            onAppInfo = {},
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
    PreviewCase("home-scanning", "Home - scanning with blocked game", { HomeScanningPreview() }),
    PreviewCase("drawer-no-matches", "Drawer - no matches", { DrawerNoMatchesPreview() }),
    PreviewCase("drawer-loading", "Drawer - loading", { DrawerLoadingPreview() }),
)
