package com.example.ui.island

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.FlashlightOff
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Podcasts
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.IslandStateRepository
import com.example.model.CallPhase
import com.example.model.IslandActivity
import com.example.model.RingerState
import com.example.ui.theme.LocalIslandColors
import kotlin.math.roundToInt

/**
 * Expanded presentation cards for every authentic iPhone Dynamic Island activity.
 */
@Composable
fun ExpandedActivityContent(
    activity: IslandActivity,
    callbacks: IslandCallbacks
) {
    when (activity) {
        is IslandActivity.Media -> ExpandedMediaView(activity, callbacks)
        is IslandActivity.Call -> ExpandedCallView(activity, callbacks)
        is IslandActivity.Notification -> ExpandedNotificationView(activity, callbacks)
        is IslandActivity.Torch -> ExpandedTorchView(activity, callbacks)
        is IslandActivity.Timer -> ExpandedTimerView(activity, callbacks)
        is IslandActivity.Charging -> ExpandedChargingView(activity, callbacks)
        is IslandActivity.Earbuds -> ExpandedEarbudsView(activity, callbacks)
        is IslandActivity.RingerMode -> ExpandedRingerView(activity)
    }
}

// -------------------- MEDIA EXPANDED (Matches iPhone Reference Bottom Card) --------------------

