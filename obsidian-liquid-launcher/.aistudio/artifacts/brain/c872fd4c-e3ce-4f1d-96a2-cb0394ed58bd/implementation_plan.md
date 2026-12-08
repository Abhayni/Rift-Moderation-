# Implementation Plan — Obsidian Liquid & iOS-Inspired Android Ecosystem

## User Review & Critical Decisions

All four foundational choices from the scoping step are locked into this plan:

1. **Default Theme Preservation:** **Obsidian Liquid remains the active default theme on launch.** Every existing Obsidian Liquid visual token, preset (`Obsidian Original`, `Pure AMOLED`, `Charcoal Glass`, `Titanium Silver`, `Monochrome`), animation curve, layout, and widget collection is preserved untouched. **iOS Inspired** (Liquid Glass + Dynamic Island-inspired capsule) and **Custom Mix** are added as independent, non-destructive selectable themes in Theme Studio.
2. **Real Calling Integration:** Full Android **`ROLE_DIALER`** and **`InCallService`** integration will be built so the launcher's Phone module can serve as the device's actual dialer and handle real incoming, outgoing, and active SIM/managed calls when granted the default dialer role and runtime permissions.
3. **Real Notification Mirroring:** The Notification Companion will bind to a real Android **`NotificationListenerService`** with an explicit system-settings permission prompt. Demo notifications will never be disguised as live system notifications.
4. **Interactive Utility Suite:** Companion utilities (**Calculator**, **Clock/Timer/Stopwatch**, **Calendar**, **Gallery** via Android Photo Picker, **Search**, **App Library**, **Battery Info**, **Storage Info**) will provide genuine interactive functionality on-device, alongside real OS intent launchers for **Contacts**, **Messages**, **Camera**, and **System Settings**.

---

## 1. Overview & Core Concept

Obsidian Liquid evolves from a single-aesthetic launcher into a dual-flagship smartphone UI ecosystem built in native Kotlin and Jetpack Compose, tuned for 120Hz AMOLED displays (such as the OnePlus 10R 5G on Android 15):

- **Non-Destructive Multi-Theme Core:** Switching between **Obsidian Liquid**, **iOS Inspired**, and **Custom Mix** swaps surface shaders, color palettes, typography roles, icon treatments, and capsule chrome **without** altering placed widgets, Home pages, folders, dock slots, or custom wallpapers.
- **Real OS Capabilities Over Mockups:** Hardware telemetry (battery health/charging, storage, RAM, flashlight torch, audio streams, display modes), Android `AppWidgetHost`, `TelecomManager` + `InCallService`, `NotificationListenerService`, `ContactsContract`, `CallLog`, `MediaSession`, and Open-Meteo weather telemetry all run against genuine Android framework APIs.
- **Explicit Capability Honesty:** Features restricted by Android security architecture (system lock screen replacement, system status-bar/notification-shade replacement, hardware refresh-rate locking beyond OEM panel capabilities, and direct hotspot/cellular toggling without privileged OEM permissions) are surfaced transparently with clear status badges and OS-panel fallbacks.

---

## 2. User Experience & Visual Design

### A. Three-Theme Ecosystem & Theme Studio
- **Theme 1 — Obsidian Liquid (Active Default, Preserved):** Matte AMOLED `#000000`, charcoal smoky glass `#141518`, warm bronze highlights `#CBB698`, crisp titanium borders, and all 5 existing sub-presets untouched.
- **Theme 2 — iOS Inspired (New Independent Theme):**
  - Supports **iOS Dark Glass** and **iOS Light Glass** appearances with multi-layer translucent Liquid Glass cards, subtle top specular highlights, deep 26dp–30dp corner radii, and clean SF-style rounded sans geometry.
  - Introduces an interactive **Dynamic Island-Inspired Capsule** at the top of the Home, Music, Timer, Notification, and Active Call views—expanding smoothly on tap/long-press to reveal active playback, live focus timer, active call timer/controls, or charging status.
