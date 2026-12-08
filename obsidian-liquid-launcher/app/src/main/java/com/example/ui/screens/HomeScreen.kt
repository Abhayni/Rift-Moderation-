package com.example.ui.screens

import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.net.Uri
import android.provider.AlarmClock
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import coil.compose.AsyncImage
import com.example.core.model.ControlCenterConfig
import com.example.core.model.ControlCenterTileType
import com.example.core.model.EcosystemThemeTokens
import com.example.core.model.GestureAction
import com.example.core.model.GlassTargetSurface
import com.example.core.model.IconAppearanceMode
import com.example.core.model.ObsidianLauncherState
import com.example.core.model.OccupiedCell
import com.example.core.model.PlacedWidget
import com.example.core.model.PlacementValidation
import com.example.core.model.QuickSettingsConfig
import com.example.core.model.ThemeDomain
import com.example.core.model.WidgetCategory
import com.example.core.model.WidgetGridLayoutEngine
import com.example.core.model.WidgetType
import com.example.data.IconPackRepository
import com.example.data.InstalledApp
import com.example.data.MediaTrackState
import com.example.data.SystemTelemetrySnapshot
import com.example.data.WeatherDataState
import com.example.data.db.AppIconOverrideEntity
import com.example.data.db.HomeAppPlacementEntity
import com.example.data.db.HomeFolderEntity
import com.example.notifications.LiveSystemNotification
import com.example.telecom.TelecomCallSnapshot
import com.example.ui.components.DefaultLauncherCompactBanner
import com.example.ui.components.DynamicIslandPill
import com.example.ui.components.ObsidianGlassDialog
import com.example.ui.components.ObsidianGlassDock
import com.example.ui.components.ObsidianGlassSurface
import com.example.ui.components.WallpaperBackdrop
import com.example.ui.components.WidgetSelectionHandlesOverlay
import com.example.ui.components.computeDraggedSpan
import com.example.ui.components.toComposeShape
import com.example.ui.shade.TwoStageShadeOverlay
import com.example.ui.shade.homeShadeGestureDetector
import com.example.ui.shade.rememberShadeAnimationController
import com.example.ui.theme.LocalObsidianAppearance
import com.example.ui.theme.LocalTypographyRoles
import com.example.ui.theme.toComposeColor
import com.example.ui.theme.toFontFamily
import com.example.ui.widgets.ObsidianWidgetCard
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(
    state: ObsidianLauncherState,
    installedApps: List<InstalledApp>,
    homeApps: List<HomeAppPlacementEntity>,
    homeFolders: List<HomeFolderEntity>,
    iconOverrides: Map<String, AppIconOverrideEntity>,
    activeIconPackMap: Map<String, String>,
    iconPackRepo: IconPackRepository,
    weatherState: WeatherDataState,
    mediaState: MediaTrackState,
    telemetry: SystemTelemetrySnapshot,
    focusTimerSeconds: Int,
    focusTimerRunning: Boolean,
    appWidgetHost: AppWidgetHost?,
    appWidgetManager: AppWidgetManager?,
    onToggleFocusTimer: () -> Unit,
    onResetFocusTimer: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNextTrack: () -> Unit,
    onPrevTrack: () -> Unit,
    onLaunchApp: (InstalledApp) -> Unit,
    onLaunchPackage: (String) -> Unit,
    onMoveWidget: (String, Int, Int, Int) -> Unit,
    onResizeWidget: (String, Int, Int) -> Unit,
    onMoveWidgetOrder: (String, Boolean) -> Unit = { _, _ -> },
    onDuplicateWidget: (String) -> Unit,
    onDeleteWidget: (String) -> Unit,
    onEditWidget: (PlacedWidget) -> Unit,
    onToggleWidgetTodo: (String, Int) -> Unit = { _, _ -> },
    onToggleWidgetGoal: (String, Int) -> Unit = { _, _ -> },
    onToggleWidgetHabit: (String, Int) -> Unit = { _, _ -> },
    onCycleWidgetQuote: (String) -> Unit = {},
    onCycleWidgetPhoto: (String) -> Unit = {},
    onMoveHomeApp: (String, Int, Int, Int) -> Unit,
    onRemoveHomeApp: (String) -> Unit,
    onCreateFolder: (String, Int, Int, Int, List<String>) -> Unit,
    onRenameFolder: (String, String) -> Unit,
    onAddAppToFolder: (String, String) -> Unit,
    onRemoveAppFromFolder: (String, String) -> Unit,
    onMoveFolder: (String, Int, Int, Int) -> Unit = { _, _, _, _ -> },
    onDeleteFolder: (String) -> Unit,
    onSetDockPackage: (Int, String) -> Unit,
    onExecuteGesture: (GestureAction) -> Unit,
    callSnapshot: TelecomCallSnapshot = TelecomCallSnapshot(),
    latestNotification: LiveSystemNotification? = null,
    onOpenDrawer: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenQuickSettings: () -> Unit,
    onOpenLockScreen: () -> Unit,
    onOpenCustomizationCenter: () -> Unit,
    onOpenWidgetStudio: () -> Unit,
    onOpenMusicPlayer: () -> Unit,
    onOpenPhoneApp: () -> Unit = {},
    onOpenUtilities: () -> Unit = {},
    onOpenCallScreen: () -> Unit = {},
    onEndCall: () -> Unit = {},
    onConfigureWeather: () -> Unit,
    liveNotifications: List<LiveSystemNotification> = emptyList(),
    notificationListenerConnected: Boolean = false,
    onDismissNotification: (String) -> Unit = {},
    onDismissAllNotifications: () -> Unit = {},
    onOpenNotification: (LiveSystemNotification) -> Unit = {},
    onTriggerNotificationAction: (String, Int, String?) -> Unit = { _, _, _ -> },
    onToggleTorch: () -> Unit = {},
    onToggleAutoRotate: () -> Unit = {},
    onToggleDnd: () -> Unit = {},
    onSetBrightnessSilent: (Float) -> Boolean = { false },
    onSetBrightness: (Float) -> Unit = {},
    onSetVolume: (Float) -> Unit = {},
    onOpenVolumePanel: () -> Unit = {},
    onSeekTrack: (Float) -> Unit = {},
    onOpenCamera: () -> Unit = {},
    onOpenUtilitiesTab: (Int) -> Unit = { onOpenUtilities() },
    onUpdateQuickSettingsConfig: ((QuickSettingsConfig) -> QuickSettingsConfig) -> Unit = {},
    onUpdateControlCenter: ((ControlCenterConfig) -> ControlCenterConfig) -> Unit = {},
    onToggleControlCenterTile: (ControlCenterTileType) -> Unit = {},
    onToggleControlCenterTileWide: (ControlCenterTileType) -> Unit = {},
    onMoveControlCenterTile: (ControlCenterTileType, Boolean) -> Unit = { _, _ -> },
    onOpenSystemPanel: (String) -> Unit = {},
    onRefreshTelemetry: () -> Unit = {},
    onEmitMessage: (String) -> Unit = {}
) {
    val home = state.homeScreen
    val appearance = remember(state) {
        EcosystemThemeTokens.resolveAppearanceForDomain(state, ThemeDomain.HOME)
    }
    val accent = appearance.accentColorHex.toComposeColor()
    val primaryText = appearance.primaryTextColorHex.toComposeColor()
    val secondaryText = appearance.secondaryTextColorHex.toComposeColor()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val pagerState = rememberPagerState(
        initialPage = 0,
        pageCount = { home.pageCount.coerceIn(1, 5) }
    )

    var selectedWidgetId by remember { mutableStateOf<String?>(null) }
    var dockSlotToEdit by remember { mutableStateOf<Int?>(null) }
    var openedFolder by remember { mutableStateOf<HomeFolderEntity?>(null) }
    var homeAppMenuTarget by remember { mutableStateOf<Pair<HomeAppPlacementEntity, InstalledApp>?>(null) }
    var showCreateFolderDialog by remember { mutableStateOf(false) }
    var newFolderName by remember { mutableStateOf("Essentials") }
    var folderRenameText by remember { mutableStateOf("") }
    var showAddAppToFolderPicker by remember { mutableStateOf(false) }
    var defaultLauncherBannerDismissed by remember { mutableStateOf(false) }

    // Drag & live resize state for real widget, app, and folder repositioning + edge auto-scroll + cancel-restore
    var draggingWidgetId by remember { mutableStateOf<String?>(null) }
    var draggingAppId by remember { mutableStateOf<String?>(null) }
    var draggingFolderId by remember { mutableStateOf<String?>(null) }
    var dragOffsetX by remember { mutableFloatStateOf(0f) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    var dragOriginPage by remember { mutableIntStateOf(0) }
    var dragEdgeDirection by remember { mutableIntStateOf(0) } // -1 left, +1 right, 0 none
    var dragCanceled by remember { mutableStateOf(false) }

    var resizingWidgetId by remember { mutableStateOf<String?>(null) }
    var resizeDeltaX by remember { mutableFloatStateOf(0f) }
    var resizeDeltaY by remember { mutableFloatStateOf(0f) }

    val anyDragging = draggingWidgetId != null || draggingAppId != null || draggingFolderId != null || resizingWidgetId != null

    val occupiedIconCells = remember(homeApps, homeFolders) {
        homeApps.map { OccupiedCell(it.pageIndex, it.gridCol, it.gridRow) } +
            homeFolders.map { OccupiedCell(it.pageIndex, it.gridCol, it.gridRow) }
    }

    val shadeController = rememberShadeAnimationController(state)
    var shadeStageHeightPx by remember { mutableFloatStateOf(720f) }

    // Auto-scroll pager when holding dragged item near left/right edge
    LaunchedEffect(anyDragging, dragEdgeDirection) {
        if (anyDragging && dragEdgeDirection != 0) {
            delay(480L)
            val target = (pagerState.currentPage + dragEdgeDirection).coerceIn(0, home.pageCount - 1)
            if (target != pagerState.currentPage) {
                pagerState.animateScrollToPage(target)
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onSizeChanged { sz ->
                shadeStageHeightPx = (sz.height * 0.45f).coerceAtLeast(240f)
            }
            .pointerInput(state.gestures) {
                awaitEachGesture {
                    val firstDown = awaitFirstDown(requireUnconsumed = false)
                    var twoFingersDetected = false
                    while (true) {
                        val event = awaitPointerEvent()
                        if (event.changes.count { it.pressed } >= 2) {
                            twoFingersDetected = true
                        }
                        if (event.changes.all { !it.pressed }) {
                            if (twoFingersDetected) {
                                onExecuteGesture(state.gestures.twoFingerTap)
                            }
                            break
                        }
                    }
                    firstDown.id
                }
            }
            .homeShadeGestureDetector(
                enabled = !anyDragging && !shadeController.isVisible,
                stageHeightPx = shadeStageHeightPx,
                shadeController = shadeController,
                onSwipeDownCustomAction = if (state.gestures.swipeDown == GestureAction.OPEN_NOTIFICATIONS) {
                    null
                } else {
                    { onExecuteGesture(state.gestures.swipeDown) }
                },
                onSwipeUpAction = { onExecuteGesture(state.gestures.swipeUp) }
            )
    ) {
        WallpaperBackdrop(
            wallpaper = state.wallpaper,
            homeScaleMultiplier = home.wallpaperScale
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = home.homeMarginHorizontalDp.dp)
        ) {
            // Subtle, low-profile top companion & studio strip preserving clean reference #1 header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp, bottom = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
                    TopPillIconButton(
                        icon = Icons.Rounded.Notifications,
                        contentDescription = "Notification Companion",
                        tag = "home_notifications_btn",
                        onClick = onOpenNotifications
                    )
                    TopPillIconButton(
                        icon = Icons.Rounded.Tune,
                        contentDescription = "Quick Settings Companion",
                        tag = "home_quick_settings_btn",
                        onClick = onOpenQuickSettings
                    )
                    TopPillIconButton(
                        icon = Icons.Rounded.Lock,
                        contentDescription = "Lock Screen Preview",
                        tag = "home_lock_preview_btn",
                        onClick = onOpenLockScreen
                    )
                    TopPillIconButton(
                        icon = Icons.Rounded.Call,
                        contentDescription = "Phone & Dialer",
                        tag = "home_phone_btn",
                        onClick = onOpenPhoneApp
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
                    TopPillIconButton(
                        icon = Icons.Rounded.Build,
                        contentDescription = "Utilities Hub",
                        tag = "home_utilities_btn",
                        onClick = onOpenUtilities
                    )
                    TopPillIconButton(
                        icon = Icons.Rounded.CreateNewFolder,
                        contentDescription = "New Folder",
                        tag = "home_create_folder_btn",
                        onClick = {
                            newFolderName = "Folder ${homeFolders.size + 1}"
                            showCreateFolderDialog = true
                        }
                    )
                    TopPillIconButton(
                        icon = Icons.Rounded.Widgets,
                        contentDescription = "Widget Studio",
                        tag = "home_widgets_btn",
                        onClick = onOpenWidgetStudio
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable(onClick = onOpenCustomizationCenter)
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                            .testTag("home_customize_btn"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Customize",
                            style = MaterialTheme.typography.labelSmall,
                            color = primaryText.copy(alpha = 0.80f)
                        )
                    }
                }
            }

            if (state.dynamicIslandEnabled) {
                DynamicIslandPill(
                    state = state,
                    callSnapshot = callSnapshot,
                    mediaState = mediaState,
                    telemetry = telemetry,
                    focusTimerSeconds = focusTimerSeconds,
                    focusTimerRunning = focusTimerRunning,
                    latestNotification = latestNotification,
                    onTogglePlayPause = onTogglePlayPause,
                    onNextTrack = onNextTrack,
                    onToggleFocusTimer = onToggleFocusTimer,
                    onOpenCallScreen = onOpenCallScreen,
                    onEndCall = onEndCall,
                    onOpenMusicPlayer = onOpenMusicPlayer,
                    onOpenNotifications = onOpenNotifications,
                    modifier = Modifier.padding(bottom = 4.dp)
                )
            }

            // Multi-page Widget, App & Folder Workspace
            HorizontalPager(
                state = pagerState,
                userScrollEnabled = !anyDragging,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) { pageIndex ->
                val pageWidgets = state.widgets.filter { it.pageIndex == pageIndex }
                val pageApps = homeApps.filter { it.pageIndex == pageIndex }
                val pageFolders = homeFolders.filter { it.pageIndex == pageIndex }

                val pinnedLegacyApps = remember(installedApps, state.appDrawer.pinnedHomePackages, pageIndex, pageApps) {
                    if (pageIndex == 0 || pageApps.isNotEmpty()) emptyList()
                    else state.appDrawer.pinnedHomePackages
                        .mapNotNull { pkg -> installedApps.firstOrNull { it.packageName == pkg } }
                        .take(home.gridColumns)
                }

                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(state.gestures) {
                            detectTapGestures(
                                onTap = {
                                    if (selectedWidgetId != null) selectedWidgetId = null
                                    else onExecuteGesture(state.gestures.singleTap)
                                },
                                onDoubleTap = { onExecuteGesture(state.gestures.doubleTap) },
                                onLongPress = { onExecuteGesture(state.gestures.longPress) }
                            )
                        }
                ) {
                    val density = LocalDensity.current
                    val cols = home.gridColumns.coerceIn(3, 6)
                    val rows = home.gridRows.coerceIn(4, 7)
                    val totalW = with(density) { maxWidth.toPx() }
                    val totalH = with(density) { maxHeight.toPx() }
                    val cellW = (totalW / cols).coerceAtLeast(1f)
                    val cellH = (totalH / rows).coerceAtLeast(1f)
                    val spacingPx = with(density) { (appearance.componentSpacingDp * 0.6f).dp.toPx() }

                    // Placement grid guides when dragging or widget selected
                    if (anyDragging || selectedWidgetId != null) {
                        Column(modifier = Modifier.fillMaxSize()) {
                            repeat(rows) {
                                Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                                    repeat(cols) {
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxSize()
                                                .padding(3.dp)
                                                .border(
                                                    width = 0.6.dp,
                                                    color = Color.White.copy(alpha = 0.14f),
                                                    shape = RoundedCornerShape(12.dp)
                                                )
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Render Room-persisted Home App Placements (with drag-and-drop snapping)
                    val visibleApps = if (draggingAppId != null && pagerState.currentPage == pageIndex) {
                        val draggedApp = homeApps.firstOrNull { it.id == draggingAppId }
                        if (draggedApp != null && draggedApp !in pageApps) pageApps + draggedApp else pageApps
                    } else pageApps

                    visibleApps.forEach { placement ->
                        val app = installedApps.firstOrNull { it.packageName == placement.packageName }
                        if (app != null) {
                            val override = iconOverrides[app.packageName]
                            val isAppDragging = draggingAppId == placement.id
                            val baseAppX = placement.gridCol.coerceIn(0, cols - 1) * cellW
                            val baseAppY = placement.gridRow.coerceIn(0, rows - 1) * cellH

                            if (isAppDragging) {
                                val snappedCol = ((baseAppX + dragOffsetX) / cellW).roundToInt().coerceIn(0, cols - 1)
                                val snappedRow = ((baseAppY + dragOffsetY) / cellH).roundToInt().coerceIn(0, rows - 1)
                                Box(
                                    modifier = Modifier
                                        .offset {
                                            IntOffset(
                                                (snappedCol * cellW + spacingPx).roundToInt(),
                                                (snappedRow * cellH + spacingPx).roundToInt()
                                            )
                                        }
                                        .size(
                                            width = with(density) { (cellW - spacingPx * 2f).toDp() },
                                            height = with(density) { (cellH - spacingPx * 2f).toDp() }
                                        )
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(accent.copy(alpha = 0.16f))
                                        .border(1.3.dp, accent, RoundedCornerShape(16.dp))
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .offset {
                                        IntOffset(
                                            (baseAppX + spacingPx + if (isAppDragging) dragOffsetX else 0f).roundToInt(),
                                            (baseAppY + spacingPx + if (isAppDragging) dragOffsetY else 0f).roundToInt()
                                        )
                                    }
                                    .size(
                                        width = with(density) { (cellW - spacingPx * 2f).toDp() },
                                        height = with(density) { (cellH - spacingPx * 2f).toDp() }
                                    )
                                    .pointerInput(placement.id, pageIndex, cols, rows) {
                                        detectDragGesturesAfterLongPress(
                                            onDragStart = {
                                                draggingAppId = placement.id
                                                dragOriginPage = placement.pageIndex
                                                dragOffsetX = 0f
                                                dragOffsetY = 0f
                                                dragEdgeDirection = 0
                                                dragCanceled = false
                                            },
                                            onDragCancel = {
                                                draggingAppId = null
                                                dragOffsetX = 0f
                                                dragOffsetY = 0f
                                                dragEdgeDirection = 0
                                            },
                                            onDragEnd = {
                                                val movedDistance = abs(dragOffsetX) + abs(dragOffsetY)
                                                if (movedDistance < 14f) {
                                                    homeAppMenuTarget = placement to app
                                                } else if (!dragCanceled) {
                                                    val targetPage = pagerState.currentPage
                                                    val newCol = ((baseAppX + dragOffsetX) / cellW).roundToInt().coerceIn(0, cols - 1)
                                                    val newRow = ((baseAppY + dragOffsetY) / cellH).roundToInt().coerceIn(0, rows - 1)
                                                    onMoveHomeApp(placement.id, targetPage, newCol, newRow)
                                                } else {
                                                    scope.launch { pagerState.animateScrollToPage(dragOriginPage) }
                                                }
                                                draggingAppId = null
                                                dragOffsetX = 0f
                                                dragOffsetY = 0f
                                                dragEdgeDirection = 0
                                                dragCanceled = false
                                            },
                                            onDrag = { change, dragAmount ->
                                                change.consume()
                                                dragOffsetX += dragAmount.x
                                                dragOffsetY += dragAmount.y
                                                val centerX = baseAppX + cellW / 2f + dragOffsetX
                                                val centerY = baseAppY + cellH / 2f + dragOffsetY
                                                dragEdgeDirection = when {
                                                    centerX < cellW * 0.35f -> -1
                                                    centerX > totalW - cellW * 0.35f -> 1
                                                    else -> 0
                                                }
                                                dragCanceled = centerY < -cellH * 0.45f
                                            }
                                        )
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                HomeAppIconItem(
                                    app = app,
                                    override = override,
                                    selectedIconPack = state.appDrawer.selectedIconPackPackage,
                                    activeIconPackMap = activeIconPackMap,
                                    iconPackRepo = iconPackRepo,
                                    monochromeTint = state.appDrawer.monochromeTint,
                                    iconSizeDp = home.iconSizeDp,
                                    shape = home.iconShape.toComposeShape(),
                                    showLabel = home.showAppLabels,
                                    labelSizeSp = home.labelSizeSp,
                                    labelColor = home.labelColorHex.toComposeColor(),
                                    onClick = { onLaunchApp(app) }
                                )
                            }
                        }
                    }

                    // Render Room-persisted Home Folders (with drag-and-drop snapping)
                    val visibleFolders = if (draggingFolderId != null && pagerState.currentPage == pageIndex) {
                        val draggedFolder = homeFolders.firstOrNull { it.id == draggingFolderId }
                        if (draggedFolder != null && draggedFolder !in pageFolders) pageFolders + draggedFolder else pageFolders
                    } else pageFolders

                    visibleFolders.forEach { folder ->
                        val members = folder.memberPackagesCsv.split(",")
                            .filter { it.isNotBlank() }
                            .mapNotNull { pkg -> installedApps.firstOrNull { it.packageName == pkg } }
                        val isFolderDragging = draggingFolderId == folder.id
                        val baseFolderX = folder.gridCol.coerceIn(0, cols - 1) * cellW
                        val baseFolderY = folder.gridRow.coerceIn(0, rows - 1) * cellH

                        if (isFolderDragging) {
                            val snappedCol = ((baseFolderX + dragOffsetX) / cellW).roundToInt().coerceIn(0, cols - 1)
                            val snappedRow = ((baseFolderY + dragOffsetY) / cellH).roundToInt().coerceIn(0, rows - 1)
                            Box(
                                modifier = Modifier
                                    .offset {
                                        IntOffset(
                                            (snappedCol * cellW + spacingPx).roundToInt(),
                                            (snappedRow * cellH + spacingPx).roundToInt()
                                        )
                                    }
                                    .size(
                                        width = with(density) { (cellW - spacingPx * 2f).toDp() },
                                        height = with(density) { (cellH - spacingPx * 2f).toDp() }
                                    )
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(accent.copy(alpha = 0.16f))
                                    .border(1.3.dp, accent, RoundedCornerShape(16.dp))
                            )
                        }

                        Column(
                            modifier = Modifier
                                .offset {
                                    IntOffset(
                                        (baseFolderX + spacingPx + if (isFolderDragging) dragOffsetX else 0f).roundToInt(),
                                        (baseFolderY + spacingPx + if (isFolderDragging) dragOffsetY else 0f).roundToInt()
                                    )
                                }
                                .size(
                                    width = with(density) { (cellW - spacingPx * 2f).toDp() },
                                    height = with(density) { (cellH - spacingPx * 2f).toDp() }
                                )
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    folderRenameText = folder.title
                                    openedFolder = folder
                                }
                                .pointerInput(folder.id, pageIndex, cols, rows) {
                                    detectDragGesturesAfterLongPress(
                                        onDragStart = {
                                            draggingFolderId = folder.id
                                            dragOriginPage = folder.pageIndex
                                            dragOffsetX = 0f
                                            dragOffsetY = 0f
                                            dragEdgeDirection = 0
                                            dragCanceled = false
                                        },
                                        onDragCancel = {
                                            draggingFolderId = null
                                            dragOffsetX = 0f
                                            dragOffsetY = 0f
                                            dragEdgeDirection = 0
                                        },
                                        onDragEnd = {
                                            val movedDistance = abs(dragOffsetX) + abs(dragOffsetY)
                                            if (movedDistance < 14f) {
                                                folderRenameText = folder.title
                                                openedFolder = folder
                                            } else if (!dragCanceled) {
                                                val targetPage = pagerState.currentPage
                                                val newCol = ((baseFolderX + dragOffsetX) / cellW).roundToInt().coerceIn(0, cols - 1)
                                                val newRow = ((baseFolderY + dragOffsetY) / cellH).roundToInt().coerceIn(0, rows - 1)
                                                onMoveFolder(folder.id, targetPage, newCol, newRow)
                                            } else {
                                                scope.launch { pagerState.animateScrollToPage(dragOriginPage) }
                                            }
                                            draggingFolderId = null
                                            dragOffsetX = 0f
                                            dragOffsetY = 0f
                                            dragEdgeDirection = 0
                                            dragCanceled = false
                                        },
                                        onDrag = { change, dragAmount ->
                                            change.consume()
                                            dragOffsetX += dragAmount.x
                                            dragOffsetY += dragAmount.y
                                            val centerX = baseFolderX + cellW / 2f + dragOffsetX
                                            val centerY = baseFolderY + cellH / 2f + dragOffsetY
                                            dragEdgeDirection = when {
                                                centerX < cellW * 0.35f -> -1
                                                centerX > totalW - cellW * 0.35f -> 1
                                                else -> 0
                                            }
                                            dragCanceled = centerY < -cellH * 0.45f
                                        }
                                    )
                                }
                                .testTag("home_folder_${folder.id}"),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            ObsidianGlassSurface(
                                modifier = Modifier.size(home.iconSizeDp.dp),
                                shapeOverride = home.iconShape.toComposeShape(),
                                contentPadding = 6.dp
                            ) {
                                if (members.isEmpty()) {
                                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                        Icon(Icons.Rounded.Folder, contentDescription = folder.title, tint = accent, modifier = Modifier.size(24.dp))
                                    }
                                } else {
                                    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceEvenly) {
                                        members.take(4).chunked(2).forEach { miniRow ->
                                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                                                miniRow.forEach { member ->
                                                    AppDrawableIcon(
                                                        app = member,
                                                        override = iconOverrides[member.packageName],
                                                        selectedIconPack = state.appDrawer.selectedIconPackPackage,
                                                        activeIconPackMap = activeIconPackMap,
                                                        iconPackRepo = iconPackRepo,
                                                        monochromeTint = state.appDrawer.monochromeTint,
                                                        sizeDp = (home.iconSizeDp * 0.34f).coerceIn(14f, 22f),
                                                        shape = CircleShape
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            if (home.showAppLabels) {
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = folder.title,
                                    fontFamily = LocalTypographyRoles.current.appLabelFont.toFontFamily(),
                                    fontSize = home.labelSizeSp.sp,
                                    color = home.labelColorHex.toComposeColor(),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    // Render widgets on this page (or currently dragged widget across pages)
                    val visibleWidgets = if (draggingWidgetId != null && pagerState.currentPage == pageIndex) {
                        val dragged = state.widgets.firstOrNull { it.id == draggingWidgetId }
                        if (dragged != null && dragged !in pageWidgets) pageWidgets + dragged else pageWidgets
                    } else pageWidgets

                    visibleWidgets.forEach { widget ->
                        val isDragging = draggingWidgetId == widget.id
                        val isResizing = resizingWidgetId == widget.id
                        val isSelected = selectedWidgetId == widget.id
                        val pageCountSafe = home.pageCount.coerceAtLeast(1)

                        val baseX = widget.gridCol.coerceIn(0, (cols - 1).coerceAtLeast(0)) * cellW
                        val baseY = widget.gridRow.coerceIn(0, (rows - 1).coerceAtLeast(0)) * cellH
                        val wPx = (widget.colSpan.coerceIn(1, cols) * cellW - spacingPx * 2f).coerceAtLeast(cellW * 0.8f)
                        val hPx = (widget.rowSpan.coerceIn(1, rows) * cellH - spacingPx * 2f).coerceAtLeast(cellH * 0.8f)

                        if (isDragging) {
                            val snappedCol = ((baseX + dragOffsetX) / cellW).roundToInt().coerceIn(0, (cols - widget.colSpan).coerceAtLeast(0))
                            val snappedRow = ((baseY + dragOffsetY) / cellH).roundToInt().coerceIn(0, (rows - widget.rowSpan).coerceAtLeast(0))
                            val moveCheck = WidgetGridLayoutEngine.validateMove(
                                state.widgets, widget, pagerState.currentPage, snappedCol, snappedRow,
                                cols, rows, pageCountSafe, occupiedIconCells
                            )
                            val moveValid = moveCheck is PlacementValidation.Valid && !dragCanceled
                            Box(
                                modifier = Modifier
                                    .offset {
                                        IntOffset(
                                            (snappedCol * cellW + spacingPx).roundToInt(),
                                            (snappedRow * cellH + spacingPx).roundToInt()
                                        )
                                    }
                                    .size(
                                        width = with(density) { wPx.toDp() },
                                        height = with(density) { hPx.toDp() }
                                    )
                                    .clip(RoundedCornerShape(appearance.cornerRadiusDp.dp))
                                    .background(
                                        if (moveValid) accent.copy(alpha = 0.16f)
                                        else Color.White.copy(alpha = 0.08f)
                                    )
                                    .border(
                                        width = 1.6.dp,
                                        color = if (moveValid) accent else Color(0xFF7A7A7A),
                                        shape = RoundedCornerShape(appearance.cornerRadiusDp.dp)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (!moveValid && !dragCanceled) {
                                    Text(
                                        text = "Occupied",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFFD0D0D0)
                                    )
                                }
                            }
                        }

                        var livePreviewColSpan = widget.colSpan
                        var livePreviewRowSpan = widget.rowSpan
                        var liveResizeValid = true
                        if (isResizing) {
                            livePreviewColSpan = computeDraggedSpan(widget.colSpan, resizeDeltaX, cellW, cols)
                            livePreviewRowSpan = computeDraggedSpan(widget.rowSpan, resizeDeltaY, cellH, rows)
                            val (resizeVal, candidateRect) = WidgetGridLayoutEngine.validateResize(
                                state.widgets, widget, livePreviewColSpan, livePreviewRowSpan,
                                cols, rows, pageCountSafe, occupiedIconCells
                            )
                            liveResizeValid = resizeVal is PlacementValidation.Valid
                            val ghostCol = candidateRect?.col ?: widget.gridCol.coerceIn(0, (cols - livePreviewColSpan).coerceAtLeast(0))
                            val ghostRow = candidateRect?.row ?: widget.gridRow.coerceIn(0, (rows - livePreviewRowSpan).coerceAtLeast(0))
                            val ghostW = (livePreviewColSpan * cellW - spacingPx * 2f).coerceAtLeast(cellW * 0.8f)
                            val ghostH = (livePreviewRowSpan * cellH - spacingPx * 2f).coerceAtLeast(cellH * 0.8f)
                            Box(
                                modifier = Modifier
                                    .offset {
                                        IntOffset(
                                            (ghostCol * cellW + spacingPx).roundToInt(),
                                            (ghostRow * cellH + spacingPx).roundToInt()
                                        )
                                    }
                                    .size(
                                        width = with(density) { ghostW.toDp() },
                                        height = with(density) { ghostH.toDp() }
                                    )
                                    .clip(RoundedCornerShape(appearance.cornerRadiusDp.dp))
                                    .background(if (liveResizeValid) accent.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.08f))
                                    .border(
                                        1.6.dp,
                                        if (liveResizeValid) accent else Color(0xFF7A7A7A),
                                        RoundedCornerShape(appearance.cornerRadiusDp.dp)
                                    )
                            )
                        }

                        Box(
                            modifier = Modifier
                                .offset {
                                    IntOffset(
                                        (baseX + spacingPx + if (isDragging) dragOffsetX else 0f).roundToInt(),
                                        (baseY + spacingPx + if (isDragging) dragOffsetY else 0f).roundToInt()
                                    )
                                }
                                .size(
                                    width = with(density) { wPx.toDp() },
                                    height = with(density) { hPx.toDp() }
                                )
                                .pointerInput(widget.id, pageIndex, cols, rows, state.widgets, occupiedIconCells) {
                                    detectDragGesturesAfterLongPress(
                                        onDragStart = {
                                            selectedWidgetId = widget.id
                                            draggingWidgetId = widget.id
                                            dragOriginPage = widget.pageIndex
                                            dragOffsetX = 0f
                                            dragOffsetY = 0f
                                            dragEdgeDirection = 0
                                            dragCanceled = false
                                        },
                                        onDragCancel = {
                                            draggingWidgetId = null
                                            dragOffsetX = 0f
                                            dragOffsetY = 0f
                                            dragEdgeDirection = 0
                                            dragCanceled = false
                                        },
                                        onDragEnd = {
                                            val movedDistance = abs(dragOffsetX) + abs(dragOffsetY)
                                            if (movedDistance >= 14f && !dragCanceled) {
                                                val targetPage = pagerState.currentPage
                                                val finalX = baseX + dragOffsetX
                                                val finalY = baseY + dragOffsetY
                                                val newCol = (finalX / cellW).roundToInt().coerceIn(0, (cols - widget.colSpan).coerceAtLeast(0))
                                                val newRow = (finalY / cellH).roundToInt().coerceIn(0, (rows - widget.rowSpan).coerceAtLeast(0))
                                                val check = WidgetGridLayoutEngine.validateMove(
                                                    state.widgets, widget, targetPage, newCol, newRow,
                                                    cols, rows, pageCountSafe, occupiedIconCells
                                                )
                                                if (check is PlacementValidation.Valid) {
                                                    onMoveWidget(widget.id, targetPage, newCol, newRow)
                                                } else if (check is PlacementValidation.Invalid) {
                                                    onEmitMessage(check.reason)
                                                    if (targetPage != dragOriginPage) {
                                                        scope.launch { pagerState.animateScrollToPage(dragOriginPage) }
                                                    }
                                                }
                                            } else if (dragCanceled) {
                                                scope.launch { pagerState.animateScrollToPage(dragOriginPage) }
                                            }
                                            draggingWidgetId = null
                                            dragOffsetX = 0f
                                            dragOffsetY = 0f
                                            dragEdgeDirection = 0
                                            dragCanceled = false
                                        },
                                        onDrag = { change, dragAmount ->
                                            change.consume()
                                            dragOffsetX += dragAmount.x
                                            dragOffsetY += dragAmount.y
                                            val centerX = baseX + wPx / 2f + dragOffsetX
                                            val centerY = baseY + hPx / 2f + dragOffsetY
                                            dragEdgeDirection = when {
                                                centerX < cellW * 0.35f -> -1
                                                centerX > totalW - cellW * 0.35f -> 1
                                                else -> 0
                                            }
                                            dragCanceled = centerY < -cellH * 0.45f
                                        }
                                    )
                                }
                        ) {
                            ObsidianWidgetCard(
                                widget = widget,
                                weatherState = weatherState,
                                mediaState = mediaState,
                                telemetry = telemetry,
                                focusTimerSeconds = focusTimerSeconds,
                                focusTimerRunning = focusTimerRunning,
                                onToggleFocusTimer = onToggleFocusTimer,
                                onResetFocusTimer = onResetFocusTimer,
                                onTogglePlayPause = onTogglePlayPause,
                                onNextTrack = onNextTrack,
                                onPrevTrack = onPrevTrack,
                                onConfigureWeather = onConfigureWeather,
                                onOpenMusicPlayer = onOpenMusicPlayer,
                                appWidgetHost = appWidgetHost,
                                appWidgetManager = appWidgetManager,
                                installedApps = installedApps,
                                iconOverrides = iconOverrides,
                                activeIconPackMap = activeIconPackMap,
                                iconPackRepo = iconPackRepo,
                                monochromeTint = state.appDrawer.monochromeTint,
                                onToggleTodoItem = { idx -> onToggleWidgetTodo(widget.id, idx) },
                                onToggleGoalItem = { idx -> onToggleWidgetGoal(widget.id, idx) },
                                onToggleHabitItem = { idx -> onToggleWidgetHabit(widget.id, idx) },
                                onCycleQuote = { onCycleWidgetQuote(widget.id) },
                                onCyclePhoto = { onCycleWidgetPhoto(widget.id) },
                                onLaunchPackage = onLaunchPackage,
                                onLongPressWidget = { selectedWidgetId = widget.id },
                                onRemoveUnavailableWidget = {
                                    onDeleteWidget(widget.id)
                                    if (selectedWidgetId == widget.id) selectedWidgetId = null
                                },
                                onDefaultTap = {
                                    if (selectedWidgetId != null) {
                                        selectedWidgetId = widget.id
                                    } else {
                                        when {
                                            widget.type == WidgetType.PERSONAL_SEARCH_BAR -> onOpenDrawer()
                                            widget.type.category == WidgetCategory.CLOCK -> {
                                                val launched = runCatching {
                                                    context.startActivity(
                                                        Intent(AlarmClock.ACTION_SHOW_ALARMS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                    )
                                                }.isSuccess
                                                if (!launched) onOpenUtilitiesTab(1)
                                            }
                                            widget.type.category == WidgetCategory.BATTERY -> onOpenSystemPanel("battery")
                                            widget.type == WidgetType.PROD_CALENDAR ||
                                                widget.type == WidgetType.PROD_MONTHLY_CALENDAR ||
                                                widget.type == WidgetType.PROD_AGENDA ||
                                                widget.type == WidgetType.PROD_DIGITAL_PLANNER ||
                                                widget.type == WidgetType.PROD_REMINDERS ||
                                                widget.type == WidgetType.PROD_COUNTDOWN ||
                                                widget.type == WidgetType.PROD_NOTES -> onOpenUtilitiesTab(2)
                                            widget.type.category == WidgetCategory.SYSTEM -> onOpenUtilitiesTab(3)
                                            widget.type.category == WidgetCategory.WEATHER -> onConfigureWeather()
                                            widget.type.category == WidgetCategory.MUSIC -> onOpenMusicPlayer()
                                            else -> onOpenUtilities()
                                        }
                                    }
                                }
                            )

                            if (isSelected) {
                                WidgetSelectionHandlesOverlay(
                                    widgetId = widget.id,
                                    cornerRadiusDp = appearance.cornerRadiusDp,
                                    accent = accent,
                                    isBlocked = isResizing && !liveResizeValid,
                                    badgeLabel = if (isResizing) {
                                        if (liveResizeValid) "${livePreviewColSpan}×${livePreviewRowSpan}" else "Occupied"
                                    } else {
                                        "${widget.colSpan}×${widget.rowSpan}"
                                    },
                                    onResizeDragStart = {
                                        resizingWidgetId = widget.id
                                        resizeDeltaX = 0f
                                        resizeDeltaY = 0f
                                    },
                                    onResizeDragDelta = { dx, dy, horiz, vert ->
                                        if (horiz) resizeDeltaX += dx
                                        if (vert) resizeDeltaY += dy
                                    },
                                    onResizeDragEnd = {
                                        val finalC = computeDraggedSpan(widget.colSpan, resizeDeltaX, cellW, cols)
                                        val finalR = computeDraggedSpan(widget.rowSpan, resizeDeltaY, cellH, rows)
                                        if (finalC != widget.colSpan || finalR != widget.rowSpan) {
                                            onResizeWidget(widget.id, finalC, finalR)
                                        }
                                        resizingWidgetId = null
                                        resizeDeltaX = 0f
                                        resizeDeltaY = 0f
                                    },
                                    onResizeDragCancel = {
                                        resizingWidgetId = null
                                        resizeDeltaX = 0f
                                        resizeDeltaY = 0f
                                    }
                                )
                            }
                        }
                    }

                    // Legacy pinned apps row fallback when Room apps empty
                    if (pinnedLegacyApps.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .padding(bottom = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(home.iconSpacingDp.dp)
                        ) {
                            pinnedLegacyApps.forEach { app ->
                                HomeAppIconItem(
                                    app = app,
                                    override = iconOverrides[app.packageName],
                                    selectedIconPack = state.appDrawer.selectedIconPackPackage,
                                    activeIconPackMap = activeIconPackMap,
                                    iconPackRepo = iconPackRepo,
                                    monochromeTint = state.appDrawer.monochromeTint,
                                    iconSizeDp = home.iconSizeDp,
                                    shape = home.iconShape.toComposeShape(),
                                    showLabel = home.showAppLabels,
                                    labelSizeSp = home.labelSizeSp,
                                    labelColor = home.labelColorHex.toComposeColor(),
                                    onClick = { onLaunchApp(app) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }

            // Drag Cancel indicator when dragging above workspace
            AnimatedVisibility(visible = anyDragging) {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = when {
                            resizingWidgetId != null -> "Drag edge or corner handles to resize · Occupied cells blocked"
                            dragCanceled -> "Release to cancel & restore position"
                            else -> "Drag to free grid slot · Edge to switch page · Drag up to cancel"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (dragCanceled) Color(0xFFD0D0D0) else accent
                    )
                }
            }

            // Selected Widget Action & Resize Toolbar
            val selectedWidget = state.widgets.firstOrNull { it.id == selectedWidgetId }
            AnimatedVisibility(visible = selectedWidget != null && !anyDragging, enter = fadeIn(), exit = fadeOut()) {
                selectedWidget?.let { w ->
                    val colsSafe = home.gridColumns.coerceIn(3, 6)
                    val rowsSafe = home.gridRows.coerceIn(4, 7)
                    val pagesSafe = home.pageCount.coerceAtLeast(1)
                    ObsidianGlassSurface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp)
                            .testTag("widget_edit_toolbar"),
                        cornerRadiusOverride = 20f,
                        contentPadding = 10.dp
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${w.type.displayName} (${w.colSpan}×${w.rowSpan} · P${w.pageIndex + 1})",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = accent,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                    IconButton(onClick = { onEditWidget(w) }, modifier = Modifier.size(36.dp)) {
                                        Icon(Icons.Rounded.Edit, contentDescription = "Edit Widget", tint = primaryText, modifier = Modifier.size(18.dp))
                                    }
                                    if (w.type != WidgetType.ANDROID_APP_WIDGET && w.appWidgetId < 0) {
                                        IconButton(onClick = { onDuplicateWidget(w.id) }, modifier = Modifier.size(36.dp)) {
                                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Duplicate Widget", tint = primaryText, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                    IconButton(
                                        onClick = {
                                            onDeleteWidget(w.id)
                                            selectedWidgetId = null
                                        },
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "Remove Widget", tint = Color(0xFFA0A0A0), modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(onClick = { selectedWidgetId = null }, modifier = Modifier.size(36.dp)) {
                                        Icon(Icons.Rounded.Close, contentDescription = "Done Editing", tint = secondaryText, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("W", style = MaterialTheme.typography.labelSmall, color = secondaryText)
                                    IconButton(
                                        onClick = { onResizeWidget(w.id, (w.colSpan - 1).coerceAtLeast(1), w.rowSpan) },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(Icons.Rounded.Remove, contentDescription = "Narrower", tint = primaryText, modifier = Modifier.size(16.dp))
                                    }
                                    IconButton(
                                        onClick = { onResizeWidget(w.id, (w.colSpan + 1).coerceAtMost(colsSafe), w.rowSpan) },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(Icons.Rounded.Add, contentDescription = "Wider", tint = primaryText, modifier = Modifier.size(16.dp))
                                    }
                                    Spacer(Modifier.width(6.dp))
                                    Text("H", style = MaterialTheme.typography.labelSmall, color = secondaryText)
                                    IconButton(
                                        onClick = { onResizeWidget(w.id, w.colSpan, (w.rowSpan - 1).coerceAtLeast(1)) },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(Icons.Rounded.Remove, contentDescription = "Shorter", tint = primaryText, modifier = Modifier.size(16.dp))
                                    }
                                    IconButton(
                                        onClick = { onResizeWidget(w.id, w.colSpan, (w.rowSpan + 1).coerceAtMost(rowsSafe)) },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(Icons.Rounded.Add, contentDescription = "Taller", tint = primaryText, modifier = Modifier.size(16.dp))
                                    }
                                }
                                TextButton(
                                    onClick = {
                                        val nextPage = (w.pageIndex + 1) % pagesSafe
                                        val freeOnNext = WidgetGridLayoutEngine.findFirstFreeSlot(
                                            state.widgets, nextPage, colsSafe, rowsSafe,
                                            w.colSpan, w.rowSpan, pagesSafe,
                                            excludeWidgetId = w.id, occupiedCells = occupiedIconCells
                                        )
                                        if (freeOnNext != null) {
                                            onMoveWidget(w.id, freeOnNext.pageIndex, freeOnNext.col, freeOnNext.row)
                                            scope.launch { pagerState.animateScrollToPage(freeOnNext.pageIndex) }
                                        } else {
                                            onEmitMessage("No free ${w.colSpan}×${w.rowSpan} space on other pages")
                                        }
                                    }
                                ) {
                                    Text("Move Page", color = accent, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = !telemetry.isDefaultLauncher && !defaultLauncherBannerDismissed && selectedWidget == null && !anyDragging,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                DefaultLauncherCompactBanner(
                    telemetry = telemetry,
                    onRefreshTelemetry = onRefreshTelemetry,
                    onOpenHomeSettingsFallback = { onOpenSystemPanel("home_default") },
                    onEmitMessage = onEmitMessage,
                    onDismiss = { defaultLauncherBannerDismissed = true },
                    modifier = Modifier.padding(top = 4.dp, bottom = 2.dp)
                )
            }

            // Reference Search Bar Pill
            if (home.showSearchBar) {
                ObsidianGlassSurface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp)
                        .testTag("home_search_bar"),
                    appearance = appearance,
                    glassTarget = GlassTargetSurface.SEARCH,
                    cornerRadiusOverride = 50f,
                    transparencyOverride = 0.68f,
                    contentPadding = 11.dp,
                    onClick = onOpenDrawer
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Search, contentDescription = "Search", tint = primaryText, modifier = Modifier.size(16.dp))
                            }
                            Spacer(Modifier.width(10.dp))
                            Text("Search apps...", style = MaterialTheme.typography.bodyMedium, color = secondaryText)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            IconButton(
                                onClick = {
                                    runCatching {
                                        context.startActivity(Intent(Intent.ACTION_WEB_SEARCH).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                                    }
                                },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(Icons.Rounded.Mic, contentDescription = "Voice Search", tint = primaryText, modifier = Modifier.size(18.dp))
                            }
                            IconButton(onClick = onOpenDrawer, modifier = Modifier.size(28.dp)) {
                                Icon(Icons.Rounded.Apps, contentDescription = "Open App Drawer", tint = accent, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }

            // Page Indicators
            if (home.showPageIndicators && home.pageCount > 1) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(home.pageCount) { idx ->
                        val active = pagerState.currentPage == idx
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 4.dp)
                                .size(if (active) 7.dp else 5.dp)
                                .clip(CircleShape)
                                .background(if (active) primaryText else primaryText.copy(alpha = 0.35f))
                                .clickable { scope.launch { pagerState.animateScrollToPage(idx) } }
                        )
                    }
                }
            }

            // Glass Dock
            val dockApps = remember(installedApps, home.dockPackages, home.dockIconCount) {
                val count = home.dockIconCount.coerceIn(3, 6)
                val resolved = home.dockPackages.mapNotNull { pkg -> installedApps.firstOrNull { it.packageName == pkg } }
                if (resolved.size >= count) resolved.take(count)
                else (resolved + installedApps.filter { app -> resolved.none { it.packageName == app.packageName } }).take(count)
            }

            ObsidianGlassDock(
                modifier = Modifier
                    .padding(bottom = home.homeMarginVerticalDp.dp, top = 4.dp)
                    .height(home.dockHeightDp.coerceIn(58f, 108f).dp)
                    .testTag("home_dock"),
                transparency = home.dockTransparency,
                cornerRadius = home.dockCornerRadiusDp.dp,
                contentPadding = 10.dp
            ) {
                if (dockApps.isEmpty()) {
                    Text(
                        text = "Swipe up for App Drawer",
                        style = MaterialTheme.typography.bodyMedium,
                        color = secondaryText,
                        modifier = Modifier.clickable(onClick = onOpenDrawer)
                    )
                } else {
                    dockApps.forEachIndexed { slotIndex, app ->
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(home.iconShape.toComposeShape())
                                .combinedClickable(
                                    onClick = { onLaunchPackage(app.packageName) },
                                    onLongClick = { dockSlotToEdit = slotIndex }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            AppDrawableIcon(
                                app = app,
                                override = iconOverrides[app.packageName],
                                selectedIconPack = state.appDrawer.selectedIconPackPackage,
                                activeIconPackMap = activeIconPackMap,
                                iconPackRepo = iconPackRepo,
                                monochromeTint = state.appDrawer.monochromeTint,
                                sizeDp = (home.iconSizeDp * 0.85f).coerceIn(36f, 56f),
                                shape = home.iconShape.toComposeShape()
                            )
                        }
                    }
                }
            }
        }

        // Two-Stage Notification Shade & Expanded Quick Settings Overlay (Samsung One UI 7 x Liquid Glass)
        TwoStageShadeOverlay(
            shadeController = shadeController,
            state = state,
            mediaState = mediaState,
            telemetry = telemetry,
            liveNotifications = liveNotifications,
            listenerConnected = notificationListenerConnected,
            focusTimerRunning = focusTimerRunning,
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
            onDismissNotification = onDismissNotification,
            onDismissAllNotifications = onDismissAllNotifications,
            onOpenNotification = onOpenNotification,
            onTriggerNotificationAction = onTriggerNotificationAction,
            onToggleFocusTimer = onToggleFocusTimer,
            onOpenCamera = onOpenCamera,
            onOpenMusicPlayer = onOpenMusicPlayer,
            onOpenUtilities = onOpenUtilitiesTab,
            onUpdateQuickSettingsConfig = onUpdateQuickSettingsConfig,
            onUpdateControlCenter = onUpdateControlCenter,
            onToggleTileEnabled = onToggleControlCenterTile,
            onToggleTileWide = onToggleControlCenterTileWide,
            onMoveTile = onMoveControlCenterTile,
            onOpenSystemPanel = onOpenSystemPanel,
            onRefreshTelemetry = onRefreshTelemetry,
            onOpenNotificationCompanion = {
                shadeController.close()
                onOpenNotifications()
            }
        )
    }

    // Create Folder Dialog
    if (showCreateFolderDialog) {
        ObsidianGlassDialog(
            title = "Create Home Folder",
            onDismissRequest = { showCreateFolderDialog = false },
            confirmButton = {
                TextButton(onClick = {
                    val starterApps = installedApps.take(2).map { it.packageName }
                    onCreateFolder(newFolderName, pagerState.currentPage, 0, home.gridRows - 1, starterApps)
                    showCreateFolderDialog = false
                }) { Text("Create", color = accent) }
            },
            dismissButton = {
                TextButton(onClick = { showCreateFolderDialog = false }) { Text("Cancel", color = secondaryText) }
            }
        ) {
            OutlinedTextField(
                value = newFolderName,
                onValueChange = { newFolderName = it },
                label = { Text("Folder Name") },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(focusedTextColor = primaryText, unfocusedTextColor = primaryText, focusedBorderColor = accent)
            )
        }
    }

    // Open Folder Glass Modal
    openedFolder?.let { folder ->
        val latestFolder = homeFolders.firstOrNull { it.id == folder.id } ?: folder
        val memberApps = latestFolder.memberPackagesCsv.split(",")
            .filter { it.isNotBlank() }
            .mapNotNull { pkg -> installedApps.firstOrNull { it.packageName == pkg } }

        ObsidianGlassDialog(
            title = latestFolder.title,
            onDismissRequest = { openedFolder = null },
            confirmButton = {
                Row {
                    TextButton(onClick = { showAddAppToFolderPicker = true }) { Text("+ App", color = accent) }
                    TextButton(onClick = {
                        onDeleteFolder(latestFolder.id)
                        openedFolder = null
                    }) { Text("Delete", color = Color(0xFFA0A0A0)) }
                    TextButton(onClick = { openedFolder = null }) { Text("Close", color = primaryText) }
                }
            }
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        value = folderRenameText,
                        onValueChange = { folderRenameText = it },
                        label = { Text("Rename Folder") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = primaryText, unfocusedTextColor = primaryText, focusedBorderColor = accent)
                    )
                    TextButton(onClick = { onRenameFolder(latestFolder.id, folderRenameText) }) {
                        Text("Save", color = accent)
                    }
                }
                if (memberApps.isEmpty()) {
                    Text("Folder is empty. Tap + App to add apps.", style = MaterialTheme.typography.bodyMedium, color = secondaryText)
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(3),
                        modifier = Modifier.height(170.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(memberApps, key = { it.packageName }) { app ->
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .combinedClickable(
                                        onClick = {
                                            openedFolder = null
                                            onLaunchApp(app)
                                        },
                                        onLongClick = { onRemoveAppFromFolder(latestFolder.id, app.packageName) }
                                    )
                                    .padding(4.dp)
                            ) {
                                AppDrawableIcon(
                                    app = app,
                                    override = iconOverrides[app.packageName],
                                    selectedIconPack = state.appDrawer.selectedIconPackPackage,
                                    activeIconPackMap = activeIconPackMap,
                                    iconPackRepo = iconPackRepo,
                                    monochromeTint = state.appDrawer.monochromeTint,
                                    sizeDp = 42f,
                                    shape = home.iconShape.toComposeShape()
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(app.label, style = MaterialTheme.typography.labelSmall, color = primaryText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        }

        if (showAddAppToFolderPicker) {
            AlertDialog(
                onDismissRequest = { showAddAppToFolderPicker = false },
                containerColor = Color(0xFF08090B),
                title = { Text("Add App to ${latestFolder.title}", color = primaryText) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        installedApps.take(12).forEach { app ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        onAddAppToFolder(latestFolder.id, app.packageName)
                                        showAddAppToFolderPicker = false
                                    }
                                    .padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AppDrawableIcon(app = app, sizeDp = 30f, shape = CircleShape)
                                Spacer(Modifier.width(10.dp))
                                Text(app.label, color = primaryText, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showAddAppToFolderPicker = false }) { Text("Close", color = accent) }
                }
            )
        }
    }

    // Dock app picker dialog
    dockSlotToEdit?.let { slot ->
        AlertDialog(
            onDismissRequest = { dockSlotToEdit = null },
            containerColor = Color(0xFF08090B),
            title = { Text("Choose Dock App (Slot ${slot + 1})", color = primaryText) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    installedApps.take(10).forEach { app ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    onSetDockPackage(slot, app.packageName)
                                    dockSlotToEdit = null
                                }
                                .padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AppDrawableIcon(app = app, sizeDp = 32f, shape = CircleShape)
                            Spacer(Modifier.width(10.dp))
                            Text(app.label, color = primaryText, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { dockSlotToEdit = null }) { Text("Close", color = accent) }
            }
        )
    }

    homeAppMenuTarget?.let { (placement, app) ->
        ObsidianGlassDialog(
            title = iconOverrides[app.packageName]?.customLabel ?: app.label,
            onDismissRequest = { homeAppMenuTarget = null },
            confirmButton = {
                Row {
                    TextButton(onClick = {
                        onRemoveHomeApp(placement.id)
                        homeAppMenuTarget = null
                    }) { Text("Remove", color = Color(0xFFA0A0A0)) }
                    TextButton(onClick = {
                        onLaunchApp(app)
                        homeAppMenuTarget = null
                    }) { Text("Launch", color = accent) }
                }
            },
            dismissButton = {
                TextButton(onClick = { homeAppMenuTarget = null }) { Text("Close", color = secondaryText) }
            }
        ) {
            Text(
                "Long-press and drag any Home icon or folder to move it across cells and pages.",
                style = MaterialTheme.typography.bodyMedium,
                color = secondaryText
            )
        }
    }
}

@Composable
private fun TopPillIconButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    tag: String,
    onClick: () -> Unit
) {
    val appearance = LocalObsidianAppearance.current
    Box(
        modifier = Modifier
            .size(32.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .testTag(tag),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = appearance.iconColorHex.toComposeColor().copy(alpha = 0.72f),
            modifier = Modifier.size(16.dp)
        )
    }
}

@Composable
fun HomeAppIconItem(
    app: InstalledApp,
    override: AppIconOverrideEntity? = null,
    selectedIconPack: String? = null,
    activeIconPackMap: Map<String, String> = emptyMap(),
    iconPackRepo: IconPackRepository? = null,
    monochromeTint: Boolean = false,
    iconSizeDp: Float,
    shape: androidx.compose.ui.graphics.Shape,
    showLabel: Boolean,
    labelSizeSp: Float,
    labelColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val labelFont = LocalTypographyRoles.current.appLabelFont.toFontFamily()
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        AppDrawableIcon(
            app = app,
            override = override,
            selectedIconPack = selectedIconPack,
            activeIconPackMap = activeIconPackMap,
            iconPackRepo = iconPackRepo,
            monochromeTint = monochromeTint,
            sizeDp = iconSizeDp,
            shape = shape
        )
        if (showLabel) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = override?.customLabel ?: app.label,
                fontFamily = labelFont,
                fontSize = labelSizeSp.sp,
                color = labelColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun AppDrawableIcon(
    app: InstalledApp,
    override: AppIconOverrideEntity? = null,
    selectedIconPack: String? = null,
    activeIconPackMap: Map<String, String> = emptyMap(),
    iconPackRepo: IconPackRepository? = null,
    monochromeTint: Boolean = false,
    sizeDp: Float,
    shape: androidx.compose.ui.graphics.Shape,
    modifier: Modifier = Modifier
) {
    val roles = LocalTypographyRoles.current
    val effectiveMode = if (monochromeTint) IconAppearanceMode.MONOCHROME else roles.iconAppearance
    val iconTint = roles.iconTintHex.toComposeColor()
    val colorFilter = remember(effectiveMode, iconTint) {
        when (effectiveMode) {
            IconAppearanceMode.MONOCHROME -> ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0.08f) })
            IconAppearanceMode.TINTED -> ColorFilter.tint(iconTint.copy(alpha = 0.72f), BlendMode.SrcAtop)
            IconAppearanceMode.DARK -> ColorFilter.colorMatrix(
                ColorMatrix(
                    floatArrayOf(
                        0.84f, 0f, 0f, 0f, 0f,
                        0f, 0.84f, 0f, 0f, 0f,
                        0f, 0f, 0.88f, 0f, 0f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            )
            IconAppearanceMode.CLEAR -> ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0.75f) })
            IconAppearanceMode.DEFAULT -> null
        }
    }

    val containerBg = when (effectiveMode) {
        IconAppearanceMode.DARK -> Color(0xFF08090B).copy(alpha = 0.78f)
        IconAppearanceMode.CLEAR -> Color.White.copy(alpha = 0.14f)
        IconAppearanceMode.TINTED -> iconTint.copy(alpha = 0.16f)
        else -> Color.Transparent
    }
    val hasGlassFrame = effectiveMode == IconAppearanceMode.CLEAR || effectiveMode == IconAppearanceMode.DARK

    val frameMod = modifier
        .size(sizeDp.dp)
        .clip(shape)
        .background(containerBg)
        .then(
            if (hasGlassFrame) Modifier.border(0.8.dp, Color.White.copy(alpha = 0.22f), shape) else Modifier
        )

    if (!override?.customImageUri.isNullOrBlank()) {
        AsyncImage(
            model = Uri.parse(override?.customImageUri),
            contentDescription = override?.customLabel ?: app.label,
            contentScale = ContentScale.Crop,
            colorFilter = colorFilter,
            modifier = frameMod
        )
        return
    }

    val packDrawable = remember(app.packageName, app.activityName, selectedIconPack, activeIconPackMap, override?.iconPackDrawableName) {
        val packPkg = selectedIconPack
        if (packPkg != null && iconPackRepo != null) {
            val drawableName = override?.iconPackDrawableName
                ?: activeIconPackMap["${app.packageName}/${app.activityName}"]
                ?: activeIconPackMap[app.packageName]
            drawableName?.let { iconPackRepo.loadDrawableFromIconPack(packPkg, it) }
        } else null
    }

    val resolvedDrawable = packDrawable ?: app.icon
    val bitmap = remember(app.packageName, app.activityName, resolvedDrawable) {
        runCatching { resolvedDrawable?.toBitmap(width = 128, height = 128)?.asImageBitmap() }.getOrNull()
    }
    if (bitmap != null) {
        Box(modifier = frameMod, contentAlignment = Alignment.Center) {
            Image(
                bitmap = bitmap,
                contentDescription = override?.customLabel ?: app.label,
                colorFilter = colorFilter,
                modifier = Modifier.fillMaxSize().clip(shape)
            )
        }
    } else {
        Box(
            modifier = frameMod.background(Color(0xFF101113)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = (override?.customLabel ?: app.label).take(1).uppercase(),
                color = Color.White,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}
