package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.FontDownload
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.model.CustomMixConfig
import com.example.core.model.DefaultPresets
import com.example.core.model.DomainThemeChoice
import com.example.core.model.FontFamilyOption
import com.example.core.model.GlassSurfaceStyle
import com.example.core.model.GlassTargetSurface
import com.example.core.model.IconAppearanceMode
import com.example.core.model.MaterialPreset
import com.example.core.model.ObsidianLauncherState
import com.example.core.model.PerformanceProfile
import com.example.core.model.RefreshRateConfig
import com.example.core.model.ThemeDomain
import com.example.core.model.ThemeMode
import com.example.core.model.TypographyRoleConfig
import com.example.data.DisplayRefreshDiagnostics
import com.example.ui.components.ObsidianActionPill
import com.example.ui.components.ObsidianFilterChip
import com.example.ui.components.ObsidianGlassSurface
import com.example.ui.components.ObsidianHeaderBar
import com.example.ui.components.ObsidianSliderRow
import com.example.ui.components.ObsidianToggleRow
import com.example.ui.theme.toComposeColor
import com.example.ui.theme.toFontFamily
import java.util.Locale

@Composable
fun ThemeModeMixStudioScreen(
    state: ObsidianLauncherState,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetIosToneDark: (Boolean) -> Unit,
    onSetDynamicIslandEnabled: (Boolean) -> Unit,
    onUpdateCustomMix: ((CustomMixConfig) -> CustomMixConfig) -> Unit,
    onBack: () -> Unit
) {
    val a = state.appearance
    val accent = a.accentColorHex.toComposeColor()
    val primaryText = a.primaryTextColorHex.toComposeColor()
    val secondaryText = a.secondaryTextColorHex.toComposeColor()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(a.backgroundColorHex.toComposeColor())
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        ObsidianHeaderBar(
            title = "Ecosystem Theme Mode",
            subtitle = "Obsidian Liquid · iOS Inspired · Custom Mix",
            onBack = onBack
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ThemeMode.entries.forEach { mode ->
                val selected = state.themeMode == mode
                ObsidianGlassSurface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("theme_mode_card_${mode.name}"),
                    borderAlphaOverride = if (selected) 0.65f else a.borderAlpha,
                    surfaceColorOverride = if (selected) accent.copy(alpha = 0.14f) else null,
                    onClick = { onSetThemeMode(mode) }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(mode.displayName, style = MaterialTheme.typography.titleMedium, color = if (selected) accent else primaryText)
                            Text(mode.tagline, style = MaterialTheme.typography.bodyMedium, color = secondaryText)
                        }
                        if (selected) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = "Active Mode", tint = accent)
                        }
                    }
                }
            }

            ObsidianGlassSurface(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("iOS & Capsule Controls", style = MaterialTheme.typography.titleMedium, color = accent)
                    ObsidianToggleRow(
                        title = "Dynamic Island Pill",
                        subtitle = "Top morphing pill for calls, music, timers & alerts",
                        checked = state.dynamicIslandEnabled,
                        onCheckedChange = onSetDynamicIslandEnabled
                    )
                    ObsidianToggleRow(
                        title = "iOS Dark Glass Tone",
                        subtitle = if (state.iosToneDark) "Translucent iOS Dark Glass" else "Translucent iOS Light Frosted Glass",
                        checked = state.iosToneDark,
                        onCheckedChange = onSetIosToneDark
                    )
                }
            }

            ObsidianGlassSurface(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                        Text("Custom Mix (Per-Component Style)", style = MaterialTheme.typography.titleMedium, color = accent)
                    }
                    Text(
                        "Pick Obsidian Liquid, iOS Dark Glass, or iOS Light Glass per area when Custom Mix mode is active.",
                        style = MaterialTheme.typography.bodySmall,
                        color = secondaryText
                    )

                    val mix = state.customMix
                    MixDomainRow("Home & Dock", mix.home, accent, primaryText) { c -> onUpdateCustomMix { it.copy(home = c) } }
                    MixDomainRow("Widgets", mix.widgets, accent, primaryText) { c -> onUpdateCustomMix { it.copy(widgets = c) } }
                    MixDomainRow("Control Center", mix.controlCenter, accent, primaryText) { c -> onUpdateCustomMix { it.copy(controlCenter = c) } }
                    MixDomainRow("Notifications", mix.notifications, accent, primaryText) { c -> onUpdateCustomMix { it.copy(notifications = c) } }
                    MixDomainRow("Lock Screen", mix.lockScreen, accent, primaryText) { c -> onUpdateCustomMix { it.copy(lockScreen = c) } }
                    MixDomainRow("Phone & Calling", mix.phoneUi, accent, primaryText) { c -> onUpdateCustomMix { it.copy(phoneUi = c) } }
                    MixDomainRow("App Drawer", mix.appDrawer, accent, primaryText) { c -> onUpdateCustomMix { it.copy(appDrawer = c) } }
                }
            }
            Spacer(Modifier.height(18.dp))
        }
    }
}

