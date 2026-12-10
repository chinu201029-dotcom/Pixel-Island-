package com.example.ui.island

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.model.CallPhase
import com.example.model.CutoutCalibration
import com.example.model.IslandActivity
import com.example.ui.theme.LocalIslandColors

@Immutable
data class IslandCallbacks(
    val onToggleExpand: () -> Unit,
    val onCollapse: () -> Unit,
    val onSwapMinimalBubble: () -> Unit,
    val onMediaPrevious: () -> Unit,
    val onMediaPlayPause: () -> Unit,
    val onMediaNext: () -> Unit,
    val onMediaSeek: (Float) -> Unit,
    val onMediaOpenApp: () -> Unit,
    val onNotificationOpen: () -> Unit,
    val onNotificationDismiss: () -> Unit,
    val onCallAnswer: () -> Unit,
    val onCallDeclineOrEnd: () -> Unit,
    val onCallToggleMute: () -> Unit,
    val onCallToggleSpeaker: () -> Unit,
    val onTorchToggle: () -> Unit,
    val onTorchBrightnessChanged: (Float) -> Unit,
    val onTimerToggle: () -> Unit,
    val onTimerAddMinute: () -> Unit,
    val onTimerCancel: () -> Unit
)

/**
 * High-performance, jank-free pitch-black Dynamic Island surface.
 * Eliminates WindowManager shadow reallocation and double-measure animation fighting
 * for crisp, responsive 60/120Hz motion across Idle, Compact, Minimal Split, and Expanded modes.
 */
@Composable
fun DynamicIslandSurface(
    primaryActivity: IslandActivity?,
    secondaryActivity: IslandActivity?,
    isExpanded: Boolean,
    calibration: CutoutCalibration,
    callbacks: IslandCallbacks,
    modifier: Modifier = Modifier,
    maxExpandedWidth: Dp = 348.dp
) {
    val colors = LocalIslandColors.current
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }

    val showMinimalBubble = primaryActivity != null && secondaryActivity != null && !isExpanded

    // Single crisp corner radius animation (no shadow pass, no fighting width animations)
    val cornerRadius by animateDpAsState(
        targetValue = when {
            isExpanded && primaryActivity is IslandActivity.Call && primaryActivity.phase == CallPhase.RINGING -> 38.dp
            isExpanded -> 36.dp
            else -> (calibration.compactHeightDp / 2f).dp
        },
        animationSpec = spring(
            dampingRatio = 0.80f,
            stiffness = Spring.StiffnessMedium
        ),
        label = "island_radius"
    )

    val pillShape = RoundedCornerShape(cornerRadius)
    val cutoutGap = (calibration.compactWidthDp * 0.40f).coerceIn(38f, 72f).dp

    val targetMinWidth = when {
        isExpanded -> maxExpandedWidth
        primaryActivity == null -> calibration.compactWidthDp.dp
        else -> (calibration.compactWidthDp + 48f).dp
    }

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Primary Pitch-Black Dynamic Island Pill / Expanded Card
        Box(
            modifier = Modifier
                .clip(pillShape)
                .background(colors.pillBlack)
                .border(0.8.dp, colors.pillRim, pillShape)
                .animateContentSize(
                    animationSpec = spring(
                        dampingRatio = 0.78f,
                        stiffness = Spring.StiffnessMedium
                    ),
                    alignment = Alignment.TopCenter
                )
                .widthIn(min = targetMinWidth, max = maxExpandedWidth)
                .defaultMinSize(minHeight = calibration.compactHeightDp.dp)
                .then(
                    if (!isExpanded) Modifier.height(calibration.compactHeightDp.dp)
                    else Modifier.wrapContentHeight()
                )
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        callbacks.onToggleExpand()
                    }
                )
                .semantics {
                    contentDescription = if (isExpanded) "Expanded Dynamic Island" else "Compact Dynamic Island"
                }
                .testTag("dynamic_island_surface"),
            contentAlignment = Alignment.Center
        ) {
            AnimatedContent(
                targetState = Triple(
                    primaryActivity?.let { it::class },
                    isExpanded,
                    (primaryActivity as? IslandActivity.Call)?.phase
                ),
                transitionSpec = {
                    val enter = fadeIn(tween(150)) + scaleIn(
                        initialScale = 0.94f,
                        transformOrigin = TransformOrigin(0.5f, 0f),
                        animationSpec = tween(170)
                    )
                    val exit = fadeOut(tween(100)) + scaleOut(
                        targetScale = 0.96f,
                        transformOrigin = TransformOrigin(0.5f, 0f),
                        animationSpec = tween(100)
                    )
                    enter togetherWith exit
                },
                label = "dynamic_island_content"
            ) { (_, expanded, _) ->
                when {
                    primaryActivity == null -> IdleCutoutPillContent()
                    expanded -> ExpandedActivityContent(
                        activity = primaryActivity,
                        callbacks = callbacks
                    )
                    else -> CompactActivityContent(
                        activity = primaryActivity,
                        cutoutGap = cutoutGap
                    )
                }
            }
        }

        // Detached Minimal Circular Bubble (for 2 simultaneous activities)
        AnimatedVisibility(
            visible = showMinimalBubble,
            enter = fadeIn(tween(150)) +
                scaleIn(
                    initialScale = 0.5f,
                    animationSpec = spring(
                        dampingRatio = 0.74f,
                        stiffness = Spring.StiffnessMedium
                    )
                ) +
                expandHorizontally(
                    expandFrom = Alignment.Start,
                    animationSpec = spring(
                        dampingRatio = 0.78f,
                        stiffness = Spring.StiffnessMedium
                    )
                ),
            exit = fadeOut(tween(110)) +
                scaleOut(targetScale = 0.55f, animationSpec = tween(110)) +
                shrinkHorizontally(shrinkTowards = Alignment.Start, animationSpec = tween(120))
        ) {
            secondaryActivity?.let { secondary ->
                Box(
                    modifier = Modifier
                        .size(calibration.compactHeightDp.dp)
                        .clip(CircleShape)
                        .background(colors.pillBlack)
                        .border(0.8.dp, colors.pillRim, CircleShape)
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            callbacks.onSwapMinimalBubble()
                        }
                        .semantics {
                            contentDescription = "Minimal secondary activity bubble"
                        }
                        .testTag("dynamic_island_minimal_bubble"),
                    contentAlignment = Alignment.Center
                ) {
                    MinimalBubbleContent(activity = secondary)
                }
            }
        }
    }
}
