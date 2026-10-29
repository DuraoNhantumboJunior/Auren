package com.duraojnr.auren.ui.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.duraojnr.auren.ui.theme.AppColors
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect

/**
 * Plain, solid surface for the CONTENT layer (track rows, album cards,
 * grouped settings). Deliberately no translucency, border or shadow:
 * glass is reserved for the navigation layer that floats above content,
 * so content stays calm and the floating chrome stays distinct.
 */
@Composable
fun ContentCard(
    modifier: Modifier = Modifier,
    shape: Shape = MaterialTheme.shapes.medium,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier = modifier
            .clip(shape)
            .background(AppColors.Surface),
        content = content,
    )
}

/** Where each glass piece sits, relative to its [GlassGroup]. */
internal data class GlassPieceBounds(val bounds: Rect, val cornerRadiusPx: Float)

@Stable
class GlassGroupScope internal constructor() {
    internal val pieces = mutableStateMapOf<Any, GlassPieceBounds>()
    internal var origin by mutableStateOf(Offset.Zero)
}

/**
 * Glass for the navigation layer (tab bar, side rail, mini-player), with
 * REAL backdrop blur of the content marked `Modifier.hazeSource(hazeState)`.
 *
 * Nearby pieces of glass must live in ONE group: the blur is sampled and
 * rendered once for the whole group, clipped to the union of its pieces,
 * so neighbouring pieces always share the same tint and adaptation and
 * the GPU does a single pass instead of one per piece.
 *
 * Adapts for legibility: with the system "high contrast" setting the tint
 * and edges get stronger; where blur isn't available the fallback tint is
 * near-opaque so content behind never fights with the bar's text.
 */
@Composable
fun GlassGroup(
    hazeState: HazeState,
    modifier: Modifier = Modifier,
    content: @Composable GlassGroupScope.() -> Unit,
) {
    val highContrast = rememberHighContrast()
    val scope = remember { GlassGroupScope() }
    val shape = PiecesShape(scope.pieces.values.toList(), scope.origin)

    Box(modifier.onGloballyPositioned { scope.origin = it.boundsInRoot().topLeft }) {
        // Uma só camada de vidro atrás de todas as peças, recortada à forma de cada uma
        Box(
            Modifier
                .matchParentSize()
                .clip(shape)
                .hazeEffect(
                    state = hazeState,
                    style = HazeStyle(
                        tints = listOf(HazeTint(AppColors.Surface.copy(alpha = if (highContrast) 0.9f else 0.6f))),
                        blurRadius = 24.dp,
                        noiseFactor = 0.08f,
                        fallbackTint = HazeTint(AppColors.Surface.copy(alpha = 0.96f)),
                    ),
                )
        )
        scope.content()
    }
}

/**
 * One piece of glass inside a [GlassGroup]: registers its shape and draws its edge.
 * [cornerRadius] null = capsule (radius is half the short side), the shape to
 * use for floating chrome near the screen edges.
 */
@Composable
fun GlassGroupScope.GlassPiece(
    key: Any,
    cornerRadius: Dp?,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val highContrast = rememberHighContrast()
    val radiusPx = cornerRadius?.let { with(LocalDensity.current) { it.toPx() } }
    val shape = if (cornerRadius == null) CircleShape else RoundedCornerShape(cornerRadius)
    DisposableEffect(key) { onDispose { pieces.remove(key) } }

    Box(
        modifier = modifier
            .onGloballyPositioned {
                val bounds = it.boundsInRoot()
                pieces[key] = GlassPieceBounds(bounds, radiusPx ?: (bounds.minDimension / 2f))
            }
            .clip(shape)
            .border(
                width = if (highContrast) 1.dp else 0.5.dp,
                color = AppColors.TextPrimary.copy(alpha = if (highContrast) 0.5f else 0.12f),
                shape = shape,
            ),
        content = content,
    )
}

/** Union of rounded rectangles — the outline of every piece in a group. */
private class PiecesShape(private val pieces: List<GlassPieceBounds>, private val origin: Offset) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline =
        Outline.Generic(
            Path().apply {
                pieces.forEach { piece ->
                    addRoundRect(RoundRect(piece.bounds.translate(-origin), CornerRadius(piece.cornerRadiusPx)))
                }
            }
        )
}