@Composable
private fun MixDomainRow(
    title: String,
    current: DomainThemeChoice,
    accent: Color,
    primaryText: Color,
    onSelect: (DomainThemeChoice) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(title, style = MaterialTheme.typography.labelLarge, color = primaryText)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            DomainThemeChoice.entries.forEach { choice ->
                ObsidianFilterChip(
                    label = choice.displayName,
                    selected = current == choice,
                    onClick = { onSelect(choice) }
                )
            }
        }
    }
}

@Composable
fun GlassMaterialStudioScreen(
    state: ObsidianLauncherState,
    onUpdateGlassTarget: (GlassTargetSurface, (GlassSurfaceStyle) -> GlassSurfaceStyle) -> Unit,
    onResetGlassMaterials: () -> Unit,
    onBack: () -> Unit
) {
    val a = state.appearance
    val accent = a.accentColorHex.toComposeColor()
    val primaryText = a.primaryTextColorHex.toComposeColor()
    val secondaryText = a.secondaryTextColorHex.toComposeColor()

    var selectedTarget by remember { mutableStateOf(GlassTargetSurface.WIDGETS) }
    val style = state.glassMaterials.styleFor(selectedTarget)
    val tintSwatches = listOf(0xFF000000L, 0xFF08090BL, 0xFF101113L, 0xFF1A1B1EL, 0xFF26282CL)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(a.backgroundColorHex.toComposeColor())
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        ObsidianHeaderBar(
            title = "Glass Material Studio",
            subtitle = "Per-Surface Refraction & Translucency",
            onBack = onBack,
            trailing = {
                TextButton(onClick = onResetGlassMaterials) {
                    Text("Reset", color = accent)
                }
            }
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Target Surface Selector
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                GlassTargetSurface.entries.forEach { target ->
                    ObsidianFilterChip(
                        label = target.displayName,
                        selected = selectedTarget == target,
                        onClick = { selectedTarget = target },
                        modifier = Modifier.testTag("glass_target_${target.name}")
                    )
                }
            }

            // Live Surface Preview
            ObsidianGlassSurface(
                modifier = Modifier.fillMaxWidth().testTag("glass_studio_preview"),
                glassTarget = selectedTarget
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Rounded.BlurOn, contentDescription = null, tint = accent)
                    Column {
                        Text("${selectedTarget.displayName} Live Surface", style = MaterialTheme.typography.titleMedium, color = primaryText)
                        Text(
                            if (style.useGlobal) "Using Global Appearance (${a.materialPreset.displayName})"
                            else "Custom: ${style.preset.displayName} · ${(style.transparency * 100).toInt()}% alpha · ${style.cornerRadiusDp.toInt()}dp",
                            style = MaterialTheme.typography.bodySmall,
                            color = secondaryText
                        )
                    }
                }
            }

            ObsidianGlassSurface(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ObsidianToggleRow(
                        title = "Inherit Global Theme Material",
                        subtitle = "Disable to customize ${selectedTarget.displayName} independently",
                        checked = style.useGlobal,
                        onCheckedChange = { c ->
                            onUpdateGlassTarget(selectedTarget) { it.copy(useGlobal = c) }
                        }
                    )

                    Text("Material Preset", style = MaterialTheme.typography.labelLarge, color = accent)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        MaterialPreset.entries.forEach { preset ->
                            ObsidianFilterChip(
                                label = preset.displayName,
                                selected = style.preset == preset,
                                onClick = {
                                    val (t, b, br) = DefaultPresets.presetDefaults(preset)
                                    onUpdateGlassTarget(selectedTarget) {
                                        it.copy(useGlobal = false, preset = preset, transparency = t, blurIntensity = b, borderAlpha = br)
                                    }
                                }
                            )
                        }
                    }

                    ObsidianSliderRow(
                        label = "Surface Transparency",
                        value = style.transparency,
                        valueRange = 0.10f..0.95f,
                        onValueChange = { v -> onUpdateGlassTarget(selectedTarget) { it.copy(useGlobal = false, transparency = v) } }
                    )
                    ObsidianSliderRow(
                        label = "Blur Strength",
                        value = style.blurIntensity,
                        valueRange = 0f..1f,
                        onValueChange = { v -> onUpdateGlassTarget(selectedTarget) { it.copy(useGlobal = false, blurIntensity = v) } }
                    )
                    ObsidianSliderRow(
                        label = "Border Alpha",
                        value = style.borderAlpha,
                        valueRange = 0f..0.60f,
                        onValueChange = { v -> onUpdateGlassTarget(selectedTarget) { it.copy(useGlobal = false, borderAlpha = v) } }
                    )
                    ObsidianSliderRow(
                        label = "Corner Radius",
                        value = style.cornerRadiusDp,
                        valueRange = 8f..36f,
                        onValueChange = { v -> onUpdateGlassTarget(selectedTarget) { it.copy(useGlobal = false, cornerRadiusDp = v) } },
                        valueFormatter = { "${it.toInt()} dp" }
                    )
                    ObsidianSliderRow(
                        label = "Specular Reflection",
                        value = style.reflectionIntensity,
                        valueRange = 0f..1f,
                        onValueChange = { v -> onUpdateGlassTarget(selectedTarget) { it.copy(useGlobal = false, reflectionIntensity = v) } }
                    )

                    Text("Surface Tint", style = MaterialTheme.typography.labelLarge, color = accent)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        tintSwatches.forEach { hex ->
                            val active = style.tintHex == hex && !style.useGlobal
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(hex.toComposeColor())
                                    .border(if (active) 2.5.dp else 1.dp, if (active) accent else Color.White.copy(alpha = 0.25f), CircleShape)
                                    .clickable {
                                        onUpdateGlassTarget(selectedTarget) { it.copy(useGlobal = false, tintHex = hex) }
                                    }
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(18.dp))
        }
    }
}

