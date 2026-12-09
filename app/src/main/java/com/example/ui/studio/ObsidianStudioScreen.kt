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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.lockscreen.LockScreenCompanionScreen
import com.example.model.DockCorner
import com.example.model.IslandUiState
import com.example.ui.island.IslandCallbacks
import com.example.ui.theme.LocalObsidianGlass

@Composable
fun ObsidianStudioScreen(
    uiState: IslandUiState,
    callbacks: IslandCallbacks,
    onIdle: () -> Unit,
    onMedia: () -> Unit,
    onStandardAlert: () -> Unit,
    onProgressAlert: () -> Unit,
    onIncomingCall: () -> Unit,
    onSelectDockCorner: (DockCorner) -> Unit,
    onEdgeInsetChanged: (Float) -> Unit,
    onToggleSystemOverlay: () -> Unit,
    onOpenOverlaySettings: () -> Unit,
    onToggleLiveBridge: (Boolean) -> Unit,
    onOpenNotificationSettings: () -> Unit,
    onToggleLockCompanion: (Boolean) -> Unit,
    onOpenLockSimulator: () -> Unit,
    onCloseLockSimulator: () -> Unit,
    onLaunchRealLockCompanion: () -> Unit
) {
    val glass = LocalObsidianGlass.current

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
    ) {
        Scaffold(
            containerColor = androidx.compose.ui.graphics.Color.Transparent,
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
                        top = 12.dp,
                        bottom = 32.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    item(key = "header") {
                        StudioHeader(isOverlayLive = uiState.isOverlayServiceRunning)
                    }

                    item(key = "preview_stage") {
                        StudioPreviewStage(
                            uiState = uiState,
                            callbacks = callbacks
                        )
                    }

                    item(key = "mode_matrix") {
                        ModeTriggerPanel(
                            uiState = uiState,
                            onIdle = onIdle,
                            onMedia = onMedia,
                            onStandardAlert = onStandardAlert,
                            onProgressAlert = onProgressAlert,
                            onIncomingCall = onIncomingCall,
                            onToggleExpand = callbacks.onToggleExpand
                        )
                    }

                    item(key = "geometry") {
                        GeometryControlPanel(
                            dockCorner = uiState.dockCorner,
                            edgeInsetDp = uiState.edgeInsetDp,
                            onSelectCorner = onSelectDockCorner,
                            onEdgeInsetChanged = onEdgeInsetChanged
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

        // Monochrome transient status banner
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
                        .background(glass.pureWhite)
                        .padding(horizontal = 18.dp, vertical = 10.dp)
                        .testTag("studio_status_banner")
                ) {
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.labelLarge,
                        color = glass.invertedInk
                    )
                }
            }
        }

        // Full-bleed monochrome Lock-Screen Wake Simulator overlay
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
                onTriggerMode = { key ->
                    when (key) {
                        "idle" -> onIdle()
                        "media" -> onMedia()
                        "alert" -> onStandardAlert()
                        "call" -> onIncomingCall()
                    }
                }
            )
        }
    }
}

@Composable
private fun StudioHeader(isOverlayLive: Boolean) {
    val glass = LocalObsidianGlass.current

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
                color = glass.pureWhite
            )
            Text(
                text = stringResource(R.string.studio_tagline),
                style = MaterialTheme.typography.labelSmall,
                color = glass.mutedGraphite
            )
        }

        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(100.dp))
                .background(glass.recessedRail.copy(alpha = 0.8f))
                .border(0.75.dp, glass.specularBorderTop, RoundedCornerShape(100.dp))
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(if (isOverlayLive) glass.pureWhite else glass.mutedGraphite)
            )
            Text(
                text = if (isOverlayLive) "WM LIVE" else "STUDIO",
                style = MaterialTheme.typography.labelSmall,
                color = if (isOverlayLive) glass.pureWhite else glass.brushedSilver
            )
        }
    }
}
