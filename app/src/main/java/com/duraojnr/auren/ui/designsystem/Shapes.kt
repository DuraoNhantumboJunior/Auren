package com.duraojnr.auren.ui.designsystem

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Concentric shape for something nested inside a rounded container:
 * inner radius = parent radius − inset, so both curves share a centre and
 * corners never look pinched or flared. Falls back to [fallback] when the
 * inset is larger than the parent radius.
 */
fun concentricShape(parentRadius: Dp, inset: Dp, fallback: Dp = 4.dp): Shape {
    val radius = parentRadius - inset
    return RoundedCornerShape(if (radius > 0.dp) radius else fallback)
}
