package com.example.data

import android.app.PendingIntent
import android.content.Context
import android.graphics.Bitmap
import com.example.hardware.DeviceTelemetryMonitor
import com.example.hardware.HardwareTorchController
import com.example.model.CallPhase
import com.example.model.CutoutCalibration
import com.example.model.IslandActivity
import com.example.model.IslandMediaCatalog
import com.example.model.IslandUiState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Central state engine driving the iPhone-style Dynamic Island across MainActivity Studio,
 * OverlayForegroundService (WindowManager), LockScreenCompanionActivity, and live hardware bridges.
 *
 * Supports all 3 official presentations: Idle, Compact, Minimal (split bubble for 2 active tasks),
 * and Expanded—with zero background coroutines running when idle.
 */
object IslandStateRepository {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var prefsStore: OverlayPreferencesStore? = null
    private var torchController: HardwareTorchController? = null
    private var telemetryMonitor: DeviceTelemetryMonitor? = null
    private var isInitialized = false

    private var tickerJob: Job? = null
    private var bannerClearJob: Job? = null
    private var transientAutoDismissJob: Job? = null

    private val _state = MutableStateFlow(IslandUiState())
    val state: StateFlow<IslandUiState> = _state.asStateFlow()

    fun ensureInitialized(context: Context) {
        if (isInitialized) return
        isInitialized = true
        val appCtx = context.applicationContext

        val store = OverlayPreferencesStore(appCtx)
        prefsStore = store
        scope.launch {
            val saved = store.preferencesFlow.first()
            _state.update {
                it.copy(
                    calibration = saved.calibration,
                    isLockCompanionEnabled = saved.isLockCompanionEnabled,
                    isLiveBridgeEnabled = saved.isLiveBridgeEnabled
                )
            }
        }

        val torch = HardwareTorchController(appCtx) { isOn, level ->
            handleExternalTorchCallback(isOn, level)
        }
        torchController = torch
        val initialTorch = torch.initialSnapshot()
        _state.update { it.copy(torchSnapshot = initialTorch) }

        val telemetry = DeviceTelemetryMonitor(
            context = appCtx,
            onBatteryChanged = { percent, isCharging, justPluggedIn ->
                _state.update {
                    it.copy(
                        liveBatteryPercent = percent,
                        isDeviceCharging = isCharging
                    )
                }
                if (justPluggedIn) {
                    triggerChargingRing(autoCollapseAfterMs = 4500L)
                }
            },
            onBluetoothAudioChanged = { deviceName, connected ->
                _state.update { it.copy(connectedAudioDeviceName = if (connected) deviceName else null) }
                if (connected && deviceName != null) {
                    triggerEarbudsPill(deviceName = deviceName, expand = false)
                }
            }
        )
        telemetryMonitor = telemetry
        telemetry.start()
    }

    // --- Presentation & Calibration ---

    fun toggleExpanded() {
        val current = _state.value
        if (current.primaryActivity == null) {
            // Tapping the resting cutout pill gently reveals quick Media or Torch
            activateTorch(expand = true, turnOn = true)
            return
        }
        _state.update { it.copy(isExpanded = !it.isExpanded) }
    }

    fun setExpanded(expanded: Boolean) {
        _state.update { it.copy(isExpanded = expanded) }
    }

    fun swapMinimalBubbleToPrimary() {
        val current = _state.value
        val secondary = current.secondaryActivity ?: return
        val primary = current.primaryActivity
        _state.update {
            it.copy(
                primaryActivity = secondary,
                secondaryActivity = primary,
                isExpanded = true
            )
        }
        ensureTickerIfNeeded()
    }

    fun updateCalibration(transform: (CutoutCalibration) -> CutoutCalibration) {
        val next = transform(_state.value.calibration)
        val clamped = next.copy(
            offsetYDp = next.offsetYDp.coerceIn(0f, 36f),
            offsetXDp = next.offsetXDp.coerceIn(-24f, 24f),
            compactWidthDp = next.compactWidthDp.coerceIn(112f, 176f),
            compactHeightDp = next.compactHeightDp.coerceIn(30f, 44f)
        )
        _state.update { it.copy(calibration = clamped) }
        scope.launch { prefsStore?.saveCalibration(clamped) }
    }

