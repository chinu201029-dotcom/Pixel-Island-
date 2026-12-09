package com.example.ui.studio

import android.content.Context
import android.content.Intent
import androidx.lifecycle.ViewModel
import com.example.bridge.SystemPermissionHelper
import com.example.data.IslandStateRepository
import com.example.lockscreen.LockScreenCompanionActivity
import com.example.model.DockCorner
import com.example.model.IslandUiState
import com.example.overlay.OverlayForegroundService
import kotlinx.coroutines.flow.StateFlow

class IslandStudioViewModel : ViewModel() {

    val uiState: StateFlow<IslandUiState> = IslandStateRepository.state

    fun initAndRefresh(context: Context) {
        IslandStateRepository.ensureInitialized(context)
        IslandStateRepository.refreshIdleClockSnapshot()
        IslandStateRepository.updateSystemFlags(
            overlayPermissionGranted = SystemPermissionHelper.isOverlayPermissionGranted(context),
            notificationAccessGranted = SystemPermissionHelper.isNotificationListenerGranted(context),
            deviceLocked = SystemPermissionHelper.isKeyguardLocked(context)
        )
    }

    fun selectDockCorner(corner: DockCorner) {
        IslandStateRepository.setDockCorner(corner)
    }

    fun setEdgeInset(insetDp: Float) {
        IslandStateRepository.setEdgeInsetDp(insetDp)
    }

    fun toggleExpanded() = IslandStateRepository.toggleExpanded()
    fun setExpanded(expanded: Boolean) = IslandStateRepository.setExpanded(expanded)

    fun activateIdle() = IslandStateRepository.activateIdle(collapse = true)
    fun activateMedia() = IslandStateRepository.activateShowcaseMedia(expand = true, autoPlay = true)
    fun triggerStandardAlert() = IslandStateRepository.triggerStandardAlert(expand = true)
    fun triggerProgressAlert() = IslandStateRepository.triggerProgressAlert(expand = true)
    fun triggerIncomingCall() = IslandStateRepository.triggerIncomingCall(expand = true)

    fun onMediaPrevious() = IslandStateRepository.skipMedia(-1)
    fun onMediaPlayPause() = IslandStateRepository.toggleMediaPlayback()
    fun onMediaNext() = IslandStateRepository.skipMedia(1)
    fun onMediaSeek(progress: Float) = IslandStateRepository.seekMedia(progress)
    fun onNotificationOpen() = IslandStateRepository.openActiveNotification()
    fun onNotificationDismiss() = IslandStateRepository.dismissActiveNotification()
    fun onCallAnswer() = IslandStateRepository.answerCall()
    fun onCallDeclineOrEnd() = IslandStateRepository.declineOrEndCall()
    fun onCallToggleMute() = IslandStateRepository.toggleCallMute()

    fun toggleSystemOverlay(context: Context) {
        val current = uiState.value
        if (current.isOverlayServiceRunning) {
            OverlayForegroundService.stop(context)
            IslandStateRepository.showTransientBanner("WindowManager overlay stopped")
        } else if (SystemPermissionHelper.isOverlayPermissionGranted(context)) {
            OverlayForegroundService.start(context)
            IslandStateRepository.showTransientBanner("WindowManager overlay active · ${current.dockCorner.displayName}")
        } else {
            SystemPermissionHelper.openOverlayPermissionSettings(context)
            IslandStateRepository.showTransientBanner("Enable Draw Over Other Apps to launch overlay")
        }
    }

    fun openOverlaySettings(context: Context) {
        SystemPermissionHelper.openOverlayPermissionSettings(context)
    }

    fun openNotificationListenerSettings(context: Context) {
        SystemPermissionHelper.openNotificationListenerSettings(context)
    }

    fun setLiveBridgeEnabled(enabled: Boolean) {
        IslandStateRepository.setLiveBridgeEnabled(enabled)
    }

    fun setLockCompanionEnabled(enabled: Boolean) {
        IslandStateRepository.setLockCompanionEnabled(enabled)
    }

    fun openLockSimulator() {
        IslandStateRepository.setLockSimulatorActive(true)
    }

    fun closeLockSimulator() {
        IslandStateRepository.setLockSimulatorActive(false)
    }

    fun launchRealLockCompanionActivity(context: Context) {
        val intent = Intent(context, LockScreenCompanionActivity::class.java)
        context.startActivity(intent)
    }
}
