package com.duraojnr.auren.ui.designsystem

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.duraojnr.auren.ui.theme.AppColors
import kotlin.math.sin

/**
 * Signature element: one trunk (the source audio) forking into two
 * coloured channels (the different output devices). Bars gently pulse
 * in a continuous loop, like a live audio meter.
 *
 * Colors are resolved once, in the composable body, and then only plain
 * Color values are captured into the Canvas draw scope — draw scopes are
 * not @Composable, so AppColors.X cannot be read directly inside them.
 */
@Composable
fun SplitWaveform(modifier: Modifier = Modifier, compact: Boolean = false, animated: Boolean = true) {
    val mutedDim = AppColors.MutedDim
    val signal = AppColors.Signal
    val channelB = AppColors.ChannelB

    val transition = rememberInfiniteTransition(label = "waveform-pulse")
    val phase by if (animated) {
        transition.animateFloat(
            initialValue = 0f,
            targetValue = (2 * Math.PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(2200, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "phase",
        )
    } else {
        androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(0f) }
    }

    val trunkBase = listOf(10f, 22f, 14f, 30f, 18f, 12f)
    val chanABase = listOf(16f, 24f, 12f, 28f, 20f, 10f)
    val chanBBase = listOf(12f, 26f, 16f, 22f, 14f, 24f)

    fun pulse(base: Float, index: Int): Float {
        if (!animated) return base
        val wobble = sin(phase + index * 0.9f) * 0.22f + 1f
        return base * wobble
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(if (compact) 64.dp else 128.dp)
    ) {
        val w = size.width
        val h = size.height
        val midY = h * 0.5f
        val topY = h * 0.22f
        val botY = h * 0.82f

        trunkBase.forEachIndexed { i, base ->
            val amp = pulse(base, i)
            val x = w * (0.02f + i * 0.05f)
            drawLine(
                color = mutedDim,
                start = Offset(x, midY - amp),
                end = Offset(x, midY + amp),
                strokeWidth = 4f,
                cap = StrokeCap.Round,
            )
        }

        chanABase.forEachIndexed { i, base ->
            val amp = pulse(base, i + 6)
            val t = i / (chanABase.size - 1f)
            val x = w * (0.42f + i * 0.09f)
            val y = midY - (midY - topY) * t
            val color = lerpColor(mutedDim, signal, t)
            drawLine(
                color = color,
                start = Offset(x, y - amp / 2),
                end = Offset(x, y + amp / 2),
                strokeWidth = 3.5f,
                cap = StrokeCap.Round,
            )
        }

        chanBBase.forEachIndexed { i, base ->
            val amp = pulse(base, i + 12)
            val t = i / (chanBBase.size - 1f)
            val x = w * (0.42f + i * 0.09f)
            val y = midY + (botY - midY) * t
            val color = lerpColor(mutedDim, channelB, t)
            drawLine(
                color = color,
                start = Offset(x, y - amp / 2),
                end = Offset(x, y + amp / 2),
                strokeWidth = 3.5f,
                cap = StrokeCap.Round,
            )
        }

        drawCircle(color = signal, radius = 7f, center = Offset(w * 0.86f, topY), style = Stroke(width = 3f))
        drawCircle(color = channelB, radius = 7f, center = Offset(w * 0.86f, botY), style = Stroke(width = 3f))
    }
}

private fun lerpColor(a: Color, b: Color, t: Float): Color {
    val tt = t.coerceIn(0f, 1f)
    return Color(
        red = a.red + (b.red - a.red) * tt,
        green = a.green + (b.green - a.green) * tt,
        blue = a.blue + (b.blue - a.blue) * tt,
        alpha = 1f,
    )
}