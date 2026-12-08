package com.example.ui.screens

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.OpenWith
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.core.model.GridCellRect
import com.example.core.model.ObsidianLauncherState
import com.example.core.model.OccupiedCell
import com.example.core.model.PlacedWidget
import com.example.core.model.PlacementValidation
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
import com.example.ui.components.WallpaperBackdrop
import com.example.ui.components.WidgetSelectionHandlesOverlay
import com.example.ui.components.computeDraggedSpan
import com.example.ui.theme.toComposeColor
import com.example.ui.widgets.ObsidianAppWidgetHost
import com.example.ui.widgets.ObsidianWidgetCard
import java.util.UUID
import kotlin.math.roundToInt

private enum class StudioToolPanel {
    NONE,
    RESIZE,
    POSITION
}

private data class PendingSystemBind(
    val info: AppWidgetProviderInfo?,
    val colSpan: Int,
    val rowSpan: Int,
    val slot: GridCellRect?
)

@Composable
fun WidgetStudioScreen(
    state: ObsidianLauncherState,
    installedApps: List<InstalledApp> = emptyList(),
    occupiedIconCells: List<OccupiedCell> = emptyList(),
    weatherState: WeatherDataState,
    mediaState: MediaTrackState,
    telemetry: SystemTelemetrySnapshot,
    focusTimerSeconds: Int,
    focusTimerRunning: Boolean,
    appWidgetHost: ObsidianAppWidgetHost?,
    appWidgetManager: AppWidgetManager?,
    initialEditingWidget: PlacedWidget? = null,
    openGalleryOnStart: Boolean = false,
    onCommitStudioWidgets: (List<PlacedWidget>) -> Unit,
    onEmitMessage: (String) -> Unit,
    onBack: () -> Unit
) {
    val a = state.appearance
    val accent = a.accentColorHex.toComposeColor()
    val primaryText = a.primaryTextColorHex.toComposeColor()
    val secondaryText = a.secondaryTextColorHex.toComposeColor()

    val gridCols = state.homeScreen.gridColumns.coerceIn(3, 6)
    val gridRows = state.homeScreen.gridRows.coerceIn(4, 7)
    val pageCount = state.homeScreen.pageCount.coerceAtLeast(1)

    // Session draft state — only committed when the user clicks the single Apply button
    var draftWidgets by remember { mutableStateOf(state.widgets) }
    var currentPreviewPage by remember {
        mutableIntStateOf((initialEditingWidget?.pageIndex ?: 0).coerceIn(0, pageCount - 1))
    }
    var selectedWidgetId by remember {
        mutableStateOf(
            initialEditingWidget?.id
                ?: state.widgets.firstOrNull { it.pageIndex == 0 }?.id
                ?: state.widgets.firstOrNull()?.id
        )
    }
    var activeToolPanel by remember { mutableStateOf(StudioToolPanel.NONE) }
    var showGallerySheet by remember(initialEditingWidget, openGalleryOnStart) {
        mutableStateOf(openGalleryOnStart)
    }
    var showCustomizeSheet by remember { mutableStateOf(initialEditingWidget != null) }
    var feedbackMessage by remember { mutableStateOf<String?>(null) }
    var suggestedSlotBanner by remember { mutableStateOf<Pair<String, GridCellRect>?>(null) }
    var pendingSystemBind by remember { mutableStateOf<PendingSystemBind?>(null) }

    val hasPendingChanges = draftWidgets != state.widgets
    val selectedWidget = draftWidgets.firstOrNull { it.id == selectedWidgetId }

    // Keep draft synced with external persisted updates only while clean
    LaunchedEffect(state.widgets) {
        if (!hasPendingChanges) {
            draftWidgets = state.widgets
            if (selectedWidgetId != null && state.widgets.none { it.id == selectedWidgetId }) {
                selectedWidgetId = state.widgets.firstOrNull { it.pageIndex == currentPreviewPage }?.id
                    ?: state.widgets.firstOrNull()?.id
            }
        }
    }

    fun releaseDraftOnlyAppWidgetIds(targetWidgets: List<PlacedWidget>) {
        val committedIds = state.widgets.mapNotNull { it.appWidgetId.takeIf { id -> id >= 0 } }.toSet()
        targetWidgets.forEach { w ->
            if (w.appWidgetId >= 0 && w.appWidgetId !in committedIds) {
                appWidgetHost?.unregisterLongPressHandler(w.appWidgetId)
                runCatching { appWidgetHost?.deleteAppWidgetId(w.appWidgetId) }
            }
        }
    }

    fun closeStudio() {
        releaseDraftOnlyAppWidgetIds(draftWidgets)
        onBack()
    }

    BackHandler { closeStudio() }

    fun commitBoundSystemWidget(widgetId: Int) {
        if (widgetId < 0) return
        if (draftWidgets.any { it.appWidgetId == widgetId }) {
            feedbackMessage = "AppWidget is already placed."
            pendingSystemBind = null
            return
        }
        val bindInfo = pendingSystemBind
        val colSpan = (bindInfo?.colSpan ?: 4).coerceIn(1, gridCols)
        val rowSpan = (bindInfo?.rowSpan ?: 2).coerceIn(1, gridRows)
        val targetSlot = bindInfo?.slot?.takeIf { s ->
            WidgetGridLayoutEngine.canPlaceWidget(
                draftWidgets, s.pageIndex, s.col, s.row, colSpan, rowSpan,
                gridCols, gridRows, occupiedCells = occupiedIconCells
            )
        } ?: WidgetGridLayoutEngine.findFirstFreeSlot(
            draftWidgets, currentPreviewPage, gridCols, gridRows, colSpan, rowSpan,
            pageCount, occupiedCells = occupiedIconCells
        )

        pendingSystemBind = null
        if (targetSlot == null) {
            runCatching { appWidgetHost?.deleteAppWidgetId(widgetId) }
            val msg = "No free ${colSpan}×${rowSpan} slot available. Remove a widget or add a page."
            feedbackMessage = msg
            onEmitMessage(msg)
            return
        }

        val created = PlacedWidget(
            id = "w_${UUID.randomUUID().toString().take(8)}",
            type = WidgetType.ANDROID_APP_WIDGET,
            pageIndex = targetSlot.pageIndex,
            gridCol = targetSlot.col,
            gridRow = targetSlot.row,
            colSpan = colSpan,
            rowSpan = rowSpan,
            appWidgetId = widgetId,
            style = WidgetStyleConfig(useGlobalAppearance = false)
        )
        draftWidgets = draftWidgets + created
        currentPreviewPage = targetSlot.pageIndex
        selectedWidgetId = created.id
        suggestedSlotBanner = null
        feedbackMessage = "Added Android widget at Page ${targetSlot.pageIndex + 1}. Tap Apply to save."
    }

    val appWidgetConfigureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val widgetId = result.data?.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, -1) ?: -1
        if (result.resultCode == Activity.RESULT_OK && widgetId >= 0) {
            commitBoundSystemWidget(widgetId)
        } else {
            if (widgetId >= 0) runCatching { appWidgetHost?.deleteAppWidgetId(widgetId) }
            pendingSystemBind = null
        }
    }

    val appWidgetBindLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val widgetId = result.data?.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, -1) ?: -1
        if (result.resultCode == Activity.RESULT_OK && widgetId >= 0) {
            val info = pendingSystemBind?.info ?: appWidgetManager?.getAppWidgetInfo(widgetId)
            if (info?.configure != null) {
                val cfgIntent = Intent(AppWidgetManager.ACTION_APPWIDGET_CONFIGURE).apply {
                    component = info.configure
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
                }
                runCatching { appWidgetConfigureLauncher.launch(cfgIntent) }
                    .onFailure { commitBoundSystemWidget(widgetId) }
            } else {
                commitBoundSystemWidget(widgetId)
            }
        } else {
            if (widgetId >= 0) runCatching { appWidgetHost?.deleteAppWidgetId(widgetId) }
            pendingSystemBind = null
        }
    }

    val appWidgetPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val widgetId = result.data?.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, -1) ?: -1
        if (result.resultCode == Activity.RESULT_OK && widgetId >= 0) {
            val info = appWidgetManager?.getAppWidgetInfo(widgetId)
            if (info == null) {
                commitBoundSystemWidget(widgetId)
            } else {
                val bound = runCatching {
                    appWidgetManager.bindAppWidgetIdIfAllowed(widgetId, info.provider)
                }.getOrDefault(false)
                if (bound) {
                    if (info.configure != null) {
                        val cfgIntent = Intent(AppWidgetManager.ACTION_APPWIDGET_CONFIGURE).apply {
                            component = info.configure
                            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
                        }
                        runCatching { appWidgetConfigureLauncher.launch(cfgIntent) }
                            .onFailure { commitBoundSystemWidget(widgetId) }
                    } else {
                        commitBoundSystemWidget(widgetId)
                    }
                } else {
                    val bindIntent = Intent(AppWidgetManager.ACTION_APPWIDGET_BIND).apply {
                        putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
                        putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, info.provider)
                    }
                    runCatching { appWidgetBindLauncher.launch(bindIntent) }
                        .onFailure {
                            runCatching { appWidgetHost?.deleteAppWidgetId(widgetId) }
                            onEmitMessage("Widget bind permission denied by Android")
                        }
                }
            }
        } else {
            if (widgetId >= 0) runCatching { appWidgetHost?.deleteAppWidgetId(widgetId) }
            pendingSystemBind = null
        }
    }

    fun tryMoveWidget(widgetId: String, targetPage: Int, targetCol: Int, targetRow: Int) {
        val target = draftWidgets.firstOrNull { it.id == widgetId } ?: return
        when (val validation = WidgetGridLayoutEngine.validateMove(
            draftWidgets, target, targetPage, targetCol, targetRow,
            gridCols, gridRows, pageCount, occupiedIconCells
        )) {
            PlacementValidation.Valid -> {
                draftWidgets = draftWidgets.map {
                    if (it.id == widgetId) it.copy(pageIndex = targetPage, gridCol = targetCol, gridRow = targetRow) else it
                }
                currentPreviewPage = targetPage
                suggestedSlotBanner = null
                feedbackMessage = "Moved to Page ${targetPage + 1} (${targetCol + 1},${targetRow + 1})."
            }
            is PlacementValidation.Invalid -> {
                feedbackMessage = validation.reason
                suggestedSlotBanner = validation.suggestion?.let { widgetId to it }
                onEmitMessage(validation.reason)
            }
        }
    }

    fun tryResizeWidget(widgetId: String, reqCols: Int, reqRows: Int) {
        val target = draftWidgets.firstOrNull { it.id == widgetId } ?: return
        val clampedCols = reqCols.coerceIn(1, gridCols)
        val clampedRows = reqRows.coerceIn(1, gridRows)
        val (validation, rect) = WidgetGridLayoutEngine.validateResize(
            draftWidgets, target, clampedCols, clampedRows,
            gridCols, gridRows, pageCount, occupiedIconCells
        )
        if (validation is PlacementValidation.Valid && rect != null) {
            draftWidgets = draftWidgets.map {
                if (it.id == widgetId) {
                    it.copy(
                        pageIndex = rect.pageIndex,
                        gridCol = rect.col,
                        gridRow = rect.row,
                        colSpan = rect.colSpan,
                        rowSpan = rect.rowSpan
                    )
                } else it
            }
            suggestedSlotBanner = null
            feedbackMessage = "Resized to ${rect.colSpan}×${rect.rowSpan}."
        } else if (validation is PlacementValidation.Invalid) {
            feedbackMessage = validation.reason
            suggestedSlotBanner = validation.suggestion?.let { widgetId to it }
            onEmitMessage(validation.reason)
        }
    }

    fun duplicateDraftWidget(widgetId: String) {
        val original = draftWidgets.firstOrNull { it.id == widgetId } ?: return
        if (original.type == WidgetType.ANDROID_APP_WIDGET || original.appWidgetId >= 0) {
            val msg = "Add another Android widget from + Add Widget"
            feedbackMessage = msg
            onEmitMessage(msg)
            return
        }
        val slot = WidgetGridLayoutEngine.findFirstFreeSlot(
            draftWidgets, original.pageIndex, gridCols, gridRows,
            original.colSpan, original.rowSpan, pageCount, occupiedCells = occupiedIconCells
        )
        if (slot == null) {
            val msg = "No free ${original.colSpan}×${original.rowSpan} space to duplicate ${original.type.displayName}."
            feedbackMessage = msg
            onEmitMessage(msg)
            return
        }
        val copy = original.copy(
            id = "w_${UUID.randomUUID().toString().take(8)}",
            pageIndex = slot.pageIndex,
            gridCol = slot.col,
            gridRow = slot.row,
            appWidgetId = -1
        )
        draftWidgets = draftWidgets + copy
        currentPreviewPage = slot.pageIndex
        selectedWidgetId = copy.id
        suggestedSlotBanner = null
        feedbackMessage = "Duplicated on Page ${slot.pageIndex + 1}."
    }

    fun deleteDraftWidget(widgetId: String) {
        val removed = draftWidgets.firstOrNull { it.id == widgetId } ?: return
        val committedIds = state.widgets.mapNotNull { it.appWidgetId.takeIf { id -> id >= 0 } }.toSet()
        if (removed.appWidgetId >= 0 && removed.appWidgetId !in committedIds) {
            appWidgetHost?.unregisterLongPressHandler(removed.appWidgetId)
            runCatching { appWidgetHost?.deleteAppWidgetId(removed.appWidgetId) }
        }
        draftWidgets = draftWidgets.filterNot { it.id == widgetId }
        if (selectedWidgetId == widgetId) {
            selectedWidgetId = draftWidgets.firstOrNull { it.pageIndex == currentPreviewPage }?.id
                ?: draftWidgets.firstOrNull()?.id
        }
        suggestedSlotBanner = null
        feedbackMessage = "Removed ${removed.customTitle.ifBlank { removed.type.displayName }}. Tap Apply to save."
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(a.backgroundColorHex.toComposeColor())
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        // TOP: Clean Widget Studio Header + Close button
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Widget Studio",
                    style = MaterialTheme.typography.headlineMedium,
                    color = primaryText
                )
                Text(
                    text = "${draftWidgets.size} active · Page ${currentPreviewPage + 1} of $pageCount",
                    style = MaterialTheme.typography.labelMedium,
                    color = secondaryText
                )
            }
            IconButton(
                onClick = { closeStudio() },
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.White.copy(alpha = 0.055f))
                    .border(0.8.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(14.dp))
                    .testTag("header_back_button")
            ) {
                Icon(Icons.Rounded.Close, contentDescription = "Close Widget Studio", tint = primaryText)
            }
        }

        // MAIN: Current Home Screen Interactive Preview + Contextual Tool Panel
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Page Switcher Strip & Selected Widget Quick Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                for (p in 0 until pageCount) {
                    val countOnPage = draftWidgets.count { it.pageIndex == p }
                    ObsidianFilterChip(
                        label = "Page ${p + 1} ($countOnPage)",
                        selected = currentPreviewPage == p,
                        onClick = {
                            currentPreviewPage = p
                            if (selectedWidget?.pageIndex != p) {
                                selectedWidgetId = draftWidgets.firstOrNull { it.pageIndex == p }?.id ?: selectedWidgetId
                            }
                        },
                        modifier = Modifier.testTag("studio_preview_page_$p")
                    )
                }
            }

            // Live Home Screen Preview Frame
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(24.dp))
                    .testTag("widget_studio_home_preview")
            ) {
                WallpaperBackdrop(wallpaper = state.wallpaper, modifier = Modifier.fillMaxSize())
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.24f))
                        .padding(10.dp)
                ) {
                    StudioInteractiveGridPreview(
                        widgetsOnPage = draftWidgets.filter { it.pageIndex == currentPreviewPage },
                        allWidgets = draftWidgets,
                        occupiedCellsOnPage = occupiedIconCells.filter { it.pageIndex == currentPreviewPage },
                        allOccupiedCells = occupiedIconCells,
                        pageIndex = currentPreviewPage,
                        gridCols = gridCols,
                        gridRows = gridRows,
                        pageCount = pageCount,
                        selectedWidgetId = selectedWidgetId,
                        accent = accent,
                        weatherState = weatherState,
                        mediaState = mediaState,
                        telemetry = telemetry,
                        focusTimerSeconds = focusTimerSeconds,
                        focusTimerRunning = focusTimerRunning,
                        installedApps = installedApps,
                        appWidgetHost = appWidgetHost,
                        appWidgetManager = appWidgetManager,
                        onSelectWidget = { widget ->
                            selectedWidgetId = widget.id
                            feedbackMessage = null
                        },
                        onMoveWidget = { id, col, row -> tryMoveWidget(id, currentPreviewPage, col, row) },
                        onResizeWidget = { id, cSpan, rSpan -> tryResizeWidget(id, cSpan, rSpan) }
                    )
                }
            }

            // Selected Widget Quick Bar + Validation / Suggestion Feedback
            if (selectedWidget != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.White.copy(alpha = 0.055f))
                        .border(0.8.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(14.dp))
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = selectedWidget.customTitle.ifBlank { selectedWidget.type.displayName },
                            style = MaterialTheme.typography.labelLarge,
                            color = primaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Page ${selectedWidget.pageIndex + 1} · Cell (${selectedWidget.gridCol + 1},${selectedWidget.gridRow + 1}) · Size ${selectedWidget.colSpan}×${selectedWidget.rowSpan}",
                            style = MaterialTheme.typography.labelSmall,
                            color = secondaryText
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        if (selectedWidget.type != WidgetType.ANDROID_APP_WIDGET && selectedWidget.appWidgetId < 0) {
                            IconButton(
                                onClick = { duplicateDraftWidget(selectedWidget.id) },
                                modifier = Modifier
                                    .size(40.dp)
                                    .testTag("studio_selected_duplicate_btn")
                            ) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = "Duplicate Widget", tint = primaryText, modifier = Modifier.size(18.dp))
                            }
                        }
                        IconButton(
                            onClick = { deleteDraftWidget(selectedWidget.id) },
                            modifier = Modifier
                                .size(40.dp)
                                .testTag("studio_selected_delete_btn")
                        ) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Remove Widget", tint = secondaryText, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }

            if (feedbackMessage != null || suggestedSlotBanner != null) {
                ObsidianGlassSurface(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadiusOverride = 14f
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = feedbackMessage.orEmpty(),
                            style = MaterialTheme.typography.labelSmall,
                            color = primaryText,
                            modifier = Modifier.weight(1f)
                        )
                        val suggestionPair = suggestedSlotBanner
                        if (suggestionPair != null) {
                            Spacer(Modifier.width(8.dp))
                            ObsidianActionPill(
                                label = "Use Free Slot",
                                filledAccent = true,
                                onClick = {
                                    val (wId, slot) = suggestionPair
                                    draftWidgets = draftWidgets.map { w ->
                                        if (w.id == wId) {
                                            w.copy(
                                                pageIndex = slot.pageIndex,
                                                gridCol = slot.col,
                                                gridRow = slot.row,
                                                colSpan = slot.colSpan,
                                                rowSpan = slot.rowSpan
                                            )
                                        } else w
                                    }
                                    currentPreviewPage = slot.pageIndex
                                    suggestedSlotBanner = null
                                    feedbackMessage = "Placed at Page ${slot.pageIndex + 1} (${slot.col + 1},${slot.row + 1})."
                                }
                            )
                        }
                    }
                }
            }

            // Contextual Inline Tool Panel for Resize or Position
            AnimatedVisibility(visible = activeToolPanel != StudioToolPanel.NONE && selectedWidget != null) {
                if (selectedWidget != null) {
                    when (activeToolPanel) {
                        StudioToolPanel.RESIZE -> StudioResizePanel(
                            widget = selectedWidget,
                            gridCols = gridCols,
                            gridRows = gridRows,
                            accent = accent,
                            primaryText = primaryText,
                            secondaryText = secondaryText,
                            onResizeTo = { cols, rows -> tryResizeWidget(selectedWidget.id, cols, rows) }
                        )
                        StudioToolPanel.POSITION -> StudioPositionPanel(
                            widget = selectedWidget,
                            allWidgets = draftWidgets,
                            occupiedCells = occupiedIconCells,
                            gridCols = gridCols,
                            gridRows = gridRows,
                            pageCount = pageCount,
                            accent = accent,
                            primaryText = primaryText,
                            secondaryText = secondaryText,
                            onMoveTo = { p, c, r -> tryMoveWidget(selectedWidget.id, p, c, r) },
                            onAutoPlaceFreeSlot = {
                                val free = WidgetGridLayoutEngine.findNearestFreeSlot(
                                    draftWidgets, currentPreviewPage, selectedWidget.gridCol, selectedWidget.gridRow,
                                    gridCols, gridRows, selectedWidget.colSpan, selectedWidget.rowSpan, pageCount,
                                    excludeWidgetId = selectedWidget.id, occupiedCells = occupiedIconCells
                                )
                                if (free != null) {
                                    tryMoveWidget(selectedWidget.id, free.pageIndex, free.col, free.row)
                                } else {
                                    val msg = "No free ${selectedWidget.colSpan}×${selectedWidget.rowSpan} position available."
                                    feedbackMessage = msg
                                    onEmitMessage(msg)
                                }
                            }
                        )
                        StudioToolPanel.NONE -> Unit
                    }
                }
            }
        }

        // BOTTOM: Single Cancel + Apply bar when edits exist, plus clean 4-action bottom toolbar
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF08090B).copy(alpha = 0.94f))
                .border(0.8.dp, Color.White.copy(alpha = 0.14f))
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AnimatedVisibility(visible = hasPendingChanges) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ObsidianActionPill(
                        label = "Cancel",
                        onClick = {
                            releaseDraftOnlyAppWidgetIds(draftWidgets)
                            draftWidgets = state.widgets
                            selectedWidgetId = state.widgets.firstOrNull { it.pageIndex == currentPreviewPage }?.id
                                ?: state.widgets.firstOrNull()?.id
                            activeToolPanel = StudioToolPanel.NONE
                            suggestedSlotBanner = null
                            feedbackMessage = "Discarded unapplied changes."
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("widget_studio_cancel_btn")
                    )
                    ObsidianActionPill(
                        label = "Apply",
                        filledAccent = true,
                        onClick = {
                            onCommitStudioWidgets(draftWidgets)
                            activeToolPanel = StudioToolPanel.NONE
                            suggestedSlotBanner = null
                            feedbackMessage = "Saved widget layout to Home Screen."
                        },
                        modifier = Modifier
                            .weight(1.5f)
                            .testTag("widget_studio_apply_btn")
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StudioBottomToolButton(
                    icon = Icons.Rounded.Add,
                    label = "+ Add Widget",
                    selected = showGallerySheet,
                    accent = accent,
                    primaryText = primaryText,
                    modifier = Modifier
                        .weight(1.25f)
                        .testTag("widget_studio_add_btn"),
                    onClick = { showGallerySheet = true }
                )
                StudioBottomToolButton(
                    icon = Icons.Rounded.Palette,
                    label = "Customize",
                    selected = showCustomizeSheet,
                    enabled = selectedWidget != null,
                    accent = accent,
                    primaryText = primaryText,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("widget_studio_customize_btn"),
                    onClick = {
                        if (selectedWidget != null) {
                            showCustomizeSheet = true
                        } else {
                            onEmitMessage("Tap a widget in the preview or + Add Widget first")
                        }
                    }
                )
                StudioBottomToolButton(
                    icon = Icons.Rounded.AspectRatio,
                    label = "Resize",
                    selected = activeToolPanel == StudioToolPanel.RESIZE,
                    enabled = selectedWidget != null,
                    accent = accent,
                    primaryText = primaryText,
                    modifier = Modifier
                        .weight(0.95f)
                        .testTag("widget_studio_resize_btn"),
                    onClick = {
                        if (selectedWidget != null) {
                            activeToolPanel = if (activeToolPanel == StudioToolPanel.RESIZE) StudioToolPanel.NONE else StudioToolPanel.RESIZE
                        } else {
                            onEmitMessage("Select a widget in preview to resize")
                        }
                    }
                )
                StudioBottomToolButton(
                    icon = Icons.Rounded.OpenWith,
                    label = "Position",
                    selected = activeToolPanel == StudioToolPanel.POSITION,
                    enabled = selectedWidget != null,
                    accent = accent,
                    primaryText = primaryText,
                    modifier = Modifier
                        .weight(0.95f)
                        .testTag("widget_studio_position_btn"),
                    onClick = {
                        if (selectedWidget != null) {
                            activeToolPanel = if (activeToolPanel == StudioToolPanel.POSITION) StudioToolPanel.NONE else StudioToolPanel.POSITION
                        } else {
                            onEmitMessage("Select a widget in preview to position")
                        }
                    }
                )
            }
        }
    }

    if (showGallerySheet) {
        WidgetGallerySheet(
            state = state,
            currentWidgets = draftWidgets,
            occupiedIconCells = occupiedIconCells,
            preferredPage = currentPreviewPage,
            installedApps = installedApps,
            weatherState = weatherState,
            mediaState = mediaState,
            telemetry = telemetry,
            focusTimerSeconds = focusTimerSeconds,
            focusTimerRunning = focusTimerRunning,
            appWidgetManager = appWidgetManager,
            onDismiss = { showGallerySheet = false },
            onAddCustomWidget = { type, colSpan, rowSpan, slot ->
                val placed = PlacedWidget(
                    id = "w_${UUID.randomUUID().toString().take(8)}",
                    type = type,
                    pageIndex = slot.pageIndex,
                    gridCol = slot.col,
                    gridRow = slot.row,
                    colSpan = colSpan,
                    rowSpan = rowSpan,
                    style = WidgetStyleConfig(useGlobalAppearance = false)
                )
                draftWidgets = draftWidgets + placed
                currentPreviewPage = slot.pageIndex
                selectedWidgetId = placed.id
                suggestedSlotBanner = null
                feedbackMessage = "Added ${type.displayName} (${colSpan}×${rowSpan}) on Page ${slot.pageIndex + 1}. Tap Apply to save."
                showGallerySheet = false
            },
            onLaunchSystemWidgetBind = { providerInfo, colSpan, rowSpan, slot ->
                showGallerySheet = false
                if (appWidgetHost == null || appWidgetManager == null) {
                    onEmitMessage("Android AppWidget host unavailable")
                    return@WidgetGallerySheet
                }
                val id = runCatching { appWidgetHost.allocateAppWidgetId() }.getOrDefault(-1)
                if (id < 0) {
                    onEmitMessage("Could not allocate Android AppWidget ID")
                    return@WidgetGallerySheet
                }
                pendingSystemBind = PendingSystemBind(providerInfo, colSpan, rowSpan, slot)
                val bound = runCatching {
                    appWidgetManager.bindAppWidgetIdIfAllowed(id, providerInfo.provider)
                }.getOrDefault(false)
                if (bound) {
                    if (providerInfo.configure != null) {
                        val cfgIntent = Intent(AppWidgetManager.ACTION_APPWIDGET_CONFIGURE).apply {
                            component = providerInfo.configure
                            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
                        }
                        runCatching { appWidgetConfigureLauncher.launch(cfgIntent) }
                            .onFailure { commitBoundSystemWidget(id) }
                    } else {
                        commitBoundSystemWidget(id)
                    }
                } else {
                    val bindIntent = Intent(AppWidgetManager.ACTION_APPWIDGET_BIND).apply {
                        putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
                        putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, providerInfo.provider)
                    }
                    runCatching { appWidgetBindLauncher.launch(bindIntent) }
                        .onFailure {
                            runCatching { appWidgetHost.deleteAppWidgetId(id) }
                            pendingSystemBind = null
                            onEmitMessage("Android widget permission denied")
                        }
                }
            },
            onOpenOsWidgetPicker = {
                showGallerySheet = false
                if (appWidgetHost == null) {
                    onEmitMessage("AppWidgetHost unavailable")
                    return@WidgetGallerySheet
                }
                runCatching {
                    val id = appWidgetHost.allocateAppWidgetId()
                    pendingSystemBind = PendingSystemBind(null, 4.coerceAtMost(gridCols), 2.coerceAtMost(gridRows), null)
                    val pickIntent = Intent(AppWidgetManager.ACTION_APPWIDGET_PICK).apply {
                        putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
                    }
                    appWidgetPickerLauncher.launch(pickIntent)
                }.onFailure {
                    onEmitMessage("System AppWidget picker requires default home permission or OS support")
                }
            }
        )
    }

    if (showCustomizeSheet && selectedWidget != null) {
        WidgetEditorSheet(
            widgetType = selectedWidget.type,
            existingWidget = selectedWidget,
            initialStyle = selectedWidget.style,
            state = state,
            installedApps = installedApps,
            weatherState = weatherState,
            mediaState = mediaState,
            telemetry = telemetry,
            focusTimerSeconds = focusTimerSeconds,
            focusTimerRunning = focusTimerRunning,
            onDismiss = { showCustomizeSheet = false },
            onSaveNew = { _, _, _, _, _, _ -> showCustomizeSheet = false },
            onUpdateExisting = { id, transform ->
                draftWidgets = draftWidgets.map { w ->
                    if (w.id == id) transform(w) else w
                }
                suggestedSlotBanner = null
                feedbackMessage = "Updated style/content for ${selectedWidget.type.displayName}. Tap Apply to save."
            },
            onDuplicateExisting = { template ->
                duplicateDraftWidget(template.id)
            }
        )
    }
}

