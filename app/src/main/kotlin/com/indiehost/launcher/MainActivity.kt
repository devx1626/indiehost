package com.indiehost.launcher

import android.app.role.RoleManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.documentfile.provider.DocumentFile
import com.indiehost.detect.Engine
import com.indiehost.library.Game
import com.indiehost.library.GameRepository
import com.indiehost.library.GameSource
import com.indiehost.library.RoomGameRepository
import com.indiehost.library.ScanRun
import com.indiehost.runtimes.GameLaunchToken
import com.indiehost.runtimes.GameMakerRuntimeAdapter
import com.indiehost.runtimes.LaunchOutcome
import com.indiehost.runtimes.RpgMakerRuntimeAdapter
import com.indiehost.runtimes.RunnerShortcut
import com.indiehost.runtimes.RuntimeRegistry
import java.util.UUID

// Mirrors the private keys in Recents; kept here so the privacy sheet can clear
// and count recent packages without changing that store's public surface.
private const val RECENTS_PREFS = "indiehost.recents"
private const val RECENTS_KEY_LAUNCHES = "launches"

/**
 * The home app.
 *
 * Two screens: [HomeScreen] with recents and the pinned games, and [AppDrawer]
 * with everything installed. Both are built from system data, [InstalledApps]
 * and Butterscotch's pinned shortcuts, so the launcher holds no state of its
 * own beyond which of the two screens is showing.
 */
class MainActivity : ComponentActivity() {

    private val runtime = GameMakerRuntimeAdapter()
    private val registry = RuntimeRegistry(
        listOf(
            runtime,
            RpgMakerRuntimeAdapter(Engine.RPGMAKER_MV, GameLaunchToken { LaunchHandoff.put(it) }),
            RpgMakerRuntimeAdapter(Engine.RPGMAKER_MZ, GameLaunchToken { LaunchHandoff.put(it) }),
        ),
    )

    private lateinit var repository: GameRepository
    private lateinit var folderStore: GameFolderStore
    private lateinit var coverStore: CoverStore
    private lateinit var prefs: LauncherPrefs

    private var games by mutableStateOf<List<RunnerShortcut>>(emptyList())
    private var library by mutableStateOf<List<Game>>(emptyList())
    private var covers by mutableStateOf<Map<String, ImageBitmap>>(emptyMap())
    private var canListGames by mutableStateOf(false)

    private var scanning by mutableStateOf(false)
    private var scanMessage by mutableStateOf("")
    private var folderRoots by mutableStateOf<List<FolderRoot>>(emptyList())

    private var apps by mutableStateOf<List<LauncherApp>>(emptyList())
    private var recents by mutableStateOf<List<LauncherApp>>(emptyList())
    private var usageAccess by mutableStateOf(false)
    private var loadingApps by mutableStateOf(true)

    private var drawerOpen by mutableStateOf(false)
    private var status by mutableStateOf("")
    private var uiReady by mutableStateOf(false)

    private var showRecents by mutableStateOf(true)
    private var showChecker by mutableStateOf(true)
    private var homeRoleActive by mutableStateOf(false)
    private var settingsOpen by mutableStateOf(false)
    private var onboardingOpen by mutableStateOf(false)
    private var onboardingStep by mutableStateOf(OnboardingStep.WELCOME)

    /** Open library detail row. Owned here so Home-as-intent can close it too. */
    private var detailGameId by mutableStateOf<String?>(null)

    @Volatile
    private var appsLoaded = false

    @Volatile
    private var loading = false

    /** Latest library/scan snapshot wins; older worker threads must not write state. */
    @Volatile
    private var loadGeneration = 0

    private val uiHandler = Handler(Looper.getMainLooper())
    private var statusGeneration = 0
    private var statusTimeout: Runnable? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        repository = RoomGameRepository(applicationContext)
        folderStore = GameFolderStore(this)
        coverStore = CoverStore(this)
        prefs = LauncherPrefs(this)
        refreshFolderRoots()
        showRecents = prefs.showRecents
        showChecker = prefs.showDataWinChecker
        loadLibrary()
        refreshGames()
        homeRoleActive = isHomeRoleHeld()
        onboardingStep = nextOnboardingStep() ?: OnboardingStep.WELCOME
        onboardingOpen = !prefs.onboardingDone
        loadApps()
        savedInstanceState?.let(::restoreUiState)