@Composable
private fun ExpandedMediaView(
    media: IslandActivity.Media,
    callbacks: IslandCallbacks
) {
    val colors = LocalIslandColors.current
    val elapsedSec = (media.durationSec * media.progress).roundToInt()
    val remainingSec = (media.durationSec - elapsedSec).coerceAtLeast(0)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = callbacks.onMediaOpenApp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(colors.pillControlBg),
                contentAlignment = Alignment.Center
            ) {
                when {
                    media.albumArtBitmap != null -> Image(
                        bitmap = media.albumArtBitmap.asImageBitmap(),
                        contentDescription = stringResource(R.string.cd_album_art),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    media.albumArtRes != null -> Image(
                        painter = painterResource(id = media.albumArtRes),
                        contentDescription = stringResource(R.string.cd_album_art),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = media.trackTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.pureWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = media.artist,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.mutedGray,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = media.sourceAppLabel.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (media.isLiveSource) colors.accentGreen else colors.accentTeal,
                    maxLines = 1
                )
            }

            DynamicWaveformBars(
                isAnimating = media.isPlaying,
                barColors = listOf(
                    colors.accentIndigo,
                    colors.accentTeal,
                    colors.pureWhite,
                    colors.accentIndigo,
                    colors.accentTeal,
                    colors.accentIndigo
                ),
                barHeight = 18.dp,
                barWidth = 2.6.dp
            )
        }

        // Scrubbable progress row with elapsed and -remaining timestamps
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = IslandStateRepository.formatMinutesSeconds(elapsedSec),
                style = MaterialTheme.typography.labelSmall,
                color = colors.mutedGray
            )
            IslandScrubBar(
                progress = media.progress,
                activeColor = colors.pureWhite,
                height = 5.dp,
                onSeek = callbacks.onMediaSeek,
                modifier = Modifier
                    .weight(1f)
                    .testTag("media_progress_bar")
            )
            Text(
                text = "-${IslandStateRepository.formatMinutesSeconds(remainingSec)}",
                style = MaterialTheme.typography.labelSmall,
                color = colors.mutedGray
            )
        }

        // Crisp iOS playback transport row
        Box(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.align(Alignment.Center),
                horizontalArrangement = Arrangement.spacedBy(24.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = callbacks.onMediaPrevious,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("media_previous_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.FastRewind,
                        contentDescription = stringResource(R.string.action_previous_track),
                        tint = colors.pureWhite,
                        modifier = Modifier.size(30.dp)
                    )
                }

                IconButton(
                    onClick = callbacks.onMediaPlayPause,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("media_play_pause_button")
                ) {
                    Icon(
                        imageVector = if (media.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = stringResource(
                            if (media.isPlaying) R.string.action_pause else R.string.action_play
                        ),
                        tint = colors.pureWhite,
                        modifier = Modifier.size(36.dp)
                    )
                }

                IconButton(
                    onClick = callbacks.onMediaNext,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("media_next_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.FastForward,
                        contentDescription = stringResource(R.string.action_next_track),
                        tint = colors.pureWhite,
                        modifier = Modifier.size(30.dp)
                    )
                }
            }

            IconButton(
                onClick = callbacks.onCollapse,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .size(40.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Podcasts,
                    contentDescription = stringResource(R.string.action_collapse),
                    tint = colors.neutralSilver,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

// -------------------- CALL EXPANDED (Incoming Banner + Connected Controls) --------------------

@Composable
private fun ExpandedCallView(
    call: IslandActivity.Call,
    callbacks: IslandCallbacks
) {
    val colors = LocalIslandColors.current

    if (call.phase == CallPhase.RINGING) {
        // Authentic iPhone Incoming Call Pill: Avatar + mobile/Name + Red Decline + Green Answer
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            colors = listOf(colors.accentIndigo, colors.accentBlue)
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Person,
                    contentDescription = null,
                    tint = colors.pureWhite,
                    modifier = Modifier.size(26.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Text(
                    text = call.callerSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.mutedGray,
                    maxLines = 1
                )
                Text(
                    text = call.callerName,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.pureWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Red Decline Circle Button
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(colors.accentRed)
                    .clickable(onClick = callbacks.onCallDeclineOrEnd)
                    .testTag("call_decline_button"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.CallEnd,
                    contentDescription = stringResource(R.string.action_decline),
                    tint = colors.pureWhite,
                    modifier = Modifier.size(22.dp)
                )
            }

            // Green Answer Circle Button
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(colors.accentGreen)
                    .clickable(onClick = callbacks.onCallAnswer)
                    .testTag("call_answer_button"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Call,
                    contentDescription = stringResource(R.string.action_answer),
                    tint = colors.pureWhite,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    } else {
        // Active Connected Call Expanded
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(colors.accentGreen.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Call,
                        contentDescription = null,
                        tint = colors.accentGreen,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = call.callerName,
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.pureWhite,
                        maxLines = 1
                    )
                    Text(
                        text = IslandStateRepository.formatMinutesSeconds(call.elapsedSec),
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.accentGreen
                    )
                }

                DynamicWaveformBars(
                    isAnimating = !call.isMuted,
                    barColors = listOf(
                        colors.accentGreen,
                        colors.accentAmber,
                        colors.accentOrange,
                        colors.accentAmber,
                        colors.accentGreen
                    ),
                    barHeight = 18.dp,
                    barWidth = 2.6.dp
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                IslandActionChip(
                    label = stringResource(if (call.isMuted) R.string.action_unmute else R.string.action_mute),
                    icon = if (call.isMuted) Icons.Filled.MicOff else Icons.Filled.Mic,
                    backgroundColor = if (call.isMuted) colors.pureWhite else colors.pillControlBg,
                    contentColor = if (call.isMuted) colors.darkInk else colors.pureWhite,
                    onClick = callbacks.onCallToggleMute,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("call_mute_button")
                )
                IslandActionChip(
                    label = stringResource(R.string.action_speaker),
                    icon = Icons.AutoMirrored.Filled.VolumeUp,
                    backgroundColor = if (call.isSpeakerOn) colors.pureWhite else colors.pillControlBg,
                    contentColor = if (call.isSpeakerOn) colors.darkInk else colors.pureWhite,
                    onClick = callbacks.onCallToggleSpeaker,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("call_speaker_button")
                )
                IslandActionChip(
                    label = stringResource(R.string.action_end_call),
                    icon = Icons.Filled.CallEnd,
                    backgroundColor = colors.accentRed,
                    contentColor = colors.pureWhite,
                    onClick = callbacks.onCallDeclineOrEnd,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("call_end_button")
                )
            }
        }
    }
}

// -------------------- TORCH EXPANDED (Real Hardware On/Off + Brightness Level) --------------------

@Composable
private fun ExpandedTorchView(
    torch: IslandActivity.Torch,
    callbacks: IslandCallbacks
) {
    val colors = LocalIslandColors.current
    val pct = (torch.brightnessFraction * 100f).roundToInt()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Glowing Torch Emblem
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(
                        if (torch.isOn) {
                            colors.accentAmber.copy(alpha = 0.22f + torch.brightnessFraction * 0.28f)
                        } else {
                            colors.pillControlBg
                        }
                    )
                    .border(
                        width = 1.dp,
                        color = if (torch.isOn) colors.accentAmber else colors.pillRim,
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (torch.isOn) Icons.Filled.FlashlightOn else Icons.Filled.FlashlightOff,
                    contentDescription = stringResource(R.string.cd_torch_icon),
                    tint = if (torch.isOn) colors.accentAmber else colors.mutedGray,
                    modifier = Modifier.size(24.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "Flashlight",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.pureWhite
                )
                val sub = when {
                    !torch.isOn -> "Off · Tap to illuminate"
                    torch.supportsVariableStrength -> "Level ${torch.hardwareStrengthLevel}/${torch.maxHardwareLevel} · $pct%"
                    torch.isHardwareAvailable -> "On · $pct% (Standard LED)"
                    else -> "On · $pct% (Preview)"
                }
                Text(
                    text = sub,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (torch.isOn) colors.accentAmber else colors.mutedGray
                )
            }

            // Crisp circular Power toggle button
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(if (torch.isOn) colors.accentAmber else colors.pillControlBg)
                    .clickable(onClick = callbacks.onTorchToggle)
                    .testTag("torch_power_button"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (torch.isOn) Icons.Filled.FlashlightOn else Icons.Filled.FlashlightOff,
                    contentDescription = if (torch.isOn) "Turn torch off" else "Turn torch on",
                    tint = if (torch.isOn) colors.darkInk else colors.pureWhite,
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        // Interactive Torch Brightness Beam Slider
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "BRIGHTNESS LEVEL",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.mutedGray
                )
                Text(
                    text = if (torch.isOn) "$pct%" else "0%",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (torch.isOn) colors.accentAmber else colors.mutedGray
                )
            }

            IslandScrubBar(
                progress = if (torch.isOn) torch.brightnessFraction else 0f,
                activeColor = colors.accentAmber,
                height = 14.dp,
                onSeek = { fraction -> callbacks.onTorchBrightnessChanged(fraction.coerceAtLeast(0.1f)) },
                modifier = Modifier.testTag("torch_brightness_bar")
            )

            // Quick Brightness Presets
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(0.25f to "25%", 0.50f to "50%", 0.75f to "75%", 1.0f to "100%").forEach { (lvl, label) ->
                    val active = torch.isOn && kotlin.math.abs(torch.brightnessFraction - lvl) < 0.08f
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(36.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (active) colors.accentAmber else colors.pillControlBg)
                            .clickable { callbacks.onTorchBrightnessChanged(lvl) }
                            .testTag("torch_level_${(lvl * 100).roundToInt()}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (active) colors.darkInk else colors.pureWhite
                        )
                    }
                }
            }
        }
    }
}

