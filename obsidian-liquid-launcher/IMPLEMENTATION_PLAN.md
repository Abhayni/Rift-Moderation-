# Obsidian Liquid — Implementation Plan

## Architecture Overview
Package root: `com.example` (preserving existing namespace and directory structure).

### 1. Centralized Design System & Customization Engine (`com.example.core.model`, `com.example.ui.theme`)
- **`LauncherConfig.kt`**: Complete `@JsonClass(generateAdapter = true)` Moshi-serializable state tree:
  - `GlobalAppearanceConfig`: background color, surface material preset (`MaterialPreset` with 10 presets: Smoky Glass, Frosted Glass, Clear Glass, Dark Crystal, Matte Black, Titanium, Silver Glass, Reflective Glass, Soft Translucent, Minimal Transparent) + editable glass transparency, blur intensity, border color, border thickness, corner radius, shadow intensity, reflection intensity, overall brightness, accent color (warm bronze `#CBB698` default), primary/secondary text color, icon color, typography family (`Inter`, `Plus Jakarta Sans`, `Space Grotesk`, `JetBrains Mono`, `System`), font scale, font weight, letter spacing, component spacing, internal padding, alignment.
  - `ThemeProfile`: `Obsidian Original`, `Pure AMOLED`, `Charcoal Glass`, `Titanium Silver`, `Monochrome`, plus user-created/duplicated/renamed custom themes. Switching themes updates style tokens without erasing home widgets, drawer layout, or user wallpaper unless requested.
  - `HomeScreenConfig`: grid columns/rows, icon size, icon shape (Squircle, Circle, Rounded Square, Teardrop, Pebble), icon spacing, label visibility/size/color, dock height/transparency/blur/radius/icon count, search bar visibility, page indicators, wallpaper scaling, home margins.
  - `PlacedWidget`: persistent ID, category, widget style/type, page index, grid X/Y, span W/H, custom per-widget visual overrides (`WidgetStyleConfig`), custom title/note/countdown/todo payload, optional real Android `appWidgetId`.
  - `WallpaperConfig`: active source (`Bundled`, `Procedural`, `GalleryUri`), scale, offsetX/Y, blur, darkening, contrast, brightness, filter category.
  - `AppDrawerConfig`: columns, icon size, label visibility, sort mode, hidden packages, favorite packages, recent packages, app categories.
  - `NotificationPanelConfig`, `QuickSettingsConfig`, `LockScreenConfig`, `MusicPlayerConfig`, `AnimationStudioConfig`: full per-screen visual & motion parameters.
- **`ObsidianGlassSurface.kt`**: Reusable hardware-friendly glassmorphic surface composable honoring active `MaterialPreset` + live `GlobalAppearanceConfig` sliders (specular rim highlight, subtle inner reflection gradient, border stroke, rounded corners, optional bounded blur).

### 2. Data & System Services (`com.example.data`)
- **`LauncherPreferencesRepository.kt`**: `DataStore<Preferences>` backed persistence with Moshi JSON encoding, atomic updates, theme save/duplicate/rename/export/import/reset, and default seed restoration.
- **`InstalledAppsRepository.kt`**: Real `PackageManager` app discovery (`ACTION_MAIN` + `CATEGORY_LAUNCHER`), icon caching, category heuristics, real app launch & app-info intents.
- **`SystemTelemetryRepository.kt`**: Real `BatteryManager`, `StatFs`, `ConnectivityManager`, `ActivityManager` RAM, `CameraManager` torch toggle, `AudioManager` stream volume, and Android `Settings.Panel` / `Settings` intents.
- **`WeatherRepository.kt`**: Real Retrofit + Moshi client for Open-Meteo (`https://api.open-meteo.com/`) using user-selected city or `ACCESS_COARSE_LOCATION` (`LocationManager`), never fabricating live weather when unconfigured.
- **`MediaPlaybackController.kt`**: Real Android `MediaPlayer` + `OpenDocument` local audio picker + `MediaSessionManager` inspection (with optional user-authorized settings shortcut), real playback progress & FFT/amplitude bar visualizer without inventing fake live tracks.
- **`WallpaperApplier.kt`**: Real `WallpaperManager.setBitmap` for Home (`FLAG_SYSTEM`) and Lock (`FLAG_LOCK`) with bitmap crop/darken/contrast/brightness processing and honest success/error reporting.

### 3. All 10 Reference-Aligned Screens (`com.example.ui.screens`)
1. **Home Screen & Widgets**: Multi-page pager, giant stacked clock (`09 / 41`), weather chip, music glass card, search pill, dock, drag-and-drop widget grid with snapping, cross-page move, resize handles, edit/duplicate/delete menu, persistent coordinates.
2. **Notification Panel Companion**: Translucent blurred dark overlay, quick toggle row, compact media card, Demo Mode companion notification cards, Clear All + live customization drawer.
3. **Quick Settings / Control Center Companion**: Media card, vertical Brightness & Volume glass capsules with warm bronze fill, 2x3 circular toggles (Torch/Audio real, network panels via Android Settings, demo badges clearly marked), live tile customizer.
4. **Lock Screen-Inspired Experience**: Atmospheric dark ridge preview, centered clock/date/weather, notification summary pill, flashlight & camera shortcuts, live lock-screen customizer.
5. **Customization Center**: Header + live theme preview carousel + 13 working sections (Theme Studio, Home Screen, Widget Studio, Wallpaper Studio, Icon Customization, App Drawer, Notification Companion, Quick Settings Companion, Lock Screen Preview, Music Player, Animation Studio, Global Appearance, Backup & Restore).
6. **Widget Studio**: Category chips (`All`, `Clock`, `Weather`, `Music`, `Productivity`, `System`, `AppWidgets`), visual widget gallery, full per-widget customizer (dimensions, material, blur, border, radius, typography, colors, visibility), real `AppWidgetHost` picker integration.
7. **Wallpaper Studio**: Categories (`All`, `Nature`, `Dark`, `Abstract`, `AMOLED`, `Monochrome`), bundled + procedural + Photo Picker gallery, crop/scale/position/blur/darken/contrast/brightness editor, real apply to Home/Lock/Both.
8. **App Drawer**: Real installed apps grid, search bar, category chips (`All`, `Favorites`, `Recent`, `Google`, `System`, `Tools`), alphabetical sort, hide/favorite/add-to-home actions, persistent dock.
9. **Music Player**: Dark moon artwork frame, real audio playback & system volume controls, interactive seekbar, animated waveform visualizer, Mini/Expanded/Control modes, local audio file picker.
10. **Animations & Transitions Studio**: `Smooth` / `Balanced` / `Minimal` style cards, speed/duration/stiffness/damping/easing sliders, per-transition toggles (App Open/Close, Drawer Open/Close, Widget Add/Remove, Page, Theme, Panel Open/Close), interactive live preview stage.
