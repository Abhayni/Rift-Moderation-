# Obsidian Liquid — Phase 1 Engineering Audit (Post-MVP Integration)

**Target Device:** OnePlus 10R 5G (OxygenOS 15 / Android 15, 120Hz AMOLED)  
**Current Project Baseline:** Existing Jetpack Compose Launcher (`com.example` namespace, `com.aistudio.obsidianliquid.xkmqzp` app ID, AGP 9.1.1, Kotlin 2.4.21, Compose BOM `2024.09.00`, `minSdk 24`, `compileSdk 36`, `targetSdk 36`).

---

## Codebase Audit Matrix

| # | Module / Feature | Current Status | Gap Analysis & Required Upgrade |
|---|------------------|----------------|---------------------------------|
| 1 | **Centralized Glass Material Engine** | PARTIAL | `ObsidianGlassSurface` exists, but lacks API 33+ AGSL `RuntimeShader` edge refraction/specular highlights and named reusable components (`ObsidianGlassCard`, `Button`, `Panel`, `Tile`, `Slider`, `Dialog`, `Navigation`, `Widget`). |
| 2 | **Home Screen & Workspace** | PARTIAL | Multi-page pager, widget drag/snap/resize/edit/duplicate/delete, search bar, and dock work. Missing: **Home App Placement** on grid, **Folders** (create/open/rename/manage), **Edge Auto-Scroll** while dragging, **Drag Cancel & Restore**, and **App Shortcuts** (`LauncherApps`). |
| 3 | **Widget Studio** | PARTIAL | 26 custom widgets + live editor exist; `AppWidgetHost` picker exists, but missing explicit `ACTION_APPWIDGET_BIND` permission/bind flow handling when `bindAppWidgetIdIfAllowed` returns false. |
| 4 | **Customization Center** | PARTIAL | 13 sections exist; missing dedicated **Gesture Controls** editor and **Icon Designer** integration with Icon Packs & per-app icon overrides. |
| 5 | **Wallpaper Studio** | COMPLETE (Upgrade: Restore Previous) | Photo Picker, crop/scale/offset/blur/darkening/contrast/brightness, and `WallpaperManager` work. Missing **Restore Previous Wallpaper** history snapshot. |
| 6 | **App Drawer & Icon System** | PARTIAL | Real `PackageManager` discovery, search, categories, favorites, hidden, recent, and sorting work. Missing **Icon Pack Discovery & `appfilter.xml` parsing**, **Individual Icon Overrides**, **Custom Image Icons**, and **Android App Shortcuts**. |
| 7 | **Gestures & Unified Search** | MISSING / PARTIAL | Basic vertical swipe exists; missing configurable gesture-to-action mapping (**Swipe Up, Swipe Down, Double Tap, Long Press, Single Tap, Two-Finger Gesture**) and unified search across apps, shortcuts, pinned apps, and **Recent Searches**. |
| 8 | **Animation Studio** | COMPLETE | Interactive preview stage + physics sliders + per-transition toggles wired to `NavHost`. |
| 9 | **Music Player & Media** | COMPLETE | Real local `MediaPlayer` + `AudioManager` volume + media key dispatch + waveform visualizer. No fabricated playback. |
| 10 | **Notification & Quick Settings Companions** | COMPLETE (DEMO ONLY) | Reference-matched companion overlays with clearly badged Demo Mode cards, real Torch/Volume, and Android Settings Panels. |
| 11 | **Persistence & Backup** | PARTIAL | `DataStore` + Moshi JSON export/import exist. Upgrading to **DataStore (preferences/themes) + Room (structured workspace items, folders, search history, per-app icon overrides)**. |
| 12 | **System OS Restrictions** | PLATFORM BLOCKED | Cannot bypass secure lock screen, intercept Power button, or replace OS notification shade / Quick Settings on non-system apps. |
