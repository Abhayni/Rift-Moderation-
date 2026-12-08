package com.example.ui.shade

import android.content.Context
import android.graphics.drawable.BitmapDrawable
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import com.example.data.SystemTelemetrySnapshot
import com.example.notifications.LiveSystemNotification
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Samsung One UI 7 Shade Header: Large clean clock, weekday & date, battery %,
 * real connectivity glyphs, settings / restrictions shortcuts, and collapse button.
 */
@Composable
fun NotificationHeader(
    telemetry: SystemTelemetrySnapshot,
    listenerConnected: Boolean,
    clockScale: Float = 1f,
    accentColor: Color = OneUiShadeTokens.AccentBlue,
    showBackButton: Boolean = true,
    onOpenSettings: () -> Unit,
    onOpenRestrictionsInfo: () -> Unit,
    onOpenCustomize: (() -> Unit)? = null,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var nowMs by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            nowMs = System.currentTimeMillis()
            delay(15_000L)
        }
    }
    val timeText = remember(nowMs) { SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(nowMs)) }
    val dateText = remember(nowMs) { SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(Date(nowMs)) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("shade_header"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (telemetry.isWifiConnected) {
                    Icon(Icons.Rounded.Wifi, contentDescription = "Wi-Fi Connected", tint = accentColor, modifier = Modifier.size(15.dp))
                } else if (telemetry.isNetworkConnected) {
                    Icon(Icons.Rounded.SignalCellularAlt, contentDescription = telemetry.networkLabel, tint = OneUiShadeTokens.PrimaryText, modifier = Modifier.size(15.dp))
                }
                if (telemetry.isBluetoothOn) {
                    Icon(Icons.Rounded.Bluetooth, contentDescription = "Bluetooth On", tint = accentColor, modifier = Modifier.size(14.dp))
                }
                if (telemetry.isDndOn) {
                    Icon(Icons.Rounded.DoNotDisturbOn, contentDescription = "Do Not Disturb On", tint = OneUiShadeTokens.AmberWarning, modifier = Modifier.size(14.dp))
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    Icon(
                        imageVector = if (telemetry.isCharging) Icons.Rounded.BatteryChargingFull else Icons.Rounded.BatteryStd,
                        contentDescription = "Battery ${telemetry.batteryPercent}%",
                        tint = if (telemetry.isCharging) OneUiShadeTokens.EmeraldActive else OneUiShadeTokens.SecondaryText,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "${telemetry.batteryPercent}%",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = OneUiShadeTokens.PrimaryText
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(
                            if (listenerConnected) OneUiShadeTokens.EmeraldActive.copy(alpha = 0.16f)
                            else accentColor.copy(alpha = 0.16f)
                        )
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = if (listenerConnected) "Live" else "Setup",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (listenerConnected) OneUiShadeTokens.EmeraldActive else accentColor
                    )
                }
                IconButton(onClick = onOpenRestrictionsInfo, modifier = Modifier.size(40.dp)) {
                    Icon(Icons.Rounded.Info, contentDescription = "Android Permissions & Restrictions", tint = OneUiShadeTokens.SecondaryText, modifier = Modifier.size(18.dp))
                }
                if (onOpenCustomize != null) {
                    IconButton(
                        onClick = onOpenCustomize,
                        modifier = Modifier.size(40.dp).testTag("notif_customize_btn")
                    ) {
                        Icon(Icons.Rounded.Tune, contentDescription = "Customize Panel", tint = accentColor, modifier = Modifier.size(18.dp))
                    }
                }
                IconButton(onClick = onOpenSettings, modifier = Modifier.size(40.dp)) {
                    Icon(Icons.Rounded.Settings, contentDescription = "Android Settings", tint = OneUiShadeTokens.PrimaryText, modifier = Modifier.size(18.dp))
                }
                if (showBackButton) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.size(40.dp).testTag("notif_back_btn")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = OneUiShadeTokens.PrimaryText, modifier = Modifier.size(19.dp))
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            Text(
                text = timeText,
                fontSize = (46f * clockScale.coerceIn(0.8f, 1.25f)).sp,
                fontWeight = FontWeight.Light,
                letterSpacing = (-1).sp,
                color = OneUiShadeTokens.PrimaryText
            )
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = dateText,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Medium,
                    color = OneUiShadeTokens.PrimaryText
                )
                Text(
                    text = telemetry.wifiDetailLabel.takeIf { telemetry.isWifiConnected }
                        ?: telemetry.networkLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = OneUiShadeTokens.SecondaryText
                )
            }
        }
    }
}