        setContent {
            IndieTheme {
                Surface(Modifier.fillMaxSize()) {
                    if (!uiReady) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = Indie.Accent)
                        }
                    } else {
                        // Back unwinds the layers in order. On the bare home screen
                        // there is nowhere to go, which is what a home screen should do.
                        BackHandler(enabled = onboardingOpen || settingsOpen || drawerOpen) {
                            when {
                                onboardingOpen -> skipOnboarding()
                                settingsOpen -> settingsOpen = false
                                else -> drawerOpen = false
                            }
                        }

                        if (drawerOpen) {
                        AppDrawer(
                            apps = apps,
                            loading = loadingApps,
                            onClose = { drawerOpen = false },
                            onLaunch = ::launchApp,
                            onAppInfo = ::openAppInfo,
                        )
                    } else {
                        HomeScreen(
                            games = games,
                            canListGames = canListGames,
                            recents = recents,
                            loadingApps = loadingApps,
                            usageAccess = usageAccess,
                            status = status,
                            library = library,
                            covers = covers,
                            scanning = scanning,
                            scanMessage = scanMessage,
                            showRecents = showRecents,
                            showChecker = showChecker,
                            detailGameId = detailGameId,
                            onSelectGame = { detailGameId = it },
                            folderRoots = folderRoots,
                            onAddFolder = ::addFolder,
                            onReconnectFolder = ::reconnectFolder,
                            onLaunchItem = ::launchItem,
                            onLinkPin = ::linkPin,
                            onPickCover = ::pickCover,
                            onRemoveCover = ::removeCover,
                            onRemoveGame = ::removeGame,
                            onOpenDrawer = { drawerOpen = true },
                            onLaunchApp = ::launchApp,
                            onOpenRunner = ::openRunner,
                            onChooseHomeApp = ::openHomeSettings,
                            onAllowUsage = ::openUsageSettings,
                            onOpenSettings = ::openSettings,
                        )
                        }

                        if (settingsOpen) {
                            SettingsSheet(
                                state = settingsSnapshot(),
                                onDismiss = { settingsOpen = false },
                                onAddFolder = ::addFolder,
                                onReconnectFolder = ::reconnectFolder,
                                onRescan = ::rescanFromSettings,
                                onForgetFolders = ::forgetFolders,
                                onHomeResult = ::onHomeRoleResult,
                                onHomeFallback = ::openHomeSettings,
                                onAllowUsage = ::openUsageSettings,
                                onOpenRunner = { openRunner() },
                                onToggleRecents = { enabled ->
                                    prefs.showRecents = enabled
                                    showRecents = enabled
                                },
                                onToggleChecker = { enabled ->
                                    prefs.showDataWinChecker = enabled
                                    showChecker = enabled
                                },
                                onClearRecents = ::clearRecents,
                                onClearCovers = ::clearCovers,
                                onCopyReport = ::copyPrivacyReport,
                                onReplaySetup = ::replaySetup,
                            )
                        }

                        if (onboardingOpen) {
                            OnboardingDialog(
                                step = onboardingStep,
                                hasLaunchable = hasLaunchableGame(),
                                runnerInstalled = runnerInstalled(),
                                onWelcomeContinue = {
                                    prefs.welcomeSeen = true
                                    recheckOnboarding()
                                },
                                onStepResult = ::onHomeRoleResult,
                                onGrantFolder = ::addFolder,
                                onScan = ::scanFolders,
                                onOpenRunner = { openRunner() },
                                onFinish = ::finishOnboarding,
                                onHomeFallback = ::openHomeSettings,
                                onSkip = ::skipOnboarding,
                                onBack = { onboardingStep = onboardingStep.previous() ?: onboardingStep },
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        // Pressing Home while already here returns to the home screen.
        drawerOpen = false
        settingsOpen = false
        onboardingOpen = false
        detailGameId = null
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean(KEY_DRAWER, drawerOpen)
        outState.putBoolean(KEY_SETTINGS, settingsOpen)
        outState.putBoolean(KEY_ONBOARDING, onboardingOpen)
        outState.putString(KEY_ONBOARDING_STEP, onboardingStep.name)
        outState.putString(KEY_DETAIL_GAME, detailGameId)
        outState.putString(KEY_STATUS, status)
    }

    /** Rotation must not drop the user out of a sheet, dialog or onboarding step. */
    private fun restoreUiState(state: Bundle) {
        drawerOpen = state.getBoolean(KEY_DRAWER, drawerOpen)
        settingsOpen = state.getBoolean(KEY_SETTINGS, settingsOpen)
        onboardingOpen = state.getBoolean(KEY_ONBOARDING, onboardingOpen)
        state.getString(KEY_ONBOARDING_STEP)?.let { name ->
            OnboardingStep.entries.firstOrNull { it.name == name }?.let { onboardingStep = it }
        }
        detailGameId = state.getString(KEY_DETAIL_GAME)
        // Re-run through showStatus so an informational line re-arms its TTL.
        state.getString(KEY_STATUS)?.takeIf { it.isNotBlank() }?.let(::showStatus)
    }

    override fun onResume() {
        super.onResume()
        // Games are pinned in another app and usage access can be granted from
        // Settings, so both lists can change while we sit in the background.
        refreshGames()
        homeRoleActive = isHomeRoleHeld()
        loadLibrary()
        checkFolderPermissions()
        if (appsLoaded) refreshRecents() else loadApps()
        // Role, SAF grant and pins can all change in another app or in Settings.
        recheckOnboarding()
    }

    private fun loadLibrary() {
        val generation = ++loadGeneration
        Thread({
            reloadLibrary(emptyList(), generation)
        }, "library-load").start()
    }

    /**
     * Re-reads the library and its decoded covers. Blocks: call from a worker
     * thread. [fallback] keeps the last good rows when the database read fails.
     * A caller that has been overtaken by a newer load must not write state.
     */
    private fun reloadLibrary(fallback: List<Game> = library, generation: Int = loadGeneration) {
        val loaded = runCatching { repository.all() }.getOrElse { fallback }
        val images = loaded.mapNotNull { game ->
            game.coverPath?.let { path ->
                coverStore.load(path)?.let { bitmap -> game.id to bitmap }
            }
        }.toMap()
        if (generation != loadGeneration) return
        library = loaded
        covers = images
        // Reveal even when the read failed: an inline status is better than a
        // permanent splash, and the next resume retries the load.
        uiReady = true
        // The library can arrive after the first onboarding check; recompute so
        // a scanned-only library finishes setup without another resume.
        recheckOnboarding()
    }

    private fun checkFolderPermissions() {
        refreshFolderRoots()
        // Lost grants get a card per folder; the old generic line is redundant.
        if (scanMessage == getString(R.string.folder_permission_lost)) scanMessage = ""
    }

    private fun refreshFolderRoots() {
        folderRoots = folderStore.roots(getString(R.string.folder_unnamed))
    }

    private fun addFolder(uri: Uri) {
        if (scanning) return
        if (!folderStore.add(uri)) {
            scanMessage = getString(R.string.folder_not_remembered)
            return
        }
        refreshFolderRoots()
        recheckOnboarding()
        scanFolders()
    }

    /**
     * The user re-picked a folder whose grant was revoked. Replace the stale
     * tree, then scan every root so its rows become available again.
     */
    private fun reconnectFolder(old: Uri, new: Uri) {
        if (scanning) return
        if (!folderStore.replace(old, new)) {
            scanMessage = getString(R.string.folder_not_remembered)
            refreshFolderRoots()
            return
        }
        refreshFolderRoots()
        recheckOnboarding()
        scanFolders(retiredTree = old.toString().takeIf { old != new })
    }

    /**
     * Scans every remembered tree. Rows the scan does not see are left alone;
     * only an explicit Remove deletes a game. [retiredTree] is the old tree URI
     * when a revoked folder was replaced, so its rows become unavailable instead
     * of staying launchable against a path the app can no longer read.
     */
    private fun scanFolders(retiredTree: String? = null) {
        if (scanning) return
        scanning = true
        scanMessage = getString(R.string.scanning_folders)
        val generation = ++loadGeneration

        Thread({
            val trees = folderStore.all()
            val existing = runCatching { repository.all() }.getOrElse { emptyList() }
            val retiredIds = if (retiredTree == null) {
                emptySet()
            } else {
                existing
                    .filter { it.source == GameSource.SCANNED && it.treeUri == retiredTree }
                    .map { it.id }
                    .toSet()
            }
            retiredIds.forEach { runCatching { repository.setAvailable(it, false) } }
            val effectiveExisting = existing.map {
                if (it.id in retiredIds) it.copy(available = false) else it
            }
            val imported = mutableListOf<Game>()
            val skipped = mutableListOf<String>()
            val scanId = "run-${UUID.randomUUID()}"
            val startedAt = System.currentTimeMillis()
            var failure: String? = null

            for (tree in trees) {
                if (!folderStore.hasPermission(tree)) {
                    // The per-root card owns the reconnect action; keep scanning
                    // the roots that are still readable.
                    skipped += folderDisplayName(tree.toString(), getString(R.string.folder_unnamed))
                    continue
                }
                val document = DocumentFile.fromTreeUri(this, tree)
                if (document == null) {
                    skipped += tree.toString()
                    continue
                }
                val result = GameScanner().scan(
                    SafGameFolder(this, tree, document),
                    tree.toString(),
                    effectiveExisting + imported,
                    scanId = scanId,
                    progress = { p ->
                        if (!p.done) {
                            scanMessage = getString(R.string.scan_progress, p.foldersVisited, p.gamesFound)
                        }
                    },
                    cancelled = { !scanning || Thread.currentThread().isInterrupted },
                )
                imported += result.games
                skipped += result.skipped
                result.error?.let { skipped += it }

                // A folder that this scan did not see is marked unavailable, not
                // deleted. Its cover, pin link and added time stay intact.
                val seenIds = result.games.map { it.id }.toSet()
                effectiveExisting
                    .filter {
                        it.source == GameSource.SCANNED &&
                            it.treeUri == tree.toString() &&
                            it.id !in seenIds
                    }
                    .forEach { runCatching { repository.setAvailable(it.id, false) } }
            }

            runCatching { imported.forEach { repository.add(it) } }
                .onFailure { failure = getString(R.string.scan_failed) }
            runCatching {
                repository.recordScan(
                    ScanRun(
                        id = scanId,
                        startedAt = startedAt,
                        finishedAt = System.currentTimeMillis(),
                        imported = imported.size,
                        skipped = skipped.size,
                        error = failure,
                    ),
                )
            }

            reloadLibrary(effectiveExisting + imported, generation)
            scanning = false
            if (failure == null) prefs.scanCompleted = true
            scanMessage = when {
                failure != null -> failure!!
                skipped.isEmpty() -> getString(R.string.scan_result, imported.size)
                else -> getString(R.string.scan_result_skipped, imported.size, skipped.size)
            }
            recheckOnboarding()
        }, "folder-scan").start()
    }

    private fun refreshGames() {
        canListGames = runtime.canListShortcuts(this)
        games = if (canListGames) runtime.shortcuts(this) else emptyList()
    }

    /** Reads the drawer list off the main thread; labels and icons are expensive. */
    private fun loadApps() {
        if (loading || appsLoaded) return
        loading = true
        loadingApps = true
        Thread {
            val loaded = InstalledApps.load(this)
            val access = Recents.hasUsageAccess(this)
            apps = loaded
            usageAccess = access
            recents = Recents.pick(this, loaded, access)
            loadingApps = false
            appsLoaded = true
            loading = false
        }.start()
    }

    private fun refreshRecents() {
        val loaded = apps
        if (loaded.isEmpty()) return
        Thread {
            val access = Recents.hasUsageAccess(this)
            recents = Recents.pick(this, loaded, access)
            usageAccess = access
        }.start()
    }

    /** Local capability snapshot used to explain disabled launch actions. */
    private fun capabilities(game: Game?): LauncherCapabilities {
        val runnerInstalled = runCatching {
            packageManager.getLaunchIntentForPackage(GameMakerRuntimeAdapter.BUTTERSCOTCH_PACKAGE) != null
        }.getOrDefault(false)
        return LauncherCapabilities(
            isHome = canListGames,
            butterscotchInstalled = runnerInstalled,
            hasGameFolder = folderStore.all().isNotEmpty() || game?.treeUri != null,
        )
    }

    /** True when the merged library has at least one row IndieHost can start. */
    private fun hasLaunchableGame(): Boolean = mergeLibrary(
        library,
        games.map { LibraryPin(it.id, it.title) },
    ).any { it.launchable }

    /**
     * Shows a status line. Informational messages expire so a stale "Saved" does
     * not sit under the library forever; warnings and blockers stay until the
     * next action replaces them.
     */
    @Synchronized
    private fun showStatus(message: String) {
        status = message
        statusGeneration += 1
        statusTimeout?.let(uiHandler::removeCallbacks)
        val generation = statusGeneration
        val timeout = Runnable {
            if (generation == statusGeneration) status = ""
        }
        statusTimeout = timeout
        if (message.isNotBlank() &&
            FeedbackPolicy.urgency(message).ordinal < FeedbackUrgency.WARN.ordinal
        ) {
            uiHandler.postDelayed(timeout, STATUS_TTL_MS)
        }
    }

    /** CapabilityPolicy stays pure; the enum is mapped to a localised string here. */
    private fun localisedBlocker(failure: CapabilityFailure): String = when (failure) {
        CapabilityFailure.RUNNER_MISSING -> getString(R.string.capability_runner_missing)
        CapabilityFailure.WEBVIEW_OR_FOLDER_MISSING -> getString(R.string.capability_webview_folder)
        CapabilityFailure.NO_RUNTIME -> getString(R.string.capability_no_runtime)
    }

    private fun launchItem(item: LibraryItem) {
        val game = item.game
        if (game == null) {
            item.shortcutId?.let { id -> games.firstOrNull { it.id == id }?.let(::launchGame) }
            return
        }
        val blocker = game.blocker
        if (blocker != null) {
            showStatus(blocker)
            return
        }

        val adapter = registry.forEngine(game.engine)
        if (adapter == null) {
            showStatus(getString(R.string.not_hosted_short))
            return
        }
        val missingCapability = CapabilityPolicy.cannotLaunchReason(game.engine, capabilities(game))
        if (missingCapability != null) {
            showStatus(localisedBlocker(missingCapability))
            return
        }

        val pin = game.linkedShortcutId?.let { id -> games.firstOrNull { it.id == id } }
        showStatus(
            when (val outcome = adapter.launch(this, game, pin)) {
                is LaunchOutcome.Launched -> ""
                is LaunchOutcome.RuntimeNotInstalled ->
                    getString(R.string.runner_not_installed, outcome.installUrl)
                is LaunchOutcome.Blocked -> outcome.reason
            },
        )
    }

    private fun linkPin(game: Game, shortcutId: String?) {
        val generation = loadGeneration
        Thread({
            runCatching { repository.add(game.copy(linkedShortcutId = shortcutId)) }
            reloadLibrary(generation = generation)
        }, "library-link").start()
    }

    private fun pickCover(game: Game, uri: Uri) {
        val generation = loadGeneration
        Thread({
            val name = coverStore.save(game.id, uri)
            if (name == null) {
                showStatus(getString(R.string.cover_failed))
                return@Thread
            }
            runCatching { repository.add(game.copy(coverPath = name)) }
                .onSuccess { showStatus(getString(R.string.cover_saved)) }
                .onFailure { showStatus(getString(R.string.cover_failed)) }
            reloadLibrary(generation = generation)
        }, "cover-save").start()
    }

    private fun removeCover(game: Game) {
        val path = game.coverPath ?: return
        val generation = loadGeneration
        Thread({
            coverStore.delete(path)
            runCatching { repository.add(game.copy(coverPath = null)) }
            reloadLibrary(generation = generation)
        }, "cover-remove").start()
    }

    private fun removeGame(game: Game) {
        val generation = loadGeneration
        Thread({
            game.coverPath?.let(coverStore::delete)
            runCatching { repository.remove(game.id) }
            reloadLibrary(generation = generation)
        }, "library-remove").start()
        showStatus(getString(R.string.removed_game))
    }

    private fun launchGame(shortcut: RunnerShortcut) {
        showStatus(
            when (val outcome = runtime.launchShortcut(this, shortcut)) {
                is LaunchOutcome.Launched -> ""
                is LaunchOutcome.RuntimeNotInstalled ->
                    getString(R.string.runner_not_installed, outcome.installUrl)
                is LaunchOutcome.Blocked -> outcome.reason
            },
        )
    }

    private fun launchApp(app: LauncherApp) {
        Recents.record(this, app.packageName)
        showStatus(
            if (InstalledApps.launch(this, app)) {
                drawerOpen = false
                ""
            } else {
                getString(R.string.could_not_open, app.label)
            },
        )
    }

    private fun openAppInfo(app: LauncherApp) {
        val intent = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", app.packageName, null),
        )
        runCatching { startActivity(intent) }
    }

    private fun openRunner() {
        openRunner(getString(R.string.opened_runner))
    }

    private fun openRunner(message: String) {
        showStatus(
            when (val outcome = runtime.launch(this, runnerOnlyGame(getString(R.string.runner_name)))) {
                is LaunchOutcome.Launched -> message
                is LaunchOutcome.RuntimeNotInstalled ->
                    getString(R.string.runner_not_installed, outcome.installUrl)
                is LaunchOutcome.Blocked -> outcome.reason
            },
        )
    }

    // --- settings, local diagnostics and first-run setup --------------------

    private fun openSettings() {
        settingsOpen = true
    }

    private fun isHomeRoleHeld(): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val manager = getSystemService(Context.ROLE_SERVICE) as? RoleManager
            if (manager != null) return manager.isRoleHeld(RoleManager.ROLE_HOME)
        }
        // Older Androids have no role API; shortcut host access is the honest proxy.
        return canListGames
    }

    private fun runnerInstalled(): Boolean = runCatching {
        packageManager.getLaunchIntentForPackage(GameMakerRuntimeAdapter.BUTTERSCOTCH_PACKAGE) != null
    }.getOrDefault(false)

    private fun reducedMotion(): Boolean {
        val scale = runCatching {
            Settings.Global.getFloat(contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
        }.getOrDefault(1f)
        return Motion.enabled(scale)
    }

    private fun recentCount(): Int =
        getSharedPreferences(RECENTS_PREFS, Context.MODE_PRIVATE)
            .getString(RECENTS_KEY_LAUNCHES, "")
            ?.split('\n')
            ?.count { it.isNotBlank() }
            ?: 0

    private fun coverCount(): Int = library.count { game ->
        game.coverPath?.let { coverStore.file(it).isFile } == true
    }

    private fun settingsSnapshot(): SettingsState = SettingsState(
        schemaVersion = prefs.schemaVersion,
        folderCount = folderStore.all().size,
        folderRoots = folderRoots,
        scanning = scanning,
        isHome = homeRoleActive,
        usageAccess = usageAccess,
        runnerInstalled = runnerInstalled(),
        reducedMotion = reducedMotion(),
        coverCount = coverCount(),
        recentCount = recentCount(),
        libraryCount = library.size,
        scansRecorded = prefs.scanCompleted,
        showRecents = showRecents,
        showDataWinChecker = showChecker,
    )

    private fun rescanFromSettings() {
        settingsOpen = false
        scanFolders()
    }

    private fun forgetFolders() {
        val generation = loadGeneration
        Thread({
            folderStore.all().forEach(folderStore::remove)
            runOnUiThread { refreshFolderRoots() }
            reloadLibrary(generation = generation)
            recheckOnboarding()
        }, "folders-forget").start()
    }

    private fun clearRecents() {
        getSharedPreferences(RECENTS_PREFS, Context.MODE_PRIVATE)
            .edit()
            .remove(RECENTS_KEY_LAUNCHES)
            .apply()
        recents = emptyList()
    }

    private fun clearCovers() {
        val generation = loadGeneration
        Thread({
            library.filter { it.coverPath != null }.forEach { game ->
                val path = game.coverPath ?: return@forEach
                coverStore.delete(path)
                runCatching { repository.add(game.copy(coverPath = null)) }
            }
            reloadLibrary(generation = generation)
        }, "covers-clear").start()
    }

    /** Counts and booleans only: no device ids, paths, package names or titles. */
    private fun copyPrivacyReport(): Boolean {
        val snapshot = PrivacySnapshot(
            schemaVersion = prefs.schemaVersion,
            folderCount = folderStore.all().size,
            coverCount = coverCount(),
            recentCount = recentCount(),
            libraryCount = library.size,
            scansRecorded = prefs.scanCompleted,
            isHome = homeRoleActive,
            runnerInstalled = runnerInstalled(),
            usageAccess = usageAccess,
        )
        val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        if (clipboard == null) {
            showStatus(getString(R.string.report_failed))
            return false
        }
        val report = buildPrivacyReport(this, snapshot)
        return runCatching {
            clipboard.setPrimaryClip(ClipData.newPlainText(getString(R.string.report_title), report))
        }
            .onSuccess { showStatus(getString(R.string.report_copied)) }
            .onFailure { showStatus(getString(R.string.report_failed)) }
            .isSuccess
    }

    /** Called when the role picker or SAF picker returns; refresh before reacting. */
    private fun onHomeRoleResult() {
        homeRoleActive = isHomeRoleHeld()
        recheckOnboarding()
    }

    /** The next missing step, or null when everything is already in place. */
    private fun nextOnboardingStep(): OnboardingStep? = when {
        !prefs.welcomeSeen -> OnboardingStep.WELCOME
        !homeRoleActive -> OnboardingStep.HOME
        folderStore.all().let { trees ->
            trees.isEmpty() || trees.any { tree -> !folderStore.hasPermission(tree) }
        } -> OnboardingStep.FOLDER
        !prefs.scanCompleted -> OnboardingStep.SCAN
        // A scanned MV/MZ row is playable without a Butterscotch pin.
        !hasLaunchableGame() -> OnboardingStep.PIN
        else -> null
    }

    /** Recompute from live state; a finished setup is never left on screen. */
    private fun recheckOnboarding() {
        if (prefs.onboardingDone) {
            onboardingOpen = false
            return
        }
        val next = nextOnboardingStep()
        if (next == null) {
            finishOnboarding()
        } else {
            onboardingStep = next
            onboardingOpen = true
        }
    }

    private fun skipOnboarding() {
        prefs.onboardingDone = true
        onboardingOpen = false
    }

    private fun finishOnboarding() {
        prefs.onboardingDone = true
        onboardingOpen = false
    }

    private fun replaySetup() {
        settingsOpen = false
        prefs.onboardingDone = false
        prefs.welcomeSeen = false
        onboardingStep = OnboardingStep.WELCOME
        onboardingOpen = true
    }

    private fun openHomeSettings() {
        runCatching { startActivity(Intent(Settings.ACTION_HOME_SETTINGS)) }
            .onFailure { showStatus(getString(R.string.home_settings_hint)) }
    }

    private fun openUsageSettings() {
        runCatching { startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)) }
            .onFailure { showStatus(getString(R.string.usage_settings_hint)) }
    }

    override fun onDestroy() {
        uiHandler.removeCallbacksAndMessages(null)
        super.onDestroy()
    }

    private companion object {
        const val STATUS_TTL_MS = 8_000L
        const val KEY_DRAWER = "ui.drawer"
        const val KEY_SETTINGS = "ui.settings"
        const val KEY_ONBOARDING = "ui.onboarding"
        const val KEY_ONBOARDING_STEP = "ui.onboarding.step"
        const val KEY_DETAIL_GAME = "ui.detail.game"
        const val KEY_STATUS = "ui.status"
    }
}

/** [GameMakerRuntimeAdapter.launch] only needs the engine, never the game files. */
private fun runnerOnlyGame(title: String): Game =
    Game(id = "open-runner", title = title, folderPath = "", engine = Engine.GAMEMAKER_VM)
