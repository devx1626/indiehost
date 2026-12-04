package com.indiehost.launcher

import android.graphics.drawable.Drawable
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Shared visual vocabulary for the shell. Everything here is original Compose
 * drawing: no icon pack, image asset or third-party component is used.
 */

@Composable
internal fun BrandMark(modifier: Modifier = Modifier) {
    // Decorative art: hide it from TalkBack at the source so every caller is covered.
    Canvas(modifier.clearAndSetSemantics {}) {
        val w = size.width
        val stroke = w * 0.11f
        drawCircle(
            color = Indie.Accent,
            radius = w * 0.38f,
            center = Offset(w * 0.5f, w * 0.55f),
            style = Stroke(width = stroke),
        )
        val play = Path().apply {
            moveTo(w * 0.43f, w * 0.37f)
            lineTo(w * 0.68f, w * 0.55f)
            lineTo(w * 0.43f, w * 0.73f)
            close()
        }
        drawPath(play, color = Indie.Text)
        drawCircle(
            color = Indie.Accent.copy(alpha = 0.6f),
            radius = w * 0.085f,
            center = Offset(w * 0.74f, w * 0.17f),
        )
        drawCircle(
            color = Indie.Accent.copy(alpha = 0.32f),
            radius = w * 0.06f,
            center = Offset(w * 0.88f, w * 0.07f),
        )
    }
}

/** A section heading with an optional count and one trailing text action. */
@Composable
internal fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    count: Int? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = 36.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            title,
            style = MaterialTheme.typography.titleSmall,
            color = Indie.TextSecondary,
            modifier = Modifier.weight(1f),
        )
        if (count != null) {
            Text(
                count.toString(),
                style = MaterialTheme.typography.labelSmall,
                color = Indie.TextMuted,
                modifier = Modifier
                    .clip(ChipShape)
                    .background(Indie.High)
                    .padding(horizontal = 8.dp, vertical = 3.dp),
            )
            Spacer(Modifier.width(4.dp))
        }
        if (actionLabel != null && onAction != null) {
            TextAction(actionLabel, onAction)
        }
    }
}

/** A surface card with the shell's panel radius and hairline outline. */
@Composable
internal fun Panel(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier
            .fillMaxWidth()
            .clip(PanelShape)
            .background(Indie.Surface)
            .border(1.dp, Indie.Hairline, PanelShape)
            .padding(16.dp),
        content = content,
    )
}

/**
 * One shape for every "nothing here / still working / something failed" state:
 * a short title, an optional reason, and one next action.
 */
@Composable
internal fun StateCard(
    title: String,
    detail: String? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    progress: Boolean = false,
    urgency: FeedbackUrgency = FeedbackUrgency.INFO,
    modifier: Modifier = Modifier,
) {
    Panel(modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (progress) {
                CircularProgressIndicator(
                    Modifier.size(20.dp),
                    color = Indie.Accent,
                    strokeWidth = 2.dp,
                )
            } else {
                BrandMark(Modifier.size(24.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                val tone = when (urgency) {
                    FeedbackUrgency.QUIET -> Indie.TextMuted
                    FeedbackUrgency.INFO -> Indie.Accent
                    FeedbackUrgency.WARN -> Indie.Warning
                    FeedbackUrgency.BLOCKER -> Indie.Error
                }
                Text(
                    title,
                    style = MaterialTheme.typography.titleMedium,
                    color = tone,
                    modifier = Modifier.semantics {
                        if (urgency != FeedbackUrgency.QUIET) liveRegion = LiveRegionMode.Polite
                    },
                )
                if (detail != null) {
                    Spacer(Modifier.height(2.dp))
                    Text(detail, style = MaterialTheme.typography.bodySmall)
                }
                if (actionLabel != null && onAction != null) {
                    Spacer(Modifier.height(4.dp))
                    TextAction(actionLabel, onAction)
                }
            }
        }
    }
}

@Composable
internal fun AccentButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    Button(
        onClick = onClick,
        modifier = modifier.height(44.dp),
        enabled = enabled,
        shape = ButtonShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = Indie.Accent,
            contentColor = Indie.OnAccent,
            disabledContainerColor = Indie.disabled(Indie.Accent),
            disabledContentColor = Indie.OnAccent,
        ),
        contentPadding = PaddingValues(horizontal = 16.dp),
    ) {
        Text(text, fontSize = 14.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
internal fun OutlineButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.height(44.dp),
        enabled = enabled,
        shape = ButtonShape,
        colors = ButtonDefaults.outlinedButtonColors(
            contentColor = Indie.Text,
            disabledContentColor = Indie.disabled(),
        ),
        border = BorderStroke(1.dp, Indie.Hairline),
        contentPadding = PaddingValues(horizontal = 16.dp),
    ) {
        Text(text, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
internal fun TextAction(
    text: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
) {
    TextButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.height(48.dp),
        contentPadding = PaddingValues(horizontal = 8.dp),
    ) {
        Text(
            text,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            color = if (enabled) Indie.Accent else Indie.disabled(),
        )
    }
}

/** The compact primary action used inside library rows. */
@Composable
internal fun PlayButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Button(
        onClick = onClick,
        modifier = modifier.height(40.dp),
        shape = ButtonShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = Indie.Accent,
            contentColor = Indie.OnAccent,
        ),
        contentPadding = PaddingValues(horizontal = 12.dp),
    ) {
        Icon(
            painterResource(R.drawable.ic_play),
            contentDescription = null,
            modifier = Modifier.size(14.dp),
            tint = Indie.OnAccent,
        )
        Spacer(Modifier.width(6.dp))
        Text(
            stringResource(R.string.play),
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
        )
    }
}

