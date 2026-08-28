package com.duraojnr.auren.ui.splash

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.duraojnr.auren.ui.theme.AppColors
import kotlinx.coroutines.delay
import kotlin.math.sin

/**
 * Animated loading screen: a small equalizer of pulsing bars plus the
 * wordmark fading in. Auto-advances to onboarding after [durationMillis].
 */

@Composable
fun SplashScreen(durationMillis: Long = 1800L, onFinish: () -> Unit) {
    val wordmarkAlpha = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        wordmarkAlpha.animateTo(1f, animationSpec = tween(600))
        delay(durationMillis - 600)
        onFinish()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppColors.Bg),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        EqualizerLoader()
        Spacer(Modifier.height(20.dp))
        Text(
            text = "auren",
            color = AppColors.TextPrimary.copy(alpha = wordmarkAlpha.value),
            fontSize = 26.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 2.sp,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = "o teu som, os teus canais",
            color = AppColors.MutedDim.copy(alpha = wordmarkAlpha.value),
            fontSize = 12.sp,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun EqualizerLoader() {
    val signal = AppColors.Signal
    val channelB = AppColors.ChannelB
    val bars = listOf(signal, channelB, signal, channelB, signal)

    val transition = rememberInfiniteTransition(label = "splash-eq")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2 * Math.PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(1100, easing = LinearEasing),
        ),
        label = "eq-phase",
    )

    Row(
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.height(48.dp),
    ) {
        bars.forEachIndexed { i, color ->
            val h = (10 + 18 * (0.5f + 0.5f * sin(phase + i * 1.1f))).dp
            Box(
                modifier = Modifier
                    .width(6.dp)
                    .height(h)
                    .background(color, RoundedCornerShape(3.dp)),
            )
        }
    }
}