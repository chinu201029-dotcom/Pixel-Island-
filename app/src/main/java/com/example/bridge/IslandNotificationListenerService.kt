package com.example.bridge

import android.app.Notification
import android.app.PendingIntent
import android.content.ComponentName
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import android.os.Build
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.example.data.IslandStateRepository
import java.lang.ref.WeakReference

/**
 * Full multifunctional Notification & MediaSession listener bridge.
 * 1. Attaches LiveMediaBridge to MediaSessionManager for Spotify, YouTube Music, and all media players.
 * 2. Intercepts real incoming/ongoing calls (Phone, WhatsApp, etc.) with real Answer/Decline intents.
 * 3. Mirrors real notifications & determinate progress alerts, and supports cancelling real notifications.
 */
class IslandNotificationListenerService : NotificationListenerService() {

    override fun onListenerConnected() {
        super.onListenerConnected()
        instanceRef = WeakReference(this)
        IslandStateRepository.ensureInitialized(applicationContext)
        IslandStateRepository.updateSystemFlags(notificationAccessGranted = true)

        val component = ComponentName(this, IslandNotificationListenerService::class.java)
        LiveMediaBridge.attach(applicationContext, component) { snapshot ->
            IslandStateRepository.onLiveMediaSnapshot(snapshot)
        }
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        LiveMediaBridge.detach()
        instanceRef = null
        IslandStateRepository.updateSystemFlags(notificationAccessGranted = false)
    }

    override fun onDestroy() {
        super.onDestroy()
        LiveMediaBridge.detach()
        instanceRef = null
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        val notification = sbn?.notification ?: return
        if (sbn.packageName == packageName) return
        if (!IslandStateRepository.state.value.isLiveBridgeEnabled) return

        val extras = notification.extras ?: return

        // Let LiveMediaBridge handle real MediaSession transport players cleanly
        if (notification.category == Notification.CATEGORY_TRANSPORT ||
            extras.containsKey(Notification.EXTRA_MEDIA_SESSION)
        ) {
            LiveMediaBridge.refreshActiveSessions()
            return
        }

        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim().orEmpty()
        if (title.isBlank() && text.isBlank()) return

        // Real incoming or ongoing call detection (Dialer, WhatsApp, Telegram, Meet, etc.)
        if (notification.category == Notification.CATEGORY_CALL) {
            val actions = notification.actions.orEmpty()
            var answerIntent: PendingIntent? = null
            var declineIntent: PendingIntent? = null

            actions.forEach { action ->
                val actionLabel = action.title?.toString()?.lowercase().orEmpty()
                when {
                    actionLabel.contains("answer") || actionLabel.contains("accept") || actionLabel.contains("pick") -> {
                        answerIntent = action.actionIntent
                    }
                    actionLabel.contains("decline") || actionLabel.contains("reject") ||
                        actionLabel.contains("hang") || actionLabel.contains("end") || actionLabel.contains("dismiss") -> {
                        declineIntent = action.actionIntent
                    }
                }
            }

            val isRinging = answerIntent != null || text.lowercase().contains("incoming")
            IslandStateRepository.onLiveCallNotification(
                notificationKey = sbn.key,
                callerName = title.ifBlank { resolveAppLabel(sbn.packageName) },
                callerSubtitle = text.ifBlank { resolveAppLabel(sbn.packageName) },
                isRinging = isRinging,
                answerIntent = answerIntent,
                declineIntent = declineIntent,
                contentIntent = notification.contentIntent
            )
            return
        }

        // Standard or progress notification
        val progressMax = extras.getInt(Notification.EXTRA_PROGRESS_MAX, 0)
        val progressVal = extras.getInt(Notification.EXTRA_PROGRESS, 0)
        val indeterminate = extras.getBoolean(Notification.EXTRA_PROGRESS_INDETERMINATE, false)
        val progressFraction: Float? = if (progressMax > 0 && !indeterminate) {
            (progressVal.toFloat() / progressMax.toFloat()).coerceIn(0f, 1f)
        } else {
            null
        }

        if (sbn.isOngoing && progressFraction == null) return

        IslandStateRepository.onLiveNotificationReceived(
            id = sbn.key,
            sourceApp = resolveAppLabel(sbn.packageName),
            title = title.ifBlank { resolveAppLabel(sbn.packageName) },
            message = text.ifBlank { "New alert received" },
            progress = progressFraction,
            contentIntent = notification.contentIntent
        )
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        val key = sbn?.key ?: return
        IslandStateRepository.onLiveNotificationRemoved(key)
    }

    private fun extractLargeIconBitmap(notification: Notification): Bitmap? {
        return runCatching {
            val icon = notification.getLargeIcon()
            val drawable = icon?.loadDrawable(this)
            (drawable as? BitmapDrawable)?.bitmap
        }.getOrNull()
    }

    private fun resolveAppLabel(pkg: String): String {
        return runCatching {
            val appInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                packageManager.getApplicationInfo(pkg, PackageManager.ApplicationInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                packageManager.getApplicationInfo(pkg, 0)
            }
            packageManager.getApplicationLabel(appInfo).toString()
        }.getOrDefault(pkg.substringAfterLast('.'))
    }

    companion object {
        private var instanceRef: WeakReference<IslandNotificationListenerService>? = null

        fun dismissSystemNotification(key: String) {
            runCatching { instanceRef?.get()?.cancelNotification(key) }
        }
    }
}
