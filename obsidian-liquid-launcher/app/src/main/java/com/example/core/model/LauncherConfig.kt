package com.example.core.model

import com.squareup.moshi.JsonClass

enum class MaterialPreset(val displayName: String) {
    SMOKY_GLASS("Smoky Glass"),
    FROSTED_GLASS("Frosted Glass"),
    CLEAR_GLASS("Clear Glass"),
    DARK_CRYSTAL("Dark Crystal"),
    MATTE_BLACK("Matte Black"),
    TITANIUM("Titanium"),
    SILVER_GLASS("Silver Glass"),
    REFLECTIVE_GLASS("Reflective Glass"),
    SOFT_TRANSLUCENT("Soft Translucent"),
    MINIMAL_TRANSPARENT("Minimal Transparent")
}

enum class FontFamilyOption(val displayName: String) {
    INTER("Inter"),
    PLUS_JAKARTA("Plus Jakarta Sans"),
    SPACE_GROTESK("Space Grotesk"),
    JETBRAINS_MONO("JetBrains Mono"),
    ROUNDED_SANS("Rounded Sans"),
    SYSTEM("System Sans")
}

enum class IconShapeOption(val displayName: String) {
    SQUIRCLE("Squircle"),
    CIRCLE("Circle"),
    ROUNDED_SQUARE("Rounded"),
    PEBBLE("Pebble"),
    SHARP("Sharp")
}

enum class WidgetCategory(val displayName: String) {
    ALL("All"),
    CLOCK("Clock"),
    WEATHER("Weather"),
    BATTERY("Battery"),
    MUSIC("Music"),
    PRODUCTIVITY("Productivity"),
    SYSTEM("System"),
    PERSONAL("Personal"),
    APP_WIDGETS("AppWidgets")
}

enum class WidgetDesignStyle(val displayName: String) {
    LIQUID_GLASS("Liquid Glass"),
    IOS_LIQUID_GLASS("iOS Liquid Glass"),
    DYNAMIC_ISLAND("Dynamic Island"),
    MINIMAL("Minimal"),
    CINEMATIC("Cinematic"),
    EDITORIAL("Editorial"),
    AMOLED("AMOLED"),
    MONOCHROME("Monochrome"),
    TRANSPARENT("Transparent"),
    PREMIUM_LUXURY("Premium Luxury")
}

enum class WidgetIconChoice(val displayName: String) {
    AUTO("Auto"),
    SUN("Solar"),
    MOON("Lunar"),
    BOLT("Bolt"),
    DISC("Disc"),
    CALENDAR("Calendar"),
    SPARK("Spark"),
    COMPASS("Compass"),
    MINIMAL_DOT("Minimal Dot")
}

