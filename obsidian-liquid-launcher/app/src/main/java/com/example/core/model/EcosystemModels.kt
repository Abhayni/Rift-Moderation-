package com.example.core.model

import com.squareup.moshi.JsonClass

enum class ThemeMode(val displayName: String, val tagline: String) {
    OBSIDIAN_LIQUID("Obsidian Liquid", "Matte AMOLED black & smoky warm-bronze glass"),
    IOS_INSPIRED("iOS Inspired", "Liquid Glass & Dynamic Island capsule"),
    CUSTOM_MIX("Custom Mix", "Mix Obsidian & iOS styling per component")
}

enum class DomainThemeChoice(val displayName: String) {
    OBSIDIAN_LIQUID("Obsidian Liquid"),
    IOS_DARK("iOS Dark Glass"),
    IOS_LIGHT("iOS Light Glass")
}

enum class ThemeDomain(val displayName: String) {
    HOME("Home & Dock"),
    WIDGETS("Widgets"),
    CONTROL_CENTER("Control Center"),
    NOTIFICATIONS("Notifications"),
    LOCK_SCREEN("Lock Screen"),
    PHONE_UI("Phone & Calling"),
    APP_DRAWER("App Drawer"),
    ICONS_AND_FONTS("Icons & Typography")
}

@JsonClass(generateAdapter = true)
data class CustomMixConfig(
    val home: DomainThemeChoice = DomainThemeChoice.OBSIDIAN_LIQUID,
    val widgets: DomainThemeChoice = DomainThemeChoice.OBSIDIAN_LIQUID,
    val controlCenter: DomainThemeChoice = DomainThemeChoice.IOS_DARK,
    val notifications: DomainThemeChoice = DomainThemeChoice.IOS_DARK,
    val lockScreen: DomainThemeChoice = DomainThemeChoice.IOS_DARK,
    val phoneUi: DomainThemeChoice = DomainThemeChoice.IOS_DARK,
    val appDrawer: DomainThemeChoice = DomainThemeChoice.OBSIDIAN_LIQUID,
    val iconsAndFonts: DomainThemeChoice = DomainThemeChoice.OBSIDIAN_LIQUID
)

enum class GlassTargetSurface(val displayName: String) {
    WIDGETS("Widgets"),
    DOCK("Dock"),
    SEARCH("Search Bar"),
    BUTTONS("Buttons & Pills"),
    PANELS("Studio Panels"),
    NOTIFICATIONS("Notification Cards"),
    CONTROL_CENTER("Control Center Tiles"),
    DIALOGS("Dialogs & Sheets")
}

@JsonClass(generateAdapter = true)
data class GlassSurfaceStyle(
    val useGlobal: Boolean = true,
    val preset: MaterialPreset = MaterialPreset.SMOKY_GLASS,
    val transparency: Float = 0.62f,
    val blurIntensity: Float = 0.55f,
    val borderAlpha: Float = 0.16f,
    val cornerRadiusDp: Float = 22f,
    val reflectionIntensity: Float = 0.35f,
    val tintHex: Long = 0xFF08090BL
)

