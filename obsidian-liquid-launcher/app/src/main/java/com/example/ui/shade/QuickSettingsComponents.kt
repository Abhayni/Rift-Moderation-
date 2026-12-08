package com.example.ui.shade

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AirplanemodeActive
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.BrightnessHigh
import androidx.compose.material.icons.rounded.BrightnessMedium
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CellTower
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiTethering
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.model.ControlCenterConfig
import com.example.core.model.ControlCenterTileSpec
import com.example.core.model.ControlCenterTileType
import com.example.core.model.IconShapeOption
import com.example.core.model.ObsidianLauncherState
import com.example.core.model.QuickSettingsConfig
import com.example.data.MediaTrackState
import com.example.data.SystemTelemetrySnapshot
import com.example.ui.components.ObsidianActionPill
import com.example.ui.components.ObsidianFilterChip
import com.example.ui.components.ObsidianSliderRow
import com.example.ui.components.ObsidianToggleRow
import com.example.ui.components.toComposeShape
import kotlin.math.roundToInt

/**
 * Compact 6-pill Samsung One UI 7 Quick Settings bar displayed at the top of Stage 1 Notification Shade.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CompactQuickSettingsStrip(
    telemetry: SystemTelemetrySnapshot,
    accentColor: Color,
    onToggleTorch: () -> Unit,
    onToggleAutoRotate: () -> Unit,
    onToggleDnd: () -> Unit,
    onOpenSystemPanel: (String) -> Unit,
    onRefreshTelemetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    val btPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        onRefreshTelemetry()
        if (granted) onOpenSystemPanel("bluetooth")
    }

    val items = listOf(
        CompactPillItem(
            icon = Icons.Rounded.Wifi,
            label = "Wi-Fi",
            active = telemetry.isWifiConnected,
            onClick = { onOpenSystemPanel("wifi") },
            onLongClick = { onOpenSystemPanel("wifi_settings") }
        ),
        CompactPillItem(
            icon = Icons.Rounded.Bluetooth,
            label = "Bluetooth",
            active = telemetry.isBluetoothOn,
            onClick = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !telemetry.hasBluetoothPermission) {
                    btPermissionLauncher.launch(Manifest.permission.BLUETOOTH_CONNECT)
                } else {
                    onOpenSystemPanel("bluetooth")
                }
            },
            onLongClick = { onOpenSystemPanel("bluetooth") }
        ),
        CompactPillItem(
            icon = Icons.Rounded.CellTower,
            label = "Mobile Data",
            active = telemetry.isNetworkConnected && !telemetry.isWifiConnected,
            onClick = { onOpenSystemPanel("mobile_data") },
            onLongClick = { onOpenSystemPanel("mobile_settings") }
        ),
        CompactPillItem(
            icon = Icons.Rounded.FlashlightOn,
            label = "Flashlight",
            active = telemetry.torchEnabled,
            onClick = onToggleTorch,
            onLongClick = onToggleTorch
        ),
        CompactPillItem(
            icon = Icons.Rounded.DoNotDisturbOn,
            label = "Do Not Disturb",
            active = telemetry.isDndOn,
            onClick = onToggleDnd,
            onLongClick = { onOpenSystemPanel("dnd_access") }
        ),
        CompactPillItem(
            icon = Icons.Rounded.ScreenRotation,
            label = "Auto Rotate",
            active = telemetry.isAutoRotateOn,
            onClick = onToggleAutoRotate,
            onLongClick = { onOpenSystemPanel("display") }
        )
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .oneUiGlassCard(
                shape = RoundedCornerShape(24.dp),
                surfaceColor = OneUiShadeTokens.PrimarySurface,
                transparency = 0.78f,
                borderAlpha = 0.14f,
                elevationDp = 6.dp
            )
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag("shade_compact_qs_strip"),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        items.forEach { pill ->
            val bg by animateColorAsState(
                targetValue = if (pill.active) OneUiShadeTokens.ActiveSurface else OneUiShadeTokens.SecondarySurface,
                animationSpec = tween(180),
                label = "compact_qs_tile_color"
            )
            val tint = OneUiShadeTokens.PrimaryText
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(bg)
                    .border(
                        width = 0.75.dp,
                        color = if (pill.active) Color.White.copy(alpha = 0.28f) else OneUiShadeTokens.BorderSubtle,
                        shape = CircleShape
                    )
                    .combinedClickable(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            pill.onClick()
                        },
                        onLongClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            pill.onLongClick()
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = pill.icon,
                    contentDescription = pill.label,
                    tint = tint,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

private data class CompactPillItem(
    val icon: ImageVector,
    val label: String,
    val active: Boolean,
    val onClick: () -> Unit,
    val onLongClick: () -> Unit
)

/**
 * Obsidian smoked-glass tile with animated active state, press feedback, and a system-settings long press.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun QuickSettingsTile(
    icon: ImageVector,
    label: String,
    status: String,
    active: Boolean,
    accentColor: Color = OneUiShadeTokens.AccentBlue,
    shape: Shape = RoundedCornerShape(22.dp),
    showLabel: Boolean = true,
    onClick: () -> Unit,
    onLongClick: () -> Unit = onClick,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = tween(110),
        label = "qs_tile_scale"
    )

    val containerColor by animateColorAsState(
        targetValue = if (active) OneUiShadeTokens.ActiveSurface else OneUiShadeTokens.SecondarySurface,
        animationSpec = tween(180),
        label = "qs_tile_active_surface"
    )
    val contentPrimary = OneUiShadeTokens.PrimaryText
    val contentSecondary = OneUiShadeTokens.SecondaryText

    Row(
        modifier = modifier
            .scale(pressScale)
            .defaultMinSize(minHeight = 64.dp)
            .oneUiGlassCard(
                shape = shape,
                surfaceColor = containerColor,
                transparency = if (active) 0.90f else 0.84f,
                borderAlpha = if (active) 0.24f else 0.12f,
                elevationDp = if (active) 6.dp else 3.dp,
                useAgsl = !active
            )
            .combinedClickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                },
                onLongClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onLongClick()
                }
            )
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(
                    if (active) Color.White.copy(alpha = 0.10f)
                    else Color.White.copy(alpha = 0.06f)
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = contentPrimary,
                modifier = Modifier.size(19.dp)
            )
        }

        if (showLabel) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = label,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = contentPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = status,
                    fontSize = 11.sp,
                    color = contentSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Samsung One UI 7 top 2x2 hero Connectivity Block:
 * Wi-Fi, Bluetooth, Mobile Data, and Airplane Mode.
 */
