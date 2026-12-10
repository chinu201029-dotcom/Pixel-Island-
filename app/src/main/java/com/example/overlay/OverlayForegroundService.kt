package com.example.overlay

import android.app.KeyguardManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.core.app.NotificationCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.example.MainActivity
import com.example.R
import com.example.data.IslandStateRepository
import com.example.lockscreen.LockScreenCompanionActivity
import com.example.model.CutoutCalibration
import com.example.ui.island.DynamicIslandSurface
import com.example.ui.island.IslandCallbacks
import com.example.ui.theme.ObsidianIslandTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Foreground Service hosting the real system-wide iPhone-style Dynamic Island
 * via WindowManager, aligned directly over the phone's top camera cutout using
 * live user CutoutCalibration offsets and keyguard-aware lock-screen handoff.
 */
class OverlayForegroundService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private lateinit var windowManager: WindowManager
    private lateinit var keyguardManager: KeyguardManager
    private var overlayView: ComposeView? = null
    private var layoutParams: WindowManager.LayoutParams? = null
    private var lifecycleOwner: OverlayComposeLifecycleOwner? = null
    private var isReceiverRegistered = false

    private val screenAndKeyguardReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_SCREEN_ON -> handleScreenWake()
                Intent.ACTION_USER_PRESENT -> handleDeviceUnlocked()
                Intent.ACTION_SCREEN_OFF -> {
                    IslandStateRepository.updateSystemFlags(deviceLocked = true)
                    overlayView?.visibility = View.GONE
                }
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        IslandStateRepository.ensureInitialized(applicationContext)
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        keyguardManager = getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager

        createNotificationChannel()
        startAsForeground()
        registerKeyguardReceiver()

        if (!Settings.canDrawOverlays(this)) {
            IslandStateRepository.updateSystemFlags(
                overlayPermissionGranted = false,
                overlayServiceRunning = false
            )
            stopSelf()
            return
        }

        attachOverlayView()
        observeCalibrationChanges()
        IslandStateRepository.updateSystemFlags(
            overlayPermissionGranted = true,
            overlayServiceRunning = true,
            deviceLocked = keyguardManager.isKeyguardLocked
        )
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }
        return START_STICKY
    }

    override fun onDestroy() {
        super.onDestroy()
        serviceScope.cancel()
        unregisterKeyguardReceiver()
        detachOverlayView()
        IslandStateRepository.updateSystemFlags(overlayServiceRunning = false)
    }

    private fun attachOverlayView() {
        if (overlayView != null) return

        val owner = OverlayComposeLifecycleOwner().apply {
            onCreate()
            onResume()
        }
        lifecycleOwner = owner

        val initialCalibration = IslandStateRepository.state.value.calibration
        val params = buildLayoutParams(initialCalibration)
        layoutParams = params

        val composeView = ComposeView(this).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
            setViewTreeLifecycleOwner(owner)
            setViewTreeSavedStateRegistryOwner(owner)
            setViewTreeViewModelStoreOwner(owner)

            setContent {
                ObsidianIslandTheme {
                    val uiState by IslandStateRepository.state.collectAsStateWithLifecycle()
                    val callbacks = buildRepositoryCallbacks()

                    DynamicIslandSurface(
                        primaryActivity = uiState.primaryActivity,
                        secondaryActivity = uiState.secondaryActivity,
                        isExpanded = uiState.isExpanded,
                        calibration = uiState.calibration,
                        callbacks = callbacks
                    )
                }
            }
        }

        runCatching {
            windowManager.addView(composeView, params)
            overlayView = composeView
            if (keyguardManager.isKeyguardLocked) {
                composeView.visibility = View.GONE
            }
        }.onFailure {
            owner.onPause()
            owner.onDestroy()
            lifecycleOwner = null
            stopSelf()
        }
    }

    private fun detachOverlayView() {
        overlayView?.let { view ->
            runCatching { windowManager.removeViewImmediate(view) }
        }
        overlayView = null
        layoutParams = null
        lifecycleOwner?.let { owner ->
            owner.onPause()
            owner.onDestroy()
        }
        lifecycleOwner = null
    }

    private fun observeCalibrationChanges() {
        serviceScope.launch {
            IslandStateRepository.state
                .map { it.calibration }
                .distinctUntilChanged()
                .collect { calibration ->
                    val view = overlayView ?: return@collect
                    val params = layoutParams ?: return@collect
                    applyCalibrationToParams(params, calibration)
                    runCatching { windowManager.updateViewLayout(view, params) }
                }
        }
    }

    private fun buildLayoutParams(calibration: CutoutCalibration): WindowManager.LayoutParams {
        val windowType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
            WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED

        return WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            windowType,
            flags,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
            applyCalibrationToParams(this, calibration)
        }
    }

    private fun applyCalibrationToParams(
        params: WindowManager.LayoutParams,
        calibration: CutoutCalibration
    ) {
        params.x = dpToPx(calibration.offsetXDp)
        params.y = dpToPx(calibration.offsetYDp)
    }

    private fun dpToPx(dp: Float): Int =
        TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            dp,
            resources.displayMetrics
        ).roundToInt()

    private fun handleScreenWake() {
        val isLocked = keyguardManager.isKeyguardLocked
        IslandStateRepository.updateSystemFlags(deviceLocked = isLocked)

        if (isLocked) {
            overlayView?.visibility = View.GONE
            if (IslandStateRepository.state.value.isLockCompanionEnabled) {
                val lockIntent = Intent(this, LockScreenCompanionActivity::class.java).apply {
                    addFlags(
                        Intent.FLAG_ACTIVITY_NEW_TASK or
                            Intent.FLAG_ACTIVITY_SINGLE_TOP or
                            Intent.FLAG_ACTIVITY_NO_ANIMATION
                    )
                }
                runCatching { startActivity(lockIntent) }
            }
        } else {
            overlayView?.visibility = View.VISIBLE
        }
    }

    private fun handleDeviceUnlocked() {
        IslandStateRepository.updateSystemFlags(deviceLocked = false)
        overlayView?.visibility = View.VISIBLE
    }

    private fun registerKeyguardReceiver() {
        if (isReceiverRegistered) return
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_USER_PRESENT)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(screenAndKeyguardReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            registerReceiver(screenAndKeyguardReceiver, filter)
        }
        isReceiverRegistered = true
    }

    private fun unregisterKeyguardReceiver() {
        if (!isReceiverRegistered) return
        runCatching { unregisterReceiver(screenAndKeyguardReceiver) }
        isReceiverRegistered = false
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.fgs_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.fgs_channel_desc)
                setShowBadge(false)
            }
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(): Notification {
        val openStudioIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val stopIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, OverlayForegroundService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(getString(R.string.fgs_notif_title))
            .setContentText(getString(R.string.fgs_notif_body))
            .setContentIntent(openStudioIntent)
            .setOngoing(true)
            .setSilent(true)
            .addAction(0, getString(R.string.fgs_action_stop), stopIntent)
            .build()
    }

    private fun startAsForeground() {
        val notification = buildNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun buildRepositoryCallbacks(): IslandCallbacks = IslandCallbacks(
        onToggleExpand = IslandStateRepository::toggleExpanded,
        onCollapse = { IslandStateRepository.setExpanded(false) },
        onSwapMinimalBubble = IslandStateRepository::swapMinimalBubbleToPrimary,
        onMediaPrevious = { IslandStateRepository.skipMedia(-1) },
        onMediaPlayPause = IslandStateRepository::toggleMediaPlayback,
        onMediaNext = { IslandStateRepository.skipMedia(1) },
        onMediaSeek = IslandStateRepository::seekMedia,
        onMediaOpenApp = IslandStateRepository::openActiveMediaApp,
        onNotificationOpen = IslandStateRepository::openActiveNotification,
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

    companion object {
        private const val CHANNEL_ID = "dynamic_island_overlay_channel"
        private const val NOTIFICATION_ID = 4091
        const val ACTION_STOP = "com.example.overlay.ACTION_STOP"

        fun start(context: Context) {
            val intent = Intent(context, OverlayForegroundService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            val intent = Intent(context, OverlayForegroundService::class.java)
            context.stopService(intent)
        }
    }
}
