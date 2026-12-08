# Obsidian Liquid — Customization & Glass Material Specification

## 1. Centralized Glass Engine (`ObsidianGlassEngine.kt`)
Every glass card, dock pill, notification card, quick-settings tile, and widget container renders through `ObsidianGlassSurface`:
- **Base Color & Transparency**: Derived from `GlobalAppearanceConfig` or per-widget `WidgetStyleConfig` (`useGlobalAppearance = false`).
- **10 Glass Material Presets (`MaterialPreset`)**:
  `SMOKY_GLASS`, `FROSTED_GLASS`, `CLEAR_GLASS`, `DARK_CRYSTAL`, `MATTE_BLACK`, `TITANIUM`, `SILVER_GLASS`, `REFLECTIVE_GLASS`, `SOFT_TRANSLUCENT`, `MINIMAL_TRANSPARENT`.
- **AGSL Liquid Glass Shader**: Uses Android 13+ (`Build.VERSION_CODES.TIRAMISU`) `RuntimeShader` specular rim & edge refraction when `agslRefractionEnabled = true`, with deterministic gradient/border fallback on API 24–32.

## 2. Theme Profiles (`ThemeStudioScreen.kt` & `DefaultPresets`)
- **Built-in Themes (5)**: `obsidian_original`, `pure_amoled`, `charcoal_glass` (also surfaced as `iOS-Inspired Glass` quick mode), `titanium_silver`, and `monochrome`.
- **Custom Themes**: Users can save current appearance as a new theme, duplicate, rename, delete custom themes, or export/import full JSON configurations (`BackupRestoreScreen`).
- **Widget Preservation Guarantee**: Switching themes updates `appearance` without altering placed `widgets` coordinates or spans.

## 3. Widget Studio & Curated Widget Packs (`WidgetStudioScreen.kt`)
- **27 Widget Types** across `Clock`, `Weather`, `Music`, `Productivity`, `System`, and real `Android AppWidgets` (`AppWidgetHost` / `AppWidgetManager`).
- **9 Widget Pack Styles (`WidgetPackPreset`)**: `OBSIDIAN_LUXURY`, `PURE_AMOLED`, `TITANIUM`, `BRONZE_NIGHT`, `IOS_GLASS`, `CRYSTAL`, `PRODUCTIVITY`, `MUSIC_LOVER`, `CINEMATIC`.
- **Per-Widget Customizer**: Column/row span, material preset, transparency, corner radius, border thickness, padding, text scale, icon size, font family, alignment, and border/subtitle visibility.

## 4. Home, Icons, Wallpapers & Gestures
- **Home Screen Studio (`HomeScreenStudioScreen.kt`)**: Columns (`3–6`), rows (`4–7`), page count (`1–5`), margins, dock dimensions/transparency/corner radius, search bar & page indicator toggles, plus `RoleManager.ROLE_HOME` default launcher prompt.
- **Icon Customization (`IconCustomizationScreen.kt`)**: ADW/Nova/Go icon pack discovery (`appfilter.xml`), 5 icon shapes (`Squircle`, `Circle`, `Rounded`, `Pebble`, `Sharp`), home/drawer sizes, spacing, labels, monochrome tint, and per-app Room overrides (`AppIconOverrideEntity`).
- **Wallpaper Studio (`WallpaperStudioScreen.kt`)**: 3-column 9:16 gallery (`WallpaperCatalog`), zero-permission `PickVisualMedia` photo picker, scale/offset/blur/darkening/contrast/brightness adjustments, `WallpaperManager` application (`Home` / `Lock` / `Both`), and one-tap restore to `PreviousWallpaperSnapshot`.
- **Gesture Controls (`GestureControlsScreen.kt`)**: Configures `swipeUp`, `swipeDown`, `doubleTap`, `longPress`, `twoFingerTap`, and `singleTap` across 11 `GestureAction` options (including `LAUNCH_APP` with target package selection) plus an interactive **Gesture Test Pad**.
