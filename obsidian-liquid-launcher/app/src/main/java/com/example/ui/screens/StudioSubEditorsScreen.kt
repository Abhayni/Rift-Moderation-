package com.example.ui.screens

import android.Manifest
import android.app.role.RoleManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.core.model.AppDrawerConfig
import com.example.core.model.BackupSection
import com.example.core.model.ContentAlignmentOption
import com.example.core.model.FontFamilyOption
import com.example.core.model.GestureAction
import com.example.core.model.GestureConfig
import com.example.core.model.GlobalAppearanceConfig
import com.example.core.model.HomeScreenConfig
import com.example.core.model.IconShapeOption
import com.example.core.model.MaterialPreset
import com.example.core.model.ObsidianLauncherState
import com.example.core.model.ThemeProfile
import com.example.data.CityCoordinatePreset
import com.example.data.IconPackInfo
import com.example.data.IconPackRepository
import com.example.data.InstalledApp
import com.example.data.SystemTelemetrySnapshot
import com.example.data.db.AppIconOverrideEntity
import com.example.ui.components.DefaultLauncherStatusCard
import com.example.ui.components.ObsidianActionPill
import com.example.ui.components.ObsidianFilterChip
import com.example.ui.components.ObsidianGlassSurface
import com.example.ui.components.ObsidianHeaderBar
import com.example.ui.components.ObsidianSliderRow
import com.example.ui.components.ObsidianToggleRow
import com.example.ui.components.toComposeShape
import com.example.ui.theme.toComposeColor
import kotlin.math.roundToInt

@Composable
fun ThemeStudioScreen(
    state: ObsidianLauncherState,
    onSelectTheme: (String) -> Unit,
    onSaveCustomTheme: (String) -> Unit,
    onDuplicateTheme: (ThemeProfile) -> Unit,
    onRenameTheme: (String, String) -> Unit,
    onDeleteTheme: (String) -> Unit,
    onResetTheme: () -> Unit,
    onOpenBackup: () -> Unit,
    onBack: () -> Unit
) {
    val appearance = state.appearance
    val accent = appearance.accentColorHex.toComposeColor()
    val primaryText = appearance.primaryTextColorHex.toComposeColor()
    val secondaryText = appearance.secondaryTextColorHex.toComposeColor()

    var showSaveDialog by remember { mutableStateOf(false) }
    var themeToRename by remember { mutableStateOf<ThemeProfile?>(null) }
    var textInput by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(appearance.backgroundColorHex.toComposeColor())
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        ObsidianHeaderBar(
            title = "Theme Studio",
            subtitle = "Themes & Styles",
            onBack = onBack,
            trailing = {
                ObsidianActionPill(
                    label = "Save New",
                    icon = Icons.Rounded.Add,
                    filledAccent = true,
                    onClick = {
                        textInput = "Custom Obsidian"
                        showSaveDialog = true
                    },
                    modifier = Modifier.testTag("theme_save_new_btn")
                )
            }
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Live Theme Card Preview + Quick Mode Switcher
            ObsidianGlassSurface(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Live Surface Preview", style = MaterialTheme.typography.titleMedium, color = accent)
                    Text(
                        "Primary typography and spacing update across all 10 launcher screens without losing widgets.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = primaryText
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ObsidianFilterChip(
                            label = "Obsidian Liquid",
                            selected = state.activeThemeId == "obsidian_original",
                            onClick = { onSelectTheme("obsidian_original") }
                        )
                        ObsidianFilterChip(
                            label = "iOS-Inspired Glass",
                            selected = state.activeThemeId == "charcoal_glass",
                            onClick = { onSelectTheme("charcoal_glass") }
                        )
                        ObsidianFilterChip(
                            label = "Pure AMOLED",
                            selected = state.activeThemeId == "pure_amoled",
                            onClick = { onSelectTheme("pure_amoled") }
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ObsidianActionPill("Export / Import", onClick = onOpenBackup)
                        ObsidianActionPill("Reset Defaults", icon = Icons.Rounded.Refresh, onClick = onResetTheme)
                    }
                }
            }

            state.themes.forEach { theme ->
                val isSelected = theme.id == state.activeThemeId
                ObsidianGlassSurface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("theme_card_${theme.id}"),
                    borderAlphaOverride = if (isSelected) 0.55f else appearance.borderAlpha,
                    onClick = { onSelectTheme(theme.id) }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(theme.appearance.surfaceColorHex.toComposeColor())
                                    .border(2.dp, theme.appearance.accentColorHex.toComposeColor(), CircleShape)
                            )
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(theme.name, style = MaterialTheme.typography.titleMedium, color = primaryText)
                                Text(
                                    "${theme.appearance.materialPreset.displayName} · ${if (isSelected) "Active" else if (theme.isBuiltIn) "Preset" else "Custom"}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (isSelected) accent else secondaryText
                                )
                            }
                        }
                        Row {
                            IconButton(onClick = { onDuplicateTheme(theme) }) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = "Duplicate", tint = primaryText, modifier = Modifier.size(18.dp))
                            }
                            if (!theme.isBuiltIn) {
                                IconButton(onClick = {
                                    textInput = theme.name
                                    themeToRename = theme
                                }) {
                                    Icon(Icons.Rounded.Edit, contentDescription = "Rename", tint = primaryText, modifier = Modifier.size(18.dp))
                                }
                                IconButton(onClick = { onDeleteTheme(theme.id) }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = Color(0xFFA0A0A0), modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }

    if (showSaveDialog) {
        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            containerColor = Color(0xFF08090B),
            title = { Text("Save Custom Theme", color = primaryText) },
            text = {
                OutlinedTextField(
                    value = textInput,
                    onValueChange = { textInput = it },
                    label = { Text("Theme Name") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = primaryText, unfocusedTextColor = primaryText, focusedBorderColor = accent)
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onSaveCustomTheme(textInput)
                    showSaveDialog = false
                }) { Text("Save", color = accent) }
            },
            dismissButton = {
                TextButton(onClick = { showSaveDialog = false }) { Text("Cancel", color = secondaryText) }
            }
        )
    }

    themeToRename?.let { target ->
        AlertDialog(
            onDismissRequest = { themeToRename = null },
            containerColor = Color(0xFF08090B),
            title = { Text("Rename Theme", color = primaryText) },
            text = {
                OutlinedTextField(
                    value = textInput,
                    onValueChange = { textInput = it },
                    label = { Text("New Name") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = primaryText, unfocusedTextColor = primaryText, focusedBorderColor = accent)
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onRenameTheme(target.id, textInput)
                    themeToRename = null
                }) { Text("Rename", color = accent) }
            },
            dismissButton = {
                TextButton(onClick = { themeToRename = null }) { Text("Cancel", color = secondaryText) }
            }
        )
    }
}

