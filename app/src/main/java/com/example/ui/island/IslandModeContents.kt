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
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.IslandStateRepository
import com.example.model.CallPhase
import com.example.model.DockCorner
import com.example.model.IslandMode
import com.example.ui.theme.LocalObsidianGlass

// -------------------- IDLE MODE --------------------

@Composable
fun IdleCompactContent(
    mode: IslandMode.Idle
) {
    val glass = LocalObsidianGlass.current
    val beaconDesc = stringResource(R.string.cd_status_beacon)

    Row(
        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(glass.pureWhite)
                .semantics { contentDescription = beaconDesc }
        )
        Text(
            text = mode.statusLabel,
            style = MaterialTheme.typography.labelMedium,
            color = glass.pureWhite,
            maxLines = 1
        )
        Text(
            text = "·",
            style = MaterialTheme.typography.labelMedium,
            color = glass.mutedGraphite
        )
        Text(
            text = mode.clockText,
            style = MaterialTheme.typography.labelMedium,
            color = glass.brushedSilver,
            maxLines = 1
        )
    }
}

@Composable
fun IdleExpandedContent(
    mode: IslandMode.Idle,
    dockCorner: DockCorner,
    edgeInsetDp: Float,
    onCollapse: () -> Unit,
    onQuickMedia: () -> Unit
) {
    val glass = LocalObsidianGlass.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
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
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(glass.pureWhite)
                )
                Text(
                    text = "OBSIDIAN · ${mode.statusLabel}",
                    style = MaterialTheme.typography.labelMedium,
                    color = glass.pureWhite
                )
            }
            CollapseIconButton(onClick = onCollapse)
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TelemetryMiniCell(
                label = "ANCHOR",
                value = dockCorner.shortCode,
                modifier = Modifier.weight(1f)
            )
            TelemetryMiniCell(
                label = "INSET",
                value = if (edgeInsetDp <= 1.5f) "0DP FLUSH" else "${edgeInsetDp.toInt()}DP",
                modifier = Modifier.weight(1f)
            )
            TelemetryMiniCell(
                label = "IDLE LOOP",
                value = "0 HZ",
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MonochromePillButton(
                label = "Play Media",
                inverted = true,
                onClick = onQuickMedia,
                modifier = Modifier
                    .weight(1f)
                    .testTag("idle_quick_media_button")
            )
            MonochromePillButton(
                label = "Collapse",
                inverted = false,
                onClick = onCollapse,
                modifier = Modifier
                    .weight(1f)
                    .testTag("idle_collapse_button")
            )
        }
    }
}

@Composable
private fun TelemetryMiniCell(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    val glass = LocalObsidianGlass.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(glass.recessedRail.copy(alpha = 0.65f))
            .border(0.75.dp, glass.hairlineDivider, RoundedCornerShape(10.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = glass.mutedGraphite,
            maxLines = 1
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium,
            color = glass.pureWhite,
            maxLines = 1
        )
    }
}

// -------------------- MEDIA MODE --------------------

@Composable
fun MediaCompactContent(
    mode: IslandMode.Media
) {
    val glass = LocalObsidianGlass.current

    Row(
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        MonochromeAlbumArt(
            mode = mode,
            size = 24.dp,
            cornerRadius = 6.dp
        )
        Text(
            text = mode.trackTitle,
            style = MaterialTheme.typography.titleSmall,
            color = glass.pureWhite,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false)
        )
        MonochromeEqualizerBars(
            isAnimating = mode.isPlaying,
            barHeight = 12.dp,
            barWidth = 2.dp
        )
    }
}

