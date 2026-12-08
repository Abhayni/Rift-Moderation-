package com.example

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.core.model.GestureAction
import com.example.core.model.AnimationStudioConfig
import com.example.core.model.OccupiedCell
import com.example.core.model.SmartToolbarShortcut
import com.example.telecom.CallActivity
import com.example.telecom.CallStateCoordinator
import com.example.ui.LauncherViewModel
import com.example.ui.screens.AnimationStudioScreen
import com.example.ui.screens.AppDrawerScreen
import com.example.ui.screens.BackupRestoreScreen
import com.example.ui.screens.CenterRoutes
import com.example.ui.screens.CustomizationCenterScreen
import com.example.ui.screens.DisplayRefreshStudioScreen
import com.example.ui.screens.GestureControlsScreen
import com.example.ui.screens.GlassMaterialStudioScreen
import com.example.ui.screens.GlobalAppearanceScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.HomeScreenStudioScreen
import com.example.ui.screens.IconCustomizationScreen
import com.example.ui.screens.LockScreenPreviewScreen
import com.example.ui.screens.MusicPlayerScreen
import com.example.ui.screens.NotificationCompanionScreen
import com.example.ui.screens.PhoneAppScreen
import com.example.ui.screens.QuickSettingsCompanionScreen
import com.example.ui.screens.SmartFloatingToolbarSettingsScreen
import com.example.ui.screens.ThemeModeMixStudioScreen
import com.example.ui.screens.ThemeStudioScreen
import com.example.ui.screens.TypographyIconRolesScreen
import com.example.ui.screens.UtilitiesHubScreen
import com.example.ui.screens.WallpaperStudioScreen
import com.example.ui.screens.WeatherConfigDialog
import com.example.ui.screens.WidgetStudioScreen
import com.example.ui.theme.ObsidianLiquidTheme
import com.example.ui.theme.ObsidianMotion
import com.example.ui.theme.toComposeColor
import com.example.ui.toolbar.SmartFloatingToolbarOverlayService
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.receiveAsFlow
import java.util.Locale

