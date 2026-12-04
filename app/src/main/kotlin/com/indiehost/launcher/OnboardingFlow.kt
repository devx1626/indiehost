package com.indiehost.launcher

import android.app.role.RoleManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import android.os.Build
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.indiehost.runtimes.GameMakerRuntimeAdapter

/**
 * The five first-run steps. Each step is derived from live state rather than
 * stored as a position, so resuming after a Settings round trip lands on the
 * next thing that is actually missing.
 */
internal enum class OnboardingStep(
    val titleRes: Int,
    val helpRes: Int,
    val actionRes: Int,
) {
    WELCOME(R.string.welcome_title, R.string.welcome_help, R.string.get_started),
    HOME(R.string.home_title, R.string.home_help, R.string.home_action),
    FOLDER(R.string.folder_title, R.string.folder_help, R.string.folder_action),
    SCAN(R.string.scan_title, R.string.scan_help, R.string.scan_action),
    PIN(R.string.pin_title, R.string.pin_help, R.string.pin_action);

    /** Back walks the script; it never deletes progress or blocks the home screen. */
    fun previous(): OnboardingStep? = entries.getOrNull(ordinal - 1)
}

/**
 * Asks the system to make us the default home app on API 29+, with the older
 * Settings screen as a fallback. The result is re-checked by the caller on
 * return; nothing here holds the home screen hostage while the picker is open.
 */
@Composable
internal fun rememberHomeRoleRequester(
    onResult: () -> Unit,
    onFallback: () -> Unit,
): () -> Unit {
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        onResult()
    }
    return {
        var handled = false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val manager = context.getSystemService(Context.ROLE_SERVICE) as? RoleManager
            if (manager != null) {
                runCatching { launcher.launch(manager.createRequestRoleIntent(RoleManager.ROLE_HOME)) }
                handled = true
            }
        }
        if (!handled) onFallback()
    }
}

/**
 * A dismissible first-run card. Skip and system Back both mark setup as done;
 * the home screen is never gated behind completing every step.
 */
@Composable
internal fun OnboardingDialog(
    step: OnboardingStep,
    hasLaunchable: Boolean,
    runnerInstalled: Boolean,
    onWelcomeContinue: () -> Unit,
    onStepResult: () -> Unit,
    onGrantFolder: (Uri) -> Unit,
    onScan: () -> Unit,
    onOpenRunner: () -> Unit,
    onFinish: () -> Unit,
    onHomeFallback: () -> Unit,
    onSkip: () -> Unit,
    onBack: () -> Unit,
) {
    val requestHome = rememberHomeRoleRequester(onStepResult, onHomeFallback)
    val folderPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) onGrantFolder(uri) else onStepResult()
    }

    val title = stringResource(step.titleRes)
    val help = if (step == OnboardingStep.PIN && !runnerInstalled) {
        stringResource(R.string.pin_missing_runner)
    } else {
        stringResource(step.helpRes)
    }
    // Any launchable row (pin or scanned game) finishes setup, not just pins.
    val finishing = step == OnboardingStep.PIN && hasLaunchable
    val actionLabel = if (finishing) stringResource(R.string.pin_done) else stringResource(step.actionRes)
    val action: () -> Unit = when (step) {
        OnboardingStep.WELCOME -> onWelcomeContinue
        OnboardingStep.HOME -> requestHome
        OnboardingStep.FOLDER -> ({ folderPicker.launch(null) })
        OnboardingStep.SCAN -> onScan
        OnboardingStep.PIN -> if (finishing) onFinish else onOpenRunner
    }
    val actionEnabled = step != OnboardingStep.PIN || finishing || runnerInstalled

    Dialog(onDismissRequest = onSkip) {
        Column(
            Modifier
                .fillMaxWidth()
                .clip(PanelShape)
                .background(Indie.Surface)
                .border(1.dp, Indie.Hairline, PanelShape)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
        ) {
            Text(
                stringResource(R.string.onboard_step, step.ordinal + 1),
                style = MaterialTheme.typography.labelMedium,
                color = Indie.Accent,
            )
            Spacer(Modifier.height(8.dp))
            Text(title, style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(10.dp))
            Text(help, style = MaterialTheme.typography.bodyMedium)
            if (step == OnboardingStep.PIN && !runnerInstalled && !finishing) {
                Spacer(Modifier.height(10.dp))
                RunnerInstallHelp()
            }
            Spacer(Modifier.height(16.dp))
            AccentButton(
                actionLabel,
                action,
                Modifier.fillMaxWidth(),
                enabled = actionEnabled,
            )
            Spacer(Modifier.height(10.dp))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlineButton(
                    stringResource(R.string.back),
                    onBack,
                    Modifier.weight(1f),
                    enabled = step != OnboardingStep.WELCOME,
                )
                OutlineButton(stringResource(R.string.skip), onSkip, Modifier.weight(1f))
            }
        }
    }
}

/**
 * The runner is installed from the Play Store, outside this app. No network call
 * is made here: the link is only shown so it can be copied by hand when the
 * store cannot be opened from this device.
 */
@Composable
internal fun RunnerInstallHelp() {
    val context = LocalContext.current
    val url = GameMakerRuntimeAdapter.PLAY_STORE_URL
    var copied by remember { mutableStateOf(false) }
    val label = stringResource(
        if (copied) R.string.runner_link_copied else R.string.runner_install_link,
        url,
    )
    TextButton(
        onClick = {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            if (clipboard != null) {
                val text = ClipData.newPlainText(
                    context.getString(R.string.runner_install_link_label),
                    url,
                )
                runCatching { clipboard.setPrimaryClip(text) }
                    .onSuccess { copied = true }
            }
        },
        modifier = Modifier.height(48.dp),
    ) {
        Text(
            label,
            style = MaterialTheme.typography.bodySmall,
            color = Indie.Accent,
            // Announce the label change after copying without moving focus.
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
    }
}
