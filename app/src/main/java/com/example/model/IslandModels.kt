package com.example.model

import android.app.PendingIntent
import android.graphics.Bitmap
import androidx.annotation.DrawableRes
import com.example.R

enum class CallPhase {
    RINGING,
    CONNECTED
}

data class CutoutCalibration(
    val offsetYDp: Float = 8f,
    val offsetXDp: Float = 0f,
    val compactWidthDp: Float = 136f,
    val compactHeightDp: Float = 36f
)

data class ShowcaseTrack(
    val title: String,
    val artist: String,
    val durationSec: Int,
    @DrawableRes val albumArtRes: Int
)

object IslandMediaCatalog {
    val tracks: List<ShowcaseTrack> = listOf(
        ShowcaseTrack(
            title = "Entropy",
            artist = "Beach Bunny",
            durationSec = 221,
            albumArtRes = R.drawable.img_album_entropy_1796882102446
        ),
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

sealed interface IslandActivity {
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
    ) : IslandActivity

    data class Call(
        val callerName: String,
        val callerSubtitle: String,
        val phase: CallPhase = CallPhase.RINGING,
        val elapsedSec: Int = 0,
        val isMuted: Boolean = false,
        val isSpeakerOn: Boolean = false
    ) : IslandActivity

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
    ) : IslandActivity

    data class Torch(
        val isOn: Boolean = false,
        val brightnessFraction: Float = 0.75f,
        val hardwareStrengthLevel: Int = 1,
        val maxHardwareLevel: Int = 1,
        val supportsVariableStrength: Boolean = false,
        val isHardwareAvailable: Boolean = false
    ) : IslandActivity

    data class Timer(
        val label: String = "Timer",
        val totalSec: Int = 60,
        val remainingSec: Int = 51,
        val isRunning: Boolean = true
    ) : IslandActivity

    data class Charging(
        val batteryPercent: Int = 86,
        val isCharging: Boolean = true
    ) : IslandActivity

    data class Earbuds(
        val deviceName: String = "AirPods Pro",
        val leftPercent: Int = 92,
        val rightPercent: Int = 90,
        val casePercent: Int = 78,
        val isConnected: Boolean = true
    ) : IslandActivity
}

data class IslandUiState(
    val primaryActivity: IslandActivity? = null,
    val secondaryActivity: IslandActivity? = null,
    val isExpanded: Boolean = false,
    val calibration: CutoutCalibration = CutoutCalibration(),
    val torchSnapshot: IslandActivity.Torch = IslandActivity.Torch(),
    val liveBatteryPercent: Int = 86,
    val isDeviceCharging: Boolean = false,
    val connectedAudioDeviceName: String? = null,
    val isOverlayServiceRunning: Boolean = false,
    val isOverlayPermissionGranted: Boolean = false,
    val isNotificationAccessGranted: Boolean = false,
    val isLiveBridgeEnabled: Boolean = true,
    val isLockCompanionEnabled: Boolean = true,
    val isDeviceLocked: Boolean = false,
    val isLockSimulatorActive: Boolean = false,
    val statusBanner: String? = null
) {
    val isIdle: Boolean get() = primaryActivity == null && secondaryActivity == null
    val hasMinimalSplit: Boolean get() = primaryActivity != null && secondaryActivity != null && !isExpanded
}
