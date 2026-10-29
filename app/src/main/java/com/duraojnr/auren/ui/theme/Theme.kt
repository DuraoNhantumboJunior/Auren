package com.duraojnr.auren.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// ---------------------------------------------------------------------------
// Design tokens — one set per appearance. Picked automatically based on the
// user's system-wide light/dark preference.
// ---------------------------------------------------------------------------
data class AppColorTones(
    val Bg: Color,
    val Surface: Color,
    val SurfaceRaised: Color,
    /** Raised above SurfaceRaised — e.g. the selected segment of a segmented control. */
    val SurfaceElevated: Color,
    val Line: Color,
    val Signal: Color,
    /** Text/icons drawn on top of a Signal-filled surface. */
    val OnSignal: Color,
    val ChannelB: Color,
    val TextPrimary: Color,
    val Muted: Color,
    val MutedDim: Color,
)

val DarkTones = AppColorTones(
    Bg = Color(0xFF0E1416),
    Surface = Color(0xFF161F21),
    SurfaceRaised = Color(0xFF1C2829),
    SurfaceElevated = Color(0xFF34474A),
    Line = Color(0xFF263436),
    Signal = Color(0xFFF5A623),
    OnSignal = Color(0xFF161206),
    ChannelB = Color(0xFF3FD6C0),
    TextPrimary = Color(0xFFF2F5F3),
    Muted = Color(0xFF8A9B96),
    // >= 4.5:1 on Bg so small secondary text stays readable
    MutedDim = Color(0xFF7F908A),
)

val LightTones = AppColorTones(
    Bg = Color(0xFFF6F8F7),
    Surface = Color(0xFFFFFFFF),
    SurfaceRaised = Color(0xFFEBF0EE),
    SurfaceElevated = Color(0xFFFFFFFF),
    Line = Color(0xFFDCE3E1),
    // Darker amber than the dark theme so it passes 4.5:1 as text on Bg
    Signal = Color(0xFFA05F00),
    OnSignal = Color(0xFFFFFFFF),
    ChannelB = Color(0xFF128A78),
    TextPrimary = Color(0xFF10171A),
    Muted = Color(0xFF56655F),
    MutedDim = Color(0xFF62716B),
)

private val LocalAppColorTones = staticCompositionLocalOf { DarkTones }

/**
 * Kept as `AppColors.X` so every screen composable keeps the same call
 * sites as before — each property resolves against whichever tone set
 * (dark/light) is active for the current composition.
 * NOTE: only readable from a @Composable context. If you need a color
 * inside a non-composable lambda (e.g. a Canvas draw scope), capture it
 * into a local val first: `val signal = AppColors.Signal` before the
 * Canvas { ... } block.
 */
object AppColors {
    val Bg: Color @Composable get() = LocalAppColorTones.current.Bg
    val Surface: Color @Composable get() = LocalAppColorTones.current.Surface
    val SurfaceRaised: Color @Composable get() = LocalAppColorTones.current.SurfaceRaised
    val SurfaceElevated: Color @Composable get() = LocalAppColorTones.current.SurfaceElevated
    val Line: Color @Composable get() = LocalAppColorTones.current.Line
    val Signal: Color @Composable get() = LocalAppColorTones.current.Signal
    val OnSignal: Color @Composable get() = LocalAppColorTones.current.OnSignal
    val ChannelB: Color @Composable get() = LocalAppColorTones.current.ChannelB
    val TextPrimary: Color @Composable get() = LocalAppColorTones.current.TextPrimary
    val Muted: Color @Composable get() = LocalAppColorTones.current.Muted
    val MutedDim: Color @Composable get() = LocalAppColorTones.current.MutedDim
}

@Composable
fun AudioAppTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val tones = if (darkTheme) DarkTones else LightTones
    // Every Material role mapped to our tones — otherwise dialogs, menus and
    // snackbars fall back to Material's default (purple-tinted) surfaces.
    val base = if (darkTheme) darkColorScheme() else lightColorScheme()
    val colorScheme = base.copy(
        background = tones.Bg,
        onBackground = tones.TextPrimary,
        surface = tones.Surface,
        onSurface = tones.TextPrimary,
        surfaceVariant = tones.SurfaceRaised,
        onSurfaceVariant = tones.Muted,
        surfaceTint = Color.Transparent,
        surfaceDim = tones.Bg,
        surfaceBright = tones.SurfaceRaised,
        surfaceContainerLowest = tones.Bg,
        surfaceContainerLow = tones.Surface,
        surfaceContainer = tones.Surface,
        surfaceContainerHigh = tones.SurfaceRaised,
        surfaceContainerHighest = tones.SurfaceRaised,
        primary = tones.Signal,
        onPrimary = tones.OnSignal,
        secondary = tones.ChannelB,
        outline = tones.Line,
        outlineVariant = tones.Line,
        inverseSurface = tones.TextPrimary,
        inverseOnSurface = tones.Bg,
        inversePrimary = tones.Signal,
    )

    CompositionLocalProvider(LocalAppColorTones provides tones) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = AppShapes,
            content = content,
        )
    }
}

/**
 * One shape scale for the whole app:
 * controls you press (buttons, chips, search) are capsules (`CircleShape`),
 * containers use these radii — small for badges, medium for list rows,
 * large for cards and grouped sections, extraLarge for artwork and sheets.
 */
val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(24.dp),
)