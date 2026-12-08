package com.example.ui.components

import android.graphics.RuntimeShader
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.core.model.ObsidianLauncherState
import com.example.ui.theme.ObsidianMotion

/**
 * OLED Black + Titanium Glass + Samsung-inspired Blue tokens implementing
 * the `premium-android-phone-ui` reusable design system skill.
 */
object PhoneDesignTokens {
    val OledCanvas = Color(0xFF000000)
    val OledElevated = Color(0xFF08090B)
    val TitaniumSurface = Color(0xFF101113)
    val TitaniumSurfaceLight = Color(0xFF101113)
    val SamsungBlue = Color(0xFFFFFFFF)
    val SamsungBlueSoft = Color(0xFFE0E0E0)
    val CallEmerald = Color(0xFFFFFFFF)
    val EndCrimson = Color(0xFFA0A0A0)
    val HoldAmber = Color(0xFFE0E0E0)
    val TextPrimary = Color(0xFFFFFFFF)
    val TextSecondary = Color(0xFFA0A0A0)
    val TextPrimaryLight = Color(0xFFFFFFFF)
    val TextSecondaryLight = Color(0xFFA0A0A0)
}

private const val TITANIUM_GLASS_SHADER = """
    uniform float2 uResolution;
    uniform float uTransparency;
    uniform float4 uBaseColor;
    uniform float4 uAccentTint;

    half4 main(float2 fragCoord) {
        float2 uv = fragCoord / max(uResolution, float2(1.0, 1.0));
        float topRim = smoothstep(0.22, 0.0, uv.y);
        float edgeRim = smoothstep(0.10, 0.0, min(min(uv.x, 1.0 - uv.x), min(uv.y, 1.0 - uv.y)));
        float specular = topRim * 0.22 + edgeRim * 0.26;
        float4 col = mix(uBaseColor, uAccentTint, clamp(specular, 0.0, 0.32));
        col.a = clamp(uTransparency + specular * 0.12, 0.12, 0.94);
        return half4(col);
    }
"""

@Composable
fun rememberReducedMotion(state: ObsidianLauncherState? = null): Boolean {
    val context = LocalContext.current
    val sysScale = remember(context) {
        runCatching {
            Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
        }.getOrDefault(1f)
    }
    val userDisabled = state?.animationStudio?.globalAnimationsEnabled == false
    return sysScale <= 0.01f || userDisabled
}

@Composable
fun Modifier.titaniumGlass(
    shape: Shape,
    isLightSurface: Boolean = false,
    transparency: Float = 0.76f,
    borderAlpha: Float = 0.18f,
    accentRim: Color = Color.White,
    tintOverride: Color? = null
): Modifier {
    val base = tintOverride ?: PhoneDesignTokens.TitaniumSurface
    val borderTop = accentRim.copy(alpha = borderAlpha.coerceIn(0.10f, 0.35f))
    val borderBottom = Color.White.copy(alpha = (borderAlpha * 0.42f).coerceIn(0.05f, 0.16f))

    val drawGlass = Modifier.drawWithCache {
        val shader = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            runCatching { RuntimeShader(TITANIUM_GLASS_SHADER) }.getOrNull()
        } else null

        val fallback = Brush.verticalGradient(
            colors = listOf(
                base.copy(alpha = (transparency + 0.08f).coerceAtMost(0.94f)),
                base.copy(alpha = (transparency * 0.90f).coerceIn(0.18f, 0.90f))
            )
        )

        onDrawBehind {
            if (shader != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                shader.setFloatUniform("uResolution", size.width, size.height)
                shader.setFloatUniform("uTransparency", transparency.coerceIn(0.12f, 0.92f))
                shader.setFloatUniform("uBaseColor", base.red, base.green, base.blue, transparency)
                shader.setFloatUniform("uAccentTint", accentRim.red, accentRim.green, accentRim.blue, 1f)
                drawRect(ShaderBrush(shader))
            } else {
                drawRect(fallback)
            }

            // Subtle top specular hairline reflection
            drawLine(
                brush = Brush.horizontalGradient(
                    listOf(Color.Transparent, Color.White.copy(alpha = if (isLightSurface) 0.55f else 0.24f), Color.Transparent)
                ),
                start = Offset(size.width * 0.08f, 1.2f),
                end = Offset(size.width * 0.92f, 1.2f),
                strokeWidth = 1.2f
            )
        }
    }

    return this
        .clip(shape)
        .then(drawGlass)
        .border(
            BorderStroke(0.85.dp, Brush.verticalGradient(listOf(borderTop, borderBottom))),
            shape
        )
}

