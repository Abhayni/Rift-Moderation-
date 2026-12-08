package com.example

import android.app.Application
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.test.core.app.ApplicationProvider
import com.example.core.model.GestureAction
import com.example.core.model.MaterialPreset
import com.example.core.model.ObsidianLauncherState
import com.example.core.model.SmartToolbarShortcut
import com.example.core.model.WidgetStyleConfig
import com.example.core.model.WidgetType
import com.example.data.IconPackRepository
import com.example.data.LauncherPreferencesRepository
import com.example.data.db.ObsidianDatabase
import com.example.ui.LauncherViewModel
import com.example.ui.theme.ObsidianMotion
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.flow.flowOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLooper

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp")
class ObsidianLauncherRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Before
    fun isolateLauncherState() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        runBlocking {
            LauncherPreferencesRepository(app).replaceState(ObsidianLauncherState())
            val dao = ObsidianDatabase.getInstance(app).obsidianDao()
            dao.clearHomeApps()
            dao.clearFolders()
        }
        ShadowLooper.idleMainLooper()
    }

    private fun waitForCondition(timeoutMs: Long = 3000L, predicate: () -> Boolean) {
        val start = System.currentTimeMillis()
        while (!predicate() && System.currentTimeMillis() - start < timeoutMs) {
            ShadowLooper.idleMainLooper()
            Thread.sleep(25L)
        }
        ShadowLooper.idleMainLooper()
        assertTrue("Condition timed out after ${timeoutMs}ms", predicate())
    }

    @Test
    fun `json export and import preserves themes and widget coordinates`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val repo = LauncherPreferencesRepository(app)
        val initial = ObsidianLauncherState(activeThemeId = "titanium_silver")
        val json = repo.exportToJson(initial)
        val imported = repo.importFromJson(json)
        assertTrue(imported.isSuccess)
        assertEquals("titanium_silver", imported.getOrThrow().activeThemeId)
        assertEquals(initial.widgets.size, imported.getOrThrow().widgets.size)
    }

    @Test
    fun `full backup JSON round trips state and room workspace entities`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = LauncherViewModel(app)
        val json = vm.exportFullBackupJson()
        val parsed = LauncherPreferencesRepository(app).importFullBackup(json)

        assertTrue(parsed.isSuccess)
        val backup = parsed.getOrThrow()
        assertEquals(2, backup.backupVersion)
        assertEquals(vm.state.value.activeThemeId, backup.state.activeThemeId)
        assertEquals(vm.homeApps.value.size, backup.homeApps.size)
        assertEquals(vm.homeFolders.value.size, backup.homeFolders.size)
    }

    @Test
    fun `disabled panel motion suppresses both opening and closing transitions`() {
        val animation = ObsidianLauncherState().animationStudio
        val refresh = ObsidianLauncherState().refreshRate

        assertEquals(
            EnterTransition.None,
            ObsidianMotion.panelEnter(animation, refresh, enabled = false)
        )
        assertEquals(
            ExitTransition.None,
            ObsidianMotion.panelExit(animation, refresh, enabled = false)
        )
    }

    @Test
    fun `lock preview opens with clock reveal and closes back to home`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = LauncherViewModel(app)
        composeRule.setContent {
            ObsidianLiquidApp(viewModel = vm)
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("home_lock_preview_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("lock_clock_group").assertIsDisplayed()

        composeRule.onNodeWithTag("lock_back_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("home_lock_preview_btn").assertIsDisplayed()
    }

    @Test
    fun `smart toolbar add widgets action opens widget gallery directly`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = LauncherViewModel(app)
        composeRule.setContent {
            ObsidianLiquidApp(
                viewModel = vm,
                quickActions = flowOf(SmartToolbarShortcut.ADD_WIDGETS)
            )
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("widget_gallery_search_input").assertIsDisplayed()
    }

    @Test
    fun `smart toolbar settings explain the permission fallback without overlay access`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = LauncherViewModel(app)
        composeRule.setContent { ObsidianLiquidApp(viewModel = vm) }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("home_customize_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("center_sections_list")
            .performScrollToNode(hasTestTag("center_smart_floating_toolbar"))
        composeRule.onNodeWithTag("center_smart_floating_toolbar").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("smart_toolbar_enabled").assertIsDisplayed()
        composeRule.onNodeWithTag("smart_toolbar_permission_button").assertIsDisplayed()
        composeRule.onNodeWithText(
            "Overlay access is off. Your home-screen shortcuts continue to work without it."
        ).assertIsDisplayed()
    }

    @Test
    fun `viewmodel widget add move resize duplicate delete and theme switch preserve widgets`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = LauncherViewModel(app)
        ShadowLooper.idleMainLooper()
        val startCount = vm.state.value.widgets.size

        vm.addWidget(WidgetType.PROD_NOTES, WidgetStyleConfig(), pageIndex = 2)
        waitForCondition { vm.state.value.widgets.size == startCount + 1 }
        val added = vm.state.value.widgets.last()

        vm.moveWidget(added.id, newPage = 1, newCol = 1, newRow = 2)
        waitForCondition { vm.state.value.widgets.firstOrNull { it.id == added.id }?.pageIndex == 1 }
        val moved = vm.state.value.widgets.firstOrNull { it.id == added.id }
        assertNotNull(moved)
        assertEquals(1, moved?.pageIndex)

        vm.resizeWidget(added.id, newColSpan = 3, newRowSpan = 2)
        waitForCondition { vm.state.value.widgets.firstOrNull { it.id == added.id }?.colSpan == 3 }
        val resized = vm.state.value.widgets.first { it.id == added.id }
        assertEquals(3, resized.colSpan)
        assertEquals(2, resized.rowSpan)

        // Theme switching must not lose widgets
        vm.selectTheme("pure_amoled")
        waitForCondition { vm.state.value.activeThemeId == "pure_amoled" }
        assertEquals(MaterialPreset.MATTE_BLACK, vm.state.value.appearance.materialPreset)
        assertEquals(startCount + 1, vm.state.value.widgets.size)

        vm.duplicateWidget(added.id)
        waitForCondition { vm.state.value.widgets.size == startCount + 2 }

        vm.deleteWidget(added.id)
        waitForCondition { vm.state.value.widgets.size == startCount + 1 }
    }

    @Test
    fun `compose navigation across home customization center widget studio wallpaper and animation studio`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = LauncherViewModel(app)
        composeRule.setContent {
            ObsidianLiquidApp(viewModel = vm)
        }
        composeRule.waitForIdle()

        // 1. Home screen -> Notifications Companion -> back
        composeRule.onNodeWithTag("home_notifications_btn").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("notif_clear_all_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("notif_back_btn").performClick()
        composeRule.waitForIdle()

        // 2. Home screen -> Quick Settings Companion -> back
        composeRule.onNodeWithTag("home_quick_settings_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("qs_edit_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("qs_back_btn").performClick()
        composeRule.waitForIdle()

        // 3. Home screen -> Lock Screen Preview -> back
        composeRule.onNodeWithTag("home_lock_preview_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("lock_customize_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("lock_device_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("lock_back_btn").performClick()
        composeRule.waitForIdle()

        // 4. Home screen -> Customization Center
        composeRule.onNodeWithTag("home_customize_btn").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Obsidian Liquid").assertIsDisplayed()

        // 5. Widget Studio
        composeRule.onNodeWithTag("center_widget_studio").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("widget_studio_add_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("header_back_button").performClick()
        composeRule.waitForIdle()

        // 6. Wallpaper Studio
        composeRule.onNodeWithTag("center_wallpaper_studio").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("wall_apply_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("header_back_button").performClick()
        composeRule.waitForIdle()

        // 7. Animation Studio
        composeRule.onNodeWithTag("center_animation_studio").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("anim_live_stage").assertIsDisplayed()
        composeRule.onNodeWithTag("anim_apply_btn").performClick()
        composeRule.waitForIdle()

        // 8. Gesture Controls Studio from Customization Center
        composeRule.onNodeWithTag("center_sections_list").performScrollToNode(hasTestTag("center_gesture_studio"))
        composeRule.onNodeWithTag("center_gesture_studio").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("gesture_swipe_up").assertIsDisplayed()
        composeRule.onNodeWithTag("header_back_button").performClick()
        composeRule.waitForIdle()

        // 9. Home Screen Studio Default Launcher CTA
        composeRule.onNodeWithTag("center_sections_list").performScrollToNode(hasTestTag("center_home_studio"))
        composeRule.onNodeWithTag("center_home_studio").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("home_studio_default_launcher_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("header_back_button").performClick()
        composeRule.waitForIdle()

        // 10. App Drawer from Home
        composeRule.onNodeWithTag("center_back_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("home_search_bar").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("drawer_search_bar").assertIsDisplayed()
        composeRule.onNodeWithTag("drawer_back_btn").performClick()
        composeRule.waitForIdle()
    }

    @Test
    fun `icon pack appfilter parser parses component and drawable attributes`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val repo = IconPackRepository(app)
        val xml = """
            <resources>
                <item component="ComponentInfo{com.android.chrome/com.google.android.apps.chrome.Main}" drawable="chrome_obsidian" />
                <item component="ComponentInfo{com.android.camera/com.android.camera.Camera}" drawable="camera_obsidian" />
            </resources>
        """.trimIndent()
        val parsed = repo.parseAppFilterString(xml)
        assertEquals("chrome_obsidian", parsed["com.android.chrome/com.google.android.apps.chrome.Main"])
        assertEquals("chrome_obsidian", parsed["com.android.chrome"])
        assertEquals("camera_obsidian", parsed["com.android.camera"])
    }

    @Test
    fun `room home folders apps icon overrides search history and wallpaper snapshot restore work end to end`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = LauncherViewModel(app)
        ShadowLooper.idleMainLooper()

        // Room Folder CRUD
        vm.createFolder("Utilities", pageIndex = 1, col = 0, row = 0, initialPackages = listOf("com.example.one"))
        waitForCondition { vm.homeFolders.value.any { it.title == "Utilities" } }
        val folder = vm.homeFolders.value.first { it.title == "Utilities" }
        vm.renameFolder(folder.id, "Core Tools")
        waitForCondition { vm.homeFolders.value.firstOrNull { it.id == folder.id }?.title == "Core Tools" }
        vm.addAppToFolder(folder.id, "com.example.two")
        waitForCondition { vm.homeFolders.value.first { it.id == folder.id }.memberPackagesCsv.contains("com.example.two") }
        vm.removeAppFromFolder(folder.id, "com.example.one")
        waitForCondition { !vm.homeFolders.value.first { it.id == folder.id }.memberPackagesCsv.contains("com.example.one") }
        vm.deleteFolder(folder.id)
        waitForCondition { vm.homeFolders.value.none { it.id == folder.id } }

        // Room App Placement & Icon Override
        vm.placeAppOnHome("com.example.app", pageIndex = 1, col = 2, row = 2)
        waitForCondition { vm.homeApps.value.any { it.packageName == "com.example.app" } }
        val placedId = vm.homeApps.value.first { it.packageName == "com.example.app" }.id
        vm.moveHomeApp(placedId, newPage = 2, newCol = 1, newRow = 1)
        waitForCondition { vm.homeApps.value.firstOrNull { it.id == placedId }?.pageIndex == 2 }
        vm.removeHomeApp(placedId)
        waitForCondition { vm.homeApps.value.none { it.id == placedId } }

        vm.setCustomAppIcon("com.example.app", "Dialer Pro", null)
        waitForCondition { vm.iconOverrides.value["com.example.app"]?.customLabel == "Dialer Pro" }
        vm.clearCustomAppIcon("com.example.app")
        waitForCondition { vm.iconOverrides.value["com.example.app"] == null }

        // Search History
        vm.recordSearch("Camera")
        waitForCondition { vm.recentSearches.value.any { it.queryText == "Camera" } }
        vm.clearSearchHistory()
        waitForCondition { vm.recentSearches.value.isEmpty() }

        // Gesture config update
        vm.updateGestures { it.copy(swipeUp = GestureAction.OPEN_SEARCH) }
        waitForCondition { vm.state.value.gestures.swipeUp == GestureAction.OPEN_SEARCH }

        // Wallpaper snapshot & Restore Previous
        val initialId = vm.state.value.wallpaper.selectedId
        assertNull(vm.state.value.wallpaper.previous)
        vm.updateWallpaper(savePreviousSnapshot = true) { it.copy(selectedId = "obsidian_waves") }
        waitForCondition { vm.state.value.wallpaper.selectedId == "obsidian_waves" }
        assertEquals(initialId, vm.state.value.wallpaper.previous?.selectedId)
        vm.restorePreviousWallpaper()
        waitForCondition { vm.state.value.wallpaper.selectedId == initialId }
    }

    @Test
    fun `widget studio gallery add resize position and single apply or cancel work end to end`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = LauncherViewModel(app)
        ShadowLooper.idleMainLooper()

        // Apply a curated pack to Page 2 without overlap
        val baseCount = vm.state.value.widgets.size
        vm.applyWidgetPackToPage(com.example.core.model.WidgetPackPreset.MOONLIGHT, pageIndex = 2)
        waitForCondition { vm.state.value.widgets.size == baseCount + 4 }
        assertFalse(com.example.core.model.WidgetGridLayoutEngine.hasAnyOverlap(vm.state.value.widgets))

        // Interactive Todo widget toggles
        vm.addWidget(WidgetType.PROD_TODO, WidgetStyleConfig(), pageIndex = 1)
        waitForCondition { vm.state.value.widgets.any { it.type == WidgetType.PROD_TODO } }
        val todoWidget = vm.state.value.widgets.last { it.type == WidgetType.PROD_TODO }
        vm.toggleWidgetTodoItem(todoWidget.id, 1)
        waitForCondition { 1 in (vm.state.value.widgets.first { it.id == todoWidget.id }.completedTodoIndices) }

        // Compose UI verification of clean Widget Studio Layout (+ Add Widget, Gallery, Resize, Position, Single Apply)
        composeRule.setContent {
            ObsidianLiquidApp(viewModel = vm)
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("home_widgets_btn").performClick()
        composeRule.waitForIdle()

        // Verify clean bottom toolbar & preview stage
        composeRule.onNodeWithTag("widget_studio_home_preview").assertIsDisplayed()
        composeRule.onNodeWithTag("widget_studio_add_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("widget_studio_customize_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("widget_studio_resize_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("widget_studio_position_btn").assertIsDisplayed()

        // Toggle Resize & Position panels cleanly
        composeRule.onNodeWithTag("widget_studio_resize_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("studio_resize_panel").assertIsDisplayed()
        composeRule.onNodeWithTag("widget_studio_position_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("studio_position_panel").assertIsDisplayed()

        // Open dedicated Widget Gallery, pick a widget, confirm placement -> shows single Apply / Cancel
        val countBeforeStudioAdd = vm.state.value.widgets.size
        composeRule.onNodeWithTag("widget_studio_add_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("widget_gallery_search_input").assertIsDisplayed()
        composeRule.onNodeWithTag("gallery_custom_add_CLOCK_MINIMAL").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("gallery_placement_confirm_btn").performClick()
        composeRule.waitForIdle()

        // Before clicking Studio Apply, state is still buffered in draft
        assertEquals(countBeforeStudioAdd, vm.state.value.widgets.size)

        // Click single session Apply to commit changes
        composeRule.onNodeWithTag("widget_studio_apply_btn").assertIsDisplayed().performClick()
        waitForCondition { vm.state.value.widgets.size == countBeforeStudioAdd + 1 }
        assertFalse(com.example.core.model.WidgetGridLayoutEngine.hasAnyOverlap(vm.state.value.widgets))
    }

    @Test
    fun `ecosystem theme modes control center tiles habits calendar notes and selective restore work end to end`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = LauncherViewModel(app)
        ShadowLooper.idleMainLooper()

        // Default theme must remain Obsidian Liquid
        assertEquals(com.example.core.model.ThemeMode.OBSIDIAN_LIQUID, vm.state.value.themeMode)

        // Control Center tile toggle, wide toggle & reorder
        val tileType = com.example.core.model.ControlCenterTileType.FLASHLIGHT
        val initialWide = vm.state.value.controlCenter.tiles.first { it.type == tileType }.wideSpan
        vm.toggleControlCenterTileWide(tileType)
        waitForCondition { vm.state.value.controlCenter.tiles.first { it.type == tileType }.wideSpan == !initialWide }

        // Habit Tracker widget + Room habits & calendar note persistence
        vm.addWidget(WidgetType.PROD_HABIT_TRACKER, WidgetStyleConfig(), pageIndex = 1)
        waitForCondition { vm.state.value.widgets.any { it.type == WidgetType.PROD_HABIT_TRACKER } }
        val habitWidget = vm.state.value.widgets.last { it.type == WidgetType.PROD_HABIT_TRACKER }
        vm.toggleWidgetHabitItem(habitWidget.id, 0)
        waitForCondition { 0 in vm.state.value.widgets.first { it.id == habitWidget.id }.completedHabitIndices }

        vm.upsertHabitEntry("Morning Mobility")
        waitForCondition { vm.habitEntries.value.any { it.title == "Morning Mobility" } }
        val habitEntity = vm.habitEntries.value.first { it.title == "Morning Mobility" }
        vm.toggleHabitEntryToday(habitEntity)
        waitForCondition { vm.habitEntries.value.first { it.id == habitEntity.id }.streakCount == 1 }

        vm.saveCalendarNote("2026-04-28", "Launcher benchmark")
        waitForCondition { vm.calendarNotes.value.any { it.dateIso == "2026-04-28" && it.noteText == "Launcher benchmark" } }

        // Selective backup import updates only chosen section
        val exported = vm.prefsRepo.exportToJson(
            ObsidianLauncherState(
                themeMode = com.example.core.model.ThemeMode.IOS_INSPIRED,
                refreshRate = com.example.core.model.RefreshRateConfig(requestedHz = 90)
            )
        )
        vm.importSelectiveJson(exported, setOf(com.example.core.model.BackupSection.THEMES_AND_GLASS))
        waitForCondition { vm.state.value.themeMode == com.example.core.model.ThemeMode.IOS_INSPIRED }
        assertEquals(120, vm.state.value.refreshRate.requestedHz)

        vm.resetSection(com.example.core.model.BackupSection.THEMES_AND_GLASS)
        waitForCondition { vm.state.value.themeMode == com.example.core.model.ThemeMode.OBSIDIAN_LIQUID }
    }

    @Test
    fun `compose navigation reaches phone app, utilities hub, ecosystem studios, and app library layout`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = LauncherViewModel(app)
        composeRule.setContent {
            ObsidianLiquidApp(viewModel = vm)
        }
        composeRule.waitForIdle()

        // Home -> Phone App (Keypad input + Recents/Contacts/Favorites/Voicemail tabs) -> back
        composeRule.onNodeWithTag("home_phone_btn").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("phone_dialpad_grid").assertIsDisplayed()
        composeRule.onNodeWithTag("dialpad_key_4").performClick()
        composeRule.onNodeWithTag("dialpad_key_1").performClick()
        composeRule.onNodeWithTag("dialpad_key_1").performClick()
        composeRule.onNodeWithTag("dialpad_number_display").assertIsDisplayed()
        composeRule.onNodeWithTag("dialpad_backspace_btn").performClick()

        composeRule.onNodeWithTag("phone_tab_RECENTS").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("phone_tab_CONTACTS").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("phone_tab_FAVORITES").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("phone_tab_VOICEMAIL").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("voicemail_call_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("header_back_button").performClick()
        composeRule.waitForIdle()

        // Home -> Utilities Hub -> Calculator & Habits tabs -> back
        composeRule.onNodeWithTag("home_utilities_btn").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("calc_display").assertIsDisplayed()
        composeRule.onNodeWithTag("util_tab_HABITS_NOTES").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("calendar_note_save_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("header_back_button").performClick()
        composeRule.waitForIdle()

        // Home -> App Drawer -> switch to App Library -> back
        composeRule.onNodeWithTag("home_search_bar").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("drawer_layout_APP_LIBRARY").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("drawer_app_library_grid").assertIsDisplayed()
        composeRule.onNodeWithTag("drawer_back_btn").performClick()
        composeRule.waitForIdle()

        // Home -> Customization Center -> Theme Mode Mix & Display Refresh Studio
        composeRule.onNodeWithTag("home_customize_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("center_theme_mode_mix").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("theme_mode_card_IOS_INSPIRED").performClick()
        waitForCondition { vm.state.value.themeMode == com.example.core.model.ThemeMode.IOS_INSPIRED }
        composeRule.onNodeWithTag("header_back_button").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("center_display_refresh").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("refresh_live_card").assertIsDisplayed()
    }

    @Test
    fun `inCallScreen renders incoming dialing and active call states accurately`() {
        val callState = androidx.compose.runtime.mutableStateOf(
            com.example.telecom.TelecomCallSnapshot(
                primaryCall = com.example.telecom.ManagedCallUiInfo(
                    id = "c1",
                    number = "+15552348900",
                    displayName = "Elena Vance",
                    stage = com.example.telecom.ManagedCallStage.RINGING,
                    connectTimeMillis = 0L,
                    canHold = true,
                    canSwap = false,
                    simLabel = "SIM 1 · Carrier"
                )
            )
        )
        composeRule.setContent {
            com.example.telecom.InCallScreen(
                snapshot = callState.value,
                reducedMotion = true,
                onAnswer = {},
                onDecline = {},
                onDisconnect = {},
                onToggleMute = {},
                onToggleHold = {},
                onSwap = {},
                onSetAudioRoute = {},
                onAddCall = {},
                onDtmf = {},
                onClose = {}
            )
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("slide_to_answer_pill").assertIsDisplayed()

        callState.value = callState.value.copy(
            primaryCall = callState.value.primaryCall?.copy(stage = com.example.telecom.ManagedCallStage.DIALING)
        )
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Calling…").assertIsDisplayed()

        callState.value = callState.value.copy(
            primaryCall = callState.value.primaryCall?.copy(
                stage = com.example.telecom.ManagedCallStage.ACTIVE,
                connectTimeMillis = System.currentTimeMillis()
            )
        )
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Add call").assertIsDisplayed()
        composeRule.onNodeWithTag("incall_end_btn").assertIsDisplayed()
    }

    @Test
    fun `twoStageShadeOverlay transitions smoothly between Stage 1 Notifications and Stage 2 Quick Settings`() {
        val state = ObsidianLauncherState()
        val telemetry = com.example.data.SystemTelemetrySnapshot(
            batteryPercent = 82,
            isCharging = true,
            batteryTempC = 31.2f,
            storageUsedGb = 64f,
            storageTotalGb = 256f,
            ramUsedGb = 5.4f,
            ramTotalGb = 12f,
            networkLabel = "Wi-Fi",
            isNetworkConnected = true,
            isWifiConnected = true,
            wifiDetailLabel = "Connected · 320 Mbps",
            mediaVolumePercent = 0.65f,
            brightnessPercent = 0.72f,
            torchAvailable = true,
            torchEnabled = false,
            isBluetoothOn = true,
            bluetoothDetailLabel = "On · 2 paired",
            isLocationOn = true,
            isDarkModeOn = true
        )
        val media = com.example.data.MediaTrackState(
            hasTrack = true,
            title = "Midnight Glass",
            artist = "One UI Ensemble",
            isPlaying = true,
            positionMs = 45_000L,
            durationMs = 180_000L,
            outputDeviceLabel = "Phone Speaker",
            sourceAppLabel = "Music"
        )
        val notifications = listOf(
            com.example.notifications.LiveSystemNotification(
                key = "n1",
                packageName = "com.example.msg",
                appLabel = "Messages",
                title = "Alex",
                body = "Checking the new launcher shade",
                postTimeMs = System.currentTimeMillis() - 60_000L,
                isOngoing = false,
                isClearable = true,
                groupKey = "g1"
            ),
            com.example.notifications.LiveSystemNotification(
                key = "n2",
                packageName = "com.example.msg",
                appLabel = "Messages",
                title = "Maya",
                body = "Smooth 120Hz animations!",
                postTimeMs = System.currentTimeMillis() - 10_000L,
                isOngoing = false,
                isClearable = true,
                groupKey = "g1",
                actions = listOf(
                    com.example.notifications.NotificationActionItem(0, "Reply", hasRemoteInput = true)
                )
            )
        )

        lateinit var shadeController: com.example.ui.shade.ShadeAnimationController

        composeRule.setContent {
            val scope = androidx.compose.runtime.rememberCoroutineScope()
            shadeController = androidx.compose.runtime.remember(scope) {
                com.example.ui.shade.ShadeAnimationController(
                    scope = scope,
                    reducedMotionProvider = { true },
                    animSpecProvider = { androidx.compose.animation.core.tween(1) }
                )
            }
            com.example.ui.shade.TwoStageShadeOverlay(
                shadeController = shadeController,
                state = state,
                mediaState = media,
                telemetry = telemetry,
                liveNotifications = notifications,
                listenerConnected = true,
                focusTimerRunning = false,
                onToggleTorch = {},
                onToggleAutoRotate = {},
                onToggleDnd = {},
                onSetBrightnessSilent = { true },
                onSetBrightnessWithPrompt = {},
                onSetVolume = {},
                onOpenVolumePanel = {},
                onTogglePlayPause = {},
                onNextTrack = {},
                onPrevTrack = {},
                onSeekTrack = {},
                onDismissNotification = {},
                onDismissAllNotifications = {},
                onOpenNotification = {},
                onTriggerNotificationAction = { _, _, _ -> },
                onToggleFocusTimer = {},
                onOpenCamera = {},
                onOpenMusicPlayer = {},
                onOpenUtilities = {},
                onUpdateQuickSettingsConfig = {},
                onUpdateControlCenter = {},
                onToggleTileEnabled = {},
                onToggleTileWide = {},
                onMoveTile = { _, _ -> },
                onOpenSystemPanel = {},
                onRefreshTelemetry = {},
                onOpenNotificationCompanion = {}
            )
        }

        // Open Stage 1: Notification Shade
        composeRule.runOnIdle { shadeController.openShade() }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("shade_stage1_notifications").assertIsDisplayed()
        composeRule.onNodeWithTag("shade_compact_qs_strip").assertIsDisplayed()
        composeRule.onNodeWithTag("shade_media_card").assertIsDisplayed()
        composeRule.onNodeWithTag("notif_group_com.example.msg").assertIsDisplayed()

        // Expand Stage 2: Full Quick Settings
        composeRule.onNodeWithTag("shade_expand_qs_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("shade_stage2_quick_settings").assertIsDisplayed()
        composeRule.onNodeWithTag("qs_connectivity_section").assertIsDisplayed()
        composeRule.onNodeWithTag("qs_brightness_slider").assertIsDisplayed()
        composeRule.onNodeWithTag("shade_combined_scroll")
            .performScrollToNode(hasTestTag("qs_volume_slider"))
        composeRule.onNodeWithTag("qs_volume_slider").assertIsDisplayed()
        assertEquals(com.example.ui.shade.ShadeStage.QUICK_SETTINGS, shadeController.currentStage)
        composeRule.onNodeWithTag("qs_edit_btn").assertIsDisplayed()

        // Collapse Stage 2 -> Stage 1 -> Closed
        composeRule.runOnIdle { shadeController.collapseOneStep() }
        composeRule.waitForIdle()
        assertEquals(com.example.ui.shade.ShadeStage.NOTIFICATION_SHADE, shadeController.currentStage)

        composeRule.runOnIdle { shadeController.collapseOneStep() }
        composeRule.waitForIdle()
        assertEquals(com.example.ui.shade.ShadeStage.CLOSED, shadeController.currentStage)

        // A single downward workspace drag settles directly into the combined panel.
        composeRule.runOnIdle {
            shadeController.beginDrag()
            shadeController.onDragDelta(100f, 400f)
            shadeController.endDrag(0f)
        }
        composeRule.waitForIdle()
        assertEquals(com.example.ui.shade.ShadeStage.QUICK_SETTINGS, shadeController.currentStage)
        composeRule.onNodeWithTag("shade_stage2_quick_settings").assertIsDisplayed()
        composeRule.onNodeWithTag("shade_combined_notifications").assertExists()
        composeRule.onNodeWithTag("qs_panel_root").assertExists()

        composeRule.runOnIdle {
            shadeController.beginDrag()
            shadeController.onDragDelta(-160f, 400f)
            shadeController.endDrag(0f)
        }
        composeRule.waitForIdle()
        assertEquals(com.example.ui.shade.ShadeStage.CLOSED, shadeController.currentStage)

        repeat(3) {
            composeRule.runOnIdle {
                shadeController.beginDrag()
                shadeController.onDragDelta(120f, 400f)
                shadeController.endDrag(0f)
            }
            composeRule.waitForIdle()
            assertEquals(com.example.ui.shade.ShadeStage.QUICK_SETTINGS, shadeController.currentStage)

            composeRule.runOnIdle {
                shadeController.beginDrag()
                shadeController.onDragDelta(-500f, 400f)
                shadeController.endDrag(0f)
            }
            composeRule.waitForIdle()
            assertEquals(com.example.ui.shade.ShadeStage.CLOSED, shadeController.currentStage)
        }
    }
}
