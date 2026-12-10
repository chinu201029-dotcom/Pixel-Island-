package com.example.ui.island

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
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

data class IslandCallbacks(
    val onToggleExpand: () -> Unit,
    val onCollapse: () -> Unit,
    val onSwapMinimalBubble: () -> Unit,
    val onMediaPrevious: () -> Unit,
    val onMediaPlayPause: () -> Unit,
    val onMediaNext: () -> Unit,
    val onMediaSeek: (Float) -> Unit,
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
 * Authentic iPhone-style pitch-black Dynamic Island surface supporting:
 * 1. Idle resting cutout pill
 * 2. Compact presentation (leading + trailing slots flanking camera punch-hole)
 * 3. Minimal split bubble presentation (primary pill + detached floating circle for 2 active tasks)
 * 4. Expanded presentation (elastic downward morph into full rounded control sheet)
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
    val isPressed by interactionSource.collectIsPressedAsState()

    val showMinimalBubble = primaryActivity != null && secondaryActivity != null && !isExpanded

    val targetCornerRadius by animateDpAsState(
        targetValue = when {
            isExpanded && primaryActivity is IslandActivity.Call && primaryActivity.phase == CallPhase.RINGING -> 38.dp
            isExpanded -> 36.dp
            else -> (calibration.compactHeightDp / 2f).dp
        },
        animationSpec = spring(
            dampingRatio = 0.74f,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "island_corner_radius"
    )

    val targetMinWidth by animateDpAsState(
        targetValue = when {
            isExpanded -> maxExpandedWidth
            primaryActivity == null -> calibration.compactWidthDp.dp
            else -> (calibration.compactWidthDp + 52f).dp
        },
        animationSpec = spring(
            dampingRatio = 0.72f,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "island_width"
    )

    val pressScale by animateFloatAsState(
        targetValue = if (isPressed && !isExpanded) 0.96f else 1f,
        animationSpec = spring(
            dampingRatio = 0.72f,
            stiffness = Spring.StiffnessMedium
        ),
        label = "island_press_scale"
    )

    val pillShape = RoundedCornerShape(targetCornerRadius)
    val cutoutGap = (calibration.compactWidthDp * 0.42f).coerceIn(40f, 76f).dp

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Primary Pitch-Black Dynamic Island Pill / Expanded Card
        Box(
            modifier = Modifier
                .graphicsLayer {
                    scaleX = pressScale
                    scaleY = pressScale
                    transformOrigin = TransformOrigin(0.5f, 0f)
                }
                .shadow(
                    elevation = if (isExpanded) 22.dp else 10.dp,
                    shape = pillShape,
                    ambientColor = colors.pillBlack,
                    spotColor = colors.pillBlack,
                    clip = false
                )
                .widthIn(min = targetMinWidth, max = maxExpandedWidth)
                .defaultMinSize(minHeight = calibration.compactHeightDp.dp)
                .then(
                    if (!isExpanded) Modifier.height(calibration.compactHeightDp.dp)
                    else Modifier.wrapContentHeight()
                )
                .clip(pillShape)
                .background(colors.pillBlack)
                .border(0.75.dp, colors.pillRim, pillShape)
                .animateContentSize(
                    animationSpec = spring(
                        dampingRatio = 0.74f,
                        stiffness = Spring.StiffnessMediumLow
                    ),
                    alignment = Alignment.TopCenter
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
                targetState = Triple(primaryActivity?.let { it::class }, isExpanded, (primaryActivity as? IslandActivity.Call)?.phase),
                transitionSpec = {
                    val enter = fadeIn(tween(180)) + scaleIn(
                        initialScale = 0.92f,
                        transformOrigin = TransformOrigin(0.5f, 0f),
                        animationSpec = spring(
                            dampingRatio = 0.76f,
                            stiffness = Spring.StiffnessMedium
                        )
                    )
                    val exit = fadeOut(tween(120)) + scaleOut(
                        targetScale = 0.94f,
                        transformOrigin = TransformOrigin(0.5f, 0f),
                        animationSpec = tween(120)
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
            enter = fadeIn(tween(180)) +
                scaleIn(
                    initialScale = 0.45f,
                    animationSpec = spring(
                        dampingRatio = 0.68f,
                        stiffness = Spring.StiffnessMedium
                    )
                ) +
                expandHorizontally(
                    expandFrom = Alignment.Start,
                    animationSpec = spring(
                        dampingRatio = 0.72f,
                        stiffness = Spring.StiffnessMedium
                    )
                ),
            exit = fadeOut(tween(130)) +
                scaleOut(targetScale = 0.5f, animationSpec = tween(130)) +
                shrinkHorizontally(shrinkTowards = Alignment.Start, animationSpec = tween(140))
        ) {
            secondaryActivity?.let { secondary ->
                Box(
                    modifier = Modifier
                        .size(calibration.compactHeightDp.dp)
                        .shadow(
                            elevation = 10.dp,
                            shape = CircleShape,
                            ambientColor = colors.pillBlack,
                            spotColor = colors.pillBlack
                        )
                        .clip(CircleShape)
                        .background(colors.pillBlack)
                        .border(0.75.dp, colors.pillRim, CircleShape)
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
