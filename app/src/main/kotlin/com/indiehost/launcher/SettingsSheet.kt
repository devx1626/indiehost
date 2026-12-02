package com.indiehost.launcher

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog

/** A snapshot of the live facts a settings row can depend on. */
internal data class SettingsState(
    val schemaVersion: Int,
    val folderCount: Int,
    val folderRoots: List<FolderRoot>,
    val scanning: Boolean,
    val isHome: Boolean,
    val usageAccess: Boolean,
    val runnerInstalled: Boolean,
    val reducedMotion: Boolean,
    val coverCount: Int,
    val recentCount: Int,
    val libraryCount: Int,
    val scansRecorded: Boolean,
    val showRecents: Boolean,
    val showDataWinChecker: Boolean,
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
 * One settings surface, grouped by task. Rows that depend on a capability are
 * hidden or disabled instead of silently doing nothing (Cinnamon dependency
 * gating / COSMIC `toggler_maybe` pattern).
 */
@Composable
internal fun SettingsSheet(
    state: SettingsState,
    onDismiss: () -> Unit,
    onAddFolder: (Uri) -> Unit,
    onReconnectFolder: (Uri, Uri) -> Unit,
    onRescan: () -> Unit,
    onForgetFolders: () -> Unit,
    onHomeResult: () -> Unit,
    onHomeFallback: () -> Unit,
    onAllowUsage: () -> Unit,
    onOpenRunner: () -> Unit,
    onToggleRecents: (Boolean) -> Unit,
    onToggleChecker: (Boolean) -> Unit,
    onClearRecents: () -> Unit,
    onClearCovers: () -> Unit,
    onCopyReport: () -> Boolean,
    onReplaySetup: () -> Unit,
) {
    // Destructive rows ask twice; the value names the row awaiting confirmation.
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

    Dialog(onDismissRequest = onDismiss) {
        Column(
            Modifier
                .fillMaxWidth()
                .clip(PanelShape)
                .background(Indie.Panel)
                .border(1.dp, Indie.Edge, PanelShape)
                .verticalScroll(rememberScrollState())
                .padding(18.dp),
        ) {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    stringResource(R.string.settings_title),
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = onDismiss, modifier = Modifier.height(48.dp)) {
                    Text(stringResource(R.string.close), style = labelStyle(), color = Indie.Accent)
                }
            }
            // StateCard is private to HomeUi; a plain themed line keeps feedback
            // inside the sheet instead of behind it on the home screen.
            actionMessage?.let { message ->
                Spacer(Modifier.height(8.dp))
                Text(
                    message,
                    style = MaterialTheme.typography.bodySmall,
                    color = when (FeedbackPolicy.urgency(message)) {
                        FeedbackUrgency.QUIET -> Indie.TextMuted
                        FeedbackUrgency.INFO -> Indie.Accent
                        FeedbackUrgency.WARN -> Indie.Warning
                        FeedbackUrgency.BLOCKER -> MaterialTheme.colorScheme.error
                    },
                )
            }

            SectionLabel(stringResource(R.string.group_library))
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
                SettingRow(
                    title = stringResource(R.string.row_rescan),
                    detail = stringResource(R.string.rescan_hint),
                    actionLabel = stringResource(if (state.scanning) R.string.scanning_folders else R.string.row_rescan),
                    onAction = {
                        actionMessage = msgRescan
                        onRescan()
                    },
                    enabled = !state.scanning,
                )
                if (confirmAction == "forget") {
                    ConfirmPrompt(
                        stringResource(R.string.forget_confirm),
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
            SettingRow(
                title = stringResource(R.string.row_show_recents),
                detail = stringResource(R.string.show_recents_hint),
                checked = state.showRecents,
                onCheckedChange = { enabled ->
                    onToggleRecents(enabled)
                    actionMessage = msgSettingUpdated
                },
            )
            SettingRow(
                title = stringResource(R.string.row_show_checker),
                detail = stringResource(R.string.show_checker_hint),
                checked = state.showDataWinChecker,
                onCheckedChange = { enabled ->
                    onToggleChecker(enabled)
                    actionMessage = msgSettingUpdated
                },
            )

            SectionLabel(stringResource(R.string.group_system))
            SettingRow(
                title = stringResource(R.string.row_home_app),
                detail = stringResource(if (state.isHome) R.string.home_active else R.string.home_inactive),
                actionLabel = stringResource(R.string.row_choose_home),
                onAction = {
                    actionMessage = msgHomeRefreshed
                    requestHome()
                },
            )
            SettingRow(
                title = stringResource(R.string.row_usage_access),
                detail = stringResource(if (state.usageAccess) R.string.usage_on else R.string.usage_off),
                actionLabel = stringResource(R.string.allow_usage),
                onAction = {
                    actionMessage = msgUsageRefreshed
                    onAllowUsage()
                },
            )
            SettingRow(
                title = stringResource(R.string.row_runner),
                detail = stringResource(if (state.runnerInstalled) R.string.runner_installed else R.string.runner_missing),
                actionLabel = if (state.runnerInstalled) stringResource(R.string.row_open_runner) else null,
                onAction = {
                    actionMessage = msgRunnerOpened
                    onOpenRunner()
                },
            )
            if (!state.runnerInstalled) {
                Spacer(Modifier.height(6.dp))
                RunnerInstallHelp()
            }
            SettingRow(
                title = stringResource(R.string.row_reduced_motion),
                detail = stringResource(if (state.reducedMotion) R.string.reduced_motion_on else R.string.reduced_motion_off),
            )

            SectionLabel(stringResource(R.string.group_privacy))
            Text(
                stringResource(R.string.privacy_intro),
                style = MaterialTheme.typography.bodySmall,
                color = Indie.TextMuted,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                stringResource(R.string.privacy_folders, state.folderCount),
                style = MaterialTheme.typography.bodySmall,
            )
            Text(
                stringResource(R.string.privacy_covers, state.coverCount),
                style = MaterialTheme.typography.bodySmall,
            )
            Text(
                stringResource(R.string.privacy_recents, state.recentCount),
                style = MaterialTheme.typography.bodySmall,
            )
            Text(
                stringResource(R.string.privacy_library, state.libraryCount),
                style = MaterialTheme.typography.bodySmall,
            )
            Text(
                stringResource(if (state.scansRecorded) R.string.privacy_scans_yes else R.string.privacy_scans_no),
                style = MaterialTheme.typography.bodySmall,
            )
            Spacer(Modifier.height(10.dp))
            SettingRow(
                title = stringResource(R.string.row_copy_report),
                actionLabel = stringResource(R.string.row_copy),
                onAction = {
                    actionMessage = if (onCopyReport()) msgReportCopied else msgReportFailed
                },
            )
            if (state.recentCount > 0) {
                if (confirmAction == "clear_recents") {
                    ConfirmPrompt(
                        stringResource(R.string.clear_recents_confirm),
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
                if (confirmAction == "clear_covers") {
                    ConfirmPrompt(
                        stringResource(R.string.clear_covers_confirm),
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
            if (confirmAction == "replay") {
                ConfirmPrompt(
                    stringResource(R.string.replay_confirm),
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

/** Shared two-step confirmation for destructive settings rows. */
@Composable
private fun ConfirmPrompt(
    message: String,
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
) {
    Text(message, style = MaterialTheme.typography.bodySmall, color = Indie.Warning)
    Spacer(Modifier.height(6.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlineButton(stringResource(R.string.confirm), onConfirm, Modifier.weight(1f))
        OutlineButton(stringResource(R.string.cancel), onCancel, Modifier.weight(1f))
    }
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
            .heightIn(min = 48.dp)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            if (detail != null) {
                Spacer(Modifier.height(2.dp))
                Text(detail, style = MaterialTheme.typography.bodySmall, color = Indie.TextMuted)
            }
        }
        Spacer(Modifier.width(10.dp))
        when {
            checked != null -> Switch(
                checked = checked,
                onCheckedChange = null,
                enabled = enabled,
                modifier = Modifier.clearAndSetSemantics {},
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Indie.Accent,
                    checkedTrackColor = Indie.AccentDeep,
                ),
            )

            actionLabel != null -> TextButton(
                onClick = { onAction?.invoke() },
                enabled = enabled,
                modifier = Modifier.height(48.dp),
            ) {
                Text(
                    actionLabel,
                    style = labelStyle(),
                    color = if (enabled) Indie.Accent else Indie.disabled(),
                )
            }
        }
    }
}
