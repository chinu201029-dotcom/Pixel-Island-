package com.example.lockscreen

import android.app.KeyguardManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.IslandStateRepository
import com.example.ui.island.IslandCallbacks
import com.example.ui.theme.ObsidianIslandTheme

class LockScreenCompanionActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureKeyguardWindowFlags()
        IslandStateRepository.ensureInitialized(applicationContext)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )

        setContent {
            ObsidianIslandTheme {
                val uiState by IslandStateRepository.state.collectAsStateWithLifecycle()
                val callbacks = IslandCallbacks(
                    onToggleExpand = IslandStateRepository::toggleExpanded,
                    onCollapse = { IslandStateRepository.setExpanded(false) },
                    onSwapMinimalBubble = IslandStateRepository::swapMinimalBubbleToPrimary,
                    onMediaPrevious = { IslandStateRepository.skipMedia(-1) },
                    onMediaPlayPause = IslandStateRepository::toggleMediaPlayback,
                    onMediaNext = { IslandStateRepository.skipMedia(1) },
                    onMediaSeek = IslandStateRepository::seekMedia,
                    onMediaOpenApp = {
                        IslandStateRepository.openActiveMediaApp()
                        requestUnlockAndFinish()
                    },
                    onNotificationOpen = {
                        IslandStateRepository.openActiveNotification()
                        requestUnlockAndFinish()
                    },
                    onNotificationDismiss = IslandStateRepository::dismissActiveNotification,
                    onCallAnswer = IslandStateRepository::answerCall,
                    onCallDeclineOrEnd = IslandStateRepository::declineOrEndCall,
                    onCallToggleMute = IslandStateRepository::toggleCallMute,
                    onCallToggleSpeaker = IslandStateRepository::toggleCallSpeaker,
                    onTorchToggle = IslandStateRepository::toggleTorchPower,
                    onTorchBrightnessChanged = IslandStateRepository::setTorchBrightness,
                    onTimerToggle = IslandStateRepository::toggleTimerRunning,
                    onTimerAddMinute = IslandStateRepository::addOneMinuteToTimer,
                    onTimerCancel = IslandStateRepository::cancelTimer
                )

                LockScreenCompanionScreen(
                    uiState = uiState,
                    isSimulator = false,
                    callbacks = callbacks,
                    onDismissCompanion = { requestUnlockAndFinish() },
                    onTriggerQuickActivity = { key ->
                        when (key) {
                            "torch" -> IslandStateRepository.activateTorch(expand = true, turnOn = true)
                            "media" -> IslandStateRepository.activateMedia(expand = true, autoPlay = true)
                            "call" -> IslandStateRepository.triggerIncomingCall(expand = true)
                            "timer" -> IslandStateRepository.triggerTimer(expand = true)
                        }
                    }
                )
            }
        }
    }

    private fun configureKeyguardWindowFlags() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
            )
        }
    }

    private fun requestUnlockAndFinish() {
        val keyguardManager = getSystemService(KEYGUARD_SERVICE) as? KeyguardManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && keyguardManager?.isKeyguardLocked == true) {
            keyguardManager.requestDismissKeyguard(this, object : KeyguardManager.KeyguardDismissCallback() {
                override fun onDismissSucceeded() {
                    finish()
                }
            })
        } else {
            finish()
        }
    }
}