enum class WidgetType(
    val displayName: String,
    val category: WidgetCategory,
    val defaultCols: Int,
    val defaultRows: Int,
    val subtitleHint: String = "",
    val isFeatured: Boolean = false
) {
    // --- CLOCK COLLECTION (16) ---
    CLOCK_MINIMAL("Minimal Digital", WidgetCategory.CLOCK, 2, 1, "Ultra-clean single line"),
    CLOCK_EDITORIAL("Large Editorial", WidgetCategory.CLOCK, 4, 2, "Bold asymmetric numerals", isFeatured = true),
    CLOCK_DIGITAL("Digital Glass", WidgetCategory.CLOCK, 2, 2, "Frosted digital stack"),
    CLOCK_ANALOG("Analog Dial", WidgetCategory.CLOCK, 2, 2, "Precision bezel & hands", isFeatured = true),
    CLOCK_FLIP("Flip Clock", WidgetCategory.CLOCK, 2, 2, "Split mechanical tiles"),
    CLOCK_DOT_MATRIX("Dot Matrix", WidgetCategory.CLOCK, 4, 2, "5x7 LED dot display", isFeatured = true),
    CLOCK_LIQUID_GLASS("Liquid Glass", WidgetCategory.CLOCK, 2, 2, "Specular rim capsule"),
    CLOCK_TRANSPARENT("Transparent Hero", WidgetCategory.CLOCK, 4, 2, "Borderless stacked 09/41"),
    CLOCK_WORLD("World Clock", WidgetCategory.CLOCK, 4, 2, "Multi-city live timezones"),
    CLOCK_DUAL("Dual Time", WidgetCategory.CLOCK, 4, 1, "Side-by-side home & remote"),
    CLOCK_VERTICAL("Vertical Pillar", WidgetCategory.CLOCK, 1, 2, "Tall editorial column"),
    CLOCK_SPLIT("Split Accent", WidgetCategory.CLOCK, 4, 2, "Obsidian + bronze split card"),
    CLOCK_MINIMAL_DATE("Minimal Date", WidgetCategory.CLOCK, 2, 1, "Day & date spotlight"),
    CLOCK_CINEMATIC("Cinematic Mist", WidgetCategory.CLOCK, 4, 2, "Atmospheric dark backdrop", isFeatured = true),
    CLOCK_WEATHER("Weather Clock", WidgetCategory.CLOCK, 4, 2, "Time + live Open-Meteo"),
    CLOCK_CHRONOGRAPH("Chronograph", WidgetCategory.CLOCK, 2, 2, "Live seconds sub-dial"),

    // --- WEATHER COLLECTION (11) ---
    WEATHER_MINIMAL("Minimal Weather", WidgetCategory.WEATHER, 2, 1, "Clean temp & condition"),
    WEATHER_GLASS("Glass Weather", WidgetCategory.WEATHER, 4, 2, "Frosted thermal card", isFeatured = true),
    WEATHER_DASHBOARD("Weather Dashboard", WidgetCategory.WEATHER, 4, 2, "Current + hourly + solar", isFeatured = true),
    WEATHER_CURRENT("Current Temp", WidgetCategory.WEATHER, 2, 2, "Sculptural temperature card"),
    WEATHER_HOURLY("Hourly Curve", WidgetCategory.WEATHER, 4, 1, "Sparkline hourly forecast"),
    WEATHER_WEEKLY("Weekly Forecast", WidgetCategory.WEATHER, 4, 2, "5-day temperature ranges"),
    WEATHER_SUNRISE("Sunrise & Sunset", WidgetCategory.WEATHER, 4, 1, "Solar horizon arc"),
    WEATHER_MOON_PHASE("Moon Phase", WidgetCategory.WEATHER, 2, 2, "Real astronomical lunar disc", isFeatured = true),
    WEATHER_RAIN("Rain Forecast", WidgetCategory.WEATHER, 4, 1, "Hourly rain probability bars"),
    WEATHER_AIR_QUALITY("Air Quality", WidgetCategory.WEATHER, 2, 2, "Live US AQI & PM2.5"),
    WEATHER_MAP("Weather Map", WidgetCategory.WEATHER, 4, 2, "Topographic coordinate radar"),

    // --- BATTERY COLLECTION (7) ---
    BATT_CIRCULAR("Circular Battery", WidgetCategory.BATTERY, 2, 2, "Radial gauge & bolt", isFeatured = true),
    BATT_RING("Ring Battery", WidgetCategory.BATTERY, 2, 2, "Concentric titanium ring"),
    SYS_BATTERY("Battery Bar", WidgetCategory.BATTERY, 2, 1, "Sleek horizontal capsule"),
    BATT_MINIMAL("Minimal %", WidgetCategory.BATTERY, 1, 1, "Pure bold percentage"),
    BATT_SEGMENTED("Segmented Cells", WidgetCategory.BATTERY, 4, 1, "10-cell power bar"),
    BATT_CHARGING("Charging Pulse", WidgetCategory.BATTERY, 2, 2, "Live plug & charge state"),
    BATT_HEALTH("Battery Health", WidgetCategory.BATTERY, 4, 1, "Temp, health & source"),

    // --- MUSIC COLLECTION (9) ---
    MUSIC_COMPACT("Compact Glass", WidgetCategory.MUSIC, 4, 1, "Inline track & controls"),
    MUSIC_GLASS("Glass Player", WidgetCategory.MUSIC, 4, 1, "Waveform box + controls"),
    MUSIC_ALBUM_ART("Large Album Art", WidgetCategory.MUSIC, 2, 2, "Moody moon art cover", isFeatured = true),
    MUSIC_MINIMAL("Minimal Player", WidgetCategory.MUSIC, 4, 1, "Clean monochrome transport"),
    MUSIC_FULL("Full Player", WidgetCategory.MUSIC, 4, 2, "Cover + progress + transport", isFeatured = true),
    MUSIC_TRANSPARENT("Transparent Player", WidgetCategory.MUSIC, 4, 1, "Floating borderless controls"),
    MUSIC_WAVEFORM("Waveform Player", WidgetCategory.MUSIC, 4, 2, "Dynamic multi-bar waveform"),
    MUSIC_VISUALIZER("Visualizer", WidgetCategory.MUSIC, 4, 1, "Wide frequency spectrum"),
    MUSIC_NOW_PLAYING("Now Playing", WidgetCategory.MUSIC, 2, 1, "Live audio indicator"),

    // --- PRODUCTIVITY COLLECTION (10) ---
    PROD_CALENDAR("Calendar", WidgetCategory.PRODUCTIVITY, 2, 2, "Bold day & month card"),
    PROD_MONTHLY_CALENDAR("Monthly Calendar", WidgetCategory.PRODUCTIVITY, 4, 3, "Full 7-column month grid", isFeatured = true),
    PROD_AGENDA("Agenda", WidgetCategory.PRODUCTIVITY, 4, 2, "Today's schedule items"),
    PROD_TODO("Todo Checklist", WidgetCategory.PRODUCTIVITY, 2, 2, "Tap-to-check interactive list", isFeatured = true),
    PROD_NOTES("Notes", WidgetCategory.PRODUCTIVITY, 2, 2, "Editable obsidian note"),
    PROD_COUNTDOWN("Countdown", WidgetCategory.PRODUCTIVITY, 2, 1, "Target milestone counter"),
    PROD_FOCUS_TIMER("Focus Timer", WidgetCategory.PRODUCTIVITY, 4, 2, "Working 25m Pomodoro"),
    PROD_DIGITAL_PLANNER("Digital Planner", WidgetCategory.PRODUCTIVITY, 4, 2, "Daily blocks & priority"),
    PROD_DAILY_GOALS("Daily Goals", WidgetCategory.PRODUCTIVITY, 2, 2, "Tap-to-complete goal ring"),
    PROD_REMINDERS("Reminders", WidgetCategory.PRODUCTIVITY, 4, 1, "Interactive reminder pills"),
    PROD_HABIT_TRACKER("Habit Tracker", WidgetCategory.PRODUCTIVITY, 4, 2, "Daily streaks & tap check-ins", isFeatured = true),

    // --- SYSTEM COLLECTION (6) ---
    SYS_STORAGE("Storage", WidgetCategory.SYSTEM, 2, 1, "Internal storage usage"),
    SYS_NETWORK("Network", WidgetCategory.SYSTEM, 2, 1, "Active link & transport"),
    SYS_WIFI("Wi-Fi Info", WidgetCategory.SYSTEM, 2, 1, "Wi-Fi transport & signal"),
    SYS_RAM("Memory Info", WidgetCategory.SYSTEM, 2, 1, "Live system RAM meter"),
    SYS_DASHBOARD("Device Dashboard", WidgetCategory.SYSTEM, 4, 2, "Battery, RAM, Storage & Net", isFeatured = true),
    SYS_UPTIME("System Uptime", WidgetCategory.SYSTEM, 2, 1, "Live elapsed boot time"),

    // --- PERSONAL COLLECTION (7) ---
    PERSONAL_PHOTO_FRAME("Photo Frame", WidgetCategory.PERSONAL, 2, 2, "Your photo via Photo Picker", isFeatured = true),
    PERSONAL_GALLERY("Gallery Collage", WidgetCategory.PERSONAL, 4, 2, "Multi-photo dark frame"),
    PERSONAL_FAV_PHOTOS("Favorite Photos", WidgetCategory.PERSONAL, 2, 2, "Tap to cycle favorite shots"),
    PERSONAL_CUSTOM_TEXT("Custom Text", WidgetCategory.PERSONAL, 4, 1, "Editable personal mantra"),
    PERSONAL_QUOTES("Minimal Quotes", WidgetCategory.PERSONAL, 4, 2, "Curated focus quotes"),
    PERSONAL_SHORTCUTS("Quick Shortcuts", WidgetCategory.PERSONAL, 4, 1, "Launch up to 4 real apps"),
    PERSONAL_APP_LAUNCHER("App Launcher", WidgetCategory.PERSONAL, 2, 2, "2x2 mini app launcher"),
    PERSONAL_SEARCH_BAR("Search Bar", WidgetCategory.PERSONAL, 4, 1, "Quick device & app search", isFeatured = true),

    // --- REAL ANDROID APPWIDGET HOST ---
    ANDROID_APP_WIDGET("Android AppWidget", WidgetCategory.APP_WIDGETS, 4, 2, "Third-party OS AppWidget")
}

