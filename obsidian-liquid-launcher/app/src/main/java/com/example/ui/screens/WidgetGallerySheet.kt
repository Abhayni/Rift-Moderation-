package com.example.ui.screens

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Widgets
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import com.example.core.model.GridCellRect
import com.example.core.model.ObsidianLauncherState
import com.example.core.model.OccupiedCell
import com.example.core.model.PlacedWidget
import com.example.core.model.WidgetCategory
import com.example.core.model.WidgetGridLayoutEngine
import com.example.core.model.WidgetStyleConfig
import com.example.core.model.WidgetType
import com.example.data.InstalledApp
import com.example.data.MediaTrackState
import com.example.data.SystemTelemetrySnapshot
import com.example.data.WeatherDataState
import com.example.ui.components.ObsidianActionPill
import com.example.ui.components.ObsidianFilterChip
import com.example.ui.components.ObsidianGlassSurface
import com.example.ui.theme.toComposeColor
import com.example.ui.widgets.ObsidianWidgetCard

enum class WidgetGalleryCategory(val label: String) {
    ALL("All"),
    ANDROID_SYSTEM("Android Widgets"),
    CLOCK("Clock"),
    CALENDAR("Calendar"),
    WEATHER("Weather"),
    BATTERY("Battery"),
    MUSIC("Music"),
    SEARCH("Search"),
    PRODUCTIVITY("Productivity"),
    SYSTEM("System"),
    PERSONAL("Personal")
}

data class InstalledSystemWidgetEntry(
    val info: AppWidgetProviderInfo,
    val widgetName: String,
    val appName: String,
    val defaultCols: Int,
    val defaultRows: Int,
    val supportedSizes: List<Pair<Int, Int>>
)