- **Theme 3 — Custom Mix:** Per-domain theme composer allowing users to independently assign **Obsidian Liquid** or **iOS Inspired** styling to:
  - Home Screen & Dock
  - Widgets
  - Control Center / Quick Settings
  - Notification Panel
  - Lock Screen Companion
  - Phone & Calling UI
  - App Drawer & App Library
  - Icons, Glass Materials & Typography
- **Theme Studio Upgrades:** Full-card interactive visual previews comparing themes side by side, live **Preview Before Apply** with **Cancel / Revert** snapshot rollback, plus Custom Theme Save, Duplicate, Rename, Delete, and Export/Import.

### B. Home Screen Workspace & Full Edit Mode
- **Complete Drag-and-Drop Grid:** Long-press enters **Home Edit Mode** (subtle jiggle/selection halo on icons, folders, and widgets) supporting dragging **both app icons and widgets** across grid cells and horizontal pages (auto-scrolling near screen edges), with real-time snap-to-grid preview outlines, collision avoidance, and upward swipe-to-cancel position restoration.
- **Interactive Folder Management:** Drop an app onto another app or tap **New Folder** in edit mode to create folders; tap to open an expanding blurred glass folder sheet; rename inline, reorder/add/remove apps, or dissolve empty folders.
- **Icon Appearances & Dock:** Global and per-app icon modes (**Default**, **Dark**, **Clear Glass**, **Tinted**, **Monochrome**), 5 icon shapes, adjustable grid (`3x4` to `6x7`), icon sizing, label typography/visibility, and customizable multi-slot glass dock.

### C. Phone & Calling Experience (`ROLE_DIALER` + `InCallService`)
- **Set Default Dialer Onboarding:** Prompts cleanly with `RoleManager.ROLE_DIALER` and explains runtime permissions (`READ_CONTACTS`, `READ_CALL_LOG`, `CALL_PHONE`, `ANSWER_PHONE_CALLS`, `POST_NOTIFICATIONS`) without blocking launcher use if declined.
- **Five-Tab Phone Hub:**
  1. **Favorites:** Speed-dial starred contacts with initials/photo avatars and one-tap call or contact sheet.
  2. **Recents:** Real `CallLog.Calls` stream grouped by contact/number with Incoming, Outgoing, Missed, and Blocked badges, duration, timestamp, and quick callback.
  3. **Contacts:** Live `ContactsContract` searchable directory with A–Z index, contact detail view, in-app contact creation/editing intents, and phone/SMS quick actions.
  4. **Keypad:** Responsive dual-tone haptic T9 dial pad with live smart-matching against Contacts & Recents, automatic international number formatting, paste/backspace, and direct `TelecomManager.placeCall` launch.
  5. **Voicemail / Quick Actions:** Carrier voicemail dialer shortcut (`voicemail:` / `*86` or telecom voicemail number lookup) and call-blocking/Do Not Disturb quick links.
- **Live Calling Screens (Obsidian Liquid or iOS Inspired Glass):**
  - **Incoming Call Screen & High-Priority Notification:** Full-screen intent + heads-up notification channel with ringtone audio attributes, iOS-inspired **Slide-to-Answer** pill + Decline, Quick Reply SMS presets, and Call-Waiting swap/hold support.
  - **Outgoing & Active Call UI:** Real-time call timer bound to `InCallService.Call` state, caller photo/monogram, Mute, Speaker/Bluetooth/Earpiece audio-route selector (`CallAudioState`), In-Call DTMF Keypad overlay, Hold/Swap for multi-call, and End Call.

