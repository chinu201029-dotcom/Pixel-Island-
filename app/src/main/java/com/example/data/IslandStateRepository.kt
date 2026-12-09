package com.example.data

import android.app.PendingIntent
import android.content.Context
import android.graphics.Bitmap
import com.example.model.CallPhase
import com.example.model.DockCorner
import com.example.model.IslandMode
import com.example.model.IslandUiState
import com.example.model.MonochromeCatalog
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
 * Shared singleton state coordinator consumed simultaneously by MainActivity Studio,
 * OverlayForegroundService (WindowManager), IslandNotificationListenerService,
 * and LockScreenCompanionActivity.
 *
 * Strictly zero background animation or ticker loops execute while in Idle or paused states.
 */
object IslandStateRepository {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var prefsStore: OverlayPreferencesStore? = null
    private var isInitialized = false
    private var activeTickerJob: Job? = null
    private var bannerClearJob: Job? = null

    private val _state = MutableStateFlow(
        IslandUiState(
            mode = IslandMode.Idle(statusLabel = "STANDBY", clockText = currentTimeString())
        )
    )
    val state: StateFlow<IslandUiState> = _state.asStateFlow()

    fun ensureInitialized(context: Context) {
        if (isInitialized) return
        isInitialized = true
        val store = OverlayPreferencesStore(context.applicationContext)
        prefsStore = store
        scope.launch {
            val saved = store.preferencesFlow.first()
            _state.update {
                it.copy(
                    dockCorner = saved.dockCorner,
                    edgeInsetDp = saved.edgeInsetDp,
                    isLockCompanionEnabled = saved.isLockCompanionEnabled,
                    isLiveBridgeEnabled = saved.isLiveBridgeEnabled
                )
            }
        }
    }

    fun refreshIdleClockSnapshot() {
        val current = _state.value.mode
        if (current is IslandMode.Idle) {
            _state.update { it.copy(mode = current.copy(clockText = currentTimeString())) }
        }
    }

    fun toggleExpanded() {
        _state.update { it.copy(isExpanded = !it.isExpanded) }
    }

    fun setExpanded(expanded: Boolean) {
        _state.update { it.copy(isExpanded = expanded) }
    }

    fun setDockCorner(corner: DockCorner) {
        _state.update { it.copy(dockCorner = corner) }
        scope.launch { prefsStore?.saveDockCorner(corner) }
    }

