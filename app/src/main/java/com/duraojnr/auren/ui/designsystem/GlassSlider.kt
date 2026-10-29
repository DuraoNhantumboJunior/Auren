package com.duraojnr.auren.ui.designsystem

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.unit.dp
import com.duraojnr.auren.ui.theme.AppColors

/**
 * Playback scrubber in the style of iOS 26: a thin capsule at rest that
 * thickens while you drag ("lifts" on touch), with no thumb in the way.
 * [onValueChange] reports the live position while scrubbing (for the time
 * labels); [onValueChangeFinished] commits it — so seeking happens once,
 * on release, instead of on every pixel.
 */
@Composable
fun GlassSlider(
    value: Float,
    onValueChangeFinished: (Float) -> Unit,
    modifier: Modifier = Modifier,
    onValueChange: (Float?) -> Unit = {},
) {
    var dragging by remember { mutableStateOf(false) }
    var dragValue by remember { mutableFloatStateOf(value) }
    val shown = if (dragging) dragValue else value.coerceIn(0f, 1f)
    val reduceMotion = rememberReduceMotion()
    val trackHeight by animateDpAsState(if (dragging && !reduceMotion) 14.dp else 6.dp, label = "slider-lift")
    val commit by rememberUpdatedState(onValueChangeFinished)
    val preview by rememberUpdatedState(onValueChange)

    Box(
        modifier
            .fillMaxWidth()
            .height(32.dp)
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { start ->
                        dragging = true
                        dragValue = (start.x / size.width).coerceIn(0f, 1f)
                        preview(dragValue)
                    },
                    onDragEnd = { commit(dragValue); dragging = false; preview(null) },
                    onDragCancel = { dragging = false; preview(null) },
                ) { change, _ ->
                    dragValue = (change.position.x / size.width).coerceIn(0f, 1f)
                    preview(dragValue)
                }
            }
            .pointerInput(Unit) {
                detectTapGestures { tap -> commit((tap.x / size.width).coerceIn(0f, 1f)) }
            }
            .semantics {
                progressBarRangeInfo = ProgressBarRangeInfo(shown, 0f..1f)
                setProgress { target -> commit(target.coerceIn(0f, 1f)); true }
            },
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(trackHeight)
                .clip(CircleShape)
                .background(AppColors.SurfaceRaised)
        ) {
            Box(Modifier.fillMaxHeight().fillMaxWidth(shown).background(AppColors.TextPrimary))
        }
    }
}