/**
 * Grouped notifications container: collapses 2+ alerts sharing a group/package into a clean
 * Samsung One UI 7 stack with expandable header and count badge.
 */
data class NotificationDisplayGroup(
    val groupId: String,
    val appLabel: String,
    val packageName: String,
    val items: List<LiveSystemNotification>
)

fun buildNotificationGroups(notifications: List<LiveSystemNotification>): List<NotificationDisplayGroup> {
    if (notifications.isEmpty()) return emptyList()
    // Prefer real child notifications over system summary wrapper if children exist
    val nonSummary = notifications.filter { !it.isGroupSummary }
    val source = if (nonSummary.isNotEmpty()) nonSummary else notifications

    val grouped = linkedMapOf<String, MutableList<LiveSystemNotification>>()
    for (item in source) {
        val id = "${item.packageName}::${item.groupKey}"
        grouped.getOrPut(id) { mutableListOf() }.add(item)
    }

    return grouped.entries.map { (gid, list) ->
        val first = list.first()
        NotificationDisplayGroup(
            groupId = gid,
            appLabel = first.appLabel,
            packageName = first.packageName,
            items = list
        )
    }
}

@Composable
fun NotificationGroupCard(
    group: NotificationDisplayGroup,
    accentColor: Color,
    transparency: Float,
    cornerRadiusDp: Float,
    textSizeScale: Float,
    onOpenNotification: (LiveSystemNotification) -> Unit,
    onDismissNotification: (String) -> Unit,
    onTriggerAction: (String, Int, String?) -> Unit,
    modifier: Modifier = Modifier
) {
    if (group.items.size == 1) {
        NotificationCard(
            item = group.items.first(),
            accentColor = accentColor,
            transparency = transparency,
            cornerRadiusDp = cornerRadiusDp,
            textSizeScale = textSizeScale,
            onOpen = { onOpenNotification(group.items.first()) },
            onDismiss = { onDismissNotification(group.items.first().key) },
            onTriggerAction = onTriggerAction,
            modifier = modifier
        )
        return
    }

    var groupExpanded by remember(group.groupId) { mutableStateOf(false) }
    val latest = group.items.first()
    val appIcon = rememberCachedAppIcon(group.packageName)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .oneUiGlassCard(
                shape = RoundedCornerShape(cornerRadiusDp.dp),
                surfaceColor = OneUiShadeTokens.PrimarySurface,
                transparency = transparency,
                borderAlpha = 0.14f,
                elevationDp = 6.dp
            )
            .padding(14.dp)
            .testTag("notif_group_${group.packageName}"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 48.dp)
                .clickable { groupExpanded = !groupExpanded },
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppNotificationAvatar(
                appLabel = group.appLabel,
                iconBitmap = appIcon,
                accentColor = accentColor
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = group.appLabel,
                        fontSize = (13.sp * textSizeScale),
                        fontWeight = FontWeight.SemiBold,
                        color = OneUiShadeTokens.PrimaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(accentColor.copy(alpha = 0.22f))
                            .padding(horizontal = 7.dp, vertical = 1.dp)
                    ) {
                        Text(
                            text = "${group.items.size}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = accentColor
                        )
                    }
                }
                Text(
                    text = if (groupExpanded) "Tap to collapse group" else "${latest.title}${if (latest.body.isNotBlank()) " — ${latest.body}" else ""}",
                    fontSize = (12.5f * textSizeScale).sp,
                    color = OneUiShadeTokens.SecondaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = if (groupExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                contentDescription = if (groupExpanded) "Collapse notifications" else "Expand notifications",
                tint = OneUiShadeTokens.SecondaryText,
                modifier = Modifier.size(22.dp)
            )
        }

        AnimatedVisibility(visible = groupExpanded) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                group.items.forEach { child ->
                    NotificationCard(
                        item = child,
                        accentColor = accentColor,
                        transparency = (transparency + 0.08f).coerceAtMost(0.92f),
                        cornerRadiusDp = (cornerRadiusDp - 4f).coerceAtLeast(14f),
                        textSizeScale = textSizeScale,
                        onOpen = { onOpenNotification(child) },
                        onDismiss = { onDismissNotification(child.key) },
                        onTriggerAction = onTriggerAction
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NotificationCard(
    item: LiveSystemNotification,
    accentColor: Color,
    transparency: Float,
    cornerRadiusDp: Float,
    textSizeScale: Float,
    onOpen: () -> Unit,
    onDismiss: () -> Unit,
    onTriggerAction: (String, Int, String?) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val appIcon = rememberCachedAppIcon(item.packageName)

    var expanded by remember(item.key) { mutableStateOf(false) }
    var activeReplyActionIndex by remember(item.key) { mutableStateOf<Int?>(null) }
    var replyDraft by remember(item.key) { mutableStateOf("") }

    val swipeOffsetX = remember(item.key) { Animatable(0f) }
    val swipeAlpha = (1f - (abs(swipeOffsetX.value) / 520f)).coerceIn(0.25f, 1f)
    val timeLabel = remember(item.postTimeMs) { formatRelativeTime(item.postTimeMs) }

    val dragModifier = if (item.isClearable) {
        Modifier.pointerInput(item.key) {
            detectHorizontalDragGestures(
                onDragEnd = {
                    if (abs(swipeOffsetX.value) > 190f) {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onDismiss()
                    } else {
                        scope.launch { swipeOffsetX.animateTo(0f, tween(180)) }
                    }
                },
                onDragCancel = {
                    scope.launch { swipeOffsetX.animateTo(0f, tween(180)) }
                },
                onHorizontalDrag = { change, dragAmount ->
                    change.consume()
                    scope.launch {
                        swipeOffsetX.snapTo((swipeOffsetX.value + dragAmount).coerceIn(-460f, 460f))
                    }
                }
            )
        }
    } else Modifier

    Column(
        modifier = modifier
            .fillMaxWidth()
            .offset { IntOffset(swipeOffsetX.value.roundToInt(), 0) }
            .alpha(swipeAlpha)
            .then(dragModifier)
            .oneUiGlassCard(
                shape = RoundedCornerShape(cornerRadiusDp.dp),
                surfaceColor = OneUiShadeTokens.PrimarySurface,
                transparency = transparency,
                borderAlpha = 0.13f,
                elevationDp = 5.dp
            )
            .clickable(onClick = onOpen)
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .testTag("notif_card_${item.packageName}"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top
        ) {
            AppNotificationAvatar(
                appLabel = item.appLabel,
                iconBitmap = appIcon,
                accentColor = accentColor
            )
            Spacer(Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = buildString {
                            append(item.appLabel)
                            item.subText?.let { append(" · $it") }
                        },
                        fontSize = (11.5f * textSizeScale).sp,
                        fontWeight = FontWeight.Medium,
                        color = accentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = timeLabel,
                        fontSize = 11.sp,
                        color = OneUiShadeTokens.SecondaryText
                    )
                }

                Text(
                    text = item.title,
                    fontSize = (14.5f * textSizeScale).sp,
                    fontWeight = FontWeight.SemiBold,
                    color = OneUiShadeTokens.PrimaryText,
                    maxLines = if (expanded) 3 else 1,
                    overflow = TextOverflow.Ellipsis
                )

                if (item.body.isNotBlank()) {
                    Text(
                        text = item.body,
                        fontSize = (13f * textSizeScale).sp,
                        color = OneUiShadeTokens.SecondaryText,
                        maxLines = if (expanded) 12 else 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Column(horizontalAlignment = Alignment.End) {
                if (item.body.length > 72 || item.actions.isNotEmpty()) {
                    IconButton(
                        onClick = { expanded = !expanded },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = if (expanded) "Collapse notification" else "Expand notification",
                            tint = OneUiShadeTokens.SecondaryText,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                if (item.isClearable) {
                    IconButton(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onDismiss()
                        },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Dismiss notification",
                            tint = OneUiShadeTokens.SecondaryText,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }

        if (item.actions.isNotEmpty() && (expanded || item.actions.any { it.hasRemoteInput })) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                item.actions.forEach { action ->
                    Box(
                        modifier = Modifier
                            .defaultMinSize(minHeight = 36.dp)
                            .clip(RoundedCornerShape(50))
                            .background(OneUiShadeTokens.SecondarySurface)
                            .border(0.75.dp, OneUiShadeTokens.BorderSubtle, RoundedCornerShape(50))
                            .clickable {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                if (action.hasRemoteInput) {
                                    activeReplyActionIndex =
                                        if (activeReplyActionIndex == action.index) null else action.index
                                } else {
                                    onTriggerAction(item.key, action.index, null)
                                }
                            }
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = action.title,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (action.hasRemoteInput) accentColor else OneUiShadeTokens.PrimaryText
                        )
                    }
                }
            }
        }

        AnimatedVisibility(visible = activeReplyActionIndex != null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = replyDraft,
                    onValueChange = { replyDraft = it },
                    placeholder = { Text("Type reply...", fontSize = 13.sp, color = OneUiShadeTokens.SecondaryText) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = accentColor,
                        unfocusedBorderColor = OneUiShadeTokens.BorderSubtle,
                        focusedTextColor = OneUiShadeTokens.PrimaryText,
                        unfocusedTextColor = OneUiShadeTokens.PrimaryText
                    ),
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = {
                        val idx = activeReplyActionIndex
                        if (idx != null && replyDraft.isNotBlank()) {
                            onTriggerAction(item.key, idx, replyDraft.trim())
                            replyDraft = ""
                            activeReplyActionIndex = null
                        }
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(accentColor)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = "Send Reply",
                        tint = OneUiShadeTokens.ActiveOnBlue
                    )
                }
            }
        }
    }
}

@Composable
fun NotificationAccessPromptCard(
    accentColor: Color,
    onGrantClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .oneUiGlassCard(
                shape = RoundedCornerShape(22.dp),
                surfaceColor = OneUiShadeTokens.PrimarySurface,
                transparency = 0.82f,
                borderAlpha = 0.16f
            )
            .clickable(onClick = onGrantClick)
            .padding(16.dp)
            .testTag("notif_access_prompt"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(accentColor.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = accentColor)
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = "Enable Live System Notification Mirror",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = OneUiShadeTokens.PrimaryText
            )
            Text(
                text = "Grant Android Notification Access to display live alerts, quick actions, and media sessions here.",
                style = MaterialTheme.typography.bodySmall,
                color = OneUiShadeTokens.SecondaryText
            )
        }
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Open Notification Access", tint = accentColor)
    }
}