class MainActivity : ComponentActivity() {
    private val smartToolbarActions = Channel<SmartToolbarShortcut>(Channel.BUFFERED)
    internal val smartToolbarActionFlow: Flow<SmartToolbarShortcut> = smartToolbarActions.receiveAsFlow()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enqueueSmartToolbarAction(intent)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )
        setContent {
            val viewModel: LauncherViewModel = viewModel()
            ObsidianLiquidApp(viewModel = viewModel, quickActions = smartToolbarActionFlow)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        enqueueSmartToolbarAction(intent)
    }

    private fun enqueueSmartToolbarAction(intent: Intent?) {
        val shortcutName = intent?.getStringExtra(EXTRA_SMART_TOOLBAR_ACTION) ?: return
        val shortcut = SmartToolbarShortcut.entries.firstOrNull { it.name == shortcutName }
        if (shortcut != null) smartToolbarActions.trySend(shortcut)
        intent.removeExtra(EXTRA_SMART_TOOLBAR_ACTION)
    }

    companion object {
        const val EXTRA_SMART_TOOLBAR_ACTION = "com.example.extra.SMART_TOOLBAR_ACTION"
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Composable
fun ObsidianLiquidApp(
    viewModel: LauncherViewModel,
    quickActions: Flow<SmartToolbarShortcut> = emptyFlow()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val installedApps by viewModel.installedApps.collectAsStateWithLifecycle()
    val homeApps by viewModel.homeApps.collectAsStateWithLifecycle()
    val homeFolders by viewModel.homeFolders.collectAsStateWithLifecycle()
    val iconOverrides by viewModel.iconOverrides.collectAsStateWithLifecycle()
    val recentSearches by viewModel.recentSearches.collectAsStateWithLifecycle()
    val installedIconPacks by viewModel.installedIconPacks.collectAsStateWithLifecycle()
    val activeIconPackMap by viewModel.activeIconPackMap.collectAsStateWithLifecycle()
    val telemetry by viewModel.telemetry.collectAsStateWithLifecycle()
    val weatherState by viewModel.weatherState.collectAsStateWithLifecycle()
    val mediaState by viewModel.mediaState.collectAsStateWithLifecycle()
    val focusSeconds by viewModel.focusTimerSecondsLeft.collectAsStateWithLifecycle()
    val focusRunning by viewModel.focusTimerRunning.collectAsStateWithLifecycle()
    val callSnapshot by viewModel.callSnapshot.collectAsStateWithLifecycle()
    val liveNotifications by viewModel.liveNotifications.collectAsStateWithLifecycle()
    val notificationHistory by viewModel.notificationHistory.collectAsStateWithLifecycle()
    val notificationListenerConnected by viewModel.notificationListenerConnected.collectAsStateWithLifecycle()
    val habitEntries by viewModel.habitEntries.collectAsStateWithLifecycle()
    val calendarNotes by viewModel.calendarNotes.collectAsStateWithLifecycle()
    val displayDiagnostics by viewModel.displayDiagnostics.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val activity = remember(context) { context.findActivity() }
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    var showWeatherDialog by remember { mutableStateOf(false) }
    var overlayPermissionGranted by remember(context) {
        mutableStateOf(Settings.canDrawOverlays(context))
    }
    var pendingSmartToolbarEnable by remember { mutableStateOf(false) }

    DisposableEffect(lifecycleOwner, viewModel) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshTelemetryNow()
                val permissionGranted = Settings.canDrawOverlays(context)
                overlayPermissionGranted = permissionGranted
                if (pendingSmartToolbarEnable) {
                    pendingSmartToolbarEnable = false
                    if (permissionGranted) {
                        viewModel.updateSmartFloatingToolbar { it.copy(enabled = true) }
                    }
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    DisposableEffect(lifecycleOwner, state.smartFloatingToolbar.enabled, overlayPermissionGranted) {
        val enabled = state.smartFloatingToolbar.enabled
        if (enabled && overlayPermissionGranted) {
            val observer = LifecycleEventObserver { _, event ->
                when (event) {
                    Lifecycle.Event.ON_RESUME -> context.startService(
                        SmartFloatingToolbarOverlayService.visibilityIntent(context, launcherVisible = true)
                    )
                    Lifecycle.Event.ON_PAUSE -> context.startService(
                        SmartFloatingToolbarOverlayService.visibilityIntent(context, launcherVisible = false)
                    )
                    else -> Unit
                }
            }
            lifecycleOwner.lifecycle.addObserver(observer)
            context.startService(
                SmartFloatingToolbarOverlayService.serviceIntent(
                    context,
                    launcherVisible = lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)
                )
            )
            onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
        } else {
            context.stopService(Intent(context, SmartFloatingToolbarOverlayService::class.java))
            if (enabled && !overlayPermissionGranted) {
                viewModel.updateSmartFloatingToolbar { it.copy(enabled = false) }
            }
            onDispose { }
        }
    }

    DisposableEffect(viewModel, state.refreshRate.showFpsDiagnosticsBar) {
        if (state.refreshRate.showFpsDiagnosticsBar) {
            viewModel.displayRefreshController.startSampling()
        }
        onDispose {
            viewModel.displayRefreshController.stopSampling()
        }
    }

    LaunchedEffect(activity, state.refreshRate.requestedHz, state.refreshRate.selectedDisplayModeId) {
        if (activity != null) {
            viewModel.displayRefreshController.applyPreferredRefreshRate(
                activity = activity,
                requestedHz = state.refreshRate.requestedHz,
                explicitModeId = state.refreshRate.selectedDisplayModeId
            )
        }
    }

    val executeGesture: (GestureAction) -> Unit = { action ->
        when (action) {
            GestureAction.NONE -> Unit
            GestureAction.OPEN_APP_DRAWER, GestureAction.OPEN_SEARCH -> navController.navigate(CenterRoutes.APP_DRAWER)
            GestureAction.OPEN_NOTIFICATIONS -> navController.navigate(CenterRoutes.NOTIFICATIONS)
            GestureAction.OPEN_QUICK_SETTINGS -> navController.navigate(CenterRoutes.QUICK_SETTINGS)
            GestureAction.OPEN_LOCK_PREVIEW -> navController.navigate(CenterRoutes.LOCK_SCREEN)
            GestureAction.OPEN_CUSTOMIZATION_CENTER -> navController.navigate(CenterRoutes.CUSTOMIZATION_CENTER)
            GestureAction.OPEN_WALLPAPER_STUDIO -> navController.navigate(CenterRoutes.WALLPAPER_STUDIO)
            GestureAction.OPEN_MUSIC_PLAYER -> navController.navigate(CenterRoutes.MUSIC_PLAYER)
            GestureAction.OPEN_PHONE -> navController.navigate(CenterRoutes.PHONE_APP)
            GestureAction.OPEN_UTILITIES -> navController.navigate(CenterRoutes.UTILITIES_HUB)
            GestureAction.TOGGLE_FLASHLIGHT -> viewModel.toggleTorch()
            GestureAction.LAUNCH_APP -> {
                val targetPkg = state.gestures.gestureTargetPackage ?: installedApps.firstOrNull()?.packageName
                if (targetPkg != null) viewModel.launchPackage(targetPkg)
                else viewModel.emitMessage("Select an app in Gesture Controls")
            }
        }
    }

    LaunchedEffect(Unit) {
        viewModel.statusMessages.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    ObsidianLiquidTheme(
        appearance = state.appearance,
        themeMode = state.themeMode,
        glassMaterials = state.glassMaterials,
        typographyRoles = state.typographyRoles
    ) {
        val animCfg = state.animationStudio
        val refreshCfg = state.refreshRate

        fun animationForRoute(route: String?): AnimationStudioConfig =
            if (route == CenterRoutes.LOCK_SCREEN) {
                ObsidianMotion.withSpeedMultiplier(animCfg, state.lockScreen.animationSpeed)
            } else {
                animCfg
            }

        fun openAnimationEnabled(route: String?, animation: AnimationStudioConfig) =
            if (route == CenterRoutes.APP_DRAWER) animation.drawerOpenEnabled else animation.panelOpenEnabled

        fun closeAnimationEnabled(route: String?, animation: AnimationStudioConfig) =
            if (route == CenterRoutes.APP_DRAWER) animation.drawerCloseEnabled else animation.panelCloseEnabled

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = state.appearance.backgroundColorHex.toComposeColor(),
            snackbarHost = {
                SnackbarHost(hostState = snackbarHostState) { data ->
                    Snackbar(
                        snackbarData = data,
                        containerColor = Color(0xFF101113),
                        contentColor = state.appearance.primaryTextColorHex.toComposeColor(),
                        actionColor = state.appearance.accentColorHex.toComposeColor(),
                        modifier = Modifier.padding(bottom = 12.dp)
                    )
                }
            }
        ) { _ ->
            Box(modifier = Modifier.fillMaxSize()) {
                NavHost(
                    navController = navController,
                    startDestination = CenterRoutes.HOME,
                    enterTransition = {
                        val route = targetState.destination.route
                        val animation = animationForRoute(route)
                        ObsidianMotion.panelEnter(
                            animation,
                            refreshCfg,
                            enabled = openAnimationEnabled(route, animation),
                            direction = ObsidianMotion.PanelDirection.FORWARD
                        )
                    },
                    exitTransition = {
                        val route = initialState.destination.route
                        val animation = animationForRoute(route)
                        ObsidianMotion.panelExit(
                            animation,
                            refreshCfg,
                            enabled = closeAnimationEnabled(route, animation),
                            direction = ObsidianMotion.PanelDirection.FORWARD
                        )
                    },
                    popEnterTransition = {
                        val route = targetState.destination.route
                        val animation = animationForRoute(route)
                        ObsidianMotion.panelEnter(
                            animation,
                            refreshCfg,
                            enabled = openAnimationEnabled(route, animation),
                            direction = ObsidianMotion.PanelDirection.BACK
                        )
                    },
                    popExitTransition = {
                        val route = initialState.destination.route
                        val animation = animationForRoute(route)
                        ObsidianMotion.panelExit(
                            animation,
                            refreshCfg,
                            enabled = closeAnimationEnabled(route, animation),
                            direction = ObsidianMotion.PanelDirection.BACK
                        )
                    }
                ) {
                    // 1. Home Screen & Widgets
                    composable(CenterRoutes.HOME) {
                        BackHandler(enabled = true) { /* Launcher Home stays on Home */ }
                        HomeScreen(
                            state = state,
                            installedApps = installedApps,
                            homeApps = homeApps,
                            homeFolders = homeFolders,
                            iconOverrides = iconOverrides,
                            activeIconPackMap = activeIconPackMap,
                            iconPackRepo = viewModel.iconPackRepo,
                            weatherState = weatherState,
                            mediaState = mediaState,
                            telemetry = telemetry,
                            focusTimerSeconds = focusSeconds,
                            focusTimerRunning = focusRunning,
                            appWidgetHost = viewModel.appWidgetHost,
                            appWidgetManager = viewModel.appWidgetManager,
                            onToggleFocusTimer = viewModel::toggleFocusTimer,
                            onResetFocusTimer = viewModel::resetFocusTimer,
                            onTogglePlayPause = viewModel.mediaController::togglePlayPause,
                            onNextTrack = viewModel.mediaController::nextTrack,
                            onPrevTrack = viewModel.mediaController::previousTrack,
                            onLaunchApp = viewModel::launchApp,
                            onLaunchPackage = viewModel::launchPackage,
                            onMoveWidget = viewModel::moveWidget,
                            onResizeWidget = viewModel::resizeWidget,
                            onMoveWidgetOrder = viewModel::moveWidgetOrder,
                            onDuplicateWidget = viewModel::duplicateWidget,
                            onDeleteWidget = viewModel::deleteWidget,
                            onEditWidget = { widget ->
                                navController.navigate("${CenterRoutes.WIDGET_STUDIO}?widgetId=${widget.id}")
                            },
                            onToggleWidgetTodo = viewModel::toggleWidgetTodoItem,
                            onToggleWidgetGoal = viewModel::toggleWidgetGoalItem,
                            onToggleWidgetHabit = viewModel::toggleWidgetHabitItem,
                            onCycleWidgetQuote = viewModel::cycleWidgetQuote,
                            onCycleWidgetPhoto = viewModel::cycleWidgetPhoto,
                            onMoveHomeApp = viewModel::moveHomeApp,
                            onRemoveHomeApp = viewModel::removeHomeApp,
                            onCreateFolder = viewModel::createFolder,
                            onRenameFolder = viewModel::renameFolder,
                            onAddAppToFolder = viewModel::addAppToFolder,
                            onRemoveAppFromFolder = viewModel::removeAppFromFolder,
                            onMoveFolder = viewModel::moveFolder,
                            onDeleteFolder = viewModel::deleteFolder,
                            onSetDockPackage = viewModel::setDockPackageAt,
                            onExecuteGesture = executeGesture,
                            callSnapshot = callSnapshot,
                            latestNotification = liveNotifications.firstOrNull(),
                            onOpenDrawer = { navController.navigate(CenterRoutes.APP_DRAWER) },
                            onOpenNotifications = { navController.navigate(CenterRoutes.NOTIFICATIONS) },
                            onOpenQuickSettings = { navController.navigate(CenterRoutes.QUICK_SETTINGS) },
                            onOpenLockScreen = { navController.navigate(CenterRoutes.LOCK_SCREEN) },
                            onOpenCustomizationCenter = { navController.navigate(CenterRoutes.CUSTOMIZATION_CENTER) },
                            onOpenWidgetStudio = { navController.navigate(CenterRoutes.WIDGET_STUDIO) },
                            onOpenMusicPlayer = { navController.navigate(CenterRoutes.MUSIC_PLAYER) },
                            onOpenPhoneApp = { navController.navigate(CenterRoutes.PHONE_APP) },
                            onOpenUtilities = { navController.navigate(CenterRoutes.UTILITIES_HUB) },
                            onOpenCallScreen = {
                                context.startActivity(
                                    Intent(context, CallActivity::class.java).apply {
                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    }
                                )
                            },
                            onEndCall = { CallStateCoordinator.disconnectPrimary() },
                            onConfigureWeather = { showWeatherDialog = true },
                            liveNotifications = liveNotifications,
                            notificationListenerConnected = notificationListenerConnected,
                            onDismissNotification = viewModel::dismissNotification,
                            onDismissAllNotifications = viewModel::dismissAllNotifications,
                            onOpenNotification = viewModel::openNotification,
                            onTriggerNotificationAction = viewModel::triggerNotificationAction,
                            onToggleTorch = viewModel::toggleTorch,
                            onToggleAutoRotate = viewModel::toggleAutoRotate,
                            onToggleDnd = viewModel::toggleDnd,
                            onSetBrightnessSilent = viewModel::setSystemBrightnessSilent,
                            onSetBrightness = viewModel::setSystemBrightness,
                            onSetVolume = viewModel::setMediaVolume,
                            onOpenVolumePanel = viewModel::openSystemVolumeUi,
                            onSeekTrack = viewModel.mediaController::seekTo,
                            onOpenCamera = {
                                if (!viewModel.telemetryRepo.openCamera()) {
                                    viewModel.emitMessage("No camera application found")
                                }
                            },
                            onOpenUtilitiesTab = { tab -> navController.navigate("${CenterRoutes.UTILITIES_HUB}?tab=$tab") },
                            onUpdateQuickSettingsConfig = viewModel::updateQuickSettings,
                            onUpdateControlCenter = viewModel::updateControlCenter,
                            onToggleControlCenterTile = viewModel::toggleControlCenterTile,
                            onToggleControlCenterTileWide = viewModel::toggleControlCenterTileWide,
                            onMoveControlCenterTile = viewModel::moveControlCenterTile,
                            onOpenSystemPanel = viewModel.telemetryRepo::openSystemPanel,
                            onRefreshTelemetry = viewModel::refreshTelemetryNow,
                            onEmitMessage = viewModel::emitMessage
                        )
                    }

                    // 2. Notification Panel Companion
                    composable(CenterRoutes.NOTIFICATIONS) {
                        NotificationCompanionScreen(
                            state = state,
                            mediaState = mediaState,
                            telemetry = telemetry,
                            liveNotifications = liveNotifications,
                            notificationHistory = notificationHistory,
                            listenerConnected = notificationListenerConnected,
                            onToggleTorch = viewModel::toggleTorch,
                            onTogglePlayPause = viewModel.mediaController::togglePlayPause,
                            onNextTrack = viewModel.mediaController::nextTrack,
                            onPrevTrack = viewModel.mediaController::previousTrack,
                            onSeekTrack = viewModel.mediaController::seekTo,
                            onDismissNotification = viewModel::dismissNotification,
                            onDismissAllNotifications = viewModel::dismissAllNotifications,
                            onOpenNotification = viewModel::openNotification,
                            onClearHistory = viewModel::clearNotificationHistory,
                            onUpdateConfig = viewModel::updateNotificationPanel,
                            onOpenSystemPanel = viewModel.telemetryRepo::openSystemPanel,
                            onBack = { navController.popBackStack() },
                            onTriggerNotificationAction = viewModel::triggerNotificationAction,
                            onToggleAutoRotate = viewModel::toggleAutoRotate,
                            onToggleDnd = viewModel::toggleDnd,
                            onOpenVolumePanel = viewModel::openSystemVolumeUi,
                            onOpenMusicPlayer = { navController.navigate(CenterRoutes.MUSIC_PLAYER) },
                            onRefreshTelemetry = viewModel::refreshTelemetryNow
                        )
                    }

                    // 3. Quick Settings / Control Center Companion
                    composable(CenterRoutes.QUICK_SETTINGS) {
                        QuickSettingsCompanionScreen(
                            state = state,
                            mediaState = mediaState,
                            telemetry = telemetry,
                            focusTimerRunning = focusRunning,
                            onToggleTorch = viewModel::toggleTorch,
                            onToggleAutoRotate = viewModel::toggleAutoRotate,
                            onToggleDnd = viewModel::toggleDnd,
                            onSetBrightness = viewModel::setSystemBrightness,
                            onSetVolume = viewModel::setMediaVolume,
                            onTogglePlayPause = viewModel.mediaController::togglePlayPause,
                            onNextTrack = viewModel.mediaController::nextTrack,
                            onPrevTrack = viewModel.mediaController::previousTrack,
                            onToggleFocusTimer = viewModel::toggleFocusTimer,
                            onOpenCamera = {
                                if (!viewModel.telemetryRepo.openCamera()) {
                                    viewModel.emitMessage("No camera application found")
                                }
                            },
                            onOpenMusicPlayer = { navController.navigate(CenterRoutes.MUSIC_PLAYER) },
                            onOpenUtilities = { tab -> navController.navigate("${CenterRoutes.UTILITIES_HUB}?tab=$tab") },
                            onUpdateConfig = viewModel::updateQuickSettings,
                            onUpdateControlCenter = viewModel::updateControlCenter,
                            onToggleTileEnabled = viewModel::toggleControlCenterTile,
                            onToggleTileWide = viewModel::toggleControlCenterTileWide,
                            onMoveTile = viewModel::moveControlCenterTile,
                            onOpenSystemPanel = viewModel.telemetryRepo::openSystemPanel,
                            onBack = { navController.popBackStack() },
                            onSetBrightnessSilent = viewModel::setSystemBrightnessSilent,
                            onOpenVolumePanel = viewModel::openSystemVolumeUi,
                            onSeekTrack = viewModel.mediaController::seekTo,
                            onRefreshTelemetry = viewModel::refreshTelemetryNow
                        )
                    }

                    // 4. Lock Screen Companion
                    composable(CenterRoutes.LOCK_SCREEN) {
                        LockScreenPreviewScreen(
                            state = state,
                            weatherState = weatherState,
                            isDefaultLauncher = telemetry.isDefaultLauncher,
                            torchEnabled = telemetry.torchEnabled,
                            onToggleTorch = viewModel::toggleTorch,
                            onOpenCamera = {
                                if (!viewModel.telemetryRepo.openCamera()) {
                                    viewModel.emitMessage("No camera application found")
                                }
                            },
                            onEmitMessage = viewModel::emitMessage,
                            onUpdateConfig = viewModel::updateLockScreen,
                            onBack = { navController.popBackStack() }
                        )
                    }

                    // 5. Customization Center
                    composable(CenterRoutes.CUSTOMIZATION_CENTER) {
                        CustomizationCenterScreen(
                            state = state,
                            telemetry = telemetry,
                            onRefreshTelemetry = viewModel::refreshTelemetryNow,
                            onOpenHomeSettingsFallback = { viewModel.telemetryRepo.openSystemPanel("home_default") },
                            onEmitMessage = viewModel::emitMessage,
                            onNavigate = { route ->
                                if (route == CenterRoutes.HOME) {
                                    navController.popBackStack(CenterRoutes.HOME, inclusive = false)
                                } else {
                                    navController.navigate(route)
                                }
                            },
                            onSelectNextTheme = {
                                val themes = state.themes
                                val curIdx = themes.indexOfFirst { it.id == state.activeThemeId }
                                val next = themes[(curIdx + 1) % themes.size]
                                viewModel.selectTheme(next.id)
                            },
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(CenterRoutes.SMART_FLOATING_TOOLBAR) {
                        SmartFloatingToolbarSettingsScreen(
                            config = state.smartFloatingToolbar,
                            overlayPermissionGranted = overlayPermissionGranted,
                            onRequestOverlayPermission = {
                                pendingSmartToolbarEnable = true
                                try {
                                    context.startActivity(
                                        Intent(
                                            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                            Uri.parse("package:${context.packageName}")
                                        )
                                    )
                                } catch (_: ActivityNotFoundException) {
                                    pendingSmartToolbarEnable = false
                                    viewModel.emitMessage("Overlay permission settings are unavailable on this device")
                                }
                            },
                            onUpdateConfig = viewModel::updateSmartFloatingToolbar,
                            onBack = { navController.popBackStack() }
                        )
                    }

                    // 6. Widget Studio
                    composable(
                        route = "${CenterRoutes.WIDGET_STUDIO}?widgetId={widgetId}&openGallery={openGallery}",
                        arguments = listOf(navArgument("widgetId") {
                            type = NavType.StringType
                            nullable = true
                            defaultValue = null
                        }, navArgument("openGallery") {
                            type = NavType.BoolType
                            defaultValue = false
                        })
                    ) { entry ->
                        val widgetId = entry.arguments?.getString("widgetId")
                        val openGallery = entry.arguments?.getBoolean("openGallery") ?: false
                        val editingWidget = state.widgets.firstOrNull { it.id == widgetId }
                        val occupiedCells = remember(homeApps, homeFolders) {
                            homeApps.map { OccupiedCell(it.pageIndex, it.gridCol, it.gridRow) } +
                                homeFolders.map { OccupiedCell(it.pageIndex, it.gridCol, it.gridRow) }
                        }
                        WidgetStudioScreen(
                            state = state,
                            installedApps = installedApps,
                            occupiedIconCells = occupiedCells,
                            weatherState = weatherState,
                            mediaState = mediaState,
                            telemetry = telemetry,
                            focusTimerSeconds = focusSeconds,
                            focusTimerRunning = focusRunning,
                            appWidgetHost = viewModel.appWidgetHost,
                            appWidgetManager = viewModel.appWidgetManager,
                            initialEditingWidget = editingWidget,
                            openGalleryOnStart = openGallery,
                            onCommitStudioWidgets = viewModel::commitWidgetStudioSession,
                            onEmitMessage = viewModel::emitMessage,
                            onBack = { navController.popBackStack() }
                        )
                    }

                    // 7. Wallpaper Studio
                    composable(CenterRoutes.WALLPAPER_STUDIO) {
                        WallpaperStudioScreen(
                            state = state,
                            onUpdateWallpaper = viewModel::updateWallpaper,
                            onRestorePreviousWallpaper = viewModel::restorePreviousWallpaper,
                            onApplySystemWallpaper = viewModel::applySystemWallpaper,
                            onBack = { navController.popBackStack() }
                        )
                    }

                    // 8. App Drawer & iOS App Library
                    composable(CenterRoutes.APP_DRAWER) {
                        AppDrawerScreen(
                            state = state,
                            installedApps = installedApps,
                            iconOverrides = iconOverrides,
                            activeIconPackMap = activeIconPackMap,
                            iconPackRepo = viewModel.iconPackRepo,
                            homeFolders = homeFolders,
                            recentSearches = recentSearches,
                            onLaunchApp = viewModel::launchApp,
                            onLaunchShortcut = viewModel::launchAppShortcut,
                            onRecordSearch = viewModel::recordSearch,
                            onClearSearchHistory = viewModel::clearSearchHistory,
                            onPlaceAppOnHome = { pkg -> viewModel.placeAppOnHome(pkg) },
                            onAddAppToFolder = viewModel::addAppToFolder,
                            onSetCustomAppIcon = viewModel::setCustomAppIcon,
                            onClearCustomAppIcon = viewModel::clearCustomAppIcon,
                            onToggleFavorite = viewModel::toggleFavoriteApp,
                            onToggleHidden = viewModel::toggleHiddenApp,
                            onTogglePinHome = viewModel::togglePinToHome,
                            onOpenAppInfo = viewModel.appsRepo::openAppInfo,
                            onUpdateDrawer = viewModel::updateAppDrawer,
                            onSetLayoutMode = viewModel::setAppDrawerLayoutMode,
                            onBack = { navController.popBackStack() }
                        )
                    }

                    // 9. Music Player
                    composable(CenterRoutes.MUSIC_PLAYER) {
                        MusicPlayerScreen(
                            state = state,
                            mediaState = mediaState,
                            telemetry = telemetry,
                            onTogglePlayPause = viewModel.mediaController::togglePlayPause,
                            onNextTrack = viewModel.mediaController::nextTrack,
                            onPrevTrack = viewModel.mediaController::previousTrack,
                            onSeek = viewModel.mediaController::seekTo,
                            onToggleShuffle = viewModel.mediaController::toggleShuffle,
                            onToggleRepeat = viewModel.mediaController::toggleRepeat,
                            onToggleFavorite = viewModel.mediaController::toggleFavorite,
                            onSetVolume = viewModel::setMediaVolume,
                            onLoadLocalAudio = viewModel::loadLocalAudio,
                            onUpdateConfig = viewModel::updateMusicPlayer,
                            onBack = { navController.popBackStack() }
                        )
                    }

                    // 10. Animations & Transitions Studio
                    composable(CenterRoutes.ANIMATION_STUDIO) {
                        AnimationStudioScreen(
                            state = state,
                            onUpdateConfig = viewModel::updateAnimationStudio,
                            onApplyAndNotify = {
                                viewModel.emitMessage("Animation curves saved and applied")
                                navController.popBackStack()
                            },
                            onBack = { navController.popBackStack() }
                        )
                    }

                    // 11. Phone & Telecom Dialer Companion
                    composable(CenterRoutes.PHONE_APP) {
                        PhoneAppScreen(
                            state = state,
                            phoneRepo = viewModel.phoneRepo,
                            callSnapshot = callSnapshot,
                            onEmitMessage = viewModel::emitMessage,
                            onBack = { navController.popBackStack() }
                        )
                    }

                    // 12. Utilities Hub (Calculator, Timer/Clock, Diagnostics, Habits & Notes)
                    composable(
                        route = "${CenterRoutes.UTILITIES_HUB}?tab={tab}",
                        arguments = listOf(navArgument("tab") {
                            type = NavType.IntType
                            defaultValue = 0
                        })
                    ) { entry ->
                        val tab = entry.arguments?.getInt("tab") ?: 0
                        UtilitiesHubScreen(
                            state = state,
                            initialTab = tab,
                            installedApps = installedApps,
                            telemetry = telemetry,
                            displayDiagnostics = displayDiagnostics,
                            focusTimerSeconds = focusSeconds,
                            focusTimerRunning = focusRunning,
                            habitEntries = habitEntries,
                            calendarNotes = calendarNotes,
                            onToggleFocusTimer = viewModel::toggleFocusTimer,
                            onResetFocusTimer = viewModel::resetFocusTimer,
                            onAddHabit = viewModel::upsertHabitEntry,
                            onToggleHabit = viewModel::toggleHabitEntryToday,
                            onDeleteHabit = viewModel::deleteHabitEntry,
                            onSaveCalendarNote = viewModel::saveCalendarNote,
                            onLaunchApp = viewModel::launchApp,
                            onOpenSystemPanel = viewModel.telemetryRepo::openSystemPanel,
                            onBack = { navController.popBackStack() }
                        )
                    }

                    // 13. Ecosystem Theme Mode & Custom Mix Studio
                    composable(CenterRoutes.THEME_MODE_MIX) {
                        ThemeModeMixStudioScreen(
                            state = state,
                            onSetThemeMode = viewModel::setThemeMode,
                            onSetIosToneDark = viewModel::setIosToneDark,
                            onSetDynamicIslandEnabled = viewModel::setDynamicIslandEnabled,
                            onUpdateCustomMix = viewModel::updateCustomMix,
                            onBack = { navController.popBackStack() }
                        )
                    }

                    // 14. Glass Material Studio
                    composable(CenterRoutes.GLASS_MATERIAL_STUDIO) {
                        GlassMaterialStudioScreen(
                            state = state,
                            onUpdateGlassTarget = viewModel::updateGlassTarget,
                            onResetGlassMaterials = viewModel::resetGlassMaterials,
                            onBack = { navController.popBackStack() }
                        )
                    }

                    // 15. Typography & Icon Roles Studio
                    composable(CenterRoutes.TYPOGRAPHY_ROLES) {
                        TypographyIconRolesScreen(
                            state = state,
                            onUpdateTypographyRoles = viewModel::updateTypographyRoles,
                            onBack = { navController.popBackStack() }
                        )
                    }

                    // 16. Display & Refresh Rate Studio
                    composable(CenterRoutes.DISPLAY_REFRESH) {
                        DisplayRefreshStudioScreen(
                            state = state,
                            diagnostics = displayDiagnostics,
                            onApplyRefreshRate = { hz, modeId -> viewModel.applyRefreshRate(activity, hz, modeId) },
                            onUpdateRefreshConfig = viewModel::updateRefreshRate,
                            onOpenDisplaySettings = { viewModel.telemetryRepo.openSystemPanel("display") },
                            onBack = { navController.popBackStack() }
                        )
                    }

                    // Sub-studios inside Customization Center
                    composable(CenterRoutes.THEME_STUDIO) {
                        ThemeStudioScreen(
                            state = state,
                            onSelectTheme = viewModel::selectTheme,
                            onSaveCustomTheme = viewModel::saveAsCustomTheme,
                            onDuplicateTheme = viewModel::duplicateTheme,
                            onRenameTheme = viewModel::renameTheme,
                            onDeleteTheme = viewModel::deleteTheme,
                            onResetTheme = viewModel::resetActiveThemeToDefault,
                            onOpenBackup = { navController.navigate(CenterRoutes.BACKUP_RESTORE) },
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(CenterRoutes.APPEARANCE_STUDIO) {
                        GlobalAppearanceScreen(
                            state = state,
                            onApplyMaterialPreset = viewModel::applyMaterialPreset,
                            onUpdateAppearance = viewModel::updateAppearance,
                            onResetDefaults = viewModel::resetActiveThemeToDefault,
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(CenterRoutes.HOME_STUDIO) {
                        HomeScreenStudioScreen(
                            state = state,
                            telemetry = telemetry,
                            onRefreshTelemetry = viewModel::refreshTelemetryNow,
                            onEmitMessage = viewModel::emitMessage,
                            onUpdateHome = viewModel::updateHomeScreen,
                            onOpenDefaultHomeSettings = { viewModel.telemetryRepo.openSystemPanel("home_default") },
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(CenterRoutes.ICON_CUSTOMIZATION) {
                        IconCustomizationScreen(
                            state = state,
                            installedApps = installedApps,
                            installedIconPacks = installedIconPacks,
                            activeIconPackMap = activeIconPackMap,
                            iconOverrides = iconOverrides,
                            iconPackRepo = viewModel.iconPackRepo,
                            onSelectIconPack = viewModel::selectIconPack,
                            onRefreshIconPacks = viewModel::refreshIconPacks,
                            onUpdateHome = viewModel::updateHomeScreen,
                            onUpdateDrawer = viewModel::updateAppDrawer,
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(CenterRoutes.GESTURE_STUDIO) {
                        GestureControlsScreen(
                            state = state,
                            installedApps = installedApps,
                            onUpdateGestures = viewModel::updateGestures,
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(CenterRoutes.BACKUP_RESTORE) {
                        BackupRestoreScreen(
                            state = state,
                            onExportJson = viewModel::exportFullBackupJson,
                            onImportJson = viewModel::importStateJson,
                            onImportSelective = viewModel::importSelectiveJson,
                            onResetSection = viewModel::resetSection,
                            onResetDefaults = viewModel::resetAllDefaults,
                            onEmitMessage = viewModel::emitMessage,
                            onBack = { navController.popBackStack() }
                        )
                    }
                }

                LaunchedEffect(navController, quickActions) {
                    quickActions.collect { shortcut ->
                        val route = when (shortcut) {
                            SmartToolbarShortcut.NOTIFICATIONS -> CenterRoutes.NOTIFICATIONS
                            SmartToolbarShortcut.QUICK_SETTINGS -> CenterRoutes.QUICK_SETTINGS
                            SmartToolbarShortcut.LOCK_SCREEN -> CenterRoutes.LOCK_SCREEN
                            SmartToolbarShortcut.PHONE -> CenterRoutes.PHONE_APP
                            SmartToolbarShortcut.TOOLS -> CenterRoutes.UTILITIES_HUB
                            SmartToolbarShortcut.ADD_WIDGETS -> "${CenterRoutes.WIDGET_STUDIO}?openGallery=true"
                            SmartToolbarShortcut.WIDGET_STUDIO -> CenterRoutes.WIDGET_STUDIO
                            SmartToolbarShortcut.CUSTOMIZE -> CenterRoutes.CUSTOMIZATION_CENTER
                        }
                        navController.navigate(route) {
                            popUpTo(CenterRoutes.HOME) { inclusive = false }
                            launchSingleTop = true
                        }
                    }
                }

                if (state.refreshRate.showFpsDiagnosticsBar) {
                    val accent = state.appearance.accentColorHex.toComposeColor()
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .windowInsetsPadding(WindowInsets.statusBars)
                            .padding(top = 6.dp, end = 12.dp)
                            .clip(RoundedCornerShape(50))
                            .background(Color(0xCC08090B))
                            .border(0.8.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(50))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                            .testTag("fps_diagnostics_bar"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${displayDiagnostics.activeHz.toInt()}Hz · ${String.format(Locale.US, "%.0f", displayDiagnostics.measuredFps)} FPS",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.SemiBold),
                            color = accent
                        )
                    }
                }
            }
        }

        if (showWeatherDialog) {
            WeatherConfigDialog(
                cityPresets = viewModel.weatherRepo.cityPresets,
                onPickCity = { city -> viewModel.configureCityWeather(city.name, city.lat, city.lon) },
                onUseDeviceLocation = viewModel::configureDeviceLocationWeather,
                onClearWeather = viewModel::clearWeatherConfig,
                onDismiss = { showWeatherDialog = false }
            )
        }
    }
}
