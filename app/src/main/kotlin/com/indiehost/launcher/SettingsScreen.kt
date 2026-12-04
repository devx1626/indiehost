package com.indiehost.launcher

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp

/** A snapshot of the live facts a settings row can depend on. */
internal data class SettingsState(
    val schemaVersion: Int,
    val folderCount: Int,
    val folderRoots: List<FolderRoot>,
    val scanning: Boolean,
    val scanMessage: String,
    val isHome: Boolean,
    val usageAccess: Boolean,
    val runnerInstalled: Boolean,
    val reducedMotion: Boolean,
    val coverCount: Int,
    val recentCount: Int,
    val libraryCount: Int,
    val scansRecorded: Boolean,
    val showRecents: Boolean,
)

/** Counts and booleans only: safe to copy anywhere without leaking local data. */
internal data class PrivacySnapshot(
    val schemaVersion: Int,
    val folderCount: Int,
    val coverCount: Int,
    val recentCount: Int,
    val libraryCount: Int,
    val scansRecorded: Boolean,
    val isHome: Boolean,
    val runnerInstalled: Boolean,
    val usageAccess: Boolean,
)

/**
 * No identifiers, no file paths, no game titles: just what is stored, how long
 * it is kept, and which local capabilities are active.
 */
internal fun buildPrivacyReport(context: Context, snapshot: PrivacySnapshot): String {
    val yes = context.getString(R.string.yes)
    val no = context.getString(R.string.no)
    fun flag(value: Boolean) = if (value) yes else no
    return buildString {
        appendLine(context.getString(R.string.report_header))
        appendLine(context.getString(R.string.report_no_upload))
        appendLine(context.getString(R.string.report_schema, snapshot.schemaVersion))
        appendLine(context.getString(R.string.report_folders, snapshot.folderCount))
        appendLine(context.getString(R.string.report_covers, snapshot.coverCount))
        appendLine(context.getString(R.string.report_recents, snapshot.recentCount))
        appendLine(context.getString(R.string.report_library, snapshot.libraryCount))
        appendLine(context.getString(R.string.report_scan, flag(snapshot.scansRecorded)))
        appendLine(context.getString(R.string.report_home, flag(snapshot.isHome)))
        appendLine(context.getString(R.string.report_runner, flag(snapshot.runnerInstalled)))
        appendLine(context.getString(R.string.report_usage, flag(snapshot.usageAccess)))
        appendLine(context.getString(R.string.report_footer))
    }.trimEnd()
}

/**
 * Full-screen Settings inside the shell. The dock stays visible so Settings is
 * a real destination, and the top panel's back arrow returns to the screen it
 * was opened from. Rows that depend on a capability are hidden or disabled
 * instead of silently doing nothing.
 */
