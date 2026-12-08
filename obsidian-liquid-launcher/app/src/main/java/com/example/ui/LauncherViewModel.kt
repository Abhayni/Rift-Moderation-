package com.example.ui

import android.app.Activity
import android.app.Application
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetManager
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.model.AnimationStudioConfig
import com.example.core.model.AppDrawerConfig
import com.example.core.model.BackupSection
import com.example.core.model.ControlCenterConfig
import com.example.core.model.ControlCenterTileType
import com.example.core.model.CustomMixConfig
import com.example.core.model.DefaultPresets
import com.example.core.model.DrawerLayoutMode
import com.example.core.model.GestureConfig
import com.example.core.model.GlassMaterialStudioConfig
import com.example.core.model.GlassSurfaceStyle
import com.example.core.model.GlassTargetSurface
import com.example.core.model.GlobalAppearanceConfig
import com.example.core.model.HomeScreenConfig
import com.example.core.model.LockScreenConfig
import com.example.core.model.MaterialPreset
import com.example.core.model.MusicPlayerConfig
import com.example.core.model.NotificationPanelConfig
import com.example.core.model.ObsidianLauncherState
import com.example.core.model.OccupiedCell
import com.example.core.model.PlacedWidget
import com.example.core.model.PlacementValidation
import com.example.core.model.PreviousWallpaperSnapshot
import com.example.core.model.QuickSettingsConfig
import com.example.core.model.RefreshRateConfig
import com.example.core.model.SmartFloatingToolbarConfig
import com.example.core.model.ThemeMode
import com.example.core.model.ThemeProfile
import com.example.core.model.TypographyRoleConfig
import com.example.core.model.WallpaperConfig
import com.example.core.model.WeatherLocationConfig
import com.example.core.model.WidgetGridLayoutEngine
import com.example.core.model.WidgetPackPreset
import com.example.core.model.WidgetStyleConfig
import com.example.core.model.WidgetType
import com.example.ui.widgets.ObsidianAppWidgetHost
import com.example.data.AppShortcutItem
import com.example.data.DisplayRefreshController
import com.example.data.DisplayRefreshDiagnostics
import com.example.data.IconPackInfo
import com.example.data.IconPackRepository
import com.example.data.InstalledApp
import com.example.data.InstalledAppsRepository
import com.example.data.LauncherPreferencesRepository
import com.example.data.ObsidianFullBackup
import com.example.data.MediaPlaybackController
import com.example.data.MediaTrackState
import com.example.data.SystemTelemetryRepository
import com.example.data.SystemTelemetrySnapshot
import com.example.data.WallpaperApplier
import com.example.data.WallpaperTarget
import com.example.data.WeatherDataState
import com.example.data.WeatherRepository
import com.example.data.db.AppIconOverrideEntity
import com.example.data.db.CalendarNoteEntity
import com.example.data.db.HabitEntryEntity
import com.example.data.db.HomeAppPlacementEntity
import com.example.data.db.HomeFolderEntity
import com.example.data.db.NotificationHistoryEntity
import com.example.data.db.ObsidianDatabase
import com.example.data.db.SearchHistoryEntity
import com.example.notifications.LiveSystemNotification
import com.example.notifications.NotificationMirrorHub
import com.example.telecom.CallStateCoordinator
import com.example.telecom.PhoneContactsRepository
import com.example.telecom.TelecomCallSnapshot
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

class LauncherViewModel(application: Application) : AndroidViewModel(application) {

    companion object {
        const val APPWIDGET_HOST_ID = 1042
    }

    val prefsRepo = LauncherPreferencesRepository(application)
    val appsRepo = InstalledAppsRepository(application)
    val telemetryRepo = SystemTelemetryRepository(application)
    val weatherRepo = WeatherRepository(application)
    val mediaController = MediaPlaybackController(application, viewModelScope)
    val wallpaperApplier = WallpaperApplier(application)
    val iconPackRepo = IconPackRepository(application)
    val phoneRepo = PhoneContactsRepository(application)
    val displayRefreshController = DisplayRefreshController(application)
    private val dao = ObsidianDatabase.getInstance(application).obsidianDao()

    val appWidgetManager: AppWidgetManager? = runCatching {
        AppWidgetManager.getInstance(application)
    }.getOrNull()

    val appWidgetHost: ObsidianAppWidgetHost? = runCatching {
        ObsidianAppWidgetHost(application, APPWIDGET_HOST_ID).also { it.startListening() }
    }.getOrNull()

