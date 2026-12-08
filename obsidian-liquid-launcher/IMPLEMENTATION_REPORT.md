# Obsidian Liquid — Open-Source Engineering Integration Report

## 1. Visual & Architectural Alignment
- **Visual Identity Preserved**: Matte AMOLED black (`#000000`), deep charcoal (`#141518`), smoky/frosted glass layers, hairline silver borders, warm bronze/beige (`#CBB698`) accents, dark nature/mountain wallpapers, and clean monochrome iconography matching the reference design across all 10 primary screens and sub-studios.
- **License & Clean-Room Compliance**: Zero source code was copied from GPL-3.0 (`Kvaesitso`, `GraceLauncher`, `Milki Launcher`) or unverified-license (`Onyx Launcher`) repositories. Every module uses clean-room Kotlin + Jetpack Compose + official Android SDK APIs (`AppWidgetHost`, `LauncherApps`, `Room`, `DataStore`, `AGSL RuntimeShader`, `ActivityResultContracts.PickVisualMedia`).

## 2. Implemented Engineering Upgrades

### A. Centralized AGSL Liquid Glass Engine (`ObsidianGlassEngine.kt`, `ObsidianGlassSurface.kt`)
- Evaluated `skydoves/Cloudy` (`1.0.0-alpha01`) vs `styropyr0/PrismalAGSL` (`minSdk 25`). Implemented a zero-dependency clean-room engine compatible with `minSdk 24`–`36`:
  - **Android 13+ (API 33+)**: Uses `android.graphics.RuntimeShader` (`LIQUID_GLASS_AGSL`) for edge refraction rim & diagonal specular light sweep, toggleable in Appearance Settings (`agslRefractionEnabled`).
  - **API 24–32 Fallback**: Linear gradient specular highlight + soft top rim highlight.
- **8 Reusable Components**: `ObsidianGlassCard`, `ObsidianGlassButton`, `ObsidianGlassPanel`, `ObsidianGlassTile`, `ObsidianGlassSlider`, `ObsidianGlassDialog`, `ObsidianGlassNavigation`, `ObsidianGlassWidget`.

### B. Room + DataStore Dual Persistence (`ObsidianDatabase.kt`, `LauncherPreferencesRepository.kt`)
- **Room (`obsidian_liquid_workspace.db`)**:
  - `HomeAppPlacementEntity`: App placements across multi-page Home workspace.
  - `HomeFolderEntity`: Multi-page Home folders with title and member packages.
  - `AppIconOverrideEntity`: Per-app custom label, custom Photo Picker image URI, and icon pack drawable overrides.
  - `SearchHistoryEntity`: Recent search history persisted across sessions.
- **DataStore + Moshi JSON**:
  - Preserves global appearance tokens, 5 built-in + custom themes, 10 material presets, widget grid/style configs, `PreviousWallpaperSnapshot`, `GestureConfig`, and full JSON backup/restore.

### C. Home Screen Workspace & `AppWidgetHost` (`HomeScreen.kt`, `WidgetStudioScreen.kt`)
- Multi-page `HorizontalPager` hosting widgets, Room-backed app placements, and interactive folders.
- **Folder Modal**: Glass dialog (`ObsidianGlassDialog`) to open apps, rename folders, add/remove apps, or delete folders.
- **Drag-and-Drop Enhancements**: Long-press drag snap-to-grid with edge auto-scroll across pages and top-edge drag cancellation restoring the original position.
- **System `AppWidgetHost` Binding**: Supports `ACTION_APPWIDGET_PICK`, `bindAppWidgetIdIfAllowed`, explicit `ACTION_APPWIDGET_BIND` permission prompt fallback, and `ACTION_APPWIDGET_CONFIGURE` when required by the widget provider.

### D. Unified Search, Shortcuts & Icon Packs (`IconPackRepository.kt`, `AppDrawerScreen.kt`, `StudioSubEditorsScreen.kt`)
- **Icon Pack Engine**: Play-compliant `<queries>` discovery for ADW, Nova, and Go icon pack intents, clean-room `appfilter.xml` XML parser (`parseAppFilterString`), drawable resolution, and per-app custom photo/label overrides via Android Photo Picker (`PickVisualMedia`).
- **Unified Search**: Instant filtering across installed apps, `LauncherApps.ShortcutQuery` dynamic/manifest shortcuts, recent searches (Room), favorites, and hidden/pinned apps.
- **Gesture Controls Studio**: Configurable `swipeUp`, `swipeDown`, `doubleTap`, `longPress`, `singleTap`, and `twoFingerTap` actions mapped to launcher navigation and flashlight toggle.
- **Wallpaper Snapshot Restore**: Automatic `PreviousWallpaperSnapshot` capture on wallpaper changes with one-tap "Restore Previous" action in `WallpaperStudioScreen`.