@Composable
fun ConnectivitySection(
    telemetry: SystemTelemetrySnapshot,
    accentColor: Color,
    onOpenSystemPanel: (String) -> Unit,
    onRefreshTelemetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    val btPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        onRefreshTelemetry()
        if (granted) onOpenSystemPanel("bluetooth")
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("qs_connectivity_section"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            QuickSettingsTile(
                icon = Icons.Rounded.Wifi,
                label = "Wi-Fi",
                status = telemetry.wifiDetailLabel,
                active = telemetry.isWifiConnected,
                accentColor = accentColor,
                onClick = { onOpenSystemPanel("wifi") },
                onLongClick = { onOpenSystemPanel("wifi_settings") },
                modifier = Modifier.weight(1f).testTag("qs_tile_WIFI")
            )
            QuickSettingsTile(
                icon = Icons.Rounded.Bluetooth,
                label = "Bluetooth",
                status = telemetry.bluetoothDetailLabel,
                active = telemetry.isBluetoothOn,
                accentColor = accentColor,
                onClick = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !telemetry.hasBluetoothPermission) {
                        btPermissionLauncher.launch(Manifest.permission.BLUETOOTH_CONNECT)
                    } else {
                        onOpenSystemPanel("bluetooth")
                    }
                },
                onLongClick = { onOpenSystemPanel("bluetooth") },
                modifier = Modifier.weight(1f).testTag("qs_tile_BLUETOOTH")
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            val cellActive = telemetry.isNetworkConnected && !telemetry.isWifiConnected
            QuickSettingsTile(
                icon = Icons.Rounded.CellTower,
                label = "Mobile Data",
                status = if (cellActive) telemetry.mobileOperatorLabel else "Panel",
                active = cellActive,
                accentColor = accentColor,
                onClick = { onOpenSystemPanel("mobile_data") },
                onLongClick = { onOpenSystemPanel("mobile_settings") },
                modifier = Modifier.weight(1f).testTag("qs_tile_MOBILE_DATA")
            )
            QuickSettingsTile(
                icon = Icons.Rounded.AirplanemodeActive,
                label = "Airplane Mode",
                status = if (telemetry.isAirplaneModeOn) "On" else "Off",
                active = telemetry.isAirplaneModeOn,
                accentColor = accentColor,
                onClick = { onOpenSystemPanel("airplane") },
                onLongClick = { onOpenSystemPanel("airplane") },
                modifier = Modifier.weight(1f).testTag("qs_tile_AIRPLANE")
            )
        }
    }
}

/**
 * Samsung One UI 7 horizontal Brightness pill slider with real WRITE_SETTINGS enforcement.
 */