@Composable
fun PhoneContactAvatar(
    name: String,
    photoUri: String?,
    sizeDp: Dp = 42.dp,
    accent: Color = PhoneDesignTokens.SamsungBlue,
    isLight: Boolean = false
) {
    val shape = CircleShape
    val initial = name.trim().firstOrNull()?.uppercase() ?: "#"
    val textColor = if (isLight) PhoneDesignTokens.TextPrimaryLight else PhoneDesignTokens.TextPrimary

    Box(
        modifier = Modifier
            .size(sizeDp)
            .clip(shape)
            .background(
                Brush.linearGradient(
                    listOf(
                        Color.White.copy(alpha = 0.12f),
                        Color(0xFF101113)
                    )
                )
            )
            .border(0.85.dp, Color.White.copy(alpha = 0.16f), shape),
        contentAlignment = Alignment.Center
    ) {
        if (!photoUri.isNullOrBlank()) {
            AsyncImage(
                model = Uri.parse(photoUri),
                contentDescription = name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize()
            )
        } else {
            Text(
                text = initial,
                fontSize = (sizeDp.value * 0.40f).sp,
                fontWeight = FontWeight.Medium,
                color = textColor
            )
        }
    }
}

data class PhoneNavTabItem(
    val id: String,
    val label: String,
    val icon: ImageVector,
    val testTag: String
)

@Composable
fun PhoneFloatingGlassNavBar(
    tabs: List<PhoneNavTabItem>,
    selectedId: String,
    onSelect: (String) -> Unit,
    isLight: Boolean,
    reducedMotion: Boolean,
    modifier: Modifier = Modifier
) {
    val accent = PhoneDesignTokens.SamsungBlue
    val primaryText = if (isLight) PhoneDesignTokens.TextPrimaryLight else PhoneDesignTokens.TextPrimary
    val secondaryText = if (isLight) PhoneDesignTokens.TextSecondaryLight else PhoneDesignTokens.TextSecondary
    val pillShape = RoundedCornerShape(32.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        // Subtle ambient backdrop depth layer behind the floating bar (API 31+ RenderEffect blur)
        val glowMod = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Modifier
                .matchParentSize()
                .padding(horizontal = 12.dp, vertical = 2.dp)
                .blur(18.dp)
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = 0.08f),
                            Color.Transparent
                        )
                    ),
                    pillShape
                )
        } else {
            Modifier.matchParentSize()
        }
        Box(modifier = glowMod)

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .titaniumGlass(
                    shape = pillShape,
                    isLightSurface = isLight,
                    transparency = if (isLight) 0.86f else 0.80f,
                    borderAlpha = 0.22f
                )
                .padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            tabs.forEach { tab ->
                val selected = tab.id == selectedId
                val pillAlpha by animateFloatAsState(
                    targetValue = if (selected) 1f else 0f,
                    animationSpec = if (reducedMotion) tween(1) else spring(dampingRatio = 0.82f, stiffness = 500f),
                    label = "tabPillAlpha"
                )
                val iconTint by animateColorAsState(
                    targetValue = if (selected) accent else secondaryText,
                    animationSpec = if (reducedMotion) tween(1) else tween(180),
                    label = "tabTint"
                )
                val itemScale by animateFloatAsState(
                    targetValue = if (selected) 1.03f else 1f,
                    animationSpec = if (reducedMotion) tween(1) else spring(dampingRatio = 0.78f, stiffness = 520f),
                    label = "tabScale"
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .graphicsLayer { scaleX = itemScale; scaleY = itemScale }
                        .clip(RoundedCornerShape(24.dp))
                        .background(Color.White.copy(alpha = 0.10f * pillAlpha))
                        .clickable(
                            role = Role.Tab,
                            onClick = { onSelect(tab.id) }
                        )
                        .padding(horizontal = 4.dp, vertical = 7.dp)
                        .testTag(tab.testTag),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = tab.icon,
                        contentDescription = tab.label,
                        tint = iconTint,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = tab.label,
                        fontSize = 10.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        color = if (selected) primaryText else secondaryText,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DialpadKeyButton(
    digit: String,
    letters: String,
    isLight: Boolean,
    reducedMotion: Boolean,
    state: ObsidianLauncherState,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    sizeDp: Dp = 72.dp,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.93f else 1f,
        animationSpec = if (reducedMotion) tween(1) else ObsidianMotion.floatSpec(state.animationStudio, state.refreshRate),
        label = "dialKeyScale"
    )
    val primaryText = if (isLight) PhoneDesignTokens.TextPrimaryLight else PhoneDesignTokens.TextPrimary
    val secondaryText = if (isLight) PhoneDesignTokens.TextSecondaryLight else PhoneDesignTokens.TextSecondary

    Box(
        modifier = modifier
            .size(sizeDp)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .titaniumGlass(
                shape = CircleShape,
                isLightSurface = isLight,
                transparency = if (isLight) 0.78f else 0.68f,
                borderAlpha = if (pressed) 0.34f else 0.16f
            )
            .combinedClickable(
                interactionSource = interactionSource,
                indication = ripple(color = Color.White.copy(alpha = 0.22f)),
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                },
                onLongClick = if (onLongClick != null) {
                    {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onLongClick()
                    }
                } else null
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = digit,
                fontSize = 27.sp,
                fontWeight = FontWeight.Light,
                color = primaryText
            )
            if (letters.isNotEmpty()) {
                Text(
                    text = letters,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 1.2.sp,
                    color = secondaryText
                )
            }
        }
    }
}

