package com.example.ui.studio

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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PhoneInTalk
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.SignalCellular4Bar
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.CallPhase
import com.example.model.CutoutCalibration
import com.example.model.IslandActivity
import com.example.model.IslandUiState
import com.example.ui.island.DynamicIslandSurface
import com.example.ui.island.IslandActionChip
import com.example.ui.island.IslandCallbacks
import com.example.ui.theme.LocalIslandColors
import kotlin.math.roundToInt

/**
 * Simulated modern smartphone bezel stage displaying the live top-center Dynamic Island
 * with a visual front-camera punch-hole ring so users can preview Compact, Minimal Split,
 * and Expanded presentations as well as dial in cutout offsets.
 */
@Composable
fun DynamicIslandPreviewStage(
    uiState: IslandUiState,
    callbacks: IslandCallbacks,
    modifier: Modifier = Modifier
) {
    val colors = LocalIslandColors.current
    val stageShape = RoundedCornerShape(30.dp)

    val presentationLabel = when {
        uiState.isIdle -> "IDLE CUTOUT"
        uiState.isExpanded -> "EXPANDED PRESENTATION"
        uiState.hasMinimalSplit -> "MINIMAL SPLIT (2 TASKS)"
        else -> "COMPACT PRESENTATION"
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(272.dp)
            .clip(stageShape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF1C1C28),
                        Color(0xFF14141E),
                        Color(0xFF0E0E15)
                    )
                )
            )
            .border(1.5.dp, colors.studioOutline, stageShape)
            .testTag("studio_preview_stage")
    ) {
        // Subtle simulated iOS/Android top status bar flanking the center cutout
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "9:41",
                style = MaterialTheme.typography.titleSmall,
                color = colors.pureWhite.copy(alpha = 0.88f)
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.SignalCellular4Bar,
                    contentDescription = null,
                    tint = colors.pureWhite.copy(alpha = 0.85f),
                    modifier = Modifier.size(14.dp)
                )
                Icon(
                    imageVector = Icons.Filled.Wifi,
                    contentDescription = null,
                    tint = colors.pureWhite.copy(alpha = 0.85f),
                    modifier = Modifier.size(14.dp)
                )
                Icon(
                    imageVector = Icons.Filled.BatteryChargingFull,
                    contentDescription = null,
                    tint = if (uiState.isDeviceCharging) colors.accentGreen else colors.pureWhite.copy(alpha = 0.85f),
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        // Visual reference guide for the phone's front camera punch-hole
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 15.dp)
                .size(18.dp)
                .clip(CircleShape)
                .border(1.dp, colors.pureWhite.copy(alpha = 0.16f), CircleShape)
        )

        // The live authentic pitch-black Dynamic Island pill + Minimal split bubble
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset(
                    x = uiState.calibration.offsetXDp.dp,
                    y = uiState.calibration.offsetYDp.dp
                )
                .padding(horizontal = 8.dp),
            contentAlignment = Alignment.TopCenter
        ) {
            DynamicIslandSurface(
                primaryActivity = uiState.primaryActivity,
                secondaryActivity = uiState.secondaryActivity,
                isExpanded = uiState.isExpanded,
                calibration = uiState.calibration,
                callbacks = callbacks,
                maxExpandedWidth = 332.dp
            )
        }

        // Bottom status strip inside the preview frame
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = presentationLabel,
                style = MaterialTheme.typography.labelSmall,
                color = colors.accentTeal
            )
            Text(
                text = if (uiState.isExpanded) "Tap pill to collapse" else "Tap pill to expand",
                style = MaterialTheme.typography.labelSmall,
                color = colors.mutedGray
            )
        }
    }
}

/**
 * Prominent one-tap setup card for connecting Spotify, YouTube Music, real calls, and notifications
 * via Android's Notification Access & MediaSessionManager.
 */
