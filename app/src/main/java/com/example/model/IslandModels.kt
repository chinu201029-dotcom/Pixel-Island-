package com.example.model

import android.app.PendingIntent
import android.graphics.Bitmap
import android.view.Gravity
import androidx.annotation.DrawableRes
import androidx.compose.ui.Alignment
import com.example.R

enum class DockCorner(
    val displayName: String,
    val shortCode: String,
    val windowGravity: Int,
    val composeAlignment: Alignment,
    val touchesTop: Boolean,
    val touchesBottom: Boolean,
    val touchesStart: Boolean,
    val touchesEnd: Boolean
) {
    TOP_RIGHT(
        displayName = "Top Right",
        shortCode = "TR",
        windowGravity = Gravity.TOP or Gravity.END,
        composeAlignment = Alignment.TopEnd,
        touchesTop = true,
        touchesBottom = false,
        touchesStart = false,
        touchesEnd = true
    ),
    TOP_LEFT(
        displayName = "Top Left",
        shortCode = "TL",
        windowGravity = Gravity.TOP or Gravity.START,
        composeAlignment = Alignment.TopStart,
        touchesTop = true,
        touchesBottom = false,
        touchesStart = true,
        touchesEnd = false
    ),
    TOP_CENTER(
        displayName = "Top Center",
        shortCode = "TC",
        windowGravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL,
        composeAlignment = Alignment.TopCenter,
        touchesTop = true,
        touchesBottom = false,
        touchesStart = false,
        touchesEnd = false
    ),
    BOTTOM_RIGHT(
        displayName = "Bottom Right",
        shortCode = "BR",
        windowGravity = Gravity.BOTTOM or Gravity.END,
        composeAlignment = Alignment.BottomEnd,
        touchesTop = false,
        touchesBottom = true,
        touchesStart = false,
        touchesEnd = true
    ),
    BOTTOM_LEFT(
        displayName = "Bottom Left",
        shortCode = "BL",
        windowGravity = Gravity.BOTTOM or Gravity.START,
        composeAlignment = Alignment.BottomStart,
        touchesTop = false,
        touchesBottom = true,
        touchesStart = true,
        touchesEnd = false
    );

    companion object {
        fun fromKey(key: String?): DockCorner =
            entries.firstOrNull { it.name == key } ?: TOP_RIGHT
    }
}

enum class CallPhase {
    RINGING,
    CONNECTED
}

data class ShowcaseTrack(
    val title: String,
    val artist: String,
    val durationSec: Int,
    @DrawableRes val albumArtRes: Int
)

object MonochromeCatalog {
    val tracks: List<ShowcaseTrack> = listOf(
        ShowcaseTrack(
            title = "Nocturne in Graphite",
            artist = "K. Vestergaard",
            durationSec = 234,
            albumArtRes = R.drawable.img_album_nocturne_1796846529337
        ),
        ShowcaseTrack(
            title = "Obsidian Monolith",
            artist = "Sora Takahashi",
            durationSec = 198,
            albumArtRes = R.drawable.img_album_monolith_1796846528612
        ),
        ShowcaseTrack(
            title = "Aether Pulse 04",
            artist = "Lumen Architecture",
            durationSec = 267,
            albumArtRes = R.drawable.img_album_aether_1796846529434
        )
    )
}

sealed interface IslandMode {
    data class Idle(
        val statusLabel: String = "STANDBY",
        val clockText: String = "12:00"
    ) : IslandMode

    data class Media(
        val trackTitle: String,
        val artist: String,
        @DrawableRes val albumArtRes: Int?,
        val albumArtBitmap: Bitmap? = null,
        val isPlaying: Boolean,
        val progress: Float,
        val durationSec: Int,
        val trackIndex: Int = 0,
        val isLiveSource: Boolean = false
    ) : IslandMode

    data class Notification(
        val id: String,
        val sourceApp: String,
        val title: String,
        val message: String,
        val timestamp: String,
        val progress: Float? = null,
        val progressLabel: String? = null,
        val contentIntent: PendingIntent? = null,
        val isLiveSource: Boolean = false
    ) : IslandMode

    data class IncomingCall(
        val callerName: String,
        val callerSubtitle: String,
        val phase: CallPhase = CallPhase.RINGING,
        val elapsedSec: Int = 0,
        val isMuted: Boolean = false
    ) : IslandMode
}

data class IslandUiState(
    val mode: IslandMode = IslandMode.Idle(),
    val isExpanded: Boolean = false,
    val dockCorner: DockCorner = DockCorner.TOP_RIGHT,
    val edgeInsetDp: Float = 0f,
    val isOverlayServiceRunning: Boolean = false,
    val isOverlayPermissionGranted: Boolean = false,
    val isNotificationAccessGranted: Boolean = false,
    val isLiveBridgeEnabled: Boolean = true,
    val isLockCompanionEnabled: Boolean = true,
    val isDeviceLocked: Boolean = false,
    val isLockSimulatorActive: Boolean = false,
    val statusBanner: String? = null
)
