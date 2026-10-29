package com.duraojnr.auren.ui.designsystem

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Height of the floating navigation layer (mini-player + tab bar) that sits
 * ON TOP of screen content. Scrolling screens add this to their bottom
 * content padding so the last item can scroll clear of the glass bars
 * while everything else passes underneath them.
 */
val LocalFloatingBarsPadding = compositionLocalOf { 0.dp }

/** List padding that keeps the last item clear of the floating navigation bars. */
@Composable
fun floatingListPadding(horizontal: Dp = 20.dp, top: Dp = 8.dp): PaddingValues =
    PaddingValues(start = horizontal, end = horizontal, top = top, bottom = 16.dp + LocalFloatingBarsPadding.current)