@Composable
fun BrightnessSlider(
    telemetry: SystemTelemetrySnapshot,
    accentColor: Color,
    cornerRadiusDp: Float = 26f,
    onSetBrightnessSilent: (Float) -> Boolean,
    onRequestBrightnessPermissionOrApply: (Float) -> Unit,
    onOpenDisplaySettings: () -> Unit,
    onChangeFinished: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var localFraction by remember(telemetry.brightnessPercent) {
        mutableFloatStateOf(telemetry.brightnessPercent)
    }
    var trackWidthPx by remember { mutableFloatStateOf(1f) }
    val shape = RoundedCornerShape(cornerRadiusDp.coerceIn(14f, 32f).dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp)
            .oneUiGlassCard(
                shape = shape,
                surfaceColor = OneUiShadeTokens.PrimarySurface,
                transparency = 0.80f,
                borderAlpha = 0.14f,
                elevationDp = 5.dp
            )
            .onSizeChanged { trackWidthPx = it.width.toFloat().coerceAtLeast(1f) }
            .pointerInput(telemetry.canWriteSystemSettings) {
                detectHorizontalDragGestures(
                    onDragEnd = {
                        if (!telemetry.canWriteSystemSettings) {
                            onRequestBrightnessPermissionOrApply(localFraction)
                        } else {
                            onChangeFinished()
                        }
                    }
                ) { change, _ ->
                    change.consume()
                    val fraction = (change.position.x / trackWidthPx).coerceIn(0.05f, 1f)
                    localFraction = fraction
                    onSetBrightnessSilent(fraction)
                }
            }
            .pointerInput(telemetry.canWriteSystemSettings) {
                detectTapGestures { offset ->
                    val fraction = (offset.x / trackWidthPx).coerceIn(0.05f, 1f)
                    localFraction = fraction
                    onRequestBrightnessPermissionOrApply(fraction)
                    onChangeFinished()
                }
            }
            .testTag("qs_brightness_slider")
    ) {
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(localFraction.coerceIn(0.06f, 1f))
                .background(accentColor)
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(
                    imageVector = if (localFraction > 0.6f) Icons.Rounded.BrightnessHigh else Icons.Rounded.BrightnessMedium,
                    contentDescription = "Brightness",
                    tint = if (localFraction > 0.22f) OneUiShadeTokens.ActiveOnBlue else OneUiShadeTokens.PrimaryText,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = if (telemetry.canWriteSystemSettings) "Brightness · ${(localFraction * 100).roundToInt()}%"
                    else "Tap to allow Brightness",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = if (localFraction > 0.45f) OneUiShadeTokens.ActiveOnBlue else OneUiShadeTokens.PrimaryText
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (telemetry.isAutoBrightnessOn) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Color.Black.copy(alpha = 0.28f))
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text("AUTO", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = OneUiShadeTokens.PrimaryText)
                    }
                }
                IconButton(onClick = onOpenDisplaySettings, modifier = Modifier.size(36.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = "Display Settings",
                        tint = if (localFraction > 0.88f) OneUiShadeTokens.ActiveOnBlue else OneUiShadeTokens.PrimaryText,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }
        }
    }
}

/**
 * Samsung One UI 7 horizontal Volume pill slider backed by real AudioManager.STREAM_MUSIC
 * + button to open Android's native Volume HUD.
 */
@Composable
fun VolumeControl(
    telemetry: SystemTelemetrySnapshot,
    accentColor: Color,
    cornerRadiusDp: Float = 26f,
    onSetVolume: (Float) -> Unit,
    onOpenVolumePanel: () -> Unit,
    modifier: Modifier = Modifier
) {
    var localVol by remember(telemetry.mediaVolumePercent) {
        mutableFloatStateOf(telemetry.mediaVolumePercent)
    }
    var trackWidthPx by remember { mutableFloatStateOf(1f) }
    val shape = RoundedCornerShape(cornerRadiusDp.coerceIn(14f, 32f).dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp)
            .oneUiGlassCard(
                shape = shape,
                surfaceColor = OneUiShadeTokens.PrimarySurface,
                transparency = 0.80f,
                borderAlpha = 0.14f,
                elevationDp = 5.dp
            )
            .onSizeChanged { trackWidthPx = it.width.toFloat().coerceAtLeast(1f) }
            .pointerInput(Unit) {
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    val fraction = (change.position.x / trackWidthPx).coerceIn(0f, 1f)
                    localVol = fraction
                    onSetVolume(fraction)
                }
            }
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val fraction = (offset.x / trackWidthPx).coerceIn(0f, 1f)
                    localVol = fraction
                    onSetVolume(fraction)
                }
            }
            .testTag("qs_volume_slider")
    ) {
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(localVol.coerceIn(0.04f, 1f))
                .background(accentColor)
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                    contentDescription = "Media Volume",
                    tint = if (localVol > 0.22f) OneUiShadeTokens.ActiveOnBlue else OneUiShadeTokens.PrimaryText,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "Volume · ${(localVol * 100).roundToInt()}% · ${telemetry.audioOutputLabel}",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = if (localVol > 0.50f) OneUiShadeTokens.ActiveOnBlue else OneUiShadeTokens.PrimaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            IconButton(onClick = onOpenVolumePanel, modifier = Modifier.size(36.dp)) {
                Icon(
                    imageVector = Icons.Rounded.Tune,
                    contentDescription = "System Volume Panel",
                    tint = if (localVol > 0.88f) OneUiShadeTokens.ActiveOnBlue else OneUiShadeTokens.PrimaryText,
                    modifier = Modifier.size(17.dp)
                )
            }
        }
    }
}

