package com.example.ui.island

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.LocalIslandColors
import kotlin.math.PI
import kotlin.math.sin

/**
 * Zero-recomposition GPU Canvas waveform visualizer.
 * Reads a single phase float strictly inside onDraw (Draw-phase only -> 0 recompositions/sec, 120fps smooth).
 * Mounts zero animation loops when isAnimating == false.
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
    val totalWidth = (barWidth * count) + (barSpacing * (count - 1))

    val phaseState = if (isAnimating) {
        val transition = rememberInfiniteTransition(label = "island_wave_phase")
        transition.animateFloat(
            initialValue = 0f,
            targetValue = (2.0 * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 920, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "phase"
        )
    } else {
        null
    }

    Canvas(
        modifier = modifier
            .width(totalWidth)
            .height(barHeight)
            .semantics { contentDescription = eqDesc }
    ) {
        val barW = barWidth.toPx()
        val gap = barSpacing.toPx()
        val corner = CornerRadius(barW / 2f, barW / 2f)
        val phase = phaseState?.value

        val restFractions = floatArrayOf(0.30f, 0.50f, 0.36f, 0.58f, 0.40f, 0.28f)
        val freqMultipliers = floatArrayOf(1.0f, 1.4f, 1.15f, 1.6f, 1.25f, 1.5f)
        val phaseOffsets = floatArrayOf(0.0f, 1.1f, 2.3f, 0.6f, 1.8f, 2.9f)

        for (i in 0 until count) {
            val fraction = if (phase != null) {
                val wave = (sin((phase * freqMultipliers[i % 6]) + phaseOffsets[i % 6]) + 1f) * 0.5f
                0.22f + (wave * 0.78f)
            } else {
                restFractions[i % restFractions.size]
            }
            val h = (size.height * fraction).coerceAtLeast(barW)
            val topY = (size.height - h) * 0.5f
            val x = i * (barW + gap)
            val color = barColors[i % barColors.size].let { if (phase == null) it.copy(alpha = 0.48f) else it }

            drawRoundRect(
                color = color,
                topLeft = Offset(x, topY),
                size = Size(barW, h),
                cornerRadius = corner
            )
        }
    }
}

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