/**
 * A library entry: art, title, status and either Play or the reason it cannot.
 * The trailing slot is fixed so a status badge cannot reflow the row.
 */
@Composable
internal fun GameRow(
    item: LibraryItem,
    icon: Drawable?,
    cover: ImageBitmap?,
    subtitle: String,
    onClick: () -> Unit,
    onPlay: () -> Unit,
    modifier: Modifier = Modifier,
    showPlay: Boolean = true,
) {
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .clip(CardShape)
            .background(Indie.Raised)
            .border(1.dp, Indie.Hairline, CardShape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        GameArt(item = item, cover = cover, icon = icon, size = 44.dp, corner = 8.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                item.title,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(8.dp))
        Box(Modifier.width(84.dp), contentAlignment = Alignment.CenterEnd) {
            if (item.launchable && showPlay) {
                PlayButton(onPlay, Modifier.width(76.dp))
            } else {
                StatusBadge(item.reason)
            }
        }
    }
}

/** Cover, shortcut icon or a deterministic letter plate. */
@Composable
internal fun GameArt(
    item: LibraryItem,
    cover: ImageBitmap?,
    icon: Drawable?,
    size: Dp,
    corner: Dp,
) {
    val image = remember(icon) { icon?.toImageBitmap(128) }
    Box(
        Modifier
            .size(size)
            .clip(RoundedCornerShape(corner))
            .background(Brush.linearGradient(listOf(Indie.CoverGradientStart, Indie.CoverGradientEnd))),
        contentAlignment = Alignment.Center,
    ) {
        when {
            cover != null -> Image(
                bitmap = cover,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )

            image != null -> Image(
                bitmap = image,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )

            else -> Text(
                item.title.take(1).uppercase(),
                fontSize = (size.value * 0.4f).sp,
                fontWeight = FontWeight.SemiBold,
                color = Indie.Text.copy(alpha = 0.85f),
                modifier = Modifier.clearAndSetSemantics {},
            )
        }
    }
}

@Composable
internal fun StatusBadge(reason: LibraryReason?) {
    val label = statusLabel(reason)
    if (label.isBlank()) return
    val tone = toneFor(reason)
    Text(
        label,
        style = MaterialTheme.typography.labelSmall,
        color = tone,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier
            .clip(ChipShape)
            .background(tone.copy(alpha = 0.12f))
            .padding(horizontal = 8.dp, vertical = 4.dp),
    )
}

@Composable
internal fun LostFolderCard(root: FolderRoot, onReconnect: () -> Unit) {
    StateCard(
        title = stringResource(R.string.folder_access_lost_title, root.label),
        detail = stringResource(R.string.folder_permission_lost),
        actionLabel = stringResource(R.string.reconnect_folder),
        onAction = onReconnect,
        urgency = FeedbackUrgency.WARN,
    )
}

