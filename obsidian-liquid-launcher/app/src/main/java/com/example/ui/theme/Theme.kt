package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.core.model.DefaultPresets
import com.example.core.model.GlobalAppearanceConfig

@Composable
fun ObsidianLiquidTheme(
    appearance: GlobalAppearanceConfig = DefaultPresets.obsidianOriginalAppearance,
    themeMode: com.example.core.model.ThemeMode = com.example.core.model.ThemeMode.OBSIDIAN_LIQUID,
    glassMaterials: com.example.core.model.GlassMaterialStudioConfig = com.example.core.model.GlassMaterialStudioConfig(),
    typographyRoles: com.example.core.model.TypographyRoleConfig = com.example.core.model.TypographyRoleConfig(),
    content: @Composable () -> Unit
) {
    val bgColor = remember(appearance.backgroundColorHex) { appearance.backgroundColorHex.toComposeColor() }
    val surfaceColor = remember(appearance.surfaceColorHex) { appearance.surfaceColorHex.toComposeColor() }
    val accentColor = remember(appearance.accentColorHex) { appearance.accentColorHex.toComposeColor() }
    val primaryText = remember(appearance.primaryTextColorHex) { appearance.primaryTextColorHex.toComposeColor() }
    val secondaryText = remember(appearance.secondaryTextColorHex) { appearance.secondaryTextColorHex.toComposeColor() }
    val isLight = remember(appearance.backgroundColorHex) {
        val luminance = (0.299f * bgColor.red + 0.587f * bgColor.green + 0.114f * bgColor.blue)
        luminance > 0.55f
    }

    val colorScheme = remember(appearance, isLight) {
        if (isLight) {
            androidx.compose.material3.lightColorScheme(
                primary = accentColor,
                onPrimary = OriginalObsidianTokens.PureBlack,
                secondary = OriginalObsidianTokens.SilverMuted,
                onSecondary = primaryText,
                tertiary = OriginalObsidianTokens.SecondaryText,
                background = bgColor,
                onBackground = primaryText,
                surface = surfaceColor,
                onSurface = primaryText,
                surfaceVariant = OriginalObsidianTokens.DeepSurface,
                onSurfaceVariant = secondaryText,
                outline = OriginalObsidianTokens.GlassBorder,
                error = OriginalObsidianTokens.SecondaryText
            )
        } else {
            darkColorScheme(
                primary = accentColor,
                onPrimary = OriginalObsidianTokens.PureBlack,
                secondary = OriginalObsidianTokens.SilverMuted,
                onSecondary = primaryText,
                tertiary = OriginalObsidianTokens.SilverAccent,
                background = bgColor,
                onBackground = primaryText,
                surface = surfaceColor,
                onSurface = primaryText,
                surfaceVariant = OriginalObsidianTokens.DeepSurface,
                onSurfaceVariant = secondaryText,
                outline = appearance.borderColorHex.toComposeColor().copy(alpha = appearance.borderAlpha),
                error = OriginalObsidianTokens.SecondaryText
            )
        }
    }

    val effectiveSystemFont = if (themeMode == com.example.core.model.ThemeMode.OBSIDIAN_LIQUID) {
        appearance.fontFamily
    } else {
        typographyRoles.systemUiFont
    }

    val typography = remember(effectiveSystemFont, appearance.fontSizeScale, appearance.fontWeightLevel, appearance.letterSpacingSp) {
        buildObsidianTypography(appearance.copy(fontFamily = effectiveSystemFont))
    }

    val shapes = remember(appearance.cornerRadiusDp) {
        val r = appearance.cornerRadiusDp.coerceIn(6f, 36f).dp
        Shapes(
            small = RoundedCornerShape((appearance.cornerRadiusDp * 0.55f).coerceIn(6f, 20f).dp),
            medium = RoundedCornerShape(r),
            large = RoundedCornerShape((appearance.cornerRadiusDp * 1.25f).coerceIn(10f, 40f).dp)
        )
    }

    CompositionLocalProvider(
        LocalObsidianAppearance provides appearance,
        LocalGlassMaterialStudio provides glassMaterials,
        LocalTypographyRoles provides typographyRoles,
        LocalEcosystemThemeMode provides themeMode
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = shapes,
            content = content
        )
    }
}