@Composable
fun GlobalAppearanceScreen(
    state: ObsidianLauncherState,
    onApplyMaterialPreset: (MaterialPreset) -> Unit,
    onUpdateAppearance: ((GlobalAppearanceConfig) -> GlobalAppearanceConfig) -> Unit,
    onResetDefaults: () -> Unit,
    onBack: () -> Unit
) {
    val a = state.appearance
    val accent = a.accentColorHex.toComposeColor()
    val primaryText = a.primaryTextColorHex.toComposeColor()
    val secondaryText = a.secondaryTextColorHex.toComposeColor()

    val bgSwatches = listOf(0xFF000000L, 0xFF08090BL, 0xFF101113L, 0xFF181A1DL, 0xFF202226L)
    val accentSwatches = listOf(0xFFFFFFFFL, 0xFFE8E8E8L, 0xFFD0D0D0L, 0xFFA0A0A0L, 0xFF808080L)
    val textSwatches = listOf(0xFFFFFFFFL, 0xFFE8E8E8L, 0xFFD0D0D0L, 0xFFA0A0A0L)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(a.backgroundColorHex.toComposeColor())
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        ObsidianHeaderBar(
            title = "Appearance & Glass",
            subtitle = "Centralized Material Studio",
            onBack = onBack,
            trailing = {
                TextButton(onClick = onResetDefaults) {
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
            // Live Interactive Preview Card
            ObsidianGlassSurface(
                modifier = Modifier.fillMaxWidth().testTag("appearance_live_preview")
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(a.materialPreset.displayName, style = MaterialTheme.typography.titleMedium, color = accent)
                    Text("Obsidian Glass Depth & Reflection", style = MaterialTheme.typography.titleLarge, color = primaryText)
                    Text("Adjust any preset slider below — changes apply across the entire launcher in real time.", style = MaterialTheme.typography.bodyMedium, color = secondaryText)
                }
            }

            // 10 Material Presets
            Text("Glass Material Studio (10 Presets)", style = MaterialTheme.typography.labelLarge, color = accent)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MaterialPreset.entries.forEach { preset ->
                    ObsidianFilterChip(
                        label = preset.displayName,
                        selected = a.materialPreset == preset,
                        onClick = { onApplyMaterialPreset(preset) }
                    )
                }
            }

            // Editable Glass & Surface Sliders
            ObsidianGlassSurface(modifier = Modifier.fillMaxWidth()) {
                Column {
                    Text("Surface & Glass Controls", style = MaterialTheme.typography.titleMedium, color = accent)
                    Spacer(Modifier.height(6.dp))
                    ObsidianSliderRow("Glass Transparency", a.glassTransparency, 0.10f..0.95f, { v -> onUpdateAppearance { it.copy(glassTransparency = v) } })
                    ObsidianSliderRow("Blur Intensity", a.blurIntensity, 0f..1f, { v -> onUpdateAppearance { it.copy(blurIntensity = v) } })
                    ObsidianSliderRow("Border Opacity", a.borderAlpha, 0f..0.60f, { v -> onUpdateAppearance { it.copy(borderAlpha = v) } })
                    ObsidianSliderRow("Border Thickness", a.borderThicknessDp, 0f..2.5f, { v -> onUpdateAppearance { it.copy(borderThicknessDp = v) } }, { String.format("%.1f dp", it) })
                    ObsidianSliderRow("Corner Radius", a.cornerRadiusDp, 6f..34f, { v -> onUpdateAppearance { it.copy(cornerRadiusDp = v) } }, { "${it.toInt()} dp" })
                    ObsidianSliderRow("Shadow Intensity", a.shadowIntensity, 0f..1f, { v -> onUpdateAppearance { it.copy(shadowIntensity = v) } })
                    ObsidianSliderRow("Reflection Intensity", a.reflectionIntensity, 0f..1f, { v -> onUpdateAppearance { it.copy(reflectionIntensity = v) } })
                    ObsidianSliderRow("Overall Brightness", a.overallBrightness, 0.65f..1.25f, { v -> onUpdateAppearance { it.copy(overallBrightness = v) } })
                    ObsidianToggleRow(
                        title = "AGSL Liquid Glass Shaders",
                        subtitle = "Edge refraction & specular rim on Android 13+ (fallback on API 24–32)",
                        checked = a.agslRefractionEnabled,
                        onCheckedChange = { c -> onUpdateAppearance { it.copy(agslRefractionEnabled = c) } }
                    )
                }
            }

            // Colors
            ObsidianGlassSurface(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Color Tokens", style = MaterialTheme.typography.titleMedium, color = accent)
                    SwatchRow("Background", bgSwatches, a.backgroundColorHex) { hex -> onUpdateAppearance { it.copy(backgroundColorHex = hex) } }
                    SwatchRow("Accent (Bronze / Silver)", accentSwatches, a.accentColorHex) { hex -> onUpdateAppearance { it.copy(accentColorHex = hex) } }
                    SwatchRow("Primary Text & Icons", textSwatches, a.primaryTextColorHex) { hex ->
                        onUpdateAppearance { it.copy(primaryTextColorHex = hex, iconColorHex = hex) }
                    }
                }
            }

            // Typography & Layout Spacing
            ObsidianGlassSurface(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Typography & Spacing", style = MaterialTheme.typography.titleMedium, color = accent)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FontFamilyOption.entries.forEach { f ->
                            ObsidianFilterChip(
                                label = f.displayName,
                                selected = a.fontFamily == f,
                                onClick = { onUpdateAppearance { it.copy(fontFamily = f) } }
                            )
                        }
                    }
                    ObsidianSliderRow("Font Size Scale", a.fontSizeScale, 0.80f..1.30f, { v -> onUpdateAppearance { it.copy(fontSizeScale = v) } })
                    ObsidianSliderRow("Font Weight", a.fontWeightLevel.toFloat(), 300f..600f, { v -> onUpdateAppearance { it.copy(fontWeightLevel = v.roundToInt()) } }, { "${it.toInt()}" })
                    ObsidianSliderRow("Letter Spacing", a.letterSpacingSp, -0.5f..1.5f, { v -> onUpdateAppearance { it.copy(letterSpacingSp = v) } }, { String.format("%.2f sp", it) })
                    ObsidianSliderRow("Component Spacing", a.componentSpacingDp, 6f..22f, { v -> onUpdateAppearance { it.copy(componentSpacingDp = v) } }, { "${it.toInt()} dp" })
                    ObsidianSliderRow("Internal Padding", a.internalPaddingDp, 8f..24f, { v -> onUpdateAppearance { it.copy(internalPaddingDp = v) } }, { "${it.toInt()} dp" })
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ContentAlignmentOption.entries.forEach { align ->
                            ObsidianFilterChip(
                                label = align.displayName,
                                selected = a.alignment == align,
                                onClick = { onUpdateAppearance { it.copy(alignment = align) } }
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun SwatchRow(
    label: String,
    swatches: List<Long>,
    selectedHex: Long,
    onSelect: (Long) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            swatches.forEach { hex ->
                val active = hex == selectedHex
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(hex.toComposeColor())
                        .border(if (active) 2.5.dp else 1.dp, if (active) Color.White else Color.White.copy(alpha = 0.25f), CircleShape)
                        .clickable { onSelect(hex) }
                )
            }
        }
    }
}