@Composable
fun SystemShortcutBar(
    showEditor: Boolean,
    accentColor: Color,
    onToggleEditor: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenRestrictionsInfo: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .testTag("qs_system_shortcuts"),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            ObsidianActionPill(
                label = if (showEditor) "Done Editing" else "Edit Tiles",
                icon = Icons.Rounded.Edit,
                onClick = onToggleEditor,
                modifier = Modifier.testTag("qs_edit_btn")
            )
            IconButton(onClick = onOpenRestrictionsInfo, modifier = Modifier.size(44.dp)) {
                Icon(Icons.Rounded.Info, contentDescription = "Android Permissions & Restrictions", tint = OneUiShadeTokens.SecondaryText)
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onOpenSettings, modifier = Modifier.size(44.dp)) {
                Icon(Icons.Rounded.Settings, contentDescription = "Android Settings", tint = OneUiShadeTokens.PrimaryText)
            }
            IconButton(onClick = onBack, modifier = Modifier.size(44.dp).testTag("qs_back_btn")) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Close Quick Settings", tint = accentColor)
            }
        }
    }
}

/**
 * Full Stage 2 / Companion Quick Settings Panel:
 * - Hero 2x2 ConnectivitySection (Wi-Fi, Bluetooth, Mobile Data, Airplane Mode)
 * - Swipeable HorizontalPager of remaining core + user-configured Quick Settings tiles
 * - BrightnessSlider & VolumeControl
 * - MediaNotificationCard & inline Control Center Editor
 */