enum class AnimationStyle(val displayName: String) {
    NATURAL("Natural"),
    SMOOTH("Smooth"),
    SPRING("Spring"),
    BALANCED("Balanced"),
    MINIMAL("Minimal"),
    CINEMATIC("Cinematic"),
    LIQUID("Liquid")
}

enum class SmartToolbarEdgePosition(val displayName: String) {
    LEFT("Left"),
    RIGHT("Right")
}

enum class SmartToolbarShortcut(val displayName: String) {
    NOTIFICATIONS("Notifications"),
    QUICK_SETTINGS("Quick Settings"),
    LOCK_SCREEN("Lock Screen"),
    PHONE("Phone"),
    TOOLS("Tools"),
    ADD_WIDGETS("Add Widgets"),
    WIDGET_STUDIO("Widget Studio"),
    CUSTOMIZE("Customize")
}

@JsonClass(generateAdapter = true)
data class SmartFloatingToolbarConfig(
    val enabled: Boolean = false,
    val edgePosition: SmartToolbarEdgePosition = SmartToolbarEdgePosition.RIGHT,
    val handleSizeDp: Float = 40f,
    val handleTransparency: Float = 0.76f,
    val autoHide: Boolean = true,
    val swipeToReveal: Boolean = true,
    val shortcutOrder: List<SmartToolbarShortcut> = SmartToolbarShortcut.entries,
    val animationIntensity: Float = 0.7f,
    val verticalPositionFraction: Float = 0.5f
)

enum class EasingOption(val displayName: String) {
    FAST_OUT_SLOW_IN("Standard"),
    EMPHASIZED("Emphasized"),
    LINEAR("Linear"),
    SPRING_BOUNCE("Spring")
}

enum class AppSortOrder(val displayName: String) {
    ALPHABETICAL("A–Z"),
    RECENT("Recent"),
    CATEGORY("Category")
}

enum class ContentAlignmentOption(val displayName: String) {
    START("Left"),
    CENTER("Center"),
    END("Right")
}

enum class WallpaperSourceType {
    BUNDLED,
    PROCEDURAL,
    GALLERY_URI
}

@JsonClass(generateAdapter = true)
data class GlobalAppearanceConfig(
    val backgroundColorHex: Long = 0xFF000000L,
    val surfaceColorHex: Long = 0xFF08090BL,
    val materialPreset: MaterialPreset = MaterialPreset.SMOKY_GLASS,
    val glassTransparency: Float = 0.62f,
    val blurIntensity: Float = 0.55f,
    val borderColorHex: Long = 0xFFFFFFFFL,
    val borderAlpha: Float = 0.16f,
    val borderThicknessDp: Float = 1.0f,
    val cornerRadiusDp: Float = 22f,
    val shadowIntensity: Float = 0.45f,
    val reflectionIntensity: Float = 0.35f,
    val overallBrightness: Float = 1.0f,
    val accentColorHex: Long = 0xFFFFFFFFL,
    val primaryTextColorHex: Long = 0xFFFFFFFFL,
    val secondaryTextColorHex: Long = 0xFFA0A0A0L,
    val iconColorHex: Long = 0xFFFFFFFFL,
    val fontFamily: FontFamilyOption = FontFamilyOption.PLUS_JAKARTA,
    val fontSizeScale: Float = 1.0f,
    val fontWeightLevel: Int = 400,
    val letterSpacingSp: Float = 0.15f,
    val componentSpacingDp: Float = 12f,
    val internalPaddingDp: Float = 14f,
    val alignment: ContentAlignmentOption = ContentAlignmentOption.START,
    val agslRefractionEnabled: Boolean = true
)

@JsonClass(generateAdapter = true)
data class ThemeProfile(
    val id: String,
    val name: String,
    val isBuiltIn: Boolean = false,
    val appearance: GlobalAppearanceConfig
)

@JsonClass(generateAdapter = true)
data class HomeScreenConfig(
    val pageCount: Int = 3,
    val gridColumns: Int = 4,
    val gridRows: Int = 5,
    val iconSizeDp: Float = 54f,
    val iconShape: IconShapeOption = IconShapeOption.SQUIRCLE,
    val iconSpacingDp: Float = 12f,
    val showAppLabels: Boolean = true,
    val labelSizeSp: Float = 11.5f,
    val labelColorHex: Long = 0xFFFFFFFFL,
    val dockHeightDp: Float = 76f,
    val dockTransparency: Float = 0.58f,
    val dockBlur: Float = 0.6f,
    val dockCornerRadiusDp: Float = 26f,
    val dockIconCount: Int = 4,
    val showSearchBar: Boolean = true,
    val showPageIndicators: Boolean = true,
    val wallpaperScale: Float = 1.0f,
    val homeMarginHorizontalDp: Float = 18f,
    val homeMarginVerticalDp: Float = 12f,
    val dockPackages: List<String> = emptyList()
)

