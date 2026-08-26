package com.duraojnr.auren.ui.theme

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.compose.material3.Typography

// NOTE: using the system default font for now. To match the mockup exactly,
// add Space Grotesk / Inter / JetBrains Mono via res/font (downloadable fonts
// through the Google Fonts provider) and swap FontFamily.Default below for
// FontFamily(Font(R.font.space_grotesk_semibold)) etc.

val DisplayFont = FontFamily.Default   // stand-in for Space Grotesk
val BodyFont = FontFamily.Default      // stand-in for Inter
val MonoFont = FontFamily.Monospace    // stand-in for JetBrains Mono

val AppTypography = Typography(
    titleLarge = TextStyle(fontFamily = DisplayFont, fontWeight = FontWeight.SemiBold, fontSize = 20.sp),
    titleMedium = TextStyle(fontFamily = DisplayFont, fontWeight = FontWeight.SemiBold, fontSize = 15.sp),
    bodyMedium = TextStyle(fontFamily = BodyFont, fontWeight = FontWeight.Normal, fontSize = 13.5.sp),
    bodySmall = TextStyle(fontFamily = BodyFont, fontWeight = FontWeight.Normal, fontSize = 11.5.sp),
    labelSmall = TextStyle(fontFamily = MonoFont, fontWeight = FontWeight.Normal, fontSize = 11.sp),
)