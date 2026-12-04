package com.indiehost.launcher

import android.text.format.DateFormat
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * The desktop-style shell: a 48dp contextual panel, a floating dock and a
 * static graphite/amber backdrop. The Apps overlay lives above this shell and
 * hides the dock, so the two never compete for the bottom edge.
 */
@Composable
internal fun ShellScaffold(
    state: ShellState,
    onNavigate: (ShellScreen) -> Unit,
    onOpenApps: () -> Unit,
    onBack: () -> Unit,
    content: @Composable () -> Unit,
) {
    Box(Modifier.fillMaxSize()) {
        Backdrop()
        Column(Modifier.fillMaxSize()) {
            TopPanel(screen = state.screen, onBack = onBack)
            Box(Modifier.weight(1f)) {
                content()
            }
        }
        Dock(
            selected = state.screen,
            onNavigate = onNavigate,
            onOpenApps = onOpenApps,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 8.dp, vertical = 8.dp)
                .widthIn(max = 440.dp)
                .fillMaxWidth(),
        )
    }
}

@Composable
private fun Backdrop() {
    Box(
        Modifier
            .fillMaxSize()
            .drawBehind {
                drawRect(
                    Brush.verticalGradient(
                        listOf(Indie.Base, Indie.Surface, Indie.Base),
                    ),
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Indie.Accent.copy(alpha = 0.10f), Color.Transparent),
                        center = Offset(size.width * 0.86f, size.height * 0.02f),
                        radius = size.width * 0.9f,
                    ),
                    radius = size.width * 0.9f,
                    center = Offset(size.width * 0.86f, size.height * 0.02f),
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Indie.Accent.copy(alpha = 0.035f), Color.Transparent),
                        center = Offset(size.width * 0.05f, size.height * 0.92f),
                        radius = size.width * 0.7f,
                    ),
                    radius = size.width * 0.7f,
                    center = Offset(size.width * 0.05f, size.height * 0.92f),
                )
            },
    )
}

/** Contextual panel: brand + current screen, or a back arrow on Settings. */
@Composable
private fun TopPanel(screen: ShellScreen, onBack: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .background(Indie.Base.copy(alpha = 0.88f))
            .drawBehind {
                drawLine(
                    color = Indie.Hairline,
                    start = Offset(0f, size.height),
                    end = Offset(size.width, size.height),
                    strokeWidth = 1.dp.toPx(),
                )
            }
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (screen == ShellScreen.SETTINGS) {
            IconButton(onClick = onBack, modifier = Modifier.size(40.dp)) {
                Icon(
                    painterResource(R.drawable.ic_arrow_back),
                    contentDescription = stringResource(R.string.back),
                    modifier = Modifier.size(20.dp),
                    tint = Indie.Text,
                )
            }
            Spacer(Modifier.width(4.dp))
            Text(
                stringResource(R.string.settings_title),
                style = MaterialTheme.typography.titleMedium,
            )
        } else {
            BrandMark(Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                stringResource(R.string.brand),
                style = MaterialTheme.typography.titleSmall,
                color = Indie.Text,
            )
            Text(
                " · ",
                style = MaterialTheme.typography.titleSmall,
                color = Indie.TextMuted,
            )
            Text(
                screenLabel(screen),
                style = MaterialTheme.typography.bodySmall,
                color = Indie.TextSecondary,
            )
        }
        Spacer(Modifier.weight(1f))
        Text(
            rememberDateLabel(),
            style = MaterialTheme.typography.labelSmall,
            color = Indie.TextMuted,
        )
    }
}

@Composable
private fun Dock(
    selected: ShellScreen,
    onNavigate: (ShellScreen) -> Unit,
    onOpenApps: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier
            .shadow(16.dp, PanelShape)
            .clip(PanelShape)
            .background(Indie.Surface)
            .border(1.dp, Indie.Hairline, PanelShape)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        DockItem(
            label = stringResource(R.string.home),
            icon = R.drawable.ic_home,
            selected = selected == ShellScreen.HOME,
            onClick = { onNavigate(ShellScreen.HOME) },
            modifier = Modifier.weight(1f),
        )
        DockItem(
            label = stringResource(R.string.library),
            icon = R.drawable.ic_library,
            selected = selected == ShellScreen.LIBRARY,
            onClick = { onNavigate(ShellScreen.LIBRARY) },
            modifier = Modifier.weight(1f),
        )
        DockItem(
            label = stringResource(R.string.apps),
            icon = R.drawable.ic_apps,
            selected = false,
            onClick = onOpenApps,
            modifier = Modifier.weight(1f),
        )
        DockItem(
            label = stringResource(R.string.settings_title),
            icon = R.drawable.ic_settings,
            selected = selected == ShellScreen.SETTINGS,
            onClick = { onNavigate(ShellScreen.SETTINGS) },
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun DockItem(
    label: String,
    icon: Int,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tint = if (selected) Indie.Accent else Indie.TextSecondary
    Column(
        modifier
            .heightIn(min = 48.dp)
            .clip(ChipShape)
            .then(
                if (selected) Modifier.background(Indie.AccentWash) else Modifier,
            )
            .selectable(
                selected = selected,
                role = Role.Tab,
                onClick = onClick,
            )
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            painterResource(icon),
            contentDescription = null,
            modifier = Modifier.size(20.dp),
            tint = tint,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            label,
            fontSize = 10.sp,
            color = tint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
internal fun screenLabel(screen: ShellScreen): String = stringResource(
    when (screen) {
        ShellScreen.HOME -> R.string.home
        ShellScreen.LIBRARY -> R.string.library
        ShellScreen.SETTINGS -> R.string.settings_title
    },
)

@Composable
private fun rememberDateLabel(): String {
    val locale = Locale.getDefault()
    return remember(locale) {
        runCatching {
            val pattern = DateFormat.getBestDateTimePattern(locale, "EEE d MMM")
            SimpleDateFormat(pattern, locale).format(Date())
        }.getOrDefault("")
    }
}