@Composable
fun TypographyIconRolesScreen(
    state: ObsidianLauncherState,
    onUpdateTypographyRoles: ((TypographyRoleConfig) -> TypographyRoleConfig) -> Unit,
    onBack: () -> Unit
) {
    val a = state.appearance
    val roles = state.typographyRoles
    val accent = a.accentColorHex.toComposeColor()
    val primaryText = a.primaryTextColorHex.toComposeColor()
    val secondaryText = a.secondaryTextColorHex.toComposeColor()
    val tintSwatches = listOf(0xFFFFFFFFL, 0xFFE8E8E8L, 0xFFC8C8C8L, 0xFFA0A0A0L, 0xFF707070L)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(a.backgroundColorHex.toComposeColor())
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        ObsidianHeaderBar(
            title = "Fonts & Icon Roles",
            subtitle = "Clock, App Labels, Widgets & Icon Modes",
            onBack = onBack,
            trailing = {
                TextButton(onClick = { onUpdateTypographyRoles { TypographyRoleConfig() } }) {
                    Text("Reset", color = accent)
                }
            }
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ObsidianGlassSurface(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.FontDownload, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                        Text("Live Typography Role Sample", style = MaterialTheme.typography.titleMedium, color = accent)
                    }
                    Text(
                        text = "09:41",
                        fontFamily = roles.clockFont.toFontFamily(),
                        fontSize = 40.sp,
                        fontWeight = FontWeight.Light,
                        color = primaryText
                    )
                    Text(
                        text = "Widget Header · 24°C Partly Cloudy",
                        fontFamily = roles.widgetFont.toFontFamily(),
                        style = MaterialTheme.typography.titleSmall,
                        color = primaryText
                    )
                    Text(
                        text = "App Icon Label · Messages & Phone",
                        fontFamily = roles.appLabelFont.toFontFamily(),
                        style = MaterialTheme.typography.labelLarge,
                        color = secondaryText
                    )
                }
            }

            RoleFontPickerCard("Clock Numerals Font", roles.clockFont, accent, primaryText) { f ->
                onUpdateTypographyRoles { it.copy(clockFont = f) }
            }
            RoleFontPickerCard("Home & Drawer App Labels", roles.appLabelFont, accent, primaryText) { f ->
                onUpdateTypographyRoles { it.copy(appLabelFont = f) }
            }
            RoleFontPickerCard("Widget Ecosystem Font", roles.widgetFont, accent, primaryText) { f ->
                onUpdateTypographyRoles { it.copy(widgetFont = f) }
            }
            RoleFontPickerCard("System UI & Studio Font", roles.systemUiFont, accent, primaryText) { f ->
                onUpdateTypographyRoles { it.copy(systemUiFont = f) }
            }

            ObsidianGlassSurface(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Icon Appearance Mode", style = MaterialTheme.typography.titleMedium, color = accent)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        IconAppearanceMode.entries.forEach { mode ->
                            ObsidianFilterChip(
                                label = mode.displayName,
                                selected = roles.iconAppearance == mode,
                                onClick = { onUpdateTypographyRoles { it.copy(iconAppearance = mode) } },
                                modifier = Modifier.testTag("icon_mode_${mode.name}")
                            )
                        }
                    }
                    if (roles.iconAppearance == IconAppearanceMode.TINTED || roles.iconAppearance == IconAppearanceMode.MONOCHROME) {
                        Text("Icon Tint Color", style = MaterialTheme.typography.labelLarge, color = secondaryText)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            tintSwatches.forEach { hex ->
                                val active = roles.iconTintHex == hex
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(hex.toComposeColor())
                                        .border(if (active) 2.5.dp else 1.dp, Color.White.copy(alpha = 0.35f), CircleShape)
                                        .clickable { onUpdateTypographyRoles { it.copy(iconTintHex = hex) } }
                                )
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(18.dp))
        }
    }
}

