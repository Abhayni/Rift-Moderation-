# Obsidian Liquid — Repository License Audit (Phase 2)

## License Compliance Policy
Obsidian Liquid is built with clean-room, independent Kotlin and Jetpack Compose implementations using official Android SDK APIs. No GPL-licensed source code is copied or linked.

| # | Repository | Verified License | Risk Level for Reuse | Action Taken |
|---|------------|------------------|----------------------|--------------|
| 1 | `LawnchairLauncher/lawnchair` | **Apache-2.0** | Low (Permissive; notice required if copied) | Studied architecture only (`minSdk 26` & AOSP coupling unsuitable); no source copied. |
| 2 | `MM2-0/Kvaesitso` | **GPL-3.0** | **HIGH (Copyleft)** — Incorporating code forces GPL-3.0 on entire app | **Strict Separation:** Studied UX concepts only; **0 lines copied**. |
| 3 | `AurielSolaris/EdenLauncher` | **MIT** | Low (Permissive; notice required if copied) | Studied View/Canvas drag-drop & folder concepts; implemented natively in Compose. |
| 4 | `Galaxy-rio/GraceLauncher` | **GPL-3.0** | **HIGH (Copyleft)** | **Strict Separation:** Studied UX ideas only; **0 lines copied**. |
| 5 | `milkiLabs/launcher` | **GPL-3.0-only** | **HIGH (Copyleft)** | **Strict Separation:** Studied gesture/search UX concepts only; **0 lines copied**. |
| 6 | `clawedcode-git/onyxlauncher` | **No root `LICENSE` file verified** | **HIGH (All Rights Reserved by default)** | **Strict Separation:** No code copied; independent clean-room Room & `appfilter.xml` parser written from ADW/Nova public XML conventions. |
| 7 | `Goooler/Launcher3` (AOSP) | **Apache-2.0** | Low | Referenced official Android SDK `AppWidgetHost` & `LauncherApps` patterns. |
| 8 | `skydoves/Cloudy` | **Apache-2.0** | Low | Evaluated and declined in favor of lightweight AGSL shader approach. |
| 9 | `styropyr0/PrismalAGSL` | **MIT** | Low (`minSdk 25` conflict) | Evaluated; implemented independent `android.graphics.RuntimeShader` AGSL pipeline for `minSdk 24` compatibility. |
| 10 | `android/compose-samples` | **Apache-2.0** | Low | Official Android Compose animation, state, and testing patterns applied. |

## Additional Reference Audit (2026-12-07)

| Repository | Verified License | Reuse Decision |
|---|---|---|
| `nihmadev/ZFL-Launcher` | **GPL-3.0** | iOS-inspired glass, dock, and widget UX studied only; no GPL source copied. |
| `jacksonfdam/UmainLauncher` | **No explicit LICENSE/SPDX file**; README says "Use freely." | Widget movement, resize, grid snapping, and layout persistence studied as an implementation pattern only; no source copied. |
| `milkiLabs/launcher` | **GPL-3.0** | Search, gesture, clipboard, and JSON backup concepts studied only; no GPL source copied. |
| `Galaxy-rio/GraceLauncher` | **GPL-3.0** | Icon, font, wallpaper, and appearance UX studied only; no GPL source copied. |
| `LawnchairLauncher/lawnchair` | **Apache-2.0** | Launcher3 workspace and customization architecture studied; implementation remains native to the existing `com.example` Compose and Room architecture. |

## Lawnchair Motion and Workspace Reference (2026-12-07)

- Verified the repository's current default branch as `16-dev`. Its root `LICENSE.txt` contains the Apache License 2.0 grant and AOSP/Lawnchair copyright notices; GitHub identifies the repository's aggregate license metadata as mixed/other, so individual source-file headers and bundled third-party licenses still apply.
- Reviewed `lawnchair/src/app/lawnchair/gestures/GestureController.kt`, `gestures/VerticalSwipeTouchController.kt`, `gestures/handlers/OpenAppDrawerGestureHandler.kt`, `animation/PhysicsAnimator.kt`, `LauncherStateExtensions.kt`, and `LawnchairAppWidgetHostView.kt`.
- Referenced ideas: central gesture dispatch; touch-slop, velocity and hit-region arbitration; state-driven drawer transitions; physics-aware motion; and explicit Android AppWidget host-view lifecycle handling.
- Obsidian's implementation is independently written with its existing Compose `NavHost`, `ObsidianMotion`, Compose gesture code, and AppWidget host. No Lawnchair code was copied, no third-party dependency was added, and no new license notices are needed for this change.