@Composable
private fun StudioInteractiveGridPreview(
    widgetsOnPage: List<PlacedWidget>,
    allWidgets: List<PlacedWidget>,
    occupiedCellsOnPage: List<OccupiedCell>,
    allOccupiedCells: List<OccupiedCell>,
    pageIndex: Int,
    gridCols: Int,
    gridRows: Int,
    pageCount: Int,
    selectedWidgetId: String?,
    accent: Color,
    weatherState: WeatherDataState,
    mediaState: MediaTrackState,
    telemetry: SystemTelemetrySnapshot,
    focusTimerSeconds: Int,
    focusTimerRunning: Boolean,
    installedApps: List<InstalledApp>,
    appWidgetHost: ObsidianAppWidgetHost?,
    appWidgetManager: AppWidgetManager?,
    onSelectWidget: (PlacedWidget) -> Unit,
    onMoveWidget: (String, Int, Int) -> Unit,
    onResizeWidget: (String, Int, Int) -> Unit
) {
    val density = LocalDensity.current
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val gapDp = 8.dp
        val gapPx = with(density) { gapDp.toPx() }
        val totalW = with(density) { maxWidth.toPx() }
        val totalH = with(density) { maxHeight.toPx() }
        val cellW = ((totalW - gapPx * (gridCols - 1)) / gridCols.toFloat()).coerceAtLeast(16f)
        val cellH = ((totalH - gapPx * (gridRows - 1)) / gridRows.toFloat()).coerceAtLeast(16f)
        val cellWDp = with(density) { cellW.toDp() }
        val cellHDp = with(density) { cellH.toDp() }

        // Subtle grid cell guides + Home app/folder occupancy markers
        Canvas(modifier = Modifier.fillMaxSize()) {
            for (r in 0 until gridRows) {
                for (c in 0 until gridCols) {
                    val x = c * (cellW + gapPx)
                    val y = r * (cellH + gapPx)
                    val isAppOccupied = occupiedCellsOnPage.any { it.col == c && it.row == r }
                    drawRect(
                        color = if (isAppOccupied) Color.White.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.025f),
                        topLeft = Offset(x, y),
                        size = androidx.compose.ui.geometry.Size(cellW, cellH)
                    )
                    drawRect(
                        color = Color.White.copy(alpha = if (isAppOccupied) 0.18f else 0.08f),
                        topLeft = Offset(x, y),
                        size = androidx.compose.ui.geometry.Size(cellW, cellH),
                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1f)
                    )
                }
            }
        }

        // Render widgets positioned strictly on their allocated grid cells
        widgetsOnPage.forEach { w ->
            val safeCol = w.gridCol.coerceIn(0, gridCols - 1)
            val safeRow = w.gridRow.coerceIn(0, gridRows - 1)
            val safeCSpan = w.colSpan.coerceIn(1, gridCols - safeCol)
            val safeRSpan = w.rowSpan.coerceIn(1, gridRows - safeRow)
            val isSelected = selectedWidgetId == w.id

            val baseX = safeCol * (cellW + gapPx)
            val baseY = safeRow * (cellH + gapPx)
            val boxW = (cellWDp * safeCSpan) + (gapDp * (safeCSpan - 1))
            val boxH = (cellHDp * safeRSpan) + (gapDp * (safeRSpan - 1))

            var dragMoveOffset by remember(w.id, safeCol, safeRow) { mutableStateOf(Offset.Zero) }
            var isMoveDragging by remember(w.id) { mutableStateOf(false) }

            var resizeActive by remember(w.id) { mutableStateOf(false) }
            var resizeDragX by remember(w.id) { mutableFloatStateOf(0f) }
            var resizeDragY by remember(w.id) { mutableFloatStateOf(0f) }
            var previewCols by remember(w.id, safeCSpan) { mutableIntStateOf(safeCSpan) }
            var previewRows by remember(w.id, safeRSpan) { mutableIntStateOf(safeRSpan) }

            // Drop/resize preview indicator
            if (isMoveDragging) {
                val targetC = (safeCol + (dragMoveOffset.x / (cellW + gapPx)).roundToInt())
                    .coerceIn(0, (gridCols - safeCSpan).coerceAtLeast(0))
                val targetR = (safeRow + (dragMoveOffset.y / (cellH + gapPx)).roundToInt())
                    .coerceIn(0, (gridRows - safeRSpan).coerceAtLeast(0))
                val isValid = WidgetGridLayoutEngine.canPlaceWidget(
                    allWidgets, pageIndex, targetC, targetR, safeCSpan, safeRSpan,
                    gridCols, gridRows, excludeWidgetId = w.id, occupiedCells = allOccupiedCells
                )
                val gx = targetC * (cellW + gapPx)
                val gy = targetR * (cellH + gapPx)
                Box(
                    modifier = Modifier
                        .offset { IntOffset(gx.roundToInt(), gy.roundToInt()) }
                        .width(boxW)
                        .height(boxH)
                        .zIndex(2f)
                        .clip(RoundedCornerShape(w.style.cornerRadiusDp.dp))
                        .background(if (isValid) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.65f))
                        .border(
                            1.8.dp,
                            if (isValid) accent else Color(0xFF787878),
                            RoundedCornerShape(w.style.cornerRadiusDp.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (isValid) "Drop (${targetC + 1},${targetR + 1})" else "Occupied",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isValid) Color.White else Color(0xFFD0D0D0)
                    )
                }
            }

            if (resizeActive) {
                val (resizeValidation, previewRect) = WidgetGridLayoutEngine.validateResize(
                    allWidgets, w, previewCols, previewRows, gridCols, gridRows, pageCount, allOccupiedCells
                )
                val pCol = previewRect?.col ?: safeCol
                val pRow = previewRect?.row ?: safeRow
                val pCols = previewRect?.colSpan ?: previewCols
                val pRows = previewRect?.rowSpan ?: previewRows
                val px = pCol * (cellW + gapPx)
                val py = pRow * (cellH + gapPx)
                val pw = (cellWDp * pCols) + (gapDp * (pCols - 1))
                val ph = (cellHDp * pRows) + (gapDp * (pRows - 1))
                val isValid = resizeValidation is PlacementValidation.Valid
                Box(
                    modifier = Modifier
                        .offset { IntOffset(px.roundToInt(), py.roundToInt()) }
                        .width(pw)
                        .height(ph)
                        .zIndex(2f)
                        .clip(RoundedCornerShape(w.style.cornerRadiusDp.dp))
                        .background(if (isValid) Color.White.copy(alpha = 0.10f) else Color.Black.copy(alpha = 0.65f))
                        .border(
                            1.8.dp,
                            if (isValid) accent else Color(0xFF787878),
                            RoundedCornerShape(w.style.cornerRadiusDp.dp)
                        )
                )
            }

            val resizeBlocked = if (resizeActive) {
                WidgetGridLayoutEngine.validateResize(
                    allWidgets, w, previewCols, previewRows, gridCols, gridRows, pageCount, allOccupiedCells
                ).first !is PlacementValidation.Valid
            } else false

            Box(
                modifier = Modifier
                    .offset {
                        IntOffset(
                            (baseX + dragMoveOffset.x).roundToInt(),
                            (baseY + dragMoveOffset.y).roundToInt()
                        )
                    }
                    .width(boxW)
                    .height(boxH)
                    .zIndex(if (isSelected || isMoveDragging || resizeActive) 4f else 1f)
                    .pointerInput(w.id, safeCol, safeRow, safeCSpan, safeRSpan) {
                        detectDragGestures(
                            onDragStart = {
                                onSelectWidget(w)
                                isMoveDragging = true
                                dragMoveOffset = Offset.Zero
                            },
                            onDragEnd = {
                                val deltaC = (dragMoveOffset.x / (cellW + gapPx)).roundToInt()
                                val deltaR = (dragMoveOffset.y / (cellH + gapPx)).roundToInt()
                                val targetC = (safeCol + deltaC).coerceIn(0, (gridCols - safeCSpan).coerceAtLeast(0))
                                val targetR = (safeRow + deltaR).coerceIn(0, (gridRows - safeRSpan).coerceAtLeast(0))
                                isMoveDragging = false
                                dragMoveOffset = Offset.Zero
                                if (targetC != safeCol || targetR != safeRow) {
                                    onMoveWidget(w.id, targetC, targetR)
                                }
                            },
                            onDragCancel = {
                                isMoveDragging = false
                                dragMoveOffset = Offset.Zero
                            },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                dragMoveOffset += dragAmount
                            }
                        )
                    }
                    .clickable { onSelectWidget(w) }
                    .testTag("studio_preview_widget_${w.id}")
            ) {
                ObsidianWidgetCard(
                    widget = w,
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
                    onDefaultTap = { onSelectWidget(w) },
                    installedApps = installedApps,
                    appWidgetHost = appWidgetHost,
                    appWidgetManager = appWidgetManager
                )
                if (isSelected) {
                    WidgetSelectionHandlesOverlay(
                        widgetId = w.id,
                        cornerRadiusDp = w.style.cornerRadiusDp,
                        accent = accent,
                        isBlocked = resizeBlocked,
                        badgeLabel = if (resizeActive) {
                            if (resizeBlocked) "${previewCols}×${previewRows} · Occupied" else "${previewCols}×${previewRows}"
                        } else {
                            "${safeCSpan}×${safeRSpan}"
                        },
                        onResizeDragStart = {
                            resizeActive = true
                            resizeDragX = 0f
                            resizeDragY = 0f
                            previewCols = safeCSpan
                            previewRows = safeRSpan
                        },
                        onResizeDragDelta = { dx, dy, horizontal, vertical ->
                            if (horizontal) {
                                resizeDragX += dx
                                previewCols = computeDraggedSpan(safeCSpan, resizeDragX, cellW + gapPx, gridCols)
                            }
                            if (vertical) {
                                resizeDragY += dy
                                previewRows = computeDraggedSpan(safeRSpan, resizeDragY, cellH + gapPx, gridRows)
                            }
                        },
                        onResizeDragEnd = {
                            val targetC = previewCols
                            val targetR = previewRows
                            resizeActive = false
                            resizeDragX = 0f
                            resizeDragY = 0f
                            if (targetC != safeCSpan || targetR != safeRSpan) {
                                onResizeWidget(w.id, targetC, targetR)
                            }
                        },
                        onResizeDragCancel = {
                            resizeActive = false
                            resizeDragX = 0f
                            resizeDragY = 0f
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun StudioResizePanel(
    widget: PlacedWidget,
    gridCols: Int,
    gridRows: Int,
    accent: Color,
    primaryText: Color,
    secondaryText: Color,
    onResizeTo: (Int, Int) -> Unit
) {
    val presets = remember(widget.type, gridCols, gridRows) {
        WidgetGridLayoutEngine.supportedSizePresetsFor(widget.type, gridCols, gridRows)
    }
    ObsidianGlassSurface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("studio_resize_panel"),
        cornerRadiusOverride = 18f
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Resize ${widget.customTitle.ifBlank { widget.type.displayName }}", style = MaterialTheme.typography.titleSmall, color = primaryText)
                Text("${widget.colSpan}×${widget.rowSpan}", style = MaterialTheme.typography.labelLarge, color = accent)
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                presets.forEach { (c, r) ->
                    ObsidianFilterChip(
                        label = "${c}×${r}",
                        selected = widget.colSpan == c && widget.rowSpan == r,
                        onClick = { onResizeTo(c, r) },
                        modifier = Modifier.testTag("studio_resize_preset_${c}x$r")
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Width", style = MaterialTheme.typography.labelMedium, color = secondaryText)
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { onResizeTo((widget.colSpan - 1).coerceAtLeast(1), widget.rowSpan) },
                            modifier = Modifier.size(36.dp).testTag("studio_resize_w_minus")
                        ) {
                            Icon(Icons.Rounded.Remove, contentDescription = "Decrease Width", tint = primaryText, modifier = Modifier.size(16.dp))
                        }
                        Text("${widget.colSpan}", color = primaryText, fontWeight = FontWeight.SemiBold)
                        IconButton(
                            onClick = { onResizeTo((widget.colSpan + 1).coerceAtMost(gridCols), widget.rowSpan) },
                            modifier = Modifier.size(36.dp).testTag("studio_resize_w_plus")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Increase Width", tint = primaryText, modifier = Modifier.size(16.dp))
                        }
                    }
                }
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Height", style = MaterialTheme.typography.labelMedium, color = secondaryText)
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { onResizeTo(widget.colSpan, (widget.rowSpan - 1).coerceAtLeast(1)) },
                            modifier = Modifier.size(36.dp).testTag("studio_resize_h_minus")
                        ) {
                            Icon(Icons.Rounded.Remove, contentDescription = "Decrease Height", tint = primaryText, modifier = Modifier.size(16.dp))
                        }
                        Text("${widget.rowSpan}", color = primaryText, fontWeight = FontWeight.SemiBold)
                        IconButton(
                            onClick = { onResizeTo(widget.colSpan, (widget.rowSpan + 1).coerceAtMost(gridRows)) },
                            modifier = Modifier.size(36.dp).testTag("studio_resize_h_plus")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Increase Height", tint = primaryText, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StudioPositionPanel(
    widget: PlacedWidget,
    allWidgets: List<PlacedWidget>,
    occupiedCells: List<OccupiedCell>,
    gridCols: Int,
    gridRows: Int,
    pageCount: Int,
    accent: Color,
    primaryText: Color,
    secondaryText: Color,
    onMoveTo: (Int, Int, Int) -> Unit,
    onAutoPlaceFreeSlot: () -> Unit
) {
    var inspectedPage by remember(widget.id, widget.pageIndex) { mutableIntStateOf(widget.pageIndex) }
    ObsidianGlassSurface(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .testTag("studio_position_panel"),
        cornerRadiusOverride = 18f
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Select Free Position", style = MaterialTheme.typography.titleSmall, color = primaryText)
                ObsidianFilterChip(
                    label = "Auto Free Slot",
                    selected = false,
                    onClick = onAutoPlaceFreeSlot,
                    modifier = Modifier.testTag("studio_position_auto_btn")
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                for (p in 0 until pageCount) {
                    ObsidianFilterChip(
                        label = "Page ${p + 1}",
                        selected = inspectedPage == p,
                        onClick = { inspectedPage = p }
                    )
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                for (r in 0 until gridRows) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        for (c in 0 until gridCols) {
                            val isCurrent = inspectedPage == widget.pageIndex &&
                                c in widget.gridCol until (widget.gridCol + widget.colSpan) &&
                                r in widget.gridRow until (widget.gridRow + widget.rowSpan)
                            val canPlaceHere = WidgetGridLayoutEngine.canPlaceWidget(
                                allWidgets, inspectedPage, c, r, widget.colSpan, widget.rowSpan,
                                gridCols, gridRows, excludeWidgetId = widget.id, occupiedCells = occupiedCells
                            )
                            val cellOccupied = !WidgetGridLayoutEngine.canPlaceWidget(
                                allWidgets, inspectedPage, c, r, 1, 1,
                                gridCols, gridRows, excludeWidgetId = widget.id, occupiedCells = occupiedCells
                            )
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(28.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(
                                        when {
                                            isCurrent -> Color.White.copy(alpha = 0.24f)
                                            canPlaceHere -> Color.White.copy(alpha = 0.09f)
                                            cellOccupied -> Color.Black.copy(alpha = 0.55f)
                                            else -> Color.White.copy(alpha = 0.03f)
                                        }
                                    )
                                    .border(
                                        0.8.dp,
                                        when {
                                            isCurrent -> accent
                                            canPlaceHere -> Color.White.copy(alpha = 0.26f)
                                            else -> Color.White.copy(alpha = 0.08f)
                                        },
                                        RoundedCornerShape(8.dp)
                                    )
                                    .clickable { onMoveTo(inspectedPage, c, r) }
                                    .testTag("studio_pos_cell_${inspectedPage}_${c}_$r"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = when {
                                        isCurrent -> "Now"
                                        canPlaceHere -> "${c + 1},${r + 1}"
                                        else -> "·"
                                    },
                                    fontSize = 9.5.sp,
                                    color = if (canPlaceHere || isCurrent) primaryText else secondaryText.copy(alpha = 0.5f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StudioBottomToolButton(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    enabled: Boolean = true,
    accent: Color,
    primaryText: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .height(52.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(
                when {
                    selected -> Color.White.copy(alpha = 0.14f)
                    enabled -> Color.White.copy(alpha = 0.055f)
                    else -> Color.White.copy(alpha = 0.025f)
                }
            )
            .border(
                width = if (selected) 1.2.dp else 0.8.dp,
                color = if (selected) accent else Color.White.copy(alpha = if (enabled) 0.16f else 0.08f),
                shape = RoundedCornerShape(14.dp)
            )
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (enabled) primaryText else primaryText.copy(alpha = 0.35f),
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontSize = 10.sp,
            color = if (enabled) primaryText else primaryText.copy(alpha = 0.35f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}