@Composable
fun LiveMusicConnectCard(
    isNotificationAccessGranted: Boolean,
    liveMediaAppName: String?,
    isOverlayRunning: Boolean,
    onGrantNotificationAccess: () -> Unit,
    onToggleOverlay: () -> Unit
) {
    val colors = LocalIslandColors.current
    val shape = RoundedCornerShape(20.dp)
    val connected = isNotificationAccessGranted

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                if (connected) colors.accentGreen.copy(alpha = 0.12f) else colors.studioCard
            )
            .border(
                1.dp,
                if (connected) colors.accentGreen.copy(alpha = 0.55f) else colors.accentBlue.copy(alpha = 0.65f),
                shape
            )
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(if (connected) colors.accentGreen else colors.accentBlue)
                )
                Text(
                    text = if (connected) {
                        liveMediaAppName?.let { "LIVE MEDIA · ${it.uppercase()}" }
                            ?: "READY FOR SPOTIFY & YT MUSIC"
                    } else {
                        "CONNECT SPOTIFY, YT MUSIC & CALLS"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = if (connected) colors.accentGreen else colors.pureWhite
                )
            }
        }

        Text(
            text = if (connected) {
                "Play any song in Spotify or YouTube Music, or receive a call/notification — your Dynamic Island will control it live."
            } else {
                "Android requires Notification Access so Dynamic Island can read and control Spotify, YouTube Music, incoming calls, and live alerts."
            },
            style = MaterialTheme.typography.bodySmall,
            color = colors.neutralSilver
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (!connected) {
                IslandActionChip(
                    label = "Connect Music & Alerts",
                    icon = Icons.Filled.MusicNote,
                    backgroundColor = colors.accentBlue,
                    contentColor = colors.pureWhite,
                    onClick = onGrantNotificationAccess,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_connect_music_button")
                )
            }
            IslandActionChip(
                label = if (isOverlayRunning) "Stop Overlay" else "Start Overlay",
                icon = Icons.Filled.Layers,
                backgroundColor = if (isOverlayRunning) colors.accentRed else colors.accentGreen,
                contentColor = if (isOverlayRunning) colors.pureWhite else colors.darkInk,
                onClick = onToggleOverlay,
                modifier = Modifier
                    .weight(1f)
                    .testTag("quick_start_overlay_button")
            )
        }
    }
}

/**
 * Grid of all 9 Dynamic Island activity triggers including Torch, Media, Calls, Alerts, Timer, Charging, and Earbuds.
 */
@Composable
fun ActivityLauncherPanel(
    uiState: IslandUiState,
    onTorch: () -> Unit,
    onMedia: () -> Unit,
    onIncomingCall: () -> Unit,
    onActiveCall: () -> Unit,
    onAlert: () -> Unit,
    onTimer: () -> Unit,
    onCharging: () -> Unit,
    onEarbuds: () -> Unit,
    onIdle: () -> Unit
) {
    val colors = LocalIslandColors.current
    val primary = uiState.primaryActivity

    StudioCard(
        title = stringResource(R.string.section_activities),
        badge = if (uiState.torchSnapshot.isOn) "TORCH ON" else "TAP TO MORPH"
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ActivityTile(
                    label = stringResource(R.string.act_torch),
                    icon = Icons.Filled.FlashlightOn,
                    accent = colors.accentAmber,
                    selected = primary is IslandActivity.Torch || uiState.torchSnapshot.isOn,
                    onClick = onTorch,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("activity_tile_torch")
                )
                ActivityTile(
                    label = stringResource(R.string.act_media),
                    icon = Icons.Filled.MusicNote,
                    accent = colors.accentIndigo,
                    selected = primary is IslandActivity.Media,
                    onClick = onMedia,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("activity_tile_media")
                )
                ActivityTile(
                    label = stringResource(R.string.act_incoming_call),
                    icon = Icons.Filled.Call,
                    accent = colors.accentGreen,
                    selected = primary is IslandActivity.Call && primary.phase == CallPhase.RINGING,
                    onClick = onIncomingCall,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("activity_tile_incoming_call")
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ActivityTile(
                    label = stringResource(R.string.act_active_call),
                    icon = Icons.Filled.PhoneInTalk,
                    accent = colors.accentGreen,
                    selected = primary is IslandActivity.Call && primary.phase == CallPhase.CONNECTED,
                    onClick = onActiveCall,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("activity_tile_active_call")
                )
                ActivityTile(
                    label = stringResource(R.string.act_alert),
                    icon = Icons.Filled.Notifications,
                    accent = colors.accentBlue,
                    selected = primary is IslandActivity.Notification,
                    onClick = onAlert,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("activity_tile_alert")
                )
                ActivityTile(
                    label = stringResource(R.string.act_timer),
                    icon = Icons.Filled.Timer,
                    accent = colors.accentRed,
                    selected = primary is IslandActivity.Timer,
                    onClick = onTimer,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("activity_tile_timer")
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ActivityTile(
                    label = stringResource(R.string.act_charging),
                    icon = Icons.Filled.Bolt,
                    accent = colors.accentGreen,
                    selected = primary is IslandActivity.Charging,
                    onClick = onCharging,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("activity_tile_charging")
                )
                ActivityTile(
                    label = stringResource(R.string.act_earbuds),
                    icon = Icons.Filled.Headphones,
                    accent = colors.pureWhite,
                    selected = primary is IslandActivity.Earbuds,
                    onClick = onEarbuds,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("activity_tile_earbuds")
                )
                ActivityTile(
                    label = stringResource(R.string.act_idle),
                    icon = Icons.Filled.RadioButtonUnchecked,
                    accent = colors.mutedGray,
                    selected = uiState.isIdle,
                    onClick = onIdle,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("activity_tile_idle")
                )
            }
        }
    }
}

