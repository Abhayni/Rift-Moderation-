package com.example.ui.shade

import android.graphics.RuntimeShader
import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.core.model.WallpaperConfig
import com.example.ui.components.WallpaperBackdrop

/**
 * Samsung One UI 7 x Liquid Glass x AMOLED Black color tokens & material primitives.
 * Shared background blur is rendered once in [GlassBackground]; individual cards use
 * lightweight translucent dark glass surfaces + hairline specular borders for 120Hz fluidity.
 */
object OneUiShadeTokens {
    val Background = Color(0xFF000000)
    val PrimarySurface = Color(0xFF08090B)
    val SecondarySurface = Color(0xFF101113)
    val ActiveSurface = Color(0xFF34363A)
    val AccentBlue = Color(0xFFFFFFFF)
    val ActiveOnBlue = Color(0xFF000000)
    val PrimaryText = Color(0xFFFFFFFF)
    val SecondaryText = Color(0xFFA0A0A0)
    val InactiveIcon = Color(0xFF555555)
    val BorderSubtle = Color.White.copy(alpha = 0.16f)
    val BorderElevated = Color.White.copy(alpha = 0.25f)
    val SpecularHighlight = Color.White.copy(alpha = 0.25f)
    val EmeraldActive = Color(0xFFFFFFFF)
    val AmberWarning = Color(0xFFE0E0E0)
    val CrimsonDismiss = Color(0xFFA0A0A0)
}

private const val ONE_UI_GLASS_SHADER = """
    uniform float2 uResolution;
    uniform float uTransparency;
    uniform float4 uBaseColor;
    uniform float4 uHighlightColor;

    half4 main(float2 fragCoord) {
        float2 uv = fragCoord / max(uResolution, float2(1.0, 1.0));
        float topRim = smoothstep(0.18, 0.0, uv.y);
        float edgeDist = min(min(uv.x, 1.0 - uv.x), min(uv.y, 1.0 - uv.y));
        float edgeRim = smoothstep(0.08, 0.0, edgeDist);
        float sheen = topRim * 0.14 + edgeRim * 0.18;
        float4 col = mix(uBaseColor, uHighlightColor, clamp(sheen, 0.0, 0.20));
        col.a = clamp(uTransparency + sheen * 0.08, 0.35, 0.94);
        return half4(col);
    }
"""

/**
 * Optimized single-pass blurred wallpaper + AMOLED dark glass scrim for the entire shade.
 */
@Composable
fun GlassBackground(
    wallpaper: WallpaperConfig,
    shadeProgress: Float,
    maxBlurDp: Float = 26f,
    modifier: Modifier = Modifier
) {
    val reveal = shadeProgress.coerceIn(0f, 1f)
    val stage2Boost = (shadeProgress - 1f).coerceIn(0f, 1f)
    val blurDp = (reveal * maxBlurDp + stage2Boost * 6f).coerceIn(0f, 34f)
    val dimAlpha = (reveal * 0.60f + stage2Boost * 0.16f).coerceIn(0f, 0.84f)

    Box(modifier = modifier.fillMaxSize()) {
        WallpaperBackdrop(
            wallpaper = wallpaper,
            extraBlurDp = blurDp,
            extraDimAlpha = dimAlpha
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            OneUiShadeTokens.Background.copy(alpha = (0.38f + stage2Boost * 0.20f) * reveal),
                            OneUiShadeTokens.Background.copy(alpha = (0.58f + stage2Boost * 0.18f) * reveal)
                        )
                    )
                )
        )
    }
}

/**
 * Lightweight One UI 7 Liquid Glass card modifier (no per-card RenderEffect blur).
 */
@Composable
fun Modifier.oneUiGlassCard(
    shape: Shape,
    surfaceColor: Color = OneUiShadeTokens.PrimarySurface,
    transparency: Float = 0.78f,
    borderAlpha: Float = 0.14f,
    elevationDp: Dp = 6.dp,
    useAgsl: Boolean = true
): Modifier {
    val alpha = transparency.coerceIn(0.35f, 0.96f)
    val borderBrush = Brush.verticalGradient(
        colors = listOf(
            Color.White.copy(alpha = (borderAlpha * 1.35f).coerceIn(0.06f, 0.32f)),
            Color.White.copy(alpha = (borderAlpha * 0.45f).coerceIn(0.03f, 0.16f))
        )
    )

    val drawMod = Modifier.drawWithCache {
        val shader = if (useAgsl && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            runCatching { RuntimeShader(ONE_UI_GLASS_SHADER) }.getOrNull()
        } else null

        val fallbackBrush = Brush.verticalGradient(
            colors = listOf(
                surfaceColor.copy(alpha = (alpha + 0.05f).coerceAtMost(0.96f)),
                surfaceColor.copy(alpha = (alpha * 0.94f).coerceIn(0.32f, 0.94f))
            )
        )

        onDrawBehind {
            if (shader != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                shader.setFloatUniform("uResolution", size.width, size.height)
                shader.setFloatUniform("uTransparency", alpha)
                shader.setFloatUniform("uBaseColor", surfaceColor.red, surfaceColor.green, surfaceColor.blue, alpha)
                shader.setFloatUniform("uHighlightColor", 1f, 1f, 1f, 1f)
                drawRect(ShaderBrush(shader))
            } else {
                drawRect(fallbackBrush)
            }

            drawLine(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color.Transparent,
                        OneUiShadeTokens.SpecularHighlight,
                        Color.Transparent
                    )
                ),
                start = Offset(size.width * 0.10f, 1f),
                end = Offset(size.width * 0.90f, 1f),
                strokeWidth = 1.2f
            )
        }
    }

    val shadowMod = if (elevationDp > 0.dp) {
        Modifier.shadow(
            elevation = elevationDp,
            shape = shape,
            ambientColor = Color.Black.copy(alpha = 0.65f),
            spotColor = Color.Black.copy(alpha = 0.72f)
        )
    } else Modifier

    return this
        .then(shadowMod)
        .clip(shape)
        .then(drawMod)
        .border(BorderStroke(0.85.dp, borderBrush), shape)
}
