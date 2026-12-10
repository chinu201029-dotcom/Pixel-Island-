package com.example.ui.island

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.FlashlightOff
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.IslandStateRepository
import com.example.model.CallPhase
import com.example.model.IslandActivity
import com.example.model.RingerState
import com.example.ui.theme.LocalIslandColors
import kotlin.math.roundToInt

/**
 * Resting idle pill centered cleanly over the front camera cutout.
 */
@Composable
fun IdleCutoutPillContent() {
    val colors = LocalIslandColors.current
    Row(
        modifier = Modifier.padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.End
    ) {
        // Subtle front-camera optical lens ring glint
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(colors.pillRim.copy(alpha = 0.65f)),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(4.dp)
                    .clip(CircleShape)
                    .background(colors.accentIndigo.copy(alpha = 0.35f))
            )
        }
    }
}

/**
 * Compact presentation: Leading and Trailing live slots flanking the center camera cutout.
 */
@Composable
fun CompactActivityContent(
    activity: IslandActivity,
    cutoutGap: Dp = 54.dp
) {
    val colors = LocalIslandColors.current

    when (activity) {
        is IslandActivity.Media -> {
            CompactCutoutSplitRow(
                cutoutGap = cutoutGap,
                leading = {
                    CompactAlbumThumb(activity = activity, size = 22.dp)
                },
                trailing = {
                    DynamicWaveformBars(
                        isAnimating = activity.isPlaying,
                        barColors = listOf(
                            colors.accentIndigo,
                            colors.accentTeal,
                            colors.pureWhite,
                            colors.accentIndigo,
                            colors.accentTeal
                        ),
                        barHeight = 13.dp,
                        barWidth = 2.dp
                    )
                }
            )
        }

        is IslandActivity.Call -> {
            val isRinging = activity.phase == CallPhase.RINGING
            CompactCutoutSplitRow(
                cutoutGap = cutoutGap,
                leading = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Call,
                            contentDescription = null,
                            tint = colors.accentGreen,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = if (isRinging) "Call" else IslandStateRepository.formatMinutesSeconds(activity.elapsedSec),
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.accentGreen,
                            maxLines = 1
                        )
                    }
                },
                trailing = {
                    if (isRinging) {
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(colors.accentRed)
                            )
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(colors.accentGreen)
                            )
                        }
                    } else {
                        DynamicWaveformBars(
                            isAnimating = !activity.isMuted,
                            barColors = listOf(
                                colors.accentGreen,
                                colors.accentAmber,
                                colors.accentOrange,
                                colors.accentAmber,
                                colors.accentGreen
                            ),
                            barHeight = 14.dp,
                            barWidth = 2.dp
                        )
                    }
                }
            )
        }

        is IslandActivity.Notification -> {
            CompactCutoutSplitRow(
                cutoutGap = cutoutGap,
                leading = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Notifications,
                            contentDescription = null,
                            tint = colors.accentBlue,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = activity.title,
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.pureWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.width(56.dp)
                        )
                    }
                },
                trailing = {
                    Text(
                        text = activity.progressLabel ?: activity.timestamp,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.accentTeal,
                        maxLines = 1
                    )
                }
            )
        }

        is IslandActivity.Torch -> {
            val pct = (activity.brightnessFraction * 100f).roundToInt()
            CompactCutoutSplitRow(
                cutoutGap = cutoutGap,
                leading = {
                    Icon(
                        imageVector = if (activity.isOn) Icons.Filled.FlashlightOn else Icons.Filled.FlashlightOff,
                        contentDescription = stringResource(R.string.cd_torch_icon),
                        tint = if (activity.isOn) colors.accentAmber else colors.mutedGray,
                        modifier = Modifier.size(17.dp)
                    )
                },
                trailing = {
                    Text(
                        text = if (activity.isOn) "$pct%" else "OFF",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (activity.isOn) colors.accentAmber else colors.mutedGray,
                        maxLines = 1
                    )
                }
            )
        }

        is IslandActivity.Timer -> {
            CompactCutoutSplitRow(
                cutoutGap = cutoutGap,
                leading = {
                    DynamicWaveformBars(
                        isAnimating = activity.isRunning,
                        barColors = listOf(
                            colors.accentRed,
                            colors.accentOrange,
                            colors.accentRed,
                            colors.accentRed,
                            colors.accentOrange
                        ),
                        barHeight = 13.dp,
                        barWidth = 2.dp
                    )
                },
                trailing = {
                    Text(
                        text = IslandStateRepository.formatTimerClock(activity.remainingSec),
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.accentRed,
                        maxLines = 1
                    )
                }
            )
        }

        is IslandActivity.Charging -> {
            CompactCutoutSplitRow(
                cutoutGap = cutoutGap,
                leading = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Bolt,
                            contentDescription = null,
                            tint = colors.accentGreen,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "${activity.batteryPercent}%",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.accentGreen,
                            maxLines = 1
                        )
                    }
                },
                trailing = {
                    CircularChargeRing(
                        progress = activity.batteryPercent / 100f,
                        color = colors.accentGreen,
                        size = 19.dp,
                        strokeWidth = 2.4.dp
                    )
                }
            )
        }

        is IslandActivity.Earbuds -> {
            CompactCutoutSplitRow(
                cutoutGap = cutoutGap,
                leading = {
                    Icon(
                        imageVector = Icons.Filled.Headphones,
                        contentDescription = stringResource(R.string.cd_earbuds_icon),
                        tint = colors.pureWhite,
                        modifier = Modifier.size(17.dp)
                    )
                },
                trailing = {
                    CircularChargeRing(
                        progress = ((activity.leftPercent + activity.rightPercent) / 2f) / 100f,
                        color = colors.accentGreen,
                        size = 19.dp,
                        strokeWidth = 2.4.dp
                    )
                }
            )
        }

        is IslandActivity.RingerMode -> {
            val (icon, accent) = when (activity.ringerState) {
                RingerState.SILENT -> Icons.Filled.NotificationsOff to colors.accentRed
                RingerState.VIBRATE -> Icons.Filled.Vibration to colors.accentAmber
                RingerState.RING -> Icons.Filled.NotificationsActive to colors.pureWhite
            }
            CompactCutoutSplitRow(
                cutoutGap = cutoutGap,
                leading = {
                    Icon(
                        imageVector = icon,
                        contentDescription = activity.ringerState.label,
                        tint = accent,
                        modifier = Modifier.size(17.dp)
                    )
                },
                trailing = {
                    Text(
                        text = activity.ringerState.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = accent,
                        maxLines = 1
                    )
                }
            )
        }
    }
}

