package com.duraojnr.auren.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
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
    val Line: Color,
    val Signal: Color,
    val ChannelB: Color,
    val TextPrimary: Color,
    val Muted: Color,
    val MutedDim: Color,
)

val DarkTones = AppColorTones(
    Bg = Color(0xFF0E1416),
    Surface = Color(0xFF161F21),
    SurfaceRaised = Color(0xFF1C2829),
    Line = Color(0xFF263436),
    Signal = Color(0xFFF5A623),
    ChannelB = Color(0xFF3FD6C0),
    TextPrimary = Color(0xFFF2F5F3),
    Muted = Color(0xFF8A9B96),
    MutedDim = Color(0xFF5B6B67),
)

val LightTones = AppColorTones(
    Bg = Color(0xFFF6F8F7),
    Surface = Color(0xFFFFFFFF),
    SurfaceRaised = Color(0xFFEBF0EE),
    Line = Color(0xFFDCE3E1),
    Signal = Color(0xFFC97D0A),
    ChannelB = Color(0xFF128A78),
    TextPrimary = Color(0xFF10171A),
    Muted = Color(0xFF56655F),
    MutedDim = Color(0xFF8C9B96),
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
    val Line: Color @Composable get() = LocalAppColorTones.current.Line
    val Signal: Color @Composable get() = LocalAppColorTones.current.Signal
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
    val colorScheme = if (darkTheme) {
        darkColorScheme(
            background = tones.Bg,
            surface = tones.Surface,
            primary = tones.Signal,
            secondary = tones.ChannelB,
            onBackground = tones.TextPrimary,
            onSurface = tones.TextPrimary,
        )
    } else {
        lightColorScheme(
            background = tones.Bg,
            surface = tones.Surface,
            primary = tones.Signal,
            secondary = tones.ChannelB,
            onBackground = tones.TextPrimary,
            onSurface = tones.TextPrimary,
        )
    }

    CompositionLocalProvider(LocalAppColorTones provides tones) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            content = content,
        )
    }
}