# Obsidian Liquid — Dependency Compatibility Report (Phase 2)

## Existing Project Baseline
- **Android Gradle Plugin (AGP):** `9.1.1`
- **Kotlin:** `2.4.21` (with AGP built-in Kotlin support)
- **KSP:** `2.3.14`
- **Compile SDK / Target SDK:** `36` (Android 16)
- **Minimum SDK:** `24` (Android 7.0)
- **Jetpack Compose BOM:** `2024.09.00`

## Dependency Compatibility Verification

| Dependency | Version in `libs.versions.toml` | Purpose | Compatibility Decision |
|------------|---------------------------------|---------|------------------------|
| `androidx-compose-bom` | `2024.09.00` | UI, Material 3, Animation, Foundation | **Compatible** (Pre-configured) |
| `androidx-navigation-compose` | `2.8.9` | Type-safe & route navigation | **Compatible** (Enabled) |
| `androidx-datastore-preferences` | `1.1.7` | Theme, appearance & studio preferences | **Compatible** (Enabled) |
| `androidx-room-runtime` / `room-ktx` / `room-compiler` (KSP) | `2.7.0` | Structured home items, folders, icon overrides, search history | **Compatible** (Pre-configured in catalog; re-enabled with KSP `2.3.14`) |
| `coil-compose` | `2.7.0` | Local image & custom icon loading | **Compatible** (Enabled) |
| `retrofit` + `converter-moshi` + `moshi-kotlin` | `2.12.0` / `1.15.2` | Open-Meteo real weather & JSON backup | **Compatible** (Enabled) |
| `robolectric` | `4.16.1` | Local JVM & Compose UI tests | **Compatible** (Configured with SDK 36) |
| `skydoves/Cloudy` | `1.0.0-alpha01` | Blur / glassmorphism | **Not Added** — Alpha KMP dependency; heavy full-screen blur risk on 120Hz. |
| `styropyr0/PrismalAGSL` | GitHub (`minSdk 25`) | AGSL liquid glass shaders | **Not Added as Dependency** — `minSdk 25` conflicts with project `minSdk 24`. Implemented clean-room AGSL `RuntimeShader` (`API 33+`) with `API 24–32` fallback directly in Kotlin. |
| `Lawnchair` / `Kvaesitso` / `EdenLauncher` / `GraceLauncher` / `Milki` / `Onyx` | N/A (Full apps) | Launcher reference architectures | **Not Added as Dependencies** — Full applications, not libraries; several carry GPL-3.0 or higher minSdk (`26`/`29`). |
