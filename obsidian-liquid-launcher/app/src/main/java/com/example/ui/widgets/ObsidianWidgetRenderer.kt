package com.example.ui.widgets

import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetManager
import android.text.format.DateFormat
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.core.model.ContentAlignmentOption
import com.example.core.model.GlobalAppearanceConfig
import com.example.core.model.MaterialPreset
import com.example.core.model.PlacedWidget
import com.example.core.model.WidgetCategory
import com.example.core.model.WidgetDesignStyle
import com.example.core.model.WidgetStyleConfig
import com.example.core.model.WidgetType
import com.example.data.IconPackRepository
import com.example.data.InstalledApp
import com.example.data.MediaTrackState
import com.example.data.SystemTelemetrySnapshot
import com.example.data.WeatherDataState
import com.example.data.db.AppIconOverrideEntity
import com.example.ui.components.ObsidianGlassSurface
import com.example.ui.theme.LocalObsidianAppearance
import com.example.ui.theme.toComposeColor
import com.example.ui.theme.toFontFamily
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ObsidianWidgetCard(
    widget: PlacedWidget,
    weatherState: WeatherDataState,
    mediaState: MediaTrackState,
    telemetry: SystemTelemetrySnapshot,
    focusTimerSeconds: Int,
    focusTimerRunning: Boolean,
    onToggleFocusTimer: () -> Unit,
    onResetFocusTimer: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNextTrack: () -> Unit,
    onPrevTrack: () -> Unit,
    onConfigureWeather: () -> Unit,
    onOpenMusicPlayer: () -> Unit,
    appWidgetHost: AppWidgetHost? = null,
    appWidgetManager: AppWidgetManager? = null,
    installedApps: List<InstalledApp> = emptyList(),
    iconOverrides: Map<String, AppIconOverrideEntity> = emptyMap(),
    activeIconPackMap: Map<String, String> = emptyMap(),
    iconPackRepo: IconPackRepository? = null,
    monochromeTint: Boolean = false,
    onToggleTodoItem: (Int) -> Unit = {},
    onToggleGoalItem: (Int) -> Unit = {},
    onToggleHabitItem: (Int) -> Unit = {},
    onCycleQuote: () -> Unit = {},
    onCyclePhoto: () -> Unit = {},
    onLaunchPackage: (String) -> Unit = {},
    onDefaultTap: (() -> Unit)? = null,
    onLongPressWidget: (() -> Unit)? = null,
    onRemoveUnavailableWidget: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val global = LocalObsidianAppearance.current
    val typoRoles = com.example.ui.theme.LocalTypographyRoles.current
    val style = widget.style

    val effectiveAppearance = remember(global, style, typoRoles.widgetFont) {
        if (style.useGlobalAppearance) {
            global.copy(fontFamily = typoRoles.widgetFont)
        } else {
            val (presetOverride, bgOverride, transOverride, borderColorOverride, borderAlphaOverride, accentOverride) =
                resolveDesignStyleTokens(style)
            global.copy(
                materialPreset = presetOverride,
                surfaceColorHex = bgOverride,
                glassTransparency = transOverride,
                blurIntensity = style.blurIntensity,
                borderColorHex = borderColorOverride,
                borderAlpha = if (style.showBorder) borderAlphaOverride else 0f,
                borderThicknessDp = if (style.showBorder) style.borderThicknessDp else 0f,
                cornerRadiusDp = style.cornerRadiusDp,
                shadowIntensity = style.shadowIntensity,
                reflectionIntensity = style.reflectionIntensity,
                fontFamily = style.fontFamily,
                fontSizeScale = style.textSizeScale,
                fontWeightLevel = style.fontWeightLevel,
                letterSpacingSp = style.letterSpacingSp,
                internalPaddingDp = style.paddingDp,
                primaryTextColorHex = style.primaryColorHex,
                secondaryTextColorHex = style.secondaryColorHex,
                accentColorHex = accentOverride,
                alignment = style.alignment
            )
        }
    }

    if (widget.type == WidgetType.ANDROID_APP_WIDGET) {
        val obsidianHost = appWidgetHost as? ObsidianAppWidgetHost
        androidx.compose.runtime.DisposableEffect(obsidianHost, widget.appWidgetId, onLongPressWidget) {
            if (obsidianHost != null && widget.appWidgetId >= 0 && onLongPressWidget != null) {
                obsidianHost.registerLongPressHandler(widget.appWidgetId, onLongPressWidget)
            }
            onDispose {
                if (obsidianHost != null && widget.appWidgetId >= 0) {
                    obsidianHost.unregisterLongPressHandler(widget.appWidgetId)
                }
            }
        }
        ObsidianGlassSurface(
            modifier = modifier.fillMaxSize(),
            appearance = effectiveAppearance,
            contentPadding = 6.dp
        ) {
            val info = remember(widget.appWidgetId, appWidgetManager) {
                if (widget.appWidgetId >= 0) {
                    runCatching { appWidgetManager?.getAppWidgetInfo(widget.appWidgetId) }.getOrNull()
                } else null
            }
            if (info != null && appWidgetHost != null && widget.appWidgetId >= 0) {
                androidx.compose.foundation.layout.BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val wDp = maxWidth.value.toInt().coerceAtLeast(48)
                    val hDp = maxHeight.value.toInt().coerceAtLeast(48)
                    AndroidView(
                        factory = { ctx ->
                            appWidgetHost.createView(ctx, widget.appWidgetId, info).apply {
                                setAppWidget(widget.appWidgetId, info)
                                @Suppress("DEPRECATION")
                                updateAppWidgetSize(android.os.Bundle(), wDp, hDp, wDp, hDp)
                            }
                        },
                        update = { view ->
                            @Suppress("DEPRECATION")
                            view.updateAppWidgetSize(android.os.Bundle(), wDp, hDp, wDp, hDp)
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                }
            } else {
                androidx.compose.foundation.layout.Column(
                    modifier = Modifier.fillMaxSize().padding(8.dp),
                    verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = widget.customTitle.ifBlank { "Widget Unavailable" },
                        style = MaterialTheme.typography.labelLarge,
                        color = effectiveAppearance.primaryTextColorHex.toComposeColor()
                    )
                    Text(
                        text = "Android AppWidget provider missing or unbound",
                        style = MaterialTheme.typography.labelSmall,
                        color = effectiveAppearance.secondaryTextColorHex.toComposeColor()
                    )
                    if (onRemoveUnavailableWidget != null) {
                        androidx.compose.material3.TextButton(onClick = onRemoveUnavailableWidget) {
                            Text("Remove", color = effectiveAppearance.accentColorHex.toComposeColor())
                        }
                    }
                }
            }
        }
        return
    }

    val isBorderlessTransparent =
        widget.type == WidgetType.CLOCK_TRANSPARENT ||
            widget.type == WidgetType.CLOCK_MINIMAL ||
            widget.type == WidgetType.MUSIC_TRANSPARENT ||
            (!style.useGlobalAppearance && style.designStyle == WidgetDesignStyle.TRANSPARENT)

    val renderContent: @Composable () -> Unit = {
        WidgetBodyDispatcher(
            widget = widget,
            appearance = effectiveAppearance,
            style = style,
            weatherState = weatherState,
            mediaState = mediaState,
            telemetry = telemetry,
            focusTimerSeconds = focusTimerSeconds,
            focusTimerRunning = focusTimerRunning,
            installedApps = installedApps,
            iconOverrides = iconOverrides,
            activeIconPackMap = activeIconPackMap,
            iconPackRepo = iconPackRepo,
            monochromeTint = monochromeTint,
            onToggleFocusTimer = onToggleFocusTimer,
            onResetFocusTimer = onResetFocusTimer,
            onTogglePlayPause = onTogglePlayPause,
            onNextTrack = onNextTrack,
            onPrevTrack = onPrevTrack,
            onConfigureWeather = onConfigureWeather,
            onOpenMusicPlayer = onOpenMusicPlayer,
            onToggleTodoItem = onToggleTodoItem,
            onToggleGoalItem = onToggleGoalItem,
            onToggleHabitItem = onToggleHabitItem,
            onCycleQuote = onCycleQuote,
            onCyclePhoto = onCyclePhoto,
            onLaunchPackage = onLaunchPackage
        )
    }

    if (isBorderlessTransparent) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .then(
                    if (onDefaultTap != null) {
                        Modifier.clickable(onClick = onDefaultTap)
                    } else Modifier
                )
                .padding(horizontal = 6.dp, vertical = 2.dp)
        ) {
            renderContent()
        }
    } else {
        ObsidianGlassSurface(
            modifier = modifier.fillMaxSize(),
            appearance = effectiveAppearance,
            glassTarget = com.example.core.model.GlassTargetSurface.WIDGETS,
            onClick = onDefaultTap
        ) {
            renderContent()
        }
    }
}

