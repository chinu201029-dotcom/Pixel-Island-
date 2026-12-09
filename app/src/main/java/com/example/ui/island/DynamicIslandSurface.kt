package com.example.ui.island

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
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
import com.example.model.DockCorner
import com.example.model.IslandMode
import com.example.ui.theme.LocalObsidianGlass

data class IslandCallbacks(
    val onToggleExpand: () -> Unit,
    val onCollapse: () -> Unit,
    val onQuickMedia: () -> Unit,
    val onMediaPrevious: () -> Unit,
    val onMediaPlayPause: () -> Unit,
    val onMediaNext: () -> Unit,
    val onMediaSeek: (Float) -> Unit,
    val onNotificationOpen: () -> Unit,
    val onNotificationDismiss: () -> Unit,
    val onCallAnswer: () -> Unit,
    val onCallDeclineOrEnd: () -> Unit,
    val onCallToggleMute: () -> Unit
)

/**
 * Shared edge-fused smoked-glass Dynamic Island surface rendered identically in both
 * the in-app Studio Preview Stage and the live WindowManager system overlay.
 */
@Composable
fun DynamicIslandSurface(
    mode: IslandMode,
    isExpanded: Boolean,
    dockCorner: DockCorner,
    edgeInsetDp: Float,
    callbacks: IslandCallbacks,
    modifier: Modifier = Modifier,
    maxExpandedWidth: Dp = 336.dp
) {
    val glass = LocalObsidianGlass.current
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val radii = rememberAnimatedCornerRadii(
        dockCorner = dockCorner,
        isExpanded = isExpanded,
        edgeInsetDp = edgeInsetDp
    )
    val shape = radii.toShape()

    val targetMaxWidth = when {
        isExpanded -> maxExpandedWidth
        mode is IslandMode.Idle -> 178.dp
        mode is IslandMode.Media -> 228.dp
        mode is IslandMode.Notification -> 236.dp
        mode is IslandMode.IncomingCall -> 236.dp
        else -> 210.dp
    }

    val animatedMaxWidth by animateDpAsState(
        targetValue = targetMaxWidth,
        animationSpec = spring(
            dampingRatio = 0.80f,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "island_width"
    )

    val pressScale by animateFloatAsState(
        targetValue = if (isPressed && !isExpanded) 0.975f else 1f,
        animationSpec = spring(
            dampingRatio = 0.78f,
            stiffness = Spring.StiffnessMedium
        ),
        label = "island_press_scale"
    )

    val transformOrigin = remember(dockCorner) {
        TransformOrigin(
            pivotFractionX = when {
                dockCorner.touchesStart -> 0f
                dockCorner.touchesEnd -> 1f
                else -> 0.5f
            },
            pivotFractionY = if (dockCorner.touchesBottom) 1f else 0f
        )
    }

    val verticalDirection = if (dockCorner.touchesBottom) 1 else -1

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
                this.transformOrigin = transformOrigin
            }
            .shadow(
                elevation = if (isExpanded) 18.dp else 10.dp,
                shape = shape,
                ambientColor = glass.canvasVoid,
                spotColor = glass.canvasVoid,
                clip = false
            )
            .widthIn(min = 136.dp, max = animatedMaxWidth)
            .wrapContentHeight()
            .clip(shape)
            .background(brush = glass.smokedGlassFillBrush)
            .smokedGlassSpecularBorder(
                radii = radii,
                dockCorner = dockCorner,
                edgeInsetDp = edgeInsetDp,
                topHighlightColor = glass.specularBorderTop,
                bottomHighlightColor = glass.specularBorderBottom,
                innerSheenColor = glass.pureWhite.copy(alpha = 0.055f)
            )
            .animateContentSize(
                animationSpec = spring(
                    dampingRatio = 0.80f,
                    stiffness = Spring.StiffnessMediumLow
                ),
                alignment = dockCorner.composeAlignment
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
                contentDescription = if (isExpanded) "Expanded Obsidian Island" else "Compact Obsidian Island"
            }
            .testTag("dynamic_island_surface"),
        contentAlignment = Alignment.Center
    ) {
        AnimatedContent(
            targetState = Pair(mode::class, isExpanded),
            transitionSpec = {
                val enter = fadeIn(tween(190)) +
                    slideInVertically(
                        animationSpec = spring(
                            dampingRatio = 0.84f,
                            stiffness = Spring.StiffnessMedium
                        ),
                        initialOffsetY = { fullHeight -> verticalDirection * (fullHeight / 6) }
                    ) +
                    scaleIn(
                        initialScale = 0.96f,
                        transformOrigin = transformOrigin,
                        animationSpec = tween(200)
                    )
                val exit = fadeOut(tween(130)) +
                    slideOutVertically(
                        animationSpec = tween(140),
                        targetOffsetY = { fullHeight -> verticalDirection * (fullHeight / 8) }
                    ) +
                    scaleOut(
                        targetScale = 0.97f,
                        transformOrigin = transformOrigin,
                        animationSpec = tween(130)
                    )
                enter togetherWith exit
            },
            label = "island_mode_content"
        ) { (_, expanded) ->
            when (mode) {
                is IslandMode.Idle -> {
                    if (expanded) {
                        IdleExpandedContent(
                            mode = mode,
                            dockCorner = dockCorner,
                            edgeInsetDp = edgeInsetDp,
                            onCollapse = callbacks.onCollapse,
                            onQuickMedia = callbacks.onQuickMedia
                        )
                    } else {
                        IdleCompactContent(mode = mode)
                    }
                }
                is IslandMode.Media -> {
                    if (expanded) {
                        MediaExpandedContent(
                            mode = mode,
                            onPrevious = callbacks.onMediaPrevious,
                            onPlayPause = callbacks.onMediaPlayPause,
                            onNext = callbacks.onMediaNext,
                            onSeek = callbacks.onMediaSeek,
                            onCollapse = callbacks.onCollapse
                        )
                    } else {
                        MediaCompactContent(mode = mode)
                    }
                }
                is IslandMode.Notification -> {
                    if (expanded) {
                        NotificationExpandedContent(
                            mode = mode,
                            onOpen = callbacks.onNotificationOpen,
                            onDismiss = callbacks.onNotificationDismiss
                        )
                    } else {
                        NotificationCompactContent(mode = mode)
                    }
                }
                is IslandMode.IncomingCall -> {
                    if (expanded) {
                        CallExpandedContent(
                            mode = mode,
                            onAnswer = callbacks.onCallAnswer,
                            onDeclineOrEnd = callbacks.onCallDeclineOrEnd,
                            onToggleMute = callbacks.onCallToggleMute,
                            onCollapse = callbacks.onCollapse
                        )
                    } else {
                        CallCompactContent(mode = mode)
                    }
                }
            }
        }
    }
}
