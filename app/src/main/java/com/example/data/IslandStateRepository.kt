package com.example.data

import android.app.PendingIntent
import android.content.Context
import com.example.bridge.IslandNotificationListenerService
import com.example.bridge.LiveMediaBridge
import com.example.bridge.LiveMediaSnapshot
import com.example.hardware.DeviceTelemetryMonitor
import com.example.hardware.HardwareTorchController
import com.example.model.CallPhase
import com.example.model.CutoutCalibration
import com.example.model.IslandActivity
import com.example.model.IslandMediaCatalog
import com.example.model.IslandUiState
import com.example.model.RingerState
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
 * Central state engine driving the Dynamic Island across Studio, WindowManager Overlay,
 * Lock-Screen Companion, real MediaSessionManager (Spotify / YouTube Music),
 * real hardware Torch brightness, real Calls, real Notifications, and Ringer/Battery/Earbuds events.
 */
object IslandStateRepository {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var prefsStore: OverlayPreferencesStore? = null
    private var torchController: HardwareTorchController? = null
    private var telemetryMonitor: DeviceTelemetryMonitor? = null
    private var isInitialized = false

    private var lastLiveMediaSnapshot: LiveMediaSnapshot? = null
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
        _state.update { it.copy(torchSnapshot = torch.initialSnapshot()) }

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
                    triggerChargingRing(autoCollapseAfterMs = 4200L)
                }
            },
            onBluetoothAudioChanged = { deviceName, connected ->
                _state.update { it.copy(connectedAudioDeviceName = if (connected) deviceName else null) }
                if (connected && deviceName != null) {
                    triggerEarbudsPill(deviceName = deviceName, expand = false)
                }
            },
            onRingerModeChanged = { ringer ->
                triggerRingerPill(ringer)
            }
        )
        telemetryMonitor = telemetry
        telemetry.start()
    }

    // --- Presentation & Calibration ---

    fun toggleExpanded() {
        val current = _state.value
        if (current.primaryActivity == null) {
            // If Spotify/YouTube Music has a live session, open it; otherwise toggle Torch!
            val liveSnap = lastLiveMediaSnapshot
            if (liveSnap != null) {
                pushActivity(liveSnap.toIslandMedia(), expand = true)
                ensureTickerIfNeeded()
            } else {
                activateTorch(expand = true, turnOn = true)
            }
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
        if (enabled) LiveMediaBridge.refreshActiveSessions()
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
        if (notificationAccessGranted == true) {
            LiveMediaBridge.refreshActiveSessions()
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
        if (!nextOn) showTransientBanner("Torch turned off")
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

    // --- Real Spotify / YouTube Music + Showcase Media ---

    fun onLiveMediaSnapshot(snapshot: LiveMediaSnapshot?) {
        lastLiveMediaSnapshot = snapshot
        _state.update { it.copy(liveMediaAppName = snapshot?.appLabel) }

        if (!_state.value.isLiveBridgeEnabled) return
        if (snapshot == null) {
            // If currently displaying a live media session that ended, dismiss it cleanly
            val primary = _state.value.primaryActivity
            if (primary is IslandActivity.Media && primary.isLiveSource) {
                dismissActivityOfType<IslandActivity.Media>()
            }
            return
        }

        val liveMedia = snapshot.toIslandMedia()
        val currentState = _state.value
        when {
            currentState.primaryActivity is IslandActivity.Media -> {
                _state.update { it.copy(primaryActivity = liveMedia) }
            }
            currentState.secondaryActivity is IslandActivity.Media -> {
                _state.update { it.copy(secondaryActivity = liveMedia) }
            }
            snapshot.isPlaying -> {
                // Spotify / YouTube Music started playing -> bring it cleanly to the Dynamic Island!
                pushActivity(liveMedia, expand = false)
            }
        }
        ensureTickerIfNeeded()
    }

    fun activateMedia(expand: Boolean = false, autoPlay: Boolean = true) {
        transientAutoDismissJob?.cancel()
        val live = lastLiveMediaSnapshot
        if (live != null && _state.value.isLiveBridgeEnabled) {
            pushActivity(live.toIslandMedia(), expand = expand)
            ensureTickerIfNeeded()
            return
        }
        val track = IslandMediaCatalog.tracks[0]
        val media = IslandActivity.Media(
            trackTitle = track.title,
            artist = track.artist,
            albumArtRes = track.albumArtRes,
            isPlaying = autoPlay,
            progress = 0.77f,
            durationSec = track.durationSec,
            trackIndex = 0,
            isLiveSource = false,
            sourceAppLabel = "Demo Player"
        )
        pushActivity(media, expand = expand)
        ensureTickerIfNeeded()
    }

    fun toggleMediaPlayback() {
        val activeMedia = findMediaActivity() ?: return
        if (activeMedia.isLiveSource && LiveMediaBridge.togglePlayPause()) {
            // Optimistically toggle UI for instant zero-lag feel; callback will sync exact state
            mutateMedia { it.copy(isPlaying = !it.isPlaying) }
            ensureTickerIfNeeded()
            return
        }
        mutateMedia { it.copy(isPlaying = !it.isPlaying) }
        ensureTickerIfNeeded()
    }

    fun seekMedia(progress: Float) {
        val clamped = progress.coerceIn(0f, 1f)
        val activeMedia = findMediaActivity() ?: return
        if (activeMedia.isLiveSource) {
            LiveMediaBridge.seekToFraction(clamped)
        }
        mutateMedia { it.copy(progress = clamped) }
    }

    fun skipMedia(delta: Int) {
        val activeMedia = findMediaActivity() ?: return
        if (activeMedia.isLiveSource) {
            val handled = if (delta >= 0) LiveMediaBridge.skipToNext() else LiveMediaBridge.skipToPrevious()
            if (handled) return
        }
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
                isLiveSource = false,
                sourceAppLabel = "Demo Player"
            )
        }
        ensureTickerIfNeeded()
    }

    fun openActiveMediaApp() {
        val activeMedia = findMediaActivity() ?: return
        if (activeMedia.isLiveSource && LiveMediaBridge.openActiveMediaApp()) {
            setExpanded(false)
        } else {
            showTransientBanner("Grant Notification Access to control Spotify & YT Music")
        }
    }

    private fun findMediaActivity(): IslandActivity.Media? =
        (_state.value.primaryActivity as? IslandActivity.Media)
            ?: (_state.value.secondaryActivity as? IslandActivity.Media)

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

    private fun LiveMediaSnapshot.toIslandMedia(): IslandActivity.Media {
        val durSec = (durationMs / 1000L).toInt().coerceAtLeast(1)
        val posMs = currentPositionMs()
        val frac = if (durationMs > 0L) (posMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f
        return IslandActivity.Media(
            trackTitle = title,
            artist = artist,
            albumArtRes = null,
            albumArtBitmap = albumArt,
            isPlaying = isPlaying,
            progress = frac,
            durationSec = durSec,
            isLiveSource = true,
            sourceAppLabel = appLabel
        )
    }

    // --- Calls (Real Call Notification Bridge + Showcase) ---

    fun onLiveCallNotification(
        notificationKey: String,
        callerName: String,
        callerSubtitle: String,
        isRinging: Boolean,
        answerIntent: PendingIntent?,
        declineIntent: PendingIntent?,
        contentIntent: PendingIntent?
    ) {
        transientAutoDismissJob?.cancel()
        val call = IslandActivity.Call(
            callerName = callerName,
            callerSubtitle = callerSubtitle,
            phase = if (isRinging) CallPhase.RINGING else CallPhase.CONNECTED,
            elapsedSec = 0,
            notificationKey = notificationKey,
            answerIntent = answerIntent,
            declineIntent = declineIntent,
            contentIntent = contentIntent
        )
        pushActivity(call, expand = isRinging)
        ensureTickerIfNeeded()
    }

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
        val call = findCallActivity() ?: return
        call.answerIntent?.let { runCatching { it.send() } }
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
        val activeCall = findCallActivity()
        activeCall?.declineIntent?.let { runCatching { it.send() } }
        val msg = if (activeCall?.phase == CallPhase.CONNECTED) {
            "Call ended · ${formatMinutesSeconds(activeCall.elapsedSec)}"
        } else {
            "Call declined"
        }
        dismissActivityOfType<IslandActivity.Call>()
        showTransientBanner(msg)
    }

    private fun findCallActivity(): IslandActivity.Call? =
        (_state.value.primaryActivity as? IslandActivity.Call)
            ?: (_state.value.secondaryActivity as? IslandActivity.Call)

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

    fun onLiveNotificationRemoved(key: String) {
        val currentPrimary = _state.value.primaryActivity
        if (currentPrimary is IslandActivity.Notification && currentPrimary.id == key) {
            dismissActivityOfType<IslandActivity.Notification>()
        } else if (currentPrimary is IslandActivity.Call && currentPrimary.notificationKey == key) {
            dismissActivityOfType<IslandActivity.Call>()
        }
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
        val notif = (_state.value.primaryActivity as? IslandActivity.Notification)
            ?: (_state.value.secondaryActivity as? IslandActivity.Notification)
        if (notif != null && notif.isLiveSource) {
            IslandNotificationListenerService.dismissSystemNotification(notif.id)
        }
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

    // --- Charging, Earbuds & Ringer Mode ---

    fun triggerChargingRing(expand: Boolean = false, autoCollapseAfterMs: Long? = null) {
        val charging = IslandActivity.Charging(
            batteryPercent = _state.value.liveBatteryPercent,
            isCharging = true
        )
        pushActivity(charging, expand = expand)
        scheduleTransientDismiss<IslandActivity.Charging>(autoCollapseAfterMs)
    }

    fun triggerEarbudsPill(deviceName: String? = null, expand: Boolean = false) {
        transientAutoDismissJob?.cancel()
        val resolvedName = deviceName ?: _state.value.connectedAudioDeviceName ?: "AirPods Pro"
        pushActivity(
            IslandActivity.Earbuds(
                deviceName = resolvedName,
                leftPercent = 94,
                rightPercent = 92,
                casePercent = 80
            ),
            expand = expand
        )
    }

    fun triggerRingerPill(ringerState: RingerState) {
        pushActivity(IslandActivity.RingerMode(ringerState), expand = false)
        scheduleTransientDismiss<IslandActivity.RingerMode>(2400L)
    }

    private inline fun <reified T : IslandActivity> scheduleTransientDismiss(durationMs: Long?) {
        transientAutoDismissJob?.cancel()
        if (durationMs == null) return
        transientAutoDismissJob = scope.launch {
            delay(durationMs)
            if (_state.value.primaryActivity is T && !_state.value.isExpanded) {
                dismissActivityOfType<T>()
            }
        }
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
            val live = lastLiveMediaSnapshot
            if (live != null && _state.value.isLiveBridgeEnabled) {
                live.toIslandMedia()
            } else {
                val track = IslandMediaCatalog.tracks[0]
                IslandActivity.Media(
                    trackTitle = track.title,
                    artist = track.artist,
                    albumArtRes = track.albumArtRes,
                    isPlaying = true,
                    progress = 0.77f,
                    durationSec = track.durationSec,
                    trackIndex = 0,
                    sourceAppLabel = "Demo Player"
                )
            }
        }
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
                state.secondaryActivity is T -> state.copy(secondaryActivity = null)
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

    // --- Strictly Bounded 1-Second Ticker (Zero Idle Loops) ---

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
            else if (activity.isLiveSource) {
                val live = lastLiveMediaSnapshot
                if (live != null && live.durationMs > 0L) {
                    val frac = (live.currentPositionMs().toFloat() / live.durationMs.toFloat()).coerceIn(0f, 1f)
                    activity.copy(progress = frac)
                } else activity
            } else {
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
                        isLiveSource = false,
                        sourceAppLabel = "Demo Player"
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
                activity.copy(remainingSec = nextRem, isRunning = nextRem > 0)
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