    fun resetCalibration() {
        updateCalibration { CutoutCalibration() }
    }

    fun setLockCompanionEnabled(enabled: Boolean) {
        _state.update { it.copy(isLockCompanionEnabled = enabled) }
        scope.launch { prefsStore?.saveLockCompanionEnabled(enabled) }
    }

    fun setLiveBridgeEnabled(enabled: Boolean) {
        _state.update { it.copy(isLiveBridgeEnabled = enabled) }
        scope.launch { prefsStore?.saveLiveBridgeEnabled(enabled) }
    }

    fun updateSystemFlags(
        overlayPermissionGranted: Boolean? = null,
        notificationAccessGranted: Boolean? = null,
        overlayServiceRunning: Boolean? = null,
        deviceLocked: Boolean? = null
    ) {
        _state.update { current ->
            current.copy(
                isOverlayPermissionGranted = overlayPermissionGranted ?: current.isOverlayPermissionGranted,
                isNotificationAccessGranted = notificationAccessGranted ?: current.isNotificationAccessGranted,
                isOverlayServiceRunning = overlayServiceRunning ?: current.isOverlayServiceRunning,
                isDeviceLocked = deviceLocked ?: current.isDeviceLocked
            )
        }
    }

    fun setLockSimulatorActive(active: Boolean) {
        _state.update { it.copy(isLockSimulatorActive = active) }
    }

    // --- Idle / Clear ---

    fun activateIdle() {
        transientAutoDismissJob?.cancel()
        if (_state.value.torchSnapshot.isOn) {
            setTorchHardware(isOn = false, brightnessFraction = _state.value.torchSnapshot.brightnessFraction)
        }
        _state.update {
            it.copy(
                primaryActivity = null,
                secondaryActivity = null,
                isExpanded = false
            )
        }
        stopTicker()
    }

    fun clearSecondaryActivity() {
        _state.update { it.copy(secondaryActivity = null) }
        ensureTickerIfNeeded()
    }

    // --- Torch On/Off + Real Hardware Brightness ---

    fun activateTorch(expand: Boolean = true, turnOn: Boolean = true) {
        transientAutoDismissJob?.cancel()
        val currentTorch = _state.value.torchSnapshot
        val updated = setTorchHardware(turnOn, currentTorch.brightnessFraction)
        pushActivity(updated, expand = expand)
    }

    fun toggleTorchPower() {
        val currentTorch = _state.value.torchSnapshot
        val nextOn = !currentTorch.isOn
        val updated = setTorchHardware(nextOn, currentTorch.brightnessFraction)
        syncTorchAcrossSlots(updated)
        if (!nextOn) {
            showTransientBanner("Torch turned off")
        }
    }

    fun setTorchBrightness(fraction: Float) {
        val clamped = fraction.coerceIn(0.1f, 1.0f)
        val updated = setTorchHardware(isOn = true, brightnessFraction = clamped)
        syncTorchAcrossSlots(updated)
    }

    private fun setTorchHardware(isOn: Boolean, brightnessFraction: Float): IslandActivity.Torch {
        val controller = torchController
        val updated = controller?.applyTorch(isOn, brightnessFraction) ?: _state.value.torchSnapshot.copy(
            isOn = isOn,
            brightnessFraction = brightnessFraction.coerceIn(0.1f, 1.0f)
        )
        _state.update { it.copy(torchSnapshot = updated) }
        return updated
    }

    private fun handleExternalTorchCallback(isOn: Boolean, level: Int) {
        val prev = _state.value.torchSnapshot
        val nextFraction = if (isOn && prev.supportsVariableStrength && prev.maxHardwareLevel > 1) {
            (level.toFloat() / prev.maxHardwareLevel.toFloat()).coerceIn(0.1f, 1.0f)
        } else {
            prev.brightnessFraction
        }
        val updated = prev.copy(
            isOn = isOn,
            brightnessFraction = nextFraction,
            hardwareStrengthLevel = level
        )
        _state.update { it.copy(torchSnapshot = updated) }
        syncTorchAcrossSlots(updated)
    }

