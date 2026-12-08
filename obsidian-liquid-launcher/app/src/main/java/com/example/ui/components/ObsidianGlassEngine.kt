package com.example.ui.components

import android.graphics.RuntimeShader
import android.os.Build
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.core.model.GlobalAppearanceConfig
import com.example.core.model.MaterialPreset
import com.example.ui.theme.LocalObsidianAppearance
import com.example.ui.theme.OriginalObsidianTokens
import com.example.ui.theme.toComposeColor
import com.example.ui.theme.toObsidianMaterial

/**
 * Clean-room AGSL Liquid Glass shader (API 33+):
 * Computes subtle edge refraction rim + specular light sweep without expensive full-screen blur.
 */
private const val LIQUID_GLASS_AGSL = """
    uniform float2 uResolution;
    uniform float uReflection;
    uniform float uTransparency;
    uniform float4 uBaseColor;
    uniform float4 uRimColor;

    half4 main(float2 fragCoord) {
        float2 uv = fragCoord / max(uResolution, float2(1.0, 1.0));
        float edgeX = min(uv.x, 1.0 - uv.x);
        float edgeY = min(uv.y, 1.0 - uv.y);
        float edgeDist = min(edgeX, edgeY);
        float rimMask = smoothstep(0.14, 0.0, edgeDist);
        float diagonalSweep = smoothstep(0.0, 1.0, 1.0 - (uv.x * 0.55 + uv.y * 0.75));
        float spec = (rimMask * 0.55 + diagonalSweep * 0.25) * uReflection;
        float4 col = mix(uBaseColor, uRimColor, clamp(spec, 0.0, 0.42));
        col.a = clamp(uTransparency + spec * 0.14, 0.08, 0.96);
        return half4(col);
    }
"""

@Composable
fun Modifier.obsidianGlassBackground(
    appearance: GlobalAppearanceConfig,
    materialType: MaterialPreset = appearance.materialPreset,
    transparency: Float = appearance.glassTransparency,
    blurIntensity: Float = appearance.blurIntensity,
    borderColor: Color = appearance.borderColorHex.toComposeColor().copy(alpha = appearance.borderAlpha),
    borderThickness: Dp = appearance.borderThicknessDp.dp,
    cornerRadius: Dp = appearance.cornerRadiusDp.dp,
    shadowIntensity: Float = appearance.shadowIntensity,
    reflectionIntensity: Float = appearance.reflectionIntensity,
    shapeOverride: Shape? = null,
    surfaceColorOverride: Color? = null
): Modifier {
    val glassSpec = materialType.toObsidianMaterial()
    val shape = shapeOverride ?: RoundedCornerShape(cornerRadius.coerceIn(4.dp, 40.dp))
    val baseColor = surfaceColorOverride ?: appearance.surfaceColorHex.toComposeColor()
    val alpha = transparency.coerceIn(0.08f, 0.96f)
    val shadowDp = maxOf((shadowIntensity * 14f).coerceIn(0f, 16f).dp, glassSpec.shadowElevationDp * shadowIntensity.coerceIn(0.4f, 1f))
    val useAgsl = appearance.agslRefractionEnabled &&
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        materialType != MaterialPreset.MATTE_BLACK

    val shadowMod = if (shadowDp > 0.dp && alpha > 0.18f) {
        Modifier.shadow(
            elevation = shadowDp,
            shape = shape,
            ambientColor = OriginalObsidianTokens.PureBlack.copy(alpha = 0.72f),
            spotColor = OriginalObsidianTokens.PureBlack.copy(alpha = 0.80f)
        )
    } else Modifier

    val glassDrawMod = Modifier.drawWithCache {
        val shader = if (useAgsl) {
            runCatching { RuntimeShader(LIQUID_GLASS_AGSL) }.getOrNull()
        } else null

        val fallbackBrush = Brush.verticalGradient(
            colors = listOf(
                baseColor.copy(alpha = (alpha + 0.06f * reflectionIntensity + blurIntensity * 0.03f).coerceAtMost(0.96f)),
                baseColor.copy(alpha = (alpha * 0.92f).coerceIn(0.06f, 0.95f))
            )
        )

        onDrawBehind {
            if (shader != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                shader.setFloatUniform("uResolution", size.width, size.height)
                shader.setFloatUniform("uReflection", reflectionIntensity.coerceIn(0f, 1f))
                shader.setFloatUniform("uTransparency", alpha)
                shader.setFloatUniform("uBaseColor", baseColor.red, baseColor.green, baseColor.blue, alpha)
                val rimTint = OriginalObsidianTokens.PrimaryText
                shader.setFloatUniform("uRimColor", rimTint.red, rimTint.green, rimTint.blue, 1f)
                drawRect(brush = ShaderBrush(shader))
            } else {
                drawRect(brush = fallbackBrush)
            }

            if (reflectionIntensity > 0.02f && materialType != MaterialPreset.MATTE_BLACK) {
                drawLine(
                    brush = Brush.horizontalGradient(
                        listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = (glassSpec.highlightAlpha * reflectionIntensity.coerceIn(0.35f, 1f)).coerceIn(0.06f, 0.25f)),
                            Color.Transparent
                        )
                    ),
                    start = Offset(size.width * 0.08f, 1.5f),
                    end = Offset(size.width * 0.92f, 1.5f),
                    strokeWidth = 1.5f
                )
            }
        }
    }

    val borderMod = if (borderThickness > 0.dp && borderColor.alpha > 0f) {
        Modifier.border(BorderStroke(borderThickness, borderColor), shape)
    } else Modifier

    return this
        .then(shadowMod)
        .clip(shape)
        .then(glassDrawMod)
        .then(borderMod)
}