// -------------------- NOTIFICATION EXPANDED --------------------

@Composable
private fun ExpandedNotificationView(
    notif: IslandActivity.Notification,
    callbacks: IslandCallbacks
) {
    val colors = LocalIslandColors.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(colors.accentBlue.copy(alpha = 0.22f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Notifications,
                        contentDescription = null,
                        tint = colors.accentBlue,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Text(
                    text = notif.sourceApp,
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.accentTeal
                )
            }
            Text(
                text = notif.timestamp,
                style = MaterialTheme.typography.labelSmall,
                color = colors.mutedGray
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                text = notif.title,
                style = MaterialTheme.typography.titleMedium,
                color = colors.pureWhite,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = notif.message,
                style = MaterialTheme.typography.bodySmall,
                color = colors.neutralSilver,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }

        notif.progress?.let { progress ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                IslandScrubBar(
                    progress = progress,
                    activeColor = colors.accentBlue,
                    height = 5.dp,
                    modifier = Modifier.weight(1f)
                )
                notif.progressLabel?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.accentTeal
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            IslandActionChip(
                label = stringResource(R.string.action_open),
                icon = Icons.AutoMirrored.Filled.OpenInNew,
                backgroundColor = colors.accentBlue,
                contentColor = colors.pureWhite,
                onClick = callbacks.onNotificationOpen,
                modifier = Modifier
                    .weight(1f)
                    .testTag("notification_open_button")
            )
            IslandActionChip(
                label = stringResource(R.string.action_dismiss),
                icon = Icons.Filled.Close,
                backgroundColor = colors.pillControlBg,
                contentColor = colors.pureWhite,
                onClick = callbacks.onNotificationDismiss,
                modifier = Modifier
                    .weight(1f)
                    .testTag("notification_dismiss_button")
            )
        }
    }
}

// -------------------- TIMER EXPANDED --------------------

