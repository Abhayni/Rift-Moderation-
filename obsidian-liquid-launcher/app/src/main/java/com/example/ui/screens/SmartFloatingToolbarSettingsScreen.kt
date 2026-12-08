package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.model.SmartFloatingToolbarConfig
import com.example.core.model.SmartToolbarEdgePosition
import com.example.core.model.SmartToolbarShortcut
import com.example.ui.components.ObsidianFilterChip
import com.example.ui.components.ObsidianGlassSurface
import com.example.ui.components.ObsidianSliderRow
import com.example.ui.components.ObsidianToggleRow
import com.example.ui.theme.LocalObsidianAppearance
import com.example.ui.theme.toComposeColor

@Composable
fun SmartFloatingToolbarSettingsScreen(
    config: SmartFloatingToolbarConfig,
    overlayPermissionGranted: Boolean,
    onRequestOverlayPermission: () -> Unit,
    onUpdateConfig: ((SmartFloatingToolbarConfig) -> SmartFloatingToolbarConfig) -> Unit,
    onBack: () -> Unit
) {
    val appearance = LocalObsidianAppearance.current
    val accent = appearance.accentColorHex.toComposeColor()
    val primaryText = appearance.primaryTextColorHex.toComposeColor()
    val secondaryText = appearance.secondaryTextColorHex.toComposeColor()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 18.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("smart_toolbar_back")) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = primaryText)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text("Smart Floating Toolbar", style = MaterialTheme.typography.titleLarge, color = primaryText)
                Text("Your Obsidian shortcuts, available when you need them", style = MaterialTheme.typography.bodySmall, color = secondaryText)
            }
            IconButton(
                onClick = { onUpdateConfig { SmartFloatingToolbarConfig() } },
                modifier = Modifier.testTag("smart_toolbar_reset")
            ) {
                Icon(Icons.Rounded.Restore, contentDescription = "Reset toolbar settings", tint = accent)
            }
        }

        Column(
            modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ObsidianGlassSurface(modifier = Modifier.fillMaxWidth(), contentPadding = 14.dp) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ObsidianToggleRow(
                        title = "Enable floating handle",
                        subtitle = "Requires Android's explicit display-over-other-apps access",
                        checked = config.enabled,
                        onCheckedChange = { enabled ->
                            if (enabled && !overlayPermissionGranted) onRequestOverlayPermission()
                            else onUpdateConfig { it.copy(enabled = enabled) }
                        },
                        modifier = Modifier.testTag("smart_toolbar_enabled")
                    )
                    Text(
                        text = if (overlayPermissionGranted) {
                            "Overlay access granted. The handle is hidden while Obsidian is in the foreground."
                        } else {
                            "Overlay access is off. Your home-screen shortcuts continue to work without it."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = secondaryText
                    )
                    if (!overlayPermissionGranted) {
                        TextButton(
                            onClick = onRequestOverlayPermission,
                            modifier = Modifier.testTag("smart_toolbar_permission_button")
                        ) {
                            Text("Open overlay permission settings", color = accent)
                        }
                    }
                    Text(
                        "The handle is a small, non-modal window. Android may hide overlays on secure system surfaces.",
                        style = MaterialTheme.typography.bodySmall,
                        color = secondaryText
                    )
                }
            }

            ObsidianGlassSurface(modifier = Modifier.fillMaxWidth(), contentPadding = 14.dp) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Handle", style = MaterialTheme.typography.titleMedium, color = accent)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SmartToolbarEdgePosition.entries.forEach { position ->
                            ObsidianFilterChip(
                                label = position.displayName,
                                selected = config.edgePosition == position,
                                onClick = { onUpdateConfig { it.copy(edgePosition = position) } },
                                modifier = Modifier.testTag("smart_toolbar_edge_${position.name.lowercase()}")
                            )
                        }
                    }
                    ObsidianSliderRow(
                        label = "Handle size",
                        value = config.handleSizeDp,
                        valueRange = 32f..56f,
                        onValueChange = { size -> onUpdateConfig { it.copy(handleSizeDp = size) } },
                        valueFormatter = { "${it.toInt()} dp" }
                    )
                    ObsidianSliderRow(
                        label = "Glass transparency",
                        value = config.handleTransparency,
                        valueRange = 0.35f..0.92f,
                        onValueChange = { alpha -> onUpdateConfig { it.copy(handleTransparency = alpha) } }
                    )
                    ObsidianToggleRow(
                        title = "Auto-hide quick panel",
                        subtitle = "Collapse the panel when leaving the launcher",
                        checked = config.autoHide,
                        onCheckedChange = { enabled -> onUpdateConfig { it.copy(autoHide = enabled) } }
                    )
                    ObsidianToggleRow(
                        title = "Swipe inward on handle",
                        subtitle = "Also supports tap; the system status-bar edge is left untouched",
                        checked = config.swipeToReveal,
                        onCheckedChange = { enabled -> onUpdateConfig { it.copy(swipeToReveal = enabled) } }
                    )
                    ObsidianSliderRow(
                        label = "Animation intensity",
                        value = config.animationIntensity,
                        valueRange = 0f..1f,
                        onValueChange = { intensity -> onUpdateConfig { it.copy(animationIntensity = intensity) } }
                    )
                }
            }

            ObsidianGlassSurface(modifier = Modifier.fillMaxWidth(), contentPadding = 14.dp) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Quick actions", style = MaterialTheme.typography.titleMedium, color = accent)
                    Text(
                        "Choose actions and use the arrows to arrange them. The home-screen toolbar remains unchanged.",
                        style = MaterialTheme.typography.bodySmall,
                        color = secondaryText
                    )
                    Spacer(Modifier.height(2.dp))
                    SmartToolbarShortcut.entries.forEach { shortcut ->
                        val index = config.shortcutOrder.indexOf(shortcut)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            ObsidianToggleRow(
                                title = shortcut.displayName,
                                checked = index >= 0,
                                onCheckedChange = { checked ->
                                    val updated = config.shortcutOrder.toMutableList()
                                    if (checked && shortcut !in updated) updated.add(shortcut)
                                    if (!checked) updated.remove(shortcut)
                                    onUpdateConfig { it.copy(shortcutOrder = updated) }
                                },
                                modifier = Modifier.weight(1f).testTag("smart_toolbar_shortcut_${shortcut.name.lowercase()}")
                            )
                            if (index >= 0) {
                                IconButton(
                                    onClick = { moveShortcut(config, index, index - 1, onUpdateConfig) },
                                    enabled = index > 0
                                ) {
                                    Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move ${shortcut.displayName} up", tint = if (index > 0) accent else secondaryText)
                                }
                                IconButton(
                                    onClick = { moveShortcut(config, index, index + 1, onUpdateConfig) },
                                    enabled = index < config.shortcutOrder.lastIndex
                                ) {
                                    Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move ${shortcut.displayName} down", tint = if (index < config.shortcutOrder.lastIndex) accent else secondaryText)
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

private fun moveShortcut(
    config: SmartFloatingToolbarConfig,
    from: Int,
    to: Int,
    onUpdateConfig: ((SmartFloatingToolbarConfig) -> SmartFloatingToolbarConfig) -> Unit
) {
    if (to !in config.shortcutOrder.indices || from !in config.shortcutOrder.indices) return
    val updated = config.shortcutOrder.toMutableList()
    updated.add(to, updated.removeAt(from))
    onUpdateConfig { it.copy(shortcutOrder = updated) }
}
