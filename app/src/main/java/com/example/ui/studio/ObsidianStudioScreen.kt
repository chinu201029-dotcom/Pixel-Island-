package com.example.ui.studio

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.lockscreen.LockScreenCompanionScreen
import com.example.model.IslandUiState
import com.example.ui.island.IslandCallbacks
import com.example.ui.theme.LocalIslandColors

@Composable
fun ObsidianStudioScreen(
    uiState: IslandUiState,
    callbacks: IslandCallbacks,
    onTorch: () -> Unit,
    onMedia: () -> Unit,
    onIncomingCall: () -> Unit,
    onActiveCall: () -> Unit,
    onAlert: () -> Unit,
    onTimer: () -> Unit,
    onCharging: () -> Unit,
    onEarbuds: () -> Unit,
    onIdle: () -> Unit,
    onDualTaskPreset: (String, String) -> Unit,
    onClearSplit: () -> Unit,
    onOffsetYChange: (Float) -> Unit,
    onOffsetXChange: (Float) -> Unit,
    onWidthChange: (Float) -> Unit,
    onHeightChange: (Float) -> Unit,
    onResetCalibration: () -> Unit,
    onToggleSystemOverlay: () -> Unit,
    onOpenOverlaySettings: () -> Unit,
    onToggleLiveBridge: (Boolean) -> Unit,
    onOpenNotificationSettings: () -> Unit,
    onToggleLockCompanion: (Boolean) -> Unit,
    onOpenLockSimulator: () -> Unit,
    onCloseLockSimulator: () -> Unit,
    onLaunchRealLockCompanion: () -> Unit
) {
    val colors = LocalIslandColors.current

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.studioVoid)
    ) {
        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets.safeDrawing
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.TopCenter
            ) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 600.dp)
                        .testTag("studio_main_scroll"),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 10.dp,
                        bottom = 32.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    item(key = "header") {
                        StudioHeader(isOverlayLive = uiState.isOverlayServiceRunning)
                    }

                    item(key = "preview_stage") {
                        DynamicIslandPreviewStage(
                            uiState = uiState,
                            callbacks = callbacks
                        )
                    }

                    item(key = "live_connect_card") {
                        LiveMusicConnectCard(
                            isNotificationAccessGranted = uiState.isNotificationAccessGranted,
                            liveMediaAppName = uiState.liveMediaAppName,
                            isOverlayRunning = uiState.isOverlayServiceRunning,
                            onGrantNotificationAccess = onOpenNotificationSettings,
                            onToggleOverlay = onToggleSystemOverlay
                        )
                    }

                    item(key = "activity_launcher") {
                        ActivityLauncherPanel(
                            uiState = uiState,
                            onTorch = onTorch,
                            onMedia = onMedia,
                            onIncomingCall = onIncomingCall,
                            onActiveCall = onActiveCall,
                            onAlert = onAlert,
                            onTimer = onTimer,
                            onCharging = onCharging,
                            onEarbuds = onEarbuds,
                            onIdle = onIdle
                        )
                    }

                    item(key = "minimal_split") {
                        MinimalSplitPanel(
                            hasSecondary = uiState.secondaryActivity != null,
                            onDualTaskPreset = onDualTaskPreset,
                            onClearSplit = onClearSplit
                        )
                    }

                    item(key = "cutout_calibration") {
                        CutoutCalibrationPanel(
                            calibration = uiState.calibration,
                            onOffsetYChange = onOffsetYChange,
                            onOffsetXChange = onOffsetXChange,
                            onWidthChange = onWidthChange,
                            onHeightChange = onHeightChange,
                            onReset = onResetCalibration
                        )
                    }

                    item(key = "system_bridge") {
                        SystemBridgePanel(
                            uiState = uiState,
                            onToggleOverlay = onToggleSystemOverlay,
                            onOpenOverlaySettings = onOpenOverlaySettings,
                            onToggleLiveBridge = onToggleLiveBridge,
                            onOpenNotificationSettings = onOpenNotificationSettings,
                            onToggleLockCompanion = onToggleLockCompanion,
                            onOpenLockSimulator = onOpenLockSimulator,
                            onLaunchRealLockCompanion = onLaunchRealLockCompanion
                        )
                    }
                }
            }
        }

        // Transient feedback pill
        AnimatedVisibility(
            visible = uiState.statusBanner != null,
            enter = fadeIn() + slideInVertically(initialOffsetY = { it / 2 }),
            exit = fadeOut() + slideOutVertically(targetOffsetY = { it / 2 }),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 16.dp)
        ) {
            uiState.statusBanner?.let { msg ->
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(100.dp))
                        .background(colors.pureWhite)
                        .padding(horizontal = 18.dp, vertical = 10.dp)
                        .testTag("studio_status_banner")
                ) {
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.darkInk
                    )
                }
            }
        }

        // Lock-Screen Wake Simulator
        AnimatedVisibility(
            visible = uiState.isLockSimulatorActive,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            LockScreenCompanionScreen(
                uiState = uiState,
                isSimulator = true,
                callbacks = callbacks,
                onDismissCompanion = onCloseLockSimulator,
                onTriggerQuickActivity = { key ->
                    when (key) {
                        "torch" -> onTorch()
                        "media" -> onMedia()
                        "call" -> onIncomingCall()
                        "timer" -> onTimer()
                    }
                }
            )
        }
    }
}

@Composable
private fun StudioHeader(isOverlayLive: Boolean) {
    val colors = LocalIslandColors.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.headlineSmall,
                color = colors.pureWhite
            )
            Text(
                text = stringResource(R.string.studio_tagline),
                style = MaterialTheme.typography.labelSmall,
                color = colors.mutedGray
            )
        }

        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(100.dp))
                .background(colors.studioCard)
                .border(0.75.dp, colors.studioOutline, RoundedCornerShape(100.dp))
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(if (isOverlayLive) colors.accentGreen else colors.mutedGray)
            )
            Text(
                text = if (isOverlayLive) "ISLAND LIVE" else "STUDIO",
                style = MaterialTheme.typography.labelSmall,
                color = if (isOverlayLive) colors.accentGreen else colors.neutralSilver
            )
        }
    }
}
