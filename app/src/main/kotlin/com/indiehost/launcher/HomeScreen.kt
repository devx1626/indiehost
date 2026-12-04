package com.indiehost.launcher

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.indiehost.runtimes.RunnerShortcut

/**
 * Home is a launch surface, not a store page: one compact Continue card, the
 * recent apps row and a three-row preview of the library. Tools and folders
 * live in Settings and Library.
 */
@Composable
internal fun HomeScreen(
    items: List<LibraryItem>,
    games: List<RunnerShortcut>,
    recents: List<LauncherApp>,
    loadingApps: Boolean,
    usageAccess: Boolean,
    status: String,
    covers: Map<String, ImageBitmap>,
    scanning: Boolean,
    scanMessage: String,
    showRecents: Boolean,
    canListGames: Boolean,
    onAddFolder: (Uri) -> Unit,
    onLaunchItem: (LibraryItem) -> Unit,
    onOpenLibrary: () -> Unit,
    onSelectGame: (String) -> Unit,
    onLaunchApp: (LauncherApp) -> Unit,
    onChooseHomeApp: () -> Unit,
    onAllowUsage: () -> Unit,
) {
    val folderPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) onAddFolder(uri)
    }
    val pinsById = remember(games) { games.associateBy { it.id } }
    val continueItem = items.firstOrNull { it.launchable } ?: items.firstOrNull()
    val preview = items.take(3)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = DockContentPadding,
        verticalArrangement = Arrangement.spacedBy(SectionSpacing),
    ) {
        item {
            ContinueCard(
                item = continueItem,
                cover = continueItem?.game?.id?.let { covers[it] },
                canListGames = canListGames,
                onPlay = { continueItem?.let(onLaunchItem) },
                onAddFolder = { folderPicker.launch(null) },
                onOpenLibrary = onOpenLibrary,
                onChooseHomeApp = onChooseHomeApp,
            )
        }

        if (showRecents) {
            item {
                Column {
                    SectionHeader(stringResource(R.string.section_recent))
                    Spacer(Modifier.height(4.dp))
                    RecentsRow(
                        recents = recents,
                        loading = loadingApps,
                        usageAccess = usageAccess,
                        onLaunchApp = onLaunchApp,
                        onAllowUsage = onAllowUsage,
                    )
                }
            }
        }

        item {
            SectionHeader(
                title = stringResource(R.string.section_library),
                count = items.size.takeIf { it > 0 },
                actionLabel = stringResource(R.string.view_all),
                onAction = onOpenLibrary,
            )
        }

        when {
            items.isEmpty() && !canListGames -> item {
                StateCard(
                    title = stringResource(R.string.not_home),
                    detail = stringResource(R.string.hint_home_access),
                    actionLabel = stringResource(R.string.choose_home),
                    onAction = onChooseHomeApp,
                    urgency = FeedbackUrgency.WARN,
                )
            }

            items.isEmpty() -> item {
                StateCard(
                    title = stringResource(R.string.library_empty),
                    detail = stringResource(R.string.no_games),
                    actionLabel = stringResource(R.string.add_folder),
                    onAction = { folderPicker.launch(null) },
                )
            }

            else -> items(preview, key = { it.key }) { item ->
                val pin = item.shortcutId?.let { pinsById[it] }
                GameRow(
                    item = item,
                    icon = pin?.icon,
                    cover = item.game?.id?.let { covers[it] },
                    subtitle = librarySubtitle(item),
                    onClick = {
                        val game = item.game
                        if (game != null) onSelectGame(game.id) else onLaunchItem(item)
                    },
                    onPlay = { onLaunchItem(item) },
                )
            }
        }

        if (scanMessage.isNotEmpty()) {
            item {
                val urgency = FeedbackPolicy.urgency(scanMessage)
                val showRetry = urgency.ordinal >= FeedbackUrgency.WARN.ordinal
                StateCard(
                    title = scanMessage,
                    progress = scanning,
                    urgency = urgency,
                    actionLabel = if (showRetry) stringResource(R.string.retry) else null,
                    onAction = if (showRetry) ({ folderPicker.launch(null) }) else null,
                )
            }
        }

        if (status.isNotEmpty()) {
            item {
                StateCard(
                    title = status,
                    urgency = FeedbackPolicy.urgency(status),
                )
            }
        }
    }
}

