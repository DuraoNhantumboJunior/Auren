package com.duraojnr.auren.ui.onboarding

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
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
import com.duraojnr.auren.ui.components.GlassCard
import com.duraojnr.auren.ui.components.SplitWaveform
import com.duraojnr.auren.ui.theme.AppColors
import kotlinx.coroutines.launch

private enum class Accent { SIGNAL, CHANNEL_B }

private data class Slide(val eyebrow: String, val title: String, val body: String, val accent: Accent)

private val slides = listOf(
    Slide(
        "01 — O CONCEITO",
        "Um som, vários caminhos",
        "Cada aplicação tem a sua própria voz. Decida para onde ela vai: colunas, auscultadores ou o altifalante do dispositivo.",
        Accent.SIGNAL,
    ),
    Slide(
        "02 — O TEU LEITOR",
        "A tua música, sempre à mão",
        "Organize as suas faixas num leitor simples com controlo total sobre a saída de áudio de cada sessão.",
        Accent.SIGNAL,
    ),
    Slide(
        "03 — DESCOBRIR",
        "Explora música do YouTube",
        "Pesquise e reproduza vídeos diretamente na app, lado a lado com as suas faixas locais.",
        Accent.CHANNEL_B,
    ),
)

@Composable
private fun resolveAccent(accent: Accent): Color = when (accent) {
    Accent.SIGNAL -> AppColors.Signal
    Accent.CHANNEL_B -> AppColors.ChannelB
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun OnboardingScreen(onFinish: () -> Unit) {
    val pagerState = rememberPagerState(pageCount = { slides.size })
    val coroutineScope = rememberCoroutineScope()
    val isLast = pagerState.currentPage == slides.lastIndex

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppColors.Bg)
            .padding(horizontal = 24.dp)
            .padding(top = 48.dp, bottom = 32.dp),
    ) {
        TextButton(
            onClick = onFinish,
            modifier = Modifier.align(Alignment.End)
        ) {
            Text("Saltar", color = AppColors.MutedDim, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        }

        Spacer(Modifier.weight(0.5f))

        HorizontalPager(
            state = pagerState,
            modifier = Modifier.weight(2f)
        ) { page ->
            val slide = slides[page]
            GlassCard(
                cornerRadius = 28.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    SplitWaveform(compact = false)
                    Spacer(Modifier.height(32.dp))
                    Text(
                        text = slide.eyebrow,
                        color = resolveAccent(slide.accent),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.5.sp,
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = slide.title,
                        color = AppColors.TextPrimary,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        lineHeight = 30.sp,
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = slide.body,
                        color = AppColors.Muted,
                        fontSize = 14.sp,
                        textAlign = TextAlign.Center,
                        lineHeight = 20.sp,
                    )
                }
            }
        }

        Spacer(Modifier.weight(0.5f))

        Row(
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            slides.forEachIndexed { i, _ ->
                val active = i == pagerState.currentPage
                val width by animateDpAsState(if (active) 24.dp else 8.dp, label = "dot-width")
                Box(
                    modifier = Modifier
                        .padding(horizontal = 4.dp)
                        .height(8.dp)
                        .width(width)
                        .background(
                            color = if (active) AppColors.Signal else AppColors.SurfaceRaised,
                            shape = RoundedCornerShape(50),
                        ),
                )
            }
        }

        Spacer(Modifier.height(28.dp))

        Button(
            onClick = {
                if (isLast) onFinish() else {
                    coroutineScope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),
            shape = RoundedCornerShape(18.dp),
            colors = ButtonDefaults.buttonColors(containerColor = AppColors.Signal),
        ) {
            Text(
                text = if (isLast) "Começar" else "Seguinte",
                color = Color(0xFF161206),
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
            )
        }
    }
}