@Composable
fun QuickSettingsPanel(
    state: ObsidianLauncherState,
    mediaState: MediaTrackState,
    telemetry: SystemTelemetrySnapshot,
    focusTimerRunning: Boolean,
    accentColor: Color = OneUiShadeTokens.AccentBlue,
    onToggleTorch: () -> Unit,
    onToggleAutoRotate: () -> Unit,
    onToggleDnd: () -> Unit,
    onSetBrightnessSilent: (Float) -> Boolean,
    onSetBrightnessWithPrompt: (Float) -> Unit,
    onSetVolume: (Float) -> Unit,
    onOpenVolumePanel: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNextTrack: () -> Unit,
    onPrevTrack: () -> Unit,
    onSeekTrack: (Float) -> Unit,
    onToggleFocusTimer: () -> Unit,
    onOpenCamera: () -> Unit,
    onOpenMusicPlayer: () -> Unit,
    onOpenUtilities: (Int) -> Unit,
    onUpdateConfig: ((QuickSettingsConfig) -> QuickSettingsConfig) -> Unit,
    onUpdateControlCenter: ((ControlCenterConfig) -> ControlCenterConfig) -> Unit,
    onToggleTileEnabled: (ControlCenterTileType) -> Unit,
    onToggleTileWide: (ControlCenterTileType) -> Unit,
    onMoveTile: (ControlCenterTileType, Boolean) -> Unit,
    onOpenSystemPanel: (String) -> Unit,
    onRefreshTelemetry: () -> Unit,
    onOpenRestrictionsInfo: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cfg = state.quickSettings
    val cc = state.controlCenter
    var showEditor by remember { mutableStateOf(false) }

    // Connectivity tiles appear in dedicated hero 2x2 block above; remaining enabled tiles fill the paged grid.
    val connectivitySet = remember {
        setOf(
            ControlCenterTileType.WIFI,
            ControlCenterTileType.BLUETOOTH,
            ControlCenterTileType.MOBILE_DATA,
            ControlCenterTileType.AIRPLANE
        )
    }
    val gridTiles = remember(cc.tiles) {
        cc.tiles.filter { it.enabled && it.type !in connectivitySet }
    }
    val tilePages = remember(gridTiles) { paginateQuickSettingsTiles(gridTiles, maxUnitsPerPage = 8) }
    val pagerState = rememberPagerState(pageCount = { tilePages.size.coerceAtLeast(1) })
    val tileShape = cfg.tileShape.toComposeShape()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("qs_panel_root"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SystemShortcutBar(
            showEditor = showEditor,
            accentColor = accentColor,
            onToggleEditor = { showEditor = !showEditor },
            onOpenSettings = { onOpenSystemPanel("settings") },
            onOpenRestrictionsInfo = onOpenRestrictionsInfo,
            onBack = onBack
        )

        ConnectivitySection(
            telemetry = telemetry,
            accentColor = accentColor,
            onOpenSystemPanel = onOpenSystemPanel,
            onRefreshTelemetry = onRefreshTelemetry
        )

        // Multi-page swipeable Quick Settings grid
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("qs_tiles_pager")
        ) { pageIdx ->
            val pageTiles = tilePages.getOrElse(pageIdx) { emptyList() }
            if (pageTiles.isEmpty()) {
                Text(
                    text = "No additional tiles enabled. Choose Edit Tiles to add one.",
                    color = OneUiShadeTokens.SecondaryText,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp)
                        .testTag("qs_no_additional_tiles")
                )
            } else {
                val pageRows = chunkQuickSettingsRows(pageTiles)
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    pageRows.forEach { rowSpecs ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            rowSpecs.forEach { spec ->
                                val visual = resolveOneUiTileVisual(
                                    type = spec.type,
                                    telemetry = telemetry,
                                    focusRunning = focusTimerRunning,
                                    mediaState = mediaState
                                )
                                val (onClick, onLongClick) = resolveTileHandlers(
                                    type = spec.type,
                                    onToggleTorch = onToggleTorch,
                                    onToggleAutoRotate = onToggleAutoRotate,
                                    onToggleDnd = onToggleDnd,
                                    onToggleFocusTimer = onToggleFocusTimer,
                                    onOpenCamera = onOpenCamera,
                                    onOpenMusicPlayer = onOpenMusicPlayer,
                                    onOpenUtilities = onOpenUtilities,
                                    onOpenSystemPanel = onOpenSystemPanel
                                )
                                QuickSettingsTile(
                                    icon = visual.icon,
                                    label = spec.type.displayName,
                                    status = visual.status,
                                    active = visual.active,
                                    accentColor = accentColor,
                                    shape = tileShape,
                                    showLabel = cfg.showLabels,
                                    onClick = onClick,
                                    onLongClick = onLongClick,
                                    modifier = Modifier
                                        .weight(if (spec.wideSpan) 2f else 1f)
                                        .testTag("qs_tile_${spec.type.name}")
                                )
                            }
                            val rowUnits = rowSpecs.sumOf { if (it.wideSpan) 2 else 1 }
                            if (rowUnits == 1) {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }

        if (tilePages.size > 1) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(tilePages.size) { idx ->
                    val selected = pagerState.currentPage == idx
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 3.dp)
                            .size(width = if (selected) 18.dp else 6.dp, height = 6.dp)
                            .clip(CircleShape)
                            .background(if (selected) accentColor else OneUiShadeTokens.InactiveIcon.copy(alpha = 0.55f))
                    )
                }
            }
        }

        if (cc.showBrightnessSlider) {
            BrightnessSlider(
                telemetry = telemetry,
                accentColor = accentColor,
                cornerRadiusDp = cfg.sliderCornerRadiusDp,
                onSetBrightnessSilent = onSetBrightnessSilent,
                onRequestBrightnessPermissionOrApply = onSetBrightnessWithPrompt,
                onOpenDisplaySettings = { onOpenSystemPanel("display") },
                onChangeFinished = onRefreshTelemetry
            )
        }

        if (cc.showVolumeSlider) {
            VolumeControl(
                telemetry = telemetry,
                accentColor = accentColor,
                cornerRadiusDp = cfg.sliderCornerRadiusDp,
                onSetVolume = onSetVolume,
                onOpenVolumePanel = onOpenVolumePanel
            )
        }

        if (cc.showMediaCluster && (mediaState.hasTrack || mediaState.isAudioActiveOnDevice)) {
            MediaNotificationCard(
                mediaState = mediaState,
                onTogglePlayPause = onTogglePlayPause,
                onNextTrack = onNextTrack,
                onPrevTrack = onPrevTrack,
                onSeekTrack = onSeekTrack,
                onOpenMediaOutput = onOpenVolumePanel,
                onOpenPlayerScreen = onOpenMusicPlayer,
                accentColor = accentColor,
                transparency = cfg.transparency,
                initiallyExpanded = false
            )
        }

        AnimatedVisibility(visible = showEditor) {
            ControlCenterInlineEditor(
                cfg = cfg,
                cc = cc,
                accentColor = accentColor,
                onUpdateConfig = onUpdateConfig,
                onUpdateControlCenter = onUpdateControlCenter,
                onToggleTileEnabled = onToggleTileEnabled,
                onToggleTileWide = onToggleTileWide,
                onMoveTile = onMoveTile
            )
        }
    }
}