@Composable
private fun ContinueCard(
    item: LibraryItem?,
    cover: ImageBitmap?,
    canListGames: Boolean,
    onPlay: () -> Unit,
    onAddFolder: () -> Unit,
    onOpenLibrary: () -> Unit,
    onChooseHomeApp: () -> Unit,
) {
    Panel {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (item != null) {
                GameArt(
                    item = item,
                    cover = cover,
                    icon = null,
                    size = 64.dp,
                    corner = 10.dp,
                )
            } else {
                Box(
                    Modifier
                        .size(64.dp)
                        .clip(CardShape)
                        .background(Indie.Raised),
                    contentAlignment = Alignment.Center,
                ) {
                    BrandMark(Modifier.size(32.dp))
                }
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    when {
                        item != null -> stringResource(R.string.continue_playing)
                        canListGames -> stringResource(R.string.get_started)
                        else -> stringResource(R.string.needs_setup)
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = Indie.Accent,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    when {
                        item != null -> item.title
                        canListGames -> stringResource(R.string.library_empty)
                        else -> stringResource(R.string.make_home)
                    },
                    style = MaterialTheme.typography.headlineSmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    when {
                        item != null -> librarySubtitle(item)
                        canListGames -> stringResource(R.string.hint_pin)
                        else -> stringResource(R.string.hint_home_access)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        when {
            item != null && item.launchable -> AccentButton(
                stringResource(R.string.play),
                onPlay,
                Modifier.fillMaxWidth(),
            )

            item != null -> OutlineButton(
                stringResource(R.string.open_library),
                onOpenLibrary,
                Modifier.fillMaxWidth(),
            )

            canListGames -> AccentButton(
                stringResource(R.string.add_folder),
                onAddFolder,
                Modifier.fillMaxWidth(),
            )

            else -> AccentButton(
                stringResource(R.string.choose_home),
                onChooseHomeApp,
                Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun RecentsRow(
    recents: List<LauncherApp>,
    loading: Boolean,
    usageAccess: Boolean,
    onLaunchApp: (LauncherApp) -> Unit,
    onAllowUsage: () -> Unit,
) {
    when {
        recents.isNotEmpty() -> Column {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 0.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                items(recents, key = { it.packageName }) { app ->
                    RecentTile(app = app, onClick = { onLaunchApp(app) })
                }
            }
            Spacer(Modifier.height(4.dp))
            Text(
                stringResource(R.string.recents_privacy),
                style = MaterialTheme.typography.labelSmall,
                color = Indie.TextMuted,
            )
        }

        loading -> Row(verticalAlignment = Alignment.CenterVertically) {
            CircularProgressIndicator(
                Modifier.size(16.dp),
                color = Indie.Accent,
                strokeWidth = 2.dp,
            )
            Spacer(Modifier.width(10.dp))
            Text(
                stringResource(R.string.loading_apps),
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
        }

        !usageAccess -> Column {
            Text(
                stringResource(R.string.usage_access_explanation),
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
            TextAction(stringResource(R.string.allow_usage), onAllowUsage)
        }

        else -> Text(
            stringResource(R.string.no_recent),
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
    }
}

@Composable
private fun RecentTile(app: LauncherApp, onClick: () -> Unit) {
    Column(
        Modifier
            .width(72.dp)
            .clip(ChipShape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        AppIcon(app, size = 48.dp, corner = 8.dp)
        Spacer(Modifier.height(4.dp))
        Box(Modifier.heightIn(min = 28.dp), contentAlignment = Alignment.TopCenter) {
            Text(
                app.label,
                fontSize = 11.sp,
                color = Indie.TextSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
        }
    }
}
