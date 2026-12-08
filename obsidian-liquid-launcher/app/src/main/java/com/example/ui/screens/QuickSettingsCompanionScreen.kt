package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.core.model.ControlCenterConfig
import com.example.core.model.ControlCenterTileType
import com.example.core.model.EcosystemThemeTokens
import com.example.core.model.ObsidianLauncherState
import com.example.core.model.QuickSettingsConfig
import com.example.core.model.ThemeDomain
import com.example.core.model.ThemeMode
import com.example.data.MediaTrackState
import com.example.data.SystemTelemetrySnapshot
import com.example.notifications.NotificationMirrorHub
import com.example.ui.shade.AndroidRestrictionsDialog
import com.example.ui.shade.GlassBackground
import com.example.ui.shade.NotificationHeader
import com.example.ui.shade.OneUiShadeTokens
import com.example.ui.shade.QuickSettingsPanel
import com.example.ui.theme.toComposeColor

@Composable
fun QuickSettingsCompanionScreen(
    state: ObsidianLauncherState,
    mediaState: MediaTrackState,
    telemetry: SystemTelemetrySnapshot,
    focusTimerRunning: Boolean,
    onToggleTorch: () -> Unit,
    onToggleAutoRotate: () -> Unit,
    onToggleDnd: () -> Unit,
    onSetBrightness: (Float) -> Unit,
    onSetVolume: (Float) -> Unit,
    onTogglePlayPause: () -> Unit,
    onNextTrack: () -> Unit,
    onPrevTrack: () -> Unit,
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
    onBack: () -> Unit,
    onSetBrightnessSilent: (Float) -> Boolean = { false },
    onOpenVolumePanel: () -> Unit = {},
    onSeekTrack: (Float) -> Unit = {},
    onRefreshTelemetry: () -> Unit = {}
) {
    val context = LocalContext.current
    val domainAppearance = remember(state) {
        EcosystemThemeTokens.resolveAppearanceForDomain(state, ThemeDomain.CONTROL_CENTER)
    }
    val accent = remember(state.themeMode, domainAppearance.accentColorHex) {
        domainAppearance.accentColorHex.toComposeColor()
    }
    var showRestrictionsDialog by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize()) {
        GlassBackground(
            wallpaper = state.wallpaper,
            shadeProgress = 2f
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            NotificationHeader(
                telemetry = telemetry,
                listenerConnected = NotificationMirrorHub.isListenerEnabled(context),
                clockScale = 0.85f,
                accentColor = accent,
                showBackButton = false,
                onOpenSettings = { onOpenSystemPanel("settings") },
                onOpenRestrictionsInfo = { showRestrictionsDialog = true },
                onBack = onBack
            )

            QuickSettingsPanel(
                state = state,
                mediaState = mediaState,
                telemetry = telemetry,
                focusTimerRunning = focusTimerRunning,
                accentColor = accent,
                onToggleTorch = onToggleTorch,
                onToggleAutoRotate = onToggleAutoRotate,
                onToggleDnd = onToggleDnd,
                onSetBrightnessSilent = onSetBrightnessSilent,
                onSetBrightnessWithPrompt = onSetBrightness,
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
                onUpdateConfig = onUpdateConfig,
                onUpdateControlCenter = onUpdateControlCenter,
                onToggleTileEnabled = onToggleTileEnabled,
                onToggleTileWide = onToggleTileWide,
                onMoveTile = onMoveTile,
                onOpenSystemPanel = onOpenSystemPanel,
                onRefreshTelemetry = onRefreshTelemetry,
                onOpenRestrictionsInfo = { showRestrictionsDialog = true },
                onBack = onBack
            )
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
