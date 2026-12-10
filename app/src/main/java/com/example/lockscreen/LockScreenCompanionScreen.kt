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
import com.example.model.IslandActivity
import com.example.model.IslandUiState
import com.example.ui.island.DynamicIslandSurface
import com.example.ui.island.IslandActionChip
import com.example.ui.island.IslandCallbacks
import com.example.ui.theme.LocalIslandColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun LockScreenCompanionScreen(
    uiState: IslandUiState,
    isSimulator: Boolean,
    callbacks: IslandCallbacks,
    onDismissCompanion: () -> Unit,
    onTriggerQuickActivity: ((String) -> Unit)? = null
) {
    val colors = LocalIslandColors.current
    val timeText = remember { SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date()) }
    val dateText = remember {
        SimpleDateFormat("EEEE, MMMM d", Locale.getDefault()).format(Date())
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
                        colors.pillBlack,
                        colors.studioVoid,
                        colors.pillBlack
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
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Authentic Dynamic Island pinned at top cutout + Lock Clock beneath it
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(22.dp)
            ) {
                DynamicIslandSurface(
                    primaryActivity = uiState.primaryActivity,
                    secondaryActivity = uiState.secondaryActivity,
                    isExpanded = uiState.isExpanded,
                    calibration = uiState.calibration,
                    callbacks = callbacks,
                    maxExpandedWidth = 348.dp
                )

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = if (uiState.isDeviceLocked || isSimulator) Icons.Filled.Lock else Icons.Filled.LockOpen,
                        contentDescription = null,
                        tint = colors.pureWhite.copy(alpha = 0.85f),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = dateText,
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.neutralSilver
                    )
                    Text(
                        text = timeText,
                        style = MaterialTheme.typography.displayLarge,
                        color = colors.pureWhite
                    )
                }
            }

            // Bottom quick triggers + Unlock / Return CTA
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (onTriggerQuickActivity != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val chips = listOf(
                            "torch" to "Torch",
                            "media" to "Media",
                            "call" to "Call",
                            "timer" to "Timer"
                        )
                        chips.forEach { (key, label) ->
                            val isActive = when (key) {
                                "torch" -> uiState.primaryActivity is IslandActivity.Torch
                                "media" -> uiState.primaryActivity is IslandActivity.Media
                                "call" -> uiState.primaryActivity is IslandActivity.Call
                                "timer" -> uiState.primaryActivity is IslandActivity.Timer
                                else -> false
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(42.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (isActive) colors.pureWhite else colors.pillControlBg)
                                    .border(
                                        0.75.dp,
                                        if (isActive) colors.pureWhite else colors.pillRim,
                                        RoundedCornerShape(14.dp)
                                    )
                                    .clickable { onTriggerQuickActivity(key) }
                                    .testTag("lock_sim_mode_$key"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (isActive) colors.darkInk else colors.pureWhite,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }

                IslandActionChip(
                    label = if (isSimulator) {
                        stringResource(R.string.action_unlock_return)
                    } else {
                        "Unlock Device"
                    },
                    icon = Icons.Filled.LockOpen,
                    backgroundColor = colors.pureWhite,
                    contentColor = colors.darkInk,
                    onClick = onDismissCompanion,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("lock_companion_dismiss_button")
                )

                Box(
                    modifier = Modifier
                        .size(width = 110.dp, height = 4.dp)
                        .clip(CircleShape)
                        .background(colors.pureWhite.copy(alpha = 0.45f))
                )
            }
        }
    }
}
