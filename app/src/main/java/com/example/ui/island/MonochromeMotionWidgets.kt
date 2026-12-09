package com.example.ui.island

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.LocalObsidianGlass

/**
 * Monochrome 5-bar equalizer that mounts an infinite transition ONLY while actively animating.
 * When idle or paused, zero animation loops run in composition.
 */
@Composable
fun MonochromeEqualizerBars(
    isAnimating: Boolean,
    modifier: Modifier = Modifier,
    barHeight: Dp = 14.dp,
    barWidth: Dp = 2.dp
) {
    val glass = LocalObsidianGlass.current
    val eqDesc = stringResource(R.string.cd_signal_bars)

    if (!isAnimating) {
        // Completely static resting bars — zero animation overhead
        val staticFractions = listOf(0.28f, 0.52f, 0.36f, 0.62f, 0.28f)
        Row(
            modifier = modifier
                .height(barHeight)
                .semantics { contentDescription = eqDesc },
            horizontalArrangement = Arrangement.spacedBy(2.5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            staticFractions.forEach { fraction ->
                Box(
                    modifier = Modifier
                        .width(barWidth)
                        .height(barHeight * fraction)
                        .clip(RoundedCornerShape(1.dp))
                        .background(glass.mutedGraphite)
                )
            }
        }
        return
    }

    val transition = rememberInfiniteTransition(label = "monochrome_eq")
    val durations = listOf(460, 380, 540, 410, 500)
    val mins = listOf(0.22f, 0.30f, 0.18f, 0.28f, 0.20f)
    val maxs = listOf(0.88f, 1.00f, 0.78f, 0.96f, 0.84f)

    val animatedScales = durations.indices.map { i ->
        transition.animateFloat(
            initialValue = mins[i],
            targetValue = maxs[i],
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = durations[i],
                    delayMillis = i * 45,
                    easing = FastOutSlowInEasing
                ),
                repeatMode = RepeatMode.Reverse
            ),
            label = "eq_bar_$i"
        )
    }

    Row(
        modifier = modifier
            .height(barHeight)
            .semantics { contentDescription = eqDesc },
        horizontalArrangement = Arrangement.spacedBy(2.5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        animatedScales.forEachIndexed { index, scaleState ->
            val barColor = if (index % 2 == 1) glass.pureWhite else glass.brushedSilver
            Box(
                modifier = Modifier
                    .width(barWidth)
                    .height(barHeight)
                    .graphicsLayer {
                        scaleY = scaleState.value
                    }
                    .clip(RoundedCornerShape(1.dp))
                    .background(barColor)
            )
        }
    }
}

/**
 * Restrained monochrome ring pulse mounted ONLY while an incoming call is actively ringing.
 */
@Composable
fun MonochromeAcousticPulse(
    isRinging: Boolean,
    modifier: Modifier = Modifier,
    baseSize: Dp = 44.dp,
    content: @Composable () -> Unit
) {
    val glass = LocalObsidianGlass.current

    Box(
        modifier = modifier.size(baseSize + 14.dp),
        contentAlignment = Alignment.Center
    ) {
        if (isRinging) {
            val transition = rememberInfiniteTransition(label = "call_ring_pulse")
            val progress by transition.animateFloat(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 1500, easing = LinearEasing),
                    repeatMode = RepeatMode.Restart
                ),
                label = "ring_expand"
            )
            Box(
                modifier = Modifier
                    .size(baseSize)
                    .graphicsLayer {
                        val s = 1f + (progress * 0.34f)
                        scaleX = s
                        scaleY = s
                        alpha = (1f - progress) * 0.55f
                    }
                    .border(1.dp, glass.pureWhite, CircleShape)
            )
        }
        Box(
            modifier = Modifier.size(baseSize),
            contentAlignment = Alignment.Center
        ) {
            content()
        }
    }
}

/**
 * Sleek monochrome progress rail with optional interactive scrub support.
 */
@Composable
fun SmokedGlassProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    height: Dp = 4.dp,
    onSeek: ((Float) -> Unit)? = null
) {
    val glass = LocalObsidianGlass.current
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
            .then(if (onSeek != null) Modifier.height(20.dp) else Modifier.height(height))
            .then(gestureModifier),
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(height)
                .clip(RoundedCornerShape(height))
                .background(glass.recessedRail)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(clamped)
                    .height(height)
                    .clip(RoundedCornerShape(height))
                    .background(glass.activeTrackFill)
            )
        }
    }
}
