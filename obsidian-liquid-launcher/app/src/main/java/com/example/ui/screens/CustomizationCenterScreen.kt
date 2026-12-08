package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Animation
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.FontDownload
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.model.ObsidianLauncherState
import com.example.data.SystemTelemetrySnapshot
import com.example.ui.components.DefaultLauncherStatusCard
import com.example.ui.components.ObsidianGlassSurface
import com.example.ui.components.WallpaperBackdrop
import com.example.ui.theme.toComposeColor
import com.example.ui.theme.toFontFamily

data class CustomizationSectionItem(
    val route: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val testTag: String
)

object CenterRoutes {
    const val HOME = "home"
    const val NOTIFICATIONS = "notifications"
    const val QUICK_SETTINGS = "quick_settings"
    const val LOCK_SCREEN = "lock_screen"
    const val CUSTOMIZATION_CENTER = "customization_center"
    const val WIDGET_STUDIO = "widget_studio"
    const val WALLPAPER_STUDIO = "wallpaper_studio"
    const val APP_DRAWER = "app_drawer"
    const val MUSIC_PLAYER = "music_player"
    const val ANIMATION_STUDIO = "animation_studio"
    const val THEME_STUDIO = "theme_studio"
    const val HOME_STUDIO = "home_studio"
    const val ICON_CUSTOMIZATION = "icon_customization"
    const val APPEARANCE_STUDIO = "appearance_studio"
    const val GESTURE_STUDIO = "gesture_studio"
    const val SMART_FLOATING_TOOLBAR = "smart_floating_toolbar"
    const val BACKUP_RESTORE = "backup_restore"
    const val PHONE_APP = "phone_app"
    const val UTILITIES_HUB = "utilities_hub"
    const val THEME_MODE_MIX = "theme_mode_mix"
    const val GLASS_MATERIAL_STUDIO = "glass_material_studio"
    const val TYPOGRAPHY_ROLES = "typography_roles"
    const val DISPLAY_REFRESH = "display_refresh"
}

