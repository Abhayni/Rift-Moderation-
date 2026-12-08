package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.model.ObsidianLauncherState
import com.example.data.MediaTrackState
import com.example.data.SystemTelemetrySnapshot
import com.example.notifications.LiveSystemNotification
import com.example.telecom.ManagedCallStage
import com.example.telecom.TelecomCallSnapshot
import com.example.ui.theme.ObsidianMotion
import com.example.ui.theme.toComposeColor
import java.util.Locale

@Composable
fun DynamicIslandPill(
    state: ObsidianLauncherState,
    callSnapshot: TelecomCallSnapshot,
    mediaState: MediaTrackState,
    telemetry: SystemTelemetrySnapshot,
    focusTimerSeconds: Int,
    focusTimerRunning: Boolean,
    latestNotification: LiveSystemNotification?,
    onTogglePlayPause: () -> Unit,
    onNextTrack: () -> Unit,
    onToggleFocusTimer: () -> Unit,
    onOpenCallScreen: () -> Unit,
    onEndCall: () -> Unit,
    onOpenMusicPlayer: () -> Unit,
    onOpenNotifications: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (!state.dynamicIslandEnabled) return

    var expanded by remember { mutableStateOf(false) }
    val accent = state.appearance.accentColorHex.toComposeColor()
    val hasCall = callSnapshot.hasActiveSession && callSnapshot.primaryCall?.stage != ManagedCallStage.DISCONNECTED
    val hasMedia = mediaState.isPlaying || mediaState.hasTrack
    val hasTimer = focusTimerRunning
    val hasNotif = latestNotification != null

    val targetWidth = when {
        expanded -> 332.dp
        hasCall -> 212.dp
        hasMedia || hasTimer || hasNotif -> 182.dp
        else -> 124.dp
    }
    val targetRadius = if (expanded) 28.dp else 50.dp

    val animWidth by animateDpAsState(
        targetValue = targetWidth,
        animationSpec = ObsidianMotion.dpSpec(state.animationStudio, state.refreshRate),
        label = "dynamicIslandWidth"
    )
    val animRadius by animateDpAsState(
        targetValue = targetRadius,
        animationSpec = ObsidianMotion.dpSpec(state.animationStudio, state.refreshRate),
        label = "dynamicIslandRadius"
    )

    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .width(animWidth)
                .clip(RoundedCornerShape(animRadius))
                .background(Color(0xFF040507).copy(alpha = 0.94f))
                .border(0.9.dp, Color.White.copy(alpha = if (expanded) 0.24f else 0.14f), RoundedCornerShape(animRadius))
                .clickable { expanded = !expanded }
                .padding(horizontal = 12.dp, vertical = if (expanded) 12.dp else 6.dp)
                .testTag("dynamic_island_pill"),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Compact Header Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                when {
                    hasCall -> {
                        val call = callSnapshot.primaryCall!!
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Box(
                                modifier = Modifier.size(18.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Call, contentDescription = "Active Call", tint = Color.White, modifier = Modifier.size(11.dp))
                            }
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = call.displayName,
                                color = Color.White,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(call.stage.name, fontSize = 9.5.sp, color = Color.White)
                    }
                    hasTimer -> {
                        val m = focusTimerSeconds / 60
                        val s = focusTimerSeconds % 60
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Timer, contentDescription = "Focus Timer", tint = accent, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("Focus", color = Color.White, fontSize = 11.sp)
                        }
                        Text(String.format(Locale.US, "%02d:%02d", m, s), color = accent, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                    }
                    hasMedia -> {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Rounded.GraphicEq, contentDescription = "Media", tint = accent, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (mediaState.hasTrack) mediaState.title else "Audio Active",
                                color = Color.White,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Box(
                            modifier = Modifier.size(7.dp).clip(CircleShape)
                                .background(if (mediaState.isPlaying) accent else Color.White.copy(alpha = 0.4f))
                        )
                    }
                    hasNotif -> {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Rounded.NotificationsActive, contentDescription = "Notification", tint = accent, modifier = Modifier.size(13.dp))
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = latestNotification!!.appLabel,
                                color = Color.White,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text("Live", fontSize = 9.5.sp, color = accent)
                    }
                    else -> {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (telemetry.isCharging) {
                                Icon(Icons.Rounded.BatteryChargingFull, contentDescription = "Charging", tint = Color.White, modifier = Modifier.size(13.dp))
                                Spacer(Modifier.width(4.dp))
                            } else {
                                Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(accent))
                                Spacer(Modifier.width(6.dp))
                            }
                            Text(
                                text = if (telemetry.isCharging) "${telemetry.batteryPercent}% ⚡" else "${telemetry.batteryPercent}% · ${telemetry.networkLabel}",
                                color = Color.White.copy(alpha = 0.88f),
                                fontSize = 10.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Expanded Dynamic Island Interactive Panel
            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    when {
                        hasCall -> {
                            val call = callSnapshot.primaryCall!!
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f).clickable(onClick = onOpenCallScreen)) {
                                    Text(call.displayName, style = MaterialTheme.typography.titleMedium, color = Color.White, maxLines = 1)
                                    Text("${call.number} · Tap for In-Call UI", style = MaterialTheme.typography.labelSmall, color = Color(0xFFA0A0A0))
                                }
                                IconButton(
                                    onClick = onEndCall,
                                    modifier = Modifier.size(36.dp).clip(CircleShape).background(Color(0xFF101113)).border(0.9.dp, Color.White.copy(alpha = 0.25f), CircleShape)
                                ) {
                                    Icon(Icons.Rounded.CallEnd, contentDescription = "End Call", tint = Color.White, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                        hasMedia -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f).clickable(onClick = onOpenMusicPlayer)) {
                                    Text(if (mediaState.hasTrack) mediaState.title else "Obsidian Audio", color = Color.White, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(if (mediaState.hasTrack) mediaState.artist else "Tap to open player", color = Color(0xFFA0A0A0), style = MaterialTheme.typography.labelSmall, maxLines = 1)
                                }
                                Row {
                                    IconButton(onClick = onTogglePlayPause, modifier = Modifier.size(34.dp)) {
                                        Icon(if (mediaState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, contentDescription = "Play/Pause", tint = accent)
                                    }
                                    IconButton(onClick = onNextTrack, modifier = Modifier.size(34.dp)) {
                                        Icon(Icons.Rounded.SkipNext, contentDescription = "Next", tint = Color.White)
                                    }
                                }
                            }
                        }
                        hasTimer -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Focus Session Active", color = Color.White, style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    text = "Pause",
                                    color = accent,
                                    style = MaterialTheme.typography.labelLarge,
                                    modifier = Modifier.clickable(onClick = onToggleFocusTimer)
                                )
                            }
                        }
                        hasNotif -> {
                            Column(modifier = Modifier.fillMaxWidth().clickable(onClick = onOpenNotifications)) {
                                Text(latestNotification!!.title, color = Color.White, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                if (latestNotification.body.isNotBlank()) {
                                    Text(latestNotification.body, color = Color(0xFFA0A0A0), style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                        else -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Battery ${telemetry.batteryPercent}% · RAM ${String.format(Locale.US, "%.1f", telemetry.ramUsedGb)}GB", style = MaterialTheme.typography.labelSmall, color = Color(0xFFA0A0A0))
                                Text("Player", style = MaterialTheme.typography.labelSmall, color = accent, modifier = Modifier.clickable(onClick = onOpenMusicPlayer))
                            }
                        }
                    }
                }
            }
        }
    }
}
