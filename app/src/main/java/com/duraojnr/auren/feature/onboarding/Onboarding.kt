package com.duraojnr.auren.feature.onboarding

import androidx.annotation.StringRes
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.duraojnr.auren.R
import com.duraojnr.auren.ui.designsystem.PrimaryButton
import com.duraojnr.auren.ui.designsystem.ContentCard
import com.duraojnr.auren.ui.designsystem.SplitWaveform
import com.duraojnr.auren.ui.designsystem.rememberReduceMotion
import com.duraojnr.auren.ui.theme.AppColors
import kotlinx.coroutines.launch

private enum class Accent { SIGNAL, CHANNEL_B }

private data class Slide(
    @param:StringRes val eyebrow: Int,
    @param:StringRes val title: Int,
    @param:StringRes val body: Int,
    val accent: Accent,
)

private val slides = listOf(
    Slide(R.string.onboarding_1_eyebrow, R.string.onboarding_1_title, R.string.onboarding_1_body, Accent.SIGNAL),
    Slide(R.string.onboarding_2_eyebrow, R.string.onboarding_2_title, R.string.onboarding_2_body, Accent.SIGNAL),
    Slide(R.string.onboarding_3_eyebrow, R.string.onboarding_3_title, R.string.onboarding_3_body, Accent.CHANNEL_B),
)

@Composable
private fun resolveAccent(accent: Accent): Color = when (accent) {
    Accent.SIGNAL -> AppColors.Signal
    Accent.CHANNEL_B -> AppColors.ChannelB
}

@Composable
fun OnboardingScreen(onFinish: () -> Unit) {
    val pagerState = rememberPagerState(pageCount = { slides.size })
    val coroutineScope = rememberCoroutineScope()
    val isLast = pagerState.currentPage == slides.lastIndex
    val reduceMotion = rememberReduceMotion()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppColors.Bg)
            .systemBarsPadding()
            .padding(horizontal = 24.dp)
            .padding(top = 16.dp, bottom = 24.dp),
    ) {
        TextButton(
            onClick = onFinish,
            modifier = Modifier.align(Alignment.End)
        ) {
            Text(stringResource(R.string.onboarding_skip), style = MaterialTheme.typography.labelLarge, color = AppColors.Muted)
        }

        Spacer(Modifier.weight(0.5f))

        HorizontalPager(
            state = pagerState,
            modifier = Modifier.weight(2f)
        ) { page ->
            val slide = slides[page]
            ContentCard(
                shape = MaterialTheme.shapes.extraLarge,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    // Texto alinhado à esquerda: lê-se melhor do que centrado
                    horizontalAlignment = Alignment.Start,
                    verticalArrangement = Arrangement.Center
                ) {
                    SplitWaveform(compact = false, animated = !reduceMotion)
                    Spacer(Modifier.height(32.dp))
                    Text(
                        text = stringResource(slide.eyebrow),
                        style = MaterialTheme.typography.labelSmall,
                        color = resolveAccent(slide.accent),
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = stringResource(slide.title),
                        style = MaterialTheme.typography.headlineSmall,
                        color = AppColors.TextPrimary,
                        textAlign = TextAlign.Start,
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = stringResource(slide.body),
                        style = MaterialTheme.typography.bodyMedium,
                        color = AppColors.Muted,
                        textAlign = TextAlign.Start,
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
                val width by animateDpAsState(
                    targetValue = if (active) 24.dp else 8.dp,
                    animationSpec = if (reduceMotion) snap() else spring(),
                    label = "dot-width",
                )
                Box(
                    modifier = Modifier
                        .padding(horizontal = 4.dp)
                        .height(8.dp)
                        .width(width)
                        .background(
                            color = if (active) AppColors.TextPrimary else AppColors.SurfaceRaised,
                            shape = RoundedCornerShape(50),
                        ),
                )
            }
        }

        Spacer(Modifier.height(28.dp))

        PrimaryButton(
            text = stringResource(if (isLast) R.string.onboarding_start else R.string.onboarding_next),
            onClick = {
                if (isLast) onFinish() else {
                    coroutineScope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                }
            },
            modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp),
        )
    }
}