### D. Real Notification Companion (`NotificationListenerService`)
- **Permission-First Flow:** Clear status card showing whether Notification Access is granted, with one-tap launch into Android Notification Access Settings and an explicit notice explaining local-only on-device processing.
- **Live Notification Stream:** Reads real active `StatusBarNotification` entries, extracts app icon/title/body/timestamp/actions/progress, groups notifications by application with expand/collapse stacks, and supports **Clear Single**, **Clear All**, and opening the source app via its `PendingIntent`.
- **Notification History & Lock Preview Sync:** Logs dismissed and received notifications locally in Room (with toggle & clear history) and reflects real notification counts and summaries on the Lock Screen Companion and Dynamic Island capsule when enabled.

### E. Control Center / Quick Settings & Tile Editor
- **Dual-Layout Support:** Renders in classic **Obsidian Luxury Panel** or **iOS Inspired Liquid Glass Control Center** (top connectivity/media/brightness-volume clusters with vertical glass sliders).
- **Functional Tiles + Honest Fallbacks:**
  - **Direct Control:** Flashlight (Camera2 Torch), Media Volume (`AudioManager`), Brightness preview + System Display panel, Do Not Disturb (`NotificationManager` policy access prompt), Auto-Rotate (`Settings.System` when `WRITE_SETTINGS` granted, otherwise Display settings), Focus Timer, Music Player, Calculator, Camera, Battery Info, Storage Info.
  - **OS Settings Panels (Android 10+ Restrictions):** Wi-Fi (`Settings.Panel.ACTION_WIFI`), Mobile Data / Internet (`Settings.Panel.ACTION_INTERNET_CONNECTIVITY`), Bluetooth, Airplane Mode, Location, Battery Saver, Hotspot, Screen Recording shortcut—each displaying live telemetry state where readable and opening the exact system panel.
- **Full Tile Customization:** Dedicated **Edit Control Center** sheet allowing drag/arrow reordering, adding/removing tiles, toggling Compact vs Wide (`1x1` / `2x1`) tile sizes, corner shape, icon scale, and glass material preset.