@JsonClass(generateAdapter = true)
data class GlassMaterialStudioConfig(
    val widgets: GlassSurfaceStyle = GlassSurfaceStyle(),
    val dock: GlassSurfaceStyle = GlassSurfaceStyle(cornerRadiusDp = 28f),
    val search: GlassSurfaceStyle = GlassSurfaceStyle(cornerRadiusDp = 50f),
    val buttons: GlassSurfaceStyle = GlassSurfaceStyle(cornerRadiusDp = 50f),
    val panels: GlassSurfaceStyle = GlassSurfaceStyle(cornerRadiusDp = 24f),
    val notifications: GlassSurfaceStyle = GlassSurfaceStyle(cornerRadiusDp = 22f),
    val controlCenter: GlassSurfaceStyle = GlassSurfaceStyle(cornerRadiusDp = 24f),
    val dialogs: GlassSurfaceStyle = GlassSurfaceStyle(transparency = 0.90f, cornerRadiusDp = 26f)
) {
    fun styleFor(target: GlassTargetSurface): GlassSurfaceStyle = when (target) {
        GlassTargetSurface.WIDGETS -> widgets
        GlassTargetSurface.DOCK -> dock
        GlassTargetSurface.SEARCH -> search
        GlassTargetSurface.BUTTONS -> buttons
        GlassTargetSurface.PANELS -> panels
        GlassTargetSurface.NOTIFICATIONS -> notifications
        GlassTargetSurface.CONTROL_CENTER -> controlCenter
        GlassTargetSurface.DIALOGS -> dialogs
    }

    fun updateFor(target: GlassTargetSurface, next: GlassSurfaceStyle): GlassMaterialStudioConfig = when (target) {
        GlassTargetSurface.WIDGETS -> copy(widgets = next)
        GlassTargetSurface.DOCK -> copy(dock = next)
        GlassTargetSurface.SEARCH -> copy(search = next)
        GlassTargetSurface.BUTTONS -> copy(buttons = next)
        GlassTargetSurface.PANELS -> copy(panels = next)
        GlassTargetSurface.NOTIFICATIONS -> copy(notifications = next)
        GlassTargetSurface.CONTROL_CENTER -> copy(controlCenter = next)
        GlassTargetSurface.DIALOGS -> copy(dialogs = next)
    }
}

enum class IconAppearanceMode(val displayName: String) {
    DEFAULT("Default"),
    DARK("Dark Mode"),
    CLEAR("Clear Glass"),
    TINTED("Tinted"),
    MONOCHROME("Monochrome")
}

@JsonClass(generateAdapter = true)
data class TypographyRoleConfig(
    val clockFont: FontFamilyOption = FontFamilyOption.PLUS_JAKARTA,
    val appLabelFont: FontFamilyOption = FontFamilyOption.INTER,
    val widgetFont: FontFamilyOption = FontFamilyOption.PLUS_JAKARTA,
    val systemUiFont: FontFamilyOption = FontFamilyOption.PLUS_JAKARTA,
    val iconAppearance: IconAppearanceMode = IconAppearanceMode.DEFAULT,
    val iconTintHex: Long = 0xFFFFFFFFL
)

enum class DrawerLayoutMode(val displayName: String) {
    GRID("App Grid"),
    APP_LIBRARY("App Library")
}

enum class ControlCenterTileType(val displayName: String, val isSystemPanelFallback: Boolean) {
    WIFI("Wi-Fi", true),
    BLUETOOTH("Bluetooth", true),
    MOBILE_DATA("Mobile Data", true),
    AIRPLANE("Airplane", true),
    FLASHLIGHT("Flashlight", false),
    LOCATION("Location", true),
    AUTO_ROTATE("Auto-Rotate", false),
    DND("Do Not Disturb", false),
    BATTERY_SAVER("Battery Saver", true),
    DARK_MODE("Dark Mode", true),
    HOTSPOT("Hotspot", true),
    SCREEN_RECORD("Screen Rec", true),
    CALCULATOR("Calculator", false),
    CAMERA("Camera", false),
    TIMER("Timer", false),
    FOCUS("Focus Mode", false),
    MUSIC("Music", false),
    NETWORK_INFO("Network Info", false)
}

@JsonClass(generateAdapter = true)
data class ControlCenterTileSpec(
    val type: ControlCenterTileType,
    val enabled: Boolean = true,
    val wideSpan: Boolean = false
)