@Composable
fun PhoneFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    isLight: Boolean,
    modifier: Modifier = Modifier
) {
    val accent = PhoneDesignTokens.SamsungBlue
    val primaryText = if (isLight) PhoneDesignTokens.TextPrimaryLight else PhoneDesignTokens.TextPrimary
    val secondaryText = if (isLight) PhoneDesignTokens.TextSecondaryLight else PhoneDesignTokens.TextSecondary
    val shape = RoundedCornerShape(50)

    Box(
        modifier = modifier
            .defaultMinSize(minHeight = 40.dp)
            .titaniumGlass(
                shape = shape,
                isLightSurface = false,
                transparency = if (selected) 0.88f else 0.55f,
                borderAlpha = if (selected) 0.28f else 0.16f,
                accentRim = Color.White,
                tintOverride = if (selected) Color.White else null
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = if (selected) Color.Black else secondaryText,
            maxLines = 1
        )
    }
}

@Composable
fun PhoneActionCircle(
    icon: ImageVector,
    label: String,
    active: Boolean,
    enabled: Boolean = true,
    isLight: Boolean = false,
    reducedMotion: Boolean = false,
    sizeDp: Dp = 62.dp,
    containerOverride: Color? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.93f else 1f,
        animationSpec = if (reducedMotion) tween(1) else spring(dampingRatio = 0.78f, stiffness = 540f),
        label = "callCircleScale"
    )
    val accent = PhoneDesignTokens.SamsungBlue
    val bgTint = when {
        containerOverride != null -> containerOverride
        active -> accent
        else -> null
    }
    val iconTint = when {
        !enabled -> Color(0xFF555555)
        containerOverride != null -> {
            val lum = 0.299f * containerOverride.red + 0.587f * containerOverride.green + 0.114f * containerOverride.blue
            if (lum > 0.5f) Color.Black else Color.White
        }
        active -> Color.Black
        else -> PhoneDesignTokens.TextPrimary
    }

    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = modifier) {
        Box(
            modifier = Modifier
                .size(sizeDp)
                .graphicsLayer { scaleX = scale; scaleY = scale }
                .titaniumGlass(
                    shape = CircleShape,
                    isLightSurface = isLight,
                    transparency = when {
                        containerOverride != null -> 0.94f
                        active -> 0.90f
                        else -> 0.68f
                    },
                    borderAlpha = if (active) 0.45f else 0.20f,
                    tintOverride = bgTint
                )
                .clickable(
                    enabled = enabled,
                    interactionSource = interactionSource,
                    indication = ripple(color = accent),
                    onClick = onClick
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = iconTint,
                modifier = Modifier.size(25.dp)
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (enabled) PhoneDesignTokens.TextPrimary.copy(alpha = 0.85f) else PhoneDesignTokens.TextSecondary.copy(alpha = 0.5f),
            maxLines = 1
        )
    }
}
