package com.example.ui.studio

import android.content.Context
import android.content.Intent
import androidx.lifecycle.ViewModel
import com.example.bridge.SystemPermissionHelper
import com.example.data.IslandStateRepository
import com.example.lockscreen.LockScreenCompanionActivity
import com.example.model.IslandUiState
import com.example.overlay.OverlayForegroundService
import kotlinx.coroutines.flow.StateFlow

class IslandStudioViewModel : ViewModel() {

    val uiState: StateFlow<IslandUiState> = IslandStateRepository.state

    fun initAndRefresh(context: Context) {
        IslandStateRepository.ensureInitialized(context)
        IslandStateRepository.updateSystemFlags(
            overlayPermissionGranted = SystemPermissionHelper.isOverlayPermissionGranted(context),
            notificationAccessGranted = SystemPermissionHelper.isNotificationListenerGranted(context),
            deviceLocked = SystemPermissionHelper.isKeyguardLocked(context)
        )
    }

    // --- Presentation & Calibration ---

    fun toggleExpanded() = IslandStateRepository.toggleExpanded()
    fun setExpanded(expanded: Boolean) = IslandStateRepository.setExpanded(expanded)
    fun swapMinimalBubble() = IslandStateRepository.swapMinimalBubbleToPrimary()
    fun clearSecondaryActivity() = IslandStateRepository.clearSecondaryActivity()

    fun setOffsetY(dp: Float) = IslandStateRepository.updateCalibration { it.copy(offsetYDp = dp) }
    fun setOffsetX(dp: Float) = IslandStateRepository.updateCalibration { it.copy(offsetXDp = dp) }
    fun setCompactWidth(dp: Float) = IslandStateRepository.updateCalibration { it.copy(compactWidthDp = dp) }
    fun setCompactHeight(dp: Float) = IslandStateRepository.updateCalibration { it.copy(compactHeightDp = dp) }
    fun resetCalibration() = IslandStateRepository.resetCalibration()

    // --- Activity Launchers ---

    fun activateIdle() = IslandStateRepository.activateIdle()
    fun activateTorch() = IslandStateRepository.activateTorch(expand = true, turnOn = true)
    fun activateMedia() = IslandStateRepository.activateMedia(expand = false, autoPlay = true)
    fun triggerIncomingCall() = IslandStateRepository.triggerIncomingCall(expand = true)
    fun triggerActiveCall() = IslandStateRepository.triggerActiveCallCompact()
    fun triggerAlert() = IslandStateRepository.triggerShowcaseNotification(withProgress = false)
    fun triggerProgressAlert() = IslandStateRepository.triggerShowcaseNotification(withProgress = true)
    fun triggerTimer() = IslandStateRepository.triggerTimer(expand = false)
    fun triggerCharging() = IslandStateRepository.triggerChargingRing(expand = false)
    fun triggerEarbuds() = IslandStateRepository.triggerEarbudsPill(expand = false)

    fun activateDualTask(primary: String, secondary: String) =
        IslandStateRepository.activateDualTaskPreset(primary, secondary)

    // --- Interactive Activity Controls ---

    fun onMediaPrevious() = IslandStateRepository.skipMedia(-1)
    fun onMediaPlayPause() = IslandStateRepository.toggleMediaPlayback()
    fun onMediaNext() = IslandStateRepository.skipMedia(1)
    fun onMediaSeek(progress: Float) = IslandStateRepository.seekMedia(progress)
    fun onMediaOpenApp() = IslandStateRepository.openActiveMediaApp()
    fun onNotificationOpen() = IslandStateRepository.openActiveNotification()
    fun onNotificationDismiss() = IslandStateRepository.dismissActiveNotification()
    fun onCallAnswer() = IslandStateRepository.answerCall()
    fun onCallDeclineOrEnd() = IslandStateRepository.declineOrEndCall()
    fun onCallToggleMute() = IslandStateRepository.toggleCallMute()
    fun onCallToggleSpeaker() = IslandStateRepository.toggleCallSpeaker()
    fun onTorchToggle() = IslandStateRepository.toggleTorchPower()
    fun onTorchBrightnessChanged(fraction: Float) = IslandStateRepository.setTorchBrightness(fraction)
    fun onTimerToggle() = IslandStateRepository.toggleTimerRunning()
    fun onTimerAddMinute() = IslandStateRepository.addOneMinuteToTimer()
    fun onTimerCancel() = IslandStateRepository.cancelTimer()

    // --- System Overlay & Bridges ---

    fun toggleSystemOverlay(context: Context) {
        val current = uiState.value
        if (current.isOverlayServiceRunning) {
            OverlayForegroundService.stop(context)
            IslandStateRepository.showTransientBanner("Dynamic Island overlay stopped")
        } else if (SystemPermissionHelper.isOverlayPermissionGranted(context)) {
            OverlayForegroundService.start(context)
            IslandStateRepository.showTransientBanner("Dynamic Island active over top cutout")
        } else {
            SystemPermissionHelper.openOverlayPermissionSettings(context)
            IslandStateRepository.showTransientBanner("Allow Draw Over Other Apps to launch island")
        }
    }

    fun openOverlaySettings(context: Context) = SystemPermissionHelper.openOverlayPermissionSettings(context)
    fun openNotificationListenerSettings(context: Context) = SystemPermissionHelper.openNotificationListenerSettings(context)
    fun setLiveBridgeEnabled(enabled: Boolean) = IslandStateRepository.setLiveBridgeEnabled(enabled)
    fun setLockCompanionEnabled(enabled: Boolean) = IslandStateRepository.setLockCompanionEnabled(enabled)
    fun openLockSimulator() = IslandStateRepository.setLockSimulatorActive(true)
    fun closeLockSimulator() = IslandStateRepository.setLockSimulatorActive(false)
    fun launchRealLockCompanionActivity(context: Context) {
        context.startActivity(Intent(context, LockScreenCompanionActivity::class.java))
    }
}