@Composable
fun EmptyNotificationsCard(
    listenerEnabled: Boolean,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .oneUiGlassCard(
                shape = RoundedCornerShape(22.dp),
                surfaceColor = OneUiShadeTokens.PrimarySurface,
                transparency = 0.72f
            )
            .padding(18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(Icons.Rounded.NotificationsOff, contentDescription = null, tint = OneUiShadeTokens.SecondaryText)
        Text(
            text = if (listenerEnabled) "No active notifications right now." else "Grant Notification Access above to mirror real device alerts.",
            style = MaterialTheme.typography.bodyMedium,
            color = OneUiShadeTokens.SecondaryText
        )
    }
}

@Composable
private fun AppNotificationAvatar(
    appLabel: String,
    iconBitmap: ImageBitmap?,
    accentColor: Color
) {
    Box(
        modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(OneUiShadeTokens.SecondarySurface)
            .border(0.75.dp, OneUiShadeTokens.BorderSubtle, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        if (iconBitmap != null) {
            Image(
                bitmap = iconBitmap,
                contentDescription = appLabel,
                modifier = Modifier.size(24.dp).clip(CircleShape)
            )
        } else {
            Text(
                text = appLabel.take(1).uppercase(),
                color = accentColor,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp
            )
        }
    }
}

@Composable
private fun rememberCachedAppIcon(packageName: String): ImageBitmap? {
    val context = LocalContext.current
    return remember(packageName) { loadAppIconBitmap(context, packageName) }
}

private fun loadAppIconBitmap(context: Context, packageName: String): ImageBitmap? {
    return runCatching {
        val drawable = context.packageManager.getApplicationIcon(packageName)
        val bmp = if (drawable is BitmapDrawable && drawable.bitmap != null) {
            drawable.bitmap
        } else {
            drawable.toBitmap(72, 72)
        }
        bmp.asImageBitmap()
    }.getOrNull()
}

private fun formatRelativeTime(postTimeMs: Long): String {
    val diffMs = (System.currentTimeMillis() - postTimeMs).coerceAtLeast(0L)
    val mins = diffMs / 60_000L
    return when {
        mins < 1L -> "now"
        mins < 60L -> "${mins}m"
        else -> SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(postTimeMs))
    }
}
