package com.example.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesomeMotion
import androidx.compose.material.icons.rounded.BlurLinear
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.model.AnimationStudioConfig
import com.example.core.model.AnimationStyle
import com.example.core.model.EasingOption
import com.example.core.model.ObsidianLauncherState
import com.example.data.WallpaperCatalog
import com.example.ui.components.ObsidianActionPill
import com.example.ui.components.ObsidianFilterChip
import com.example.ui.components.ObsidianGlassSurface
import com.example.ui.components.ObsidianHeaderBar
import com.example.ui.components.ObsidianSliderRow
import com.example.ui.components.ObsidianToggleRow
import com.example.ui.components.ProceduralWallpaperCanvas
import com.example.ui.theme.toComposeColor
import kotlin.math.roundToInt

@Composable
fun AnimationStudioScreen(
    state: ObsidianLauncherState,
    onUpdateConfig: ((AnimationStudioConfig) -> AnimationStudioConfig) -> Unit,
    onApplyAndNotify: () -> Unit,
    onBack: () -> Unit
) {
    val cfg = state.animationStudio
    val a = state.appearance
    val accent = a.accentColorHex.toComposeColor()
    val primaryText = a.primaryTextColorHex.toComposeColor()
    val secondaryText = a.secondaryTextColorHex.toComposeColor()

    var previewExpanded by remember { mutableStateOf(false) }
    var wakePreviewMode by remember { mutableStateOf(false) }
    var selectedBackdropIndex by remember { mutableStateOf(0) }
    val stripWallpapers = remember { WallpaperCatalog.items.take(5) }

    val effectiveDuration = if (!cfg.globalAnimationsEnabled) 1 else (cfg.durationMs / cfg.speedMultiplier.coerceIn(0.4f, 2.0f)).roundToInt().coerceIn(80, 900)
    val previewScale by animateFloatAsState(
        targetValue = if (!cfg.globalAnimationsEnabled || previewExpanded) 1.0f else cfg.scaleAmount.coerceIn(0.75f, 1.0f),
        animationSpec = if (cfg.easing == EasingOption.SPRING_BOUNCE && cfg.globalAnimationsEnabled) {
            spring(dampingRatio = cfg.springDamping.coerceIn(0.35f, 1f), stiffness = cfg.springStiffness.coerceIn(100f, 1000f))
        } else {
            tween(
                durationMillis = effectiveDuration,
                easing = when (cfg.easing) {
                    EasingOption.LINEAR -> LinearEasing
                    else -> FastOutSlowInEasing
                }
            )
        },
        label = "animPreviewScale"
    )
    val previewAlpha by animateFloatAsState(
        targetValue = if (!cfg.globalAnimationsEnabled || !cfg.fadeEnabled || previewExpanded) 1f else 0.45f,
        animationSpec = tween(effectiveDuration),
        label = "animPreviewAlpha"
    )
    val previewOffsetY by animateFloatAsState(
        targetValue = if (!cfg.globalAnimationsEnabled || !cfg.slideEnabled || previewExpanded) 0f else 18f,
        animationSpec = tween(effectiveDuration),
        label = "animPreviewSlide"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(a.backgroundColorHex.toComposeColor())
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        ObsidianHeaderBar(title = "Animations & Transitions", subtitle = null, onBack = onBack)

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // 3-Column Animation Style Cards matching reference image #10
            Text("Animation Style", style = MaterialTheme.typography.titleMedium, color = primaryText)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val styles = listOf(
                    Triple(AnimationStyle.SMOOTH, Icons.Rounded.AutoAwesomeMotion, "Smooth"),
                    Triple(AnimationStyle.BALANCED, Icons.Rounded.Layers, "Balanced"),
                    Triple(AnimationStyle.MINIMAL, Icons.Rounded.BlurLinear, "Minimal")
                )
                styles.forEach { (styleOpt, icon, label) ->
                    val selected = cfg.style == styleOpt
                    ObsidianGlassSurface(
                        modifier = Modifier
                            .weight(1f)
                            .testTag("anim_style_${styleOpt.name}"),
                        borderAlphaOverride = if (selected) 0.78f else a.borderAlpha,
                        surfaceColorOverride = if (selected) accent.copy(alpha = 0.16f) else null,
                        contentPadding = 10.dp,
                        onClick = {
                            val presetDuration = when (styleOpt) {
                                AnimationStyle.SMOOTH -> 360
                                AnimationStyle.BALANCED -> 260
                                AnimationStyle.MINIMAL -> 140
                                else -> 320
                            }
                            onUpdateConfig { it.copy(style = styleOpt, durationMs = presetDuration) }
                        }
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(icon, contentDescription = label, tint = if (selected) accent else primaryText, modifier = Modifier.size(22.dp))
                            Spacer(Modifier.height(4.dp))
                            Text(label, style = MaterialTheme.typography.labelLarge, color = primaryText)
                        }
                    }
                }
            }

            // Secondary Style Chips (Natural, Spring, Cinematic & Liquid)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    AnimationStyle.NATURAL,
                    AnimationStyle.SPRING,
                    AnimationStyle.CINEMATIC,
                    AnimationStyle.LIQUID
                ).forEach { extraStyle ->
                    ObsidianFilterChip(
                        label = extraStyle.displayName,
                        selected = cfg.style == extraStyle,
                        onClick = {
                            val preset = when (extraStyle) {
                                AnimationStyle.NATURAL -> cfg.copy(style = extraStyle, durationMs = 300, easing = EasingOption.FAST_OUT_SLOW_IN, springDamping = 0.92f, scaleAmount = 0.95f)
                                AnimationStyle.SPRING -> cfg.copy(style = extraStyle, durationMs = 340, easing = EasingOption.SPRING_BOUNCE, springDamping = 0.72f, springStiffness = 460f, scaleAmount = 0.93f)
                                AnimationStyle.CINEMATIC -> cfg.copy(style = extraStyle, durationMs = 460, easing = EasingOption.EMPHASIZED, scaleAmount = 0.91f)
                                AnimationStyle.LIQUID -> cfg.copy(style = extraStyle, durationMs = 340, easing = EasingOption.SPRING_BOUNCE, springDamping = 0.68f, scaleAmount = 0.92f)
                                else -> cfg.copy(style = extraStyle)
                            }
                            onUpdateConfig { preset }
                        },
                        modifier = Modifier.testTag("anim_style_${extraStyle.name}")
                    )
                }
            }

            // Animation Speed + Primary 3 Toggles matching reference image #10
            ObsidianGlassSurface(modifier = Modifier.fillMaxWidth(), contentPadding = 12.dp) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    ObsidianSliderRow(
                        label = "Animation Speed",
                        value = cfg.speedMultiplier,
                        valueRange = 0.5f..2.0f,
                        onValueChange = { v -> onUpdateConfig { it.copy(speedMultiplier = v) } },
                        valueFormatter = {
                            when {
                                it < 0.85f -> "Slow"
                                it > 1.25f -> "Fast"
                                else -> "Normal"
                            }
                        }
                    )
                    ObsidianToggleRow("App Opening Animation", "Enable smooth transitions", checked = cfg.appOpenEnabled, onCheckedChange = { c -> onUpdateConfig { it.copy(appOpenEnabled = c) } })
                    ObsidianToggleRow("Widget Animations", "Enable animations", checked = cfg.widgetPlacementEnabled, onCheckedChange = { c -> onUpdateConfig { it.copy(widgetPlacementEnabled = c, widgetRemovalEnabled = c) } })
                    ObsidianToggleRow("Page Transitions", "Fluid transitions", checked = cfg.pageTransitionEnabled, onCheckedChange = { c -> onUpdateConfig { it.copy(pageTransitionEnabled = c) } })
                }
            }

            // Live Animation & Wake-Up Preview Stage (must stay visible without scrolling!)
            ObsidianGlassSurface(
                modifier = Modifier.fillMaxWidth().testTag("anim_live_stage"),
                contentPadding = 12.dp,
                onClick = { previewExpanded = !previewExpanded }
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Rounded.PlayCircle, contentDescription = "Trigger Preview", tint = accent, modifier = Modifier.size(18.dp))
                            Text(if (wakePreviewMode) "Wake-Up Preview" else "Launch Preview", style = MaterialTheme.typography.titleMedium, color = accent)
                        }
                        Text(
                            text = if (wakePreviewMode) "Show Launch" else "Show Wake-Up",
                            style = MaterialTheme.typography.labelLarge,
                            color = secondaryText,
                            modifier = Modifier.clickable {
                                wakePreviewMode = !wakePreviewMode
                                previewExpanded = !previewExpanded
                            }
                        )
                    }
                    val chosenWall = stripWallpapers.getOrElse(selectedBackdropIndex) { stripWallpapers.first() }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(70.dp)
                            .scale(previewScale)
                            .alpha(previewAlpha)
                            .graphicsLayer { translationY = previewOffsetY }
                            .clip(RoundedCornerShape(14.dp))
                            .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(14.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (chosenWall.drawableResId != null) {
                            Image(
                                painter = painterResource(id = chosenWall.drawableResId),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize().alpha(if (wakePreviewMode && !previewExpanded) 0.25f else 0.72f)
                            )
                        } else {
                            ProceduralWallpaperCanvas(palette = chosenWall.proceduralPalette, modifier = Modifier.fillMaxSize())
                        }
                        Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.35f)))
                        if (wakePreviewMode) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("09:41", fontSize = 26.sp, fontWeight = FontWeight.Light, color = primaryText)
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(Color(0xFF08090B).copy(alpha = 0.78f))
                                        .border(0.8.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(50))
                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Text(if (previewExpanded) "Screen Awake" else "Tap to Wake", style = MaterialTheme.typography.labelSmall, color = accent)
                                }
                            }
                        } else {
                            Text(
                                text = if (previewExpanded) "Expanded (${effectiveDuration}ms)" else "Tap stage to test · ${cfg.easing.displayName}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = primaryText
                            )
                        }
                    }
                }
            }

            // Detailed Physics & Curve Controls
            ObsidianGlassSurface(modifier = Modifier.fillMaxWidth()) {
                Column {
                    Text("Physics & Timing", style = MaterialTheme.typography.titleMedium, color = accent)
                    ObsidianToggleRow("Master Launcher Animations", "Toggle all launcher motion", checked = cfg.globalAnimationsEnabled, onCheckedChange = { c -> onUpdateConfig { it.copy(globalAnimationsEnabled = c) } })
                    ObsidianSliderRow("Duration", cfg.durationMs.toFloat(), 100f..600f, { v -> onUpdateConfig { it.copy(durationMs = v.roundToInt()) } }, { "${it.roundToInt()} ms" })
                    ObsidianSliderRow("Spring Stiffness", cfg.springStiffness, 150f..850f, { v -> onUpdateConfig { it.copy(springStiffness = v) } }, { "${it.roundToInt()}" })
                    ObsidianSliderRow("Spring Damping", cfg.springDamping, 0.4f..1.0f, { v -> onUpdateConfig { it.copy(springDamping = v) } })
                    ObsidianSliderRow("Scale Amount", cfg.scaleAmount, 0.78f..1.0f, { v -> onUpdateConfig { it.copy(scaleAmount = v) } })

                    Spacer(Modifier.height(6.dp))
                    Text("Easing Curve", style = MaterialTheme.typography.labelLarge, color = secondaryText)
                    Spacer(Modifier.height(6.dp))
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        EasingOption.entries.forEach { ease ->
                            ObsidianFilterChip(
                                label = ease.displayName,
                                selected = cfg.easing == ease,
                                onClick = { onUpdateConfig { it.copy(easing = ease) } }
                            )
                        }
                    }
                }
            }

            // Granular Motion Targets (Parts 5, 6, 19)
            ObsidianGlassSurface(modifier = Modifier.fillMaxWidth()) {
                Column {
                    Text("All Motion Targets", style = MaterialTheme.typography.titleMedium, color = accent)
                    ObsidianToggleRow("Blur During Transition", "Dynamic backdrop depth", checked = cfg.blurDuringTransition, onCheckedChange = { c -> onUpdateConfig { it.copy(blurDuringTransition = c) } })
                    ObsidianToggleRow("Fade Transitions", "Cross-fade opacity curve", checked = cfg.fadeEnabled, onCheckedChange = { c -> onUpdateConfig { it.copy(fadeEnabled = c) } })
                    ObsidianToggleRow("Slide Transitions", "Vertical & horizontal motion", checked = cfg.slideEnabled, onCheckedChange = { c -> onUpdateConfig { it.copy(slideEnabled = c) } })
                    ObsidianToggleRow("App Closing / Return", "Fluid return to home grid", checked = cfg.appCloseEnabled, onCheckedChange = { c -> onUpdateConfig { it.copy(appCloseEnabled = c) } })
                    ObsidianToggleRow("Drawer Open & Close", "Smooth app drawer reveal", checked = cfg.drawerOpenEnabled, onCheckedChange = { c -> onUpdateConfig { it.copy(drawerOpenEnabled = c, drawerCloseEnabled = c) } })
                    ObsidianToggleRow("Folder Open & Close", "Fluid folder expand & dismiss", checked = cfg.folderOpenEnabled, onCheckedChange = { c -> onUpdateConfig { it.copy(folderOpenEnabled = c, folderCloseEnabled = c) } })
                    ObsidianToggleRow("Search Open & Close", "Smooth search sheet transition", checked = cfg.searchOpenEnabled, onCheckedChange = { c -> onUpdateConfig { it.copy(searchOpenEnabled = c, searchCloseEnabled = c) } })
                    ObsidianToggleRow("Theme & Panel Transitions", "Smooth panel & theme switch", checked = cfg.themeTransitionEnabled, onCheckedChange = { c -> onUpdateConfig { it.copy(themeTransitionEnabled = c, panelOpenEnabled = c, panelCloseEnabled = c) } })
                }
            }
        }

        // Bottom 5-Wallpaper Transition Thumbnail Strip + Warm-Bronze Apply Settings Pill matching reference #10
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                stripWallpapers.forEachIndexed { idx, item ->
                    val selected = idx == selectedBackdropIndex
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .border(
                                width = if (selected) 1.5.dp else 0.7.dp,
                                color = if (selected) accent else Color.White.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(10.dp)
                            )
                            .clickable {
                                selectedBackdropIndex = idx
                                previewExpanded = !previewExpanded
                            }
                    ) {
                        if (item.drawableResId != null) {
                            Image(
                                painter = painterResource(id = item.drawableResId),
                                contentDescription = item.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            ProceduralWallpaperCanvas(palette = item.proceduralPalette, modifier = Modifier.fillMaxSize())
                        }
                    }
                }
            }

            ObsidianActionPill(
                label = "Apply Settings",
                filledAccent = true,
                onClick = onApplyAndNotify,
                modifier = Modifier.fillMaxWidth().testTag("anim_apply_btn")
            )
        }
    }
}