    private fun syncTorchAcrossSlots(updated: IslandActivity.Torch) {
        _state.update { state ->
            val nextPrimary = if (state.primaryActivity is IslandActivity.Torch) updated else state.primaryActivity
            val nextSecondary = if (state.secondaryActivity is IslandActivity.Torch) updated else state.secondaryActivity
            state.copy(
                primaryActivity = nextPrimary,
                secondaryActivity = nextSecondary
            )
        }
    }

    // --- Media ---

    fun activateMedia(expand: Boolean = false, autoPlay: Boolean = true) {
        transientAutoDismissJob?.cancel()
        val track = IslandMediaCatalog.tracks[0]
        val media = IslandActivity.Media(
            trackTitle = track.title,
            artist = track.artist,
            albumArtRes = track.albumArtRes,
            isPlaying = autoPlay,
            progress = 0.77f,
            durationSec = track.durationSec,
            trackIndex = 0,
            isLiveSource = false
        )
        pushActivity(media, expand = expand)
        ensureTickerIfNeeded()
    }

    fun toggleMediaPlayback() {
        mutateMedia { it.copy(isPlaying = !it.isPlaying) }
        ensureTickerIfNeeded()
    }

    fun seekMedia(progress: Float) {
        mutateMedia { it.copy(progress = progress.coerceIn(0f, 1f)) }
    }

    fun skipMedia(delta: Int) {
        mutateMedia { media ->
            val tracks = IslandMediaCatalog.tracks
            val nextIndex = ((media.trackIndex + delta) % tracks.size + tracks.size) % tracks.size
            val nextTrack = tracks[nextIndex]
            media.copy(
                trackTitle = nextTrack.title,
                artist = nextTrack.artist,
                albumArtRes = nextTrack.albumArtRes,
                albumArtBitmap = null,
                progress = 0f,
                durationSec = nextTrack.durationSec,
                trackIndex = nextIndex,
                isLiveSource = false
            )
        }
        ensureTickerIfNeeded()
    }

    private fun mutateMedia(transform: (IslandActivity.Media) -> IslandActivity.Media) {
        _state.update { state ->
            when {
                state.primaryActivity is IslandActivity.Media ->
                    state.copy(primaryActivity = transform(state.primaryActivity))
                state.secondaryActivity is IslandActivity.Media ->
                    state.copy(secondaryActivity = transform(state.secondaryActivity))
                else -> state
            }
        }
    }

    // --- Calls (Incoming & Active) ---

    fun triggerIncomingCall(expand: Boolean = true) {
        transientAutoDismissJob?.cancel()
        val call = IslandActivity.Call(
            callerName = "Tania Castillo",
            callerSubtitle = "mobile",
            phase = CallPhase.RINGING,
            elapsedSec = 0
        )
        pushActivity(call, expand = expand)
        ensureTickerIfNeeded()
    }

    fun triggerActiveCallCompact() {
        transientAutoDismissJob?.cancel()
        val call = IslandActivity.Call(
            callerName = "Tania Castillo",
            callerSubtitle = "mobile",
            phase = CallPhase.CONNECTED,
            elapsedSec = 8
        )
        pushActivity(call, expand = false)
        ensureTickerIfNeeded()
    }

    fun answerCall() {
        mutateCall { it.copy(phase = CallPhase.CONNECTED, elapsedSec = 0) }
        ensureTickerIfNeeded()
    }

    fun toggleCallMute() {
        mutateCall { it.copy(isMuted = !it.isMuted) }
    }

    fun toggleCallSpeaker() {
        mutateCall { it.copy(isSpeakerOn = !it.isSpeakerOn) }
    }

    fun declineOrEndCall() {
        val activeCall = (_state.value.primaryActivity as? IslandActivity.Call)
            ?: (_state.value.secondaryActivity as? IslandActivity.Call)
        val msg = if (activeCall?.phase == CallPhase.CONNECTED) {
            "Call ended · ${formatMinutesSeconds(activeCall.elapsedSec)}"
        } else {
            "Call declined"
        }
        dismissActivityOfType<IslandActivity.Call>()
        showTransientBanner(msg)
    }

    private fun mutateCall(transform: (IslandActivity.Call) -> IslandActivity.Call) {
        _state.update { state ->
            when {
                state.primaryActivity is IslandActivity.Call ->
                    state.copy(primaryActivity = transform(state.primaryActivity))
                state.secondaryActivity is IslandActivity.Call ->
                    state.copy(secondaryActivity = transform(state.secondaryActivity))
                else -> state
            }
        }
    }

