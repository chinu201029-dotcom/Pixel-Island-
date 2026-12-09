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

/**
 * Keyguard-aware Lock-Screen Companion Activity.
 * Displays above secure lock screens on screen wake where TYPE_APPLICATION_OVERLAY
 * is restricted by Android 12+ platform security rules.
 */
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
                    onQuickMedia = { IslandStateRepository.activateShowcaseMedia(expand = true, autoPlay = true) },
                    onMediaPrevious = { IslandStateRepository.skipMedia(-1) },
                    onMediaPlayPause = IslandStateRepository::toggleMediaPlayback,
                    onMediaNext = { IslandStateRepository.skipMedia(1) },
                    onMediaSeek = IslandStateRepository::seekMedia,
                    onNotificationOpen = {
                        IslandStateRepository.openActiveNotification()
                        requestUnlockAndFinish()
                    },
                    onNotificationDismiss = IslandStateRepository::dismissActiveNotification,
                    onCallAnswer = IslandStateRepository::answerCall,
                    onCallDeclineOrEnd = IslandStateRepository::declineOrEndCall,
                    onCallToggleMute = IslandStateRepository::toggleCallMute
                )

                LockScreenCompanionScreen(
                    uiState = uiState,
                    isSimulator = false,
                    callbacks = callbacks,
                    onDismissCompanion = { requestUnlockAndFinish() },
                    onTriggerMode = { key ->
                        when (key) {
                            "idle" -> IslandStateRepository.activateIdle(collapse = false)
                            "media" -> IslandStateRepository.activateShowcaseMedia(expand = true, autoPlay = true)
                            "alert" -> IslandStateRepository.triggerStandardAlert(expand = true)
                            "call" -> IslandStateRepository.triggerIncomingCall(expand = true)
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
                override fun onDismissCancelled() {
                    // Stay on companion if user cancels unlock
                }
            })
        } else {
            finish()
        }
    }
}
