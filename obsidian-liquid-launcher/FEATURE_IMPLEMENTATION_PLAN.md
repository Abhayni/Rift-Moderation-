# Obsidian Liquid — Feature Implementation Plan & Data Architecture

## 1. Persistence & Serialization
- **Preferences & Configuration (`LauncherPreferencesRepository.kt`)**:
  - Uses Jetpack DataStore (`obsidian_liquid_prefs`) backed by Moshi JSON (`KotlinJsonAdapterFactory`) serializing `ObsidianLauncherState`.
  - Preserves active theme, custom themes, `GlobalAppearanceConfig`, `HomeScreenConfig`, all `PlacedWidget` grid coordinates/pages/styles, `WallpaperConfig` (including `PreviousWallpaperSnapshot`), `AppDrawerConfig`, `NotificationPanelConfig`, `QuickSettingsConfig`, `LockScreenConfig`, `MusicPlayerConfig`, `AnimationStudioConfig`, `WeatherLocationConfig`, and `GestureConfig`.
  - Supports full JSON export/import (`exportToJson`, `importFromJson`) via Storage Access Framework (`CreateDocument` / `OpenDocument`) and clipboard.
- **Structured Workspace Database (`ObsidianDatabase.kt`)**:
  - Room database (`obsidian_liquid_workspace.db`) with 4 entities and reactive `Flow` DAOs:
    - `HomeAppPlacementEntity` (`home_app_placements`): placed app shortcuts per page/grid cell.
    - `HomeFolderEntity` (`home_folders`): user folders with CSV member package lists.
    - `AppIconOverrideEntity` (`app_icon_overrides`): custom labels and Photo Picker image URIs per package.
    - `SearchHistoryEntity` (`search_history`): recent App Drawer search queries with timestamps.

---

## 2. Launcher Home, App Discovery & Icon Packs
- **Manifest & Role Integration**:
  - `MainActivity` declares `MAIN`/`LAUNCHER`/`HOME`/`DEFAULT` intent filters so Obsidian Liquid can run as a full Android system launcher.
  - `HomeScreenStudioScreen` requests `RoleManager.ROLE_HOME` on Android 10+ (API 29+) and falls back cleanly to `Settings.ACTION_HOME_SETTINGS`.
- **App Discovery & Shortcuts (`InstalledAppsRepository.kt`, `IconPackRepository.kt`)**:
  - Queries launchable activities via `PackageManager` (`MATCH_ALL` / `ResolveInfoFlags`), categorizes installed apps, and launches apps safely.
  - Discovers installed icon packs (`org.adw.Activity.THEMES`, `com.novalauncher.THEME`, `com.gau.go.launcherex.theme`) and parses `res/xml/appfilter.xml` or `assets/appfilter.xml` using `XmlPullParser`.
  - Queries manifest/dynamic/pinned app shortcuts via `LauncherApps` when shortcut host permission is held.
  - Per-app icon overrides use Android's zero-permission Photo Picker (`ActivityResultContracts.PickVisualMedia`) with `takePersistableUriPermission`.

---

## 3. Native Android `AppWidgetHost` & Built-In Widgets
- **System Widget Hosting (`LauncherViewModel.kt`, `WidgetStudioScreen.kt`, `ObsidianWidgetRenderer.kt`)**:
  - Initializes `AppWidgetHost(app, 1024)` (`startListening` / `stopListening`) and `AppWidgetManager`.
  - Requests explicit binding via `AppWidgetManager.ACTION_APPWIDGET_BIND` and runs provider `ACTION_APPWIDGET_CONFIGURE` when `provider.configure != null`, falling back cleanly on allocation failure without orphaned IDs.
- **26 Built-In Obsidian Glass Widgets**:
  - Clock (Digital, Analog, Minimal, Flip, Transparent, Liquid Glass, World, Dual)
  - Weather (Current, Hourly, Weekly, Sunrise/Sunset)
  - Music (Compact, Glass, Album Art, Minimal)
  - Productivity (Calendar, Agenda, Notes, Todo List, Countdown, Focus Timer with `LinearProgressIndicator`)
  - System Telemetry (Battery, Storage, Network, RAM)

---

## 4. Real Hardware Telemetry, Weather, Wallpaper & Media
- **Live Weather (`WeatherRepository.kt`)**:
  - Uses Retrofit + Moshi calling `https://api.open-meteo.com/v1/forecast` for current, 6-hour hourly, 5-day daily, and sunrise/sunset data.
  - Supports city presets or optional runtime `ACCESS_COARSE_LOCATION` (`LocationManager`), displaying truthful `Unconfigured` / `Loading` / `Error` states instead of fabricated numbers.
- **System Telemetry (`SystemTelemetryRepository.kt`)**:
  - Reads real battery level/charging state (`BatteryManager`), internal storage free/total (`StatFs`), RAM usage (`ActivityManager.MemoryInfo`), network transport (`ConnectivityManager`), media volume (`AudioManager`), and real rear camera torch toggle (`CameraManager.setTorchMode` when flash unit is available).
  - Quick Settings tiles open authentic Android system panels (`ACTION_WIFI_SETTINGS`, `ACTION_BLUETOOTH_SETTINGS`, `ACTION_AIRPLANE_MODE_SETTINGS`, `ACTION_LOCATION_SOURCE_SETTINGS`, `ACTION_DISPLAY_SETTINGS`, `ACTION_HOME_SETTINGS`).
- **Wallpaper Engine (`WallpaperApplier.kt`)**:
  - Applies bundled drawables, procedural dark canvases, or Photo Picker gallery images with scale/offset/contrast/brightness/darkening via `WallpaperManager.setBitmap` targeting Home, Lock, or Both (`FLAG_SYSTEM` / `FLAG_LOCK` on API 24+).
  - Captures `PreviousWallpaperSnapshot` before updates to support one-tap `restorePreviousWallpaper()`.
- **Media Controller (`MediaPlaybackController.kt`)**:
  - Plays user-selected local audio tracks via `MediaPlayer` + `MediaMetadataRetriever` with real seek, shuffle, repeat, and progress ticker, or dispatches `KeyEvent.KEYCODE_MEDIA_*` commands to active device media sessions via `AudioManager`.