@Composable
private fun ExpandedTimerView(
    timer: IslandActivity.Timer,
    callbacks: IslandCallbacks
) {
    val colors = LocalIslandColors.current
    val fraction = if (timer.totalSec > 0) timer.remainingSec.toFloat() / timer.totalSec else 0f

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Pause/Resume Circle
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(colors.accentOrange.copy(alpha = 0.24f))
                .clickable(onClick = callbacks.onTimerToggle)
                .testTag("timer_toggle_button"),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (timer.isRunning) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                contentDescription = if (timer.isRunning) "Pause timer" else "Resume timer",
                tint = colors.accentOrange,
                modifier = Modifier.size(24.dp)
            )
        }

        // Cancel Circle
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(colors.pillControlBg)
                .clickable(onClick = callbacks.onTimerCancel)
                .testTag("timer_cancel_button"),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.Close,
                contentDescription = "Cancel timer",
                tint = colors.pureWhite,
                modifier = Modifier.size(22.dp)
            )
        }

        // +1m Quick Boost
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(colors.pillControlBg)
                .clickable(onClick = callbacks.onTimerAddMinute)
                .testTag("timer_add_min_button"),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.Add,
                contentDescription = "Add one minute",
                tint = colors.pureWhite,
                modifier = Modifier.size(22.dp)
            )
        }

        Spacer(modifier = Modifier.weight(1f))

        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = timer.label,
                style = MaterialTheme.typography.labelSmall,
                color = colors.accentRed
            )
            Text(
                text = IslandStateRepository.formatTimerClock(timer.remainingSec),
                style = MaterialTheme.typography.displaySmall,
                color = colors.accentRed
            )
        }

        CircularChargeRing(
            progress = fraction,
            color = colors.accentRed,
            size = 28.dp,
            strokeWidth = 3.dp
        )
    }
}

// -------------------- CHARGING EXPANDED --------------------

@Composable
private fun ExpandedChargingView(
    charging: IslandActivity.Charging,
    callbacks: IslandCallbacks
) {
    val colors = LocalIslandColors.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        CircularChargeRing(
            progress = charging.batteryPercent / 100f,
            color = colors.accentGreen,
            size = 48.dp,
            strokeWidth = 4.dp
        ) {
            Icon(
                imageVector = Icons.Filled.Bolt,
                contentDescription = null,
                tint = colors.accentGreen,
                modifier = Modifier.size(22.dp)
            )
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Charging",
                style = MaterialTheme.typography.titleMedium,
                color = colors.pureWhite
            )
            Text(
                text = "${charging.batteryPercent}% Charged",
                style = MaterialTheme.typography.bodySmall,
                color = colors.accentGreen
            )
        }

        Text(
            text = "${charging.batteryPercent}%",
            style = MaterialTheme.typography.displaySmall,
            color = colors.accentGreen
        )
    }
}

// -------------------- EARBUDS EXPANDED --------------------

@Composable
private fun ExpandedEarbudsView(
    earbuds: IslandActivity.Earbuds,
    callbacks: IslandCallbacks
) {
    val colors = LocalIslandColors.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(colors.pillControlBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Headphones,
                    contentDescription = stringResource(R.string.cd_earbuds_icon),
                    tint = colors.pureWhite,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = earbuds.deviceName,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.pureWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Connected · Spatial Audio",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.accentGreen
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            EarbudBatteryStat("LEFT", earbuds.leftPercent)
            EarbudBatteryStat("RIGHT", earbuds.rightPercent)
            EarbudBatteryStat("CASE", earbuds.casePercent)
        }
    }
}

@Composable
private fun EarbudBatteryStat(label: String, percent: Int) {
    val colors = LocalIslandColors.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        CircularChargeRing(
            progress = percent / 100f,
            color = colors.accentGreen,
            size = 42.dp,
            strokeWidth = 3.2.dp
        ) {
            Text(
                text = "$percent",
                style = MaterialTheme.typography.labelSmall,
                color = colors.pureWhite
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = colors.mutedGray
        )
    }
}

@Composable
private fun ExpandedRingerView(ringer: IslandActivity.RingerMode) {
    val colors = LocalIslandColors.current
    val (icon, accent, desc) = when (ringer.ringerState) {
        RingerState.SILENT -> Triple(Icons.Filled.NotificationsOff, colors.accentRed, "Silent Mode On")
        RingerState.VIBRATE -> Triple(Icons.Filled.Vibration, colors.accentAmber, "Vibrate Mode On")
        RingerState.RING -> Triple(Icons.Filled.NotificationsActive, colors.pureWhite, "Ring Mode On")
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(accent.copy(alpha = 0.2f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = ringer.ringerState.label,
                tint = accent,
                modifier = Modifier.size(22.dp)
            )
        }
        Column {
            Text(
                text = ringer.ringerState.label,
                style = MaterialTheme.typography.titleMedium,
                color = accent
            )
            Text(
                text = desc,
                style = MaterialTheme.typography.bodySmall,
                color = colors.mutedGray
            )
        }
    }
}

@Composable
fun IslandActionChip(
    label: String,
    icon: ImageVector,
    backgroundColor: Color,
    contentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(backgroundColor)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(17.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = contentColor,
            maxLines = 1
        )
    }
}