    // --- Notifications ---

    fun triggerShowcaseNotification(withProgress: Boolean = false) {
        transientAutoDismissJob?.cancel()
        val notif = if (withProgress) {
            IslandActivity.Notification(
                id = "notif_prog_${System.currentTimeMillis()}",
                sourceApp = "AirDrop Transfer",
                title = "Receiving Studio Reel",
                message = "24.8 MB · High-speed wireless transfer",
                timestamp = currentTimeString(),
                progress = 0.28f,
                progressLabel = "28%"
            )
        } else {
            IslandActivity.Notification(
                id = "notif_std_${System.currentTimeMillis()}",
                sourceApp = "Messages",
                title = "Alex Rivera",
                message = "Landing at JFK in 55m — see you outside Terminal 4!",
                timestamp = currentTimeString()
            )
        }
        pushActivity(notif, expand = true)
        ensureTickerIfNeeded()
    }

    fun openActiveNotification() {
        val notif = (_state.value.primaryActivity as? IslandActivity.Notification)
            ?: (_state.value.secondaryActivity as? IslandActivity.Notification)
            ?: return
        val intent = notif.contentIntent
        if (intent != null) {
            runCatching { intent.send() }
        } else {
            showTransientBanner("Opened \"${notif.title}\"")
        }
        dismissActivityOfType<IslandActivity.Notification>()
    }

    fun dismissActiveNotification() {
        dismissActivityOfType<IslandActivity.Notification>()
    }

    // --- Live Countdown Timer ---

    fun triggerTimer(expand: Boolean = false) {
        transientAutoDismissJob?.cancel()
        val timer = IslandActivity.Timer(
            label = "Countdown",
            totalSec = 60,
            remainingSec = 51,
            isRunning = true
        )
        pushActivity(timer, expand = expand)
        ensureTickerIfNeeded()
    }

    fun toggleTimerRunning() {
        mutateTimer { it.copy(isRunning = !it.isRunning) }
        ensureTickerIfNeeded()
    }

    fun addOneMinuteToTimer() {
        mutateTimer {
            val nextTotal = (it.totalSec + 60).coerceAtMost(3599)
            val nextRem = (it.remainingSec + 60).coerceAtMost(3599)
            it.copy(totalSec = nextTotal, remainingSec = nextRem, isRunning = true)
        }
        ensureTickerIfNeeded()
    }

    fun cancelTimer() {
        dismissActivityOfType<IslandActivity.Timer>()
    }

    private fun mutateTimer(transform: (IslandActivity.Timer) -> IslandActivity.Timer) {
        _state.update { state ->
            when {
                state.primaryActivity is IslandActivity.Timer ->
                    state.copy(primaryActivity = transform(state.primaryActivity))
                state.secondaryActivity is IslandActivity.Timer ->
                    state.copy(secondaryActivity = transform(state.secondaryActivity))
                else -> state
            }
        }
    }

    // --- Battery Charging Ring ---

    fun triggerChargingRing(expand: Boolean = false, autoCollapseAfterMs: Long? = null) {
        val percent = _state.value.liveBatteryPercent
        val charging = IslandActivity.Charging(
            batteryPercent = percent,
            isCharging = true
        )
        pushActivity(charging, expand = expand)
        transientAutoDismissJob?.cancel()
        if (autoCollapseAfterMs != null) {
            transientAutoDismissJob = scope.launch {
                delay(autoCollapseAfterMs)
                if (_state.value.primaryActivity is IslandActivity.Charging && !_state.value.isExpanded) {
                    dismissActivityOfType<IslandActivity.Charging>()
                }
            }
        }
    }

    // --- Earbuds / Bluetooth Connection ---

    fun triggerEarbudsPill(
        deviceName: String? = null,
        expand: Boolean = false
    ) {
        transientAutoDismissJob?.cancel()
        val resolvedName = deviceName ?: _state.value.connectedAudioDeviceName ?: "AirPods Pro"
        val earbuds = IslandActivity.Earbuds(
            deviceName = resolvedName,
            leftPercent = 94,
            rightPercent = 92,
            casePercent = 80,
            isConnected = true
        )
        pushActivity(earbuds, expand = expand)
    }