@JsonClass(generateAdapter = true)
data class WidgetStyleConfig(
    val useGlobalAppearance: Boolean = true,
    val materialPreset: MaterialPreset = MaterialPreset.SMOKY_GLASS,
    val designStyle: WidgetDesignStyle = WidgetDesignStyle.LIQUID_GLASS,
    val layoutVariant: Int = 0, // 0 = Standard, 1 = Compact, 2 = Editorial Split
    val backgroundColorHex: Long = 0xFF08090BL,
    val transparency: Float = 0.58f,
    val blurIntensity: Float = 0.5f,
    val borderColorHex: Long = 0xFFFFFFFFL,
    val borderAlpha: Float = 0.16f,
    val borderThicknessDp: Float = 1.0f,
    val cornerRadiusDp: Float = 22f,
    val shadowIntensity: Float = 0.4f,
    val reflectionIntensity: Float = 0.35f,
    val fontFamily: FontFamilyOption = FontFamilyOption.PLUS_JAKARTA,
    val textSizeScale: Float = 1.0f,
    val fontWeightLevel: Int = 400,
    val letterSpacingSp: Float = 0.0f,
    val iconChoice: WidgetIconChoice = WidgetIconChoice.AUTO,
    val iconSizeDp: Float = 22f,
    val paddingDp: Float = 14f,
    val itemSpacingDp: Float = 6f,
    val alignment: ContentAlignmentOption = ContentAlignmentOption.START,
    val primaryColorHex: Long = 0xFFFFFFFFL,
    val secondaryColorHex: Long = 0xFFA0A0A0L,
    val accentColorHex: Long = 0xFFE8E8E8L,
    val showTitle: Boolean = true,
    val showSubtitle: Boolean = true,
    val showBorder: Boolean = true,
    val showIcon: Boolean = true,
    val showSeconds: Boolean = false
)

@JsonClass(generateAdapter = true)
data class PlacedWidget(
    val id: String,
    val type: WidgetType,
    val pageIndex: Int = 0,
    val gridCol: Int = 0,
    val gridRow: Int = 0,
    val colSpan: Int = 4,
    val rowSpan: Int = 2,
    val customTitle: String = "",
    val customNote: String = "Keep focus on what matters.",
    val todoItems: List<String> = listOf("Review design tokens", "Check system telemetry", "Refine focus block"),
    val completedTodoIndices: List<Int> = emptyList(),
    val goalItems: List<String> = listOf("Deep work 90m", "Zero distraction check", "Evening review"),
    val completedGoalIndices: List<Int> = listOf(0),
    val reminderItems: List<String> = listOf("09:30 Design sync", "14:00 System audit", "19:00 Walk"),
    val countdownLabel: String = "Launch Day",
    val countdownDays: Int = 7,
    val worldCity: String = "Tokyo",
    val worldOffsetHours: Int = 9,
    val photoUris: List<String> = emptyList(),
    val activePhotoIndex: Int = 0,
    val quoteIndex: Int = 0,
    val shortcutPackages: List<String> = emptyList(),
    val appWidgetId: Int = -1,
    val style: WidgetStyleConfig = WidgetStyleConfig(),
    val habitItems: List<String> = listOf("Morning Walk", "Deep Focus 90m", "Hydrate 2.5L"),
    val completedHabitIndices: List<Int> = listOf(0)
)

@JsonClass(generateAdapter = true)
data class PreviousWallpaperSnapshot(
    val selectedId: String = "foggy_forest",
    val sourceType: WallpaperSourceType = WallpaperSourceType.BUNDLED,
    val galleryUri: String? = null,
    val scale: Float = 1.04f,
    val offsetX: Float = 0f,
    val offsetY: Float = 0f,
    val blurAmount: Float = 0f,
    val darkening: Float = 0.16f,
    val contrast: Float = 1.05f,
    val brightness: Float = 0.96f
)

@JsonClass(generateAdapter = true)
data class WallpaperConfig(
    val selectedId: String = "foggy_forest",
    val sourceType: WallpaperSourceType = WallpaperSourceType.BUNDLED,
    val galleryUri: String? = null,
    val scale: Float = 1.04f,
    val offsetX: Float = 0f,
    val offsetY: Float = 0f,
    val blurAmount: Float = 0f,
    val darkening: Float = 0.16f,
    val contrast: Float = 1.05f,
    val brightness: Float = 0.96f,
    val activeCategory: String = "All",
    val dimmingEnabled: Boolean = false,
    val previous: PreviousWallpaperSnapshot? = null
)

@JsonClass(generateAdapter = true)
data class AppDrawerConfig(
    val columns: Int = 4,
    val iconSizeDp: Float = 52f,
    val showLabels: Boolean = true,
    val sortOrder: AppSortOrder = AppSortOrder.ALPHABETICAL,
    val hiddenPackages: List<String> = emptyList(),
    val favoritePackages: List<String> = emptyList(),
    val recentPackages: List<String> = emptyList(),
    val pinnedHomePackages: List<String> = emptyList(),
    val iconShape: IconShapeOption = IconShapeOption.SQUIRCLE,
    val monochromeTint: Boolean = false,
    val selectedIconPackPackage: String? = null
)