@Composable
fun MediaExpandedContent(
    mode: IslandMode.Media,
    onPrevious: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onSeek: (Float) -> Unit,
    onCollapse: () -> Unit
) {
    val glass = LocalObsidianGlass.current
    val elapsedSec = (mode.durationSec * mode.progress).toInt()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            MonochromeAlbumArt(
                mode = mode,
                size = 52.dp,
                cornerRadius = 12.dp
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = mode.trackTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = glass.pureWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = mode.artist,
                    style = MaterialTheme.typography.bodySmall,
                    color = glass.brushedSilver,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (mode.isLiveSource) "LIVE BRIDGE" else "LOSSLESS MONO",
                    style = MaterialTheme.typography.labelSmall,
                    color = glass.mutedGraphite
                )
            }
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CollapseIconButton(onClick = onCollapse)
                MonochromeEqualizerBars(
                    isAnimating = mode.isPlaying,
                    barHeight = 16.dp,
                    barWidth = 2.dp
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            SmokedGlassProgressBar(
                progress = mode.progress,
                height = 4.dp,
                onSeek = onSeek,
                modifier = Modifier.testTag("media_progress_bar")
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = IslandStateRepository.formatDuration(elapsedSec),
                    style = MaterialTheme.typography.labelSmall,
                    color = glass.brushedSilver
                )
                Text(
                    text = IslandStateRepository.formatDuration(mode.durationSec),
                    style = MaterialTheme.typography.labelSmall,
                    color = glass.mutedGraphite
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onPrevious,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("media_previous_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.SkipPrevious,
                    contentDescription = stringResource(R.string.action_previous_track),
                    tint = glass.pureWhite,
                    modifier = Modifier.size(24.dp)
                )
            }

            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(glass.pureWhite)
                    .clickable(onClick = onPlayPause)
                    .testTag("media_play_pause_button"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (mode.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    contentDescription = stringResource(
                        if (mode.isPlaying) R.string.action_pause else R.string.action_play
                    ),
                    tint = glass.invertedInk,
                    modifier = Modifier.size(24.dp)
                )
            }

            IconButton(
                onClick = onNext,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("media_next_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.SkipNext,
                    contentDescription = stringResource(R.string.action_next_track),
                    tint = glass.pureWhite,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}

@Composable
private fun MonochromeAlbumArt(
    mode: IslandMode.Media,
    size: androidx.compose.ui.unit.Dp,
    cornerRadius: androidx.compose.ui.unit.Dp
) {
    val glass = LocalObsidianGlass.current
    val shape = RoundedCornerShape(cornerRadius)
    val artDesc = stringResource(R.string.cd_album_art)

    Box(
        modifier = Modifier
            .size(size)
            .clip(shape)
            .background(glass.recessedRail)
            .border(0.75.dp, glass.specularBorderTop, shape),
        contentAlignment = Alignment.Center
    ) {
        when {
            mode.albumArtBitmap != null -> {
                Image(
                    bitmap = mode.albumArtBitmap.asImageBitmap(),
                    contentDescription = artDesc,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            mode.albumArtRes != null -> {
                Image(
                    painter = painterResource(id = mode.albumArtRes),
                    contentDescription = artDesc,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            else -> {
                Icon(
                    imageVector = Icons.Filled.GraphicEq,
                    contentDescription = artDesc,
                    tint = glass.brushedSilver,
                    modifier = Modifier.size(size * 0.5f)
                )
            }
        }
    }
}

// -------------------- NOTIFICATION MODE --------------------

@Composable
fun NotificationCompactContent(
    mode: IslandMode.Notification
) {
    val glass = LocalObsidianGlass.current

    Row(
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = Icons.Filled.Notifications,
            contentDescription = null,
            tint = glass.pureWhite,
            modifier = Modifier.size(14.dp)
        )
        Text(
            text = mode.title,
            style = MaterialTheme.typography.titleSmall,
            color = glass.pureWhite,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false)
        )
        mode.progressLabel?.let { pct ->
            Text(
                text = pct,
                style = MaterialTheme.typography.labelSmall,
                color = glass.brushedSilver
            )
        }
    }
}

@Composable
fun NotificationExpandedContent(
    mode: IslandMode.Notification,
    onOpen: () -> Unit,
    onDismiss: () -> Unit
) {
    val glass = LocalObsidianGlass.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Notifications,
                    contentDescription = null,
                    tint = glass.brushedSilver,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = mode.sourceApp,
                    style = MaterialTheme.typography.labelSmall,
                    color = glass.brushedSilver,
                    maxLines = 1
                )
            }
            Text(
                text = mode.timestamp,
                style = MaterialTheme.typography.labelSmall,
                color = glass.mutedGraphite
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = mode.title,
                style = MaterialTheme.typography.titleMedium,
                color = glass.pureWhite,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = mode.message,
                style = MaterialTheme.typography.bodySmall,
                color = glass.brushedSilver,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }

        mode.progress?.let { progress ->
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                SmokedGlassProgressBar(
                    progress = progress,
                    height = 4.dp
                )
                mode.progressLabel?.let { pct ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "PROGRESS",
                            style = MaterialTheme.typography.labelSmall,
                            color = glass.mutedGraphite
                        )
                        Text(
                            text = pct,
                            style = MaterialTheme.typography.labelSmall,
                            color = glass.pureWhite
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MonochromePillButton(
                label = stringResource(R.string.action_open),
                inverted = true,
                icon = Icons.AutoMirrored.Filled.OpenInNew,
                onClick = onOpen,
                modifier = Modifier
                    .weight(1f)
                    .testTag("notification_open_button")
            )
            MonochromePillButton(
                label = stringResource(R.string.action_dismiss),
                inverted = false,
                icon = Icons.Filled.Close,
                onClick = onDismiss,
                modifier = Modifier
                    .weight(1f)
                    .testTag("notification_dismiss_button")
            )
        }
    }
}

// -------------------- INCOMING & ACTIVE CALL MODE --------------------

@Composable
fun CallCompactContent(
    mode: IslandMode.IncomingCall
) {
    val glass = LocalObsidianGlass.current

    Row(
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = Icons.Filled.Call,
            contentDescription = null,
            tint = glass.pureWhite,
            modifier = Modifier.size(14.dp)
        )
        Text(
            text = mode.callerName,
            style = MaterialTheme.typography.titleSmall,
            color = glass.pureWhite,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = if (mode.phase == CallPhase.RINGING) {
                "INCOMING"
            } else {
                IslandStateRepository.formatDuration(mode.elapsedSec)
            },
            style = MaterialTheme.typography.labelSmall,
            color = glass.brushedSilver
        )
    }
}

@Composable
fun CallExpandedContent(
    mode: IslandMode.IncomingCall,
    onAnswer: () -> Unit,
    onDeclineOrEnd: () -> Unit,
    onToggleMute: () -> Unit,
    onCollapse: () -> Unit
) {
    val glass = LocalObsidianGlass.current
    val isRinging = mode.phase == CallPhase.RINGING

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            MonochromeAcousticPulse(isRinging = isRinging, baseSize = 42.dp) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(glass.recessedRail)
                        .border(1.dp, glass.specularBorderTop, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Call,
                        contentDescription = null,
                        tint = glass.pureWhite,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = mode.callerName,
                    style = MaterialTheme.typography.titleMedium,
                    color = glass.pureWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (isRinging) {
                        mode.callerSubtitle
                    } else {
                        "CONNECTED · ${IslandStateRepository.formatDuration(mode.elapsedSec)}"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = glass.brushedSilver,
                    maxLines = 1
                )
            }

            CollapseIconButton(onClick = onCollapse)
        }

        if (isRinging) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MonochromePillButton(
                    label = stringResource(R.string.action_decline),
                    inverted = false,
                    icon = Icons.Filled.CallEnd,
                    onClick = onDeclineOrEnd,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("call_decline_button")
                )
                MonochromePillButton(
                    label = stringResource(R.string.action_answer),
                    inverted = true,
                    icon = Icons.Filled.Call,
                    onClick = onAnswer,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("call_answer_button")
                )
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MonochromePillButton(
                    label = stringResource(if (mode.isMuted) R.string.action_unmute else R.string.action_mute),
                    inverted = mode.isMuted,
                    icon = if (mode.isMuted) Icons.Filled.MicOff else Icons.Filled.Mic,
                    onClick = onToggleMute,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("call_mute_button")
                )
                MonochromePillButton(
                    label = stringResource(R.string.action_end_call),
                    inverted = false,
                    icon = Icons.Filled.CallEnd,
                    onClick = onDeclineOrEnd,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("call_end_button")
                )
            }
        }
    }
}