private sealed class GalleryPlacementTarget {
    data class Custom(val type: WidgetType) : GalleryPlacementTarget()
    data class SystemProvider(val entry: InstalledSystemWidgetEntry) : GalleryPlacementTarget()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WidgetGallerySheet(
    state: ObsidianLauncherState,
    currentWidgets: List<PlacedWidget>,
    occupiedIconCells: List<OccupiedCell>,
    preferredPage: Int,
    installedApps: List<InstalledApp>,
    weatherState: WeatherDataState,
    mediaState: MediaTrackState,
    telemetry: SystemTelemetrySnapshot,
    focusTimerSeconds: Int,
    focusTimerRunning: Boolean,
    appWidgetManager: AppWidgetManager?,
    onDismiss: () -> Unit,
    onAddCustomWidget: (type: WidgetType, colSpan: Int, rowSpan: Int, slot: GridCellRect) -> Unit,
    onLaunchSystemWidgetBind: (providerInfo: AppWidgetProviderInfo, colSpan: Int, rowSpan: Int, slot: GridCellRect) -> Unit,
    onOpenOsWidgetPicker: () -> Unit
) {
    val context = LocalContext.current
    val a = state.appearance
    val accent = a.accentColorHex.toComposeColor()
    val primaryText = a.primaryTextColorHex.toComposeColor()
    val secondaryText = a.secondaryTextColorHex.toComposeColor()

    val cols = state.homeScreen.gridColumns.coerceIn(3, 6)
    val rows = state.homeScreen.gridRows.coerceIn(4, 7)
    val pages = state.homeScreen.pageCount.coerceAtLeast(1)

    var category by remember { mutableStateOf(WidgetGalleryCategory.ALL) }
    var searchQuery by remember { mutableStateOf("") }
    var placementTarget by remember { mutableStateOf<GalleryPlacementTarget?>(null) }

    val customWidgetTypes = remember {
        WidgetType.entries.filter { it != WidgetType.ANDROID_APP_WIDGET }
    }

    val installedProviders = remember(appWidgetManager, cols, rows) {
        loadInstalledSystemWidgets(context, appWidgetManager, cols, rows)
    }

    val filteredCustom = remember(category, searchQuery, customWidgetTypes) {
        if (category == WidgetGalleryCategory.ANDROID_SYSTEM) {
            emptyList()
        } else {
            customWidgetTypes.filter { w ->
                val catMatches = when (category) {
                    WidgetGalleryCategory.ALL -> true
                    WidgetGalleryCategory.ANDROID_SYSTEM -> false
                    WidgetGalleryCategory.CLOCK -> w.category == WidgetCategory.CLOCK
                    WidgetGalleryCategory.CALENDAR -> w == WidgetType.PROD_CALENDAR ||
                        w == WidgetType.PROD_MONTHLY_CALENDAR ||
                        w == WidgetType.PROD_AGENDA ||
                        w == WidgetType.PROD_DIGITAL_PLANNER
                    WidgetGalleryCategory.WEATHER -> w.category == WidgetCategory.WEATHER
                    WidgetGalleryCategory.BATTERY -> w.category == WidgetCategory.BATTERY
                    WidgetGalleryCategory.MUSIC -> w.category == WidgetCategory.MUSIC
                    WidgetGalleryCategory.SEARCH -> w == WidgetType.PERSONAL_SEARCH_BAR ||
                        w == WidgetType.PERSONAL_SHORTCUTS ||
                        w == WidgetType.PERSONAL_APP_LAUNCHER
                    WidgetGalleryCategory.PRODUCTIVITY -> w.category == WidgetCategory.PRODUCTIVITY
                    WidgetGalleryCategory.SYSTEM -> w.category == WidgetCategory.SYSTEM
                    WidgetGalleryCategory.PERSONAL -> w.category == WidgetCategory.PERSONAL
                }
                val qMatches = searchQuery.isBlank() ||
                    w.displayName.contains(searchQuery, ignoreCase = true) ||
                    w.subtitleHint.contains(searchQuery, ignoreCase = true) ||
                    w.category.displayName.contains(searchQuery, ignoreCase = true)
                catMatches && qMatches
            }
        }
    }

    val filteredProviders = remember(category, searchQuery, installedProviders) {
        if (category != WidgetGalleryCategory.ALL &&
            category != WidgetGalleryCategory.ANDROID_SYSTEM &&
            category != WidgetGalleryCategory.SEARCH &&
            category != WidgetGalleryCategory.CLOCK &&
            category != WidgetGalleryCategory.CALENDAR &&
            category != WidgetGalleryCategory.WEATHER &&
            category != WidgetGalleryCategory.BATTERY &&
            category != WidgetGalleryCategory.MUSIC
        ) {
            emptyList()
        } else {
            installedProviders.filter { entry ->
                val catMatches = when (category) {
                    WidgetGalleryCategory.ALL, WidgetGalleryCategory.ANDROID_SYSTEM -> true
                    WidgetGalleryCategory.CLOCK -> entry.widgetName.contains("clock", true) || entry.appName.contains("clock", true)
                    WidgetGalleryCategory.CALENDAR -> entry.widgetName.contains("calendar", true) || entry.appName.contains("calendar", true)
                    WidgetGalleryCategory.WEATHER -> entry.widgetName.contains("weather", true) || entry.appName.contains("weather", true)
                    WidgetGalleryCategory.BATTERY -> entry.widgetName.contains("battery", true)
                    WidgetGalleryCategory.MUSIC -> entry.widgetName.contains("music", true) || entry.widgetName.contains("player", true) || entry.appName.contains("spotify", true)
                    WidgetGalleryCategory.SEARCH -> entry.widgetName.contains("search", true) || entry.appName.contains("search", true)
                    else -> false
                }
                val qMatches = searchQuery.isBlank() ||
                    entry.widgetName.contains(searchQuery, ignoreCase = true) ||
                    entry.appName.contains(searchQuery, ignoreCase = true)
                catMatches && qMatches
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Color(0xFF08090B)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .padding(bottom = 20.dp)
        ) {
            val activeTarget = placementTarget
            if (activeTarget != null) {
                WidgetPlacementFlowStep(
                    target = activeTarget,
                    currentWidgets = currentWidgets,
                    occupiedIconCells = occupiedIconCells,
                    preferredPage = preferredPage,
                    cols = cols,
                    rows = rows,
                    pages = pages,
                    accent = accent,
                    primaryText = primaryText,
                    secondaryText = secondaryText,
                    weatherState = weatherState,
                    mediaState = mediaState,
                    telemetry = telemetry,
                    focusTimerSeconds = focusTimerSeconds,
                    focusTimerRunning = focusTimerRunning,
                    installedApps = installedApps,
                    onBackToGallery = { placementTarget = null },
                    onConfirmPlacement = { colSpan, rowSpan, slot ->
                        when (activeTarget) {
                            is GalleryPlacementTarget.Custom -> onAddCustomWidget(activeTarget.type, colSpan, rowSpan, slot)
                            is GalleryPlacementTarget.SystemProvider -> onLaunchSystemWidgetBind(activeTarget.entry.info, colSpan, rowSpan, slot)
                        }
                        placementTarget = null
                    }
                )
            } else {
                // Gallery Top Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Widget Gallery",
                            style = MaterialTheme.typography.titleLarge,
                            color = primaryText
                        )
                        Text(
                            text = "${installedProviders.size} system widgets · ${customWidgetTypes.size} Obsidian widgets",
                            style = MaterialTheme.typography.labelSmall,
                            color = secondaryText
                        )
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.testTag("widget_gallery_close_btn")) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close Gallery", tint = primaryText)
                    }
                }

                Spacer(Modifier.height(8.dp))

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search Android & custom widgets...", color = secondaryText) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = secondaryText) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("widget_gallery_search_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = primaryText,
                        unfocusedTextColor = primaryText,
                        focusedBorderColor = accent,
                        unfocusedBorderColor = Color.White.copy(alpha = 0.16f)
                    )
                )

                Spacer(Modifier.height(8.dp))

                // Category Chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    WidgetGalleryCategory.entries.forEach { cat ->
                        ObsidianFilterChip(
                            label = cat.label,
                            selected = category == cat,
                            onClick = { category = cat },
                            modifier = Modifier.testTag("gallery_cat_${cat.name}")
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // 1. Real Installed Android System & App Widgets
                    if (category == WidgetGalleryCategory.ALL || category == WidgetGalleryCategory.ANDROID_SYSTEM || filteredProviders.isNotEmpty()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "INSTALLED ANDROID WIDGETS (${filteredProviders.size})",
                                style = MaterialTheme.typography.labelLarge,
                                color = accent
                            )
                            Text(
                                text = "System Picker",
                                style = MaterialTheme.typography.labelSmall,
                                color = primaryText,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(Color.White.copy(alpha = 0.08f))
                                    .clickable { onOpenOsWidgetPicker() }
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                                    .testTag("system_appwidget_picker_card")
                            )
                        }

                        if (filteredProviders.isEmpty()) {
                            ObsidianGlassSurface(modifier = Modifier.fillMaxWidth(), contentPadding = 12.dp) {
                                Text(
                                    text = "No installed third-party Android AppWidgets matched. Tap System Picker to browse OS widget providers.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = secondaryText
                                )
                            }
                        } else {
                            filteredProviders.forEach { entry ->
                                SystemProviderGalleryCard(
                                    entry = entry,
                                    accent = accent,
                                    primaryText = primaryText,
                                    secondaryText = secondaryText,
                                    onAdd = { placementTarget = GalleryPlacementTarget.SystemProvider(entry) }
                                )
                            }
                        }
                    }

                    // 2. Obsidian Custom Widgets
                    if (filteredCustom.isNotEmpty()) {
                        Text(
                            text = "OBSIDIAN LAUNCHER WIDGETS (${filteredCustom.size})",
                            style = MaterialTheme.typography.labelLarge,
                            color = accent
                        )
                        filteredCustom.forEach { wType ->
                            val sizes = remember(wType, cols, rows) {
                                WidgetGridLayoutEngine.supportedSizePresetsFor(wType, cols, rows)
                            }
                            CustomWidgetGalleryCard(
                                widgetType = wType,
                                sizes = sizes,
                                weatherState = weatherState,
                                mediaState = mediaState,
                                telemetry = telemetry,
                                focusTimerSeconds = focusTimerSeconds,
                                focusTimerRunning = focusTimerRunning,
                                installedApps = installedApps,
                                accent = accent,
                                primaryText = primaryText,
                                secondaryText = secondaryText,
                                onAdd = { placementTarget = GalleryPlacementTarget.Custom(wType) }
                            )
                        }
                    }

                    if (filteredCustom.isEmpty() && filteredProviders.isEmpty()) {
                        ObsidianGlassSurface(modifier = Modifier.fillMaxWidth(), contentPadding = 16.dp) {
                            Text(
                                text = "No widgets match \"$searchQuery\". Try another keyword or category.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = secondaryText
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SystemProviderGalleryCard(
    entry: InstalledSystemWidgetEntry,
    accent: Color,
    primaryText: Color,
    secondaryText: Color,
    onAdd: () -> Unit
) {
    val context = LocalContext.current
    val previewBitmap = remember(entry.info.provider) {
        runCatching {
            val d = entry.info.loadPreviewImage(context, 0) ?: entry.info.loadIcon(context, 0)
            d?.toBitmap(width = 160, height = 160)?.asImageBitmap()
        }.getOrNull()
    }
    ObsidianGlassSurface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("gallery_sys_${entry.info.provider.className}"),
        cornerRadiusOverride = 18f,
        contentPadding = 12.dp,
        onClick = onAdd
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF101113))
                    .border(0.8.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                if (previewBitmap != null) {
                    Image(
                        bitmap = previewBitmap,
                        contentDescription = entry.widgetName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(Icons.Rounded.Widgets, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = entry.widgetName,
                    style = MaterialTheme.typography.titleSmall,
                    color = primaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${entry.appName} · ${entry.supportedSizes.joinToString(" · ") { "${it.first}×${it.second}" }}",
                    style = MaterialTheme.typography.labelSmall,
                    color = secondaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            ObsidianActionPill(
                label = "Add",
                icon = Icons.Rounded.Add,
                filledAccent = true,
                onClick = onAdd
            )
        }
    }
}

@Composable
private fun CustomWidgetGalleryCard(
    widgetType: WidgetType,
    sizes: List<Pair<Int, Int>>,
    weatherState: WeatherDataState,
    mediaState: MediaTrackState,
    telemetry: SystemTelemetrySnapshot,
    focusTimerSeconds: Int,
    focusTimerRunning: Boolean,
    installedApps: List<InstalledApp>,
    accent: Color,
    primaryText: Color,
    secondaryText: Color,
    onAdd: () -> Unit
) {
    val previewHeight = when {
        widgetType.defaultRows >= 3 -> 142.dp
        widgetType.defaultRows == 2 -> 108.dp
        else -> 76.dp
    }
    ObsidianGlassSurface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("widget_gallery_${widgetType.name}"),
        cornerRadiusOverride = 18f,
        contentPadding = 12.dp,
        onClick = onAdd
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = widgetType.displayName,
                        style = MaterialTheme.typography.titleSmall,
                        color = primaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Obsidian Launcher · ${widgetType.category.displayName} · Sizes: ${sizes.joinToString(", ") { "${it.first}×${it.second}" }}",
                        style = MaterialTheme.typography.labelSmall,
                        color = secondaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.width(8.dp))
                ObsidianActionPill(
                    label = "Add",
                    icon = Icons.Rounded.Add,
                    filledAccent = true,
                    onClick = onAdd,
                    modifier = Modifier.testTag("gallery_add_${widgetType.name}")
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(previewHeight)
            ) {
                ObsidianWidgetCard(
                    widget = PlacedWidget(
                        id = "gal_preview_${widgetType.name}",
                        type = widgetType,
                        colSpan = widgetType.defaultCols,
                        rowSpan = widgetType.defaultRows,
                        style = WidgetStyleConfig(useGlobalAppearance = false, textSizeScale = 0.85f, paddingDp = 10f)
                    ),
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
    }
}

@Composable
private fun WidgetPlacementFlowStep(
    target: GalleryPlacementTarget,
    currentWidgets: List<PlacedWidget>,
    occupiedIconCells: List<OccupiedCell>,
    preferredPage: Int,
    cols: Int,
    rows: Int,
    pages: Int,
    accent: Color,
    primaryText: Color,
    secondaryText: Color,
    weatherState: WeatherDataState,
    mediaState: MediaTrackState,
    telemetry: SystemTelemetrySnapshot,
    focusTimerSeconds: Int,
    focusTimerRunning: Boolean,
    installedApps: List<InstalledApp>,
    onBackToGallery: () -> Unit,
    onConfirmPlacement: (colSpan: Int, rowSpan: Int, slot: GridCellRect) -> Unit
) {
    val widgetTitle: String
    val appTitle: String
    val availableSizes: List<Pair<Int, Int>>
    val customType: WidgetType?
    when (target) {
        is GalleryPlacementTarget.Custom -> {
            widgetTitle = target.type.displayName
            appTitle = "Obsidian Launcher · ${target.type.category.displayName}"
            availableSizes = WidgetGridLayoutEngine.supportedSizePresetsFor(target.type, cols, rows)
            customType = target.type
        }
        is GalleryPlacementTarget.SystemProvider -> {
            widgetTitle = target.entry.widgetName
            appTitle = target.entry.appName
            availableSizes = target.entry.supportedSizes
            customType = null
        }
    }

    var chosenSize by remember(target) { mutableStateOf(availableSizes.first()) }
    var chosenPage by remember(preferredPage) { mutableIntStateOf(preferredPage.coerceIn(0, pages - 1)) }

    val availableSlotsOnPage = remember(currentWidgets, occupiedIconCells, chosenPage, chosenSize, cols, rows) {
        WidgetGridLayoutEngine.findAvailableSlots(
            widgets = currentWidgets,
            cols = cols,
            rows = rows,
            pageCount = pages,
            colSpan = chosenSize.first,
            rowSpan = chosenSize.second,
            occupiedCells = occupiedIconCells
        ).filter { it.pageIndex == chosenPage }
    }

    val allSlots = remember(currentWidgets, occupiedIconCells, chosenSize, cols, rows, pages) {
        WidgetGridLayoutEngine.findAvailableSlots(
            widgets = currentWidgets,
            cols = cols,
            rows = rows,
            pageCount = pages,
            colSpan = chosenSize.first,
            rowSpan = chosenSize.second,
            occupiedCells = occupiedIconCells
        )
    }

    var selectedSlot by remember(chosenPage, chosenSize, allSlots) {
        mutableStateOf(
            availableSlotsOnPage.firstOrNull()
                ?: allSlots.firstOrNull()
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Place · $widgetTitle", style = MaterialTheme.typography.titleLarge, color = primaryText)
                Text(appTitle, style = MaterialTheme.typography.labelSmall, color = secondaryText)
            }
            IconButton(onClick = onBackToGallery) {
                Icon(Icons.Rounded.Close, contentDescription = "Back to Gallery", tint = primaryText)
            }
        }

        if (customType != null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(104.dp)
            ) {
                ObsidianWidgetCard(
                    widget = PlacedWidget(
                        id = "place_preview",
                        type = customType,
                        colSpan = chosenSize.first,
                        rowSpan = chosenSize.second,
                        style = WidgetStyleConfig(useGlobalAppearance = false, textSizeScale = 0.85f)
                    ),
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

        if (availableSizes.size > 1) {
            Text("1. SELECT SIZE", style = MaterialTheme.typography.labelLarge, color = accent)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                availableSizes.forEach { size ->
                    ObsidianFilterChip(
                        label = "${size.first}×${size.second}",
                        selected = chosenSize == size,
                        onClick = { chosenSize = size },
                        modifier = Modifier.testTag("gallery_size_${size.first}x${size.second}")
                    )
                }
            }
        }

        Text("2. PICK FREE HOME POSITION", style = MaterialTheme.typography.labelLarge, color = accent)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            for (p in 0 until pages) {
                val countOnP = allSlots.count { it.pageIndex == p }
                ObsidianFilterChip(
                    label = "Page ${p + 1} ($countOnP free)",
                    selected = chosenPage == p,
                    onClick = {
                        chosenPage = p
                        selectedSlot = allSlots.firstOrNull { it.pageIndex == p } ?: selectedSlot
                    },
                    modifier = Modifier.testTag("gallery_page_$p")
                )
            }
        }

        // Visual Grid Occupancy Selector for chosenPage
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(Color(0xFF000000))
                .border(0.8.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(18.dp))
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            for (r in 0 until rows) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    for (c in 0 until cols) {
                        val isWidgetBusy = currentWidgets.any { w ->
                            w.pageIndex == chosenPage &&
                                c in w.gridCol until (w.gridCol + w.colSpan) &&
                                r in w.gridRow until (w.gridRow + w.rowSpan)
                        }
                        val isIconBusy = occupiedIconCells.any {
                            it.pageIndex == chosenPage && it.col == c && it.row == r
                        }
                        val isCellBusy = isWidgetBusy || isIconBusy
                        val canStartHere = WidgetGridLayoutEngine.canPlaceWidget(
                            currentWidgets, chosenPage, c, r,
                            chosenSize.first, chosenSize.second, cols, rows,
                            occupiedCells = occupiedIconCells
                        )
                        val isInSelectedSpan = selectedSlot?.let { sel ->
                            sel.pageIndex == chosenPage &&
                                c in sel.col until (sel.col + sel.colSpan) &&
                                r in sel.row until (sel.row + sel.rowSpan)
                        } == true

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1.45f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    when {
                                        isInSelectedSpan -> accent.copy(alpha = 0.28f)
                                        isCellBusy -> Color.White.copy(alpha = 0.05f)
                                        canStartHere -> Color.White.copy(alpha = 0.12f)
                                        else -> Color.White.copy(alpha = 0.03f)
                                    }
                                )
                                .border(
                                    width = if (isInSelectedSpan) 1.5.dp else 0.7.dp,
                                    color = when {
                                        isInSelectedSpan -> accent
                                        canStartHere -> Color.White.copy(alpha = 0.32f)
                                        else -> Color.White.copy(alpha = 0.10f)
                                    },
                                    shape = RoundedCornerShape(10.dp)
                                )
                                .clickable(enabled = canStartHere) {
                                    selectedSlot = GridCellRect(chosenPage, c, r, chosenSize.first, chosenSize.second)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = when {
                                    isInSelectedSpan -> "✓"
                                    isCellBusy -> "•"
                                    canStartHere -> "${c + 1},${r + 1}"
                                    else -> ""
                                },
                                fontSize = 10.sp,
                                fontWeight = if (isInSelectedSpan) FontWeight.Bold else FontWeight.Normal,
                                color = if (isInSelectedSpan) accent else secondaryText
                            )
                        }
                    }
                }
            }
        }

        val finalSlot = selectedSlot
        if (finalSlot == null) {
            Text(
                text = "No free ${chosenSize.first}×${chosenSize.second} space fits on any page. Select a smaller size or remove a widget.",
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFFD0D0D0)
            )
        } else {
            Text(
                text = "Will place at Page ${finalSlot.pageIndex + 1}, Col ${finalSlot.col + 1}, Row ${finalSlot.row + 1} (${chosenSize.first}×${chosenSize.second})",
                style = MaterialTheme.typography.labelSmall,
                color = accent
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ObsidianActionPill(
                label = "Cancel",
                onClick = onBackToGallery,
                modifier = Modifier.weight(1f)
            )
            ObsidianActionPill(
                label = "Add",
                icon = Icons.Rounded.Add,
                filledAccent = true,
                onClick = {
                    if (finalSlot != null) {
                        onConfirmPlacement(chosenSize.first, chosenSize.second, finalSlot)
                    }
                },
                modifier = Modifier
                    .weight(1.4f)
                    .testTag("gallery_confirm_add_btn")
            )
        }
    }
}

