package com.example.bridge

import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock

data class LiveMediaSnapshot(
    val packageName: String,
    val appLabel: String,
    val title: String,
    val artist: String,
    val albumArt: Bitmap?,
    val isPlaying: Boolean,
    val durationMs: Long,
    val positionMs: Long,
    val positionUpdateElapsedMs: Long,
    val playbackSpeed: Float,
    val sessionActivity: PendingIntent?
) {
    fun currentPositionMs(nowElapsedMs: Long = SystemClock.elapsedRealtime()): Long {
        if (durationMs <= 0L) return positionMs.coerceAtLeast(0L)
        if (!isPlaying) return positionMs.coerceIn(0L, durationMs)
        val delta = (nowElapsedMs - positionUpdateElapsedMs).coerceAtLeast(0L)
        val computed = positionMs + (delta * playbackSpeed).toLong()
        return computed.coerceIn(0L, durationMs)
    }
}

/**
 * Connects directly to Android's MediaSessionManager (authorized via NotificationListenerService)
 * to read and control real media apps like Spotify, YouTube Music, Apple Music, and YouTube.
 */
object LiveMediaBridge {

    private val mainHandler = Handler(Looper.getMainLooper())
    private var appContext: Context? = null
    private var mediaSessionManager: MediaSessionManager? = null
    private var listenerComponent: ComponentName? = null
    private var activeController: MediaController? = null
    private var sessionsListener: MediaSessionManager.OnActiveSessionsChangedListener? = null
    private var onSnapshotUpdated: ((LiveMediaSnapshot?) -> Unit)? = null

    private val controllerCallback = object : MediaController.Callback() {
        override fun onMetadataChanged(metadata: MediaMetadata?) {
            emitCurrentControllerState()
        }

        override fun onPlaybackStateChanged(state: PlaybackState?) {
            emitCurrentControllerState()
        }

        override fun onSessionDestroyed() {
            refreshActiveSessions()
        }
    }

    fun attach(
        context: Context,
        componentName: ComponentName,
        onUpdate: (LiveMediaSnapshot?) -> Unit
    ) {
        detach()
        val ctx = context.applicationContext
        appContext = ctx
        listenerComponent = componentName
        onSnapshotUpdated = onUpdate

        val manager = ctx.getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager ?: return
        mediaSessionManager = manager

        val listener = MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
            selectBestController(controllers.orEmpty())
        }
        sessionsListener = listener

