package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.scanner.NowPlayingSource
import com.example.scanner.ScannerNotificationSnapshot
import com.example.ui.theme.AsphaltBlack
import com.example.ui.theme.BodegaGreen
import com.example.ui.theme.ChalkWhite
import com.example.ui.theme.DimSlate
import com.example.ui.theme.NeonRed
import com.example.ui.theme.RainCyan
import com.example.ui.theme.StreetAmber

/**
 * Compact docked "Now Playing" media playback bar for controlling active APX-9500 Police Scanner
 * or LA Radio Boombox audio directly from anywhere in the game.
 */
@Composable
fun NowPlayingMediaControlBar(
    snapshot: ScannerNotificationSnapshot,
    scannerOwned: Boolean,
    boomboxOwned: Boolean,
    onSwitchSource: () -> Unit,
    onPrev: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onToggleMute: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isRadio = snapshot.activeSource == NowPlayingSource.LA_RADIO
    val isPlaying = snapshot.isMediaActive
    val accent = when {
        snapshot.isSwatRaid || snapshot.isRaidOrKnockAlert -> NeonRed
        isRadio -> StreetAmber
        snapshot.powerOn -> RainCyan
        else -> DimSlate
    }

    val titleText = if (isRadio) {
        "${snapshot.boomboxStationTitle} • ${snapshot.boomboxFrequency}"
    } else {
        "${snapshot.channelCode} (${snapshot.areaTag}) • ${snapshot.frequencyMhz}"
    }
    val subtitleText = when {
        snapshot.isMuted -> "AUDIO MUTED • TAP SPEAKER TO UNMUTE"
        isRadio -> if (snapshot.boomboxPlaying) "NOW PLAYING • ${snapshot.boomboxGenre}" else "LA RADIO PAUSED"
        !snapshot.powerOn -> "APX-9500 STANDBY • TAP PLAY"
        else -> snapshot.transmission
    }

    Surface(
        color = Color(0xFF0C1119),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.65f)),
        shadowElevation = 4.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("now_playing_media_bar"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        listOf(Color(0xFF101724), Color(0xFF0A0E14)),
                    ),
                )
                .padding(horizontal = 6.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            // Source Switch / Media Info Pill
            Row(
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (boomboxOwned && scannerOwned) {
                    IconButton(
                        onClick = onSwitchSource,
                        modifier = Modifier
                            .size(36.dp)
                            .testTag("media_bar_source_btn"),
                    ) {
                        Icon(
                            imageVector = if (isRadio) Icons.Default.Radio else Icons.Default.GraphicEq,
                            contentDescription = if (isRadio) "Switch to Scanner" else "Switch to LA Radio",
                            tint = accent,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(if (isPlaying) BodegaGreen else DimSlate),
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.Center,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = if (isRadio) "LA RADIO" else "APX-9500",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 8.sp,
                                fontWeight = FontWeight.ExtraBold,
                            ),
                            color = accent,
                        )
                        Text(
                            text = "•",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                            color = DimSlate,
                        )
                        Text(
                            text = titleText,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = ChalkWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Text(
                        text = subtitleText,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 7.5.sp,
                            fontWeight = FontWeight.Medium,
                        ),
                        color = if (snapshot.isMuted) NeonRed else ChalkWhite.copy(alpha = 0.75f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            // Transport Controls: Prev, Play/Pause, Next
            IconButton(
                onClick = onPrev,
                modifier = Modifier
                    .size(40.dp)
                    .testTag("media_bar_prev_btn"),
            ) {
                Icon(
                    imageVector = Icons.Default.SkipPrevious,
                    contentDescription = "Previous Channel or Station",
                    tint = ChalkWhite,
                    modifier = Modifier.size(18.dp),
                )
            }

            IconButton(
                onClick = onPlayPause,
                modifier = Modifier
                    .size(40.dp)
                    .testTag("media_bar_play_pause_btn"),
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                    contentDescription = if (isPlaying) "Pause Media" else "Play Media",
                    tint = accent,
                    modifier = Modifier.size(20.dp),
                )
            }

            IconButton(
                onClick = onNext,
                modifier = Modifier
                    .size(40.dp)
                    .testTag("media_bar_next_btn"),
            ) {
                Icon(
                    imageVector = Icons.Default.SkipNext,
                    contentDescription = "Next Channel or Station",
                    tint = ChalkWhite,
                    modifier = Modifier.size(18.dp),
                )
            }

            // Mute / Unmute Button
            IconButton(
                onClick = onToggleMute,
                modifier = Modifier
                    .size(40.dp)
                    .testTag("media_bar_mute_btn"),
            ) {
                Icon(
                    imageVector = if (snapshot.isMuted) {
                        Icons.AutoMirrored.Filled.VolumeOff
                    } else {
                        Icons.AutoMirrored.Filled.VolumeUp
                    },
                    contentDescription = if (snapshot.isMuted) "Unmute Audio" else "Mute Audio",
                    tint = if (snapshot.isMuted) NeonRed else RainCyan,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}