@Composable
private fun RoleFontPickerCard(
    title: String,
    current: FontFamilyOption,
    accent: Color,
    primaryText: Color,
    onSelect: (FontFamilyOption) -> Unit
) {
    ObsidianGlassSurface(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = accent)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FontFamilyOption.entries.forEach { opt ->
                    ObsidianFilterChip(
                        label = opt.displayName,
                        selected = current == opt,
                        onClick = { onSelect(opt) }
                    )
                }
            }
        }
    }
}

@Composable
fun DisplayRefreshStudioScreen(
    state: ObsidianLauncherState,
    diagnostics: DisplayRefreshDiagnostics,
    onApplyRefreshRate: (Int, Int?) -> Unit,
    onUpdateRefreshConfig: ((RefreshRateConfig) -> RefreshRateConfig) -> Unit,
    onOpenDisplaySettings: () -> Unit,
    onBack: () -> Unit
) {
    val a = state.appearance
    val cfg = state.refreshRate
    val accent = a.accentColorHex.toComposeColor()
    val primaryText = a.primaryTextColorHex.toComposeColor()
    val secondaryText = a.secondaryTextColorHex.toComposeColor()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(a.backgroundColorHex.toComposeColor())
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        ObsidianHeaderBar(
            title = "Display & Refresh Rate",
            subtitle = "60 / 90 / 120Hz Panel Modes & Motion Pacing",
            onBack = onBack
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ObsidianGlassSurface(modifier = Modifier.fillMaxWidth().testTag("refresh_live_card")) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Speed, contentDescription = null, tint = accent)
                        Text("Real-Time Panel Telemetry", style = MaterialTheme.typography.titleMedium, color = accent)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column {
                            Text("${diagnostics.activeHz.toInt()} Hz", fontSize = 30.sp, fontWeight = FontWeight.Light, color = primaryText)
                            Text("Active Mode", style = MaterialTheme.typography.labelSmall, color = secondaryText)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                "${String.format(Locale.US, "%.1f", diagnostics.measuredFps)} FPS",
                                fontSize = 30.sp,
                                fontWeight = FontWeight.Light,
                                color = accent
                            )
                            Text("Frame time: ${String.format(Locale.US, "%.1f", diagnostics.avgFrameTimeMs)} ms", style = MaterialTheme.typography.labelSmall, color = secondaryText)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(60, 90, 120).forEach { hz ->
                            ObsidianFilterChip(
                                label = "${hz}Hz",
                                selected = cfg.requestedHz == hz,
                                onClick = { onApplyRefreshRate(hz, null) },
                                modifier = Modifier.testTag("refresh_hz_$hz")
                            )
                        }
                    }
                }
            }

            ObsidianGlassSurface(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Performance & Motion Profile", style = MaterialTheme.typography.titleMedium, color = accent)
                    PerformanceProfile.entries.forEach { profile ->
                        val selected = cfg.performanceProfile == profile
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (selected) accent.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.05f))
                                .border(0.8.dp, if (selected) accent else Color.White.copy(alpha = 0.10f), RoundedCornerShape(14.dp))
                                .clickable {
                                    onUpdateRefreshConfig { it.copy(performanceProfile = profile) }
                                    onApplyRefreshRate(profile.preferredHzHint, null)
                                }
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(profile.displayName, style = MaterialTheme.typography.titleSmall, color = primaryText)
                                Text(profile.tagline, style = MaterialTheme.typography.bodySmall, color = secondaryText)
                            }
                            Text("${profile.preferredHzHint}Hz", style = MaterialTheme.typography.labelLarge, color = accent)
                        }
                    }

                    ObsidianToggleRow(
                        title = "Live FPS & Hz Diagnostics Bar",
                        subtitle = "Show floating Choreographer FPS readout across screens",
                        checked = cfg.showFpsDiagnosticsBar,
                        onCheckedChange = { c -> onUpdateRefreshConfig { it.copy(showFpsDiagnosticsBar = c) } }
                    )
                }
            }

            if (diagnostics.supportedModes.isNotEmpty()) {
                ObsidianGlassSurface(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Hardware Display Modes (${diagnostics.supportedModes.size})", style = MaterialTheme.typography.titleMedium, color = accent)
                        diagnostics.supportedModes.forEach { mode ->
                            val selected = cfg.selectedDisplayModeId == mode.modeId
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (selected) accent.copy(alpha = 0.15f) else Color.White.copy(alpha = 0.05f))
                                    .clickable { onApplyRefreshRate(mode.roundedHz, mode.modeId) }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("${mode.widthPx} × ${mode.heightPx}", style = MaterialTheme.typography.bodyMedium, color = primaryText)
                                Text("${mode.roundedHz} Hz", style = MaterialTheme.typography.labelLarge, color = accent)
                            }
                        }
                    }
                }
            }

            ObsidianActionPill(
                label = "Open Android Display Settings",
                icon = Icons.Rounded.Refresh,
                onClick = onOpenDisplaySettings,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(18.dp))
        }
    }
}
