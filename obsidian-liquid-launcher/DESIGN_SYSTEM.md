# Obsidian Liquid — Design System Specification

## 1. Visual Identity & Core Palette (`ObsidianPalette`)
Obsidian Liquid implements a dark AMOLED and smoky-glass aesthetic matching the 10-screen reference collage:
- **AMOLED / Primary Background (`ObsidianBlack` / `AmoledBlack`)**: `#000000`
- **Deep Void Surface (`DeepObsidian`)**: `#090A0C`
- **Primary Glass Card Base (`DeepCharcoal` / `CharcoalSurface`)**: `#141518`
- **Secondary Container (`Graphite`)**: `#1C1E23`
- **Elevated Interactive Surface (`ElevatedCharcoal`)**: `#1E2025`
- **Smoky Layer (`SmokyGrey`)**: `#282B32`
- **Titanium Silver Highlight (`TitaniumSilver`)**: `#D6DAE2`
- **Primary Typography & Active Icons (`SoftWhite` / `PureWhite`)**: `#F5F6F8`
- **Warm Bronze Accent (`MutedBronze` / `WarmBronze`)**: `#CBB698` (muted variant `#9F8D74`)
- **Secondary / Subtitles (`SoftGrey` / `MutedGrey`)**: `#A0A4AC` / `#6B6F76`
- **Hairline Borders (`SilverBorder` / `BrightSilverBorder`)**: `rgba(255,255,255,0.16)` / `rgba(255,255,255,0.28)`
- **Destructive / Error (`ErrorCrimson`)**: `#CF6679`

Strictly excluded: neon purple, bright cyan/blue gradients, bright gold, saturated multi-color cards, and excessive bloom.

---

## 2. Theme Profiles & 10 Material Presets (`DefaultPresets`)
### 5 Built-in Themes (`ThemeProfile`)
1. `obsidian_original` (**Obsidian Original**) — `#000000` bg, `#141518` surface, `SMOKY_GLASS`, `#CBB698` warm bronze accent.
2. `pure_amoled` (**Pure AMOLED**) — `#000000` bg, `#08080A` surface, `MATTE_BLACK`, high-contrast `#D4C1A3` accent.
3. `charcoal_glass` (**Charcoal Glass**) — `#0E1013` bg, `#1B1D22` surface, `FROSTED_GLASS`, `#BFA98A` accent.
4. `titanium_silver` (**Titanium Silver**) — `#0B0C0E` bg, `#23262C` surface, `TITANIUM`, `#D6DAE2` silver accent.
5. `monochrome` (**Monochrome**) — `#000000` bg, `#151515` surface, `DARK_CRYSTAL`, `#E2E2E2` neutral accent.

### 10 Material Presets (`MaterialPreset`)
Each preset defines `(transparency, blurIntensity, borderAlpha)` defaults customizable via `GlobalAppearanceConfig`:
1. `SMOKY_GLASS` `(0.62, 0.55, 0.16)`
2. `FROSTED_GLASS` `(0.52, 0.85, 0.22)`
3. `CLEAR_GLASS` `(0.24, 0.35, 0.28)`
4. `DARK_CRYSTAL` `(0.74, 0.45, 0.20)`
5. `MATTE_BLACK` `(0.92, 0.10, 0.12)`
6. `TITANIUM` `(0.70, 0.50, 0.30)`
7. `SILVER_GLASS` `(0.46, 0.65, 0.34)`
8. `REFLECTIVE_GLASS` `(0.42, 0.60, 0.38)`
9. `SOFT_TRANSLUCENT` `(0.36, 0.72, 0.14)`
10. `MINIMAL_TRANSPARENT` `(0.14, 0.18, 0.10)`

---

## 3. Typography System (`Type.kt`)
Bundled local `.ttf` fonts in `res/font/`:
- `Inter` (`R.font.inter`)
- `Plus Jakarta Sans` (`R.font.plus_jakarta_sans`) — default launcher typeface
- `Space Grotesk` (`R.font.space_grotesk`)
- `JetBrains Mono` (`R.font.jetbrains_mono`)
- `System Sans` fallback

`buildObsidianTypography(config: GlobalAppearanceConfig)` dynamically scales `displayLarge` (`64sp`), `displayMedium` (`46sp`), `headlineMedium` (`24sp`), `titleLarge` (`20sp`), `titleMedium` (`16sp`), `bodyLarge` (`15sp`), `bodyMedium` (`13.5sp`), `labelLarge` (`13sp`), and `labelSmall` (`11sp`) using `fontSizeScale` (`0.75f..1.4f`), `fontWeightLevel`, and `letterSpacingSp`.

---

## 4. Glass Engine Architecture (`ObsidianGlassEngine.kt`)
### AGSL Shader + API 24–32 Fallback Evaluation
- Evaluated `skydoves/Cloudy` (`1.0.0-alpha01` alpha snapshot blur) and `styropyr0/PrismalAGSL` (targets `minSdk = 25` and external library coupling).
- Implemented a clean-room `LIQUID_GLASS_AGSL` `RuntimeShader` on **Android 13+ (API 33+)** computing edge refraction rim (`smoothstep(0.14, 0.0, edgeDist)`), diagonal specular highlight, and dynamic alpha blending via `drawWithCache` + `ShaderBrush`.
- On **API 24–32** (or when `agslRefractionEnabled == false` or `MATTE_BLACK`), automatically falls back to hardware-accelerated multi-stop linear gradient + top specular hairline highlight + `BorderStroke` silver rim.

### 8 Standardized Glass Components
1. `ObsidianGlassCard` — Press-reactive (`0.975f`) container with Material ripple, AGSL/fallback glass fill, and dynamic border/corner radius.
2. `ObsidianGlassButton` — Pill CTA (`minimumInteractiveComponentSize()` >= 48dp) supporting filled warm-bronze (`#CBB698`) and dark glass variants.
3. `ObsidianGlassTile` — Control tile (`60.dp` default) with active high-contrast fill and inactive translucent glass state.
4. `ObsidianGlassPanel` — Elevated panel wrapper (`26.dp` radius, `+0.08f` opacity boost) for Companion Panels & Sheets.
5. `ObsidianGlassSlider` — Supports both custom vertical drag-fill bars (`QuickSettingsCompanionScreen` brightness/volume) and horizontal M3 sliders.
6. `ObsidianGlassDialog` — Styled `AlertDialog` bound to `LocalObsidianAppearance` surface and typography tokens.
7. `ObsidianGlassDock` — Dedicated floating rounded glass dock bar used across Home Screen and App Drawer.
8. `ObsidianGlassWidget` — Widget frame backing all built-in Obsidian widgets and `AppWidgetHostView` containers.
