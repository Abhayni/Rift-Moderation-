package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.core.model.GlobalAppearanceConfig
import com.example.core.model.MaterialPreset
import com.example.ui.theme.LocalObsidianAppearance
import com.example.ui.theme.toComposeColor

@Composable
fun ObsidianGlassSurface(
    modifier: Modifier = Modifier,
    appearance: GlobalAppearanceConfig = LocalObsidianAppearance.current,
    glassTarget: com.example.core.model.GlassTargetSurface? = null,
    materialOverride: MaterialPreset? = null,
    surfaceColorOverride: Color? = null,
    transparencyOverride: Float? = null,
    borderAlphaOverride: Float? = null,
    borderThicknessOverride: Float? = null,
    cornerRadiusOverride: Float? = null,
    reflectionOverride: Float? = null,
    contentPadding: Dp? = null,
    shapeOverride: Shape? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val targetOverride = glassTarget?.let { com.example.ui.theme.LocalGlassMaterialStudio.current.styleFor(it) }
        ?.takeIf { !it.useGlobal }

    val preset = materialOverride ?: targetOverride?.preset ?: appearance.materialPreset
    val radius = (cornerRadiusOverride ?: targetOverride?.cornerRadiusDp ?: appearance.cornerRadiusDp).coerceIn(4f, 40f).dp
    val alpha = (transparencyOverride ?: targetOverride?.transparency ?: appearance.glassTransparency).coerceIn(0.08f, 0.96f)
    val borderAlpha = (borderAlphaOverride ?: targetOverride?.borderAlpha ?: appearance.borderAlpha).coerceIn(0f, 0.7f)
    val borderWidth = (borderThicknessOverride ?: appearance.borderThicknessDp).coerceIn(0f, 3f).dp
    val reflection = (reflectionOverride ?: targetOverride?.reflectionIntensity ?: appearance.reflectionIntensity).coerceIn(0f, 1f)
    val blurVal = targetOverride?.blurIntensity ?: appearance.blurIntensity
    val resolvedSurfaceColor = surfaceColorOverride ?: targetOverride?.tintHex?.toComposeColor()
    val borderColor = appearance.borderColorHex.toComposeColor().copy(alpha = borderAlpha)
    val pad = contentPadding ?: appearance.internalPaddingDp.coerceIn(0f, 32f).dp

    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && onClick != null) 0.98f else 1f,
        animationSpec = tween(100),
        label = "glassPress"
    )

    val clickModifier = if (onClick != null) {
        Modifier.clickable(
            interactionSource = interactionSource,
            indication = ripple(color = Color.White.copy(alpha = 0.18f)),
            onClick = onClick
        )
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .obsidianGlassBackground(
                appearance = appearance,
                materialType = preset,
                transparency = alpha,
                blurIntensity = blurVal,
                borderColor = borderColor,
                borderThickness = borderWidth,
                cornerRadius = radius,
                shadowIntensity = appearance.shadowIntensity,
                reflectionIntensity = reflection,
                shapeOverride = shapeOverride,
                surfaceColorOverride = resolvedSurfaceColor
            )
            .then(clickModifier)
            .padding(pad),
        content = content
    )
}