/**
 * Minimal Presentation: Detached floating circular bubble rendered beside the primary pill
 * whenever two Dynamic Island tasks run simultaneously.
 */
@Composable
fun MinimalBubbleContent(
    activity: IslandActivity
) {
    val colors = LocalIslandColors.current

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        when (activity) {
            is IslandActivity.Media -> {
                CompactAlbumThumb(activity = activity, size = 22.dp, isCircular = true)
            }
            is IslandActivity.Torch -> {
                Icon(
                    imageVector = if (activity.isOn) Icons.Filled.FlashlightOn else Icons.Filled.FlashlightOff,
                    contentDescription = stringResource(R.string.cd_torch_icon),
                    tint = if (activity.isOn) colors.accentAmber else colors.mutedGray,
                    modifier = Modifier.size(18.dp)
                )
            }
            is IslandActivity.Timer -> {
                CircularChargeRing(
                    progress = if (activity.totalSec > 0) activity.remainingSec.toFloat() / activity.totalSec else 0f,
                    color = colors.accentRed,
                    size = 22.dp,
                    strokeWidth = 2.2.dp
                ) {
                    Icon(
                        imageVector = Icons.Filled.Timer,
                        contentDescription = null,
                        tint = colors.accentRed,
                        modifier = Modifier.size(11.dp)
                    )
                }
            }
            is IslandActivity.Call -> {
                Icon(
                    imageVector = Icons.Filled.Call,
                    contentDescription = null,
                    tint = colors.accentGreen,
                    modifier = Modifier.size(16.dp)
                )
            }
            is IslandActivity.Charging -> {
                CircularChargeRing(
                    progress = activity.batteryPercent / 100f,
                    color = colors.accentGreen,
                    size = 22.dp,
                    strokeWidth = 2.2.dp
                ) {
                    Icon(
                        imageVector = Icons.Filled.Bolt,
                        contentDescription = null,
                        tint = colors.accentGreen,
                        modifier = Modifier.size(12.dp)
                    )
                }
            }
            is IslandActivity.Earbuds -> {
                Icon(
                    imageVector = Icons.Filled.Headphones,
                    contentDescription = stringResource(R.string.cd_earbuds_icon),
                    tint = colors.pureWhite,
                    modifier = Modifier.size(17.dp)
                )
            }
            is IslandActivity.Notification -> {
                Icon(
                    imageVector = Icons.Filled.Notifications,
                    contentDescription = null,
                    tint = colors.accentBlue,
                    modifier = Modifier.size(16.dp)
                )
            }
            is IslandActivity.RingerMode -> {
                val (icon, accent) = when (activity.ringerState) {
                    RingerState.SILENT -> Icons.Filled.NotificationsOff to colors.accentRed
                    RingerState.VIBRATE -> Icons.Filled.Vibration to colors.accentAmber
                    RingerState.RING -> Icons.Filled.NotificationsActive to colors.pureWhite
                }
                Icon(
                    imageVector = icon,
                    contentDescription = activity.ringerState.label,
                    tint = accent,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun CompactCutoutSplitRow(
    cutoutGap: Dp,
    leading: @Composable () -> Unit,
    trailing: @Composable () -> Unit
) {
    Row(
        modifier = Modifier.padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        leading()
        Spacer(modifier = Modifier.width(cutoutGap))
        trailing()
    }
}

@Composable
fun CompactAlbumThumb(
    activity: IslandActivity.Media,
    size: Dp,
    isCircular: Boolean = false
) {
    val colors = LocalIslandColors.current
    val shape = if (isCircular) CircleShape else RoundedCornerShape(6.dp)
    val artDesc = stringResource(R.string.cd_album_art)

    Box(
        modifier = Modifier
            .size(size)
            .clip(shape)
            .background(colors.pillControlBg),
        contentAlignment = Alignment.Center
    ) {
        when {
            activity.albumArtBitmap != null -> {
                Image(
                    bitmap = activity.albumArtBitmap.asImageBitmap(),
                    contentDescription = artDesc,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            activity.albumArtRes != null -> {
                Image(
                    painter = painterResource(id = activity.albumArtRes),
                    contentDescription = artDesc,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            else -> {
                Icon(
                    imageVector = Icons.Filled.MusicNote,
                    contentDescription = artDesc,
                    tint = colors.accentIndigo,
                    modifier = Modifier.size(size * 0.55f)
                )
            }
        }
    }
}