/**
 * Dual-task showcase panel triggering the detached Minimal circular bubble beside the main pill.
 */
@Composable
fun MinimalSplitPanel(
    hasSecondary: Boolean,
    onDualTaskPreset: (primary: String, secondary: String) -> Unit,
    onClearSplit: () -> Unit
) {
    val colors = LocalIslandColors.current

    StudioCard(
        title = stringResource(R.string.section_minimal_split),
        badge = if (hasSecondary) "SPLIT ACTIVE" else "2-TASK DEMO"
    ) {
        Text(
            text = "Run two activities at once to split the Dynamic Island into a main pill plus a detached circular bubble. Tap the bubble to swap.",
            style = MaterialTheme.typography.bodySmall,
            color = colors.mutedGray
        )
        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SplitPresetButton(
                label = "Media + Torch",
                onClick = { onDualTaskPreset("media", "torch") },
                modifier = Modifier
                    .weight(1f)
                    .testTag("split_media_torch")
            )
            SplitPresetButton(
                label = "Media + Timer",
                onClick = { onDualTaskPreset("media", "timer") },
                modifier = Modifier
                    .weight(1f)
                    .testTag("split_media_timer")
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SplitPresetButton(
                label = "Call + Torch",
                onClick = { onDualTaskPreset("call", "torch") },
                modifier = Modifier
                    .weight(1f)
                    .testTag("split_call_torch")
            )
            SplitPresetButton(
                label = if (hasSecondary) "Clear Split" else "Timer + Pods",
                onClick = {
                    if (hasSecondary) onClearSplit() else onDualTaskPreset("timer", "earbuds")
                },
                modifier = Modifier
                    .weight(1f)
                    .testTag("split_timer_earbuds")
            )
        }
    }
}

/**
 * Persisted punch-hole cutout calibration sliders for aligning the pill with any Android phone's camera.
 */
@Composable
fun CutoutCalibrationPanel(
    calibration: CutoutCalibration,
    onOffsetYChange: (Float) -> Unit,
    onOffsetXChange: (Float) -> Unit,
    onWidthChange: (Float) -> Unit,
    onHeightChange: (Float) -> Unit,
    onReset: () -> Unit
) {
    val colors = LocalIslandColors.current

    StudioCard(
        title = stringResource(R.string.section_cutout),
        badge = "Y:${calibration.offsetYDp.roundToInt()} X:${calibration.offsetXDp.roundToInt()}"
    ) {
        CalibrationSliderRow(
            label = "Top Offset (Y)",
            valueText = "${calibration.offsetYDp.roundToInt()} dp",
            value = calibration.offsetYDp,
            range = 0f..36f,
            onValueChange = onOffsetYChange,
            testTag = "calibration_slider_y"
        )
        CalibrationSliderRow(
            label = "Horizontal Shift (X)",
            valueText = "${calibration.offsetXDp.roundToInt()} dp",
            value = calibration.offsetXDp,
            range = -24f..24f,
            onValueChange = onOffsetXChange,
            testTag = "calibration_slider_x"
        )
        CalibrationSliderRow(
            label = "Cutout Width",
            valueText = "${calibration.compactWidthDp.roundToInt()} dp",
            value = calibration.compactWidthDp,
            range = 112f..176f,
            onValueChange = onWidthChange,
            testTag = "calibration_slider_width"
        )
        CalibrationSliderRow(
            label = "Pill Height",
            valueText = "${calibration.compactHeightDp.roundToInt()} dp",
            value = calibration.compactHeightDp,
            range = 30f..44f,
            onValueChange = onHeightChange,
            testTag = "calibration_slider_height"
        )

        Spacer(modifier = Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(colors.pillControlBg)
                    .clickable(onClick = onReset)
                    .padding(horizontal = 12.dp, vertical = 8.dp)
                    .testTag("calibration_reset_button"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.RestartAlt,
                    contentDescription = "Reset calibration",
                    tint = colors.neutralSilver,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "Reset Cutout",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.pureWhite
                )
            }
        }
    }
}