enum class GestureAction(val displayName: String) {
    NONE("None"),
    OPEN_APP_DRAWER("Open App Drawer"),
    OPEN_SEARCH("Open Unified Search"),
    OPEN_NOTIFICATIONS("Notification Companion"),
    OPEN_QUICK_SETTINGS("Quick Settings Companion"),
    OPEN_LOCK_PREVIEW("Lock Screen Preview"),
    OPEN_CUSTOMIZATION_CENTER("Customization Center"),
    OPEN_WALLPAPER_STUDIO("Wallpaper Studio"),
    OPEN_MUSIC_PLAYER("Music Player"),
    OPEN_PHONE("Phone & Dialer"),
    OPEN_UTILITIES("Utilities Hub"),
    TOGGLE_FLASHLIGHT("Toggle Flashlight"),
    LAUNCH_APP("Launch Selected App")
}

@JsonClass(generateAdapter = true)
data class GestureConfig(
    val swipeUp: GestureAction = GestureAction.OPEN_APP_DRAWER,
    val swipeDown: GestureAction = GestureAction.OPEN_NOTIFICATIONS,
    val doubleTap: GestureAction = GestureAction.OPEN_LOCK_PREVIEW,
    val longPress: GestureAction = GestureAction.OPEN_CUSTOMIZATION_CENTER,
    val singleTap: GestureAction = GestureAction.NONE,
    val twoFingerTap: GestureAction = GestureAction.OPEN_QUICK_SETTINGS,
    val gestureTargetPackage: String? = null
)

@JsonClass(generateAdapter = true)
data class NotificationPanelConfig(
    val blurIntensity: Float = 0.72f,
    val transparency: Float = 0.65f,
    val cardStyle: MaterialPreset = MaterialPreset.SMOKY_GLASS,
    val borderThicknessDp: Float = 1.0f,
    val cornerRadiusDp: Float = 20f,
    val cardSpacingDp: Float = 10f,
    val iconSizeDp: Float = 20f,
    val textSizeScale: Float = 1.0f,
    val animationSpeed: Float = 1.0f
)

@JsonClass(generateAdapter = true)
data class QuickSettingsConfig(
    val tileShape: IconShapeOption = IconShapeOption.CIRCLE,
    val tileSizeDp: Float = 60f,
    val tileSpacingDp: Float = 14f,
    val materialPreset: MaterialPreset = MaterialPreset.SMOKY_GLASS,
    val transparency: Float = 0.64f,
    val borderThicknessDp: Float = 1.0f,
    val iconSizeDp: Float = 24f,
    val showLabels: Boolean = true,
    val sliderCornerRadiusDp: Float = 24f,
    val animationSpeed: Float = 1.0f
)

@JsonClass(generateAdapter = true)
data class LockScreenConfig(
    val clockStyle: WidgetType = WidgetType.CLOCK_DIGITAL,
    val clockPositionY: Float = 0.16f,
    val clockSizeSp: Float = 72f,
    val fontFamily: FontFamilyOption = FontFamilyOption.PLUS_JAKARTA,
    val clockColorHex: Long = 0xFFFFFFFFL,
    val blurIntensity: Float = 0.08f,
    val showWeatherBadge: Boolean = true,
    val showNotificationPill: Boolean = true,
    val leftShortcut: String = "Flashlight",
    val rightShortcut: String = "Camera",
    val animationSpeed: Float = 1.0f
)

@JsonClass(generateAdapter = true)
data class MusicPlayerConfig(
    val showVisualizer: Boolean = true,
    val visualizerBarCount: Int = 28,
    val albumArtRadiusDp: Float = 24f,
    val compactMiniMode: Boolean = false
)

@JsonClass(generateAdapter = true)
data class AnimationStudioConfig(
    val style: AnimationStyle = AnimationStyle.SMOOTH,
    val durationMs: Int = 320,
    val speedMultiplier: Float = 1.0f,
    val easing: EasingOption = EasingOption.EMPHASIZED,
    val springStiffness: Float = 420f,
    val springDamping: Float = 0.82f,
    val blurDuringTransition: Boolean = true,
    val scaleAmount: Float = 0.94f,
    val fadeEnabled: Boolean = true,
    val slideEnabled: Boolean = true,
    val globalAnimationsEnabled: Boolean = true,
    val appOpenEnabled: Boolean = true,
    val appCloseEnabled: Boolean = true,
    val drawerOpenEnabled: Boolean = true,
    val drawerCloseEnabled: Boolean = true,
    val folderOpenEnabled: Boolean = true,
    val folderCloseEnabled: Boolean = true,
    val searchOpenEnabled: Boolean = true,
    val searchCloseEnabled: Boolean = true,
    val widgetPlacementEnabled: Boolean = true,
    val widgetRemovalEnabled: Boolean = true,
    val pageTransitionEnabled: Boolean = true,
    val themeTransitionEnabled: Boolean = true,
    val panelOpenEnabled: Boolean = true,
    val panelCloseEnabled: Boolean = true
)

@JsonClass(generateAdapter = true)
data class WeatherLocationConfig(
    val configured: Boolean = false,
    val cityName: String = "",
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val useCelsius: Boolean = true
)