private data class DesignTokens(
    val preset: MaterialPreset,
    val surfaceHex: Long,
    val transparency: Float,
    val borderHex: Long,
    val borderAlpha: Float,
    val accentHex: Long
)

private fun resolveDesignStyleTokens(style: WidgetStyleConfig): DesignTokens = when (style.designStyle) {
    WidgetDesignStyle.AMOLED -> DesignTokens(
        preset = MaterialPreset.MATTE_BLACK,
        surfaceHex = 0xFF000000L,
        transparency = style.transparency.coerceAtLeast(0.88f),
        borderHex = style.borderColorHex,
        borderAlpha = style.borderAlpha.coerceAtMost(0.14f),
        accentHex = style.accentColorHex
    )
    WidgetDesignStyle.MONOCHROME -> DesignTokens(
        preset = style.materialPreset,
        surfaceHex = style.backgroundColorHex,
        transparency = style.transparency,
        borderHex = 0xFFFFFFFFL,
        borderAlpha = style.borderAlpha,
        accentHex = 0xFFFFFFFFL
    )
    WidgetDesignStyle.TRANSPARENT -> DesignTokens(
        preset = MaterialPreset.MINIMAL_TRANSPARENT,
        surfaceHex = style.backgroundColorHex,
        transparency = style.transparency.coerceAtMost(0.20f),
        borderHex = style.borderColorHex,
        borderAlpha = 0.08f,
        accentHex = style.accentColorHex
    )
    WidgetDesignStyle.IOS_LIQUID_GLASS -> DesignTokens(
        preset = MaterialPreset.FROSTED_GLASS,
        surfaceHex = 0xFF101113L,
        transparency = style.transparency.coerceIn(0.28f, 0.55f),
        borderHex = 0xFFFFFFFFL,
        borderAlpha = style.borderAlpha.coerceAtLeast(0.25f),
        accentHex = 0xFFFFFFFFL
    )
    WidgetDesignStyle.DYNAMIC_ISLAND -> DesignTokens(
        preset = MaterialPreset.MATTE_BLACK,
        surfaceHex = 0xFF000000L,
        transparency = 0.94f,
        borderHex = 0xFFFFFFFFL,
        borderAlpha = 0.20f,
        accentHex = style.accentColorHex
    )
    WidgetDesignStyle.PREMIUM_LUXURY -> DesignTokens(
        preset = style.materialPreset,
        surfaceHex = style.backgroundColorHex,
        transparency = style.transparency,
        borderHex = 0xFFFFFFFFL,
        borderAlpha = style.borderAlpha.coerceAtLeast(0.22f),
        accentHex = style.accentColorHex
    )
    else -> DesignTokens(
        preset = style.materialPreset,
        surfaceHex = style.backgroundColorHex,
        transparency = style.transparency,
        borderHex = style.borderColorHex,
        borderAlpha = style.borderAlpha,
        accentHex = style.accentColorHex
    )
}