@Composable
fun SystemBridgePanel(
    uiState: IslandUiState,
    onToggleOverlay: () -> Unit,
    onOpenOverlaySettings: () -> Unit,
    onToggleLiveBridge: (Boolean) -> Unit,
    onOpenNotificationSettings: () -> Unit,
    onToggleLockCompanion: (Boolean) -> Unit,
    onOpenLockSimulator: () -> Unit,
    onLaunchRealLockCompanion: () -> Unit
) {
    val colors = LocalIslandColors.current

    StudioCard(
        title = stringResource(R.string.section_system_bridge),
        badge = if (uiState.isOverlayServiceRunning) "OVERLAY LIVE" else "IN-APP PREVIEW"
    ) {
        IslandActionChip(
            label = if (uiState.isOverlayServiceRunning) {
                stringResource(R.string.action_stop_overlay)
            } else {
                stringResource(R.string.action_start_overlay)
            },
            icon = Icons.Filled.Layers,
            backgroundColor = if (uiState.isOverlayServiceRunning) colors.accentRed else colors.accentBlue,
            contentColor = colors.pureWhite,
            onClick = onToggleOverlay,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("system_overlay_toggle_button")
        )

        Spacer(modifier = Modifier.height(14.dp))

        // Live Hardware Status Summary (Torch + Battery)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val torchCap = when {
                uiState.torchSnapshot.supportsVariableStrength -> "DIMMABLE (${uiState.torchSnapshot.maxHardwareLevel} LVL)"
                uiState.torchSnapshot.isHardwareAvailable -> "STANDARD FLASH"
                else -> "SIMULATED"
            }
            HardwareBadge(
                label = "TORCH LED",
                value = torchCap,
                accent = colors.accentAmber,
                modifier = Modifier.weight(1f)
            )
            HardwareBadge(
                label = "LIVE BATTERY",
                value = "${uiState.liveBatteryPercent}%${if (uiState.isDeviceCharging) " · CHG" else ""}",
                accent = colors.accentGreen,
                modifier = Modifier.weight(1f)
            )
        }

        HorizontalDivider(
            color = colors.studioOutline,
            thickness = 0.75.dp,
            modifier = Modifier.padding(vertical = 12.dp)
        )

        BridgePermissionRow(
            title = stringResource(R.string.label_overlay_permission),
            subtitle = stringResource(R.string.label_overlay_permission_desc),
            granted = uiState.isOverlayPermissionGranted,
            actionLabel = stringResource(
                if (uiState.isOverlayPermissionGranted) R.string.action_granted else R.string.action_grant
            ),
            onActionClick = onOpenOverlaySettings,
            testTag = "overlay_permission_button"
        )

        HorizontalDivider(
            color = colors.studioOutline,
            thickness = 0.75.dp,
            modifier = Modifier.padding(vertical = 12.dp)
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = stringResource(R.string.label_notification_bridge),
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.pureWhite
                )
                Text(
                    text = stringResource(R.string.label_notification_bridge_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.mutedGray
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Switch(
                checked = uiState.isLiveBridgeEnabled,
                onCheckedChange = onToggleLiveBridge,
                modifier = Modifier.testTag("live_bridge_switch"),
                colors = SwitchDefaults.colors(
                    checkedThumbColor = colors.pureWhite,
                    checkedTrackColor = colors.accentGreen,
                    uncheckedThumbColor = colors.neutralSilver,
                    uncheckedTrackColor = colors.pillControlBg
                )
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (uiState.isNotificationAccessGranted) "LISTENER: CONNECTED" else "LISTENER: OPTIONAL",
                style = MaterialTheme.typography.labelSmall,
                color = if (uiState.isNotificationAccessGranted) colors.accentGreen else colors.mutedGray
            )
            SmallPillTag(
                label = if (uiState.isNotificationAccessGranted) "Settings" else "Grant Access",
                active = uiState.isNotificationAccessGranted,
                onClick = onOpenNotificationSettings,
                modifier = Modifier.testTag("notification_access_button")
            )
        }

        HorizontalDivider(
            color = colors.studioOutline,
            thickness = 0.75.dp,
            modifier = Modifier.padding(vertical = 12.dp)
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = stringResource(R.string.label_lock_companion),
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.pureWhite
                )
                Text(
                    text = stringResource(R.string.label_lock_companion_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.mutedGray
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Switch(
                checked = uiState.isLockCompanionEnabled,
                onCheckedChange = onToggleLockCompanion,
                modifier = Modifier.testTag("lock_companion_switch"),
                colors = SwitchDefaults.colors(
                    checkedThumbColor = colors.pureWhite,
                    checkedTrackColor = colors.accentGreen,
                    uncheckedThumbColor = colors.neutralSilver,
                    uncheckedTrackColor = colors.pillControlBg
                )
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IslandActionChip(
                label = stringResource(R.string.action_simulate_lock),
                icon = Icons.Filled.Lock,
                backgroundColor = colors.pillControlBg,
                contentColor = colors.pureWhite,
                onClick = onOpenLockSimulator,
                modifier = Modifier
                    .weight(1f)
                    .testTag("open_lock_simulator_button")
            )
            IslandActionChip(
                label = stringResource(R.string.action_launch_lock_activity),
                icon = Icons.Filled.Layers,
                backgroundColor = colors.pillControlBg,
                contentColor = colors.pureWhite,
                onClick = onLaunchRealLockCompanion,
                modifier = Modifier
                    .weight(1f)
                    .testTag("launch_lock_activity_button")
            )
        }
    }
}

// -------------------- REUSABLE STUDIO COMPONENTS --------------------

@Composable
private fun StudioCard(
    title: String,
    badge: String,
    content: @Composable () -> Unit
) {
    val colors = LocalIslandColors.current
    val shape = RoundedCornerShape(22.dp)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.studioCard)
            .border(1.dp, colors.studioOutline, shape)
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = colors.neutralSilver
            )
            Text(
                text = badge,
                style = MaterialTheme.typography.labelSmall,
                color = colors.accentTeal
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        content()
    }
}