        runCatching {
            manager.addOnActiveSessionsChangedListener(listener, componentName, mainHandler)
            val currentSessions = manager.getActiveSessions(componentName)
            selectBestController(currentSessions)
        }
    }

    fun refreshActiveSessions() {
        val manager = mediaSessionManager ?: return
        val component = listenerComponent ?: return
        runCatching {
            val sessions = manager.getActiveSessions(component)
            selectBestController(sessions)
        }
    }

    fun detach() {
        activeController?.let { runCatching { it.unregisterCallback(controllerCallback) } }
        activeController = null
        sessionsListener?.let { listener ->
            runCatching { mediaSessionManager?.removeOnActiveSessionsChangedListener(listener) }
        }
        sessionsListener = null
        mediaSessionManager = null
        listenerComponent = null
        onSnapshotUpdated = null
    }

    fun hasActiveSession(): Boolean = activeController != null

    fun togglePlayPause(): Boolean {
        val controller = activeController ?: return false
        val state = controller.playbackState?.state
        runCatching {
            if (state == PlaybackState.STATE_PLAYING || state == PlaybackState.STATE_BUFFERING) {
                controller.transportControls.pause()
            } else {
                controller.transportControls.play()
            }
        }
        return true
    }

    fun skipToNext(): Boolean {
        val controller = activeController ?: return false
        runCatching { controller.transportControls.skipToNext() }
        return true
    }

    fun skipToPrevious(): Boolean {
        val controller = activeController ?: return false
        runCatching { controller.transportControls.skipToPrevious() }
        return true
    }

    fun seekToFraction(fraction: Float): Boolean {
        val controller = activeController ?: return false
        val duration = controller.metadata?.getLong(MediaMetadata.METADATA_KEY_DURATION) ?: 0L
        if (duration <= 0L) return false
        val targetMs = (duration * fraction.coerceIn(0f, 1f)).toLong()
        runCatching { controller.transportControls.seekTo(targetMs) }
        return true
    }

    fun openActiveMediaApp(): Boolean {
        val controller = activeController ?: return false
        val pendingIntent = controller.sessionActivity
        if (pendingIntent != null) {
            return runCatching {
                pendingIntent.send()
                true
            }.getOrDefault(false)
        }
        val ctx = appContext ?: return false
        val launchIntent = ctx.packageManager.getLaunchIntentForPackage(controller.packageName) ?: return false
        launchIntent.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
        return runCatching {
            ctx.startActivity(launchIntent)
            true
        }.getOrDefault(false)
    }

    private fun selectBestController(controllers: List<MediaController>) {
        if (controllers.isEmpty()) {
            activeController?.let { runCatching { it.unregisterCallback(controllerCallback) } }
            activeController = null
            onSnapshotUpdated?.invoke(null)
            return
        }

        // Prioritize actively playing/buffering sessions (Spotify, YouTube Music, etc.), then paused with metadata
        val best = controllers.firstOrNull { ctrl ->
            val st = ctrl.playbackState?.state
            st == PlaybackState.STATE_PLAYING || st == PlaybackState.STATE_BUFFERING
        } ?: controllers.firstOrNull { ctrl ->
            ctrl.metadata != null
        } ?: controllers.first()

        if (activeController?.sessionToken != best.sessionToken) {
            activeController?.let { runCatching { it.unregisterCallback(controllerCallback) } }
            activeController = best
            runCatching { best.registerCallback(controllerCallback, mainHandler) }
        }
        emitCurrentControllerState()
    }

    private fun emitCurrentControllerState() {
        val controller = activeController
        if (controller == null) {
            onSnapshotUpdated?.invoke(null)
            return
        }

        val metadata = controller.metadata ?: return
        val playbackState = controller.playbackState

        val title = metadata.getString(MediaMetadata.METADATA_KEY_TITLE)
            ?.takeIf { it.isNotBlank() }
            ?: metadata.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)
                ?.takeIf { it.isNotBlank() }
            ?: return

        val artist = metadata.getString(MediaMetadata.METADATA_KEY_ARTIST)
            ?.takeIf { it.isNotBlank() }
            ?: metadata.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
                ?.takeIf { it.isNotBlank() }
            ?: metadata.getString(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE)
                ?.takeIf { it.isNotBlank() }
            ?: resolveAppLabel(controller.packageName)

        val rawArt = metadata.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
            ?: metadata.getBitmap(MediaMetadata.METADATA_KEY_ART)
            ?: metadata.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)

        // Downscale large album bitmaps once off-UI so Compose draws them cheaply at 120fps
        val scaledArt = rawArt?.let { downscaleForIsland(it, 160) }

        val durationMs = metadata.getLong(MediaMetadata.METADATA_KEY_DURATION).coerceAtLeast(0L)
        val isPlaying = playbackState?.state == PlaybackState.STATE_PLAYING ||
            playbackState?.state == PlaybackState.STATE_BUFFERING
        val positionMs = (playbackState?.position ?: 0L).coerceAtLeast(0L)
        val updateTime = playbackState?.lastPositionUpdateTime?.takeIf { it > 0L }
            ?: SystemClock.elapsedRealtime()
        val speed = playbackState?.playbackSpeed?.takeIf { it > 0f } ?: 1f

        onSnapshotUpdated?.invoke(
            LiveMediaSnapshot(
                packageName = controller.packageName,
                appLabel = resolveAppLabel(controller.packageName),
                title = title,
                artist = artist,
                albumArt = scaledArt,
                isPlaying = isPlaying,
                durationMs = durationMs,
                positionMs = positionMs,
                positionUpdateElapsedMs = updateTime,
                playbackSpeed = speed,
                sessionActivity = controller.sessionActivity
            )
        )
    }

    private fun downscaleForIsland(bitmap: Bitmap, maxEdgePx: Int): Bitmap {
        val width = bitmap.width
        val height = bitmap.height
        if (width <= maxEdgePx && height <= maxEdgePx) return bitmap
        val ratio = maxEdgePx.toFloat() / maxOf(width, height).toFloat()
        val targetW = (width * ratio).toInt().coerceAtLeast(1)
        val targetH = (height * ratio).toInt().coerceAtLeast(1)
        return runCatching { Bitmap.createScaledBitmap(bitmap, targetW, targetH, true) }
            .getOrDefault(bitmap)
    }

    private fun resolveAppLabel(pkg: String): String {
        val ctx = appContext ?: return pkg.substringAfterLast('.')
        return runCatching {
            val appInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ctx.packageManager.getApplicationInfo(pkg, PackageManager.ApplicationInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                ctx.packageManager.getApplicationInfo(pkg, 0)
            }
            ctx.packageManager.getApplicationLabel(appInfo).toString()
        }.getOrDefault(pkg.substringAfterLast('.'))
    }
}
