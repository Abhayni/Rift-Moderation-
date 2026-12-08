# Obsidian Liquid — Screen Implementation Plan (All 10 Screens + 6 Sub-Studios)

All screens follow edge-to-edge rendering (`enableEdgeToEdge()`, `WindowInsets.statusBars` + `WindowInsets.navigationBars`), minimum `48.dp` interactive touch targets, live `GlobalAppearanceConfig` theming, and unique `Modifier.testTag(...)` identifiers.

---

## Primary 10 Reference Screens

1. **Home Screen & Widgets (`HomeScreen.kt`, route `home`)**
   - Top utility strip with companion launchers (`home_notifications_btn`, `home_quick_settings_btn`, `home_lock_preview_btn`), compact live battery indicator (`${telemetry.batteryPercent}%`), folder creator (`home_create_folder_btn`), widget studio button (`home_widgets_btn`), and `Customize` pill (`home_customize_btn`).
   - Multi-page `HorizontalPager` grid supporting long-press drag & snap for widgets (with edge auto-scroll across pages and drag-up cancellation), Room-persisted app placements, and interactive folders (`home_folder_<id>`).
   - Floating `widget_edit_toolbar` for live resize (`W-/W+`, `H-/H+`), duplicate, edit, page move, and delete.
   - Pill search bar (`home_search_bar`), page indicator dots, and `ObsidianGlassDock` (`home_dock`) with customizable dock slots.

2. **Notification Panel Companion (`NotificationCompanionScreen.kt`, route `notifications`)**
   - Live date/time header, customizable blur/transparency companion toggle (`notif_customize_btn`), top 5 circular quick tiles (including real camera flashlight toggle), compact glass media card, and structured notification cards with `"Clear all"` (`notif_clear_all_btn`).

3. **Quick Settings / Control Center Companion (`QuickSettingsCompanionScreen.kt`, route `quick_settings`)**
   - Top media playback card, dual vertical `ObsidianGlassSlider` bars (`qs_brightness_slider`, `qs_volume_slider` wired to real `AudioManager` media volume), 6 glass quick tiles (real Flashlight torch, real system panel intents for Wi-Fi, Bluetooth, Airplane Mode, Location, Auto-Rotate), and `"Edit"` customizer (`qs_edit_btn`).

4. **Lock Screen Companion Preview (`LockScreenPreviewScreen.kt`, route `lock_screen`)**
   - Full-bleed atmospheric wallpaper backdrop, customizable clock (`lock_customize_btn`) supporting style, vertical position, size, font, and blur, real Open-Meteo weather badge, notification pill, and bottom Flashlight + Camera launch actions.

5. **Customization Center (`CustomizationCenterScreen.kt`, route `customization_center`)**
   - Header `"Obsidian Liquid"` and subtitle `"Obsidian Liquid — Craft your perfect launcher experience."`, backup export shortcut (`center_export_shortcut`), live wallpaper/clock preview card + `"Next Theme"` card (`center_next_theme_card`), and `LazyColumn` (`center_sections_list`) linking all 14 studios & companions.

6. **Widget Studio (`WidgetStudioScreen.kt`, route `widget_studio`)**
   - Category tabs (`All`, `Clock`, `Weather`, `Music`, `Productivity`, `System`, `AppWidgets`), search filter (`widget_search_btn`), live previews of 26 built-in widgets + real system `AppWidgetManager` provider picker (`widget_gallery_<type>`), bottom `"Add Widget"` CTA (`widget_studio_add_btn`), and in-place `WidgetStyleConfig` editor (`widget_editor_apply_btn`).

7. **Wallpaper Studio (`WallpaperStudioScreen.kt`, route `wallpaper_studio`)**
   - Category tabs (`All`, `Nature`, `Dark`, `Abstract`, `AMOLED`, `Space`, `Monochrome`), bundled dark moody forest/moon/ridge/wave + procedural AMOLED/Space/Monochrome wallpapers (`wallpaper_item_<id>`), bottom `"Gallery"` Photo Picker (`wall_gallery_btn`), `"Apply"` target sheet (`wall_apply_btn`), `"Adjust"` sheet (`wall_adjust_btn`) with scale/blur/darkening/contrast/brightness, and `"Restore Previous"` (`wall_restore_prev_btn`).

8. **App Drawer (`AppDrawerScreen.kt`, route `app_drawer`)**
   - Top search bar (`drawer_search_bar`) with Room-persisted recent search chips, `LauncherApps` dynamic/manifest shortcut matches, category chips (`All`, `Favorites`, `Recent`, `Tools`, etc.), collapsible drawer settings (`drawer_settings_btn`), long-press context menu (place on home, add to folder, Photo Picker custom icon/label override, favorite, pin, hide, app info), page indicator dots, and persistent `ObsidianGlassDock`.

9. **Music Player (`MusicPlayerScreen.kt`, route `music_player`)**
   - Large rounded album artwork container, track title/artist (truthful empty state until user loads audio or system audio is active), seek slider, tactile Play/Pause/Prev/Next controls (`music_play_pause_btn`, `music_prev_btn`, `music_next_btn`), audio file loader (`music_pick_audio_btn`, `music_load_cta`), reactive bar visualizer synced to `MediaPlayer` playback state, and shuffle/repeat/favorite controls.

10. **Animations & Transitions Studio (`AnimationStudioScreen.kt`, route `animation_studio`)**
    - Animation style presets (`anim_style_SMOOTH`, `BALANCED`, `MINIMAL`), live interactive test stage (`anim_live_stage`), speed multiplier & duration sliders, easing selector, per-transition switches (App Open/Close, Drawer, Widget, Page, Theme, Panel), and `"Apply Settings"` CTA (`anim_apply_btn`).

---

## Customization Center Sub-Studios (`StudioSubEditorsScreen.kt`)
- **Theme Studio (`theme_studio`)**: Switch among 5 built-in presets, save custom themes (`theme_save_new_btn`), duplicate, rename, delete, or reset.
- **Appearance Settings (`appearance_studio`)**: Switch all 10 `MaterialPreset` styles, tune transparency/blur/border/radius/shadow/reflection/brightness, toggle `AGSL Liquid Glass Shaders`, and customize color swatches & font tokens.
- **Home Screen Studio (`home_studio`)**: Configure grid columns/rows, page count, margins, dock dimensions/transparency, search bar, and trigger `"Set as Default Home App"` (`home_studio_default_launcher_btn` using `RoleManager.ROLE_HOME` on API 29+ with `Settings.ACTION_HOME_SETTINGS` fallback).
- **Icon Customization (`icon_customization`)**: Discover ADW/Nova/Go icon packs (`appfilter.xml`), change global icon shapes/sizes/spacing/labels, and toggle monochrome tint.
- **Gesture Controls (`gesture_studio`)**: Assign `GestureAction` triggers for Swipe Up, Swipe Down, Double Tap, Long Press, Two-Finger Tap, and Single Tap (`gesture_swipe_up`, etc.).
- **Backup & Restore (`backup_restore`)**: Export/import Moshi JSON via Storage Access Framework (`backup_export_file_btn`, `backup_import_file_btn`), clipboard (`backup_copy_btn`), and factory reset (`backup_reset_defaults_btn`).