@JsonClass(generateAdapter = true)
data class ObsidianLauncherState(
    val activeThemeId: String = "obsidian_original",
    val themes: List<ThemeProfile> = DefaultPresets.builtInThemes,
    val appearance: GlobalAppearanceConfig = DefaultPresets.obsidianOriginalAppearance,
    val homeScreen: HomeScreenConfig = HomeScreenConfig(),
    val widgets: List<PlacedWidget> = DefaultPresets.defaultHomeWidgets,
    val favoriteWidgetTypes: List<WidgetType> = listOf(
        WidgetType.CLOCK_EDITORIAL,
        WidgetType.WEATHER_DASHBOARD,
        WidgetType.BATT_CIRCULAR,
        WidgetType.MUSIC_FULL
    ),
    val recentWidgetTypes: List<WidgetType> = listOf(
        WidgetType.CLOCK_TRANSPARENT,
        WidgetType.WEATHER_CURRENT,
        WidgetType.MUSIC_GLASS
    ),
    val wallpaper: WallpaperConfig = WallpaperConfig(),
    val appDrawer: AppDrawerConfig = AppDrawerConfig(),
    val notificationPanel: NotificationPanelConfig = NotificationPanelConfig(),
    val quickSettings: QuickSettingsConfig = QuickSettingsConfig(),
    val lockScreen: LockScreenConfig = LockScreenConfig(),
    val musicPlayer: MusicPlayerConfig = MusicPlayerConfig(),
    val animationStudio: AnimationStudioConfig = AnimationStudioConfig(),
    val smartFloatingToolbar: SmartFloatingToolbarConfig = SmartFloatingToolbarConfig(),
    val weatherLocation: WeatherLocationConfig = WeatherLocationConfig(),
    val gestures: GestureConfig = GestureConfig(),
    val themeMode: ThemeMode = ThemeMode.OBSIDIAN_LIQUID,
    val iosToneDark: Boolean = true,
    val dynamicIslandEnabled: Boolean = true,
    val customMix: CustomMixConfig = CustomMixConfig(),
    val glassMaterials: GlassMaterialStudioConfig = GlassMaterialStudioConfig(),
    val typographyRoles: TypographyRoleConfig = TypographyRoleConfig(),
    val controlCenter: ControlCenterConfig = ControlCenterConfig(),
    val appDrawerLayoutMode: DrawerLayoutMode = DrawerLayoutMode.GRID,
    val refreshRate: RefreshRateConfig = RefreshRateConfig(),
    val notificationHistoryEnabled: Boolean = true
)

object DefaultPresets {
    val obsidianOriginalAppearance = GlobalAppearanceConfig(
        backgroundColorHex = 0xFF000000L,
        surfaceColorHex = 0xFF08090BL,
        materialPreset = MaterialPreset.SMOKY_GLASS,
        glassTransparency = 0.62f,
        blurIntensity = 0.55f,
        borderColorHex = 0xFFFFFFFFL,
        borderAlpha = 0.16f,
        borderThicknessDp = 1.0f,
        cornerRadiusDp = 22f,
        shadowIntensity = 0.45f,
        reflectionIntensity = 0.35f,
        overallBrightness = 1.0f,
        accentColorHex = 0xFFFFFFFFL,
        primaryTextColorHex = 0xFFFFFFFFL,
        secondaryTextColorHex = 0xFFA0A0A0L,
        iconColorHex = 0xFFFFFFFFL,
        fontFamily = FontFamilyOption.PLUS_JAKARTA
    )

    val pureAmoledAppearance = obsidianOriginalAppearance.copy(
        backgroundColorHex = 0xFF000000L,
        surfaceColorHex = 0xFF08090BL,
        materialPreset = MaterialPreset.MATTE_BLACK,
        glassTransparency = 0.92f,
        blurIntensity = 0.20f,
        borderAlpha = 0.14f,
        accentColorHex = 0xFFE8E8E8L
    )

    val charcoalGlassAppearance = obsidianOriginalAppearance.copy(
        backgroundColorHex = 0xFF08090BL,
        surfaceColorHex = 0xFF101113L,
        materialPreset = MaterialPreset.FROSTED_GLASS,
        glassTransparency = 0.54f,
        blurIntensity = 0.78f,
        borderAlpha = 0.18f,
        accentColorHex = 0xFFE0E0E0L
    )

    val titaniumSilverAppearance = obsidianOriginalAppearance.copy(
        backgroundColorHex = 0xFF08090BL,
        surfaceColorHex = 0xFF101113L,
        materialPreset = MaterialPreset.TITANIUM,
        glassTransparency = 0.48f,
        blurIntensity = 0.62f,
        borderColorHex = 0xFFFFFFFFL,
        borderAlpha = 0.25f,
        accentColorHex = 0xFFFFFFFFL
    )

    val monochromeAppearance = obsidianOriginalAppearance.copy(
        backgroundColorHex = 0xFF000000L,
        surfaceColorHex = 0xFF101113L,
        materialPreset = MaterialPreset.DARK_CRYSTAL,
        glassTransparency = 0.66f,
        borderColorHex = 0xFFFFFFFFL,
        borderAlpha = 0.20f,
        accentColorHex = 0xFFFFFFFFL
    )

    val builtInThemes: List<ThemeProfile> = listOf(
        ThemeProfile("obsidian_original", "Original Obsidian", isBuiltIn = true, appearance = obsidianOriginalAppearance),
        ThemeProfile("pure_amoled", "Obsidian Solid", isBuiltIn = true, appearance = pureAmoledAppearance),
        ThemeProfile("charcoal_glass", "Obsidian Frost", isBuiltIn = true, appearance = charcoalGlassAppearance),
        ThemeProfile("titanium_silver", "Obsidian Crystal", isBuiltIn = true, appearance = titaniumSilverAppearance),
        ThemeProfile("monochrome", "Obsidian Clear", isBuiltIn = true, appearance = monochromeAppearance)
    )

    val defaultHomeWidgets: List<PlacedWidget> = listOf(
        PlacedWidget(
            id = "w_clock_hero",
            type = WidgetType.CLOCK_TRANSPARENT,
            pageIndex = 0,
            gridCol = 0,
            gridRow = 0,
            colSpan = 4,
            rowSpan = 2
        ),
        PlacedWidget(
            id = "w_weather_compact",
            type = WidgetType.WEATHER_CURRENT,
            pageIndex = 0,
            gridCol = 0,
            gridRow = 2,
            colSpan = 4,
            rowSpan = 1
        ),
        PlacedWidget(
            id = "w_music_glass",
            type = WidgetType.MUSIC_GLASS,
            pageIndex = 0,
            gridCol = 0,
            gridRow = 3,
            colSpan = 4,
            rowSpan = 1
        ),
        PlacedWidget(
            id = "w_batt_ring",
            type = WidgetType.BATT_CIRCULAR,
            pageIndex = 1,
            gridCol = 0,
            gridRow = 0,
            colSpan = 2,
            rowSpan = 2
        ),
        PlacedWidget(
            id = "w_sys_dashboard",
            type = WidgetType.SYS_STORAGE,
            pageIndex = 1,
            gridCol = 2,
            gridRow = 0,
            colSpan = 2,
            rowSpan = 1
        ),
        PlacedWidget(
            id = "w_prod_focus",
            type = WidgetType.PROD_FOCUS_TIMER,
            pageIndex = 1,
            gridCol = 0,
            gridRow = 2,
            colSpan = 4,
            rowSpan = 2
        )
    )

