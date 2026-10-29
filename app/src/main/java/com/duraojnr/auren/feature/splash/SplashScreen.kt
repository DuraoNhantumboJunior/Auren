package com.duraojnr.auren.feature.splash

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.duraojnr.auren.R
import com.duraojnr.auren.ui.designsystem.rememberReduceMotion
import com.duraojnr.auren.ui.theme.AppColors
import kotlinx.coroutines.delay
import kotlin.math.sin

@Composable
fun SplashScreen(durationMillis: Long = 1800L, onFinish: () -> Unit) {
    val contentAlpha = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        contentAlpha.animateTo(1f, animationSpec = tween(600))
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
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.alpha(contentAlpha.value)
        ) {
            // Logotipo da aplicação
            Image(
                painter = painterResource(id = R.drawable.ic_auren),
                contentDescription = stringResource(R.string.app_logo),
                modifier = Modifier.size(64.dp)
            )

            Spacer(Modifier.height(24.dp))

            // Animação de Equalizador
            EqualizerLoader(animated = !rememberReduceMotion())

            Spacer(Modifier.height(24.dp))

            // Marca/Nome do App
            Text(
                text = "auren",
                style = MaterialTheme.typography.headlineMedium,
                color = AppColors.TextPrimary,
                letterSpacing = 3.sp,
            )

            Spacer(Modifier.height(6.dp))

            // Slogan/Subtítulo
            Text(
                text = stringResource(R.string.splash_tagline), // Ou "o teu som, os teus canais"
                style = MaterialTheme.typography.bodySmall,
                color = AppColors.Muted,
                textAlign = TextAlign.Center,
                letterSpacing = 0.5.sp
            )
        }
    }
}

@Composable
private fun EqualizerLoader(animated: Boolean) {
    val signal = AppColors.Signal
    val channelB = AppColors.ChannelB
    val bars = listOf(signal, channelB, signal, channelB, signal)

    val transition = rememberInfiniteTransition(label = "splash-eq")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2 * Math.PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(1100, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "eq-phase",
    )

    Row(
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.height(36.dp),
    ) {
        bars.forEachIndexed { i, color ->
            val h = if (animated) (10 + 16 * (0.5f + 0.5f * sin(phase + i * 1.1f))).dp else (14 + 4 * i % 3 * 4).dp
            Box(
                modifier = Modifier
                    .width(5.dp)
                    .height(h)
                    .background(color, RoundedCornerShape(3.dp)),
            )
        }
    }
}