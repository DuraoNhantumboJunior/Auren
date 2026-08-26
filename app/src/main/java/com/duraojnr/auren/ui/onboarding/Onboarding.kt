package com.duraojnr.auren.ui.onboarding

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.duraojnr.auren.ui.components.SplitWaveform
import com.duraojnr.auren.ui.theme.AppColors

private enum class Accent { SIGNAL, CHANNEL_B }

private data class Slide(val eyebrow: String, val title: String, val body: String, val accent: Accent)

// NOTE: no AppColors reference here — this list is built once at file load,
// outside of any composable, and AppColors properties are @Composable
// (so they can react to light/dark). The actual Color is resolved with
// resolveAccent() below, from inside the composable.
private val slides = listOf(
    Slide(
        "01 — o conceito",
        "Um som, vários caminhos",
        "Cada aplicação tem a sua própria voz. Aqui, decides para onde ela vai — colunas, auscultadores, ou o altifalante do telemóvel.",
        Accent.SIGNAL,
    ),
    Slide(
        "02 — o teu leitor",
        "A tua música, sempre à mão",
        "Guarda e organiza as tuas faixas num leitor simples, com controlo total sobre a saída de áudio de cada sessão.",
        Accent.SIGNAL,
    ),
    Slide(
        "03 — descobrir",
        "Explora música do YouTube",
        "Pesquisa e reproduz vídeos diretamente na app, lado a lado com as tuas faixas locais, sem trocar de aplicação.",
        Accent.CHANNEL_B,
    ),
)

@Composable
private fun resolveAccent(accent: Accent): Color = when (accent) {
    Accent.SIGNAL -> AppColors.Signal
    Accent.CHANNEL_B -> AppColors.ChannelB
}

@Composable
fun OnboardingScreen(onFinish: () -> Unit) {
    var index by remember { mutableStateOf(0) }
    val isLast = index == slides.lastIndex
    val slide = slides[index]

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppColors.Bg)
            .padding(horizontal = 24.dp)
            .padding(top = 56.dp, bottom = 32.dp),
    ) {
        TextButton(onClick = onFinish, modifier = Modifier.align(Alignment.End)) {
            Text("Saltar", color = AppColors.MutedDim, fontSize = 13.sp)
        }

        Spacer(Modifier.weight(1f))

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            SplitWaveform()
            Spacer(Modifier.height(28.dp))
            Text(
                text = slide.eyebrow,
                color = resolveAccent(slide.accent),
                fontSize = 11.sp,
                letterSpacing = 1.sp,
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = slide.title,
                color = AppColors.TextPrimary,
                fontSize = 24.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                lineHeight = 30.sp,
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = slide.body,
                color = AppColors.Muted,
                fontSize = 14.sp,
                textAlign = TextAlign.Center,
                lineHeight = 20.sp,
            )
        }

        Spacer(Modifier.weight(1f))

        Row(
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.fillMaxWidth(),
        ) {
            slides.forEachIndexed { i, _ ->
                Box(
                    modifier = Modifier
                        .padding(horizontal = 3.dp)
                        .height(6.dp)
                        .width(if (i == index) 22.dp else 6.dp)
                        .background(
                            color = if (i == index) AppColors.Signal else AppColors.SurfaceRaised,
                            shape = RoundedCornerShape(50),
                        ),
                )
            }
        }

        Spacer(Modifier.height(20.dp))

        Button(
            onClick = { if (isLast) onFinish() else index++ },
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = AppColors.Signal),
        ) {
            Text(
                text = if (isLast) "Começar" else "Seguinte",
                color = Color(0xFF161206),
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp,
            )
        }
    }
}