### F. Lock Screen Companion (Preview Mode)
- Explicitly badged as **Lock Screen Companion Preview** (cannot override Android's secure biometric keyguard).
- Depth-layered clock with custom font/weight/color/Y-position, live Open-Meteo weather badge, real notification stack (when `NotificationListenerService` is active) or clean empty state, interactive live music card + Dynamic Island indicator, real battery charging percentage/wattage indicator, Flashlight & Camera bottom triggers, and Always-On Display (AOD) low-luminance dimming preview.

### G. Widget Studio, Wallpaper Studio, App Library & Music Player
- **Widget Studio:** Preserves all **66+ existing custom widgets** and `AppWidgetHost` support, adds an interactive **Habit Tracker** streak widget (`PROD_HABIT_TRACKER`), adds **iOS Liquid Glass** and **Dynamic Island** widget design styles, and enriches the live widget preview/editor with typography, padding, blur, transparency, and border controls.
- **Wallpaper Studio:** Adds **Galaxy** and **Minimal** categories alongside **Nature**, **Dark**, **Abstract**, **Space**, **AMOLED**, and **Monochrome**; adds a one-tap **Wallpaper Dimming** switch alongside scale, X/Y offset, blur, darkening, contrast, brightness, zero-permission Photo Picker Gallery, Restore Previous, and Home/Lock/Both `WallpaperManager` application.
- **App Drawer & App Library:** Adds a segmented toggle between **Grid Drawer** and **iOS-Inspired App Library** (auto-grouped glass category pods such as Social, Productivity, Media, Tools, System, Games with 2x2 quick-launch icons), instant search + shortcut results, hidden/favorite/pin controls, and long-press App Info / Uninstall intents.
- **Music Player:** Preserves real local audio + active `MediaSession` metadata discovery, synchronized animated waveform, shuffle/repeat/seek/volume, plus an iOS-inspired translucent artwork glow card and mini Dynamic Island controller.

### H. Interactive Utility Interfaces
Accessible directly from the Home workspace, Control Center shortcuts, App Drawer, or Customization Center:
1. **Calculator:** Full scientific & standard glass keypad with expression history and live evaluation.
2. **Clock Hub:** World Clock, Interactive Stopwatch (with laps), Countdown Timer, and quick Alarm launcher.
3. **Calendar:** Interactive monthly calendar grid with date selection and local milestone/reminder notes persisted locally.
4. **Gallery:** Zero-permission Photo Picker viewer with dark-glass album strip and quick-set-as-wallpaper action.
5. **Unified Search:** Instant fuzzy filtering across installed apps, contacts (if permitted), widgets, launcher settings, and calculator math expressions (`= 24 * 7`).
6. **Battery & Storage Info Screens:** Real-time voltage, temperature, health, charging source, uptime, internal storage breakdown, and live memory telemetry.
7. **System App Launchers:** One-tap themed shortcuts launching the device's default Messages, Contacts, Camera, and System Settings apps.

### I. Reusable Animation Engine, Per-Target Glass & Font Studios, Refresh Rate System
- **Animation Engine:** Unified motion spec resolver supporting **Natural**, **Smooth**, **Spring**, **Liquid**, **Cinematic**, **Minimal**, plus toggleable **Fade**, **Scale**, and **Slide** modifiers—applied consistently across navigation transitions, modal sheets, Dynamic Island capsule morphing, Control Center reveal, folder opening, and widget placement.
- **Dedicated Glass Material Studio:** Assign any of the 10 glass materials (plus iOS Liquid Glass Light/Dark) **independently** to: **Widgets**, **Dock**, **Search**, **Buttons**, **Panels**, **Notifications**, **Control Center**, and **Dialogs**, with live opacity/blur/border/reflection preview.
- **Icon & Font Studio:** Assign bundled local fonts (**Inter**, **Plus Jakarta Sans**, **Space Grotesk**, **JetBrains Mono**, plus a rounded geometric display font for iOS-style clocks) **per role**: **Clock**, **App Labels**, **Widgets**, and **System UI**, alongside icon pack discovery, shape, clear/dark/tinted/monochrome rendering, and per-app custom overrides.
- **Refresh Rate & FPS System:**
  - Queries real `Display.supportedModes` on the active Android display and lets users pick valid modes (60Hz, 90Hz, 120Hz, 144Hz—**clearly disabling and labeling any rate unsupported by the device display**) via `Window.attributes.preferredDisplayModeId` and Android 15 Adaptive Refresh Rate (`FrameRateCategory` / `preferredFrameRate`).
  - Offers 4 launcher frame-pacing profiles (**Performance**, **Smooth**, **Battery-Friendly**, **Low Power**) adjusting animation cadence, blur intensity, and live visualizer tick rates.
  - Displays a live **Choreographer FPS & Frame-Time Diagnostics** meter (actual measured FPS and P95 frame time, never spoofed).

### J. 17-Section Customization Center & Backup/Restore
- Reorganizes Customization Center into clear themed sections covering all 17 domains:
  1. Theme Studio, 2. Phone & Dialer Settings, 3. Notification Companion & History, 4. Control Center Editor, 5. Lock Screen Customizer, 6. Home Screen & Grid, 7. Dock & Search Bar, 8. App Drawer & App Library, 9. Widget Studio, 10. Wallpaper Studio, 11. Glass Material Studio, 12. Icon Studio, 13. Font & Typography Studio, 14. Animations & Transitions, 15. Gesture Controls, 16. Refresh Rate & FPS Monitor, 17. Backup, Restore & Selective Reset.
- **Selective & Full Backup/Restore:** Export/import full JSON bundles or cherry-pick categories (**Themes & Glass**, **Home & Widgets**, **Control Center & Notifications**, **Phone Preferences**, **Gestures & Animations**, **Wallpaper Config**) plus per-section Reset and Factory Reset.

---

## 3. Key Product Decisions & Trade-Offs

### Android OS Capability Matrix (Transparent Boundaries)
| Feature Area | Capability Tier | Behavior & Constraint |
|---|---|---|
| Home Launcher, Apps Grid, Folders, Widgets, `AppWidgetHost`, Music Player, Dialer (`ROLE_DIALER` / `InCallService`), Calculator, Clock/Timer, Battery/Storage/RAM Telemetry, Display Refresh Mode, Backup/Restore | **Fully Functional** | Backed directly by Android SDK APIs (`LauncherApps`, `AppWidgetHost`, `TelecomManager`, `InCallService`, `ContactsContract`, `CallLog`, `Window.attributes.preferredDisplayModeId`, Room, DataStore). |
| Notification Companion, Flashlight, Media Volume, DND, Auto-Rotate, Wi-Fi/Mobile Data/Bluetooth/Hotspot/Airplane/Screen Record, Live Weather | **Partially Supported by Android** | Notifications require user grant in Notification Listener Settings; Wi-Fi/Cellular/Airplane/Hotspot open Android `Settings.Panel` or `Settings` actions due to non-system app sandbox limits; Auto-Rotate & DND prompt for `WRITE_SETTINGS` / Notification Policy access. |
| Lock Screen Replacement, Global System Status Bar/Shade Override, True OS Blur Behind External Apps | **Preview-Only / Companion** | Android prohibits third-party launchers from replacing the secure keyguard or drawing over the OS shade without privileged system signatures. Implemented as realistic in-app Lock Screen Companion, AOD Preview, and in-launcher Control Center/Notification Panel with clear indicators. |

### Google Play & Permission Safeguards
- **Zero Broad Media Permissions:** Gallery & custom icon pickers strictly use Android Photo Picker (`ActivityResultContracts.PickVisualMedia`), never `READ_EXTERNAL_STORAGE` or `READ_MEDIA_IMAGES`.
- **Just-in-Time Runtime Prompts:** `READ_CONTACTS`, `READ_CALL_LOG`, `CALL_PHONE`, `ANSWER_PHONE_CALLS`, `POST_NOTIFICATIONS`, `ACCESS_COARSE_LOCATION`, `NotificationListenerService`, and `RoleManager.ROLE_DIALER` are requested only when the user opens or enables the corresponding feature, with graceful empty/fallback states if denied.
- **Staged Delivery & Final Audit:** Implementation will follow the 19-stage sequence cleanly (Core Theme Engine & Preservation -> Glass/Font/Animation Studios -> Home Edit & Folders -> Phone/Dialer & `InCallService` -> `NotificationListenerService` & Lock Companion -> Control Center & Refresh Rate -> Widget/Wallpaper/Drawer/Music Upgrades -> Utility Suite -> Customization Center & Backup -> Robolectric & Unit Verification -> 3-Tier Final Capability Audit).

---

## 4. Technical Architecture & Data Strategy

### System Architecture Diagram

```
+-------------------------------------------------------------------------+
|                        JETPACK COMPOSE UI SHELL                         |
|  Home Workspace  |  Phone & InCall UI  |  Control Center & Notifs       |
|  App Library     |  17-Section Studios |  Lock Companion & Utilities    |
+------------------------------------+------------------------------------+
                                     |
                                     v
+-------------------------------------------------------------------------+
|               THEME, MATERIAL & MOTION RESOLVER LAYER                   |
|  Active Theme Mode (Obsidian Liquid | iOS Inspired | Custom Mix)        |
|  Per-Target Glass Material Resolver (8 surfaces) + Dynamic Island State |
|  Per-Role Font Resolver (Clock, Labels, Widgets, UI) + Animation Engine |
+------------------------------------+------------------------------------+
                                     |
                                     v
+-------------------------------------------------------------------------+
|                  VIEWMODELS & TELECOM / MEDIA COORDINATORS              |
|  LauncherViewModel     |  DialerViewModel        |  UtilityViewModel    |
+-------+----------------+------------+------------+----------+-----------+
        |                             |                       |
        v                             v                       v
+------------------------+  +---------------------+  +--------------------+
| PERSISTENCE LAYER      |  | OS TELECOM & NOTIFS |  | HARDWARE & SENSORS |
| DataStore (Settings &  |  | InCallService Impl  |  | Display.Mode & FPS |
|   3-Theme Configs)     |  | TelecomManager      |  |   Choreographer    |
| Room DB (Home Grid,    |  | NotificationListener|  | Camera2 Torch      |
|   Folders, Icon Pack,  |  | ContactsContract &  |  | Battery/Storage/RAM|
|   Notif History,       |  |   CallLog Resolver  |  | MediaSession &     |
|   Habits & Notes)      |  | High-Priority Call  |  |   AppWidgetHost    |
| JSON Selective Backup  |  |   Notification      |  | Open-Meteo API     |
+------------------------+  +---------------------+  +--------------------+
```

### State & Backward-Compatible Schema Strategy
- **Backward Compatibility First:** All existing keys and defaults in `ObsidianLauncherState`, `DefaultPresets.builtInThemes` (`obsidian_original`, `pure_amoled`, `charcoal_glass`, `titanium_silver`, `monochrome`), and `MaterialPreset` (10 presets) remain intact so existing preferences and tests continue functioning seamlessly.
- **Additive State Extensions:**
  - Introduce `ThemeMode` (`OBSIDIAN_LIQUID`, `IOS_INSPIRED`, `CUSTOM_MIX`), `CustomMixAssignment` (per-domain theme selection), `PerTargetGlassConfig` (8 independent UI surfaces + iOS Liquid Glass Light/Dark), `TypographyRoleConfig` (`Clock`, `AppLabel`, `Widget`, `SystemUi`), `ControlCenterTileConfig` (ordered/resizable tile definitions), `IconAppearanceMode` (`DEFAULT`, `DARK`, `CLEAR`, `TINTED`, `MONOCHROME`), `RefreshRateConfig` (selected mode ID + performance profile), and `HomeEditState`.
  - Extend Room schema cleanly via safe migration (or version bump with explicit migration rules) adding `NotificationHistoryEntity`, `HabitTrackerEntity`, `CalendarNoteEntity`, and `ControlCenterCustomState` while keeping `HomeAppPlacementEntity`, `HomeFolderEntity`, `AppIconOverrideEntity`, and `SearchHistoryEntity` untouched.

### Key Interactive Flows
1. **Home Icon & Widget Drag-Drop Flow:** Long-press captures item origin `(page, col, row)` -> finger movement renders floating item + snapped target cell highlight -> edge dwell (`480ms`) flips Home page -> collision check rejects occupied cells -> upward drag beyond workspace boundary cancels and snaps item back cleanly -> valid drop commits to Room/DataStore.
2. **Telecom Call Lifecycle Flow:** Incoming call wakes `InCallService.onCallAdded(call)` -> updates reactive active-call state holder + posts full-screen/heads-up notification on `IMPORTANCE_MAX` ringtone channel -> user swipes to answer or taps Decline/Quick-Reply -> In-Call UI binds `Call.Callback` for live duration, hold, mute, speaker/Bluetooth routing, DTMF tones, and call-waiting swap -> `onCallRemoved` cleanly dismisses screen and triggers call-log refresh.
3. **Notification Mirroring Flow:** Binding `NotificationListenerService` triggers `onListenerConnected()` -> populates live `StateFlow` of grouped active notifications & media metadata -> user clears individual/all entries (`cancelNotification`) and dismissed items archive to Room Notification History if enabled.
4. **Refresh Rate & FPS Flow:** Activity queries `display.supportedModes` -> exposes authentic hardware Hz options -> applying a profile updates `Window.attributes.preferredDisplayModeId`, `Window.isFrameRatePowerSavingsBalanced`, Compose `preferredFrameRate`, and animation/visualizer frame pacing while `Choreographer` measures live frame interval (`actualFps` & `p95Ms`).