@Composable
private fun WidgetBodyDispatcher(
    widget: PlacedWidget,
    appearance: GlobalAppearanceConfig,
    style: WidgetStyleConfig,
    weatherState: WeatherDataState,
    mediaState: MediaTrackState,
    telemetry: SystemTelemetrySnapshot,
    focusTimerSeconds: Int,
    focusTimerRunning: Boolean,
    installedApps: List<InstalledApp>,
    iconOverrides: Map<String, AppIconOverrideEntity>,
    activeIconPackMap: Map<String, String>,
    iconPackRepo: IconPackRepository?,
    monochromeTint: Boolean,
    onToggleFocusTimer: () -> Unit,
    onResetFocusTimer: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNextTrack: () -> Unit,
    onPrevTrack: () -> Unit,
    onConfigureWeather: () -> Unit,
    onOpenMusicPlayer: () -> Unit,
    onToggleTodoItem: (Int) -> Unit,
    onToggleGoalItem: (Int) -> Unit,
    onToggleHabitItem: (Int) -> Unit,
    onCycleQuote: () -> Unit,
    onCyclePhoto: () -> Unit,
    onLaunchPackage: (String) -> Unit
) {
    val needsLiveSeconds = style.showSeconds || widget.type == WidgetType.CLOCK_CHRONOGRAPH
    var nowMillis by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(needsLiveSeconds) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            delay(if (needsLiveSeconds) 1000L else 15_000L)
        }
    }

    val context = LocalContext.current
    val is24h = DateFormat.is24HourFormat(context)
    val date = remember(nowMillis) { Date(nowMillis) }
    val hourStr = remember(nowMillis, is24h) {
        SimpleDateFormat(if (is24h) "HH" else "hh", Locale.getDefault()).format(date)
    }
    val minStr = remember(nowMillis) { SimpleDateFormat("mm", Locale.getDefault()).format(date) }
    val secStr = remember(nowMillis) { SimpleDateFormat("ss", Locale.getDefault()).format(date) }
    val dateStr = remember(nowMillis) { SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(date) }

    val hAlign = when (appearance.alignment) {
        ContentAlignmentOption.START -> Alignment.Start
        ContentAlignmentOption.CENTER -> Alignment.CenterHorizontally
        ContentAlignmentOption.END -> Alignment.End
    }

    val renderContext = WidgetRenderContext(
        widget = widget,
        appearance = appearance,
        style = style,
        primary = appearance.primaryTextColorHex.toComposeColor(),
        secondary = appearance.secondaryTextColorHex.toComposeColor(),
        accent = appearance.accentColorHex.toComposeColor(),
        fontFamily = appearance.fontFamily.toFontFamily(),
        fontWeight = weightFromLevel(appearance.fontWeightLevel),
        scale = appearance.fontSizeScale,
        letterSpacingSp = appearance.letterSpacingSp,
        alignment = hAlign,
        itemSpacingDp = style.itemSpacingDp,
        nowMillis = nowMillis,
        date = date,
        is24h = is24h,
        hourStr = hourStr,
        minStr = minStr,
        secStr = secStr,
        timeStr = "$hourStr:$minStr",
        dateStr = dateStr,
        weatherState = weatherState,
        mediaState = mediaState,
        telemetry = telemetry,
        focusTimerSeconds = focusTimerSeconds,
        focusTimerRunning = focusTimerRunning,
        installedApps = installedApps,
        iconOverrides = iconOverrides,
        activeIconPackMap = activeIconPackMap,
        iconPackRepo = iconPackRepo,
        monochromeTint = monochromeTint,
        onToggleFocusTimer = onToggleFocusTimer,
        onResetFocusTimer = onResetFocusTimer,
        onTogglePlayPause = onTogglePlayPause,
        onNextTrack = onNextTrack,
        onPrevTrack = onPrevTrack,
        onConfigureWeather = onConfigureWeather,
        onOpenMusicPlayer = onOpenMusicPlayer,
        onToggleTodoItem = onToggleTodoItem,
        onToggleGoalItem = onToggleGoalItem,
        onToggleHabitItem = onToggleHabitItem,
        onCycleQuote = onCycleQuote,
        onCyclePhoto = onCyclePhoto,
        onLaunchPackage = onLaunchPackage
    )

    when (widget.type.category) {
        WidgetCategory.CLOCK -> RenderClockWidget(renderContext)
        WidgetCategory.WEATHER -> RenderWeatherWidget(renderContext)
        WidgetCategory.BATTERY -> RenderBatteryWidget(renderContext)
        WidgetCategory.MUSIC -> RenderMusicWidget(renderContext)
        WidgetCategory.PRODUCTIVITY -> RenderProductivityWidget(renderContext)
        WidgetCategory.SYSTEM -> RenderSystemWidget(renderContext)
        WidgetCategory.PERSONAL -> RenderPersonalWidget(renderContext)
        WidgetCategory.APP_WIDGETS, WidgetCategory.ALL -> {
            Text("Android AppWidget", style = MaterialTheme.typography.bodyMedium, color = renderContext.secondary)
        }
    }
}
