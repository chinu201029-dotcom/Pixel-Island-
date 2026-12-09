package com.example.lockscreen

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.IslandMode
import com.example.model.IslandUiState
import com.example.ui.island.DynamicIslandSurface
import com.example.ui.island.IslandCallbacks
import com.example.ui.island.MonochromePillButton
import com.example.ui.theme.LocalObsidianGlass
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Monochrome Lock-Screen Companion experience shared by both the keyguard-aware
 * LockScreenCompanionActivity and the in-app Wake Simulator.
 */
@Composable
fun LockScreenCompanionScreen(
    uiState: IslandUiState,
    isSimulator: Boolean,
    callbacks: IslandCallbacks,
    onDismissCompanion: () -> Unit,
    onTriggerMode: ((String) -> Unit)? = null
) {
    val glass = LocalObsidianGlass.current
    val timeText = remember { SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date()) }
    val dateText = remember {
        SimpleDateFormat("EEE, MMM dd", Locale.getDefault()).format(Date()).uppercase(Locale.ROOT)
    }

    if (isSimulator) {
        BackHandler(onBack = onDismissCompanion)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        glass.canvasVoid,
                        MaterialTheme.colorScheme.background,
                        glass.canvasVoid
                    )
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 560.dp)
                .align(Alignment.Center)
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Keyguard Status Header
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(100.dp))
                        .background(glass.recessedRail.copy(alpha = 0.7f))
                        .border(0.75.dp, glass.specularBorderTop, RoundedCornerShape(100.dp))
                        .padding(horizontal = 14.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = if (uiState.isDeviceLocked || isSimulator) Icons.Filled.Lock else Icons.Filled.LockOpen,
                        contentDescription = null,
                        tint = glass.pureWhite,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = if (isSimulator) {
                            "LOCK-SCREEN WAKE SIMULATOR"
                        } else {
                            "KEYGUARD COMPANION ACTIVE"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = glass.pureWhite
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = timeText,
                    style = MaterialTheme.typography.displayLarge,
                    color = glass.pureWhite
                )
                Text(
                    text = dateText,
                    style = MaterialTheme.typography.labelMedium,
                    color = glass.brushedSilver
                )
            }

            // Center Monochrome Companion Island & Keyguard Architecture Note
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                DynamicIslandSurface(
                    mode = uiState.mode,
                    isExpanded = uiState.isExpanded,
                    dockCorner = uiState.dockCorner,
                    edgeInsetDp = 12f, // Floating centered optical card on lock-screen wake
                    callbacks = callbacks,
                    maxExpandedWidth = 344.dp
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(glass.glassSurface.copy(alpha = 0.65f))
                        .border(0.75.dp, glass.hairlineDivider, RoundedCornerShape(16.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "KEYGUARD RENDERING PATH",
                            style = MaterialTheme.typography.labelSmall,
                            color = glass.pureWhite
                        )
                        Text(
                            text = "SHOW_WHEN_LOCKED",
                            style = MaterialTheme.typography.labelSmall,
                            color = glass.brushedSilver
                        )
                    }
                    HorizontalDivider(color = glass.hairlineDivider, thickness = 0.5.dp)
                    Text(
                        text = stringResource(R.string.label_keyguard_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = glass.brushedSilver
                    )
                }
            }

            // Bottom Companion Controls
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (onTriggerMode != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val chips = listOf(
                            "idle" to "Idle",
                            "media" to "Media",
                            "alert" to "Alert",
                            "call" to "Call"
                        )
                        chips.forEach { (key, label) ->
                            val isActive = when (key) {
                                "idle" -> uiState.mode is IslandMode.Idle
                                "media" -> uiState.mode is IslandMode.Media
                                "alert" -> uiState.mode is IslandMode.Notification
                                "call" -> uiState.mode is IslandMode.IncomingCall
                                else -> false
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (isActive) glass.pureWhite else glass.recessedRail)
                                    .border(
                                        0.75.dp,
                                        if (isActive) glass.pureWhite else glass.hairlineDivider,
                                        RoundedCornerShape(12.dp)
                                    )
                                    .clickable { onTriggerMode(key) }
                                    .testTag("lock_sim_mode_$key"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (isActive) glass.invertedInk else glass.brushedSilver,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }

                MonochromePillButton(
                    label = if (isSimulator) {
                        stringResource(R.string.action_unlock_return)
                    } else {
                        "Dismiss Lock Companion"
                    },
                    inverted = true,
                    icon = Icons.Filled.LockOpen,
                    onClick = onDismissCompanion,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("lock_companion_dismiss_button")
                )

                // Subtle swipe indicator bar
                Box(
                    modifier = Modifier
                        .size(width = 44.dp, height = 3.dp)
                        .clip(CircleShape)
                        .background(glass.mutedGraphite.copy(alpha = 0.6f))
                )
            }
        }
    }
}
