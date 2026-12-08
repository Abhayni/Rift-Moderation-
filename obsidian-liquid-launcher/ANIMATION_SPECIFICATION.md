# Obsidian Liquid — Animation & Motion Specification

## 1. Motion Architecture Overview
All launcher navigation, surface depth, widget transitions, and app launches read from `AnimationStudioConfig` inside `ObsidianLauncherState`, persisted via Jetpack DataStore (`LauncherPreferencesRepository`) as Moshi-serialized JSON.

## 2. Animation Style Presets (`AnimationStyle`)
| Preset | Default Duration | Easing | Character |
|---|---|---|---|
| `SMOOTH` | `360 ms` | Emphasized (`FastOutSlowInEasing`) | Fluid, unhurried luxury transitions |
| `BALANCED` | `260 ms` | Emphasized | Responsive daily-driver timing |
| `MINIMAL` | `140 ms` | Linear / Fast | Crisp, ultra-short motion |
| `CINEMATIC` | `460 ms` | Emphasized (`0.91f` scale) | Dramatic theatrical reveal |
| `LIQUID` | `340 ms` | Spring (`dampingRatio = 0.68f`) | Elastic glass response |

## 3. Physics & Curve Controls
- **Master Toggle (`globalAnimationsEnabled`)**: Collapses launcher `NavHost` and interactive preview durations to `0–1 ms` when disabled.
- **Duration (`100–600 ms`) & Speed Multiplier (`0.5x–2.0x`)**: Computed as `(durationMs / speedMultiplier).coerceIn(80, 900)` across Compose transitions.
- **Easing Options (`EasingOption`)**: `FAST_OUT_SLOW_IN`, `EMPHASIZED`, `LINEAR`, `SPRING_BOUNCE`.
- **Spring Tuning**: `springStiffness` (`150–850`) and `springDamping` (`0.40–1.00`).
- **Spatial & Optical Flags**: `scaleAmount` (`0.78f–1.0f`), `fadeEnabled`, `slideEnabled`, and `blurDuringTransition`.

## 4. Target Toggles
- `appOpenEnabled` / `appCloseEnabled`: Controls `ActivityOptions.makeCustomAnimation(..., android.R.anim.fade_in, android.R.anim.fade_out)` during `InstalledAppsRepository.launchApp` and `launchByPackage`.
- `widgetPlacementEnabled` / `widgetRemovalEnabled`
- `pageTransitionEnabled`
- `drawerOpenEnabled` / `drawerCloseEnabled`
- `folderOpenEnabled` / `folderCloseEnabled`
- `searchOpenEnabled` / `searchCloseEnabled`
- `themeTransitionEnabled` / `panelOpenEnabled` / `panelCloseEnabled`

## 5. Animation Studio UI (`AnimationStudioScreen.kt`)
- **Style Cards**: Top 3-column selector (`Smooth`, `Balanced`, `Minimal`) plus secondary chips (`Cinematic`, `Liquid`).
- **Live Preview Stage (`anim_live_stage`)**: Always visible above the fold; toggles between **Launch Preview** and **Wake-Up Preview** (animated clock scale/alpha + backdrop reveal) against any of the 5 transition strip wallpapers (`WallpaperCatalog.items.take(5)`).

## 6. Launcher Surface Transitions
- Navigation surfaces use the shared `ObsidianMotion` engine. Forward transitions enter from below and leave upward; back transitions reverse that direction.
- App-drawer routes honor `drawerOpenEnabled` and `drawerCloseEnabled`; other navigation surfaces honor `panelOpenEnabled` and `panelCloseEnabled`. The global animation switch, fade/slide flags, duration, easing, and spring settings remain authoritative.
- The lock-screen preview uses its existing `LockScreenConfig.animationSpeed` for a subtle clock/weather reveal, while the route transition animates opening and closing. This is a visual preview only; Android's secure lock screen remains system-owned.
- Widget placement, resizing, auto-scroll and real AppWidget hosting retain their existing gesture and persistence paths. Material 3 continues to own the widget gallery/editor bottom-sheet motion.

## 7. Lawnchair Reference (No Source Reuse)
- Reviewed Lawnchair's `16-dev` branch and root `LICENSE.txt` (Apache-2.0; the repository also contains separately attributed AOSP and third-party files).
- Referenced its centralized gesture dispatch, touch-slop/velocity and hit-region arbitration, state-driven app-drawer transition, spring/fling animation principles, and dedicated AppWidget host-view lifecycle.
- Obsidian's implementation remains original Kotlin/Compose: `NavHost` uses `ObsidianMotion`, existing Compose gesture handlers continue to own workspace interactions, and existing `AppWidgetHost`/Room persistence remain unchanged. No Lawnchair source or dependencies were copied or added.