    fun setEdgeInsetDp(insetDp: Float) {
        val clamped = insetDp.coerceIn(0f, 20f)
        _state.update { it.copy(edgeInsetDp = clamped) }
        scope.launch { prefsStore?.saveEdgeInset(clamped) }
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

    // --- Mode Transitions ---

    fun activateIdle(collapse: Boolean = true) {
        cancelActiveTicker()
        _state.update {
            it.copy(
                mode = IslandMode.Idle(
                    statusLabel = "STANDBY",
                    clockText = currentTimeString()
                ),
                isExpanded = if (collapse) false else it.isExpanded
            )
        }
    }

    fun activateShowcaseMedia(expand: Boolean = true, autoPlay: Boolean = true) {
        val track = MonochromeCatalog.tracks[0]
        _state.update {
            it.copy(
                mode = IslandMode.Media(
                    trackTitle = track.title,
                    artist = track.artist,
                    albumArtRes = track.albumArtRes,
                    isPlaying = autoPlay,
                    progress = 0.34f,
                    durationSec = track.durationSec,
                    trackIndex = 0,
                    isLiveSource = false
                ),
                isExpanded = expand
            )
        }
        if (autoPlay) startMediaTicker() else cancelActiveTicker()
    }

    fun toggleMediaPlayback() {
        val media = _state.value.mode as? IslandMode.Media ?: return
        val nextPlaying = !media.isPlaying
        _state.update { it.copy(mode = media.copy(isPlaying = nextPlaying)) }
        if (nextPlaying) startMediaTicker() else cancelActiveTicker()
    }

    fun seekMedia(newProgress: Float) {
        val media = _state.value.mode as? IslandMode.Media ?: return
        _state.update {
            it.copy(mode = media.copy(progress = newProgress.coerceIn(0f, 1f)))
        }
    }

    fun skipMedia(delta: Int) {
        val media = _state.value.mode as? IslandMode.Media ?: return
        val tracks = MonochromeCatalog.tracks
        val nextIndex = ((media.trackIndex + delta) % tracks.size + tracks.size) % tracks.size
        val nextTrack = tracks[nextIndex]
        _state.update {
            it.copy(
                mode = media.copy(
                    trackTitle = nextTrack.title,
                    artist = nextTrack.artist,
                    albumArtRes = nextTrack.albumArtRes,
                    albumArtBitmap = null,
                    progress = 0f,
                    durationSec = nextTrack.durationSec,
                    trackIndex = nextIndex,
                    isLiveSource = false
                )
            )
        }
        if (media.isPlaying) startMediaTicker()
    }

    fun triggerStandardAlert(expand: Boolean = true) {
        cancelActiveTicker()
        _state.update {
            it.copy(
                mode = IslandMode.Notification(
                    id = "demo_alert_${System.currentTimeMillis()}",
                    sourceApp = "STUDIO DISPATCH",
                    title = "Design System Synced",
                    message = "Monochrome glass tokens and corner geometry verified at 120Hz.",
                    timestamp = currentTimeString(),
                    progress = null,
                    progressLabel = null,
                    contentIntent = null
                ),
                isExpanded = expand
            )
        }
    }

    fun triggerProgressAlert(expand: Boolean = true) {
        cancelActiveTicker()
        _state.update {
            it.copy(
                mode = IslandMode.Notification(
                    id = "demo_progress_${System.currentTimeMillis()}",
                    sourceApp = "ARCHIVE TRANSFER",
                    title = "Uploading Studio Build",
                    message = "Encrypting monochrome assets to secure vault",
                    timestamp = currentTimeString(),
                    progress = 0.22f,
                    progressLabel = "22%"
                ),
                isExpanded = expand
            )
        }
        startProgressAlertTicker()
    }

    fun openActiveNotification(onFallbackFeedback: ((String) -> Unit)? = null) {
        val notif = _state.value.mode as? IslandMode.Notification ?: return
        val intent = notif.contentIntent
        if (intent != null) {
            runCatching { intent.send() }
        } else {
            showTransientBanner("Opened \"${notif.title}\"")
            onFallbackFeedback?.invoke("Opened \"${notif.title}\"")
        }
        activateIdle(collapse = true)
    }

    fun dismissActiveNotification() {
        activateIdle(collapse = true)
    }

    fun triggerIncomingCall(expand: Boolean = true) {
        cancelActiveTicker()
        _state.update {
            it.copy(
                mode = IslandMode.IncomingCall(
                    callerName = "Elena Vance",
                    callerSubtitle = "ENCRYPTED VOICE · MOBILE",
                    phase = CallPhase.RINGING,
                    elapsedSec = 0,
                    isMuted = false
                ),
                isExpanded = expand
            )
        }
    }

    fun answerCall() {
        val call = _state.value.mode as? IslandMode.IncomingCall ?: return
        _state.update {
            it.copy(
                mode = call.copy(
                    phase = CallPhase.CONNECTED,
                    elapsedSec = 0
                )
            )
        }
        startCallTimerTicker()
    }

    fun toggleCallMute() {
        val call = _state.value.mode as? IslandMode.IncomingCall ?: return
        if (call.phase != CallPhase.CONNECTED) return
        _state.update { it.copy(mode = call.copy(isMuted = !call.isMuted)) }
    }

    fun declineOrEndCall() {
        val call = _state.value.mode as? IslandMode.IncomingCall
        val banner = if (call?.phase == CallPhase.CONNECTED) {
            "Call ended · ${formatDuration(call.elapsedSec)}"
        } else {
            "Call declined"
        }
        activateIdle(collapse = true)
        showTransientBanner(banner)
    }

    // --- Live NotificationListener Bridge Hooks ---

    fun onLiveNotificationReceived(
        id: String,
        sourceApp: String,
        title: String,
        message: String,
        progress: Float?,
        contentIntent: PendingIntent?
    ) {
        if (!_state.value.isLiveBridgeEnabled) return
        cancelActiveTicker()
        val pctLabel = progress?.let { "${(it.coerceIn(0f, 1f) * 100).toInt()}%" }
        _state.update {
            it.copy(
                mode = IslandMode.Notification(
                    id = id,
                    sourceApp = sourceApp.uppercase(Locale.ROOT),
                    title = title,
                    message = message,
                    timestamp = currentTimeString(),
                    progress = progress,
                    progressLabel = pctLabel,
                    contentIntent = contentIntent,
                    isLiveSource = true
                ),
                isExpanded = true
            )
        }
    }

    fun onLiveMediaSessionUpdated(
        title: String,
        artist: String,
        artBitmap: Bitmap?,
        isPlaying: Boolean
    ) {
        if (!_state.value.isLiveBridgeEnabled) return
        _state.update {
            it.copy(
                mode = IslandMode.Media(
                    trackTitle = title,
                    artist = artist,
                    albumArtRes = null,
                    albumArtBitmap = artBitmap,
                    isPlaying = isPlaying,
                    progress = 0.45f,
                    durationSec = 210,
                    trackIndex = 0,
                    isLiveSource = true
                )
            )
        }
        if (isPlaying) startMediaTicker() else cancelActiveTicker()
    }

    fun showTransientBanner(message: String) {
        bannerClearJob?.cancel()
        _state.update { it.copy(statusBanner = message) }
        bannerClearJob = scope.launch {
            delay(2600L)
            _state.update { it.copy(statusBanner = null) }
        }
    }

    // --- Strictly Bounded Active Tickers (Zero Loops When Idle) ---

    private fun cancelActiveTicker() {
        activeTickerJob?.cancel()
        activeTickerJob = null
    }

    private fun startMediaTicker() {
        cancelActiveTicker()
        activeTickerJob = scope.launch {
            while (true) {
                delay(1000L)
                val current = _state.value.mode as? IslandMode.Media ?: break
                if (!current.isPlaying) break
                val step = 1f / current.durationSec.coerceAtLeast(1)
                val nextProgress = current.progress + step
                if (nextProgress >= 1f) {
                    skipMedia(1)
                } else {
                    _state.update { it.copy(mode = current.copy(progress = nextProgress)) }
                }
            }
        }
    }

    private fun startProgressAlertTicker() {
        cancelActiveTicker()
        activeTickerJob = scope.launch {
            while (true) {
                delay(350L)
                val current = _state.value.mode as? IslandMode.Notification ?: break
                val p = current.progress ?: break
                val next = (p + 0.04f).coerceAtMost(1f)
                val done = next >= 1f
                _state.update {
                    it.copy(
                        mode = current.copy(
                            progress = next,
                            progressLabel = if (done) "DONE" else "${(next * 100).toInt()}%",
                            message = if (done) "Archive transfer verified and sealed." else current.message
                        )
                    )
                }
                if (done) break
            }
        }
    }

    private fun startCallTimerTicker() {
        cancelActiveTicker()
        activeTickerJob = scope.launch {
            while (true) {
                delay(1000L)
                val current = _state.value.mode as? IslandMode.IncomingCall ?: break
                if (current.phase != CallPhase.CONNECTED) break
                _state.update {
                    it.copy(mode = current.copy(elapsedSec = current.elapsedSec + 1))
                }
            }
        }
    }

    private fun currentTimeString(): String =
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())

    fun formatDuration(totalSeconds: Int): String {
        val clamped = totalSeconds.coerceAtLeast(0)
        val mins = clamped / 60
        val secs = clamped % 60
        return String.format(Locale.US, "%d:%02d", mins, secs)
    }
}
