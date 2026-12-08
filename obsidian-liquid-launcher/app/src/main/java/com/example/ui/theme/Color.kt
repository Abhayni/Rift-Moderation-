package com.example.ui.theme

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.core.model.DefaultPresets
import com.example.core.model.GlobalAppearanceConfig
import com.example.core.model.MaterialPreset

/**
 * ORIGINAL OBSIDIAN — Global Liquid Glass color tokens.
 * Strictly monochrome: pure AMOLED black, obsidian surfaces, smoked crystal glass, silver-white highlights.
 */
object OriginalObsidianTokens {
    val PureBlack = Color(0xFF000000)
    val Obsidian = Color(0xFF08090B)
    val DeepSurface = Color(0xFF101113)
    val PrimaryGlass = Color.White.copy(alpha = 0.055f)
    val SecondaryGlass = Color.White.copy(alpha = 0.035f)
    val StrongGlass = Color.White.copy(alpha = 0.10f)
    val GlassBorder = Color.White.copy(alpha = 0.16f)
    val GlassHighlight = Color.White.copy(alpha = 0.25f)
    val PrimaryText = Color(0xFFFFFFFF)
    val SecondaryText = Color(0xFFA0A0A0)
    val DisabledText = Color(0xFF555555)
    val SilverAccent = Color(0xFFE8E8E8)
    val SilverMuted = Color(0xFFC0C0C0)
}

enum class ObsidianGlassMaterial(
    val displayName: String,
    val baseFill: Color,
    val crystalTint: Color,
    val borderAlpha: Float,
    val highlightAlpha: Float,
    val blurRadiusDp: Dp,
    val shadowElevationDp: Dp
) {
    OBSIDIAN_CLEAR(
        displayName = "Obsidian Clear",
        baseFill = Color(0xFF08090B).copy(alpha = 0.34f),
        crystalTint = OriginalObsidianTokens.PrimaryGlass,
        borderAlpha = 0.16f,
        highlightAlpha = 0.25f,
        blurRadiusDp = 10.dp,
        shadowElevationDp = 4.dp
    ),
    OBSIDIAN_SMOKED(
        displayName = "Obsidian Smoked",
        baseFill = Color(0xFF08090B).copy(alpha = 0.72f),
        crystalTint = OriginalObsidianTokens.PrimaryGlass,
        borderAlpha = 0.16f,
        highlightAlpha = 0.20f,
        blurRadiusDp = 16.dp,
        shadowElevationDp = 8.dp
    ),
    OBSIDIAN_FROST(
        displayName = "Obsidian Frost",
        baseFill = Color(0xFF101113).copy(alpha = 0.66f),
        crystalTint = OriginalObsidianTokens.StrongGlass,
        borderAlpha = 0.20f,
        highlightAlpha = 0.25f,
        blurRadiusDp = 24.dp,
        shadowElevationDp = 8.dp
    ),
    OBSIDIAN_CRYSTAL(
        displayName = "Obsidian Crystal",
        baseFill = Color(0xFF08090B).copy(alpha = 0.44f),
        crystalTint = OriginalObsidianTokens.SecondaryGlass,
        borderAlpha = 0.25f,
        highlightAlpha = 0.30f,
        blurRadiusDp = 12.dp,
        shadowElevationDp = 6.dp
    ),
    OBSIDIAN_SOLID(
        displayName = "Obsidian Solid",
        baseFill = Color(0xFF08090B),
        crystalTint = OriginalObsidianTokens.DeepSurface.copy(alpha = 0.85f),
        borderAlpha = 0.14f,
        highlightAlpha = 0.10f,
        blurRadiusDp = 0.dp,
        shadowElevationDp = 10.dp
    )
}

fun MaterialPreset.toObsidianMaterial(): ObsidianGlassMaterial = when (this) {
    MaterialPreset.CLEAR_GLASS, MaterialPreset.MINIMAL_TRANSPARENT -> ObsidianGlassMaterial.OBSIDIAN_CLEAR
    MaterialPreset.SMOKY_GLASS -> ObsidianGlassMaterial.OBSIDIAN_SMOKED
    MaterialPreset.FROSTED_GLASS, MaterialPreset.SOFT_TRANSLUCENT -> ObsidianGlassMaterial.OBSIDIAN_FROST
    MaterialPreset.DARK_CRYSTAL, MaterialPreset.TITANIUM, MaterialPreset.SILVER_GLASS, MaterialPreset.REFLECTIVE_GLASS -> ObsidianGlassMaterial.OBSIDIAN_CRYSTAL
    MaterialPreset.MATTE_BLACK -> ObsidianGlassMaterial.OBSIDIAN_SOLID
}

object ObsidianPalette {
    val ObsidianBlack = OriginalObsidianTokens.PureBlack
    val AmoledBlack = OriginalObsidianTokens.PureBlack
    val DeepObsidian = OriginalObsidianTokens.Obsidian
    val DeepCharcoal = OriginalObsidianTokens.DeepSurface
    val CharcoalSurface = OriginalObsidianTokens.DeepSurface
    val Graphite = OriginalObsidianTokens.DeepSurface
    val ElevatedCharcoal = OriginalObsidianTokens.DeepSurface
    val SmokyGrey = OriginalObsidianTokens.StrongGlass
    val TitaniumSilver = OriginalObsidianTokens.SilverAccent
    val SoftWhite = OriginalObsidianTokens.PrimaryText
    val PureWhite = OriginalObsidianTokens.PrimaryText
    val MutedBronze = OriginalObsidianTokens.PrimaryText
    val WarmBronze = OriginalObsidianTokens.PrimaryText
    val WarmBronzeMuted = OriginalObsidianTokens.SecondaryText
    val SoftGrey = OriginalObsidianTokens.SecondaryText
    val MutedGrey = OriginalObsidianTokens.DisabledText
    val SilverBorder = OriginalObsidianTokens.GlassBorder
    val BrightSilverBorder = OriginalObsidianTokens.GlassHighlight
    val ErrorCrimson = OriginalObsidianTokens.SecondaryText
}

val LocalObsidianAppearance = staticCompositionLocalOf<GlobalAppearanceConfig> {
    DefaultPresets.obsidianOriginalAppearance
}

val LocalGlassMaterialStudio = staticCompositionLocalOf {
    com.example.core.model.GlassMaterialStudioConfig()
}

val LocalTypographyRoles = staticCompositionLocalOf {
    com.example.core.model.TypographyRoleConfig()
}

val LocalEcosystemThemeMode = staticCompositionLocalOf {
    com.example.core.model.ThemeMode.OBSIDIAN_LIQUID
}

fun Long.toComposeColor(): Color = Color(this.toInt())
