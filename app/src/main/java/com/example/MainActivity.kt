package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.island.IslandCallbacks
import com.example.ui.studio.IslandStudioViewModel
import com.example.ui.studio.ObsidianStudioScreen
import com.example.ui.theme.ObsidianIslandTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )

        setContent {
            ObsidianIslandTheme {
                val studioViewModel: IslandStudioViewModel = viewModel()
                val uiState by studioViewModel.uiState.collectAsStateWithLifecycle()
                val context = LocalContext.current
                val lifecycleOwner = LocalLifecycleOwner.current

                val notificationPermissionLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestPermission()
                ) {
                    studioViewModel.toggleSystemOverlay(context)
                }

                DisposableEffect(lifecycleOwner) {
                    val observer = LifecycleEventObserver { _, event ->
                        if (event == Lifecycle.Event.ON_RESUME) {
                            studioViewModel.initAndRefresh(context)
                        }
                    }
                    lifecycleOwner.lifecycle.addObserver(observer)
                    studioViewModel.initAndRefresh(context)
                    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
                }

                val callbacks = remember(studioViewModel) {
                    IslandCallbacks(
                        onToggleExpand = studioViewModel::toggleExpanded,
                        onCollapse = { studioViewModel.setExpanded(false) },
                        onSwapMinimalBubble = studioViewModel::swapMinimalBubble,
                        onMediaPrevious = studioViewModel::onMediaPrevious,
                        onMediaPlayPause = studioViewModel::onMediaPlayPause,
                        onMediaNext = studioViewModel::onMediaNext,
                        onMediaSeek = studioViewModel::onMediaSeek,
                        onMediaOpenApp = studioViewModel::onMediaOpenApp,
                        onNotificationOpen = studioViewModel::onNotificationOpen,
                        onNotificationDismiss = studioViewModel::onNotificationDismiss,
                        onCallAnswer = studioViewModel::onCallAnswer,
                        onCallDeclineOrEnd = studioViewModel::onCallDeclineOrEnd,
                        onCallToggleMute = studioViewModel::onCallToggleMute,
                        onCallToggleSpeaker = studioViewModel::onCallToggleSpeaker,
                        onTorchToggle = studioViewModel::onTorchToggle,
                        onTorchBrightnessChanged = studioViewModel::onTorchBrightnessChanged,
                        onTimerToggle = studioViewModel::onTimerToggle,
                        onTimerAddMinute = studioViewModel::onTimerAddMinute,
                        onTimerCancel = studioViewModel::onTimerCancel
                    )
                }

                ObsidianStudioScreen(
                    uiState = uiState,
                    callbacks = callbacks,
                    onTorch = studioViewModel::activateTorch,
                    onMedia = studioViewModel::activateMedia,
                    onIncomingCall = studioViewModel::triggerIncomingCall,
                    onActiveCall = studioViewModel::triggerActiveCall,
                    onAlert = studioViewModel::triggerAlert,
                    onTimer = studioViewModel::triggerTimer,
                    onCharging = studioViewModel::triggerCharging,
                    onEarbuds = studioViewModel::triggerEarbuds,
                    onIdle = studioViewModel::activateIdle,
                    onDualTaskPreset = studioViewModel::activateDualTask,
                    onClearSplit = studioViewModel::clearSecondaryActivity,
                    onOffsetYChange = studioViewModel::setOffsetY,
                    onOffsetXChange = studioViewModel::setOffsetX,
                    onWidthChange = studioViewModel::setCompactWidth,
                    onHeightChange = studioViewModel::setCompactHeight,
                    onResetCalibration = studioViewModel::resetCalibration,
                    onToggleSystemOverlay = {
                        if (!uiState.isOverlayServiceRunning &&
                            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                            ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.POST_NOTIFICATIONS
                            ) != PackageManager.PERMISSION_GRANTED
                        ) {
                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            studioViewModel.toggleSystemOverlay(context)
                        }
                    },
                    onOpenOverlaySettings = { studioViewModel.openOverlaySettings(context) },
                    onToggleLiveBridge = studioViewModel::setLiveBridgeEnabled,
                    onOpenNotificationSettings = { studioViewModel.openNotificationListenerSettings(context) },
                    onToggleLockCompanion = studioViewModel::setLockCompanionEnabled,
                    onOpenLockSimulator = studioViewModel::openLockSimulator,
                    onCloseLockSimulator = studioViewModel::closeLockSimulator,
                    onLaunchRealLockCompanion = { studioViewModel.launchRealLockCompanionActivity(context) }
                )
            }
        }
    }
}
