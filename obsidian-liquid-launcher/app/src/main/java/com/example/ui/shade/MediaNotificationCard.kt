package com.example.ui.shade

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BluetoothAudio
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speaker
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.MediaTrackState
import java.util.Locale

@Composable
fun MediaNotificationCard(
    mediaState: MediaTrackState,
    onTogglePlayPause: () -> Unit,
    onNextTrack: () -> Unit,
    onPrevTrack: () -> Unit,
    onSeekTrack: (Float) -> Unit,
    onOpenMediaOutput: () -> Unit,
    onOpenPlayerScreen: () -> Unit,
    modifier: Modifier = Modifier,
    accentColor: Color = OneUiShadeTokens.AccentBlue,
    transparency: Float = 0.78f,
    initiallyExpanded: Boolean = true
) {
    val haptics = LocalHapticFeedback.current
    var expanded by remember(initiallyExpanded) { mutableStateOf(initiallyExpanded) }
    val artworkBitmap = remember(mediaState.albumArt) {
        mediaState.albumArt?.asImageBitmap()
    }
    var scrubbingProgress by remember { mutableFloatStateOf(-1f) }
    val liveProgress = if (mediaState.durationMs > 0L) {
        (mediaState.positionMs.toFloat() / mediaState.durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f
    val displayProgress = if (scrubbingProgress >= 0f) scrubbingProgress else liveProgress

    val outputIcon = remember(mediaState.outputDeviceLabel) {
        val lower = mediaState.outputDeviceLabel.lowercase(Locale.US)
        when {
            "bluetooth" in lower || "buds" in lower || "airpods" in lower -> Icons.Rounded.BluetoothAudio
            "wired" in lower || "head" in lower || "usb" in lower -> Icons.Rounded.Headphones
            else -> Icons.Rounded.Speaker
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .oneUiGlassCard(
                shape = RoundedCornerShape(24.dp),
                surfaceColor = OneUiShadeTokens.PrimarySurface,
                transparency = transparency,
                borderAlpha = 0.14f,
                elevationDp = 8.dp
            )
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .testTag("shade_media_card"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(OneUiShadeTokens.SecondarySurface)
                    .border(0.75.dp, OneUiShadeTokens.BorderSubtle, RoundedCornerShape(14.dp))
                    .clickable(onClick = onOpenPlayerScreen),
                contentAlignment = Alignment.Center
            ) {
                if (artworkBitmap != null) {
                    Image(
                        bitmap = artworkBitmap,
                        contentDescription = "Album artwork",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.matchParentSize()
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.MusicNote,
                        contentDescription = "Media artwork",
                        tint = accentColor,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            Spacer(Modifier.width(12.dp))

            Column(
                modifier = Modifier
                    .weight(1f)
                    .clickable(onClick = onOpenPlayerScreen),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                mediaState.sourceAppLabel?.takeIf { it.isNotBlank() }?.let { src ->
                    Text(
                        text = src,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = accentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = if (mediaState.hasTrack) mediaState.title else "No Media Active",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = OneUiShadeTokens.PrimaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (mediaState.hasTrack) mediaState.artist else "Start music or load audio to control playback",
                    style = MaterialTheme.typography.bodySmall,
                    color = OneUiShadeTokens.SecondaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(Modifier.width(6.dp))

            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier
                        .defaultMinSize(minHeight = 32.dp)
                        .clip(RoundedCornerShape(50))
                        .background(OneUiShadeTokens.SecondarySurface.copy(alpha = 0.9f))
                        .border(0.6.dp, OneUiShadeTokens.BorderSubtle, RoundedCornerShape(50))
                        .clickable {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onOpenMediaOutput()
                        }
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = outputIcon,
                        contentDescription = "Media output device",
                        tint = accentColor,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = mediaState.outputDeviceLabel,
                        fontSize = 11.sp,
                        color = OneUiShadeTokens.PrimaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(
                    onClick = { expanded = !expanded },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = if (expanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                        contentDescription = if (expanded) "Collapse media controls" else "Expand media controls",
                        tint = OneUiShadeTokens.SecondaryText,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        AnimatedVisibility(visible = expanded) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (mediaState.durationMs > 0L) {
                    Column {
                        Slider(
                            value = displayProgress,
                            onValueChange = { scrubbingProgress = it },
                            onValueChangeFinished = {
                                if (scrubbingProgress >= 0f) {
                                    onSeekTrack(scrubbingProgress)
                                    scrubbingProgress = -1f
                                }
                            },
                            colors = SliderDefaults.colors(
                                thumbColor = OneUiShadeTokens.PrimaryText,
                                activeTrackColor = accentColor,
                                inactiveTrackColor = Color.White.copy(alpha = 0.16f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(28.dp)
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            val shownPos = if (scrubbingProgress >= 0f) {
                                (mediaState.durationMs * scrubbingProgress).toLong()
                            } else mediaState.positionMs
                            Text(
                                text = formatMediaTime(shownPos),
                                fontSize = 11.sp,
                                color = OneUiShadeTokens.SecondaryText
                            )
                            Text(
                                text = formatMediaTime(mediaState.durationMs),
                                fontSize = 11.sp,
                                color = OneUiShadeTokens.SecondaryText
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onPrevTrack()
                        },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SkipPrevious,
                            contentDescription = "Previous Track",
                            tint = OneUiShadeTokens.PrimaryText,
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .clip(CircleShape)
                            .background(if (mediaState.isPlaying) accentColor else OneUiShadeTokens.SecondarySurface)
                            .clickable {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                onTogglePlayPause()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (mediaState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (mediaState.isPlaying) "Pause" else "Play",
                            tint = if (mediaState.isPlaying) OneUiShadeTokens.ActiveOnBlue else OneUiShadeTokens.PrimaryText,
                            modifier = Modifier.size(26.dp)
                        )
                    }

                    IconButton(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onNextTrack()
                        },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SkipNext,
                            contentDescription = "Next Track",
                            tint = OneUiShadeTokens.PrimaryText,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }
        }
    }
}

private fun formatMediaTime(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    return String.format(Locale.US, "%d:%02d", mins, secs)
}
