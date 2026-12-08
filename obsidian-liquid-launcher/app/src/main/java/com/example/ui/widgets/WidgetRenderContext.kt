package com.example.ui.widgets

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.FiberManualRecord
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.example.core.model.GlobalAppearanceConfig
import com.example.core.model.PlacedWidget
import com.example.core.model.WidgetIconChoice
import com.example.core.model.WidgetStyleConfig
import com.example.data.IconPackRepository
import com.example.data.InstalledApp
import com.example.data.MediaTrackState
import com.example.data.SystemTelemetrySnapshot
import com.example.data.WeatherDataState
import com.example.data.db.AppIconOverrideEntity
import java.util.Date

data class WidgetRenderContext(
    val widget: PlacedWidget,
    val appearance: GlobalAppearanceConfig,
    val style: WidgetStyleConfig,
    val primary: Color,
    val secondary: Color,
    val accent: Color,
    val fontFamily: FontFamily,
    val fontWeight: FontWeight,
    val scale: Float,
    val letterSpacingSp: Float,
    val alignment: Alignment.Horizontal,
    val itemSpacingDp: Float,
    val nowMillis: Long,
    val date: Date,
    val is24h: Boolean,
    val hourStr: String,
    val minStr: String,
    val secStr: String,
    val timeStr: String,
    val dateStr: String,
    val weatherState: WeatherDataState,
    val mediaState: MediaTrackState,
    val telemetry: SystemTelemetrySnapshot,
    val focusTimerSeconds: Int,
    val focusTimerRunning: Boolean,
    val installedApps: List<InstalledApp>,
    val iconOverrides: Map<String, AppIconOverrideEntity>,
    val activeIconPackMap: Map<String, String>,
    val iconPackRepo: IconPackRepository?,
    val monochromeTint: Boolean,
    val onToggleFocusTimer: () -> Unit,
    val onResetFocusTimer: () -> Unit,
    val onTogglePlayPause: () -> Unit,
    val onNextTrack: () -> Unit,
    val onPrevTrack: () -> Unit,
    val onConfigureWeather: () -> Unit,
    val onOpenMusicPlayer: () -> Unit,
    val onToggleTodoItem: (Int) -> Unit,
    val onToggleGoalItem: (Int) -> Unit,
    val onToggleHabitItem: (Int) -> Unit = {},
    val onCycleQuote: () -> Unit,
    val onCyclePhoto: () -> Unit,
    val onLaunchPackage: (String) -> Unit
)

fun resolveWidgetIcon(choice: WidgetIconChoice, fallback: ImageVector): ImageVector? = when (choice) {
    WidgetIconChoice.AUTO -> fallback
    WidgetIconChoice.SUN -> Icons.Rounded.WbSunny
    WidgetIconChoice.MOON -> Icons.Rounded.NightsStay
    WidgetIconChoice.BOLT -> Icons.Rounded.Bolt
    WidgetIconChoice.DISC -> Icons.Rounded.GraphicEq
    WidgetIconChoice.CALENDAR -> Icons.Rounded.CalendarMonth
    WidgetIconChoice.SPARK -> Icons.Rounded.AutoAwesome
    WidgetIconChoice.COMPASS -> Icons.Rounded.Explore
    WidgetIconChoice.MINIMAL_DOT -> Icons.Rounded.FiberManualRecord
}

fun weightFromLevel(level: Int): FontWeight = when {
    level <= 300 -> FontWeight.Light
    level <= 450 -> FontWeight.Normal
    level <= 550 -> FontWeight.Medium
    level <= 650 -> FontWeight.SemiBold
    else -> FontWeight.Bold
}

val CURATED_MINIMAL_QUOTES: List<Pair<String, String>> = listOf(
    "Simplicity is the ultimate sophistication." to "Leonardo da Vinci",
    "Discipline is choosing between what you want now and what you want most." to "Obsidian Journal",
    "Silence is where clarity lives." to "Minimalist Note",
    "Craft every detail until nothing extra remains." to "Design Principle",
    "Still water reflects the clearest sky." to "Nocturne",
    "Do less, with deeper attention." to "Deep Work"
)