@JsonClass(generateAdapter = true)
data class ControlCenterConfig(
    val tiles: List<ControlCenterTileSpec> = defaultTiles(),
    val showMediaCluster: Boolean = true,
    val showBrightnessSlider: Boolean = true,
    val showVolumeSlider: Boolean = true,
    val useIosGroupedLayout: Boolean = false
) {
    companion object {
        fun defaultTiles(): List<ControlCenterTileSpec> = listOf(
            ControlCenterTileSpec(ControlCenterTileType.WIFI, true, false),
            ControlCenterTileSpec(ControlCenterTileType.MOBILE_DATA, true, false),
            ControlCenterTileSpec(ControlCenterTileType.BLUETOOTH, true, false),
            ControlCenterTileSpec(ControlCenterTileType.AIRPLANE, true, false),
            ControlCenterTileSpec(ControlCenterTileType.FLASHLIGHT, true, false),
            ControlCenterTileSpec(ControlCenterTileType.DND, true, false),
            ControlCenterTileSpec(ControlCenterTileType.AUTO_ROTATE, true, false),
            ControlCenterTileSpec(ControlCenterTileType.LOCATION, true, false),
            ControlCenterTileSpec(ControlCenterTileType.BATTERY_SAVER, true, false),
            ControlCenterTileSpec(ControlCenterTileType.DARK_MODE, true, false),
            ControlCenterTileSpec(ControlCenterTileType.HOTSPOT, true, false),
            ControlCenterTileSpec(ControlCenterTileType.SCREEN_RECORD, true, false),
            ControlCenterTileSpec(ControlCenterTileType.CALCULATOR, true, false),
            ControlCenterTileSpec(ControlCenterTileType.CAMERA, true, false),
            ControlCenterTileSpec(ControlCenterTileType.TIMER, true, false),
            ControlCenterTileSpec(ControlCenterTileType.FOCUS, true, false),
            ControlCenterTileSpec(ControlCenterTileType.MUSIC, true, false),
            ControlCenterTileSpec(ControlCenterTileType.NETWORK_INFO, true, false)
        )
    }
}

enum class PerformanceProfile(val displayName: String, val tagline: String, val preferredHzHint: Int) {
    PERFORMANCE("Performance", "Max hardware Hz & instant spring curves", 120),
    SMOOTH("Smooth", "Balanced 120Hz fluid glass & animations", 120),
    BATTERY_FRIENDLY("Battery-Friendly", "Adaptive frame pacing up to 90Hz", 90),
    LOW_POWER("Low Power", "60Hz cap & reduced live background ticks", 60)
}

@JsonClass(generateAdapter = true)
data class RefreshRateConfig(
    val selectedDisplayModeId: Int? = null,
    val requestedHz: Int = 120,
    val performanceProfile: PerformanceProfile = PerformanceProfile.SMOOTH,
    val showFpsDiagnosticsBar: Boolean = false
)

enum class BackupSection(val displayName: String) {
    THEMES_AND_GLASS("Themes, Fonts & Glass Materials"),
    HOME_AND_WIDGETS("Home Grid, Dock & Widgets"),
    CONTROL_CENTER_AND_NOTIFS("Control Center & Notifications"),
    WALLPAPER("Wallpaper Settings"),
    ANIMATIONS_AND_GESTURES("Animations, Gestures & Display")
}

object EcosystemThemeTokens {
    val iosDarkAppearance = GlobalAppearanceConfig(
        backgroundColorHex = 0xFF000000L,
        surfaceColorHex = 0xFF08090BL,
        materialPreset = MaterialPreset.FROSTED_GLASS,
        glassTransparency = 0.44f,
        blurIntensity = 0.88f,
        borderColorHex = 0xFFFFFFFFL,
        borderAlpha = 0.25f,
        borderThicknessDp = 0.9f,
        cornerRadiusDp = 28f,
        shadowIntensity = 0.38f,
        reflectionIntensity = 0.62f,
        overallBrightness = 1.0f,
        accentColorHex = 0xFFFFFFFFL,
        primaryTextColorHex = 0xFFFFFFFFL,
        secondaryTextColorHex = 0xFFA0A0A0L,
        iconColorHex = 0xFFFFFFFFL,
        fontFamily = FontFamilyOption.ROUNDED_SANS,
        agslRefractionEnabled = true
    )

