package com.example.ui.island

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.model.DockCorner

@Immutable
data class CornerRadiiSpec(
    val topStart: Dp,
    val topEnd: Dp,
    val bottomEnd: Dp,
    val bottomStart: Dp
) {
    fun toShape(): RoundedCornerShape = RoundedCornerShape(
        topStart = topStart,
        topEnd = topEnd,
        bottomEnd = bottomEnd,
        bottomStart = bottomStart
    )
}

/**
 * Computes edge-fused geometric corner radii.
 * When edgeInsetDp is near 0dp (<= 1.5dp), corners abutting a screen bezel remain strictly 0dp (flush),
 * while inner screen-facing corners curve with sharp-rounded geometric radii that expand smoothly.
 * As edgeInsetDp grows, bezel-facing corners interpolate smoothly into a floating capsule.
 */
fun computeTargetCornerRadii(
    dockCorner: DockCorner,
    isExpanded: Boolean,
    edgeInsetDp: Float
): CornerRadiiSpec {
    val innerRadius = if (isExpanded) 26f else 20f
    val floatFactor = ((edgeInsetDp - 1.5f) / 10.5f).coerceIn(0f, 1f)
    val bezelRadius = innerRadius * floatFactor

    val topStartFlush = dockCorner.touchesTop || dockCorner.touchesStart
    val topEndFlush = dockCorner.touchesTop || dockCorner.touchesEnd
    val bottomEndFlush = dockCorner.touchesBottom || dockCorner.touchesEnd
    val bottomStartFlush = dockCorner.touchesBottom || dockCorner.touchesStart

    return CornerRadiiSpec(
        topStart = (if (topStartFlush) bezelRadius else innerRadius).dp,
        topEnd = (if (topEndFlush) bezelRadius else innerRadius).dp,
        bottomEnd = (if (bottomEndFlush) bezelRadius else innerRadius).dp,
        bottomStart = (if (bottomStartFlush) bezelRadius else innerRadius).dp
    )
}

@Composable
fun rememberAnimatedCornerRadii(
    dockCorner: DockCorner,
    isExpanded: Boolean,
    edgeInsetDp: Float
): CornerRadiiSpec {
    val target = computeTargetCornerRadii(dockCorner, isExpanded, edgeInsetDp)
    val motionSpec = spring<Dp>(
        dampingRatio = 0.82f,
        stiffness = Spring.StiffnessMediumLow
    )
    val topStart by animateDpAsState(target.topStart, motionSpec, label = "r_ts")
    val topEnd by animateDpAsState(target.topEnd, motionSpec, label = "r_te")
    val bottomEnd by animateDpAsState(target.bottomEnd, motionSpec, label = "r_be")
    val bottomStart by animateDpAsState(target.bottomStart, motionSpec, label = "r_bs")

    return CornerRadiiSpec(topStart, topEnd, bottomEnd, bottomStart)
}

/**
 * Draws a crisp 1dp silver-white specular border around the smoked-glass silhouette,
 * keeping bezel-fused outer edges visually flush when edgeInsetDp <= 1.5dp.
 */
fun Modifier.smokedGlassSpecularBorder(
    radii: CornerRadiiSpec,
    dockCorner: DockCorner,
    edgeInsetDp: Float,
    topHighlightColor: Color,
    bottomHighlightColor: Color,
    innerSheenColor: Color
): Modifier = this.drawWithContent {
    drawContent()

    val strokePx = 1.dp.toPx()
    val halfStroke = strokePx / 2f
    val isFlush = edgeInsetDp <= 1.5f

    // Expand flush edges slightly outside clip bounds so border lines only appear on exposed inner edges
    val left = if (isFlush && dockCorner.touchesStart) -strokePx * 2f else halfStroke
    val top = if (isFlush && dockCorner.touchesTop) -strokePx * 2f else halfStroke
    val right = if (isFlush && dockCorner.touchesEnd) size.width + strokePx * 2f else size.width - halfStroke
    val bottom = if (isFlush && dockCorner.touchesBottom) size.height + strokePx * 2f else size.height - halfStroke

    val roundRect = RoundRect(
        rect = Rect(left, top, right, bottom),
        topLeft = CornerRadius(radii.topStart.toPx(), radii.topStart.toPx()),
        topRight = CornerRadius(radii.topEnd.toPx(), radii.topEnd.toPx()),
        bottomRight = CornerRadius(radii.bottomEnd.toPx(), radii.bottomEnd.toPx()),
        bottomLeft = CornerRadius(radii.bottomStart.toPx(), radii.bottomStart.toPx())
    )

    val outlinePath = Path().apply { addRoundRect(roundRect) }

    // Subtle internal optical glass top sheen
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(innerSheenColor, Color.Transparent),
            startY = 0f,
            endY = size.height * 0.42f
        )
    )

    // Crisp 1dp silver-white directional specular rim
    drawPath(
        path = outlinePath,
        brush = Brush.linearGradient(
            colors = listOf(topHighlightColor, bottomHighlightColor),
            start = Offset(0f, 0f),
            end = Offset(size.width, size.height)
        ),
        style = Stroke(width = strokePx)
    )
}