    fun presetDefaults(preset: MaterialPreset): Triple<Float, Float, Float> {
        return when (preset) {
            MaterialPreset.SMOKY_GLASS -> Triple(0.62f, 0.55f, 0.16f)
            MaterialPreset.FROSTED_GLASS -> Triple(0.52f, 0.85f, 0.22f)
            MaterialPreset.CLEAR_GLASS -> Triple(0.24f, 0.35f, 0.28f)
            MaterialPreset.DARK_CRYSTAL -> Triple(0.74f, 0.45f, 0.20f)
            MaterialPreset.MATTE_BLACK -> Triple(0.92f, 0.10f, 0.12f)
            MaterialPreset.TITANIUM -> Triple(0.70f, 0.50f, 0.30f)
            MaterialPreset.SILVER_GLASS -> Triple(0.46f, 0.65f, 0.34f)
            MaterialPreset.REFLECTIVE_GLASS -> Triple(0.42f, 0.60f, 0.38f)
            MaterialPreset.SOFT_TRANSLUCENT -> Triple(0.36f, 0.72f, 0.14f)
            MaterialPreset.MINIMAL_TRANSPARENT -> Triple(0.14f, 0.18f, 0.10f)
        }
    }
}

enum class WidgetPackPreset(
    val displayName: String,
    val tagline: String,
    val widgets: List<WidgetType>
) {
    OBSIDIAN_LUXURY(
        displayName = "Obsidian Luxury",
        tagline = "Smoky glass & warm bronze",
        widgets = listOf(WidgetType.CLOCK_EDITORIAL, WidgetType.WEATHER_GLASS, WidgetType.MUSIC_FULL, WidgetType.BATT_RING)
    ),
    PURE_AMOLED(
        displayName = "Pure AMOLED",
        tagline = "True 000000 matte depth",
        widgets = listOf(WidgetType.CLOCK_DOT_MATRIX, WidgetType.WEATHER_MINIMAL, WidgetType.BATT_MINIMAL, WidgetType.SYS_DASHBOARD)
    ),
    TITANIUM(
        displayName = "Titanium",
        tagline = "Brushed metallic borders",
        widgets = listOf(WidgetType.CLOCK_CHRONOGRAPH, WidgetType.WEATHER_DASHBOARD, WidgetType.BATT_SEGMENTED, WidgetType.SYS_RAM)
    ),
    BRONZE_NIGHT(
        displayName = "Bronze Night",
        tagline = "Amber crystal highlights",
        widgets = listOf(WidgetType.CLOCK_SPLIT, WidgetType.WEATHER_SUNRISE, WidgetType.PROD_FOCUS_TIMER, WidgetType.PERSONAL_QUOTES)
    ),
    CRYSTAL_GLASS(
        displayName = "Crystal Glass",
        tagline = "High-clarity light edges",
        widgets = listOf(WidgetType.CLOCK_LIQUID_GLASS, WidgetType.WEATHER_AIR_QUALITY, WidgetType.BATT_CIRCULAR, WidgetType.MUSIC_TRANSPARENT)
    ),
    CINEMATIC_FOREST(
        displayName = "Cinematic Forest",
        tagline = "Atmospheric misty glass",
        widgets = listOf(WidgetType.CLOCK_CINEMATIC, WidgetType.WEATHER_MAP, WidgetType.PERSONAL_PHOTO_FRAME, WidgetType.MUSIC_ALBUM_ART)
    ),
    MOONLIGHT(
        displayName = "Moonlight",
        tagline = "Lunar silver & night sky",
        widgets = listOf(WidgetType.CLOCK_ANALOG, WidgetType.WEATHER_MOON_PHASE, WidgetType.MUSIC_WAVEFORM, WidgetType.PROD_CALENDAR)
    ),
    MINIMAL_MONOCHROME(
        displayName = "Minimal Monochrome",
        tagline = "Zero noise editorial white",
        widgets = listOf(WidgetType.CLOCK_MINIMAL, WidgetType.WEATHER_MINIMAL, WidgetType.MUSIC_MINIMAL, WidgetType.SYS_UPTIME)
    ),
    MUSIC_LOVER(
        displayName = "Music Lover",
        tagline = "Album art, waveforms & audio",
        widgets = listOf(WidgetType.MUSIC_ALBUM_ART, WidgetType.MUSIC_FULL, WidgetType.MUSIC_WAVEFORM, WidgetType.MUSIC_VISUALIZER)
    ),
    PRODUCTIVITY(
        displayName = "Productivity",
        tagline = "Calendar, goals & deep work",
        widgets = listOf(WidgetType.PROD_MONTHLY_CALENDAR, WidgetType.PROD_TODO, WidgetType.PROD_FOCUS_TIMER, WidgetType.PROD_DAILY_GOALS)
    ),
    IOS_INSPIRED_GLASS(
        displayName = "iOS Inspired Glass",
        tagline = "26dp frosted curved cards",
        widgets = listOf(WidgetType.CLOCK_WEATHER, WidgetType.WEATHER_HOURLY, WidgetType.BATT_CIRCULAR, WidgetType.PERSONAL_SHORTCUTS)
    ),
    EDITORIAL_CLOCKS(
        displayName = "Editorial Clock Collection",
        tagline = "High-fashion typography dials",
        widgets = listOf(WidgetType.CLOCK_EDITORIAL, WidgetType.CLOCK_TRANSPARENT, WidgetType.CLOCK_FLIP, WidgetType.CLOCK_VERTICAL)
    );

    fun toWidgetStyle(): WidgetStyleConfig = when (this) {
        OBSIDIAN_LUXURY -> WidgetStyleConfig(
            useGlobalAppearance = false,
            materialPreset = MaterialPreset.SMOKY_GLASS,
            designStyle = WidgetDesignStyle.PREMIUM_LUXURY,
            backgroundColorHex = 0xFF08090BL,
            transparency = 0.62f,
            cornerRadiusDp = 22f,
            accentColorHex = 0xFFFFFFFFL
        )
        PURE_AMOLED -> WidgetStyleConfig(
            useGlobalAppearance = false,
            materialPreset = MaterialPreset.MATTE_BLACK,
            designStyle = WidgetDesignStyle.AMOLED,
            backgroundColorHex = 0xFF000000L,
            transparency = 0.94f,
            cornerRadiusDp = 20f,
            accentColorHex = 0xFFE8E8E8L
        )
        TITANIUM -> WidgetStyleConfig(
            useGlobalAppearance = false,
            materialPreset = MaterialPreset.TITANIUM,
            designStyle = WidgetDesignStyle.MONOCHROME,
            backgroundColorHex = 0xFF101113L,
            transparency = 0.56f,
            borderColorHex = 0xFFFFFFFFL,
            borderAlpha = 0.25f,
            cornerRadiusDp = 20f,
            accentColorHex = 0xFFE8E8E8L
        )
        BRONZE_NIGHT -> WidgetStyleConfig(
            useGlobalAppearance = false,
            materialPreset = MaterialPreset.DARK_CRYSTAL,
            designStyle = WidgetDesignStyle.PREMIUM_LUXURY,
            backgroundColorHex = 0xFF08090BL,
            transparency = 0.72f,
            borderColorHex = 0xFFFFFFFFL,
            borderAlpha = 0.22f,
            cornerRadiusDp = 22f,
            accentColorHex = 0xFFD8D8D8L
        )
        CRYSTAL_GLASS -> WidgetStyleConfig(
            useGlobalAppearance = false,
            materialPreset = MaterialPreset.CLEAR_GLASS,
            designStyle = WidgetDesignStyle.LIQUID_GLASS,
            backgroundColorHex = 0xFF08090BL,
            transparency = 0.28f,
            borderAlpha = 0.25f,
            cornerRadiusDp = 24f,
            accentColorHex = 0xFFFFFFFFL
        )
        CINEMATIC_FOREST -> WidgetStyleConfig(
            useGlobalAppearance = false,
            materialPreset = MaterialPreset.SOFT_TRANSLUCENT,
            designStyle = WidgetDesignStyle.CINEMATIC,
            backgroundColorHex = 0xFF08090BL,
            transparency = 0.44f,
            cornerRadiusDp = 24f,
            accentColorHex = 0xFFD0D0D0L
        )
        MOONLIGHT -> WidgetStyleConfig(
            useGlobalAppearance = false,
            materialPreset = MaterialPreset.SILVER_GLASS,
            designStyle = WidgetDesignStyle.CINEMATIC,
            backgroundColorHex = 0xFF101113L,
            transparency = 0.48f,
            borderColorHex = 0xFFFFFFFFL,
            borderAlpha = 0.25f,
            cornerRadiusDp = 24f,
            accentColorHex = 0xFFFFFFFFL
        )
        MINIMAL_MONOCHROME -> WidgetStyleConfig(
            useGlobalAppearance = false,
            materialPreset = MaterialPreset.MINIMAL_TRANSPARENT,
            designStyle = WidgetDesignStyle.MONOCHROME,
            backgroundColorHex = 0xFF08090BL,
            transparency = 0.22f,
            borderAlpha = 0.16f,
            cornerRadiusDp = 18f,
            accentColorHex = 0xFFFFFFFFL
        )
        MUSIC_LOVER -> WidgetStyleConfig(
            useGlobalAppearance = false,
            materialPreset = MaterialPreset.REFLECTIVE_GLASS,
            designStyle = WidgetDesignStyle.CINEMATIC,
            backgroundColorHex = 0xFF101113L,
            transparency = 0.54f,
            cornerRadiusDp = 24f,
            accentColorHex = 0xFFE8E8E8L
        )
        PRODUCTIVITY -> WidgetStyleConfig(
            useGlobalAppearance = false,
            materialPreset = MaterialPreset.SMOKY_GLASS,
            designStyle = WidgetDesignStyle.EDITORIAL,
            backgroundColorHex = 0xFF08090BL,
            transparency = 0.72f,
            cornerRadiusDp = 18f,
            fontFamily = FontFamilyOption.JETBRAINS_MONO,
            accentColorHex = 0xFFFFFFFFL
        )
        IOS_INSPIRED_GLASS -> WidgetStyleConfig(
            useGlobalAppearance = false,
            materialPreset = MaterialPreset.FROSTED_GLASS,
            designStyle = WidgetDesignStyle.LIQUID_GLASS,
            backgroundColorHex = 0xFF101113L,
            transparency = 0.46f,
            blurIntensity = 0.85f,
            cornerRadiusDp = 26f,
            accentColorHex = 0xFFFFFFFFL
        )
        EDITORIAL_CLOCKS -> WidgetStyleConfig(
            useGlobalAppearance = false,
            materialPreset = MaterialPreset.CLEAR_GLASS,
            designStyle = WidgetDesignStyle.EDITORIAL,
            backgroundColorHex = 0xFF08090BL,
            transparency = 0.34f,
            cornerRadiusDp = 20f,
            fontFamily = FontFamilyOption.SPACE_GROTESK,
            accentColorHex = 0xFFFFFFFFL
        )
    }
}