private fun loadInstalledSystemWidgets(
    context: Context,
    appWidgetManager: AppWidgetManager?,
    gridCols: Int,
    gridRows: Int
): List<InstalledSystemWidgetEntry> {
    if (appWidgetManager == null) return emptyList()
    val pm: PackageManager = context.packageManager
    val providers = runCatching { appWidgetManager.installedProviders }.getOrNull().orEmpty()
    return providers.mapNotNull { info ->
        runCatching {
            val widgetLabel = info.loadLabel(pm).orEmpty().ifBlank { info.provider.shortClassName }
            val appLabel = runCatching {
                val ai = pm.getApplicationInfo(info.provider.packageName, 0)
                pm.getApplicationLabel(ai).toString()
            }.getOrDefault(info.provider.packageName)

            val (defCols, defRows) = estimateWidgetCells(info, gridCols, gridRows)
            val sizes = buildList {
                add(defCols to defRows)
                val horiz = (info.resizeMode and AppWidgetProviderInfo.RESIZE_HORIZONTAL) != 0
                val vert = (info.resizeMode and AppWidgetProviderInfo.RESIZE_VERTICAL) != 0
                if (horiz && defCols < gridCols) add((defCols + 1).coerceAtMost(gridCols) to defRows)
                if (vert && defRows < gridRows) add(defCols to (defRows + 1).coerceAtMost(gridRows))
                if (horiz && vert && (gridCols >= 4 && gridRows >= 2)) add(gridCols.coerceAtMost(4) to 2)
            }.distinct()

            InstalledSystemWidgetEntry(
                info = info,
                widgetName = widgetLabel,
                appName = appLabel,
                defaultCols = defCols,
                defaultRows = defRows,
                supportedSizes = sizes
            )
        }.getOrNull()
    }.sortedWith(compareBy<InstalledSystemWidgetEntry> { it.appName.lowercase() }.thenBy { it.widgetName.lowercase() })
}

private fun estimateWidgetCells(info: AppWidgetProviderInfo, gridCols: Int, gridRows: Int): Pair<Int, Int> {
    val c = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && info.targetCellWidth > 0) {
        info.targetCellWidth
    } else {
        ((info.minWidth + 30) / 70).coerceAtLeast(1)
    }
    val r = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && info.targetCellHeight > 0) {
        info.targetCellHeight
    } else {
        ((info.minHeight + 30) / 70).coerceAtLeast(1)
    }
    return c.coerceIn(1, gridCols) to r.coerceIn(1, gridRows)
}
