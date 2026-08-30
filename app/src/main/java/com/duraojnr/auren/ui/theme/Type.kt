package com.duraojnr.auren.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.duraojnr.auren.R

// Fonte Inter bundled localmente (res/font/) — ver res/font/README.txt para
// os ficheiros exatos a colocar lá. Enquanto não estiverem lá, o build falha
// a apontar para R.font.inter_* — nesse caso troca temporariamente por
// FontFamily.Default até adicionares os .ttf.
val InterFamily = FontFamily(
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_medium, FontWeight.Medium),
    Font(R.font.inter_semibold, FontWeight.SemiBold),
)

val DisplayFont = InterFamily
val BodyFont = InterFamily
val MonoFont = FontFamily.Monospace

val AppTypography = Typography(
    titleLarge = TextStyle(fontFamily = DisplayFont, fontWeight = FontWeight.SemiBold, fontSize = 22.sp),
    titleMedium = TextStyle(fontFamily = DisplayFont, fontWeight = FontWeight.SemiBold, fontSize = 15.sp),
    bodyMedium = TextStyle(fontFamily = BodyFont, fontWeight = FontWeight.Normal, fontSize = 13.5.sp),
    bodySmall = TextStyle(fontFamily = BodyFont, fontWeight = FontWeight.Normal, fontSize = 11.5.sp),
    labelSmall = TextStyle(fontFamily = MonoFont, fontWeight = FontWeight.Normal, fontSize = 11.sp),
)