package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.model.ContentAlignmentOption
import com.example.core.model.FontFamilyOption
import com.example.core.model.MaterialPreset
import com.example.core.model.ObsidianLauncherState
import com.example.core.model.PlacedWidget
import com.example.core.model.WidgetCategory
import com.example.core.model.WidgetDesignStyle
import com.example.core.model.WidgetIconChoice
import com.example.core.model.WidgetStyleConfig
import com.example.core.model.WidgetType
import com.example.data.InstalledApp
import com.example.data.MediaTrackState
import com.example.data.SystemTelemetrySnapshot
import com.example.data.WeatherDataState
import com.example.ui.components.ObsidianActionPill
import com.example.ui.components.ObsidianFilterChip
import com.example.ui.components.ObsidianSliderRow
import com.example.ui.components.ObsidianToggleRow
import com.example.ui.theme.toComposeColor
import com.example.ui.widgets.ObsidianWidgetCard
import java.util.Locale
import kotlin.math.roundToInt

private val WIDGET_BG_SWATCHES = listOf(0xFF000000L, 0xFF08090BL, 0xFF101113L, 0xFF181A1DL, 0xFF202226L, 0xFF282A2EL)
private val WIDGET_ACCENT_SWATCHES = listOf(0xFFFFFFFFL, 0xFFE8E8E8L, 0xFFD0D0D0L, 0xFFB8B8B8L, 0xFFA0A0A0L, 0xFF787878L)
private val WIDGET_SIZE_PRESETS = listOf(1 to 1, 2 to 1, 2 to 2, 4 to 1, 4 to 2, 4 to 3)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WidgetEditorSheet(
    widgetType: WidgetType,
    existingWidget: PlacedWidget?,
    initialStyle: WidgetStyleConfig,
    state: ObsidianLauncherState,
    installedApps: List<InstalledApp>,
    weatherState: WeatherDataState,
    mediaState: MediaTrackState,
    telemetry: SystemTelemetrySnapshot,
    focusTimerSeconds: Int,
    focusTimerRunning: Boolean,
    onDismiss: () -> Unit,
    onSaveNew: (WidgetType, WidgetStyleConfig, Int, Int, Int, PlacedWidget) -> Unit,
    onUpdateExisting: (String, (PlacedWidget) -> PlacedWidget) -> Unit,
    onDuplicateExisting: (PlacedWidget) -> Unit
) {
    val a = state.appearance
    val accent = a.accentColorHex.toComposeColor()
    val primaryText = a.primaryTextColorHex.toComposeColor()
    val secondaryText = a.secondaryTextColorHex.toComposeColor()

    var draftStyle by remember(existingWidget?.id, widgetType) {
        mutableStateOf((existingWidget?.style ?: initialStyle).copy(useGlobalAppearance = false))
    }
    var draftColSpan by remember(existingWidget?.id, widgetType) {
        mutableIntStateOf((existingWidget?.colSpan ?: widgetType.defaultCols).coerceIn(1, state.homeScreen.gridColumns))
    }
    var draftRowSpan by remember(existingWidget?.id, widgetType) {
        mutableIntStateOf((existingWidget?.rowSpan ?: widgetType.defaultRows).coerceIn(1, state.homeScreen.gridRows))
    }
    var draftPageIndex by remember(existingWidget?.id) {
        mutableIntStateOf(existingWidget?.pageIndex ?: 0)
    }
    var draftTitle by remember(existingWidget?.id, widgetType) {
        mutableStateOf(existingWidget?.customTitle ?: "")
    }
    var draftNote by remember(existingWidget?.id, widgetType) {
        mutableStateOf(existingWidget?.customNote ?: "Keep focus on what matters.")
    }
    var draftWorldCity by remember(existingWidget?.id) {
        mutableStateOf(existingWidget?.worldCity ?: "Tokyo")
    }
    var draftWorldOffset by remember(existingWidget?.id) {
        mutableIntStateOf(existingWidget?.worldOffsetHours ?: 9)
    }
    var draftCountdownLabel by remember(existingWidget?.id) {
        mutableStateOf(existingWidget?.countdownLabel ?: "Launch Day")
    }
    var draftCountdownDays by remember(existingWidget?.id) {
        mutableIntStateOf(existingWidget?.countdownDays ?: 7)
    }
    var draftPhotoUris by remember(existingWidget?.id) {
        mutableStateOf(existingWidget?.photoUris ?: emptyList())
    }
    var draftShortcuts by remember(existingWidget?.id) {
        mutableStateOf(existingWidget?.shortcutPackages ?: emptyList())
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 4)
    ) { uris ->
        if (uris.isNotEmpty()) {
            draftPhotoUris = uris.map { it.toString() }
        }
    }

    val livePreview = PlacedWidget(
        id = existingWidget?.id ?: "editor_preview",
        type = widgetType,
        pageIndex = draftPageIndex,
        colSpan = draftColSpan,
        rowSpan = draftRowSpan,
        customTitle = draftTitle,
        customNote = draftNote,
        worldCity = draftWorldCity,
        worldOffsetHours = draftWorldOffset,
        countdownLabel = draftCountdownLabel,
        countdownDays = draftCountdownDays,
        photoUris = draftPhotoUris,
        shortcutPackages = draftShortcuts,
        completedTodoIndices = existingWidget?.completedTodoIndices ?: emptyList(),
        completedGoalIndices = existingWidget?.completedGoalIndices ?: listOf(0),
        quoteIndex = existingWidget?.quoteIndex ?: 0,
        style = draftStyle
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Color(0xFF08090B)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
            // Header with Rename / Cancel / Duplicate
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (existingWidget != null) "Edit · ${widgetType.displayName}" else "Customize · ${widgetType.displayName}",
                        style = MaterialTheme.typography.titleLarge,
                        color = primaryText
                    )
                    Text(
                        text = "${draftColSpan}×${draftRowSpan} · Page ${draftPageIndex + 1} · ${draftStyle.designStyle.displayName}",
                        style = MaterialTheme.typography.labelSmall,
                        color = accent
                    )
                }
                Row {
                    if (existingWidget != null && widgetType != WidgetType.ANDROID_APP_WIDGET && existingWidget.appWidgetId < 0) {
                        IconButton(onClick = {
                            onDuplicateExisting(livePreview)
                            onDismiss()
                        }) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Duplicate Widget", tint = primaryText)
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Cancel", tint = secondaryText)
                    }
                }
            }

            // Live Aspect-Aware Preview Card
            val previewWidthFraction = (draftColSpan.toFloat() / state.homeScreen.gridColumns.coerceAtLeast(4).toFloat()).coerceIn(0.36f, 1f)
            val previewHeightDp = (74 + draftRowSpan * 36).coerceIn(96, 200)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(Color(0xFF000000))
                    .border(0.8.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(22.dp))
                    .padding(14.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(previewWidthFraction)
                        .height(previewHeightDp.dp)
                ) {
                    ObsidianWidgetCard(
                        widget = livePreview,
                        weatherState = weatherState,
                        mediaState = mediaState,
                        telemetry = telemetry,
                        focusTimerSeconds = focusTimerSeconds,
                        focusTimerRunning = focusTimerRunning,
                        onToggleFocusTimer = {},
                        onResetFocusTimer = {},
                        onTogglePlayPause = {},
                        onNextTrack = {},
                        onPrevTrack = {},
                        onConfigureWeather = {},
                        onOpenMusicPlayer = {},
                        installedApps = installedApps
                    )
                }
            }

            // Design Style & Surface
            Text("Design Style & Surface", style = MaterialTheme.typography.labelLarge, color = accent)
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(0 to "Standard", 1 to "Compact", 2 to "Editorial").forEach { (variantId, label) ->
                    ObsidianFilterChip(
                        label = label,
                        selected = draftStyle.layoutVariant == variantId,
                        onClick = { draftStyle = draftStyle.copy(layoutVariant = variantId) }
                    )
                }
            }
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                WidgetDesignStyle.entries.forEach { ds ->
                    ObsidianFilterChip(
                        label = ds.displayName,
                        selected = draftStyle.designStyle == ds,
                        onClick = { draftStyle = draftStyle.copy(designStyle = ds) }
                    )
                }
            }
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                MaterialPreset.entries.forEach { preset ->
                    ObsidianFilterChip(
                        label = preset.displayName,
                        selected = draftStyle.materialPreset == preset,
                        onClick = { draftStyle = draftStyle.copy(materialPreset = preset) }
                    )
                }
            }

            // Color Customization Swatches
            Text("Colors & Tint", style = MaterialTheme.typography.labelLarge, color = accent)
            ColorSwatchRow("Background", WIDGET_BG_SWATCHES, draftStyle.backgroundColorHex) { hex ->
                draftStyle = draftStyle.copy(backgroundColorHex = hex)
            }
            ColorSwatchRow("Accent", WIDGET_ACCENT_SWATCHES, draftStyle.accentColorHex) { hex ->
                draftStyle = draftStyle.copy(accentColorHex = hex)
            }
            ColorSwatchRow("Border", WIDGET_ACCENT_SWATCHES, draftStyle.borderColorHex) { hex ->
                draftStyle = draftStyle.copy(borderColorHex = hex)
            }

            // Surface Sliders
            ObsidianSliderRow("Transparency", draftStyle.transparency, 0.10f..0.96f, { draftStyle = draftStyle.copy(transparency = it) })
            ObsidianSliderRow("Blur Intensity", draftStyle.blurIntensity, 0f..1f, { draftStyle = draftStyle.copy(blurIntensity = it) })
            ObsidianSliderRow("Corner Radius", draftStyle.cornerRadiusDp, 6f..34f, { draftStyle = draftStyle.copy(cornerRadiusDp = it) }, { "${it.toInt()} dp" })
            ObsidianSliderRow("Border Thickness", draftStyle.borderThicknessDp, 0f..3f, { draftStyle = draftStyle.copy(borderThicknessDp = it) }, { String.format(Locale.US, "%.1f dp", it) })
            ObsidianSliderRow("Shadow Depth", draftStyle.shadowIntensity, 0f..1f, { draftStyle = draftStyle.copy(shadowIntensity = it) })
            ObsidianSliderRow("Internal Padding", draftStyle.paddingDp, 6f..26f, { draftStyle = draftStyle.copy(paddingDp = it) }, { "${it.toInt()} dp" })
            ObsidianSliderRow("Item Spacing", draftStyle.itemSpacingDp, 2f..18f, { draftStyle = draftStyle.copy(itemSpacingDp = it) }, { "${it.toInt()} dp" })

            if (widgetType != WidgetType.ANDROID_APP_WIDGET) {
                // Typography & Icons
                Text("Typography & Iconography", style = MaterialTheme.typography.labelLarge, color = accent)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FontFamilyOption.entries.forEach { f ->
                        ObsidianFilterChip(
                            label = f.displayName.substringBefore(" "),
                            selected = draftStyle.fontFamily == f,
                            onClick = { draftStyle = draftStyle.copy(fontFamily = f) }
                        )
                    }
                }
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(300 to "Light", 400 to "Regular", 500 to "Medium", 600 to "SemiBold", 700 to "Bold").forEach { (w, label) ->
                        ObsidianFilterChip(
                            label = label,
                            selected = draftStyle.fontWeightLevel == w,
                            onClick = { draftStyle = draftStyle.copy(fontWeightLevel = w) }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ContentAlignmentOption.entries.forEach { align ->
                        ObsidianFilterChip(
                            label = align.displayName,
                            selected = draftStyle.alignment == align,
                            onClick = { draftStyle = draftStyle.copy(alignment = align) }
                        )
                    }
                }
                ObsidianSliderRow("Text Scale", draftStyle.textSizeScale, 0.72f..1.40f, { draftStyle = draftStyle.copy(textSizeScale = it) })
                ObsidianSliderRow("Letter Spacing", draftStyle.letterSpacingSp, -1.5f..4.0f, { draftStyle = draftStyle.copy(letterSpacingSp = it) }, { String.format(Locale.US, "%.1f sp", it) })

                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    WidgetIconChoice.entries.forEach { iconChoice ->
                        ObsidianFilterChip(
                            label = iconChoice.displayName,
                            selected = draftStyle.iconChoice == iconChoice,
                            onClick = { draftStyle = draftStyle.copy(iconChoice = iconChoice) }
                        )
                    }
                }
                ObsidianSliderRow("Icon Size", draftStyle.iconSizeDp, 14f..34f, { draftStyle = draftStyle.copy(iconSizeDp = it) }, { "${it.toInt()} dp" })

                // Visibility Toggles
                Text("Visible Elements", style = MaterialTheme.typography.labelLarge, color = accent)
                ObsidianToggleRow("Show Title", checked = draftStyle.showTitle, onCheckedChange = { draftStyle = draftStyle.copy(showTitle = it) })
                ObsidianToggleRow("Show Subtitle", checked = draftStyle.showSubtitle, onCheckedChange = { draftStyle = draftStyle.copy(showSubtitle = it) })
                ObsidianToggleRow("Show Border", checked = draftStyle.showBorder, onCheckedChange = { draftStyle = draftStyle.copy(showBorder = it) })
                ObsidianToggleRow("Show Icon", checked = draftStyle.showIcon, onCheckedChange = { draftStyle = draftStyle.copy(showIcon = it) })
                if (widgetType.category == WidgetCategory.CLOCK) {
                    ObsidianToggleRow("Show Seconds", checked = draftStyle.showSeconds, onCheckedChange = { draftStyle = draftStyle.copy(showSeconds = it) })
                }

                // Content Customization
                Text("Content & Data", style = MaterialTheme.typography.labelLarge, color = accent)
                OutlinedTextField(
                    value = draftTitle,
                    onValueChange = { draftTitle = it },
                    label = { Text("Rename Widget Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = primaryText, unfocusedTextColor = primaryText, focusedBorderColor = accent)
                )
                if (widgetType == WidgetType.PROD_NOTES || widgetType == WidgetType.PERSONAL_CUSTOM_TEXT) {
                    OutlinedTextField(
                        value = draftNote,
                        onValueChange = { draftNote = it },
                        label = { Text(if (widgetType == WidgetType.PERSONAL_CUSTOM_TEXT) "Personal Mantra / Text" else "Note Content") },
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = primaryText, unfocusedTextColor = primaryText, focusedBorderColor = accent)
                    )
                }
                if (widgetType == WidgetType.CLOCK_WORLD || widgetType == WidgetType.CLOCK_DUAL) {
                    OutlinedTextField(
                        value = draftWorldCity,
                        onValueChange = { draftWorldCity = it },
                        label = { Text("Second City Label") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = primaryText, unfocusedTextColor = primaryText, focusedBorderColor = accent)
                    )
                    ObsidianSliderRow("UTC Offset", draftWorldOffset.toFloat(), -11f..14f, { draftWorldOffset = it.roundToInt() }, { "UTC${if (draftWorldOffset >= 0) "+" else ""}$draftWorldOffset" })
                }
                if (widgetType == WidgetType.PROD_COUNTDOWN) {
                    OutlinedTextField(
                        value = draftCountdownLabel,
                        onValueChange = { draftCountdownLabel = it },
                        label = { Text("Milestone Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = primaryText, unfocusedTextColor = primaryText, focusedBorderColor = accent)
                    )
                    ObsidianSliderRow("Days Remaining", draftCountdownDays.toFloat(), 0f..365f, { draftCountdownDays = it.roundToInt() }, { "${it.roundToInt()} days" })
                }
                if (widgetType == WidgetType.PERSONAL_PHOTO_FRAME || widgetType == WidgetType.PERSONAL_GALLERY || widgetType == WidgetType.PERSONAL_FAV_PHOTOS) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ObsidianActionPill(
                            label = if (draftPhotoUris.isEmpty()) "Pick Photos" else "Change Photos (${draftPhotoUris.size})",
                            icon = Icons.Rounded.PhotoLibrary,
                            onClick = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                            modifier = Modifier.weight(1f)
                        )
                        if (draftPhotoUris.isNotEmpty()) {
                            ObsidianActionPill(label = "Clear", onClick = { draftPhotoUris = emptyList() })
                        }
                    }
                }
                if ((widgetType == WidgetType.PERSONAL_SHORTCUTS || widgetType == WidgetType.PERSONAL_APP_LAUNCHER) && installedApps.isNotEmpty()) {
                    Text("Select up to 4 shortcut apps (${draftShortcuts.size}/4):", style = MaterialTheme.typography.labelSmall, color = secondaryText)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        installedApps.take(14).forEach { app ->
                            val picked = app.packageName in draftShortcuts
                            ObsidianFilterChip(
                                label = app.label,
                                selected = picked,
                                onClick = {
                                    draftShortcuts = if (picked) {
                                        draftShortcuts - app.packageName
                                    } else {
                                        (draftShortcuts + app.packageName).take(4)
                                    }
                                }
                            )
                        }
                    }
                }
            }

            }

            // Single Apply & Cancel Action Bar
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp, bottom = 24.dp)
            ) {
                ObsidianActionPill(
                    label = "Cancel",
                    onClick = onDismiss,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("widget_editor_cancel_btn")
                )
                ObsidianActionPill(
                    label = "Apply",
                    filledAccent = true,
                    onClick = {
                        if (existingWidget != null) {
                            onUpdateExisting(existingWidget.id) { w ->
                                w.copy(
                                    pageIndex = draftPageIndex,
                                    colSpan = draftColSpan,
                                    rowSpan = draftRowSpan,
                                    customTitle = draftTitle,
                                    customNote = draftNote,
                                    worldCity = draftWorldCity,
                                    worldOffsetHours = draftWorldOffset,
                                    countdownLabel = draftCountdownLabel,
                                    countdownDays = draftCountdownDays,
                                    photoUris = draftPhotoUris,
                                    shortcutPackages = draftShortcuts,
                                    style = draftStyle
                                )
                            }
                        } else {
                            onSaveNew(widgetType, draftStyle, draftPageIndex, draftColSpan, draftRowSpan, livePreview)
                        }
                        onDismiss()
                    },
                    modifier = Modifier
                        .weight(1.4f)
                        .testTag("widget_editor_apply_btn")
                )
            }
        }
    }
}

@Composable
private fun ColorSwatchRow(
    title: String,
    swatches: List<Long>,
    selectedHex: Long,
    onSelect: (Long) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(title, style = MaterialTheme.typography.labelMedium, color = Color(0xFFA0A0A0))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            swatches.forEach { hex ->
                val isSelected = selectedHex == hex
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(hex.toComposeColor())
                        .border(if (isSelected) 2.dp else 0.8.dp, if (isSelected) Color.White else Color.White.copy(alpha = 0.25f), CircleShape)
                        .clickable { onSelect(hex) }
                )
            }
        }
    }
}
