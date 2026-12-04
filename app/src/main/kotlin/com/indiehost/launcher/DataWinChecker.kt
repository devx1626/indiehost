package com.indiehost.launcher

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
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
import com.indiehost.detect.EngineDetector
import java.io.File

/**
 * The local data.win inspector, moved out of Home and into Settings -> Library.
 * A data.win can be hundreds of megabytes, so the copy and detection run on a
 * worker thread and the copy is deleted afterwards.
 */
@Composable
internal fun DataWinChecker() {
    val context = LocalContext.current
    var report by rememberSaveable { mutableStateOf("") }
    var checking by remember { mutableStateOf(false) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        checking = true
        report = ""
        Thread({
            val result = inspectDataWin(context, uri)
            report = result
            checking = false
        }, "data-win-check").start()
    }

    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    stringResource(R.string.row_check_datawin),
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    stringResource(R.string.check_datawin_hint),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            Spacer(Modifier.width(8.dp))
            TextAction(
                text = if (checking) stringResource(R.string.checking)
                else stringResource(R.string.choose_file),
                onClick = { picker.launch(arrayOf("*/*")) },
                enabled = !checking,
            )
        }

        if (checking) {
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(
                    Modifier.size(16.dp),
                    color = Indie.Accent,
                    strokeWidth = 2.dp,
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    stringResource(R.string.reading_datawin),
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                )
            }
        } else if (report.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            Text(
                report,
                style = MaterialTheme.typography.bodySmall,
                color = Indie.TextSecondary,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(ChipShape)
                    .background(Indie.High)
                    .padding(12.dp),
            )
        }
    }
}

/**
 * Copies the picked document into the cache and fingerprints it.
 *
 * Blocks: call from a worker thread. The copy is deleted afterwards, because a
 * data.win can be hundreds of megabytes and it has no use once inspected.
 */
private fun inspectDataWin(context: Context, uri: Uri): String {
    val importDir = File(context.cacheDir, "import")
    return try {
        importDir.deleteRecursively()
        importDir.mkdirs()
        val target = File(importDir, "data.win")
        val input = context.contentResolver.openInputStream(uri)
            ?: return context.getString(R.string.check_open_failed)
        input.use { source ->
            target.outputStream().use { sink -> source.copyTo(sink) }
        }
        val detection = EngineDetector().detect(importDir)
        buildString {
            appendLine(context.getString(R.string.check_engine, detection.engine.displayName))
            val runnable = context.getString(if (detection.runnable) R.string.yes else R.string.no)
            appendLine(context.getString(R.string.check_runnable, runnable))
            detection.wadVersion?.let { appendLine(context.getString(R.string.check_wad, it)) }
            detection.blocker?.let { appendLine(context.getString(R.string.check_blocker, it)) }
            detection.notes.forEach { appendLine(context.getString(R.string.check_note, it)) }
        }.trimEnd()
    } catch (_: Exception) {
        context.getString(R.string.check_failed)
    } finally {
        importDir.deleteRecursively()
    }
}