@Composable
private fun ControlCenterInlineEditor(
    cfg: QuickSettingsConfig,
    cc: ControlCenterConfig,
    accentColor: Color,
    onUpdateConfig: ((QuickSettingsConfig) -> QuickSettingsConfig) -> Unit,
    onUpdateControlCenter: ((ControlCenterConfig) -> ControlCenterConfig) -> Unit,
    onToggleTileEnabled: (ControlCenterTileType) -> Unit,
    onToggleTileWide: (ControlCenterTileType) -> Unit,
    onMoveTile: (ControlCenterTileType, Boolean) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .oneUiGlassCard(
                shape = RoundedCornerShape(24.dp),
                surfaceColor = OneUiShadeTokens.PrimarySurface,
                transparency = 0.88f
            )
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text("Quick Settings Editor", style = MaterialTheme.typography.titleMedium, color = accentColor)
        Text(
            text = "Connectivity shortcuts stay pinned. Customize other tiles and their order; long-press a tile to open its Android settings.",
            style = MaterialTheme.typography.bodySmall,
            color = OneUiShadeTokens.SecondaryText
        )

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(IconShapeOption.CIRCLE, IconShapeOption.SQUIRCLE, IconShapeOption.ROUNDED_SQUARE).forEach { opt ->
                ObsidianFilterChip(
                    label = opt.displayName,
                    selected = cfg.tileShape == opt,
                    onClick = { onUpdateConfig { it.copy(tileShape = opt) } }
                )
            }
        }

        ObsidianToggleRow("Show Media Card", checked = cc.showMediaCluster, onCheckedChange = { c -> onUpdateControlCenter { it.copy(showMediaCluster = c) } })
        ObsidianToggleRow("Show Brightness Slider", checked = cc.showBrightnessSlider, onCheckedChange = { c -> onUpdateControlCenter { it.copy(showBrightnessSlider = c) } })
        ObsidianToggleRow("Show Volume Slider", checked = cc.showVolumeSlider, onCheckedChange = { c -> onUpdateControlCenter { it.copy(showVolumeSlider = c) } })
        ObsidianToggleRow("Show Tile Labels", checked = cfg.showLabels, onCheckedChange = { c -> onUpdateConfig { it.copy(showLabels = c) } })
        ObsidianSliderRow("Slider Corner Radius", cfg.sliderCornerRadiusDp, 14f..32f, { v -> onUpdateConfig { it.copy(sliderCornerRadiusDp = v) } }, { "${it.toInt()} dp" })
        ObsidianSliderRow("Glass Transparency", cfg.transparency, 0.35f..0.95f, { v -> onUpdateConfig { it.copy(transparency = v) } })

        Spacer(Modifier.height(4.dp))
        Text("Tiles & Order", style = MaterialTheme.typography.labelLarge, color = accentColor)

        val connectivityTypes = remember {
            setOf(
                ControlCenterTileType.WIFI,
                ControlCenterTileType.BLUETOOTH,
                ControlCenterTileType.MOBILE_DATA,
                ControlCenterTileType.AIRPLANE
            )
        }
        val allOrdered = remember(cc.tiles) {
            val present = cc.tiles.map { it.type }.toSet()
            (cc.tiles + ControlCenterConfig.defaultTiles().filter { it.type !in present })
                .filterNot { it.type in connectivityTypes }
        }
        allOrdered.forEach { spec ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.White.copy(alpha = 0.05f))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = spec.type.displayName,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (spec.enabled) OneUiShadeTokens.PrimaryText else OneUiShadeTokens.SecondaryText,
                    modifier = Modifier.weight(1f).clickable { onToggleTileEnabled(spec.type) }
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    ObsidianFilterChip(
                        label = if (spec.wideSpan) "2×1" else "1×1",
                        selected = spec.wideSpan,
                        onClick = { onToggleTileWide(spec.type) }
                    )
                    ObsidianFilterChip(
                        label = if (spec.enabled) "On" else "Off",
                        selected = spec.enabled,
                        onClick = { onToggleTileEnabled(spec.type) }
                    )
                    IconButton(onClick = { onMoveTile(spec.type, true) }, modifier = Modifier.size(30.dp)) {
                        Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move Up", tint = OneUiShadeTokens.PrimaryText, modifier = Modifier.size(16.dp))
                    }
                    IconButton(onClick = { onMoveTile(spec.type, false) }, modifier = Modifier.size(30.dp)) {
                        Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move Down", tint = OneUiShadeTokens.PrimaryText, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun AndroidRestrictionsDialog(
    onDismiss: () -> Unit,
    onOpenNotificationSettings: () -> Unit,
    onOpenWriteSettings: () -> Unit,
    onOpenDndSettings: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = OneUiShadeTokens.PrimarySurface,
        titleContentColor = OneUiShadeTokens.PrimaryText,
        textContentColor = OneUiShadeTokens.SecondaryText,
        title = { Text("Android System Permissions & Limits", fontWeight = FontWeight.SemiBold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Standard third-party launchers on Android 15 run cleanly within OS security boundaries:",
                    style = MaterialTheme.typography.bodySmall,
                    color = OneUiShadeTokens.PrimaryText
                )
                Text(
                    "• Direct control: Flashlight, Media Volume, Screen Brightness & Auto-Rotate (via Modify System Settings), Do Not Disturb (via DND Policy Access), Live Notifications & Media Sessions (via Notification Access).",
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    "• Official Settings / Panels: Wi-Fi, Mobile Data, Bluetooth, Airplane Mode, Location, Battery Saver, Dark Mode, Hotspot, and Screen Cast launch Android's official Quick Panels or Settings screens instead of faking toggles.",
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    "• OxygenOS Tip: Swiping from the top ~14dp edge keeps the native Android/OnePlus status shade accessible anytime.",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Got it", color = OneUiShadeTokens.AccentBlue) }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(onClick = onOpenNotificationSettings) { Text("Notif Access", color = OneUiShadeTokens.AccentBlue) }
                TextButton(onClick = onOpenWriteSettings) { Text("Brightness", color = OneUiShadeTokens.AccentBlue) }
                TextButton(onClick = onOpenDndSettings) { Text("DND", color = OneUiShadeTokens.AccentBlue) }
            }
        }
    )
}

