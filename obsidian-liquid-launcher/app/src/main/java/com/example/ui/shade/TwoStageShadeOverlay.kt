package com.example.ui.shade

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.model.ControlCenterConfig
import com.example.core.model.ControlCenterTileType
import com.example.core.model.EcosystemThemeTokens
import com.example.core.model.ObsidianLauncherState
import com.example.core.model.QuickSettingsConfig
import com.example.core.model.ThemeDomain
import com.example.data.MediaTrackState
import com.example.data.SystemTelemetrySnapshot
import com.example.notifications.LiveSystemNotification
import com.example.notifications.NotificationMirrorHub
import com.example.ui.components.ObsidianActionPill
import com.example.ui.theme.toComposeColor

/**
 * Full Two-Stage Shade Overlay rendered over the Home Screen:
 * - Stage 1 (progress 0f -> 1f): Notification Shade (Clock header + compact 6-pill QS bar + Media card + grouped notifications)
 * - Stage 2 (progress 1f -> 2f): Expanded Samsung One UI 7 Quick Settings + Sliders + Pager + Inline Editor
 */
@Composable
fun TwoStageShadeOverlay(
    shadeController: ShadeAnimationController,
    state: ObsidianLauncherState,
    mediaState: MediaTrackState,
    telemetry: SystemTelemetrySnapshot,
    liveNotifications: List<LiveSystemNotification>,
    listenerConnected: Boolean,
    focusTimerRunning: Boolean,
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
    onDismissNotification: (String) -> Unit,
    onDismissAllNotifications: () -> Unit,
    onOpenNotification: (LiveSystemNotification) -> Unit,
    onTriggerNotificationAction: (String, Int, String?) -> Unit,
    onToggleFocusTimer: () -> Unit,
    onOpenCamera: () -> Unit,
    onOpenMusicPlayer: () -> Unit,
    onOpenUtilities: (Int) -> Unit,
    onUpdateQuickSettingsConfig: ((QuickSettingsConfig) -> QuickSettingsConfig) -> Unit,
    onUpdateControlCenter: ((ControlCenterConfig) -> ControlCenterConfig) -> Unit,
    onToggleTileEnabled: (ControlCenterTileType) -> Unit,
    onToggleTileWide: (ControlCenterTileType) -> Unit,
    onMoveTile: (ControlCenterTileType, Boolean) -> Unit,
    onOpenSystemPanel: (String) -> Unit,
    onRefreshTelemetry: () -> Unit,
    onOpenNotificationCompanion: () -> Unit,
    modifier: Modifier = Modifier
) {
    val progress = shadeController.progress.value
    if (progress <= 0.005f) return

    val context = LocalContext.current
    val domainAppearance = remember(state) {
        EcosystemThemeTokens.resolveAppearanceForDomain(state, ThemeDomain.CONTROL_CENTER)
    }
    val accentColor = remember(state.themeMode, domainAppearance.accentColorHex) {
        domainAppearance.accentColorHex.toComposeColor()
    }

    var showRestrictionsDialog by remember { mutableStateOf(false) }
    val notifCfg = state.notificationPanel
    val groups = remember(liveNotifications) { buildNotificationGroups(liveNotifications) }
    val listenerEnabled = remember(listenerConnected, liveNotifications.size) {
        NotificationMirrorHub.isListenerEnabled(context) || listenerConnected
    }

    BackHandler(enabled = shadeController.isVisible) {
        shadeController.close()
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .testTag("two_stage_shade_overlay")
    ) {
        val density = LocalDensity.current
        val stageHeightPx = with(density) { (maxHeight.toPx() * 0.45f).coerceAtLeast(240f) }
        val nestedScrollConn = remember(shadeController, stageHeightPx) {
            ShadeNestedScrollConnection(shadeController, stageHeightPx)
        }

        GlassBackground(
            wallpaper = state.wallpaper,
            shadeProgress = progress
        )

        val stage1Alpha = (progress.coerceIn(0f, 1f) * (1f - ((progress - 1.15f) * 2.2f).coerceIn(0f, 1f))).coerceIn(0f, 1f)
        val stage2Alpha = ((progress - 1.08f) * 1.45f).coerceIn(0f, 1f)
        val stage1TranslateY = (1f - progress.coerceIn(0f, 1f)) * (-stageHeightPx * 0.28f)
        val stage2TranslateY = (1f - (progress - 1f).coerceIn(0f, 1f)) * (stageHeightPx * 0.16f)

        // Stage 1: Notification Shade
        if (stage1Alpha > 0.02f) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        alpha = stage1Alpha
                        translationY = stage1TranslateY
                    }
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(horizontal = 18.dp)
                    .testTag("shade_stage1_notifications"),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                NotificationHeader(
                    telemetry = telemetry,
                    listenerConnected = listenerEnabled,
                    clockScale = notifCfg.textSizeScale,
                    accentColor = accentColor,
                    showBackButton = true,
                    onOpenSettings = { onOpenSystemPanel("settings") },
                    onOpenRestrictionsInfo = { showRestrictionsDialog = true },
                    onOpenCustomize = onOpenNotificationCompanion,
                    onBack = { shadeController.close() },
                    modifier = Modifier.padding(top = 6.dp)
                )

                CompactQuickSettingsStrip(
                    telemetry = telemetry,
                    accentColor = accentColor,
                    onToggleTorch = onToggleTorch,
                    onToggleAutoRotate = onToggleAutoRotate,
                    onToggleDnd = onToggleDnd,
                    onOpenSystemPanel = onOpenSystemPanel,
                    onRefreshTelemetry = onRefreshTelemetry
                )

                // Expand Stage 2 pill bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(50))
                        .clickable { shadeController.expandQuickSettings() }
                        .padding(vertical = 2.dp)
                        .testTag("shade_expand_qs_btn"),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = "Expand Quick Settings",
                        tint = OneUiShadeTokens.SecondaryText,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Quick Settings",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = OneUiShadeTokens.SecondaryText
                    )
                }

                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .nestedScroll(nestedScrollConn),
                    verticalArrangement = Arrangement.spacedBy(notifCfg.cardSpacingDp.dp),
                    contentPadding = PaddingValues(bottom = 8.dp)
                ) {
                    if (mediaState.hasTrack || mediaState.isAudioActiveOnDevice) {
                        item(key = "shade_media_item") {
                            MediaNotificationCard(
                                mediaState = mediaState,
                                onTogglePlayPause = onTogglePlayPause,
                                onNextTrack = onNextTrack,
                                onPrevTrack = onPrevTrack,
                                onSeekTrack = onSeekTrack,
                                onOpenMediaOutput = onOpenVolumePanel,
                                onOpenPlayerScreen = onOpenMusicPlayer,
                                accentColor = accentColor,
                                transparency = notifCfg.transparency
                            )
                        }
                    }

                    if (!listenerEnabled) {
                        item(key = "shade_notif_prompt") {
                            NotificationAccessPromptCard(
                                accentColor = accentColor,
                                onGrantClick = { NotificationMirrorHub.openNotificationListenerSettings(context) }
                            )
                        }
                    }

                    if (groups.isEmpty()) {
                        item(key = "shade_empty_notifs") {
                            EmptyNotificationsCard(listenerEnabled = listenerEnabled)
                        }
                    } else {
                        items(groups, key = { it.groupId }) { group ->
                            NotificationGroupCard(
                                group = group,
                                accentColor = accentColor,
                                transparency = notifCfg.transparency,
                                cornerRadiusDp = notifCfg.cornerRadiusDp,
                                textSizeScale = notifCfg.textSizeScale,
                                onOpenNotification = onOpenNotification,
                                onDismissNotification = onDismissNotification,
                                onTriggerAction = onTriggerNotificationAction
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ObsidianActionPill(
                        label = "Notification Settings",
                        onClick = onOpenNotificationCompanion
                    )
                    if (liveNotifications.any { it.isClearable }) {
                        ObsidianActionPill(
                            label = "Clear all",
                            onClick = onDismissAllNotifications,
                            modifier = Modifier.testTag("shade_clear_all_btn")
                        )
                    }
                }

                ShadeDragHandle(
                    shadeController = shadeController,
                    stageHeightPx = stageHeightPx
                )
            }
        }

        // Stage 2: Expanded Quick Settings Panel
        if (stage2Alpha > 0.02f) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        alpha = stage2Alpha
                        translationY = stage2TranslateY
                    }
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(horizontal = 18.dp)
                    .testTag("shade_stage2_quick_settings")
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .nestedScroll(nestedScrollConn)
                        .verticalScroll(rememberScrollState())
                        .testTag("shade_combined_scroll")
                        .padding(top = 6.dp, bottom = 10.dp)
                ) {
                    if (groups.isEmpty()) {
                        Text(
                            text = "Notifications",
                            color = OneUiShadeTokens.PrimaryText,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("shade_combined_notifications")
                        )
                        EmptyNotificationsCard(listenerEnabled = listenerEnabled)
                    } else {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("shade_combined_notifications"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Notifications",
                                color = OneUiShadeTokens.PrimaryText,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = liveNotifications.size.toString(),
                                color = OneUiShadeTokens.SecondaryText,
                                fontSize = 12.sp
                            )
                        }
                        NotificationGroupCard(
                            group = groups.first(),
                            accentColor = accentColor,
                            transparency = notifCfg.transparency,
                            cornerRadiusDp = notifCfg.cornerRadiusDp,
                            textSizeScale = notifCfg.textSizeScale,
                            onOpenNotification = onOpenNotification,
                            onDismissNotification = onDismissNotification,
                            onTriggerAction = onTriggerNotificationAction
                        )
                    }

                    QuickSettingsPanel(
                        state = state,
                        mediaState = mediaState,
                        telemetry = telemetry,
                        focusTimerRunning = focusTimerRunning,
                        accentColor = accentColor,
                        onToggleTorch = onToggleTorch,
                        onToggleAutoRotate = onToggleAutoRotate,
                        onToggleDnd = onToggleDnd,
                        onSetBrightnessSilent = onSetBrightnessSilent,
                        onSetBrightnessWithPrompt = onSetBrightnessWithPrompt,
                        onSetVolume = onSetVolume,
                        onOpenVolumePanel = onOpenVolumePanel,
                        onTogglePlayPause = onTogglePlayPause,
                        onNextTrack = onNextTrack,
                        onPrevTrack = onPrevTrack,
                        onSeekTrack = onSeekTrack,
                        onToggleFocusTimer = onToggleFocusTimer,
                        onOpenCamera = onOpenCamera,
                        onOpenMusicPlayer = onOpenMusicPlayer,
                        onOpenUtilities = onOpenUtilities,
                        onUpdateConfig = onUpdateQuickSettingsConfig,
                        onUpdateControlCenter = onUpdateControlCenter,
                        onToggleTileEnabled = onToggleTileEnabled,
                        onToggleTileWide = onToggleTileWide,
                        onMoveTile = onMoveTile,
                        onOpenSystemPanel = onOpenSystemPanel,
                        onRefreshTelemetry = onRefreshTelemetry,
                        onOpenRestrictionsInfo = { showRestrictionsDialog = true },
                        onBack = { shadeController.close() }
                    )

                    if (groups.size > 1) {
                        Text(
                            text = "More Notifications",
                            color = OneUiShadeTokens.PrimaryText,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp)
                                .testTag("shade_more_notifications")
                        )
                        groups.drop(1).forEach { group ->
                            NotificationGroupCard(
                                group = group,
                                accentColor = accentColor,
                                transparency = notifCfg.transparency,
                                cornerRadiusDp = notifCfg.cornerRadiusDp,
                                textSizeScale = notifCfg.textSizeScale,
                                onOpenNotification = onOpenNotification,
                                onDismissNotification = onDismissNotification,
                                onTriggerAction = onTriggerNotificationAction
                            )
                        }
                    }
                }

                ShadeDragHandle(
                    shadeController = shadeController,
                    stageHeightPx = stageHeightPx
                )
            }
        }
    }

    if (showRestrictionsDialog) {
        AndroidRestrictionsDialog(
            onDismiss = { showRestrictionsDialog = false },
            onOpenNotificationSettings = {
                showRestrictionsDialog = false
                NotificationMirrorHub.openNotificationListenerSettings(context)
            },
            onOpenWriteSettings = {
                showRestrictionsDialog = false
                onOpenSystemPanel("write_settings")
            },
            onOpenDndSettings = {
                showRestrictionsDialog = false
                onOpenSystemPanel("dnd_access")
            }
        )
    }
}

@Composable
private fun ShadeDragHandle(
    shadeController: ShadeAnimationController,
    stageHeightPx: Float
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(26.dp)
            .pointerInput(shadeController, stageHeightPx) {
                detectVerticalDragGestures(
                    onDragStart = { shadeController.beginDrag() },
                    onDragEnd = { shadeController.endDrag(-450f) },
                    onDragCancel = { shadeController.cancelDrag() },
                    onVerticalDrag = { change, dragAmount ->
                        change.consume()
                        shadeController.onDragDelta(dragAmount, stageHeightPx)
                    }
                )
            }
            .clickable { shadeController.collapseOneStep() }
            .testTag("shade_drag_handle"),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(width = 46.dp, height = 4.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.34f))
        )
    }
}
