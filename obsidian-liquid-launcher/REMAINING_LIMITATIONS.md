# Obsidian Liquid — Remaining OS & Environment Limitations

1. **Android System Companion Panels (`NotificationPanel` & `QuickSettings`)**:
   - Standard third-party Android apps (including custom home launchers without privileged `STATUS_BAR_SERVICE` / OEM system signatures) cannot intercept or replace Android's native status bar notification shade or system Quick Settings toggles (e.g., Wi-Fi, Bluetooth, Airplane Mode).
   - Obsidian Liquid faithfully renders matching companion screens (`NotificationCompanionScreen`, `QuickSettingsCompanionScreen`, `LockScreenPreviewScreen`), labels demo items transparently, provides real hardware flashlight (`CameraManager.setTorchMode`) and media volume (`AudioManager.setStreamVolume`) control, and routes protected toggles to official Android Settings panels.

2. **Third-Party System `AppWidgetHost` Binding Without Default Home Role**:
   - Hosting third-party `AppWidgetHostView` widgets requires explicit user grant via `AppWidgetManager.ACTION_APPWIDGET_BIND` when the app is not set as the system default Home launcher or when OEM restrictions apply. Custom Obsidian widgets work unconditionally on all devices.

3. **Device-Specific Visual Verification**:
   - In this cloud execution environment there is no live ADB/streaming emulator session accessible to the agent; UI layout and navigation were verified via Compose + Robolectric (`w411dp-h915dp`, SDK 36) and full APK compilation (`compile_applet`). Physical OnePlus 10R 5G (OxygenOS 15 / Android 15) 120Hz frame pacing and live `RuntimeShader` rendering should be inspected on-device via the AI Studio streaming preview or exported APK.