internal fun paginateQuickSettingsTiles(
    tiles: List<ControlCenterTileSpec>,
    maxUnitsPerPage: Int = 8
): List<List<ControlCenterTileSpec>> {
    if (tiles.isEmpty()) return listOf(emptyList())
    val pages = mutableListOf<List<ControlCenterTileSpec>>()
    var current = mutableListOf<ControlCenterTileSpec>()
    var units = 0
    for (t in tiles) {
        val w = if (t.wideSpan) 2 else 1
        if (units + w > maxUnitsPerPage && current.isNotEmpty()) {
            pages.add(current.toList())
            current = mutableListOf()
            units = 0
        }
        current.add(t)
        units += w
    }
    if (current.isNotEmpty()) pages.add(current.toList())
    return pages
}

internal fun chunkQuickSettingsRows(tiles: List<ControlCenterTileSpec>): List<List<ControlCenterTileSpec>> {
    val rows = mutableListOf<List<ControlCenterTileSpec>>()
    var current = mutableListOf<ControlCenterTileSpec>()
    var units = 0
    for (t in tiles) {
        val w = if (t.wideSpan) 2 else 1
        if (units + w > 2 && current.isNotEmpty()) {
            rows.add(current.toList())
            current = mutableListOf()
            units = 0
        }
        current.add(t)
        units += w
    }
    if (current.isNotEmpty()) rows.add(current.toList())
    return rows
}

internal data class OneUiTileVisual(
    val icon: ImageVector,
    val active: Boolean,
    val status: String
)

internal fun resolveOneUiTileVisual(
    type: ControlCenterTileType,
    telemetry: SystemTelemetrySnapshot,
    focusRunning: Boolean,
    mediaState: MediaTrackState
): OneUiTileVisual = when (type) {
    ControlCenterTileType.WIFI -> OneUiTileVisual(Icons.Rounded.Wifi, telemetry.isWifiConnected, telemetry.wifiDetailLabel)
    ControlCenterTileType.MOBILE_DATA -> OneUiTileVisual(Icons.Rounded.CellTower, telemetry.isNetworkConnected && !telemetry.isWifiConnected, telemetry.mobileOperatorLabel)
    ControlCenterTileType.BLUETOOTH -> OneUiTileVisual(Icons.Rounded.Bluetooth, telemetry.isBluetoothOn, telemetry.bluetoothDetailLabel)
    ControlCenterTileType.AIRPLANE -> OneUiTileVisual(Icons.Rounded.AirplanemodeActive, telemetry.isAirplaneModeOn, if (telemetry.isAirplaneModeOn) "On" else "Off")
    ControlCenterTileType.FLASHLIGHT -> OneUiTileVisual(Icons.Rounded.FlashlightOn, telemetry.torchEnabled, if (telemetry.torchEnabled) "On" else "Off")
    ControlCenterTileType.LOCATION -> OneUiTileVisual(Icons.Rounded.LocationOn, telemetry.isLocationOn, if (telemetry.isLocationOn) "On" else "Off")
    ControlCenterTileType.AUTO_ROTATE -> OneUiTileVisual(Icons.Rounded.ScreenRotation, telemetry.isAutoRotateOn, if (telemetry.isAutoRotateOn) "Auto Rotate" else "Portrait")
    ControlCenterTileType.DND -> OneUiTileVisual(Icons.Rounded.DoNotDisturbOn, telemetry.isDndOn, if (telemetry.isDndOn) "Priority" else "Off")
    ControlCenterTileType.BATTERY_SAVER -> OneUiTileVisual(Icons.Rounded.BatteryChargingFull, telemetry.isBatterySaverOn, if (telemetry.isBatterySaverOn) "Active · ${telemetry.batteryPercent}%" else "${telemetry.batteryPercent}%")
    ControlCenterTileType.DARK_MODE -> OneUiTileVisual(Icons.Rounded.DarkMode, telemetry.isDarkModeOn, if (telemetry.isDarkModeOn) "Dark UI" else "Light UI")
    ControlCenterTileType.HOTSPOT -> OneUiTileVisual(Icons.Rounded.WifiTethering, false, "Settings")
    ControlCenterTileType.SCREEN_RECORD -> OneUiTileVisual(Icons.Rounded.Videocam, false, "Cast / Record")
    ControlCenterTileType.CALCULATOR -> OneUiTileVisual(Icons.Rounded.Calculate, false, "Utility")
    ControlCenterTileType.CAMERA -> OneUiTileVisual(Icons.Rounded.CameraAlt, false, "Camera")
    ControlCenterTileType.TIMER -> OneUiTileVisual(Icons.Rounded.Timer, false, "Clock & Timer")
    ControlCenterTileType.FOCUS -> OneUiTileVisual(Icons.Rounded.DoNotDisturbOn, focusRunning, if (focusRunning) "Active" else "Focus")
    ControlCenterTileType.MUSIC -> OneUiTileVisual(Icons.Rounded.MusicNote, mediaState.isPlaying, if (mediaState.isPlaying) "Playing" else "Player")
    ControlCenterTileType.NETWORK_INFO -> OneUiTileVisual(Icons.Rounded.NetworkCheck, telemetry.isNetworkConnected, telemetry.networkLabel)
}

