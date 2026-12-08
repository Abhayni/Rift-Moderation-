package com.example

import com.example.core.model.DefaultPresets
import com.example.core.model.GestureAction
import com.example.core.model.GestureConfig
import com.example.core.model.MaterialPreset
import com.example.core.model.ObsidianLauncherState
import com.example.core.model.PlacedWidget
import com.example.core.model.PreviousWallpaperSnapshot
import com.example.core.model.SmartFloatingToolbarConfig
import com.example.core.model.SmartToolbarEdgePosition
import com.example.core.model.SmartToolbarShortcut
import com.example.core.model.WallpaperConfig
import com.example.core.model.WallpaperSourceType
import com.example.core.model.WidgetType
import com.example.ui.theme.ObsidianGlassMaterial
import com.example.ui.theme.toObsidianMaterial
import com.example.ui.toolbar.SmartToolbarOverlayPolicy
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ObsidianUnitTests {

    private val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
    private val adapter = moshi.adapter(ObsidianLauncherState::class.java)

    @Test
    fun `all 10 material presets have valid transparency blur and border defaults`() {
        MaterialPreset.entries.forEach { preset ->
            val (transparency, blur, borderAlpha) = DefaultPresets.presetDefaults(preset)
            assertTrue(transparency in 0.05f..0.98f)
            assertTrue(blur in 0f..1f)
            assertTrue(borderAlpha in 0f..0.6f)
        }
        assertEquals(10, MaterialPreset.entries.size)
        assertEquals(5, ObsidianGlassMaterial.entries.size)
        MaterialPreset.entries.forEach { preset ->
            assertNotNull(preset.toObsidianMaterial())
        }
    }

    @Test
    fun `all 5 built-in themes exist with distinct ids`() {
        val ids = DefaultPresets.builtInThemes.map { it.id }.toSet()
        assertEquals(5, ids.size)
        assertTrue("obsidian_original" in ids)
        assertTrue("pure_amoled" in ids)
        assertTrue("charcoal_glass" in ids)
        assertTrue("titanium_silver" in ids)
        assertTrue("monochrome" in ids)
    }

    @Test
    fun `moshi round trip preserves state widgets gestures wallpaper snapshot and agsl flag`() {
        val customWidget = PlacedWidget(
            id = "test_w1",
            type = WidgetType.PROD_FOCUS_TIMER,
            pageIndex = 2,
            gridCol = 1,
            gridRow = 3,
            colSpan = 3,
            rowSpan = 2,
            customNote = "Focus mode"
        )
        val state = ObsidianLauncherState(
            activeThemeId = "charcoal_glass",
            appearance = DefaultPresets.charcoalGlassAppearance.copy(agslRefractionEnabled = false),
            widgets = DefaultPresets.defaultHomeWidgets + customWidget,
            wallpaper = WallpaperConfig(
                selectedId = "moon_peaks",
                previous = PreviousWallpaperSnapshot(
                    selectedId = "foggy_forest",
                    sourceType = WallpaperSourceType.BUNDLED
                )
            ),
            gestures = GestureConfig(
                swipeUp = GestureAction.OPEN_SEARCH,
                doubleTap = GestureAction.TOGGLE_FLASHLIGHT
            )
        )
        val json = adapter.toJson(state)
        val decoded = adapter.fromJson(json)
        assertNotNull(decoded)
        assertEquals("charcoal_glass", decoded?.activeThemeId)
        assertFalse(decoded?.appearance?.agslRefractionEnabled ?: true)
        assertEquals(state.widgets.size, decoded?.widgets?.size)
        val decodedCustom = decoded?.widgets?.firstOrNull { it.id == "test_w1" }
        assertEquals(2, decodedCustom?.pageIndex)
        assertEquals(1, decodedCustom?.gridCol)
        assertEquals(3, decodedCustom?.gridRow)
        assertEquals("foggy_forest", decoded?.wallpaper?.previous?.selectedId)
        assertEquals(GestureAction.OPEN_SEARCH, decoded?.gestures?.swipeUp)
        assertEquals(GestureAction.TOGGLE_FLASHLIGHT, decoded?.gestures?.doubleTap)
    }

    @Test
    fun `widget ecosystem includes 67 custom widgets across all 7 categories and 12 distinct widget packs`() {
        val customWidgets = WidgetType.entries.filter { it != WidgetType.ANDROID_APP_WIDGET }
        assertTrue("Expected at least 65 custom widgets, found ${customWidgets.size}", customWidgets.size >= 65)

        val countsByCat = customWidgets.groupingBy { it.category }.eachCount()
        assertEquals(16, countsByCat[com.example.core.model.WidgetCategory.CLOCK])
        assertEquals(11, countsByCat[com.example.core.model.WidgetCategory.WEATHER])
        assertEquals(7, countsByCat[com.example.core.model.WidgetCategory.BATTERY])
        assertEquals(9, countsByCat[com.example.core.model.WidgetCategory.MUSIC])
        assertEquals(11, countsByCat[com.example.core.model.WidgetCategory.PRODUCTIVITY])
        assertEquals(6, countsByCat[com.example.core.model.WidgetCategory.SYSTEM])
        assertEquals(8, countsByCat[com.example.core.model.WidgetCategory.PERSONAL])

        assertEquals(12, com.example.core.model.WidgetPackPreset.entries.size)
        com.example.core.model.WidgetPackPreset.entries.forEach { pack ->
            assertTrue("Pack ${pack.name} must contain >= 4 widgets", pack.widgets.size >= 4)
            assertEquals("Pack ${pack.name} should have distinct widgets", pack.widgets.size, pack.widgets.distinct().size)
        }
    }

    @Test
    fun `widget style config and interactive widget fields round trip through moshi`() {
        val styledWidget = PlacedWidget(
            id = "styled_clock",
            type = WidgetType.CLOCK_EDITORIAL,
            customTitle = "Studio Dial",
            completedTodoIndices = listOf(0, 2),
            completedGoalIndices = listOf(1),
            quoteIndex = 3,
            style = com.example.core.model.WidgetStyleConfig(
                useGlobalAppearance = false,
                designStyle = com.example.core.model.WidgetDesignStyle.EDITORIAL,
                layoutVariant = 2,
                fontWeightLevel = 600,
                letterSpacingSp = 1.2f,
                iconChoice = com.example.core.model.WidgetIconChoice.MOON,
                showSeconds = true
            )
        )
        val state = ObsidianLauncherState(widgets = listOf(styledWidget))
        val decoded = adapter.fromJson(adapter.toJson(state))
        val w = decoded?.widgets?.firstOrNull()
        assertNotNull(w)
        assertEquals("Studio Dial", w?.customTitle)
        assertEquals(listOf(0, 2), w?.completedTodoIndices)
        assertEquals(3, w?.quoteIndex)
        assertEquals(com.example.core.model.WidgetDesignStyle.EDITORIAL, w?.style?.designStyle)
        assertEquals(com.example.core.model.WidgetIconChoice.MOON, w?.style?.iconChoice)
        assertEquals(600, w?.style?.fontWeightLevel)
        assertTrue(w?.style?.showSeconds == true)
    }

    @Test
    fun `smart floating toolbar defaults disabled and persists its customized configuration`() {
        val config = SmartFloatingToolbarConfig(
            enabled = true,
            edgePosition = SmartToolbarEdgePosition.LEFT,
            handleSizeDp = 48f,
            handleTransparency = 0.62f,
            autoHide = false,
            swipeToReveal = false,
            shortcutOrder = listOf(SmartToolbarShortcut.QUICK_SETTINGS, SmartToolbarShortcut.ADD_WIDGETS),
            animationIntensity = 0.35f,
            verticalPositionFraction = 0.8f
        )
        val restored = adapter.fromJson(
            adapter.toJson(ObsidianLauncherState(smartFloatingToolbar = config))
        )?.smartFloatingToolbar

        assertFalse(ObsidianLauncherState().smartFloatingToolbar.enabled)
        assertEquals(config, restored)
        assertFalse(SmartToolbarOverlayPolicy.shouldShow(config, overlayPermissionGranted = false, launcherVisible = false))
        assertFalse(SmartToolbarOverlayPolicy.shouldShow(config, overlayPermissionGranted = true, launcherVisible = true))
        assertTrue(SmartToolbarOverlayPolicy.shouldShow(config, overlayPermissionGranted = true, launcherVisible = false))
    }

    @Test
    fun `astronomical moon phase calculation produces bounded valid phase and illumination`() {
        val moon = com.example.data.WeatherRepository.computeMoonPhase(1745800000000L)
        assertTrue(moon.illuminationPercent in 0..100)
        assertTrue(moon.cycleFraction in 0f..1f)
        assertTrue(moon.phaseName.isNotBlank())
    }

    @Test
    fun `ecosystem theme tokens resolve obsidian default, ios dark or light, and per-domain custom mix`() {
        val defaultState = ObsidianLauncherState()
        assertEquals(com.example.core.model.ThemeMode.OBSIDIAN_LIQUID, defaultState.themeMode)
        assertEquals(
            defaultState.appearance.accentColorHex,
            com.example.core.model.EcosystemThemeTokens.resolveAppearanceForDomain(
                defaultState,
                com.example.core.model.ThemeDomain.HOME
            ).accentColorHex
        )

        val iosLight = defaultState.copy(themeMode = com.example.core.model.ThemeMode.IOS_INSPIRED, iosToneDark = false)
        assertEquals(
            com.example.core.model.EcosystemThemeTokens.iosLightAppearance.accentColorHex,
            com.example.core.model.EcosystemThemeTokens.resolveAppearanceForDomain(
                iosLight,
                com.example.core.model.ThemeDomain.CONTROL_CENTER
            ).accentColorHex
        )

        val customMix = defaultState.copy(
            themeMode = com.example.core.model.ThemeMode.CUSTOM_MIX,
            customMix = com.example.core.model.CustomMixConfig(
                home = com.example.core.model.DomainThemeChoice.OBSIDIAN_LIQUID,
                controlCenter = com.example.core.model.DomainThemeChoice.IOS_LIGHT
            )
        )
        assertFalse(
            com.example.core.model.EcosystemThemeTokens.isIosStyledDomain(
                customMix,
                com.example.core.model.ThemeDomain.HOME
            )
        )
        assertTrue(
            com.example.core.model.EcosystemThemeTokens.isIosStyledDomain(
                customMix,
                com.example.core.model.ThemeDomain.CONTROL_CENTER
            )
        )
    }

    @Test
    fun `ecosystem state fields round trip cleanly through moshi`() {
        val state = ObsidianLauncherState(
            themeMode = com.example.core.model.ThemeMode.CUSTOM_MIX,
            iosToneDark = false,
            dynamicIslandEnabled = true,
            appDrawerLayoutMode = com.example.core.model.DrawerLayoutMode.APP_LIBRARY,
            refreshRate = com.example.core.model.RefreshRateConfig(
                requestedHz = 90,
                performanceProfile = com.example.core.model.PerformanceProfile.BATTERY_FRIENDLY,
                showFpsDiagnosticsBar = true
            ),
            typographyRoles = com.example.core.model.TypographyRoleConfig(
                clockFont = com.example.core.model.FontFamilyOption.ROUNDED_SANS,
                iconAppearance = com.example.core.model.IconAppearanceMode.TINTED,
                iconTintHex = 0xFFE8E8E8L
            )
        )
        val decoded = adapter.fromJson(adapter.toJson(state))
        assertNotNull(decoded)
        assertEquals(com.example.core.model.ThemeMode.CUSTOM_MIX, decoded?.themeMode)
        assertFalse(decoded?.iosToneDark ?: true)
        assertEquals(com.example.core.model.DrawerLayoutMode.APP_LIBRARY, decoded?.appDrawerLayoutMode)
        assertEquals(90, decoded?.refreshRate?.requestedHz)
        assertTrue(decoded?.refreshRate?.showFpsDiagnosticsBar == true)
        assertEquals(com.example.core.model.IconAppearanceMode.TINTED, decoded?.typographyRoles?.iconAppearance)
        assertEquals(0xFFE8E8E8L, decoded?.typographyRoles?.iconTintHex)
    }

    @Test
    fun `calculator evaluator handles operator precedence parentheses and zero division`() {
        assertEquals("14", com.example.ui.screens.evaluateMathExpression("2 + 3 × 4"))
        assertEquals("20", com.example.ui.screens.evaluateMathExpression("(2 + 3) × 4"))
        assertEquals("2.5", com.example.ui.screens.evaluateMathExpression("5 ÷ 2"))
        assertEquals("-7", com.example.ui.screens.evaluateMathExpression("-10 + 3"))
        assertEquals("Error", com.example.ui.screens.evaluateMathExpression("8 ÷ 0"))
    }

    @Test
    fun `phone repository formats call durations across seconds minutes and hours`() {
        assertEquals("0s", com.example.telecom.PhoneContactsRepository.formatDuration(0L))
        assertEquals("45s", com.example.telecom.PhoneContactsRepository.formatDuration(45L))
        assertEquals("4m 05s", com.example.telecom.PhoneContactsRepository.formatDuration(245L))
        assertEquals("1h 2m", com.example.telecom.PhoneContactsRepository.formatDuration(3725L))
    }

    @Test
    fun `phone repository groups contacts alphabetically with hash section last`() {
        val sample = listOf(
            com.example.telecom.DeviceContactItem(1L, "Zara", "5551001", listOf("5551001"), false, null),
            com.example.telecom.DeviceContactItem(2L, "911 Dispatch", "911", listOf("911"), true, null),
            com.example.telecom.DeviceContactItem(3L, "Aaron", "5551002", listOf("5551002"), false, null)
        )
        val grouped = com.example.telecom.PhoneContactsRepository.groupContactsAlphabetically(sample)
        assertEquals(listOf("A", "Z", "#"), grouped.keys.toList())
        assertEquals("Aaron", grouped["A"]?.first()?.name)
        assertEquals("911 Dispatch", grouped["#"]?.first()?.name)
    }

    @Test
    fun `phone T9 matcher matches contact names and phone digits accurately`() {
        val amy = com.example.telecom.DeviceContactItem(10L, "Amy Carter", "+15550192834", listOf("+15550192834"), false, null)
        assertTrue(com.example.telecom.PhoneContactsRepository.matchesT9(amy, "269"))
        assertTrue(com.example.telecom.PhoneContactsRepository.matchesT9(amy, "555019"))
        assertFalse(com.example.telecom.PhoneContactsRepository.matchesT9(amy, "999"))
        assertFalse(com.example.telecom.PhoneContactsRepository.matchesT9(amy, ""))
        assertEquals(4, com.example.ui.screens.RecentsFilter.entries.size)
    }

    @Test
    fun `oneUiShadeTokens and controlCenter include dark mode and all 12 core quick settings controls`() {
        assertEquals(0xFF000000L, com.example.ui.shade.OneUiShadeTokens.Background.value.toLong() ushr 32)
        assertEquals(0xFFFFFFFFL, com.example.ui.shade.OneUiShadeTokens.AccentBlue.value.toLong() ushr 32)

        val defaultTypes = com.example.core.model.ControlCenterConfig.defaultTiles().map { it.type }.toSet()
        val expectedCore = setOf(
            com.example.core.model.ControlCenterTileType.WIFI,
            com.example.core.model.ControlCenterTileType.MOBILE_DATA,
            com.example.core.model.ControlCenterTileType.BLUETOOTH,
            com.example.core.model.ControlCenterTileType.AIRPLANE,
            com.example.core.model.ControlCenterTileType.FLASHLIGHT,
            com.example.core.model.ControlCenterTileType.AUTO_ROTATE,
            com.example.core.model.ControlCenterTileType.BATTERY_SAVER,
            com.example.core.model.ControlCenterTileType.DND,
            com.example.core.model.ControlCenterTileType.LOCATION,
            com.example.core.model.ControlCenterTileType.DARK_MODE,
            com.example.core.model.ControlCenterTileType.SCREEN_RECORD,
            com.example.core.model.ControlCenterTileType.HOTSPOT
        )
        assertTrue(defaultTypes.containsAll(expectedCore))
        assertEquals(0f, com.example.ui.shade.ShadeStage.CLOSED.targetValue)
        assertEquals(1f, com.example.ui.shade.ShadeStage.NOTIFICATION_SHADE.targetValue)
        assertEquals(2f, com.example.ui.shade.ShadeStage.QUICK_SETTINGS.targetValue)
    }

    @Test
    fun `notification grouping excludes redundant group summaries and chunks quick settings rows`() {
        val sample = listOf(
            com.example.notifications.LiveSystemNotification(
                key = "k_sum",
                packageName = "com.chat.app",
                appLabel = "Messages",
                title = "2 new messages",
                body = "",
                postTimeMs = 1000L,
                isOngoing = false,
                isClearable = true,
                groupKey = "grp1",
                isGroupSummary = true
            ),
            com.example.notifications.LiveSystemNotification(
                key = "k1",
                packageName = "com.chat.app",
                appLabel = "Messages",
                title = "Alex",
                body = "On my way",
                postTimeMs = 2000L,
                isOngoing = false,
                isClearable = true,
                groupKey = "grp1"
            ),
            com.example.notifications.LiveSystemNotification(
                key = "k2",
                packageName = "com.chat.app",
                appLabel = "Messages",
                title = "Maya",
                body = "See you soon",
                postTimeMs = 3000L,
                isOngoing = false,
                isClearable = true,
                groupKey = "grp1"
            ),
            com.example.notifications.LiveSystemNotification(
                key = "k3",
                packageName = "com.calendar.app",
                appLabel = "Calendar",
                title = "Design Review",
                body = "Starts in 10 min",
                postTimeMs = 4000L,
                isOngoing = false,
                isClearable = true,
                groupKey = "grp2"
            )
        )
        val groups = com.example.ui.shade.buildNotificationGroups(sample)
        assertEquals(2, groups.size)
        assertEquals(2, groups[0].items.size)
        assertEquals(1, groups[1].items.size)

        val tiles = com.example.core.model.ControlCenterConfig.defaultTiles()
        val pages = com.example.ui.shade.paginateQuickSettingsTiles(tiles, maxUnitsPerPage = 8)
        assertTrue(pages.size >= 2)
        val firstPageRows = com.example.ui.shade.chunkQuickSettingsRows(pages.first())
        assertTrue(firstPageRows.all { row -> row.sumOf { if (it.wideSpan) 2 else 1 } <= 2 })
    }

    @Test
    fun `systemTelemetrySnapshot exposes default launcher status fields cleanly`() {
        val snap = com.example.data.SystemTelemetrySnapshot(
            batteryPercent = 85,
            isCharging = false,
            batteryTempC = 32f,
            storageUsedGb = 40f,
            storageTotalGb = 128f,
            ramUsedGb = 4f,
            ramTotalGb = 8f,
            networkLabel = "Wi-Fi",
            isNetworkConnected = true,
            mediaVolumePercent = 0.5f,
            torchAvailable = true,
            torchEnabled = false
        )
        assertFalse(snap.isDefaultLauncher)
        assertEquals("System", snap.currentDefaultLauncherName)

        val activeSnap = snap.copy(
            isDefaultLauncher = true,
            currentDefaultLauncherName = "Obsidian Liquid"
        )
        assertTrue(activeSnap.isDefaultLauncher)
        assertEquals("Obsidian Liquid", activeSnap.currentDefaultLauncherName)
    }

    @Test
    fun `widget grid engine places multiple widgets without overlap and supports multi-size layouts`() {
        val cols = 4
        val rows = 5
        val pages = 2
        var widgets = emptyList<PlacedWidget>()

        val sizes = listOf(4 to 1, 2 to 2, 2 to 1, 1 to 1, 1 to 1, 4 to 2)
        sizes.forEachIndexed { idx, (wSpan, hSpan) ->
            val slot = com.example.core.model.WidgetGridLayoutEngine.findFirstFreeSlot(
                widgets = widgets,
                preferredPage = 0,
                cols = cols,
                rows = rows,
                colSpan = wSpan,
                rowSpan = hSpan,
                pageCount = pages
            )
            assertNotNull("Expected free slot for widget $idx ($wSpan x $hSpan)", slot)
            widgets = widgets + PlacedWidget(
                id = "w_$idx",
                type = WidgetType.CLOCK_MINIMAL,
                pageIndex = slot!!.pageIndex,
                gridCol = slot.col,
                gridRow = slot.row,
                colSpan = slot.colSpan,
                rowSpan = slot.rowSpan
            )
        }

        assertFalse(com.example.core.model.WidgetGridLayoutEngine.hasAnyOverlap(widgets))
        widgets.forEach { w ->
            assertTrue(
                com.example.core.model.WidgetGridLayoutEngine.isWithinBounds(
                    w.gridCol, w.gridRow, w.colSpan, w.rowSpan, cols, rows
                )
            )
        }
    }

    @Test
    fun `widget move and resize reject occupied cells and suggest nearest free slot`() {
        val blocker = PlacedWidget(
            id = "blocker",
            type = WidgetType.WEATHER_DASHBOARD,
            pageIndex = 0,
            gridCol = 2,
            gridRow = 0,
            colSpan = 2,
            rowSpan = 2
        )
        val subject = PlacedWidget(
            id = "subject",
            type = WidgetType.CLOCK_MINIMAL,
            pageIndex = 0,
            gridCol = 0,
            gridRow = 0,
            colSpan = 2,
            rowSpan = 1
        )
        val all = listOf(blocker, subject)

        // Attempt moving subject onto blocker's occupied cell
        val blockedMove = com.example.core.model.WidgetGridLayoutEngine.validateMove(
            widgets = all,
            widget = subject,
            targetPage = 0,
            targetCol = 2,
            targetRow = 0,
            cols = 4,
            rows = 5,
            pageCount = 2
        )
        assertTrue(blockedMove is com.example.core.model.PlacementValidation.Invalid)
        val moveSuggestion = (blockedMove as com.example.core.model.PlacementValidation.Invalid).suggestion
        assertNotNull(moveSuggestion)
        assertTrue(
            com.example.core.model.WidgetGridLayoutEngine.canPlaceWidget(
                all, moveSuggestion!!.pageIndex, moveSuggestion.col, moveSuggestion.row,
                subject.colSpan, subject.rowSpan, 4, 5, excludeWidgetId = subject.id
            )
        )

        // Valid vertical resize downward where (0,1)-(1,1) is free
        val (validVerticalResize, verticalRect) = com.example.core.model.WidgetGridLayoutEngine.validateResize(
            widgets = all,
            widget = subject,
            requestedColSpan = 2,
            requestedRowSpan = 2,
            cols = 4,
            rows = 5,
            pageCount = 2
        )
        assertTrue(validVerticalResize is com.example.core.model.PlacementValidation.Valid)
        assertEquals(2, verticalRect?.colSpan)
        assertEquals(2, verticalRect?.rowSpan)

        // Invalid horizontal expansion into blocker (4x1) -> suggests free row below
        val (blockedHorizontalResize, _) = com.example.core.model.WidgetGridLayoutEngine.validateResize(
            widgets = all,
            widget = subject,
            requestedColSpan = 4,
            requestedRowSpan = 1,
            cols = 4,
            rows = 5,
            pageCount = 2
        )
        assertTrue(blockedHorizontalResize is com.example.core.model.PlacementValidation.Invalid)
        val resizeSuggestion = (blockedHorizontalResize as com.example.core.model.PlacementValidation.Invalid).suggestion
        assertNotNull(resizeSuggestion)
        assertTrue(resizeSuggestion!!.row >= 2)
    }

    @Test
    fun `widget grid engine respects occupied home app cells across sanitization and rotation config changes`() {
        val overlappingOrClipped = listOf(
            PlacedWidget(id = "a", type = WidgetType.CLOCK_CINEMATIC, pageIndex = 0, gridCol = 2, gridRow = 4, colSpan = 4, rowSpan = 2),
            PlacedWidget(id = "b", type = WidgetType.WEATHER_MINIMAL, pageIndex = 0, gridCol = 1, gridRow = 1, colSpan = 2, rowSpan = 2),
            PlacedWidget(id = "c", type = WidgetType.BATT_MINIMAL, pageIndex = 0, gridCol = 2, gridRow = 2, colSpan = 2, rowSpan = 1),
            PlacedWidget(id = "app_dup_1", type = WidgetType.ANDROID_APP_WIDGET, pageIndex = 1, gridCol = 0, gridRow = 0, colSpan = 2, rowSpan = 2, appWidgetId = 42),
            PlacedWidget(id = "app_dup_2", type = WidgetType.ANDROID_APP_WIDGET, pageIndex = 1, gridCol = 2, gridRow = 0, colSpan = 2, rowSpan = 2, appWidgetId = 42)
        )
        val appCells = listOf(
            com.example.core.model.OccupiedCell(pageIndex = 0, col = 0, row = 0)
        )
        val sanitized = com.example.core.model.WidgetGridLayoutEngine.sanitizeWidgetLayout(
            widgets = overlappingOrClipped,
            cols = 3,
            rows = 4,
            pageCount = 3,
            occupiedCells = appCells
        )

        // Duplicate appWidgetId=42 must be stripped
        assertEquals(1, sanitized.count { it.appWidgetId == 42 })
        // Zero overlap invariant
        assertFalse(com.example.core.model.WidgetGridLayoutEngine.hasAnyOverlap(sanitized))
        // Every widget must remain strictly within the smaller 3x4 grid and not overlap (0,0) app cell
        sanitized.forEach { w ->
            assertTrue(
                com.example.core.model.WidgetGridLayoutEngine.isWithinBounds(
                    w.gridCol, w.gridRow, w.colSpan, w.rowSpan, 3, 4
                )
            )
            assertFalse(
                w.pageIndex == 0 &&
                    com.example.core.model.WidgetGridLayoutEngine.rectsOverlap(
                        w.gridCol, w.gridRow, w.colSpan, w.rowSpan, 0, 0, 1, 1
                    )
            )
        }

        // Verify persisted round-trip retains sanitized non-overlapping grid positions
        val state = ObsidianLauncherState(widgets = sanitized)
        val decoded = adapter.fromJson(adapter.toJson(state))
        assertNotNull(decoded)
        assertEquals(sanitized.size, decoded!!.widgets.size)
        assertFalse(com.example.core.model.WidgetGridLayoutEngine.hasAnyOverlap(decoded.widgets))
    }

    @Test
    fun `findFirstFreeSlot returns null cleanly instead of overlapping at zero zero when full`() {
        val fullSinglePage = listOf(
            PlacedWidget(id = "full", type = WidgetType.PROD_CALENDAR, pageIndex = 0, gridCol = 0, gridRow = 0, colSpan = 4, rowSpan = 5)
        )
        val slot = com.example.core.model.WidgetGridLayoutEngine.findFirstFreeSlot(
            widgets = fullSinglePage,
            preferredPage = 0,
            cols = 4,
            rows = 5,
            colSpan = 2,
            rowSpan = 1,
            pageCount = 1
        )
        assertEquals(null, slot)
    }
}
