package com.indiehost.launcher

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.indiehost.detect.Engine
import com.indiehost.library.Game
import com.indiehost.runtimes.RunnerShortcut

/**
 * Resolves the selected id against the merged library and shows the detail
 * dialog. Keeping this host at the shell level means Home, Library and Apps
 * all open the same dialog and close it the same way.
 */
@Composable
internal fun GameDetailHost(
    items: List<LibraryItem>,
    games: List<RunnerShortcut>,
    library: List<Game>,
    covers: Map<String, ImageBitmap>,
    detailGameId: String?,
    onDismiss: () -> Unit,
    onLaunchItem: (LibraryItem) -> Unit,
    onLinkPin: (Game, String?) -> Unit,
    onPickCover: (Game, Uri) -> Unit,
    onRemoveCover: (Game) -> Unit,
    onRemoveGame: (Game) -> Unit,
) {
    val selected = detailGameId?.let { id -> items.firstOrNull { it.game?.id == id } } ?: return
    val game = selected.game
    val pinsById = remember(games) { games.associateBy { it.id } }
    val availablePins = if (game != null) {
        games.filter { pin ->
            library.none { it.linkedShortcutId == pin.id && it.id != game.id }
        }
    } else {
        emptyList()
    }

    GameDetailDialog(
        item = selected,
        cover = game?.id?.let { covers[it] },
        linkedPinTitle = selected.shortcutId?.let { pinsById[it]?.title },
        availablePins = availablePins,
        onDismiss = onDismiss,
        onLaunch = {
            onLaunchItem(selected)
            onDismiss()
        },
        onLink = { pinId -> game?.let { onLinkPin(it, pinId) } },
        onPickCover = { uri -> game?.let { onPickCover(it, uri) } },
        onRemoveCover = { game?.let(onRemoveCover) },
        onRemove = {
            game?.let(onRemoveGame)
            onDismiss()
        },
    )
}

@Composable
private fun GameDetailDialog(
    item: LibraryItem,
    cover: ImageBitmap?,
    linkedPinTitle: String?,
    availablePins: List<RunnerShortcut>,
    onDismiss: () -> Unit,
    onLaunch: () -> Unit,
    onLink: (String?) -> Unit,
    onPickCover: (Uri) -> Unit,
    onRemoveCover: () -> Unit,
    onRemove: () -> Unit,
) {
    val coverPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) onPickCover(uri)
    }
    var confirmRemove by remember(item.key) { mutableStateOf(false) }
    val primaryFocus = remember { FocusRequester() }
    LaunchedEffect(item.key) {
        // Always give TalkBack a target: Play when launchable, the title otherwise.
        runCatching { primaryFocus.requestFocus() }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .widthIn(max = 480.dp)
                    .clip(PanelShape)
                    .background(Indie.Surface)
                    .border(1.dp, Indie.Hairline, PanelShape)
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
            ) {
                if (cover != null) {
                    Image(
                        bitmap = cover,
                        contentDescription = null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(160.dp)
                            .clip(CardShape),
                        contentScale = ContentScale.Crop,
                    )
                    Spacer(Modifier.height(12.dp))
                }

                Text(
                    item.title,
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = if (item.launchable) Modifier else Modifier.focusRequester(primaryFocus),
                )
                Spacer(Modifier.height(10.dp))

                item.game?.let { game ->
                    Text(
                        stringResource(R.string.game_engine, game.engine.displayName),
                        style = MaterialTheme.typography.bodySmall,
                    )
                    game.wadVersion?.let {
                        Text(
                            stringResource(R.string.game_wad, it),
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                    if (game.folderPath.isNotBlank()) {
                        Text(
                            stringResource(R.string.game_location, game.folderPath),
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlineButton(
                            stringResource(
                                if (game.coverPath == null) {
                                    R.string.choose_cover
                                } else {
                                    R.string.replace_cover
                                },
                            ),
                            { coverPicker.launch(arrayOf("image/*")) },
                            Modifier.weight(1f),
                        )
                        if (game.coverPath != null) {
                            OutlineButton(
                                stringResource(R.string.remove_cover),
                                onRemoveCover,
                                Modifier.weight(1f),
                            )
                        }
                    }
                }

                item.reason?.let {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        librarySubtitle(item),
                        style = MaterialTheme.typography.bodySmall,
                        color = toneFor(item.reason),
                    )
                }

                Spacer(Modifier.height(12.dp))
                if (item.launchable) {
                    AccentButton(
                        stringResource(R.string.play),
                        onLaunch,
                        Modifier
                            .fillMaxWidth()
                            .focusRequester(primaryFocus),
                    )
                    Spacer(Modifier.height(10.dp))
                }

                if (item.game?.engine == Engine.GAMEMAKER_VM) {
                    Text(
                        stringResource(R.string.link_pin_hint),
                        style = MaterialTheme.typography.bodySmall,
                    )
                    Spacer(Modifier.height(4.dp))
                    when {
                        linkedPinTitle != null -> {
                            Text(
                                stringResource(R.string.pin_linked, linkedPinTitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = Indie.Accent,
                            )
                            TextAction(stringResource(R.string.unlink), { onLink(null) })
                        }

                        availablePins.isEmpty() -> Text(
                            stringResource(R.string.no_pins_to_link),
                            style = MaterialTheme.typography.bodySmall,
                        )

                        else -> availablePins.forEach { pin ->
                            TextButton(
                                onClick = { onLink(pin.id) },
                                modifier = Modifier.height(48.dp),
                            ) {
                                Text(
                                    pin.title,
                                    color = Indie.Accent,
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                }

                if (confirmRemove) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        stringResource(R.string.remove_confirm),
                        style = MaterialTheme.typography.bodySmall,
                        color = Indie.TextMuted,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlineButton(
                            stringResource(R.string.confirm),
                            { confirmRemove = false; onRemove() },
                            Modifier.weight(1f),
                        )
                        OutlineButton(
                            stringResource(R.string.cancel),
                            { confirmRemove = false },
                            Modifier.weight(1f),
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlineButton(
                        stringResource(R.string.remove),
                        { confirmRemove = true },
                        Modifier.weight(1f),
                    )
                    OutlineButton(stringResource(R.string.close), onDismiss, Modifier.weight(1f))
                }
            }
        }
    }
}