@Composable
fun HomeScreenStudioScreen(
    state: ObsidianLauncherState,
    telemetry: SystemTelemetrySnapshot,
    onRefreshTelemetry: () -> Unit,
    onEmitMessage: (String) -> Unit,
    onUpdateHome: ((HomeScreenConfig) -> HomeScreenConfig) -> Unit,
    onOpenDefaultHomeSettings: () -> Unit = {},
    onBack: () -> Unit
) {
    val home = state.homeScreen
    val a = state.appearance
    val accent = a.accentColorHex.toComposeColor()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(a.backgroundColorHex.toComposeColor())
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        ObsidianHeaderBar(title = "Home Screen Studio", subtitle = "Grid, Dock & System Home Role", onBack = onBack)

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            DefaultLauncherStatusCard(
                telemetry = telemetry,
                onRefreshTelemetry = onRefreshTelemetry,
                onOpenHomeSettingsFallback = onOpenDefaultHomeSettings,
                onEmitMessage = onEmitMessage,
                buttonTestTag = "home_studio_default_launcher_btn"
            )

            ObsidianGlassSurface(modifier = Modifier.fillMaxWidth()) {
                Column {
                    Text("Grid & Page Layout", style = MaterialTheme.typography.titleMedium, color = accent)
                    ObsidianSliderRow("Grid Columns", home.gridColumns.toFloat(), 3f..6f, { v -> onUpdateHome { it.copy(gridColumns = v.roundToInt()) } }, { "${it.roundToInt()} cols" })
                    ObsidianSliderRow("Grid Rows", home.gridRows.toFloat(), 4f..7f, { v -> onUpdateHome { it.copy(gridRows = v.roundToInt()) } }, { "${it.roundToInt()} rows" })
                    ObsidianSliderRow("Home Pages", home.pageCount.toFloat(), 1f..5f, { v -> onUpdateHome { it.copy(pageCount = v.roundToInt()) } }, { "${it.roundToInt()} pages" })
                    ObsidianSliderRow("Horizontal Margin", home.homeMarginHorizontalDp, 8f..32f, { v -> onUpdateHome { it.copy(homeMarginHorizontalDp = v) } }, { "${it.toInt()} dp" })
                    ObsidianSliderRow("Wallpaper Scale", home.wallpaperScale, 1.0f..1.4f, { v -> onUpdateHome { it.copy(wallpaperScale = v) } }, { String.format("%.2fx", it) })
                }
            }

            ObsidianGlassSurface(modifier = Modifier.fillMaxWidth()) {
                Column {
                    Text("Dock & Navigation Controls", style = MaterialTheme.typography.titleMedium, color = accent)
                    ObsidianSliderRow("Dock Height", home.dockHeightDp, 60f..104f, { v -> onUpdateHome { it.copy(dockHeightDp = v) } }, { "${it.toInt()} dp" })
                    ObsidianSliderRow("Dock Transparency", home.dockTransparency, 0.15f..0.95f, { v -> onUpdateHome { it.copy(dockTransparency = v) } })
                    ObsidianSliderRow("Dock Corner Radius", home.dockCornerRadiusDp, 10f..36f, { v -> onUpdateHome { it.copy(dockCornerRadiusDp = v) } }, { "${it.toInt()} dp" })
                    ObsidianSliderRow("Dock Icon Count", home.dockIconCount.toFloat(), 3f..6f, { v -> onUpdateHome { it.copy(dockIconCount = v.roundToInt()) } }, { "${it.roundToInt()} icons" })
                    ObsidianToggleRow("Show Search Bar", checked = home.showSearchBar, onCheckedChange = { c -> onUpdateHome { it.copy(showSearchBar = c) } })
                    ObsidianToggleRow("Show Page Indicators", checked = home.showPageIndicators, onCheckedChange = { c -> onUpdateHome { it.copy(showPageIndicators = c) } })
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
fun IconCustomizationScreen(
    state: ObsidianLauncherState,
    installedApps: List<InstalledApp>,
    installedIconPacks: List<IconPackInfo>,
    activeIconPackMap: Map<String, String>,
    iconOverrides: Map<String, AppIconOverrideEntity>,
    iconPackRepo: IconPackRepository,
    onSelectIconPack: (String?) -> Unit,
    onRefreshIconPacks: () -> Unit,
    onUpdateHome: ((HomeScreenConfig) -> HomeScreenConfig) -> Unit,
    onUpdateDrawer: ((AppDrawerConfig) -> AppDrawerConfig) -> Unit,
    onBack: () -> Unit
) {
    val home = state.homeScreen
    val drawer = state.appDrawer
    val a = state.appearance
    val accent = a.accentColorHex.toComposeColor()
    val secondaryText = a.secondaryTextColorHex.toComposeColor()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(a.backgroundColorHex.toComposeColor())
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        ObsidianHeaderBar(title = "Icon Customization", subtitle = "Icon Packs, Shapes & Overrides", onBack = onBack)

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Live Preview Strip
            ObsidianGlassSurface(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    installedApps.take(4).forEach { app ->
                        HomeAppIconItem(
                            app = app,
                            override = iconOverrides[app.packageName],
                            selectedIconPack = drawer.selectedIconPackPackage,
                            activeIconPackMap = activeIconPackMap,
                            iconPackRepo = iconPackRepo,
                            monochromeTint = drawer.monochromeTint,
                            iconSizeDp = home.iconSizeDp,
                            shape = home.iconShape.toComposeShape(),
                            showLabel = home.showAppLabels,
                            labelSizeSp = home.labelSizeSp,
                            labelColor = home.labelColorHex.toComposeColor(),
                            onClick = {}
                        )
                    }
                }
            }

            // Installed Icon Packs (ADW / Nova / Go Theme discovery + appfilter.xml)
            ObsidianGlassSurface(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Installed Icon Packs", style = MaterialTheme.typography.titleMedium, color = accent)
                        IconButton(onClick = onRefreshIconPacks) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "Refresh Icon Packs", tint = accent)
                        }
                    }
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ObsidianFilterChip(
                            label = "System Default",
                            selected = drawer.selectedIconPackPackage == null,
                            onClick = { onSelectIconPack(null) }
                        )
                        installedIconPacks.forEach { pack ->
                            ObsidianFilterChip(
                                label = pack.label,
                                selected = drawer.selectedIconPackPackage == pack.packageName,
                                onClick = { onSelectIconPack(pack.packageName) }
                            )
                        }
                    }
                    Text(
                        text = if (installedIconPacks.isEmpty()) {
                            "No third-party icon packs detected on device. Long-press any app in the App Drawer to assign a custom photo icon or label."
                        } else {
                            "${installedIconPacks.size} icon pack(s) found · Long-press apps in App Drawer for individual overrides."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = secondaryText
                    )
                }
            }

            ObsidianGlassSurface(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Icon Shape", style = MaterialTheme.typography.titleMedium, color = accent)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        IconShapeOption.entries.forEach { shapeOpt ->
                            ObsidianFilterChip(
                                label = shapeOpt.displayName,
                                selected = home.iconShape == shapeOpt,
                                onClick = {
                                    onUpdateHome { it.copy(iconShape = shapeOpt) }
                                    onUpdateDrawer { it.copy(iconShape = shapeOpt) }
                                }
                            )
                        }
                    }
                    ObsidianSliderRow("Home Icon Size", home.iconSizeDp, 40f..68f, { v -> onUpdateHome { it.copy(iconSizeDp = v) } }, { "${it.toInt()} dp" })
                    ObsidianSliderRow("Drawer Icon Size", drawer.iconSizeDp, 40f..68f, { v -> onUpdateDrawer { it.copy(iconSizeDp = v) } }, { "${it.toInt()} dp" })
                    ObsidianSliderRow("Icon Spacing", home.iconSpacingDp, 6f..24f, { v -> onUpdateHome { it.copy(iconSpacingDp = v) } }, { "${it.toInt()} dp" })
                    ObsidianSliderRow("Label Font Size", home.labelSizeSp, 9f..15f, { v -> onUpdateHome { it.copy(labelSizeSp = v) } }, { "${it.toInt()} sp" })
                    ObsidianToggleRow("Show Home Labels", checked = home.showAppLabels, onCheckedChange = { c -> onUpdateHome { it.copy(showAppLabels = c) } })
                    ObsidianToggleRow("Show Drawer Labels", checked = drawer.showLabels, onCheckedChange = { c -> onUpdateDrawer { it.copy(showLabels = c) } })
                    ObsidianToggleRow("Monochrome Icon Tint", checked = drawer.monochromeTint, onCheckedChange = { c -> onUpdateDrawer { it.copy(monochromeTint = c) } })
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
fun GestureControlsScreen(
    state: ObsidianLauncherState,
    installedApps: List<InstalledApp>,
    onUpdateGestures: ((GestureConfig) -> GestureConfig) -> Unit,
    onBack: () -> Unit
) {
    val a = state.appearance
    val g = state.gestures
    val accent = a.accentColorHex.toComposeColor()
    val primaryText = a.primaryTextColorHex.toComposeColor()
    val secondaryText = a.secondaryTextColorHex.toComposeColor()

    var lastTestedGesture by remember { mutableStateOf("Tap, double-tap, long-press, or swipe here to test") }
    var totalDragY by remember { mutableStateOf(0f) }

    val anyLaunchAppSelected = listOf(
        g.swipeUp, g.swipeDown, g.doubleTap, g.longPress, g.twoFingerTap, g.singleTap
    ).any { it == GestureAction.LAUNCH_APP }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(a.backgroundColorHex.toComposeColor())
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        ObsidianHeaderBar(
            title = "Gesture Controls",
            subtitle = "Home Screen Touch & Swipe Actions",
            onBack = onBack,
            trailing = {
                TextButton(onClick = { onUpdateGestures { GestureConfig() } }) {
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
            // Interactive Gesture Test Pad (Part 17)
            ObsidianGlassSurface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("gesture_test_pad")
                    .pointerInput(g) {
                        awaitEachGesture {
                            val first = awaitPointerEvent()
                            if (first.changes.size >= 2) {
                                lastTestedGesture = "Two-Finger Tap -> ${g.twoFingerTap.displayName}"
                            }
                        }
                    }
                    .pointerInput(g) {
                        detectTapGestures(
                            onTap = { lastTestedGesture = "Single Tap -> ${g.singleTap.displayName}" },
                            onDoubleTap = { lastTestedGesture = "Double Tap -> ${g.doubleTap.displayName}" },
                            onLongPress = { lastTestedGesture = "Long Press -> ${g.longPress.displayName}" }
                        )
                    }
                    .pointerInput(g) {
                        detectDragGestures(
                            onDragStart = { totalDragY = 0f },
                            onDrag = { _, dragAmount -> totalDragY += dragAmount.y },
                            onDragEnd = {
                                if (totalDragY < -40f) {
                                    lastTestedGesture = "Swipe Up -> ${g.swipeUp.displayName}"
                                } else if (totalDragY > 40f) {
                                    lastTestedGesture = "Swipe Down -> ${g.swipeDown.displayName}"
                                }
                            }
                        )
                    },
                borderAlphaOverride = 0.28f
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text("GESTURE TEST PAD", style = MaterialTheme.typography.labelLarge, color = accent)
                    Text(
                        text = lastTestedGesture,
                        style = MaterialTheme.typography.bodyMedium,
                        color = primaryText
                    )
                }
            }

            if (anyLaunchAppSelected) {
                ObsidianGlassSurface(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Target App for \"Launch Selected App\"", style = MaterialTheme.typography.titleMedium, color = accent)
                        if (installedApps.isEmpty()) {
                            Text("No launchable apps discovered on device.", style = MaterialTheme.typography.bodyMedium, color = secondaryText)
                        } else {
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                installedApps.take(24).forEach { app ->
                                    ObsidianFilterChip(
                                        label = app.label,
                                        selected = g.gestureTargetPackage == app.packageName,
                                        onClick = { onUpdateGestures { it.copy(gestureTargetPackage = app.packageName) } }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            GesturePickerCard("Swipe Up", "Drag upward from Home workspace", g.swipeUp, accent, primaryText, secondaryText, "gesture_swipe_up") { act ->
                onUpdateGestures { it.copy(swipeUp = act) }
            }
            GesturePickerCard("Swipe Down", "Drag downward from Home workspace", g.swipeDown, accent, primaryText, secondaryText, "gesture_swipe_down") { act ->
                onUpdateGestures { it.copy(swipeDown = act) }
            }
            GesturePickerCard("Double Tap", "Quickly double-tap empty Home space", g.doubleTap, accent, primaryText, secondaryText, "gesture_double_tap") { act ->
                onUpdateGestures { it.copy(doubleTap = act) }
            }
            GesturePickerCard("Long Press", "Press & hold empty Home space", g.longPress, accent, primaryText, secondaryText, "gesture_long_press") { act ->
                onUpdateGestures { it.copy(longPress = act) }
            }
            GesturePickerCard("Two-Finger Tap", "Tap with two fingers simultaneously", g.twoFingerTap, accent, primaryText, secondaryText, "gesture_two_finger") { act ->
                onUpdateGestures { it.copy(twoFingerTap = act) }
            }
            GesturePickerCard("Single Tap", "Single tap empty Home space", g.singleTap, accent, primaryText, secondaryText, "gesture_single_tap") { act ->
                onUpdateGestures { it.copy(singleTap = act) }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun GesturePickerCard(
    title: String,
    subtitle: String,
    currentAction: GestureAction,
    accent: Color,
    primaryText: Color,
    secondaryText: Color,
    tag: String,
    onSelect: (GestureAction) -> Unit
) {
    ObsidianGlassSurface(modifier = Modifier.fillMaxWidth().testTag(tag)) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(title, style = MaterialTheme.typography.titleMedium, color = primaryText)
                    Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = secondaryText)
                }
                Text(currentAction.displayName, style = MaterialTheme.typography.labelLarge, color = accent)
            }
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                GestureAction.entries.forEach { action ->
                    ObsidianFilterChip(
                        label = action.displayName,
                        selected = currentAction == action,
                        onClick = { onSelect(action) }
                    )
                }
            }
        }
    }
}

@Composable
fun BackupRestoreScreen(
    state: ObsidianLauncherState,
    onExportJson: () -> String,
    onImportJson: (String) -> Unit,
    onImportSelective: (String, Set<BackupSection>) -> Unit = { json, _ -> onImportJson(json) },
    onResetSection: (BackupSection) -> Unit = {},
    onResetDefaults: () -> Unit,
    onEmitMessage: (String) -> Unit,
    onBack: () -> Unit
) {
    val a = state.appearance
    val accent = a.accentColorHex.toComposeColor()
    val primaryText = a.primaryTextColorHex.toComposeColor()
    val secondaryText = a.secondaryTextColorHex.toComposeColor()
    val context = LocalContext.current

    var jsonText by remember { mutableStateOf("") }
    var selectedSections by remember { mutableStateOf(BackupSection.entries.toSet()) }

    val exportFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(onExportJson().toByteArray())
                }
            }.onSuccess { onEmitMessage("Saved backup JSON file") }
                .onFailure { onEmitMessage("Failed to save backup file") }
        }
    }

    val importFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() } ?: ""
            }.onSuccess { content ->
                if (content.isNotBlank()) {
                    jsonText = content
                    onImportJson(content)
                }
            }.onFailure { onEmitMessage("Unable to read JSON file") }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(a.backgroundColorHex.toComposeColor())
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        ObsidianHeaderBar(title = "Backup & Restore", subtitle = "Export, Import & Reset", onBack = onBack)

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ObsidianGlassSurface(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Export Configuration", style = MaterialTheme.typography.titleMedium, color = accent)
                    Text("Save themes, home widgets and coordinates, placed apps and folders, icon overrides, search history, and workspace data in one versioned JSON backup.", style = MaterialTheme.typography.bodyMedium, color = secondaryText)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        ObsidianActionPill(
                            label = "Save JSON File",
                            icon = Icons.Rounded.Upload,
                            filledAccent = true,
                            onClick = { exportFileLauncher.launch("obsidian_liquid_backup.json") },
                            modifier = Modifier.weight(1f).testTag("backup_export_file_btn")
                        )
                        ObsidianActionPill(
                            label = "Copy JSON",
                            icon = Icons.Rounded.ContentCopy,
                            onClick = {
                                val data = onExportJson()
                                jsonText = data
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cm.setPrimaryClip(ClipData.newPlainText("Obsidian Backup", data))
                                onEmitMessage("Configuration JSON copied to clipboard")
                            },
                            modifier = Modifier.weight(1f).testTag("backup_copy_btn")
                        )
                    }
                }
            }

            ObsidianGlassSurface(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Import Configuration", style = MaterialTheme.typography.titleMedium, color = accent)
                    ObsidianActionPill(
                        label = "Load from JSON File",
                        icon = Icons.Rounded.Download,
                        onClick = { importFileLauncher.launch(arrayOf("application/json", "text/plain")) },
                        modifier = Modifier.fillMaxWidth().testTag("backup_import_file_btn")
                    )
                    OutlinedTextField(
                        value = jsonText,
                        onValueChange = { jsonText = it },
                        label = { Text("Or paste Obsidian JSON here") },
                        maxLines = 6,
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = primaryText, unfocusedTextColor = primaryText, focusedBorderColor = accent)
                    )
                    ObsidianActionPill(
                        label = "Apply Full JSON",
                        filledAccent = true,
                        onClick = { if (jsonText.isNotBlank()) onImportJson(jsonText) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            ObsidianGlassSurface(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Selective Restore & Section Reset", style = MaterialTheme.typography.titleMedium, color = accent)
                    Text("Pick individual launcher domains to restore from pasted JSON or reset independently.", style = MaterialTheme.typography.bodySmall, color = secondaryText)
                    BackupSection.entries.forEach { section ->
                        val checked = section in selectedSections
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ObsidianFilterChip(
                                label = section.displayName,
                                selected = checked,
                                onClick = {
                                    selectedSections = if (checked) selectedSections - section else selectedSections + section
                                },
                                modifier = Modifier.weight(1f).testTag("backup_sec_${section.name}")
                            )
                            Spacer(Modifier.width(8.dp))
                            TextButton(onClick = { onResetSection(section) }) {
                                Text("Reset", color = Color(0xFFA0A0A0))
                            }
                        }
                    }
                    ObsidianActionPill(
                        label = "Restore Selected Sections (${selectedSections.size})",
                        onClick = {
                            if (jsonText.isBlank()) onEmitMessage("Paste or load a backup JSON first")
                            else onImportSelective(jsonText, selectedSections)
                        },
                        modifier = Modifier.fillMaxWidth().testTag("backup_selective_import_btn")
                    )
                }
            }

            ObsidianGlassSurface(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Factory Reset", style = MaterialTheme.typography.titleMedium, color = Color(0xFFFFFFFF))
                    Text("Restore Obsidian Original theme, default home widgets, and initial layout.", style = MaterialTheme.typography.bodyMedium, color = secondaryText)
                    ObsidianActionPill(
                        label = "Restore All Defaults",
                        icon = Icons.Rounded.Refresh,
                        onClick = onResetDefaults,
                        modifier = Modifier.fillMaxWidth().testTag("backup_reset_defaults_btn")
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
fun WeatherConfigDialog(
    cityPresets: List<CityCoordinatePreset>,
    onPickCity: (CityCoordinatePreset) -> Unit,
    onUseDeviceLocation: () -> Unit,
    onClearWeather: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onUseDeviceLocation()
            onDismiss()
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF08090B),
        title = { Text("Configure Live Weather", color = Color(0xFFFFFFFF)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Uses Open-Meteo real forecast data. Never displays fabricated values.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFFA0A0A0)
                )
                ObsidianActionPill(
                    label = "Use Device Coarse Location",
                    icon = Icons.Rounded.LocationOn,
                    filledAccent = true,
                    onClick = {
                        val granted = ContextCompat.checkSelfPermission(
                            context, Manifest.permission.ACCESS_COARSE_LOCATION
                        ) == PackageManager.PERMISSION_GRANTED
                        if (granted) {
                            onUseDeviceLocation()
                            onDismiss()
                        } else {
                            locationPermissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Or choose a city:", style = MaterialTheme.typography.labelLarge, color = Color(0xFFFFFFFF))
                cityPresets.forEach { city ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color.White.copy(alpha = 0.05f))
                            .clickable {
                                onPickCity(city)
                                onDismiss()
                            }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(city.name, color = Color(0xFFFFFFFF), style = MaterialTheme.typography.bodyMedium)
                        Text("${city.lat}, ${city.lon}", color = Color(0xFFA0A0A0), style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                onClearWeather()
                onDismiss()
            }) { Text("Clear", color = Color(0xFFA0A0A0)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close", color = Color(0xFFFFFFFF)) }
        }
    )
}