    val state: StateFlow<ObsidianLauncherState> = prefsRepo.stateFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, ObsidianLauncherState())

    val homeApps: StateFlow<List<HomeAppPlacementEntity>> = dao.observeHomeApps()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val homeFolders: StateFlow<List<HomeFolderEntity>> = dao.observeFolders()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val iconOverrides: StateFlow<Map<String, AppIconOverrideEntity>> = dao.observeIconOverrides()
        .map { list -> list.associateBy { it.packageName } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    val recentSearches: StateFlow<List<SearchHistoryEntity>> = dao.observeRecentSearches()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val notificationHistory: StateFlow<List<NotificationHistoryEntity>> = dao.observeNotificationHistory()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val habitEntries: StateFlow<List<HabitEntryEntity>> = dao.observeHabits()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val calendarNotes: StateFlow<List<CalendarNoteEntity>> = dao.observeCalendarNotes()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val callSnapshot: StateFlow<TelecomCallSnapshot> = CallStateCoordinator.snapshot
    val liveNotifications: StateFlow<List<LiveSystemNotification>> = NotificationMirrorHub.activeNotifications
    val notificationListenerConnected: StateFlow<Boolean> = NotificationMirrorHub.isConnected
    val displayDiagnostics: StateFlow<DisplayRefreshDiagnostics> = displayRefreshController.diagnostics

    private val _installedApps = MutableStateFlow<List<InstalledApp>>(emptyList())
    val installedApps: StateFlow<List<InstalledApp>> = _installedApps.asStateFlow()

    private val _installedIconPacks = MutableStateFlow<List<IconPackInfo>>(emptyList())
    val installedIconPacks: StateFlow<List<IconPackInfo>> = _installedIconPacks.asStateFlow()

    private val _activeIconPackMap = MutableStateFlow<Map<String, String>>(emptyMap())
    val activeIconPackMap: StateFlow<Map<String, String>> = _activeIconPackMap.asStateFlow()

    private val _telemetry = MutableStateFlow(telemetryRepo.readSnapshot())
    val telemetry: StateFlow<SystemTelemetrySnapshot> = _telemetry.asStateFlow()

    private val _weatherState = MutableStateFlow<WeatherDataState>(WeatherDataState.Unconfigured)
    val weatherState: StateFlow<WeatherDataState> = _weatherState.asStateFlow()

    val mediaState: StateFlow<MediaTrackState> = mediaController.trackState

    private val _statusMessages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val statusMessages = _statusMessages.asSharedFlow()

    private val _focusTimerSecondsLeft = MutableStateFlow(25 * 60)
    val focusTimerSecondsLeft: StateFlow<Int> = _focusTimerSecondsLeft.asStateFlow()

    private val _focusTimerRunning = MutableStateFlow(false)
    val focusTimerRunning: StateFlow<Boolean> = _focusTimerRunning.asStateFlow()

    init {
        refreshInstalledApps()
        refreshIconPacks()
        viewModelScope.launch {
            while (true) {
                _telemetry.value = telemetryRepo.readSnapshot()
                mediaController.syncSystemMediaSessions()
                delay(2000L)
            }
        }
        viewModelScope.launch {
            val initial = prefsRepo.stateFlow.first()
            val cols = initial.homeScreen.gridColumns.coerceAtLeast(2)
            val rows = initial.homeScreen.gridRows.coerceAtLeast(3)
            val pages = initial.homeScreen.pageCount.coerceAtLeast(1)
            val outOfBoundsOrOverlap = WidgetGridLayoutEngine.hasAnyOverlap(initial.widgets) ||
                initial.widgets.any {
                    it.pageIndex !in 0 until pages ||
                        !WidgetGridLayoutEngine.isWithinBounds(it.gridCol, it.gridRow, it.colSpan, it.rowSpan, cols, rows)
                }
            if (outOfBoundsOrOverlap) {
                prefsRepo.updateState { s ->
                    s.copy(
                        widgets = WidgetGridLayoutEngine.sanitizeWidgetLayout(
                            s.widgets,
                            s.homeScreen.gridColumns.coerceAtLeast(2),
                            s.homeScreen.gridRows.coerceAtLeast(3),
                            s.homeScreen.pageCount.coerceAtLeast(1)
                        )
                    )
                }
            }
            if (initial.weatherLocation.configured) {
                refreshWeather(initial.weatherLocation)
            }
            initial.appDrawer.selectedIconPackPackage?.let { packPkg ->
                _activeIconPackMap.value = iconPackRepo.loadIconPackMapping(packPkg)
            }
        }
        viewModelScope.launch {
            while (true) {
                delay(1000L)
                if (_focusTimerRunning.value) {
                    val next = (_focusTimerSecondsLeft.value - 1).coerceAtLeast(0)
                    _focusTimerSecondsLeft.value = next
                    if (next == 0) _focusTimerRunning.value = false
                }
            }
        }
    }

    fun toggleFocusTimer() {
        _focusTimerRunning.value = !_focusTimerRunning.value
    }

    fun resetFocusTimer() {
        _focusTimerRunning.value = false
        _focusTimerSecondsLeft.value = 25 * 60
    }

    fun emitMessage(msg: String) {
        _statusMessages.tryEmit(msg)
    }

    fun refreshInstalledApps() {
        viewModelScope.launch {
            val apps = appsRepo.loadInstalledApps()
            _installedApps.value = apps
            val currentDock = state.value.homeScreen.dockPackages
            if (currentDock.isEmpty() && apps.isNotEmpty()) {
                val defaults = pickDefaultDockPackages(apps, state.value.homeScreen.dockIconCount)
                if (defaults.isNotEmpty()) {
                    prefsRepo.updateState { s ->
                        s.copy(homeScreen = s.homeScreen.copy(dockPackages = defaults))
                    }
                }
            }
        }
    }

    fun refreshIconPacks() {
        _installedIconPacks.value = iconPackRepo.discoverInstalledIconPacks()
    }

    fun selectIconPack(packageName: String?) {
        viewModelScope.launch {
            prefsRepo.updateState { s ->
                s.copy(appDrawer = s.appDrawer.copy(selectedIconPackPackage = packageName))
            }
            _activeIconPackMap.value = if (packageName != null) {
                iconPackRepo.loadIconPackMapping(packageName)
            } else {
                emptyMap()
            }
            emitMessage(if (packageName == null) "Restored system icons" else "Applied icon pack")
        }
    }

    fun setCustomAppIcon(packageName: String, customLabel: String?, customImageUri: String?, iconPackDrawableName: String? = null) {
        viewModelScope.launch {
            dao.upsertIconOverride(
                AppIconOverrideEntity(
                    packageName = packageName,
                    customLabel = customLabel?.takeIf { it.isNotBlank() },
                    customImageUri = customImageUri?.takeIf { it.isNotBlank() },
                    iconPackDrawableName = iconPackDrawableName?.takeIf { it.isNotBlank() }
                )
            )
            emitMessage("Updated custom icon & label")
        }
    }

    fun clearCustomAppIcon(packageName: String) {
        viewModelScope.launch {
            dao.deleteIconOverride(packageName)
            emitMessage("Reset app icon to default")
        }
    }

    fun loadAppShortcuts(packageName: String): List<AppShortcutItem> = iconPackRepo.loadAppShortcuts(packageName)

    fun launchAppShortcut(shortcut: AppShortcutItem) {
        if (!iconPackRepo.launchAppShortcut(shortcut)) {
            emitMessage("Shortcut unavailable")
        }
    }

    private fun pickDefaultDockPackages(apps: List<InstalledApp>, count: Int): List<String> {
        val preferredKeywords = listOf("dialer", "phone", "messaging", "sms", "chrome", "browser", "camera")
        val matched = mutableListOf<String>()
        for (kw in preferredKeywords) {
            val found = apps.firstOrNull {
                (it.packageName.lowercase().contains(kw) || it.label.lowercase().contains(kw)) &&
                    !matched.contains(it.packageName)
            }
            if (found != null) matched.add(found.packageName)
        }
        for (app in apps) {
            if (matched.size >= count) break
            if (!matched.contains(app.packageName)) matched.add(app.packageName)
        }
        return matched.take(count)
    }

    fun launchApp(app: InstalledApp) {
        val animate = state.value.animationStudio.globalAnimationsEnabled && state.value.animationStudio.appOpenEnabled
        val launched = appsRepo.launchApp(app, useTransition = animate)
        if (launched) {
            viewModelScope.launch {
                prefsRepo.updateState { s ->
                    val recent = (listOf(app.packageName) + s.appDrawer.recentPackages.filter { it != app.packageName }).take(12)
                    s.copy(appDrawer = s.appDrawer.copy(recentPackages = recent))
                }
            }
        } else {
            emitMessage("Unable to launch ${app.label}")
        }
    }

    fun launchPackage(packageName: String) {
        val animate = state.value.animationStudio.globalAnimationsEnabled && state.value.animationStudio.appOpenEnabled
        if (appsRepo.launchByPackage(packageName, useTransition = animate)) {
            viewModelScope.launch {
                prefsRepo.updateState { s ->
                    val recent = (listOf(packageName) + s.appDrawer.recentPackages.filter { it != packageName }).take(12)
                    s.copy(appDrawer = s.appDrawer.copy(recentPackages = recent))
                }
            }
        } else {
            emitMessage("App unavailable")
        }
    }

    // --- Room Workspace Apps & Folders ---
    fun placeAppOnHome(packageName: String, pageIndex: Int = 1, col: Int = 0, row: Int = 0) {
        viewModelScope.launch {
            val cols = state.value.homeScreen.gridColumns.coerceAtLeast(2)
            val rows = state.value.homeScreen.gridRows.coerceAtLeast(3)
            val targetPage = pageIndex.coerceIn(0, (state.value.homeScreen.pageCount - 1).coerceAtLeast(0))
            val targetCol = col.coerceIn(0, cols - 1)
            val targetRow = row.coerceIn(0, rows - 1)
            val occupied = isCellOccupiedOnHome(targetPage, targetCol, targetRow)
            val (finalCol, finalRow) = if (occupied) findFreeIconCell(targetPage, cols, rows) else targetCol to targetRow
            val entity = HomeAppPlacementEntity(
                id = "app_${UUID.randomUUID().toString().take(8)}",
                packageName = packageName,
                pageIndex = targetPage,
                gridCol = finalCol,
                gridRow = finalRow
            )
            dao.upsertHomeApp(entity)
            emitMessage("Placed app on Home Page ${entity.pageIndex + 1}")
        }
    }

    fun moveHomeApp(id: String, newPage: Int, newCol: Int, newRow: Int) {
        viewModelScope.launch {
            val current = homeApps.value.firstOrNull { it.id == id } ?: return@launch
            val cols = state.value.homeScreen.gridColumns.coerceAtLeast(2)
            val rows = state.value.homeScreen.gridRows.coerceAtLeast(3)
            val maxPage = (state.value.homeScreen.pageCount - 1).coerceAtLeast(0)
            val clampedPage = newPage.coerceIn(0, maxPage)
            val clampedCol = newCol.coerceIn(0, cols - 1)
            val clampedRow = newRow.coerceIn(0, rows - 1)
            val occupied = isCellOccupiedOnHome(clampedPage, clampedCol, clampedRow, excludeAppId = id)
            if (occupied) {
                val fallback = findFreeIconCell(clampedPage, cols, rows)
                dao.upsertHomeApp(current.copy(pageIndex = clampedPage, gridCol = fallback.first, gridRow = fallback.second))
            } else {
                dao.upsertHomeApp(current.copy(pageIndex = clampedPage, gridCol = clampedCol, gridRow = clampedRow))
            }
        }
    }

    private fun isCellOccupiedOnHome(
        page: Int,
        col: Int,
        row: Int,
        excludeAppId: String? = null,
        excludeFolderId: String? = null
    ): Boolean {
        val busyApp = homeApps.value.any {
            it.id != excludeAppId && it.pageIndex == page && it.gridCol == col && it.gridRow == row
        }
        val busyFolder = homeFolders.value.any {
            it.id != excludeFolderId && it.pageIndex == page && it.gridCol == col && it.gridRow == row
        }
        val busyWidget = state.value.widgets.any {
            it.pageIndex == page && col in it.gridCol until (it.gridCol + it.colSpan) &&
                row in it.gridRow until (it.gridRow + it.rowSpan)
        }
        return busyApp || busyFolder || busyWidget
    }

    private fun findFreeIconCell(page: Int, cols: Int, rows: Int): Pair<Int, Int> {
        for (r in 0 until rows) {
            for (c in 0 until cols) {
                val busyApp = homeApps.value.any { it.pageIndex == page && it.gridCol == c && it.gridRow == r }
                val busyFolder = homeFolders.value.any { it.pageIndex == page && it.gridCol == c && it.gridRow == r }
                val busyWidget = state.value.widgets.any {
                    it.pageIndex == page && c in it.gridCol until (it.gridCol + it.colSpan) &&
                        r in it.gridRow until (it.gridRow + it.rowSpan)
                }
                if (!busyApp && !busyFolder && !busyWidget) return c to r
            }
        }
        return 0 to (rows - 1).coerceAtLeast(0)
    }

    fun removeHomeApp(id: String) {
        viewModelScope.launch {
            dao.deleteHomeApp(id)
        }
    }

    fun createFolder(title: String, pageIndex: Int = 1, col: Int = 0, row: Int = 1, initialPackages: List<String> = emptyList()) {
        viewModelScope.launch {
            val cols = state.value.homeScreen.gridColumns.coerceAtLeast(2)
            val rows = state.value.homeScreen.gridRows.coerceAtLeast(3)
            val targetPage = pageIndex.coerceIn(0, (state.value.homeScreen.pageCount - 1).coerceAtLeast(0))
            val targetCol = col.coerceIn(0, cols - 1)
            val targetRow = row.coerceIn(0, rows - 1)
            val occupied = isCellOccupiedOnHome(targetPage, targetCol, targetRow)
            val (finalCol, finalRow) = if (occupied) findFreeIconCell(targetPage, cols, rows) else targetCol to targetRow
            val folder = HomeFolderEntity(
                id = "fld_${UUID.randomUUID().toString().take(8)}",
                title = title.ifBlank { "Folder" },
                pageIndex = targetPage,
                gridCol = finalCol,
                gridRow = finalRow,
                memberPackagesCsv = initialPackages.distinct().joinToString(",")
            )
            dao.upsertFolder(folder)
            emitMessage("Created folder \"${folder.title}\"")
        }
    }

    fun renameFolder(folderId: String, newTitle: String) {
        val clean = newTitle.trim().ifBlank { return }
        viewModelScope.launch {
            val current = homeFolders.value.firstOrNull { it.id == folderId } ?: return@launch
            dao.upsertFolder(current.copy(title = clean))
        }
    }

    fun addAppToFolder(folderId: String, packageName: String) {
        viewModelScope.launch {
            val current = homeFolders.value.firstOrNull { it.id == folderId } ?: return@launch
            val members = current.memberPackagesCsv.split(",").filter { it.isNotBlank() }.toMutableList()
            if (packageName !in members) members.add(packageName)
            dao.upsertFolder(current.copy(memberPackagesCsv = members.joinToString(",")))
        }
    }

    fun removeAppFromFolder(folderId: String, packageName: String) {
        viewModelScope.launch {
            val current = homeFolders.value.firstOrNull { it.id == folderId } ?: return@launch
            val members = current.memberPackagesCsv.split(",").filter { it.isNotBlank() && it != packageName }
            dao.upsertFolder(current.copy(memberPackagesCsv = members.joinToString(",")))
        }
    }

    fun moveFolder(folderId: String, newPage: Int, newCol: Int, newRow: Int) {
        viewModelScope.launch {
            val current = homeFolders.value.firstOrNull { it.id == folderId } ?: return@launch
            val cols = state.value.homeScreen.gridColumns.coerceAtLeast(2)
            val rows = state.value.homeScreen.gridRows.coerceAtLeast(3)
            val maxPage = (state.value.homeScreen.pageCount - 1).coerceAtLeast(0)
            val clampedPage = newPage.coerceIn(0, maxPage)
            val clampedCol = newCol.coerceIn(0, cols - 1)
            val clampedRow = newRow.coerceIn(0, rows - 1)
            val occupied = isCellOccupiedOnHome(clampedPage, clampedCol, clampedRow, excludeFolderId = folderId)
            if (occupied) {
                val fallback = findFreeIconCell(clampedPage, cols, rows)
                dao.upsertFolder(current.copy(pageIndex = clampedPage, gridCol = fallback.first, gridRow = fallback.second))
            } else {
                dao.upsertFolder(current.copy(pageIndex = clampedPage, gridCol = clampedCol, gridRow = clampedRow))
            }
        }
    }

    fun deleteFolder(folderId: String) {
        viewModelScope.launch {
            dao.deleteFolder(folderId)
            emitMessage("Folder removed")
        }
    }

    fun recordSearch(query: String) {
        val clean = query.trim()
        if (clean.length < 2) return
        viewModelScope.launch {
            dao.upsertSearch(SearchHistoryEntity(queryText = clean, timestampMs = System.currentTimeMillis()))
        }
    }

    fun clearSearchHistory() {
        viewModelScope.launch {
            dao.clearSearchHistory()
        }
    }

    fun toggleFavoriteApp(packageName: String) {
        viewModelScope.launch {
            prefsRepo.updateState { s ->
                val cur = s.appDrawer.favoritePackages
                val next = if (packageName in cur) cur - packageName else cur + packageName
                s.copy(appDrawer = s.appDrawer.copy(favoritePackages = next))
            }
        }
    }

    fun toggleHiddenApp(packageName: String) {
        viewModelScope.launch {
            prefsRepo.updateState { s ->
                val cur = s.appDrawer.hiddenPackages
                val next = if (packageName in cur) cur - packageName else cur + packageName
                s.copy(appDrawer = s.appDrawer.copy(hiddenPackages = next))
            }
        }
    }

    fun togglePinToHome(packageName: String) {
        viewModelScope.launch {
            prefsRepo.updateState { s ->
                val cur = s.appDrawer.pinnedHomePackages
                val next = if (packageName in cur) cur - packageName else cur + packageName
                s.copy(appDrawer = s.appDrawer.copy(pinnedHomePackages = next))
            }
        }
    }

    fun setDockPackageAt(slotIndex: Int, packageName: String) {
        viewModelScope.launch {
            prefsRepo.updateState { s ->
                val list = s.homeScreen.dockPackages.toMutableList()
                while (list.size <= slotIndex) list.add(packageName)
                list[slotIndex] = packageName
                s.copy(homeScreen = s.homeScreen.copy(dockPackages = list))
            }
        }
    }

    // --- Weather ---
    fun configureCityWeather(cityName: String, lat: Double, lon: Double) {
        val cfg = WeatherLocationConfig(configured = true, cityName = cityName, latitude = lat, longitude = lon)
        viewModelScope.launch {
            prefsRepo.updateState { it.copy(weatherLocation = cfg) }
            refreshWeather(cfg)
        }
    }

    fun configureDeviceLocationWeather() {
        val coords = weatherRepo.readCoarseDeviceLocation()
        if (coords != null) {
            configureCityWeather("Current Location", coords.first, coords.second)
        } else {
            emitMessage("Location unavailable. Pick a city or enable location services.")
        }
    }

    fun clearWeatherConfig() {
        viewModelScope.launch {
            prefsRepo.updateState { it.copy(weatherLocation = WeatherLocationConfig()) }
            _weatherState.value = WeatherDataState.Unconfigured
        }
    }

    fun refreshWeather(cfg: WeatherLocationConfig = state.value.weatherLocation) {
        if (!cfg.configured) {
            _weatherState.value = WeatherDataState.Unconfigured
            return
        }
        viewModelScope.launch {
            _weatherState.value = WeatherDataState.Loading
            _weatherState.value = weatherRepo.fetchWeather(cfg)
        }
    }

    // --- Hardware & System Controls ---
    fun toggleTorch() {
        val ok = telemetryRepo.toggleTorch()
        _telemetry.value = telemetryRepo.readSnapshot()
        if (!ok) emitMessage("Flashlight hardware not available on this device")
    }

    fun setMediaVolume(fraction: Float) {
        telemetryRepo.setMediaVolume(fraction)
        _telemetry.value = telemetryRepo.readSnapshot()
    }

    fun refreshTelemetryNow() {
        _telemetry.value = telemetryRepo.readSnapshot()
        mediaController.syncSystemMediaSessions()
    }

    fun openSystemVolumeUi() {
        telemetryRepo.showSystemVolumeOverlay()
    }

    fun setSystemBrightnessSilent(fraction: Float): Boolean {
        return telemetryRepo.setSystemBrightness(fraction)
    }

    fun setSystemBrightness(fraction: Float) {
        if (!telemetryRepo.setSystemBrightness(fraction)) {
            telemetryRepo.openSystemPanel("write_settings")
            emitMessage("Grant Modify System Settings permission to adjust hardware brightness")
        } else {
            _telemetry.value = telemetryRepo.readSnapshot()
        }
    }

    fun toggleAutoRotate() {
        if (!telemetryRepo.toggleAutoRotate()) {
            emitMessage("Grant Modify System Settings permission for Auto-Rotate toggle")
        }
        _telemetry.value = telemetryRepo.readSnapshot()
    }

    fun toggleDnd() {
        if (!telemetryRepo.toggleDnd()) {
            emitMessage("Grant Do Not Disturb access in Android Settings")
        }
        _telemetry.value = telemetryRepo.readSnapshot()
    }

    fun dismissNotification(key: String) {
        NotificationMirrorHub.dismissSingle(key)
    }

    fun dismissAllNotifications() {
        NotificationMirrorHub.dismissAllClearable()
    }

    fun openNotification(item: LiveSystemNotification) {
        if (!NotificationMirrorHub.openNotification(item)) {
            emitMessage("Unable to open notification target")
        }
    }

    fun triggerNotificationAction(key: String, actionIndex: Int, replyText: String? = null) {
        if (!NotificationMirrorHub.triggerAction(key, actionIndex, replyText)) {
            emitMessage("Notification action unavailable")
        } else if (!replyText.isNullOrBlank()) {
            emitMessage("Reply sent")
        }
    }

    fun clearNotificationHistory() {
        viewModelScope.launch {
            dao.clearNotificationHistory()
            emitMessage("Cleared notification history")
        }
    }

    fun setNotificationHistoryEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.updateState { it.copy(notificationHistoryEnabled = enabled) }
        }
    }

    // --- Appearance & Themes ---
    fun updateAppearance(transform: (GlobalAppearanceConfig) -> GlobalAppearanceConfig) {
        viewModelScope.launch {
            prefsRepo.updateState { s ->
                val updatedAppearance = transform(s.appearance)
                val updatedThemes = s.themes.map { theme ->
                    if (theme.id == s.activeThemeId && !theme.isBuiltIn) {
                        theme.copy(appearance = updatedAppearance)
                    } else theme
                }
                s.copy(appearance = updatedAppearance, themes = updatedThemes)
            }
        }
    }

    fun applyMaterialPreset(preset: MaterialPreset) {
        val (trans, blur, borderA) = DefaultPresets.presetDefaults(preset)
        updateAppearance {
            it.copy(
                materialPreset = preset,
                glassTransparency = trans,
                blurIntensity = blur,
                borderAlpha = borderA
            )
        }
    }

    fun selectTheme(themeId: String) {
        viewModelScope.launch {
            prefsRepo.updateState { s ->
                val target = s.themes.firstOrNull { it.id == themeId } ?: return@updateState s
                s.copy(activeThemeId = target.id, appearance = target.appearance)
            }
        }
    }

    fun saveAsCustomTheme(name: String) {
        val cleanName = name.trim().ifBlank { "Custom Theme" }
        viewModelScope.launch {
            prefsRepo.updateState { s ->
                val newId = "custom_${UUID.randomUUID().toString().take(8)}"
                val newTheme = ThemeProfile(id = newId, name = cleanName, isBuiltIn = false, appearance = s.appearance)
                s.copy(activeThemeId = newId, themes = s.themes + newTheme)
            }
            emitMessage("Saved theme \"$cleanName\"")
        }
    }

    fun duplicateTheme(theme: ThemeProfile) {
        viewModelScope.launch {
            prefsRepo.updateState { s ->
                val newId = "custom_${UUID.randomUUID().toString().take(8)}"
                val copy = theme.copy(id = newId, name = "${theme.name} Copy", isBuiltIn = false)
                s.copy(activeThemeId = newId, appearance = copy.appearance, themes = s.themes + copy)
            }
            emitMessage("Duplicated ${theme.name}")
        }
    }

    fun renameTheme(themeId: String, newName: String) {
        val clean = newName.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            prefsRepo.updateState { s ->
                s.copy(themes = s.themes.map { if (it.id == themeId && !it.isBuiltIn) it.copy(name = clean) else it })
            }
        }
    }

    fun deleteTheme(themeId: String) {
        viewModelScope.launch {
            prefsRepo.updateState { s ->
                val remaining = s.themes.filterNot { it.id == themeId && !it.isBuiltIn }
                val nextActive = if (s.activeThemeId == themeId) remaining.first() else remaining.first { it.id == s.activeThemeId }
                s.copy(themes = remaining, activeThemeId = nextActive.id, appearance = nextActive.appearance)
            }
        }
    }

    fun resetActiveThemeToDefault() {
        viewModelScope.launch {
            prefsRepo.updateState { s ->
                val base = DefaultPresets.builtInThemes.firstOrNull { it.id == s.activeThemeId }
                    ?: DefaultPresets.builtInThemes.first()
                s.copy(appearance = base.appearance)
            }
            emitMessage("Reset appearance to preset defaults")
        }
    }

    // --- Home Screen & Widgets ---
    private fun currentOccupiedIconCells(): List<OccupiedCell> {
        val appCells = homeApps.value.map { OccupiedCell(it.pageIndex, it.gridCol, it.gridRow) }
        val folderCells = homeFolders.value.map { OccupiedCell(it.pageIndex, it.gridCol, it.gridRow) }
        return appCells + folderCells
    }

    fun updateHomeScreen(transform: (HomeScreenConfig) -> HomeScreenConfig) {
        viewModelScope.launch {
            val occupied = currentOccupiedIconCells()
            prefsRepo.updateState { s ->
                val nextHome = transform(s.homeScreen)
                val sanitizedWidgets = WidgetGridLayoutEngine.sanitizeWidgetLayout(
                    widgets = s.widgets,
                    cols = nextHome.gridColumns.coerceAtLeast(2),
                    rows = nextHome.gridRows.coerceAtLeast(3),
                    pageCount = nextHome.pageCount.coerceAtLeast(1),
                    occupiedCells = occupied
                )
                s.copy(homeScreen = nextHome, widgets = sanitizedWidgets)
            }
        }
    }

    fun addWidget(
        type: WidgetType,
        style: WidgetStyleConfig = WidgetStyleConfig(),
        pageIndex: Int = 0,
        colSpan: Int = type.defaultCols,
        rowSpan: Int = type.defaultRows,
        customTitle: String = "",
        template: PlacedWidget? = null,
        appWidgetId: Int = -1,
        preferredCol: Int? = null,
        preferredRow: Int? = null
    ) {
        viewModelScope.launch {
            val occupied = currentOccupiedIconCells()
            var placedWidget: PlacedWidget? = null
            var failureMessage: String? = null
            prefsRepo.updateState { s ->
                if (appWidgetId >= 0 && s.widgets.any { it.appWidgetId == appWidgetId }) {
                    failureMessage = "AppWidget is already placed on Home Screen"
                    return@updateState s
                }
                val cols = s.homeScreen.gridColumns.coerceAtLeast(2)
                val rows = s.homeScreen.gridRows.coerceAtLeast(3)
                val pages = s.homeScreen.pageCount.coerceAtLeast(1)
                val finalColSpan = colSpan.coerceIn(1, cols)
                val finalRowSpan = rowSpan.coerceIn(1, rows)
                val requestedPage = pageIndex.coerceIn(0, pages - 1)

                val targetSlot = if (preferredCol != null && preferredRow != null) {
                    if (WidgetGridLayoutEngine.canPlaceWidget(
                            s.widgets, requestedPage, preferredCol, preferredRow,
                            finalColSpan, finalRowSpan, cols, rows, occupiedCells = occupied
                        )
                    ) {
                        com.example.core.model.GridCellRect(
                            requestedPage, preferredCol, preferredRow, finalColSpan, finalRowSpan
                        )
                    } else {
                        WidgetGridLayoutEngine.findNearestFreeSlot(
                            s.widgets, requestedPage, preferredCol, preferredRow,
                            cols, rows, finalColSpan, finalRowSpan, pages, occupiedCells = occupied
                        )
                    }
                } else {
                    WidgetGridLayoutEngine.findFirstFreeSlot(
                        s.widgets, requestedPage, cols, rows, finalColSpan, finalRowSpan, pages,
                        occupiedCells = occupied
                    )
                }

                if (targetSlot == null) {
                    failureMessage = "No free ${finalColSpan}×${finalRowSpan} slot available. Remove a widget, add a page, or pick a smaller size."
                    return@updateState s
                }

                val base = template ?: PlacedWidget(id = "tmp", type = type)
                val widget = base.copy(
                    id = "w_${UUID.randomUUID().toString().take(8)}",
                    type = type,
                    pageIndex = targetSlot.pageIndex,
                    gridCol = targetSlot.col,
                    gridRow = targetSlot.row,
                    colSpan = finalColSpan,
                    rowSpan = finalRowSpan,
                    customTitle = customTitle.ifBlank { base.customTitle },
                    appWidgetId = appWidgetId,
                    style = style
                )
                placedWidget = widget
                val recents = if (type != WidgetType.ANDROID_APP_WIDGET) {
                    (listOf(type) + s.recentWidgetTypes.filter { it != type }).take(10)
                } else s.recentWidgetTypes
                s.copy(widgets = s.widgets + widget, recentWidgetTypes = recents)
            }

            val added = placedWidget
            if (added != null) {
                if (preferredCol != null && preferredRow != null &&
                    (added.pageIndex != pageIndex || added.gridCol != preferredCol || added.gridRow != preferredRow)
                ) {
                    emitMessage("Selected cell occupied — placed ${type.displayName} at Page ${added.pageIndex + 1} (${added.gridCol + 1},${added.gridRow + 1})")
                } else {
                    emitMessage("Added ${type.displayName} to Page ${added.pageIndex + 1}")
                }
            } else {
                if (appWidgetId >= 0) {
                    runCatching { appWidgetHost?.deleteAppWidgetId(appWidgetId) }
                }
                emitMessage(failureMessage ?: "Unable to place widget")
            }
        }
    }

    fun toggleFavoriteWidgetType(type: WidgetType) {
        viewModelScope.launch {
            prefsRepo.updateState { s ->
                val next = if (type in s.favoriteWidgetTypes) {
                    s.favoriteWidgetTypes - type
                } else {
                    (listOf(type) + s.favoriteWidgetTypes).distinct()
                }
                s.copy(favoriteWidgetTypes = next)
            }
        }
    }

    fun recordRecentWidgetType(type: WidgetType) {
        if (type == WidgetType.ANDROID_APP_WIDGET) return
        viewModelScope.launch {
            prefsRepo.updateState { s ->
                val next = (listOf(type) + s.recentWidgetTypes.filter { it != type }).take(10)
                s.copy(recentWidgetTypes = next)
            }
        }
    }

    fun applyWidgetPackToPage(pack: WidgetPackPreset, pageIndex: Int = 0) {
        viewModelScope.launch {
            val occupied = currentOccupiedIconCells()
            var addedCount = 0
            prefsRepo.updateState { s ->
                val cols = s.homeScreen.gridColumns.coerceAtLeast(2)
                val rows = s.homeScreen.gridRows.coerceAtLeast(3)
                val pages = s.homeScreen.pageCount.coerceAtLeast(1)
                val targetPage = pageIndex.coerceIn(0, pages - 1)
                val packStyle = pack.toWidgetStyle()
                var currentWidgets = s.widgets
                val addedTypes = mutableListOf<WidgetType>()
                pack.widgets.forEach { wType ->
                    val wCols = wType.defaultCols.coerceIn(1, cols)
                    val wRows = wType.defaultRows.coerceIn(1, rows)
                    val slot = WidgetGridLayoutEngine.findFirstFreeSlot(
                        currentWidgets, targetPage, cols, rows, wCols, wRows, pages,
                        occupiedCells = occupied
                    )
                    if (slot != null) {
                        val placed = PlacedWidget(
                            id = "w_${UUID.randomUUID().toString().take(8)}",
                            type = wType,
                            pageIndex = slot.pageIndex,
                            gridCol = slot.col,
                            gridRow = slot.row,
                            colSpan = wCols,
                            rowSpan = wRows,
                            style = packStyle
                        )
                        currentWidgets = currentWidgets + placed
                        addedTypes.add(wType)
                    }
                }
                addedCount = addedTypes.size
                val recents = (addedTypes + s.recentWidgetTypes).distinct().take(10)
                s.copy(widgets = currentWidgets, recentWidgetTypes = recents)
            }
            if (addedCount == pack.widgets.size) {
                emitMessage("Applied ${pack.displayName} pack ($addedCount widgets)")
            } else if (addedCount > 0) {
                emitMessage("Placed $addedCount/${pack.widgets.size} widgets from ${pack.displayName} (remaining slots full)")
            } else {
                emitMessage("No free slots left on Home Screen for ${pack.displayName}")
            }
        }
    }

    fun toggleWidgetTodoItem(widgetId: String, itemIndex: Int) {
        updateWidget(widgetId) { w ->
            val next = if (itemIndex in w.completedTodoIndices) {
                w.completedTodoIndices - itemIndex
            } else {
                w.completedTodoIndices + itemIndex
            }
            w.copy(completedTodoIndices = next)
        }
    }

    fun toggleWidgetGoalItem(widgetId: String, itemIndex: Int) {
        updateWidget(widgetId) { w ->
            val next = if (itemIndex in w.completedGoalIndices) {
                w.completedGoalIndices - itemIndex
            } else {
                w.completedGoalIndices + itemIndex
            }
            w.copy(completedGoalIndices = next)
        }
    }

    fun cycleWidgetQuote(widgetId: String) {
        updateWidget(widgetId) { w ->
            w.copy(quoteIndex = w.quoteIndex + 1)
        }
    }

    fun cycleWidgetPhoto(widgetId: String) {
        updateWidget(widgetId) { w ->
            val count = w.photoUris.size.coerceAtLeast(1)
            w.copy(activePhotoIndex = (w.activePhotoIndex + 1) % count)
        }
    }

    fun toggleWidgetHabitItem(widgetId: String, itemIndex: Int) {
        updateWidget(widgetId) { w ->
            val next = if (itemIndex in w.completedHabitIndices) {
                w.completedHabitIndices - itemIndex
            } else {
                w.completedHabitIndices + itemIndex
            }
            w.copy(completedHabitIndices = next)
        }
    }

    fun upsertHabitEntry(title: String) {
        val clean = title.trim()
        if (clean.isBlank()) return
        viewModelScope.launch {
            dao.upsertHabit(
                HabitEntryEntity(
                    id = "hab_${UUID.randomUUID().toString().take(8)}",
                    title = clean,
                    streakCount = 0,
                    lastCompletedDateIso = ""
                )
            )
        }
    }

    fun toggleHabitEntryToday(habit: HabitEntryEntity) {
        val todayIso = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        viewModelScope.launch {
            val alreadyDone = habit.lastCompletedDateIso == todayIso
            dao.upsertHabit(
                habit.copy(
                    streakCount = if (alreadyDone) (habit.streakCount - 1).coerceAtLeast(0) else habit.streakCount + 1,
                    lastCompletedDateIso = if (alreadyDone) "" else todayIso
                )
            )
        }
    }

    fun deleteHabitEntry(id: String) {
        viewModelScope.launch { dao.deleteHabit(id) }
    }

    fun saveCalendarNote(dateIso: String, noteText: String) {
        viewModelScope.launch {
            if (noteText.isBlank()) {
                dao.deleteCalendarNote(dateIso)
            } else {
                dao.upsertCalendarNote(
                    CalendarNoteEntity(
                        dateIso = dateIso,
                        noteText = noteText.trim(),
                        updatedAtMs = System.currentTimeMillis()
                    )
                )
            }
            emitMessage("Saved note for $dateIso")
        }
    }

    fun moveWidget(widgetId: String, newPage: Int, newCol: Int, newRow: Int) {
        viewModelScope.launch {
            val occupied = currentOccupiedIconCells()
            var errorMsg: String? = null
            prefsRepo.updateState { s ->
                val target = s.widgets.firstOrNull { it.id == widgetId } ?: return@updateState s
                val maxCols = s.homeScreen.gridColumns.coerceAtLeast(2)
                val maxRows = s.homeScreen.gridRows.coerceAtLeast(3)
                val pageCount = s.homeScreen.pageCount.coerceAtLeast(1)
                val clampedPage = newPage.coerceIn(0, pageCount - 1)
                val clampedCol = newCol.coerceIn(0, (maxCols - target.colSpan).coerceAtLeast(0))
                val clampedRow = newRow.coerceIn(0, (maxRows - target.rowSpan).coerceAtLeast(0))

                when (val validation = WidgetGridLayoutEngine.validateMove(
                    s.widgets, target, clampedPage, clampedCol, clampedRow,
                    maxCols, maxRows, pageCount, occupied
                )) {
                    PlacementValidation.Valid -> {
                        s.copy(
                            widgets = s.widgets.map { w ->
                                if (w.id == widgetId) w.copy(pageIndex = clampedPage, gridCol = clampedCol, gridRow = clampedRow) else w
                            }
                        )
                    }
                    is PlacementValidation.Invalid -> {
                        errorMsg = validation.reason
                        s
                    }
                }
            }
            errorMsg?.let { emitMessage(it) }
        }
    }

    fun resizeWidget(widgetId: String, newColSpan: Int, newRowSpan: Int) {
        viewModelScope.launch {
            val occupied = currentOccupiedIconCells()
            var errorMsg: String? = null
            prefsRepo.updateState { s ->
                val target = s.widgets.firstOrNull { it.id == widgetId } ?: return@updateState s
                val maxCols = s.homeScreen.gridColumns.coerceAtLeast(2)
                val maxRows = s.homeScreen.gridRows.coerceAtLeast(3)
                val pageCount = s.homeScreen.pageCount.coerceAtLeast(1)
                val requestedCols = newColSpan.coerceIn(1, maxCols)
                val requestedRows = newRowSpan.coerceIn(1, maxRows)

                val (validation, rect) = WidgetGridLayoutEngine.validateResize(
                    s.widgets, target, requestedCols, requestedRows, maxCols, maxRows, pageCount, occupied
                )
                if (validation is PlacementValidation.Valid && rect != null) {
                    s.copy(
                        widgets = s.widgets.map { w ->
                            if (w.id == widgetId) {
                                w.copy(
                                    pageIndex = rect.pageIndex,
                                    gridCol = rect.col,
                                    gridRow = rect.row,
                                    colSpan = rect.colSpan,
                                    rowSpan = rect.rowSpan
                                )
                            } else w
                        }
                    )
                } else {
                    errorMsg = (validation as? PlacementValidation.Invalid)?.reason
                    s
                }
            }
            errorMsg?.let { emitMessage(it) }
        }
    }

    fun updateWidget(widgetId: String, transform: (PlacedWidget) -> PlacedWidget) {
        viewModelScope.launch {
            val occupied = currentOccupiedIconCells()
            var feedback: String? = null
            prefsRepo.updateState { s ->
                val cols = s.homeScreen.gridColumns.coerceAtLeast(2)
                val rows = s.homeScreen.gridRows.coerceAtLeast(3)
                val pages = s.homeScreen.pageCount.coerceAtLeast(1)
                val current = s.widgets.firstOrNull { it.id == widgetId } ?: return@updateState s
                val updatedRaw = transform(current)
                val spanC = updatedRaw.colSpan.coerceIn(1, cols)
                val spanR = updatedRaw.rowSpan.coerceIn(1, rows)
                val targetPage = updatedRaw.pageIndex.coerceIn(0, pages - 1)
                val targetCol = updatedRaw.gridCol.coerceIn(0, (cols - spanC).coerceAtLeast(0))
                val targetRow = updatedRaw.gridRow.coerceIn(0, (rows - spanR).coerceAtLeast(0))

                val finalWidget = if (WidgetGridLayoutEngine.canPlaceWidget(
                        s.widgets, targetPage, targetCol, targetRow, spanC, spanR, cols, rows,
                        excludeWidgetId = widgetId, occupiedCells = occupied
                    )
                ) {
                    updatedRaw.copy(
                        pageIndex = targetPage,
                        gridCol = targetCol,
                        gridRow = targetRow,
                        colSpan = spanC,
                        rowSpan = spanR
                    )
                } else {
                    val slot = WidgetGridLayoutEngine.findNearestFreeSlot(
                        s.widgets, targetPage, targetCol, targetRow, cols, rows, spanC, spanR, pages,
                        excludeWidgetId = widgetId, occupiedCells = occupied
                    )
                    if (slot != null) {
                        feedback = "Adjusted position to Page ${slot.pageIndex + 1} (${slot.col + 1},${slot.row + 1}) to avoid overlap"
                        updatedRaw.copy(
                            pageIndex = slot.pageIndex,
                            gridCol = slot.col,
                            gridRow = slot.row,
                            colSpan = spanC,
                            rowSpan = spanR
                        )
                    } else {
                        feedback = "Could not resize to ${spanC}×${spanR} — kept current size"
                        updatedRaw.copy(
                            pageIndex = current.pageIndex,
                            gridCol = current.gridCol,
                            gridRow = current.gridRow,
                            colSpan = current.colSpan,
                            rowSpan = current.rowSpan
                        )
                    }
                }
                s.copy(widgets = s.widgets.map { if (it.id == widgetId) finalWidget else it })
            }
            feedback?.let { emitMessage(it) }
        }
    }

    fun commitWidgetStudioSession(updatedWidgets: List<PlacedWidget>) {
        viewModelScope.launch {
            val occupied = currentOccupiedIconCells()
            prefsRepo.updateState { s ->
                val cols = s.homeScreen.gridColumns.coerceAtLeast(2)
                val rows = s.homeScreen.gridRows.coerceAtLeast(3)
                val pages = s.homeScreen.pageCount.coerceAtLeast(1)
                val sanitized = WidgetGridLayoutEngine.sanitizeWidgetLayout(
                    widgets = updatedWidgets,
                    cols = cols,
                    rows = rows,
                    pageCount = pages,
                    occupiedCells = occupied
                )
                val keptAppIds = sanitized.mapNotNull { it.appWidgetId.takeIf { id -> id >= 0 } }.toSet()
                s.widgets.forEach { old ->
                    if (old.appWidgetId >= 0 && old.appWidgetId !in keptAppIds) {
                        appWidgetHost?.unregisterLongPressHandler(old.appWidgetId)
                        runCatching { appWidgetHost?.deleteAppWidgetId(old.appWidgetId) }
                    }
                }
                s.copy(widgets = sanitized)
            }
            emitMessage("Applied widget layout changes")
        }
    }

    fun duplicateWidget(widgetId: String) {
        viewModelScope.launch {
            val occupied = currentOccupiedIconCells()
            var duplicated = false
            var failReason: String? = null
            prefsRepo.updateState { s ->
                val original = s.widgets.firstOrNull { it.id == widgetId } ?: return@updateState s
                if (original.type == WidgetType.ANDROID_APP_WIDGET || original.appWidgetId >= 0) {
                    failReason = "Add another Android AppWidget from the Widget Gallery"
                    return@updateState s
                }
                val cols = s.homeScreen.gridColumns.coerceAtLeast(2)
                val rows = s.homeScreen.gridRows.coerceAtLeast(3)
                val pages = s.homeScreen.pageCount.coerceAtLeast(1)
                val slot = WidgetGridLayoutEngine.findFirstFreeSlot(
                    s.widgets, original.pageIndex, cols, rows,
                    original.colSpan, original.rowSpan, pages, occupiedCells = occupied
                )
                if (slot == null) {
                    failReason = "No free ${original.colSpan}×${original.rowSpan} space to duplicate ${original.type.displayName}"
                    return@updateState s
                }
                val copy = original.copy(
                    id = "w_${UUID.randomUUID().toString().take(8)}",
                    pageIndex = slot.pageIndex,
                    gridCol = slot.col,
                    gridRow = slot.row,
                    appWidgetId = -1
                )
                duplicated = true
                s.copy(widgets = s.widgets + copy)
            }
            if (duplicated) {
                emitMessage("Widget duplicated")
            } else {
                emitMessage(failReason ?: "Unable to duplicate widget")
            }
        }
    }

    fun deleteWidget(widgetId: String) {
        viewModelScope.launch {
            val target = state.value.widgets.firstOrNull { it.id == widgetId }
            if (target != null && target.appWidgetId >= 0) {
                appWidgetHost?.unregisterLongPressHandler(target.appWidgetId)
                runCatching { appWidgetHost?.deleteAppWidgetId(target.appWidgetId) }
            }
            prefsRepo.updateState { s -> s.copy(widgets = s.widgets.filterNot { it.id == widgetId }) }
            emitMessage("Widget removed")
        }
    }

    fun moveWidgetOrder(widgetId: String, forward: Boolean) {
        viewModelScope.launch {
            prefsRepo.updateState { s ->
                val list = s.widgets.toMutableList()
                val idx = list.indexOfFirst { it.id == widgetId }
                if (idx == -1) return@updateState s
                val targetIdx = if (forward) (idx + 1).coerceAtMost(list.lastIndex) else (idx - 1).coerceAtLeast(0)
                if (idx != targetIdx) {
                    val item = list.removeAt(idx)
                    list.add(targetIdx, item)
                }
                s.copy(widgets = list)
            }
        }
    }

    // --- Other Studio Config Mutators ---
    fun updateWallpaper(savePreviousSnapshot: Boolean = false, transform: (WallpaperConfig) -> WallpaperConfig) {
        viewModelScope.launch {
            prefsRepo.updateState { s ->
                val cur = s.wallpaper
                val updated = transform(cur)
                val finalWall = if (savePreviousSnapshot && (cur.selectedId != updated.selectedId || cur.galleryUri != updated.galleryUri || cur.sourceType != updated.sourceType)) {
                    updated.copy(
                        previous = PreviousWallpaperSnapshot(
                            selectedId = cur.selectedId,
                            sourceType = cur.sourceType,
                            galleryUri = cur.galleryUri,
                            scale = cur.scale,
                            offsetX = cur.offsetX,
                            offsetY = cur.offsetY,
                            blurAmount = cur.blurAmount,
                            darkening = cur.darkening,
                            contrast = cur.contrast,
                            brightness = cur.brightness
                        )
                    )
                } else updated
                s.copy(wallpaper = finalWall)
            }
        }
    }

    fun restorePreviousWallpaper() {
        viewModelScope.launch {
            val prev = state.value.wallpaper.previous
            if (prev == null) {
                emitMessage("No previous wallpaper saved yet")
                return@launch
            }
            prefsRepo.updateState { s ->
                s.copy(
                    wallpaper = s.wallpaper.copy(
                        selectedId = prev.selectedId,
                        sourceType = prev.sourceType,
                        galleryUri = prev.galleryUri,
                        scale = prev.scale,
                        offsetX = prev.offsetX,
                        offsetY = prev.offsetY,
                        blurAmount = prev.blurAmount,
                        darkening = prev.darkening,
                        contrast = prev.contrast,
                        brightness = prev.brightness
                    )
                )
            }
            emitMessage("Restored previous wallpaper configuration")
        }
    }

    fun applySystemWallpaper(target: WallpaperTarget) {
        viewModelScope.launch {
            val result = wallpaperApplier.applyWallpaper(state.value.wallpaper, target)
            result.onSuccess { msg -> emitMessage(msg) }
                .onFailure { err -> emitMessage("Wallpaper apply failed: ${err.localizedMessage ?: "Permission/system error"}") }
        }
    }

    fun updateAppDrawer(transform: (AppDrawerConfig) -> AppDrawerConfig) {
        viewModelScope.launch {
            prefsRepo.updateState { s -> s.copy(appDrawer = transform(s.appDrawer)) }
        }
    }

    fun updateGestures(transform: (GestureConfig) -> GestureConfig) {
        viewModelScope.launch {
            prefsRepo.updateState { s -> s.copy(gestures = transform(s.gestures)) }
        }
    }

    fun updateNotificationPanel(transform: (NotificationPanelConfig) -> NotificationPanelConfig) {
        viewModelScope.launch {
            prefsRepo.updateState { s -> s.copy(notificationPanel = transform(s.notificationPanel)) }
        }
    }

    fun updateQuickSettings(transform: (QuickSettingsConfig) -> QuickSettingsConfig) {
        viewModelScope.launch {
            prefsRepo.updateState { s -> s.copy(quickSettings = transform(s.quickSettings)) }
        }
    }

    fun updateLockScreen(transform: (LockScreenConfig) -> LockScreenConfig) {
        viewModelScope.launch {
            prefsRepo.updateState { s -> s.copy(lockScreen = transform(s.lockScreen)) }
        }
    }

    fun updateSmartFloatingToolbar(transform: (SmartFloatingToolbarConfig) -> SmartFloatingToolbarConfig) {
        viewModelScope.launch {
            prefsRepo.updateState { s -> s.copy(smartFloatingToolbar = transform(s.smartFloatingToolbar)) }
        }
    }

    fun updateMusicPlayer(transform: (MusicPlayerConfig) -> MusicPlayerConfig) {
        viewModelScope.launch {
            prefsRepo.updateState { s -> s.copy(musicPlayer = transform(s.musicPlayer)) }
        }
    }

    fun updateAnimationStudio(transform: (AnimationStudioConfig) -> AnimationStudioConfig) {
        viewModelScope.launch {
            prefsRepo.updateState { s -> s.copy(animationStudio = transform(s.animationStudio)) }
        }
    }

    // --- Ecosystem Theme Mode, Glass Studio, Fonts, Control Center & Display Hz ---
    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            prefsRepo.updateState { s -> s.copy(themeMode = mode) }
            emitMessage("Switched theme mode to ${mode.displayName}")
        }
    }

    fun setIosToneDark(isDark: Boolean) {
        viewModelScope.launch {
            prefsRepo.updateState { it.copy(iosToneDark = isDark) }
        }
    }

    fun setDynamicIslandEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.updateState { it.copy(dynamicIslandEnabled = enabled) }
        }
    }

    fun updateCustomMix(transform: (CustomMixConfig) -> CustomMixConfig) {
        viewModelScope.launch {
            prefsRepo.updateState { s -> s.copy(customMix = transform(s.customMix)) }
        }
    }

    fun updateGlassTarget(target: GlassTargetSurface, transform: (GlassSurfaceStyle) -> GlassSurfaceStyle) {
        viewModelScope.launch {
            prefsRepo.updateState { s ->
                val cur = s.glassMaterials.styleFor(target)
                val updated = s.glassMaterials.updateFor(target, transform(cur))
                s.copy(glassMaterials = updated)
            }
        }
    }

    fun resetGlassMaterials() {
        viewModelScope.launch {
            prefsRepo.updateState { it.copy(glassMaterials = GlassMaterialStudioConfig()) }
            emitMessage("Reset Glass Material Studio overrides")
        }
    }

    fun updateTypographyRoles(transform: (TypographyRoleConfig) -> TypographyRoleConfig) {
        viewModelScope.launch {
            prefsRepo.updateState { s -> s.copy(typographyRoles = transform(s.typographyRoles)) }
        }
    }

    fun updateControlCenter(transform: (ControlCenterConfig) -> ControlCenterConfig) {
        viewModelScope.launch {
            prefsRepo.updateState { s -> s.copy(controlCenter = transform(s.controlCenter)) }
        }
    }

    fun toggleControlCenterTile(type: ControlCenterTileType) {
        updateControlCenter { cfg ->
            val exists = cfg.tiles.any { it.type == type }
            val next = if (exists) {
                cfg.tiles.map { if (it.type == type) it.copy(enabled = !it.enabled) else it }
            } else {
                cfg.tiles + com.example.core.model.ControlCenterTileSpec(type, enabled = true, wideSpan = false)
            }
            cfg.copy(tiles = next)
        }
    }

    fun toggleControlCenterTileWide(type: ControlCenterTileType) {
        updateControlCenter { cfg ->
            cfg.copy(tiles = cfg.tiles.map { if (it.type == type) it.copy(wideSpan = !it.wideSpan) else it })
        }
    }

    fun moveControlCenterTile(type: ControlCenterTileType, moveUp: Boolean) {
        updateControlCenter { cfg ->
            val list = cfg.tiles.toMutableList()
            val idx = list.indexOfFirst { it.type == type }
            if (idx == -1) return@updateControlCenter cfg
            val nextIdx = if (moveUp) (idx - 1).coerceAtLeast(0) else (idx + 1).coerceAtMost(list.lastIndex)
            if (idx != nextIdx) {
                val item = list.removeAt(idx)
                list.add(nextIdx, item)
            }
            cfg.copy(tiles = list)
        }
    }

    fun setAppDrawerLayoutMode(mode: DrawerLayoutMode) {
        viewModelScope.launch {
            prefsRepo.updateState { it.copy(appDrawerLayoutMode = mode) }
        }
    }

    fun updateRefreshRate(transform: (RefreshRateConfig) -> RefreshRateConfig) {
        viewModelScope.launch {
            prefsRepo.updateState { s -> s.copy(refreshRate = transform(s.refreshRate)) }
        }
    }

    fun applyRefreshRate(activity: Activity?, requestedHz: Int, modeId: Int? = null) {
        updateRefreshRate { it.copy(requestedHz = requestedHz, selectedDisplayModeId = modeId) }
        if (activity != null) {
            val applied = displayRefreshController.applyPreferredRefreshRate(activity, requestedHz, modeId)
            if (!applied) {
                emitMessage("${requestedHz}Hz mode is not supported on this display panel")
            } else {
                emitMessage("Requested ${requestedHz}Hz display mode")
            }
        }
    }

    // --- Backup & Restore (Full + Selective) ---
    fun exportStateJson(): String = prefsRepo.exportToJson(state.value)

    fun exportFullBackupJson(): String = prefsRepo.exportFullBackup(
        ObsidianFullBackup(
            state = state.value,
            homeApps = homeApps.value,
            homeFolders = homeFolders.value,
            iconOverrides = iconOverrides.value.values.toList(),
            searchHistory = recentSearches.value,
            notificationHistory = notificationHistory.value,
            habitEntries = habitEntries.value,
            calendarNotes = calendarNotes.value
        )
    )

    fun importStateJson(json: String) {
        val fullParsed = runCatching { prefsRepo.importFullBackup(json) }.getOrNull()
            ?.takeIf { it.isSuccess }
            ?.getOrNull()

        if (fullParsed != null) {
            viewModelScope.launch {
                restoreFullBackup(fullParsed)
                emitMessage("Imported Obsidian Liquid full backup")
            }
            return
        }

        prefsRepo.importFromJson(json).onSuccess { imported ->
            viewModelScope.launch {
                prefsRepo.replaceState(imported)
                emitMessage("Imported Obsidian Liquid configuration")
            }
        }.onFailure { err ->
            emitMessage("Import failed: ${err.localizedMessage ?: "Invalid JSON"}")
        }
    }

    private suspend fun restoreFullBackup(backup: ObsidianFullBackup) {
        prefsRepo.replaceState(backup.state)
        dao.clearHomeApps()
        backup.homeApps.forEach { dao.upsertHomeApp(it) }
        dao.clearFolders()
        backup.homeFolders.forEach { dao.upsertFolder(it) }
        dao.clearIconOverrides()
        backup.iconOverrides.forEach { dao.upsertIconOverride(it) }
        dao.clearSearchHistory()
        backup.searchHistory.forEach { dao.upsertSearch(it) }
        dao.clearNotificationHistory()
        backup.notificationHistory.forEach { dao.upsertNotificationHistory(it) }
        dao.clearHabits()
        backup.habitEntries.forEach { dao.upsertHabit(it) }
        dao.clearCalendarNotes()
        backup.calendarNotes.forEach { dao.upsertCalendarNote(it) }
    }

    fun importSelectiveJson(json: String, sections: Set<BackupSection>) {
        if (sections.isEmpty()) {
            emitMessage("Select at least one section to restore")
            return
        }
        val fullBackup = prefsRepo.importFullBackup(json).getOrNull()
        val imported = fullBackup?.state ?: prefsRepo.importFromJson(json).getOrNull()
        if (imported != null) {
            viewModelScope.launch {
                prefsRepo.updateState { cur ->
                    var next = cur
                    if (BackupSection.THEMES_AND_GLASS in sections) {
                        next = next.copy(
                            activeThemeId = imported.activeThemeId,
                            themes = imported.themes,
                            appearance = imported.appearance,
                            themeMode = imported.themeMode,
                            iosToneDark = imported.iosToneDark,
                            dynamicIslandEnabled = imported.dynamicIslandEnabled,
                            customMix = imported.customMix,
                            glassMaterials = imported.glassMaterials,
                            typographyRoles = imported.typographyRoles
                        )
                    }
                    if (BackupSection.HOME_AND_WIDGETS in sections) {
                        next = next.copy(
                            homeScreen = imported.homeScreen,
                            widgets = imported.widgets,
                            appDrawer = imported.appDrawer,
                            appDrawerLayoutMode = imported.appDrawerLayoutMode
                        )
                    }
                    if (BackupSection.CONTROL_CENTER_AND_NOTIFS in sections) {
                        next = next.copy(
                            notificationPanel = imported.notificationPanel,
                            quickSettings = imported.quickSettings,
                            lockScreen = imported.lockScreen,
                            controlCenter = imported.controlCenter,
                            notificationHistoryEnabled = imported.notificationHistoryEnabled
                        )
                    }
                    if (BackupSection.WALLPAPER in sections) {
                        next = next.copy(wallpaper = imported.wallpaper)
                    }
                    if (BackupSection.ANIMATIONS_AND_GESTURES in sections) {
                        next = next.copy(
                            animationStudio = imported.animationStudio,
                            gestures = imported.gestures,
                            refreshRate = imported.refreshRate
                        )
                    }
                    next
                }
                if (fullBackup != null && BackupSection.HOME_AND_WIDGETS in sections) {
                    dao.clearHomeApps()
                    fullBackup.homeApps.forEach { dao.upsertHomeApp(it) }
                    dao.clearFolders()
                    fullBackup.homeFolders.forEach { dao.upsertFolder(it) }
                    dao.clearIconOverrides()
                    fullBackup.iconOverrides.forEach { dao.upsertIconOverride(it) }
                }
                emitMessage("Restored ${sections.size} selected section(s)")
            }
        } else {
            emitMessage("Selective import failed: Invalid JSON")
        }
    }

    fun resetSection(section: BackupSection) {
        val defaults = ObsidianLauncherState()
        viewModelScope.launch {
            prefsRepo.updateState { cur ->
                when (section) {
                    BackupSection.THEMES_AND_GLASS -> cur.copy(
                        activeThemeId = defaults.activeThemeId,
                        appearance = defaults.appearance,
                        themeMode = defaults.themeMode,
                        iosToneDark = defaults.iosToneDark,
                        customMix = defaults.customMix,
                        glassMaterials = defaults.glassMaterials,
                        typographyRoles = defaults.typographyRoles
                    )
                    BackupSection.HOME_AND_WIDGETS -> {
                        cur.widgets.forEach { old ->
                            if (old.appWidgetId >= 0) {
                                appWidgetHost?.unregisterLongPressHandler(old.appWidgetId)
                                runCatching { appWidgetHost?.deleteAppWidgetId(old.appWidgetId) }
                            }
                        }
                        cur.copy(
                            homeScreen = defaults.homeScreen,
                            widgets = defaults.widgets,
                            appDrawer = defaults.appDrawer,
                            appDrawerLayoutMode = defaults.appDrawerLayoutMode
                        )
                    }
                    BackupSection.CONTROL_CENTER_AND_NOTIFS -> cur.copy(
                        notificationPanel = defaults.notificationPanel,
                        quickSettings = defaults.quickSettings,
                        lockScreen = defaults.lockScreen,
                        controlCenter = defaults.controlCenter
                    )
                    BackupSection.WALLPAPER -> cur.copy(wallpaper = defaults.wallpaper)
                    BackupSection.ANIMATIONS_AND_GESTURES -> cur.copy(
                        animationStudio = defaults.animationStudio,
                        gestures = defaults.gestures,
                        refreshRate = defaults.refreshRate
                    )
                }
            }
            emitMessage("Reset ${section.displayName}")
        }
    }

    fun resetAllDefaults() {
        viewModelScope.launch {
            state.value.widgets.forEach { old ->
                if (old.appWidgetId >= 0) {
                    appWidgetHost?.unregisterLongPressHandler(old.appWidgetId)
                    runCatching { appWidgetHost?.deleteAppWidgetId(old.appWidgetId) }
                }
            }
            prefsRepo.resetAllDefaults()
            dao.clearHomeApps()
            dao.clearFolders()
            emitMessage("Restored default Obsidian Original configuration")
        }
    }

    fun loadLocalAudio(uri: Uri) {
        mediaController.loadLocalAudioUri(uri)
    }

    override fun onCleared() {
        super.onCleared()
        telemetryRepo.unregisterCallbacks()
        displayRefreshController.stopSampling()
        mediaController.releasePlayer()
        runCatching { appWidgetHost?.stopListening() }
    }
}
