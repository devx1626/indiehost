package com.indiehost.launcher

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.indiehost.runtimes.RunnerShortcut

/**
 * The full library: search, readiness groups, lost-folder recovery and the
 * path into Settings for folder management. The Home screen shows only the
 * first three rows; this is where every row and every blocker lives.
 */
@Composable
internal fun LibraryScreen(
    items: List<LibraryItem>,
    games: List<RunnerShortcut>,
    covers: Map<String, ImageBitmap>,
    folderRoots: List<FolderRoot>,
    scanning: Boolean,
    scanMessage: String,
    onAddFolder: (Uri) -> Unit,
    onReconnectFolder: (Uri, Uri) -> Unit,
    onLaunchItem: (LibraryItem) -> Unit,
    onSelectGame: (String) -> Unit,
    onOpenSettings: () -> Unit,
    initialQuery: String = "",
) {
    var query by rememberSaveable { mutableStateOf(initialQuery) }
    var reconnectTarget by rememberSaveable { mutableStateOf<String?>(null) }

    val folderPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) onAddFolder(uri)
    }
    val reconnectPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        val old = reconnectTarget
        reconnectTarget = null
        if (uri != null && old != null) onReconnectFolder(Uri.parse(old), uri)
    }

    val pinsById = remember(games) { games.associateBy { it.id } }
    val sections = remember(items, query) { librarySections(items, query) }
    val lostFolders = folderRoots.filter { !it.granted }
    val noMatches = items.isNotEmpty() && sections.isEmpty() && query.isNotBlank()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = DockContentPadding,
        verticalArrangement = Arrangement.spacedBy(GroupSpacing),
    ) {
        item {
            SearchField(
                value = query,
                onValueChange = { query = it },
                placeholder = stringResource(R.string.search_library),
            )
        }

        if (lostFolders.isNotEmpty()) {
            items(lostFolders, key = { "lost:${it.uri}" }) { root ->
                LostFolderCard(
                    root = root,
                    onReconnect = {
                        reconnectTarget = root.uri
                        reconnectPicker.launch(null)
                    },
                )
            }
        }

        when {
            items.isEmpty() -> item {
                StateCard(
                    title = stringResource(R.string.library_empty),
                    detail = stringResource(R.string.no_games),
                    actionLabel = stringResource(R.string.add_folder),
                    onAction = { folderPicker.launch(null) },
                )
            }

            noMatches -> item {
                StateCard(
                    title = stringResource(R.string.no_library_matches, query),
                    detail = stringResource(R.string.search_hint),
                    actionLabel = stringResource(R.string.clear_search),
                    onAction = { query = "" },
                )
            }

            else -> sections.forEach { section ->
                item(key = "header:${section.group}") {
                    Spacer(Modifier.height(8.dp))
                    SectionHeader(
                        title = groupTitle(section.group),
                        count = section.items.size,
                    )
                }
                items(section.items, key = { it.key }) { item ->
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
        }

        if (scanMessage.isNotEmpty()) {
            item {
                val urgency = FeedbackPolicy.urgency(scanMessage)
                StateCard(
                    title = scanMessage,
                    progress = scanning,
                    urgency = urgency,
                )
            }
        }

        item {
            Spacer(Modifier.height(8.dp))
            OutlineButton(
                stringResource(R.string.manage_folders),
                onOpenSettings,
                Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun groupTitle(group: LibraryGroup): String = stringResource(
    when (group) {
        LibraryGroup.READY -> R.string.ready_to_play
        LibraryGroup.SETUP -> R.string.needs_setup
        LibraryGroup.UNAVAILABLE -> R.string.unavailable
    },
)
