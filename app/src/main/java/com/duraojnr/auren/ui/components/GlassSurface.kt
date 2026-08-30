package com.duraojnr.auren.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.duraojnr.auren.ui.theme.AppColors
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect

/**
 * Reusable "premium" surface building blocks — a translucent, softly
 * shadowed "glass" card, and a "neumorphic" soft-extruded button.
 *
 * NOTE: this is a lightweight approximation (translucent fill + subtle
 * border + soft single-direction shadow), not a true backdrop-blur/
 * dual-shadow engine — that needs RenderEffect (Android 12+) and more
 * custom drawing. Good enough to read as "glass/soft" across all
 * supported Android versions; can be deepened later if you want a
 * closer match to real frosted-glass blur.
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 20.dp,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier = modifier
            .shadow(
                elevation = 14.dp,
                shape = RoundedCornerShape(cornerRadius),
                ambientColor = Color.Black.copy(alpha = 0.25f),
                spotColor = Color.Black.copy(alpha = 0.25f),
            )
            .clip(RoundedCornerShape(cornerRadius))
            .background(AppColors.Surface.copy(alpha = 0.6f))
            .border(0.5.dp, AppColors.TextPrimary.copy(alpha = 0.10f), RoundedCornerShape(cornerRadius)),
        content = content,
    )
}

@Composable
fun NeumorphicButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = CircleShape,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier = modifier
            .shadow(
                elevation = 10.dp,
                shape = shape,
                ambientColor = Color.Black.copy(alpha = 0.35f),
                spotColor = Color.Black.copy(alpha = 0.35f),
            )
            .clip(shape)
            .background(Brush.linearGradient(listOf(AppColors.SurfaceRaised, AppColors.Surface)))
            .border(1.dp, AppColors.TextPrimary.copy(alpha = 0.08f), shape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
        content = content,
    )
}

/**
 * REAL backdrop blur (not the translucency-only approximation GlassCard
 * uses) — reserved for persistent navigation chrome (bottom bar,
 * mini-player) that floats over scrolling content, matching where Apple
 * Music itself actually uses blur. Requires a shared [HazeState]: mark the
 * scrolling/background content with `Modifier.hazeSource(hazeState)`, then
 * wrap the floating bar in this composable with the same state.
 *
 * NOTE: Haze's exact block-based DSL (`hazeEffect(state) { style = ... }`)
 * has shifted slightly across recent releases — if this doesn't compile
 * against the resolved version, check https://chrisbanes.github.io/haze/
 * for that version's exact syntax; the concept (source + effect sharing a
 * HazeState) stays the same.
 */
@Composable
fun HazeGlassBar(
    hazeState: HazeState,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 20.dp,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadius))
            .hazeEffect(
                state = hazeState,
                style = HazeStyle(
                    tints = listOf(HazeTint(AppColors.Surface.copy(alpha = 0.5f))),
                    blurRadius = 24.dp,
                    noiseFactor = 0.08f,
                ),
            )
            .border(0.5.dp, AppColors.TextPrimary.copy(alpha = 0.10f), RoundedCornerShape(cornerRadius)),
        content = content,
    )
}