private fun resolveTileHandlers(
    type: ControlCenterTileType,
    onToggleTorch: () -> Unit,
    onToggleAutoRotate: () -> Unit,
    onToggleDnd: () -> Unit,
    onToggleFocusTimer: () -> Unit,
    onOpenCamera: () -> Unit,
    onOpenMusicPlayer: () -> Unit,
    onOpenUtilities: (Int) -> Unit,
    onOpenSystemPanel: (String) -> Unit
): Pair<() -> Unit, () -> Unit> = when (type) {
    ControlCenterTileType.WIFI -> ({ onOpenSystemPanel("wifi") }) to ({ onOpenSystemPanel("wifi_settings") })
    ControlCenterTileType.MOBILE_DATA -> ({ onOpenSystemPanel("mobile_data") }) to ({ onOpenSystemPanel("mobile_settings") })
    ControlCenterTileType.BLUETOOTH -> ({ onOpenSystemPanel("bluetooth") }) to ({ onOpenSystemPanel("bluetooth") })
    ControlCenterTileType.AIRPLANE -> ({ onOpenSystemPanel("airplane") }) to ({ onOpenSystemPanel("airplane") })
    ControlCenterTileType.FLASHLIGHT -> onToggleTorch to onToggleTorch
    ControlCenterTileType.LOCATION -> ({ onOpenSystemPanel("location") }) to ({ onOpenSystemPanel("location") })
    ControlCenterTileType.AUTO_ROTATE -> onToggleAutoRotate to ({ onOpenSystemPanel("display") })
    ControlCenterTileType.DND -> onToggleDnd to ({ onOpenSystemPanel("dnd_access") })
    ControlCenterTileType.BATTERY_SAVER -> ({ onOpenSystemPanel("battery") }) to ({ onOpenSystemPanel("battery") })
    ControlCenterTileType.DARK_MODE -> ({ onOpenSystemPanel("display") }) to ({ onOpenSystemPanel("display") })
    ControlCenterTileType.HOTSPOT -> ({ onOpenSystemPanel("hotspot") }) to ({ onOpenSystemPanel("hotspot") })
    ControlCenterTileType.SCREEN_RECORD -> ({ onOpenSystemPanel("cast") }) to ({ onOpenSystemPanel("cast") })
    ControlCenterTileType.CALCULATOR -> ({ onOpenUtilities(0) }) to ({ onOpenUtilities(0) })
    ControlCenterTileType.CAMERA -> onOpenCamera to onOpenCamera
    ControlCenterTileType.TIMER -> ({ onOpenUtilities(1) }) to ({ onOpenSystemPanel("alarms") })
    ControlCenterTileType.FOCUS -> onToggleFocusTimer to onToggleFocusTimer
    ControlCenterTileType.MUSIC -> onOpenMusicPlayer to onOpenMusicPlayer
    ControlCenterTileType.NETWORK_INFO -> ({ onOpenUtilities(2) }) to ({ onOpenSystemPanel("internet") })
}
