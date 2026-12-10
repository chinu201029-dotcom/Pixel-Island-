package com.example.ui.island

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.LocalIslandColors

/**
 * Multi-bar iOS Dynamic Island waveform visualizer.
 * Mounts an animation loop ONLY when isAnimating is true (zero idle overhead).
 */
@Composable
fun DynamicWaveformBars(
    isAnimating: Boolean,
    barColors: List<Color>,
    modifier: Modifier = Modifier,
    barHeight: Dp = 15.dp,
    barWidth: Dp = 2.4.dp,
    barSpacing: Dp = 2.dp
) {
    val eqDesc = stringResource(R.string.cd_signal_bars)
    val count = barColors.size.coerceAtLeast(4)

    if (!isAnimating) {
        val restFractions = listOf(0.28f, 0.48f, 0.34f, 0.56f, 0.38f, 0.26f)
        Row(
            modifier = modifier
                .height(barHeight)
                .semantics { contentDescription = eqDesc },
            horizontalArrangement = Arrangement.spacedBy(barSpacing),
            verticalAlignment = Alignment.CenterVertically
        ) {
            repeat(count) { idx ->
                val color = barColors[idx % barColors.size]
                Box(
                    modifier = Modifier
                        .width(barWidth)
                        .height(barHeight * restFractions[idx % restFractions.size])
                        .clip(RoundedCornerShape(2.dp))
                        .background(color.copy(alpha = 0.5f))
                )
            }
        }
        return
    }

    val transition = rememberInfiniteTransition(label = "island_waveform")
    val durations = listOf(420, 340, 490, 370, 460, 390)
    val minVals = listOf(0.20f, 0.30f, 0.24f, 0.32f, 0.22f, 0.26f)
    val maxVals = listOf(0.86f, 1.00f, 0.78f, 0.96f, 0.88f, 0.76f)

    val scales = List(count) { idx ->
        transition.animateFloat(
            initialValue = minVals[idx % minVals.size],
            targetValue = maxVals[idx % maxVals.size],
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = durations[idx % durations.size],
                    delayMillis = idx * 42,
                    easing = FastOutSlowInEasing
                ),
                repeatMode = RepeatMode.Reverse
            ),
            label = "wave_$idx"
        )
    }

    Row(
        modifier = modifier
            .height(barHeight)
            .semantics { contentDescription = eqDesc },
        horizontalArrangement = Arrangement.spacedBy(barSpacing),
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(count) { idx ->
            val color = barColors[idx % barColors.size]
            Box(
                modifier = Modifier
                    .width(barWidth)
                    .height(barHeight)
                    .graphicsLayer { scaleY = scales[idx].value }
                    .clip(RoundedCornerShape(2.dp))
                    .background(color)
            )
        }
    }
}

/**
 * Apple-style circular progress ring for Charging, Earbuds battery, and Timer gauges.
 */
@Composable
fun CircularChargeRing(
    progress: Float,
    color: Color,
    modifier: Modifier = Modifier,
    size: Dp = 20.dp,
    strokeWidth: Dp = 2.6.dp,
    trackColor: Color = color.copy(alpha = 0.24f),
    centerContent: (@Composable () -> Unit)? = null
) {
    val clamped = progress.coerceIn(0f, 1f)
    val ringDesc = stringResource(R.string.cd_battery_ring)

    Box(
        modifier = modifier
            .size(size)
            .semantics { contentDescription = ringDesc },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(size)) {
            val stroke = Stroke(width = strokeWidth.toPx(), cap = StrokeCap.Round)
            drawArc(
                color = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                style = stroke
            )
            drawArc(
                color = color,
                startAngle = -90f,
                sweepAngle = 360f * clamped,
                useCenter = false,
                style = stroke
            )
        }
        centerContent?.invoke()
    }
}

/**
 * Interactive pill scrub bar used for Media playback, Notification transfers, and Torch brightness.
 */
@Composable
fun IslandScrubBar(
    progress: Float,
    activeColor: Color,
    modifier: Modifier = Modifier,
    height: Dp = 5.dp,
    trackColor: Color = LocalIslandColors.current.trackRail,
    onSeek: ((Float) -> Unit)? = null
) {
    val clamped = progress.coerceIn(0f, 1f)
    val gestureModifier = if (onSeek != null) {
        Modifier
            .pointerInput(onSeek) {
                detectTapGestures { offset ->
                    if (size.width > 0) {
                        onSeek((offset.x / size.width.toFloat()).coerceIn(0f, 1f))
                    }
                }
            }
            .pointerInput(onSeek) {
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    if (size.width > 0) {
                        onSeek((change.position.x / size.width.toFloat()).coerceIn(0f, 1f))
                    }
                }
            }
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .then(if (onSeek != null) Modifier.height(maxOf(height, 26.dp)) else Modifier.height(height))
            .then(gestureModifier),
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(height)
                .clip(RoundedCornerShape(height))
                .background(trackColor)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(clamped)
                    .height(height)
                    .clip(RoundedCornerShape(height))
                    .background(activeColor)
            )
        }
    }
}