@Composable
internal fun SearchField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        placeholder = { Text(placeholder, style = MaterialTheme.typography.bodyMedium) },
        singleLine = true,
        shape = CardShape,
        leadingIcon = {
            Icon(
                painterResource(R.drawable.ic_search),
                contentDescription = null,
                modifier = Modifier.size(20.dp),
                tint = Indie.TextMuted,
            )
        },
        trailingIcon = if (value.isEmpty()) null else {
            {
                TextButton(
                    onClick = { onValueChange("") },
                    modifier = Modifier.height(48.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp),
                ) {
                    Text(
                        stringResource(R.string.clear_search),
                        fontSize = 13.sp,
                        color = Indie.Accent,
                    )
                }
            }
        },
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = Indie.Accent,
            unfocusedBorderColor = Indie.Hairline,
            focusedTextColor = Indie.Text,
            unfocusedTextColor = Indie.Text,
            cursorColor = Indie.Accent,
            focusedContainerColor = Indie.Surface,
            unfocusedContainerColor = Indie.Surface,
            focusedPlaceholderColor = Indie.TextMuted,
            unfocusedPlaceholderColor = Indie.TextMuted,
        ),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp),
    )
}

@Composable
internal fun librarySubtitle(item: LibraryItem): String = when (item.reason) {
    null -> item.game?.engine?.displayName ?: stringResource(R.string.game_installed)
    LibraryReason.NEEDS_PIN -> stringResource(R.string.pin_needed)
    LibraryReason.WEBVIEW_M2 -> stringResource(R.string.runtime_m2)
    LibraryReason.RUNTIME_M3 -> stringResource(R.string.runtime_m3)
    LibraryReason.RENPY_M3 -> stringResource(R.string.renpy_not_hosted)
    LibraryReason.LOVE_M3 -> stringResource(R.string.love_not_hosted)
    LibraryReason.SCUMMVM_M3 -> stringResource(R.string.scummvm_not_hosted)
    LibraryReason.DETECTOR_BLOCKED ->
        item.game?.blocker?.let { stringResource(R.string.detector_blocked, it) }
            ?: stringResource(R.string.runtime_m3)

    LibraryReason.MISSING -> stringResource(R.string.game_missing)
    LibraryReason.DUPLICATE -> stringResource(R.string.game_duplicate)
}

@Composable
internal fun toneFor(reason: LibraryReason?): Color = when (reason) {
    null -> Indie.Success
    LibraryReason.NEEDS_PIN,
    LibraryReason.WEBVIEW_M2,
    LibraryReason.RUNTIME_M3,
    LibraryReason.RENPY_M3,
    LibraryReason.LOVE_M3,
    LibraryReason.SCUMMVM_M3,
    LibraryReason.DUPLICATE,
    -> Indie.Warning

    LibraryReason.DETECTOR_BLOCKED,
    LibraryReason.MISSING,
    -> Indie.Error
}

@Composable
internal fun statusLabel(reason: LibraryReason?): String = when (reason) {
    LibraryReason.NEEDS_PIN -> stringResource(R.string.pin_needed_short)
    LibraryReason.WEBVIEW_M2 -> stringResource(R.string.runtime_m2_short)
    LibraryReason.RUNTIME_M3 -> stringResource(R.string.runtime_m3_short)
    LibraryReason.RENPY_M3, LibraryReason.LOVE_M3, LibraryReason.SCUMMVM_M3 ->
        stringResource(R.string.not_hosted_short)

    LibraryReason.DETECTOR_BLOCKED -> stringResource(R.string.blocked_short)
    LibraryReason.MISSING -> stringResource(R.string.missing_short)
    LibraryReason.DUPLICATE -> stringResource(R.string.duplicate_short)
    null -> ""
}

/** The real launcher icon, or a lettered plate while it is missing. */
@Composable
internal fun AppIcon(app: LauncherApp, size: Dp, corner: Dp) {
    val icon = app.icon
    if (icon != null) {
        Image(
            bitmap = icon,
            contentDescription = null,
            modifier = Modifier.size(size),
        )
    } else {
        Box(
            Modifier
                .size(size)
                .background(Indie.High, RoundedCornerShape(corner)),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                app.label.take(1).uppercase(),
                style = MaterialTheme.typography.titleMedium,
                color = Indie.Accent,
                modifier = Modifier.clearAndSetSemantics {},
            )
        }
    }
}

/** A single hairline used between settings rows and inside grouped cards. */
@Composable
internal fun Hairline() {
    Box(
        Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(Indie.Hairline),
    )
}

/** Small spacing constant shared by list screens; the dock needs the room. */
internal val DockContentPadding: PaddingValues
    get() = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 88.dp)

/** Row spacing used by the grouped screens. */
internal val GroupSpacing = 8.dp
internal val SectionSpacing = 16.dp
internal val Gutter = 16.dp
