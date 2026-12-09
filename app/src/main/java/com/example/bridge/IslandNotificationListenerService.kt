package com.example.bridge

import android.app.Notification
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import android.os.Build
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.example.data.IslandStateRepository

/**
 * Optional NotificationListenerService bridging live Android notifications and
 * active media notifications into Obsidian Island when enabled by the user.
 */
class IslandNotificationListenerService : NotificationListenerService() {

    override fun onListenerConnected() {
        super.onListenerConnected()
        IslandStateRepository.ensureInitialized(applicationContext)
        IslandStateRepository.updateSystemFlags(notificationAccessGranted = true)
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        IslandStateRepository.updateSystemFlags(notificationAccessGranted = false)
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        val notification = sbn?.notification ?: return
        if (sbn.packageName == packageName) return
        if (!IslandStateRepository.state.value.isLiveBridgeEnabled) return

        val extras = notification.extras ?: return
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim().orEmpty()
        if (title.isBlank() && text.isBlank()) return

        val isMediaTransport = notification.category == Notification.CATEGORY_TRANSPORT ||
            extras.containsKey(Notification.EXTRA_MEDIA_SESSION)

        if (isMediaTransport) {
            val artBitmap = extractLargeIconBitmap(notification)
            IslandStateRepository.onLiveMediaSessionUpdated(
                title = title.ifBlank { "Now Playing" },
                artist = text.ifBlank { resolveAppLabel(sbn.packageName) },
                artBitmap = artBitmap,
                isPlaying = true
            )
            return
        }

        // Ignore silent ongoing system chrome unless it carries determinate progress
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
}