@Composable
fun CustomizationCenterScreen(
    state: ObsidianLauncherState,
    telemetry: SystemTelemetrySnapshot,
    onRefreshTelemetry: () -> Unit,
    onOpenHomeSettingsFallback: () -> Unit,
    onEmitMessage: (String) -> Unit,
    onNavigate: (String) -> Unit,
    onSelectNextTheme: () -> Unit,
    onBack: () -> Unit
) {
    val appearance = state.appearance
    val accent = appearance.accentColorHex.toComposeColor()
    val primaryText = appearance.primaryTextColorHex.toComposeColor()
    val secondaryText = appearance.secondaryTextColorHex.toComposeColor()
    val activeTheme = state.themes.firstOrNull { it.id == state.activeThemeId } ?: state.themes.first()

    val sections = listOf(
        CustomizationSectionItem(CenterRoutes.THEME_MODE_MIX, "Ecosystem Theme Mode", "${state.themeMode.displayName} · Dynamic Island & Custom Mix", Icons.Rounded.AutoAwesome, "center_theme_mode_mix"),
        CustomizationSectionItem(CenterRoutes.THEME_STUDIO, "Theme Studio", "Themes & styles · ${activeTheme.name}", Icons.Rounded.Palette, "center_theme_studio"),
        CustomizationSectionItem(CenterRoutes.GLASS_MATERIAL_STUDIO, "Glass Material Studio", "Per-surface refraction, blur & corners", Icons.Rounded.GridView, "center_glass_material_studio"),
        CustomizationSectionItem(CenterRoutes.TYPOGRAPHY_ROLES, "Fonts & Icon Modes", "Clock, widget, app labels & icon tinting", Icons.Rounded.FontDownload, "center_typography_roles"),
        CustomizationSectionItem(CenterRoutes.DISPLAY_REFRESH, "Display & Refresh Rate", "${state.refreshRate.requestedHz}Hz · ${state.refreshRate.performanceProfile.displayName}", Icons.Rounded.Speed, "center_display_refresh"),
        CustomizationSectionItem(CenterRoutes.WALLPAPER_STUDIO, "Wallpaper Studio", "Wallpapers, crop, blur & adjustments", Icons.Rounded.Wallpaper, "center_wallpaper_studio"),
        CustomizationSectionItem(CenterRoutes.WIDGET_STUDIO, "Widget Studio", "Widgets, customizer & AppWidgets", Icons.Rounded.Widgets, "center_widget_studio"),
        CustomizationSectionItem(CenterRoutes.ANIMATION_STUDIO, "Animation Studio", "Animations & transitions", Icons.Rounded.Animation, "center_animation_studio"),
        CustomizationSectionItem(CenterRoutes.APPEARANCE_STUDIO, "Appearance Settings", "Global glass materials, colors & spacing", Icons.Rounded.BlurOn, "center_appearance_studio"),
        CustomizationSectionItem(CenterRoutes.ICON_CUSTOMIZATION, "Icon Customization", "Icon packs, per-app overrides, shapes & labels", Icons.Rounded.Style, "center_icon_custom"),
        CustomizationSectionItem(CenterRoutes.HOME_STUDIO, "Home Screen Studio", "Grid, margins, dock & search bar", Icons.Rounded.Home, "center_home_studio"),
        CustomizationSectionItem(CenterRoutes.GESTURE_STUDIO, "Gesture Controls", "Swipe up/down, double tap & two-finger tap", Icons.Rounded.TouchApp, "center_gesture_studio"),
        CustomizationSectionItem(CenterRoutes.SMART_FLOATING_TOOLBAR, "Smart Floating Toolbar", "Optional edge handle and cross-app quick actions", Icons.Rounded.Tune, "center_smart_floating_toolbar"),
        CustomizationSectionItem(CenterRoutes.APP_DRAWER, "App Drawer & Library", "Grid, iOS App Library, shortcuts & search", Icons.Rounded.Apps, "center_app_drawer"),
        CustomizationSectionItem(CenterRoutes.NOTIFICATIONS, "Notification Companion", "Live Android notification mirror & history", Icons.Rounded.Notifications, "center_notif_companion"),
        CustomizationSectionItem(CenterRoutes.QUICK_SETTINGS, "Control Center", "Configurable 1×1 & 2×1 glass tiles", Icons.Rounded.Tune, "center_qs_companion"),
        CustomizationSectionItem(CenterRoutes.LOCK_SCREEN, "Lock Screen Preview", "Clock layout, blur & shortcuts", Icons.Rounded.Lock, "center_lock_preview"),
        CustomizationSectionItem(CenterRoutes.PHONE_APP, "Phone & Dialer", "Contacts, Recents, T9 Keypad & In-Call UI", Icons.Rounded.Call, "center_phone_app"),
        CustomizationSectionItem(CenterRoutes.UTILITIES_HUB, "Utilities Hub", "Calculator, Timer, Diagnostics, Habits & Notes", Icons.Rounded.Build, "center_utilities_hub"),
        CustomizationSectionItem(CenterRoutes.MUSIC_PLAYER, "Music Player", "Audio controls, visualizer & playback", Icons.Rounded.MusicNote, "center_music_player"),
        CustomizationSectionItem(CenterRoutes.BACKUP_RESTORE, "Backup & Restore", "Full & selective JSON export/import & reset", Icons.Rounded.Backup, "center_backup_restore")
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(appearance.backgroundColorHex.toComposeColor())
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 18.dp)
        ) {
            // Top bar matching reference image #5
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("center_back_btn")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to Home", tint = primaryText)
                    }
                    Text(
                        text = "Customization Center",
                        style = MaterialTheme.typography.labelLarge,
                        color = secondaryText
                    )
                }
                IconButton(
                    onClick = { onNavigate(CenterRoutes.BACKUP_RESTORE) },
                    modifier = Modifier.testTag("center_export_shortcut")
                ) {
                    Icon(Icons.Rounded.IosShare, contentDescription = "Backup & Export", tint = primaryText, modifier = Modifier.size(20.dp))
                }
            }

            Text(
                text = "Obsidian Liquid",
                style = MaterialTheme.typography.displayMedium.copy(fontSize = 30.sp, fontWeight = FontWeight.Medium),
                color = primaryText
            )
            Text(
                text = "Obsidian Liquid — Craft your perfect launcher experience.",
                style = MaterialTheme.typography.bodyMedium,
                color = secondaryText
            )

            Spacer(Modifier.height(14.dp))

            // Preview Carousel matching reference image #5
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(146.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(appearance.cornerRadiusDp.dp))
                        .border(1.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(appearance.cornerRadiusDp.dp))
                        .clickable { onNavigate(CenterRoutes.HOME) }
                ) {
                    WallpaperBackdrop(wallpaper = state.wallpaper)
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "09\n41",
                            fontFamily = appearance.fontFamily.toFontFamily(),
                            fontWeight = FontWeight.Light,
                            fontSize = 26.sp,
                            lineHeight = 25.sp,
                            color = primaryText
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(activeTheme.name, style = MaterialTheme.typography.labelSmall, color = primaryText)
                            Text(appearance.materialPreset.displayName, style = MaterialTheme.typography.labelSmall, color = accent)
                        }
                    }
                }

                // Peek card on right to switch to next theme
                ObsidianGlassSurface(
                    modifier = Modifier
                        .width(88.dp)
                        .fillMaxHeight()
                        .testTag("center_next_theme_card"),
                    onClick = onSelectNextTheme
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = "Cycle Theme",
                            tint = primaryText,
                            modifier = Modifier.size(26.dp)
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Next\nTheme",
                            style = MaterialTheme.typography.labelSmall,
                            color = secondaryText
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            // All 14 Customization Center Sections
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .testTag("center_sections_list"),
                verticalArrangement = Arrangement.spacedBy(appearance.componentSpacingDp.coerceAtLeast(8f).dp)
            ) {
                item(key = "default_launcher_card") {
                    DefaultLauncherStatusCard(
                        telemetry = telemetry,
                        onRefreshTelemetry = onRefreshTelemetry,
                        onOpenHomeSettingsFallback = onOpenHomeSettingsFallback,
                        onEmitMessage = onEmitMessage,
                        buttonTestTag = "center_set_default_launcher_btn"
                    )
                }
                items(sections, key = { it.route }) { item ->
                    ObsidianGlassSurface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag(item.testTag),
                        onClick = { onNavigate(item.route) }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color.White.copy(alpha = 0.07f))
                                    .border(0.8.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(12.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = item.icon,
                                    contentDescription = item.title,
                                    tint = primaryText,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.title, style = MaterialTheme.typography.titleMedium, color = primaryText)
                                Text(item.subtitle, style = MaterialTheme.typography.bodyMedium, color = secondaryText)
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = null,
                                tint = secondaryText
                            )
                        }
                    }
                }
                item { Spacer(Modifier.height(18.dp)) }
            }
        }
    }
}