@Composable
fun ObsidianGlassCard(
    modifier: Modifier = Modifier,
    appearance: GlobalAppearanceConfig = LocalObsidianAppearance.current,
    materialType: MaterialPreset = appearance.materialPreset,
    transparency: Float = appearance.glassTransparency,
    blurIntensity: Float = appearance.blurIntensity,
    borderColor: Color = appearance.borderColorHex.toComposeColor().copy(alpha = appearance.borderAlpha),
    borderThickness: Dp = appearance.borderThicknessDp.dp,
    cornerRadius: Dp = appearance.cornerRadiusDp.dp,
    shadowIntensity: Float = appearance.shadowIntensity,
    reflectionIntensity: Float = appearance.reflectionIntensity,
    contentPadding: Dp = appearance.internalPaddingDp.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed && onClick != null) 0.975f else 1f, tween(110), label = "glassCardPress")

    val clickMod = if (onClick != null) {
        Modifier.clickable(
            interactionSource = interactionSource,
            indication = ripple(color = Color.White.copy(alpha = 0.18f)),
            onClick = onClick
        )
    } else Modifier

    Box(
        modifier = modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .obsidianGlassBackground(
                appearance = appearance,
                materialType = materialType,
                transparency = transparency,
                blurIntensity = blurIntensity,
                borderColor = borderColor,
                borderThickness = borderThickness,
                cornerRadius = cornerRadius,
                shadowIntensity = shadowIntensity,
                reflectionIntensity = reflectionIntensity
            )
            .then(clickMod)
            .padding(contentPadding),
        content = content
    )
}

@Composable
fun ObsidianGlassButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    filledAccent: Boolean = false,
    appearance: GlobalAppearanceConfig = LocalObsidianAppearance.current
) {
    val accent = appearance.accentColorHex.toComposeColor()
    val primary = appearance.primaryTextColorHex.toComposeColor()
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.96f else 1f, tween(100), label = "glassBtnPress")

    val bgColor = if (filledAccent) accent else appearance.surfaceColorHex.toComposeColor()
    val fgColor = if (filledAccent) OriginalObsidianTokens.PureBlack else primary
    val shape = RoundedCornerShape(50)

    Row(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .obsidianGlassBackground(
                appearance = appearance,
                transparency = if (filledAccent) 0.96f else 0.72f,
                borderThickness = if (filledAccent) 0.dp else 1.dp,
                shapeOverride = shape,
                surfaceColorOverride = bgColor
            )
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = if (filledAccent) Color.Black.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.18f)),
                onClick = onClick
            )
            .padding(horizontal = 18.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = fgColor, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = fgColor,
            maxLines = 1
        )
    }
}

@Composable
fun ObsidianGlassPanel(
    modifier: Modifier = Modifier,
    appearance: GlobalAppearanceConfig = LocalObsidianAppearance.current,
    cornerRadius: Dp = 26.dp,
    contentPadding: Dp = 16.dp,
    content: @Composable BoxScope.() -> Unit
) {
    ObsidianGlassCard(
        modifier = modifier,
        appearance = appearance,
        cornerRadius = cornerRadius,
        contentPadding = contentPadding,
        transparency = (appearance.glassTransparency + 0.08f).coerceAtMost(0.92f),
        content = content
    )
}

@Composable
fun ObsidianGlassTile(
    icon: ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    tileSize: Dp = 60.dp,
    shape: Shape = RoundedCornerShape(50),
    appearance: GlobalAppearanceConfig = LocalObsidianAppearance.current
) {
    val accent = appearance.accentColorHex.toComposeColor()
    val primary = appearance.primaryTextColorHex.toComposeColor()
    val secondary = appearance.secondaryTextColorHex.toComposeColor()
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.94f else 1f, tween(90), label = "tilePress")

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(tileSize)
                .graphicsLayer { scaleX = scale; scaleY = scale }
                .obsidianGlassBackground(
                    appearance = appearance,
                    transparency = if (active) 0.95f else 0.72f,
                    shapeOverride = shape,
                    surfaceColorOverride = if (active) primary else appearance.surfaceColorHex.toComposeColor()
                )
                .clickable(
                    interactionSource = interactionSource,
                    indication = ripple(color = accent),
                    onClick = onClick
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (active) OriginalObsidianTokens.PureBlack else primary,
                modifier = Modifier.size(24.dp)
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(text = label, style = MaterialTheme.typography.labelLarge, color = primary, maxLines = 1)
        if (!subtitle.isNullOrBlank()) {
            Text(text = subtitle, style = MaterialTheme.typography.labelSmall, color = if (active) accent else secondary, maxLines = 1)
        }
    }
}