    // --- Dual-Task Minimal Split Helper ---

    fun activateDualTaskPreset(primaryKind: String, secondaryKind: String) {
        transientAutoDismissJob?.cancel()
        val primary = buildPresetActivity(primaryKind)
        val secondary = buildPresetActivity(secondaryKind)
        _state.update {
            it.copy(
                primaryActivity = primary,
                secondaryActivity = secondary,
                isExpanded = false
            )
        }
        ensureTickerIfNeeded()
    }

    private fun buildPresetActivity(kind: String): IslandActivity = when (kind) {
        "torch" -> setTorchHardware(isOn = true, brightnessFraction = _state.value.torchSnapshot.brightnessFraction)
        "timer" -> IslandActivity.Timer(label = "Timer", totalSec = 60, remainingSec = 51, isRunning = true)
        "charging" -> IslandActivity.Charging(batteryPercent = _state.value.liveBatteryPercent, isCharging = true)
        "earbuds" -> IslandActivity.Earbuds(
            deviceName = _state.value.connectedAudioDeviceName ?: "AirPods Pro",
            leftPercent = 94,
            rightPercent = 92,
            casePercent = 80
        )
        "call" -> IslandActivity.Call("Tania Castillo", "mobile", CallPhase.CONNECTED, elapsedSec = 8)
        else -> {
            val track = IslandMediaCatalog.tracks[0]
            IslandActivity.Media(
                trackTitle = track.title,
                artist = track.artist,
                albumArtRes = track.albumArtRes,
                isPlaying = true,
                progress = 0.77f,
                durationSec = track.durationSec,
                trackIndex = 0
            )
        }
    }

    // --- Live NotificationListener Bridge ---

    fun onLiveNotificationReceived(
        id: String,
        sourceApp: String,
        title: String,
        message: String,
        progress: Float?,
        contentIntent: PendingIntent?
    ) {
        if (!_state.value.isLiveBridgeEnabled) return
        val notif = IslandActivity.Notification(
            id = id,
            sourceApp = sourceApp,
            title = title,
            message = message,
            timestamp = currentTimeString(),
            progress = progress,
            progressLabel = progress?.let { "${(it.coerceIn(0f, 1f) * 100).toInt()}%" },
            contentIntent = contentIntent,
            isLiveSource = true
        )
        pushActivity(notif, expand = true)
        ensureTickerIfNeeded()
    }

    fun onLiveMediaSessionUpdated(
        title: String,
        artist: String,
        artBitmap: Bitmap?,
        isPlaying: Boolean
    ) {
        if (!_state.value.isLiveBridgeEnabled) return
        val media = IslandActivity.Media(
            trackTitle = title,
            artist = artist,
            albumArtRes = null,
            albumArtBitmap = artBitmap,
            isPlaying = isPlaying,
            progress = 0.45f,
            durationSec = 210,
            isLiveSource = true
        )
        pushActivity(media, expand = false)
        ensureTickerIfNeeded()
    }

    fun showTransientBanner(message: String) {
        bannerClearJob?.cancel()
        _state.update { it.copy(statusBanner = message) }
        bannerClearJob = scope.launch {
            delay(2500L)
            _state.update { it.copy(statusBanner = null) }
        }
    }

    // --- Activity Stack Helpers ---

    private fun pushActivity(activity: IslandActivity, expand: Boolean) {
        _state.update { state ->
            val currentPrimary = state.primaryActivity
            val currentSecondary = state.secondaryActivity
            val newSecondary = when {
                currentPrimary == null -> null
                currentPrimary::class == activity::class -> currentSecondary
                // Preserve ongoing background tasks (Media, Torch, Timer, Call) in the Minimal split bubble!
                isPersistentBackgroundTask(currentPrimary) -> currentPrimary
                else -> currentSecondary?.takeIf { it::class != activity::class }
            }
            state.copy(
                primaryActivity = activity,
                secondaryActivity = newSecondary,
                isExpanded = expand
            )
        }
    }