// -------------------- SHARED MONOCHROME CONTROLS --------------------

@Composable
private fun CollapseIconButton(
    onClick: () -> Unit
) {
    val glass = LocalObsidianGlass.current
    Box(
        modifier = Modifier
            .size(32.dp)
            .clip(CircleShape)
            .background(glass.recessedRail.copy(alpha = 0.7f))
            .border(0.75.dp, glass.hairlineDivider, CircleShape)
            .clickable(onClick = onClick)
            .testTag("island_collapse_icon_button"),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Outlined.KeyboardArrowUp,
            contentDescription = stringResource(R.string.action_collapse),
            tint = glass.brushedSilver,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
fun MonochromePillButton(
    label: String,
    inverted: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null
) {
    val glass = LocalObsidianGlass.current
    val shape = RoundedCornerShape(14.dp)
    val bgColor = if (inverted) glass.pureWhite else glass.recessedRail.copy(alpha = 0.85f)
    val contentColor = if (inverted) glass.invertedInk else glass.pureWhite
    val borderColor = if (inverted) glass.pureWhite else glass.specularBorderTop

    Row(
        modifier = modifier
            .height(48.dp)
            .clip(shape)
            .background(bgColor)
            .border(1.dp, borderColor, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = contentColor,
            maxLines = 1
        )
    }
}
