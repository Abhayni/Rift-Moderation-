package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.model.EcosystemThemeTokens
import com.example.core.model.MaterialPreset
import com.example.core.model.NotificationPanelConfig
import com.example.core.model.ObsidianLauncherState
import com.example.core.model.ThemeDomain
import com.example.core.model.ThemeMode
import com.example.data.MediaTrackState
import com.example.data.SystemTelemetrySnapshot
import com.example.data.db.NotificationHistoryEntity
import com.example.notifications.LiveSystemNotification
import com.example.notifications.NotificationMirrorHub
import com.example.ui.components.ObsidianActionPill
import com.example.ui.components.ObsidianFilterChip
import com.example.ui.components.ObsidianSliderRow
import com.example.ui.shade.AndroidRestrictionsDialog
import com.example.ui.shade.CompactQuickSettingsStrip
import com.example.ui.shade.EmptyNotificationsCard
import com.example.ui.shade.GlassBackground
import com.example.ui.shade.MediaNotificationCard
import com.example.ui.shade.NotificationAccessPromptCard
import com.example.ui.shade.NotificationGroupCard
import com.example.ui.shade.NotificationHeader
import com.example.ui.shade.OneUiShadeTokens
import com.example.ui.shade.buildNotificationGroups
import com.example.ui.shade.oneUiGlassCard
import com.example.ui.theme.toComposeColor
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun NotificationCompanionScreen(
    state: ObsidianLauncherState,
    mediaState: MediaTrackState,
    telemetry: SystemTelemetrySnapshot,
    liveNotifications: List<LiveSystemNotification>,
    notificationHistory: List<NotificationHistoryEntity>,
    listenerConnected: Boolean,
    onToggleTorch: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNextTrack: () -> Unit,
    onPrevTrack: () -> Unit,
    onSeekTrack: (Float) -> Unit,
    onDismissNotification: (String) -> Unit,
    onDismissAllNotifications: () -> Unit,
    onOpenNotification: (LiveSystemNotification) -> Unit,
    onClearHistory: () -> Unit,
    onUpdateConfig: ((NotificationPanelConfig) -> NotificationPanelConfig) -> Unit,
    onOpenSystemPanel: (String) -> Unit,
    onBack: () -> Unit,
    onTriggerNotificationAction: (String, Int, String?) -> Unit = { _, _, _ -> },
    onToggleAutoRotate: () -> Unit = {},
    onToggleDnd: () -> Unit = {},
    onOpenVolumePanel: () -> Unit = {},
    onOpenMusicPlayer: () -> Unit = {},
    onRefreshTelemetry: () -> Unit = {}
) {
    val cfg = state.notificationPanel
    val domainAppearance = remember(state) {
        EcosystemThemeTokens.resolveAppearanceForDomain(state, ThemeDomain.NOTIFICATIONS)
    }
    val accent = remember(state.themeMode, domainAppearance.accentColorHex) {
        domainAppearance.accentColorHex.toComposeColor()
    }
    val context = LocalContext.current

    var showCustomizer by remember { mutableStateOf(false) }
    var showRestrictionsDialog by remember { mutableStateOf(false) }
    var activeTab by remember { mutableIntStateOf(0) } // 0 = Live Shade, 1 = History

    val listenerEnabledInSettings = remember(listenerConnected, liveNotifications.size) {
        NotificationMirrorHub.isListenerEnabled(context) || listenerConnected
    }
    val groups = remember(liveNotifications) { buildNotificationGroups(liveNotifications) }

    Box(modifier = Modifier.fillMaxSize()) {
        GlassBackground(
            wallpaper = state.wallpaper,
            shadeProgress = 1f,
            maxBlurDp = (cfg.blurIntensity * 30f).coerceIn(8f, 32f)
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 18.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            NotificationHeader(
                telemetry = telemetry,
                listenerConnected = listenerEnabledInSettings,
                clockScale = cfg.textSizeScale,
                accentColor = accent,
                showBackButton = true,
                onOpenSettings = { onOpenSystemPanel("settings") },
                onOpenRestrictionsInfo = { showRestrictionsDialog = true },
                onOpenCustomize = { showCustomizer = !showCustomizer },
                onBack = onBack
            )

            CompactQuickSettingsStrip(
                telemetry = telemetry,
                accentColor = accent,
                onToggleTorch = onToggleTorch,
                onToggleAutoRotate = onToggleAutoRotate,
                onToggleDnd = onToggleDnd,
                onOpenSystemPanel = onOpenSystemPanel,
                onRefreshTelemetry = onRefreshTelemetry
            )

            MediaNotificationCard(
                mediaState = mediaState,
                onTogglePlayPause = onTogglePlayPause,
                onNextTrack = onNextTrack,
                onPrevTrack = onPrevTrack,
                onSeekTrack = onSeekTrack,
                onOpenMediaOutput = onOpenVolumePanel,
                onOpenPlayerScreen = onOpenMusicPlayer,
                accentColor = accent,
                transparency = cfg.transparency,
                initiallyExpanded = mediaState.hasTrack
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ObsidianFilterChip(
                    label = "Live (${liveNotifications.size})",
                    selected = activeTab == 0,
                    onClick = { activeTab = 0 }
                )
                ObsidianFilterChip(
                    label = "History (${notificationHistory.size})",
                    selected = activeTab == 1,
                    onClick = { activeTab = 1 }
                )
            }

            if (!listenerEnabledInSettings && activeTab == 0) {
                NotificationAccessPromptCard(
                    accentColor = accent,
                    onGrantClick = { NotificationMirrorHub.openNotificationListenerSettings(context) }
                )
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(cfg.cardSpacingDp.dp),
                contentPadding = PaddingValues(bottom = 6.dp)
            ) {
                if (activeTab == 0) {
                    if (groups.isEmpty()) {
                        item(key = "notif_empty") {
                            EmptyNotificationsCard(listenerEnabled = listenerEnabledInSettings)
                        }
                    } else {
                        items(groups, key = { it.groupId }) { group ->
                            NotificationGroupCard(
                                group = group,
                                accentColor = accent,
                                transparency = cfg.transparency,
                                cornerRadiusDp = cfg.cornerRadiusDp,
                                textSizeScale = cfg.textSizeScale,
                                onOpenNotification = onOpenNotification,
                                onDismissNotification = onDismissNotification,
                                onTriggerAction = onTriggerNotificationAction
                            )
                        }
                    }
                } else {
                    if (notificationHistory.isEmpty()) {
                        item(key = "notif_hist_empty") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .oneUiGlassCard(
                                        shape = RoundedCornerShape(cfg.cornerRadiusDp.dp),
                                        surfaceColor = OneUiShadeTokens.PrimarySurface,
                                        transparency = 0.72f
                                    )
                                    .padding(16.dp)
                            ) {
                                Text(
                                    text = "No recorded notification history yet.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = OneUiShadeTokens.SecondaryText
                                )
                            }
                        }
                    } else {
                        items(notificationHistory, key = { it.id }) { hist ->
                            val timeLabel = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(hist.postTimeMs))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .oneUiGlassCard(
                                        shape = RoundedCornerShape(cfg.cornerRadiusDp.dp),
                                        surfaceColor = OneUiShadeTokens.PrimarySurface,
                                        transparency = cfg.transparency
                                    )
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.History, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${hist.appLabel} · ${hist.title}",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = OneUiShadeTokens.PrimaryText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (hist.body.isNotBlank()) {
                                        Text(
                                            text = hist.body,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = OneUiShadeTokens.SecondaryText,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Text(
                                    text = timeLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = OneUiShadeTokens.SecondaryText
                                )
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!listenerEnabledInSettings) {
                    ObsidianActionPill(
                        label = "Notification Access",
                        onClick = { NotificationMirrorHub.openNotificationListenerSettings(context) }
                    )
                } else {
                    Spacer(Modifier.width(1.dp))
                }
                ObsidianActionPill(
                    label = if (activeTab == 0) "Clear all" else "Clear history",
                    onClick = {
                        if (activeTab == 0) onDismissAllNotifications() else onClearHistory()
                    },
                    modifier = Modifier.testTag("notif_clear_all_btn")
                )
            }

            AnimatedVisibility(visible = showCustomizer) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .oneUiGlassCard(
                            shape = RoundedCornerShape(22.dp),
                            surfaceColor = OneUiShadeTokens.PrimarySurface,
                            transparency = 0.88f
                        )
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text("Notification Shade Style", style = MaterialTheme.typography.titleMedium, color = accent)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(MaterialPreset.SMOKY_GLASS, MaterialPreset.FROSTED_GLASS, MaterialPreset.MATTE_BLACK).forEach { preset ->
                            ObsidianFilterChip(
                                label = preset.displayName.substringBefore(" "),
                                selected = cfg.cardStyle == preset,
                                onClick = { onUpdateConfig { it.copy(cardStyle = preset) } }
                            )
                        }
                    }
                    ObsidianSliderRow("Blur", cfg.blurIntensity, 0f..1f, { v -> onUpdateConfig { it.copy(blurIntensity = v) } })
                    ObsidianSliderRow("Transparency", cfg.transparency, 0.35f..0.95f, { v -> onUpdateConfig { it.copy(transparency = v) } })
                    ObsidianSliderRow("Corner Radius", cfg.cornerRadiusDp, 10f..30f, { v -> onUpdateConfig { it.copy(cornerRadiusDp = v) } }, { "${it.toInt()} dp" })
                    ObsidianSliderRow("Card Spacing", cfg.cardSpacingDp, 4f..22f, { v -> onUpdateConfig { it.copy(cardSpacingDp = v) } }, { "${it.toInt()} dp" })
                    ObsidianSliderRow("Text Scale", cfg.textSizeScale, 0.8f..1.25f, { v -> onUpdateConfig { it.copy(textSizeScale = v) } })
                }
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