@Composable
fun ObsidianGlassSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    vertical: Boolean = false,
    icon: ImageVector? = null,
    label: String? = null,
    appearance: GlobalAppearanceConfig = LocalObsidianAppearance.current
) {
    val accent = appearance.accentColorHex.toComposeColor()
    val primary = appearance.primaryTextColorHex.toComposeColor()
    if (vertical) {
        val shape = RoundedCornerShape(24.dp)
        Box(
            modifier = modifier
                .obsidianGlassBackground(appearance = appearance, shapeOverride = shape, transparency = 0.74f)
                .pointerInput(Unit) {
                    detectVerticalDragGestures { change, _ ->
                        change.consume()
                        val fraction = 1f - (change.position.y / size.height.toFloat()).coerceIn(0f, 1f)
                        onValueChange(fraction)
                    }
                }
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .fillMaxHeight(value.coerceIn(0.08f, 1f))
                    .background(accent)
            )
            if (icon != null || label != null) {
                Column(
                    modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (icon != null) {
                        Icon(icon, contentDescription = label, tint = if (value > 0.25f) OriginalObsidianTokens.PureBlack else primary, modifier = Modifier.size(24.dp))
                    }
                    if (!label.isNullOrBlank()) {
                        Text(label, style = MaterialTheme.typography.labelSmall, color = if (value > 0.35f) OriginalObsidianTokens.PureBlack else primary.copy(alpha = 0.8f))
                    }
                }
            }
        }
    } else {
        Slider(
            value = value.coerceIn(0f, 1f),
            onValueChange = onValueChange,
            modifier = modifier,
            colors = SliderDefaults.colors(
                thumbColor = primary,
                activeTrackColor = accent,
                inactiveTrackColor = Color.White.copy(alpha = 0.16f)
            )
        )
    }
}

@Composable
fun ObsidianGlassDialog(
    title: String,
    onDismissRequest: () -> Unit,
    confirmButton: @Composable () -> Unit,
    dismissButton: (@Composable () -> Unit)? = null,
    appearance: GlobalAppearanceConfig = LocalObsidianAppearance.current,
    content: @Composable () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismissRequest,
        containerColor = appearance.surfaceColorHex.toComposeColor().copy(alpha = 0.96f),
        titleContentColor = appearance.primaryTextColorHex.toComposeColor(),
        textContentColor = appearance.secondaryTextColorHex.toComposeColor(),
        title = { Text(title, style = MaterialTheme.typography.titleLarge) },
        text = content,
        confirmButton = confirmButton,
        dismissButton = dismissButton
    )
}

@Composable
fun ObsidianGlassNavigation(
    modifier: Modifier = Modifier,
    appearance: GlobalAppearanceConfig = LocalObsidianAppearance.current,
    content: @Composable RowScope.() -> Unit
) {
    ObsidianGlassCard(
        modifier = modifier.fillMaxWidth(),
        appearance = appearance,
        cornerRadius = 50.dp,
        contentPadding = 8.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
            content = content
        )
    }
}

@Composable
fun ObsidianGlassDock(
    modifier: Modifier = Modifier,
    appearance: GlobalAppearanceConfig = LocalObsidianAppearance.current,
    transparency: Float = appearance.glassTransparency,
    cornerRadius: Dp = 26.dp,
    contentPadding: Dp = 10.dp,
    content: @Composable RowScope.() -> Unit
) {
    val dockStudio = com.example.ui.theme.LocalGlassMaterialStudio.current.dock.takeIf { !it.useGlobal }
    val resolvedAppearance = if (dockStudio != null) {
        appearance.copy(
            materialPreset = dockStudio.preset,
            blurIntensity = dockStudio.blurIntensity,
            borderAlpha = dockStudio.borderAlpha,
            reflectionIntensity = dockStudio.reflectionIntensity,
            surfaceColorHex = dockStudio.tintHex
        )
    } else appearance
    val resolvedAlpha = dockStudio?.transparency ?: transparency
    val resolvedRadius = dockStudio?.cornerRadiusDp?.dp ?: cornerRadius

    ObsidianGlassCard(
        modifier = modifier.fillMaxWidth(),
        appearance = resolvedAppearance,
        transparency = resolvedAlpha,
        cornerRadius = resolvedRadius,
        contentPadding = contentPadding
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().fillMaxHeight(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
            content = content
        )
    }
}

@Composable
fun ObsidianGlassWidget(
    modifier: Modifier = Modifier,
    appearance: GlobalAppearanceConfig = LocalObsidianAppearance.current,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    ObsidianGlassCard(
        modifier = modifier,
        appearance = appearance,
        onClick = onClick,
        content = content
    )
}