@Composable
private fun ActivityTile(
    label: String,
    icon: ImageVector,
    accent: Color,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalIslandColors.current
    val shape = RoundedCornerShape(16.dp)
    val bg = if (selected) accent.copy(alpha = 0.22f) else colors.pillControlBg.copy(alpha = 0.72f)
    val borderColor = if (selected) accent else colors.studioOutline

    Column(
        modifier = modifier
            .height(68.dp)
            .clip(shape)
            .background(bg)
            .border(1.dp, borderColor, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = accent,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.height(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = colors.pureWhite,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun SplitPresetButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalIslandColors.current
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier = modifier
            .height(48.dp)
            .clip(shape)
            .background(colors.pillControlBg)
            .border(1.dp, colors.studioOutline, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = colors.pureWhite,
            maxLines = 1
        )
    }
}

@Composable
private fun CalibrationSliderRow(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    testTag: String
) {
    val colors = LocalIslandColors.current
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                color = colors.pureWhite
            )
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelMedium,
                color = colors.accentTeal
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            modifier = Modifier
                .fillMaxWidth()
                .testTag(testTag),
            colors = SliderDefaults.colors(
                thumbColor = colors.pureWhite,
                activeTrackColor = colors.accentBlue,
                inactiveTrackColor = colors.trackRail
            )
        )
    }
}

@Composable
private fun HardwareBadge(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val colors = LocalIslandColors.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(colors.pillControlBg.copy(alpha = 0.7f))
            .border(0.75.dp, colors.studioOutline, RoundedCornerShape(12.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = colors.mutedGray
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium,
            color = accent,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun SmallPillTag(
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalIslandColors.current
    val shape = RoundedCornerShape(10.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(if (active) colors.accentGreen.copy(alpha = 0.22f) else colors.pillControlBg)
            .border(0.75.dp, if (active) colors.accentGreen else colors.studioOutline, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (active) colors.accentGreen else colors.pureWhite
        )
    }
}

@Composable
private fun BridgePermissionRow(
    title: String,
    subtitle: String,
    granted: Boolean,
    actionLabel: String,
    onActionClick: () -> Unit,
    testTag: String
) {
    val colors = LocalIslandColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(if (granted) colors.accentGreen else colors.accentAmber)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.pureWhite
                )
            }
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = colors.mutedGray
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        SmallPillTag(
            label = actionLabel,
            active = granted,
            onClick = onActionClick,
            modifier = Modifier.testTag(testTag)
        )
    }
}