    val iosLightAppearance = GlobalAppearanceConfig(
        backgroundColorHex = 0xFF08090BL,
        surfaceColorHex = 0xFF101113L,
        materialPreset = MaterialPreset.CLEAR_GLASS,
        glassTransparency = 0.48f,
        blurIntensity = 0.85f,
        borderColorHex = 0xFFFFFFFFL,
        borderAlpha = 0.25f,
        borderThicknessDp = 1.0f,
        cornerRadiusDp = 28f,
        shadowIntensity = 0.32f,
        reflectionIntensity = 0.70f,
        overallBrightness = 1.0f,
        accentColorHex = 0xFFE8E8E8L,
        primaryTextColorHex = 0xFFFFFFFFL,
        secondaryTextColorHex = 0xFFA0A0A0L,
        iconColorHex = 0xFFFFFFFFL,
        fontFamily = FontFamilyOption.ROUNDED_SANS,
        agslRefractionEnabled = true
    )

    fun resolveAppearanceForDomain(
        state: ObsidianLauncherState,
        domain: ThemeDomain
    ): GlobalAppearanceConfig {
        return when (state.themeMode) {
            ThemeMode.OBSIDIAN_LIQUID -> state.appearance
            ThemeMode.IOS_INSPIRED -> if (state.iosToneDark) iosDarkAppearance else iosLightAppearance
            ThemeMode.CUSTOM_MIX -> {
                val choice = when (domain) {
                    ThemeDomain.HOME -> state.customMix.home
                    ThemeDomain.WIDGETS -> state.customMix.widgets
                    ThemeDomain.CONTROL_CENTER -> state.customMix.controlCenter
                    ThemeDomain.NOTIFICATIONS -> state.customMix.notifications
                    ThemeDomain.LOCK_SCREEN -> state.customMix.lockScreen
                    ThemeDomain.PHONE_UI -> state.customMix.phoneUi
                    ThemeDomain.APP_DRAWER -> state.customMix.appDrawer
                    ThemeDomain.ICONS_AND_FONTS -> state.customMix.iconsAndFonts
                }
                when (choice) {
                    DomainThemeChoice.OBSIDIAN_LIQUID -> state.appearance
                    DomainThemeChoice.IOS_DARK -> iosDarkAppearance
                    DomainThemeChoice.IOS_LIGHT -> iosLightAppearance
                }
            }
        }
    }

    fun isIosStyledDomain(state: ObsidianLauncherState, domain: ThemeDomain): Boolean {
        return when (state.themeMode) {
            ThemeMode.OBSIDIAN_LIQUID -> false
            ThemeMode.IOS_INSPIRED -> true
            ThemeMode.CUSTOM_MIX -> when (domain) {
                ThemeDomain.HOME -> state.customMix.home != DomainThemeChoice.OBSIDIAN_LIQUID
                ThemeDomain.WIDGETS -> state.customMix.widgets != DomainThemeChoice.OBSIDIAN_LIQUID
                ThemeDomain.CONTROL_CENTER -> state.customMix.controlCenter != DomainThemeChoice.OBSIDIAN_LIQUID
                ThemeDomain.NOTIFICATIONS -> state.customMix.notifications != DomainThemeChoice.OBSIDIAN_LIQUID
                ThemeDomain.LOCK_SCREEN -> state.customMix.lockScreen != DomainThemeChoice.OBSIDIAN_LIQUID
                ThemeDomain.PHONE_UI -> state.customMix.phoneUi != DomainThemeChoice.OBSIDIAN_LIQUID
                ThemeDomain.APP_DRAWER -> state.customMix.appDrawer != DomainThemeChoice.OBSIDIAN_LIQUID
                ThemeDomain.ICONS_AND_FONTS -> state.customMix.iconsAndFonts != DomainThemeChoice.OBSIDIAN_LIQUID
            }
        }
    }
}
