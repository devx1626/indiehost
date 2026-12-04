package com.indiehost.launcher

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Graphite and amber. The palette is deliberately quiet: the library art and
 * app icons should be the only saturated things on screen.
 *
 * These are original values. No third-party artwork, logo, font or theme file
 * is used, and the launcher still makes no network call.
 */
internal object Indie {
    /** Window and top-panel background. */
    val Base = Color(0xFF0F1113)

    /** Default card and dock background. */
    val Surface = Color(0xFF16191C)

    /** A card that sits on [Surface]. */
    val Raised = Color(0xFF1D2125)

    /** Hovered / selected rows and the strongest neutral surface. */
    val High = Color(0xFF252A2F)

    /** 1dp outlines and dividers. */
    val Hairline = Color(0xFF2C3238)

    /** Primary ink. */
    val Text = Color(0xFFE7EAED)

    /** Supporting copy. */
    val TextSecondary = Color(0xFFA8AFB8)

    /** Captions and disabled-looking metadata; still ≥4.5:1 on [High]. */
    val TextMuted = Color(0xFF8E96A0)

    /** Selection, links and the primary action. */
    val Accent = Color(0xFFF2A65A)

    /** A low-saturation amber wash for selected rows and badges. */
    val AccentWash = Color(0x1FF2A65A)

    /** Ink used on [Accent]; kept here so buttons do not hardcode it. */
    val OnAccent = Color(0xFF1A1206)

    val Success = Color(0xFF84D6B0)
    val Warning = Color(0xFFE8C468)
    val Error = Color(0xFFEF8F8F)

    /** Fallback art gradient when a game has no cover. */
    val CoverGradientStart = Color(0xFF3B3328)
    val CoverGradientEnd = Color(0xFF1D2125)

    /** Dim scrim behind the WebView's loading / failure overlay. */
    val WebScrim = Color(0xCC0F1113)

    /** Disabled content derived from the palette instead of a magic alpha. */
    fun disabled(color: Color = Text): Color = color.copy(alpha = 0.45f)
}

internal val PanelShape = RoundedCornerShape(12.dp)
internal val CardShape = RoundedCornerShape(10.dp)
internal val ChipShape = RoundedCornerShape(8.dp)
internal val ButtonShape = RoundedCornerShape(10.dp)

private val indieColors = darkColorScheme(
    primary = Indie.Accent,
    onPrimary = Indie.OnAccent,
    secondary = Indie.TextSecondary,
    onSecondary = Indie.Base,
    background = Indie.Base,
    onBackground = Indie.Text,
    surface = Indie.Surface,
    onSurface = Indie.Text,
    surfaceVariant = Indie.Raised,
    onSurfaceVariant = Indie.TextSecondary,
    outline = Indie.Hairline,
    error = Indie.Error,
    onError = Indie.Base,
)

private val indieTypography = Typography().run {
    copy(
        headlineMedium = TextStyle(
            fontSize = 26.sp,
            lineHeight = 32.sp,
            fontWeight = FontWeight.SemiBold,
            color = Indie.Text,
        ),
        headlineSmall = TextStyle(
            fontSize = 20.sp,
            lineHeight = 26.sp,
            fontWeight = FontWeight.SemiBold,
            color = Indie.Text,
        ),
        titleLarge = TextStyle(
            fontSize = 20.sp,
            lineHeight = 26.sp,
            fontWeight = FontWeight.SemiBold,
            color = Indie.Text,
        ),
        titleMedium = TextStyle(
            fontSize = 16.sp,
            lineHeight = 22.sp,
            fontWeight = FontWeight.Medium,
            color = Indie.Text,
        ),
        titleSmall = TextStyle(
            fontSize = 14.sp,
            lineHeight = 20.sp,
            fontWeight = FontWeight.Medium,
            color = Indie.Text,
        ),
        bodyLarge = TextStyle(
            fontSize = 15.sp,
            lineHeight = 22.sp,
            color = Indie.Text,
        ),
        bodyMedium = TextStyle(
            fontSize = 14.sp,
            lineHeight = 20.sp,
            color = Indie.TextSecondary,
        ),
        bodySmall = TextStyle(
            fontSize = 13.sp,
            lineHeight = 18.sp,
            color = Indie.TextMuted,
        ),
        labelLarge = TextStyle(
            fontSize = 14.sp,
            lineHeight = 20.sp,
            fontWeight = FontWeight.Medium,
            color = Indie.Text,
        ),
        labelMedium = TextStyle(
            fontSize = 12.sp,
            lineHeight = 16.sp,
            fontWeight = FontWeight.Medium,
            color = Indie.TextSecondary,
        ),
        labelSmall = TextStyle(
            fontSize = 11.sp,
            lineHeight = 14.sp,
            fontWeight = FontWeight.Medium,
            color = Indie.TextMuted,
        ),
    )
}

private val indieShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = ChipShape,
    medium = CardShape,
    large = PanelShape,
    extraLarge = RoundedCornerShape(16.dp),
)

@Composable
internal fun IndieTheme(content: @Composable () -> Unit) {
    // Dark only: a light variant would fight the pinned game artwork and icons.
    MaterialTheme(
        colorScheme = indieColors,
        typography = indieTypography,
        shapes = indieShapes,
        content = content,
    )
}