@Composable
internal fun SettingsScreen(
    state: SettingsState,
    onAddFolder: (Uri) -> Unit,
    onReconnectFolder: (Uri, Uri) -> Unit,
    onRescan: () -> Unit,
    onForgetFolders: () -> Unit,
    onHomeResult: () -> Unit,
    onHomeFallback: () -> Unit,
    onAllowUsage: () -> Unit,
    onOpenRunner: () -> Unit,
    onToggleRecents: (Boolean) -> Unit,
    onClearRecents: () -> Unit,
    onClearCovers: () -> Unit,
    onCopyReport: () -> Boolean,
    onReplaySetup: () -> Unit,
) {
    val context = LocalContext.current
    var confirmAction by remember { mutableStateOf<String?>(null) }
    var actionMessage by remember { mutableStateOf<String?>(null) }
    var reconnectUri by remember { mutableStateOf<String?>(null) }

    // Hoist every string out of lambdas: callbacks are not @Composable.
    val msgFolderPick = stringResource(R.string.folder_pick_hint)
    val msgFolderReconnected = stringResource(R.string.folder_reconnected)
    val msgRescan = stringResource(R.string.rescan_started)
    val msgFoldersForgotten = stringResource(R.string.folders_forgotten)
    val msgSettingUpdated = stringResource(R.string.setting_updated)
    val msgHomeRefreshed = stringResource(R.string.home_status_refreshed)
    val msgUsageRefreshed = stringResource(R.string.usage_status_refreshed)
    val msgRunnerOpened = stringResource(R.string.opened_runner)
    val msgReportCopied = stringResource(R.string.report_copied)
    val msgReportFailed = stringResource(R.string.report_failed)
    val msgRecentsCleared = stringResource(R.string.recents_cleared)
    val msgCoversCleared = stringResource(R.string.covers_cleared)
    val msgReplayStarted = stringResource(R.string.replay_started)
    val msgFolderReconnectPick = stringResource(R.string.folder_reconnect_pick)
    val folderAccessOk = stringResource(R.string.folder_access_ok)
    val folderAccessLost = stringResource(R.string.folder_permission_lost)
    val reconnectLabel = stringResource(R.string.reconnect_folder)
    val version = remember(context) {
        runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
        }.getOrNull().orEmpty()
    }

    val folderPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) onAddFolder(uri)
    }
    val reconnectPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        val old = reconnectUri
        reconnectUri = null
        if (uri != null && old != null) {
            actionMessage = msgFolderReconnected
            onReconnectFolder(Uri.parse(old), uri)
        }
    }
    val requestHome = rememberHomeRoleRequester(onHomeResult, onHomeFallback)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = DockContentPadding,
        verticalArrangement = Arrangement.spacedBy(SectionSpacing),
    ) {
        actionMessage?.let { message ->
            item {
                StateCard(
                    title = message,
                    urgency = FeedbackPolicy.urgency(message),
                )
            }
        }

        item {
            SettingsCard(stringResource(R.string.group_library)) {
                SettingRow(
                    title = stringResource(R.string.row_games_folders),
                    detail = if (state.folderCount == 0) {
                        stringResource(R.string.folders_none)
                    } else {
                        stringResource(R.string.folders_count, state.folderCount)
                    },
                    actionLabel = stringResource(R.string.row_add_folder),
                    onAction = {
                        actionMessage = msgFolderPick
                        folderPicker.launch(null)
                    },
                )
                state.folderRoots.forEach { root ->
                    Hairline()
                    SettingRow(
                        title = root.label,
                        detail = if (root.granted) folderAccessOk else folderAccessLost,
                        actionLabel = if (root.granted) null else reconnectLabel,
                        onAction = {
                            reconnectUri = root.uri
                            actionMessage = msgFolderReconnectPick
                            reconnectPicker.launch(null)
                        },
                        enabled = !state.scanning,
                    )
                }
                if (state.folderCount > 0) {
                    Hairline()
                    SettingRow(
                        title = stringResource(R.string.row_rescan),
                        detail = if (state.scanning && state.scanMessage.isNotBlank()) {
                            state.scanMessage
                        } else {
                            stringResource(R.string.rescan_hint)
                        },
                        actionLabel = stringResource(
                            if (state.scanning) R.string.scanning_folders else R.string.row_rescan,
                        ),
                        onAction = {
                            actionMessage = msgRescan
                            onRescan()
                        },
                        enabled = !state.scanning,
                    )
                    Hairline()
                    if (confirmAction == "forget") {
                        ConfirmPrompt(
                            message = stringResource(R.string.forget_confirm),
                            onConfirm = {
                                confirmAction = null
                                actionMessage = msgFoldersForgotten
                                onForgetFolders()
                            },
                            onCancel = { confirmAction = null },
                        )
                    } else {
                        SettingRow(
                            title = stringResource(R.string.row_forget_folders),
                            actionLabel = stringResource(R.string.row_forget),
                            onAction = { confirmAction = "forget" },
                            enabled = !state.scanning,
                        )
                    }
                }
                Hairline()
                SettingRow(
                    title = stringResource(R.string.row_show_recents),
                    detail = stringResource(R.string.show_recents_hint),
                    checked = state.showRecents,
                    onCheckedChange = { enabled ->
                        onToggleRecents(enabled)
                        actionMessage = msgSettingUpdated
                    },
                )
                Hairline()
                SettingRow(
                    title = stringResource(R.string.row_runner),
                    detail = stringResource(
                        if (state.runnerInstalled) R.string.runner_installed else R.string.runner_missing,
                    ),
                    actionLabel = if (state.runnerInstalled) {
                        stringResource(R.string.row_open_runner)
                    } else {
                        null
                    },
                    onAction = {
                        actionMessage = msgRunnerOpened
                        onOpenRunner()
                    },
                )
                if (!state.runnerInstalled) {
                    RunnerInstallHelp()
                }
                Hairline()
                DataWinChecker()
            }
        }

        item {
            SettingsCard(stringResource(R.string.group_system)) {
                SettingRow(
                    title = stringResource(R.string.row_home_app),
                    detail = stringResource(
                        if (state.isHome) R.string.home_active else R.string.home_inactive,
                    ),
                    actionLabel = stringResource(R.string.row_choose_home),
                    onAction = {
                        actionMessage = msgHomeRefreshed
                        requestHome()
                    },
                )
                Hairline()
                SettingRow(
                    title = stringResource(R.string.row_usage_access),
                    detail = stringResource(
                        if (state.usageAccess) R.string.usage_on else R.string.usage_off,
                    ),
                    actionLabel = stringResource(R.string.allow_usage),
                    onAction = {
                        actionMessage = msgUsageRefreshed
                        onAllowUsage()
                    },
                )
                Hairline()
                SettingRow(
                    title = stringResource(R.string.row_reduced_motion),
                    detail = stringResource(
                        if (state.reducedMotion) {
                            R.string.reduced_motion_on
                        } else {
                            R.string.reduced_motion_off
                        },
                    ),
                )
            }
        }

        item {
            SettingsCard(stringResource(R.string.group_privacy)) {
                Text(
                    stringResource(R.string.privacy_intro),
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                )
                Hairline()
                PrivacyLine(stringResource(R.string.privacy_folders, state.folderCount))
                PrivacyLine(stringResource(R.string.privacy_covers, state.coverCount))
                PrivacyLine(stringResource(R.string.privacy_recents, state.recentCount))
                PrivacyLine(stringResource(R.string.privacy_library, state.libraryCount))
                PrivacyLine(
                    stringResource(
                        if (state.scansRecorded) R.string.privacy_scans_yes
                        else R.string.privacy_scans_no,
                    ),
                )
                Hairline()
                SettingRow(
                    title = stringResource(R.string.row_copy_report),
                    actionLabel = stringResource(R.string.row_copy),
                    onAction = {
                        actionMessage = if (onCopyReport()) msgReportCopied else msgReportFailed
                    },
                )
                if (state.recentCount > 0) {
                    Hairline()
                    if (confirmAction == "clear_recents") {
                        ConfirmPrompt(
                            message = stringResource(R.string.clear_recents_confirm),
                            onConfirm = {
                                confirmAction = null
                                actionMessage = msgRecentsCleared
                                onClearRecents()
                            },
                            onCancel = { confirmAction = null },
                        )
                    } else {
                        SettingRow(
                            title = stringResource(R.string.row_clear_recents),
                            actionLabel = stringResource(R.string.row_clear),
                            onAction = { confirmAction = "clear_recents" },
                        )
                    }
                }
                if (state.coverCount > 0) {
                    Hairline()
                    if (confirmAction == "clear_covers") {
                        ConfirmPrompt(
                            message = stringResource(R.string.clear_covers_confirm),
                            onConfirm = {
                                confirmAction = null
                                actionMessage = msgCoversCleared
                                onClearCovers()
                            },
                            onCancel = { confirmAction = null },
                        )
                    } else {
                        SettingRow(
                            title = stringResource(R.string.row_clear_covers),
                            actionLabel = stringResource(R.string.row_clear),
                            onAction = { confirmAction = "clear_covers" },
                        )
                    }
                }
            }
        }

        item {
            SettingsCard(stringResource(R.string.group_about)) {
                SettingRow(
                    title = stringResource(R.string.row_version),
                    detail = version,
                )
                Hairline()
                Text(
                    stringResource(R.string.about_text),
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                )
                Hairline()
                if (confirmAction == "replay") {
                    ConfirmPrompt(
                        message = stringResource(R.string.replay_confirm),
                        onConfirm = {
                            confirmAction = null
                            actionMessage = msgReplayStarted
                            onReplaySetup()
                        },
                        onCancel = { confirmAction = null },
                    )
                } else {
                    SettingRow(
                        title = stringResource(R.string.row_replay_setup),
                        actionLabel = stringResource(R.string.row_replay),
                        onAction = { confirmAction = "replay" },
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsCard(
    title: String,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(PanelShape)
            .background(Indie.Surface)
            .border(1.dp, Indie.Hairline, PanelShape),
    ) {
        Text(
            title,
            style = MaterialTheme.typography.titleSmall,
            color = Indie.TextSecondary,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 4.dp),
        )
        content()
        Spacer(Modifier.height(6.dp))
    }
}

@Composable
private fun PrivacyLine(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.bodySmall,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
    )
}

/** A row is either a switch or a single text action, never both. */
@Composable
private fun SettingRow(
    title: String,
    detail: String? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    enabled: Boolean = true,
    checked: Boolean? = null,
    onCheckedChange: ((Boolean) -> Unit)? = null,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .then(
                if (checked != null) {
                    // One TalkBack node: the row owns the switch action, role and state.
                    Modifier.toggleable(
                        value = checked,
                        enabled = enabled,
                        role = Role.Switch,
                        onValueChange = { onCheckedChange?.invoke(it) },
                    )
                } else {
                    Modifier
                },
            )
            .heightIn(min = 56.dp)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            if (detail != null) {
                Spacer(Modifier.height(1.dp))
                Text(detail, style = MaterialTheme.typography.bodySmall)
            }
        }
        Spacer(Modifier.width(8.dp))
        when {
            checked != null -> Switch(
                checked = checked,
                onCheckedChange = null,
                enabled = enabled,
                modifier = Modifier.clearAndSetSemantics {},
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Indie.OnAccent,
                    checkedTrackColor = Indie.Accent,
                    uncheckedThumbColor = Indie.TextMuted,
                    uncheckedTrackColor = Indie.High,
                    uncheckedBorderColor = Indie.Hairline,
                ),
            )

            actionLabel != null -> TextAction(
                text = actionLabel,
                onClick = { onAction?.invoke() },
                enabled = enabled,
            )
        }
    }
}

/** Shared two-step confirmation for destructive settings rows. */
@Composable
private fun ConfirmPrompt(
    message: String,
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
) {
    Column(Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
        Text(message, style = MaterialTheme.typography.bodySmall, color = Indie.Warning)
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlineButton(stringResource(R.string.confirm), onConfirm, Modifier.weight(1f))
            OutlineButton(stringResource(R.string.cancel), onCancel, Modifier.weight(1f))
        }
    }
}