    private inline fun <reified T : IslandActivity> dismissActivityOfType() {
        _state.update { state ->
            when {
                state.primaryActivity is T -> state.copy(
                    primaryActivity = state.secondaryActivity,
                    secondaryActivity = null,
                    isExpanded = false
                )
                state.secondaryActivity is T -> state.copy(
                    secondaryActivity = null
                )
                else -> state
            }
        }
        ensureTickerIfNeeded()
    }

    private fun isPersistentBackgroundTask(activity: IslandActivity): Boolean = when (activity) {
        is IslandActivity.Media -> activity.isPlaying
        is IslandActivity.Torch -> activity.isOn
        is IslandActivity.Timer -> activity.isRunning
        is IslandActivity.Call -> true
        else -> false
    }

    // --- Strictly Bounded Active Tickers (Zero Idle Loops) ---

    private fun stopTicker() {
        tickerJob?.cancel()
        tickerJob = null
    }

    private fun needsActiveTick(state: IslandUiState): Boolean {
        val list = listOfNotNull(state.primaryActivity, state.secondaryActivity)
        return list.any { act ->
            (act is IslandActivity.Media && act.isPlaying) ||
                (act is IslandActivity.Call && act.phase == CallPhase.CONNECTED) ||
                (act is IslandActivity.Timer && act.isRunning && act.remainingSec > 0) ||
                (act is IslandActivity.Notification && act.progress != null && act.progress < 1f && !act.isLiveSource)
        }
    }

    private fun ensureTickerIfNeeded() {
        if (!needsActiveTick(_state.value)) {
            stopTicker()
            return
        }
        if (tickerJob?.isActive == true) return

        tickerJob = scope.launch {
            while (true) {
                delay(1000L)
                val current = _state.value
                if (!needsActiveTick(current)) break

                _state.update { s ->
                    s.copy(
                        primaryActivity = s.primaryActivity?.let(::tickActivity),
                        secondaryActivity = s.secondaryActivity?.let(::tickActivity)
                    )
                }
            }
            tickerJob = null
        }
    }

    private fun tickActivity(activity: IslandActivity): IslandActivity = when (activity) {
        is IslandActivity.Media -> {
            if (!activity.isPlaying) activity
            else {
                val step = 1f / activity.durationSec.coerceAtLeast(1)
                val next = activity.progress + step
                if (next >= 1f) {
                    val tracks = IslandMediaCatalog.tracks
                    val nextIdx = (activity.trackIndex + 1) % tracks.size
                    val nextTrack = tracks[nextIdx]
                    activity.copy(
                        trackTitle = nextTrack.title,
                        artist = nextTrack.artist,
                        albumArtRes = nextTrack.albumArtRes,
                        albumArtBitmap = null,
                        progress = 0f,
                        durationSec = nextTrack.durationSec,
                        trackIndex = nextIdx,
                        isLiveSource = false
                    )
                } else {
                    activity.copy(progress = next)
                }
            }
        }
        is IslandActivity.Call -> {
            if (activity.phase == CallPhase.CONNECTED) {
                activity.copy(elapsedSec = activity.elapsedSec + 1)
            } else activity
        }
        is IslandActivity.Timer -> {
            if (activity.isRunning && activity.remainingSec > 0) {
                val nextRem = activity.remainingSec - 1
                activity.copy(
                    remainingSec = nextRem,
                    isRunning = nextRem > 0
                )
            } else activity
        }
        is IslandActivity.Notification -> {
            val p = activity.progress
            if (p != null && p < 1f && !activity.isLiveSource) {
                val next = (p + 0.12f).coerceAtMost(1f)
                activity.copy(
                    progress = next,
                    progressLabel = if (next >= 1f) "Done" else "${(next * 100).toInt()}%"
                )
            } else activity
        }
        else -> activity
    }

    private fun currentTimeString(): String =
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())

    fun formatMinutesSeconds(totalSeconds: Int): String {
        val clamped = totalSeconds.coerceAtLeast(0)
        val mins = clamped / 60
        val secs = clamped % 60
        return String.format(Locale.US, "%d:%02d", mins, secs)
    }

    fun formatTimerClock(totalSeconds: Int): String {
        val clamped = totalSeconds.coerceAtLeast(0)
        val mins = clamped / 60
        val secs = clamped % 60
        return String.format(Locale.US, "%02d:%02d", mins, secs)
    }
}
