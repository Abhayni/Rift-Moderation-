package com.example.ui.screens

import android.content.ActivityNotFoundException
import android.text.format.DateFormat
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import com.example.core.model.EcosystemThemeTokens
import com.example.core.model.FontFamilyOption
import com.example.core.model.LockScreenConfig
import com.example.core.model.ObsidianLauncherState
import com.example.core.model.ThemeDomain
import com.example.core.model.ThemeMode
import com.example.data.WeatherDataState
import com.example.security.DeviceLockController
import com.example.security.DeviceLockResult
import com.example.ui.components.ObsidianFilterChip
import com.example.ui.components.ObsidianGlassSurface
import com.example.ui.components.ObsidianSliderRow
import com.example.ui.components.ObsidianToggleRow
import com.example.ui.components.WallpaperBackdrop
import com.example.ui.theme.LocalTypographyRoles
import com.example.ui.theme.ObsidianMotion
import com.example.ui.theme.toComposeColor
import com.example.ui.theme.toFontFamily
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.delay

@Composable
fun LockScreenPreviewScreen(
    state: ObsidianLauncherState,
    weatherState: WeatherDataState,
    isDefaultLauncher: Boolean,
    torchEnabled: Boolean,
    onToggleTorch: () -> Unit,
    onOpenCamera: () -> Unit,
    onEmitMessage: (String) -> Unit,
    onUpdateConfig: ((LockScreenConfig) -> LockScreenConfig) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val deviceLockController = remember(context) { DeviceLockController(context) }
    var deviceAdminActive by remember { mutableStateOf(deviceLockController.isAdminActive()) }
    val cfg = state.lockScreen
    val lockMotion = remember(state.animationStudio, state.refreshRate, cfg.animationSpeed) {
        ObsidianMotion.withSpeedMultiplier(state.animationStudio, cfg.animationSpeed)
    }
    var lockContentVisible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        lockContentVisible = true
    }
    val lockRevealProgress by animateFloatAsState(
        targetValue = if (lockContentVisible) 1f else 0f,
        animationSpec = ObsidianMotion.floatSpec(lockMotion, state.refreshRate),
        label = "lock_screen_reveal"
    )
    val appearance = remember(state) {
        EcosystemThemeTokens.resolveAppearanceForDomain(state, ThemeDomain.LOCK_SCREEN)
    }
    val clockFontFamily = if (state.themeMode == ThemeMode.OBSIDIAN_LIQUID) {
        cfg.fontFamily.toFontFamily()
    } else {
        LocalTypographyRoles.current.clockFont.toFontFamily()
    }
    val accent = appearance.accentColorHex.toComposeColor()
    val primaryText = appearance.primaryTextColorHex.toComposeColor()
    val secondaryText = appearance.secondaryTextColorHex.toComposeColor()
    val clockColor = if (state.themeMode == ThemeMode.OBSIDIAN_LIQUID) {
        cfg.clockColorHex.toComposeColor()
    } else {
        primaryText
    }

    var showEditor by remember { mutableStateOf(false) }

    fun lockAuthorizedDevice() {
        onBack()
        when (val result = deviceLockController.requestDeviceLock()) {
            DeviceLockResult.AdminAuthorizationRequired ->
                onEmitMessage("Android did not authorize device locking; the device was not locked")
            DeviceLockResult.LockRequested -> Unit
            is DeviceLockResult.Failed ->
                onEmitMessage("Could not lock device: ${result.message}")
        }
    }

    val adminActivationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        deviceAdminActive = deviceLockController.isAdminActive()
        if (deviceAdminActive) {
            lockAuthorizedDevice()
        } else {
            onEmitMessage("Device-lock authorization was not granted; the device remains unlocked")
        }
    }

    fun requestDeviceLock() {
        if (deviceLockController.isAdminActive()) {
            lockAuthorizedDevice()
        } else {
            try {
                adminActivationLauncher.launch(deviceLockController.createAdminActivationIntent())
            } catch (_: ActivityNotFoundException) {
                onEmitMessage("Android device administration is unavailable; the device was not locked")
            }
        }
    }

    val lockWallpaper = remember(state.wallpaper, cfg.blurIntensity) {
        state.wallpaper.copy(
            selectedId = if (state.wallpaper.selectedId == "foggy_forest") "ridge_silhouette" else state.wallpaper.selectedId,
            blurAmount = (state.wallpaper.blurAmount + cfg.blurIntensity).coerceIn(0f, 1f)
        )
    }

    var currentTimeMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            val now = System.currentTimeMillis()
            currentTimeMillis = now
            delay(60_000L - now % 60_000L)
        }
    }
    val timePattern = if (DateFormat.is24HourFormat(context)) "HH:mm" else "h:mm a"
    val timeStr = remember(currentTimeMillis, timePattern) {
        SimpleDateFormat(timePattern, Locale.getDefault()).format(Date(currentTimeMillis))
    }
    val dateStr = remember(currentTimeMillis) {
        SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(Date(currentTimeMillis))
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        val compactHeight = maxHeight < 620.dp
        val clockSize = minOf(
            cfg.clockSizeSp.coerceIn(48f, 96f),
            (maxWidth.value * 0.24f).coerceIn(48f, 96f)
        )
        WallpaperBackdrop(wallpaper = lockWallpaper)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.78f))
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 22.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("lock_back_btn")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Exit Preview", tint = primaryText.copy(alpha = 0.75f))
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        "OBSIDIAN COMPANION",
                        style = MaterialTheme.typography.labelMedium,
                        color = primaryText.copy(alpha = 0.9f)
                    )
                    Text(
                        if (isDefaultLauncher) {
                            "Default Home · Android secure lock remains active"
                        } else {
                            "Android secure lock remains active"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = secondaryText
                    )
                }
                IconButton(onClick = { showEditor = !showEditor }, modifier = Modifier.testTag("lock_customize_btn")) {
                    Icon(Icons.Rounded.Tune, contentDescription = "Customize Lock Screen", tint = accent.copy(alpha = 0.85f))
                }
            }

            Spacer(
                Modifier.weight(
                    if (compactHeight) 0.15f else cfg.clockPositionY.coerceIn(0.05f, 0.45f)
                )
            )

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.graphicsLayer {
                    alpha = lockRevealProgress
                    scaleX = 0.96f + 0.04f * lockRevealProgress
                    scaleY = 0.96f + 0.04f * lockRevealProgress
                    translationY = (1f - lockRevealProgress) * 18.dp.toPx()
                }.testTag("lock_clock_group")
            ) {
                Text(
                    text = timeStr,
                    fontFamily = clockFontFamily,
                    fontWeight = FontWeight.Light,
                    fontSize = clockSize.sp,
                    color = clockColor
                )
                Text(
                    text = dateStr,
                    style = MaterialTheme.typography.titleMedium,
                    color = clockColor.copy(alpha = 0.85f)
                )

                if (cfg.showWeatherBadge) {
                    Spacer(Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.WbSunny, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        val weatherText = when (weatherState) {
                            is WeatherDataState.Live -> "${weatherState.tempC}°C · ${weatherState.condition}"
                            else -> "Weather unconfigured"
                        }
                        Text(weatherText, style = MaterialTheme.typography.bodyMedium, color = clockColor.copy(alpha = 0.88f))
                    }
                }
            }

            Spacer(Modifier.weight(if (compactHeight) 0.25f else 1f))

            if (showEditor) {
                ObsidianGlassSurface(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                    appearance = appearance,
                    cornerRadiusOverride = 22f
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Lock Screen Customizer", style = MaterialTheme.typography.titleMedium, color = accent)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(
                                FontFamilyOption.PLUS_JAKARTA,
                                FontFamilyOption.ROUNDED_SANS,
                                FontFamilyOption.SPACE_GROTESK,
                                FontFamilyOption.JETBRAINS_MONO
                            ).forEach { f ->
                                ObsidianFilterChip(
                                    label = f.displayName.substringBefore(" "),
                                    selected = cfg.fontFamily == f,
                                    onClick = { onUpdateConfig { it.copy(fontFamily = f) } }
                                )
                            }
                        }
                        ObsidianSliderRow("Clock Size", cfg.clockSizeSp, 48f..96f, { v -> onUpdateConfig { it.copy(clockSizeSp = v) } }, { "${it.toInt()} sp" })
                        ObsidianSliderRow("Clock Position", cfg.clockPositionY, 0.05f..0.42f, { v -> onUpdateConfig { it.copy(clockPositionY = v) } })
                        ObsidianSliderRow("Lock Blur", cfg.blurIntensity, 0f..0.8f, { v -> onUpdateConfig { it.copy(blurIntensity = v) } })
                        ObsidianSliderRow(
                            "Lock Animation Speed",
                            cfg.animationSpeed,
                            0.5f..2f,
                            { v -> onUpdateConfig { it.copy(animationSpeed = v) } },
                            { "${(it * 10).toInt() / 10f}×" }
                        )
                        ObsidianToggleRow("Show Weather Badge", checked = cfg.showWeatherBadge, onCheckedChange = { c -> onUpdateConfig { it.copy(showWeatherBadge = c) } })
                        ObsidianToggleRow("Show Notification Pill", checked = cfg.showNotificationPill, onCheckedChange = { c -> onUpdateConfig { it.copy(showNotificationPill = c) } })
                    }
                }
            }

            if (cfg.showNotificationPill) {
                ObsidianGlassSurface(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadiusOverride = 50f,
                    contentPadding = 12.dp
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Notifications, contentDescription = null, tint = primaryText, modifier = Modifier.size(16.dp))
                        }
                        Spacer(Modifier.width(12.dp))
                        Text("Notification preview · 2 items", style = MaterialTheme.typography.bodyMedium, color = primaryText)
                    }
                }
            }

            Spacer(Modifier.height(18.dp))

            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(if (torchEnabled) accent else Color(0xFF08090B).copy(alpha = 0.72f))
                        .border(1.dp, Color.White.copy(alpha = 0.16f), CircleShape)
                        .clickable(onClick = onToggleTorch),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Rounded.FlashlightOn,
                        contentDescription = "Flashlight",
                        tint = if (torchEnabled) Color.Black else primaryText,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Column(
                    modifier = Modifier.widthIn(max = 160.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    TextButton(
                        onClick = ::requestDeviceLock,
                        modifier = Modifier.testTag("lock_device_btn")
                    ) {
                        Icon(Icons.Rounded.Lock, contentDescription = null, tint = primaryText)
                        Spacer(Modifier.width(6.dp))
                        Text(if (deviceAdminActive) "Lock device" else "Authorize & lock", color = primaryText)
                    }
                    Text(
                        "Android keeps your PIN and biometrics secure",
                        style = MaterialTheme.typography.labelSmall,
                        color = secondaryText
                    )
                }

                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF08090B).copy(alpha = 0.72f))
                        .border(1.dp, Color.White.copy(alpha = 0.16f), CircleShape)
                        .clickable(onClick = onOpenCamera),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Rounded.CameraAlt,
                        contentDescription = "Camera",
                        tint = primaryText,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}
