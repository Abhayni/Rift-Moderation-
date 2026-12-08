package com.example.ui.screens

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.EventNote
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.model.EcosystemThemeTokens
import com.example.core.model.GlassTargetSurface
import com.example.core.model.ObsidianLauncherState
import com.example.core.model.ThemeDomain
import com.example.data.DisplayRefreshDiagnostics
import com.example.data.InstalledApp
import com.example.data.SystemTelemetrySnapshot
import com.example.data.db.CalendarNoteEntity
import com.example.data.db.HabitEntryEntity
import com.example.ui.components.ObsidianActionPill
import com.example.ui.components.ObsidianFilterChip
import com.example.ui.components.ObsidianGlassSurface
import com.example.ui.components.ObsidianHeaderBar
import com.example.ui.theme.toComposeColor
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private enum class UtilityTab(val index: Int, val label: String) {
    CALCULATOR(0, "Calculator"),
    TIMER(1, "Timer & Clock"),
    NETWORK(2, "Diagnostics"),
    HABITS_NOTES(3, "Habits & Notes")
}

@Composable
fun UtilitiesHubScreen(
    state: ObsidianLauncherState,
    initialTab: Int = 0,
    installedApps: List<InstalledApp>,
    telemetry: SystemTelemetrySnapshot,
    displayDiagnostics: DisplayRefreshDiagnostics,
    focusTimerSeconds: Int,
    focusTimerRunning: Boolean,
    habitEntries: List<HabitEntryEntity>,
    calendarNotes: List<CalendarNoteEntity>,
    onToggleFocusTimer: () -> Unit,
    onResetFocusTimer: () -> Unit,
    onAddHabit: (String) -> Unit,
    onToggleHabit: (HabitEntryEntity) -> Unit,
    onDeleteHabit: (String) -> Unit,
    onSaveCalendarNote: (String, String) -> Unit,
    onLaunchApp: (InstalledApp) -> Unit,
    onOpenSystemPanel: (String) -> Unit,
    onBack: () -> Unit
) {
    val domainAppearance = remember(state) {
        EcosystemThemeTokens.resolveAppearanceForDomain(state, ThemeDomain.CONTROL_CENTER)
    }
    val accent = domainAppearance.accentColorHex.toComposeColor()
    val primaryText = domainAppearance.primaryTextColorHex.toComposeColor()
    val secondaryText = domainAppearance.secondaryTextColorHex.toComposeColor()

    var activeTab by remember(initialTab) {
        mutableStateOf(UtilityTab.entries.firstOrNull { it.index == initialTab } ?: UtilityTab.CALCULATOR)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(domainAppearance.backgroundColorHex.toComposeColor())
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        ObsidianHeaderBar(
            title = "Utilities Hub",
            subtitle = "Interactive Tools & Device Diagnostics",
            onBack = onBack
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            UtilityTab.entries.forEach { tab ->
                ObsidianFilterChip(
                    label = tab.label,
                    selected = activeTab == tab,
                    onClick = { activeTab = tab },
                    modifier = Modifier.testTag("utility_tab_${tab.name}")
                )
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (activeTab) {
                UtilityTab.CALCULATOR -> CalculatorUtilityPanel(
                    appearance = domainAppearance,
                    installedApps = installedApps,
                    accent = accent,
                    primaryText = primaryText,
                    secondaryText = secondaryText,
                    onLaunchApp = onLaunchApp
                )

                UtilityTab.TIMER -> TimerClockUtilityPanel(
                    appearance = domainAppearance,
                    focusTimerSeconds = focusTimerSeconds,
                    focusTimerRunning = focusTimerRunning,
                    accent = accent,
                    primaryText = primaryText,
                    secondaryText = secondaryText,
                    onToggleFocusTimer = onToggleFocusTimer,
                    onResetFocusTimer = onResetFocusTimer,
                    onOpenAlarms = { onOpenSystemPanel("alarms") }
                )

                UtilityTab.NETWORK -> DiagnosticsUtilityPanel(
                    appearance = domainAppearance,
                    telemetry = telemetry,
                    displayDiagnostics = displayDiagnostics,
                    accent = accent,
                    primaryText = primaryText,
                    secondaryText = secondaryText,
                    onOpenSystemPanel = onOpenSystemPanel
                )

                UtilityTab.HABITS_NOTES -> HabitsAndNotesPanel(
                    appearance = domainAppearance,
                    habitEntries = habitEntries,
                    calendarNotes = calendarNotes,
                    accent = accent,
                    primaryText = primaryText,
                    secondaryText = secondaryText,
                    onAddHabit = onAddHabit,
                    onToggleHabit = onToggleHabit,
                    onDeleteHabit = onDeleteHabit,
                    onSaveCalendarNote = onSaveCalendarNote
                )
            }
            Spacer(Modifier.height(18.dp))
        }
    }
}

@Composable
private fun CalculatorUtilityPanel(
    appearance: com.example.core.model.GlobalAppearanceConfig,
    installedApps: List<InstalledApp>,
    accent: Color,
    primaryText: Color,
    secondaryText: Color,
    onLaunchApp: (InstalledApp) -> Unit
) {
    var expression by remember { mutableStateOf("") }
    var resultText by remember { mutableStateOf("0") }
    val systemCalc = remember(installedApps) {
        installedApps.firstOrNull {
            it.packageName.contains("calculator", ignoreCase = true) ||
                it.label.contains("calculator", ignoreCase = true)
        }
    }

    fun evaluateNow(expr: String) {
        if (expr.isBlank()) {
            resultText = "0"
            return
        }
        resultText = evaluateMathExpression(expr)
    }

    ObsidianGlassSurface(
        modifier = Modifier.fillMaxWidth(),
        appearance = appearance,
        glassTarget = GlassTargetSurface.PANELS
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Rounded.Calculate, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                    Text("Liquid Calculator", style = MaterialTheme.typography.titleMedium, color = accent)
                }
                if (systemCalc != null) {
                    ObsidianActionPill(
                        label = "System App",
                        onClick = { onLaunchApp(systemCalc) }
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color.Black.copy(alpha = 0.25f))
                    .padding(16.dp),
                horizontalAlignment = Alignment.End
            ) {
                Text(
                    text = expression.ifBlank { " " },
                    style = MaterialTheme.typography.titleMedium,
                    color = secondaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = resultText,
                    fontSize = 36.sp,
                    fontWeight = FontWeight.Light,
                    color = primaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.testTag("calc_result_text")
                )
            }

            val keys = listOf(
                listOf("C", "(", ")", "÷"),
                listOf("7", "8", "9", "×"),
                listOf("4", "5", "6", "-"),
                listOf("1", "2", "3", "+"),
                listOf("0", ".", "⌫", "=")
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                keys.forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        row.forEach { key ->
                            val isOperator = key in setOf("÷", "×", "-", "+", "=")
                            val isEquals = key == "="
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(54.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(
                                        when {
                                            isEquals -> accent
                                            isOperator -> accent.copy(alpha = 0.20f)
                                            else -> Color.White.copy(alpha = 0.08f)
                                        }
                                    )
                                    .border(
                                        0.7.dp,
                                        Color.White.copy(alpha = if (isOperator) 0.22f else 0.12f),
                                        RoundedCornerShape(16.dp)
                                    )
                                    .clickable {
                                        when (key) {
                                            "C" -> {
                                                expression = ""
                                                resultText = "0"
                                            }
                                            "⌫" -> {
                                                if (expression.isNotEmpty()) {
                                                    expression = expression.dropLast(1)
                                                    evaluateNow(expression)
                                                }
                                            }
                                            "=" -> {
                                                val res = evaluateMathExpression(expression)
                                                resultText = res
                                                if (res != "Error") expression = res
                                            }
                                            else -> {
                                                val token = when (key) {
                                                    "÷" -> "/"
                                                    "×" -> "*"
                                                    else -> key
                                                }
                                                expression += token
                                                evaluateNow(expression)
                                            }
                                        }
                                    }
                                    .testTag("calc_key_$key"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = key,
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = if (isEquals) Color.Black else if (isOperator) accent else primaryText
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TimerClockUtilityPanel(
    appearance: com.example.core.model.GlobalAppearanceConfig,
    focusTimerSeconds: Int,
    focusTimerRunning: Boolean,
    accent: Color,
    primaryText: Color,
    secondaryText: Color,
    onToggleFocusTimer: () -> Unit,
    onResetFocusTimer: () -> Unit,
    onOpenAlarms: () -> Unit
) {
    var stopwatchRunning by remember { mutableStateOf(false) }
    var stopwatchMs by remember { mutableLongStateOf(0L) }
    val laps = remember { mutableStateListOf<String>() }

    LaunchedEffect(stopwatchRunning) {
        while (stopwatchRunning) {
            delay(50L)
            stopwatchMs += 50L
        }
    }

    val mins = focusTimerSeconds / 60
    val secs = focusTimerSeconds % 60

    ObsidianGlassSurface(
        modifier = Modifier.fillMaxWidth(),
        appearance = appearance,
        glassTarget = GlassTargetSurface.PANELS
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Rounded.Timer, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                    Text("Focus Timer (Synced with Island)", style = MaterialTheme.typography.titleMedium, color = accent)
                }
                ObsidianActionPill("Alarms", icon = Icons.Rounded.Alarm, onClick = onOpenAlarms)
            }
            Text(
                text = String.format(Locale.US, "%02d:%02d", mins, secs),
                fontSize = 52.sp,
                fontWeight = FontWeight.Light,
                color = primaryText
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ObsidianActionPill(
                    label = if (focusTimerRunning) "Pause Focus" else "Start Focus",
                    icon = if (focusTimerRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    filledAccent = true,
                    onClick = onToggleFocusTimer,
                    modifier = Modifier.testTag("util_focus_toggle_btn")
                )
                ObsidianActionPill(
                    label = "Reset 25m",
                    icon = Icons.Rounded.Refresh,
                    onClick = onResetFocusTimer
                )
            }
        }
    }

    val swMins = (stopwatchMs / 60_000L).toInt()
    val swSecs = ((stopwatchMs % 60_000L) / 1000L).toInt()
    val swTenths = ((stopwatchMs % 1000L) / 10L).toInt()
    val swFormatted = String.format(Locale.US, "%02d:%02d.%02d", swMins, swSecs, swTenths)

    ObsidianGlassSurface(
        modifier = Modifier.fillMaxWidth(),
        appearance = appearance,
        glassTarget = GlassTargetSurface.PANELS
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("Precision Stopwatch", style = MaterialTheme.typography.titleMedium, color = accent)
            Text(swFormatted, fontSize = 40.sp, fontWeight = FontWeight.Light, color = primaryText)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ObsidianActionPill(
                    label = if (stopwatchRunning) "Stop" else "Start",
                    filledAccent = true,
                    onClick = { stopwatchRunning = !stopwatchRunning }
                )
                ObsidianActionPill(
                    label = "Lap",
                    onClick = { if (stopwatchMs > 0L) laps.add(0, "Lap ${laps.size + 1} · $swFormatted") }
                )
                ObsidianActionPill(
                    label = "Clear",
                    onClick = {
                        stopwatchRunning = false
                        stopwatchMs = 0L
                        laps.clear()
                    }
                )
            }
            if (laps.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
                    laps.take(5).forEach { lap ->
                        Text(lap, style = MaterialTheme.typography.bodyMedium, color = secondaryText)
                    }
                }
            }
        }
    }
}

@Composable
private fun DiagnosticsUtilityPanel(
    appearance: com.example.core.model.GlobalAppearanceConfig,
    telemetry: SystemTelemetrySnapshot,
    displayDiagnostics: DisplayRefreshDiagnostics,
    accent: Color,
    primaryText: Color,
    secondaryText: Color,
    onOpenSystemPanel: (String) -> Unit
) {
    val uptimeHours = telemetry.uptimeMillis / 3_600_000L
    val uptimeMins = (telemetry.uptimeMillis % 3_600_000L) / 60_000L

    ObsidianGlassSurface(modifier = Modifier.fillMaxWidth(), appearance = appearance, glassTarget = GlassTargetSurface.PANELS) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Rounded.NetworkCheck, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                Text("Connectivity & Radio Telemetry", style = MaterialTheme.typography.titleMedium, color = accent)
            }
            DiagMetricRow("Active Transport", telemetry.networkLabel, primaryText, secondaryText)
            DiagMetricRow("Wi-Fi Detail", telemetry.wifiDetailLabel, primaryText, secondaryText)
            DiagMetricRow("Airplane Mode", if (telemetry.isAirplaneModeOn) "Enabled" else "Off", primaryText, secondaryText)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ObsidianActionPill("Wi-Fi Panel", onClick = { onOpenSystemPanel("wifi") }, modifier = Modifier.weight(1f))
                ObsidianActionPill("Mobile Data", onClick = { onOpenSystemPanel("mobile_data") }, modifier = Modifier.weight(1f))
            }
        }
    }

    ObsidianGlassSurface(modifier = Modifier.fillMaxWidth(), appearance = appearance, glassTarget = GlassTargetSurface.PANELS) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Rounded.BatteryChargingFull, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                Text("Power & Thermal", style = MaterialTheme.typography.titleMedium, color = accent)
            }
            DiagMetricRow("Battery Level", "${telemetry.batteryPercent}% (${telemetry.chargingSourceLabel})", primaryText, secondaryText)
            DiagMetricRow("Battery Health", "${telemetry.batteryHealthLabel} · ${telemetry.batteryTempC}°C · ${telemetry.batteryVoltageMv} mV", primaryText, secondaryText)
            DiagMetricRow("Battery Saver", if (telemetry.isBatterySaverOn) "Active" else "Normal", primaryText, secondaryText)
        }
    }

    ObsidianGlassSurface(modifier = Modifier.fillMaxWidth(), appearance = appearance, glassTarget = GlassTargetSurface.PANELS) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Rounded.Memory, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                Text("Memory, Storage & Display", style = MaterialTheme.typography.titleMedium, color = accent)
            }
            DiagMetricRow("RAM Usage", String.format(Locale.US, "%.1f / %.1f GB", telemetry.ramUsedGb, telemetry.ramTotalGb), primaryText, secondaryText)
            DiagMetricRow("Internal Storage", String.format(Locale.US, "%.1f / %.1f GB", telemetry.storageUsedGb, telemetry.storageTotalGb), primaryText, secondaryText)
            DiagMetricRow("Display Panel", "${displayDiagnostics.activeHz.toInt()} Hz · ${String.format(Locale.US, "%.1f", displayDiagnostics.measuredFps)} FPS", primaryText, secondaryText)
            DiagMetricRow("Device Uptime", "${uptimeHours}h ${uptimeMins}m", primaryText, secondaryText)
        }
    }
}

@Composable
private fun DiagMetricRow(label: String, value: String, primary: Color, secondary: Color) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = secondary)
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, color = primary)
    }
}

@Composable
private fun HabitsAndNotesPanel(
    appearance: com.example.core.model.GlobalAppearanceConfig,
    habitEntries: List<HabitEntryEntity>,
    calendarNotes: List<CalendarNoteEntity>,
    accent: Color,
    primaryText: Color,
    secondaryText: Color,
    onAddHabit: (String) -> Unit,
    onToggleHabit: (HabitEntryEntity) -> Unit,
    onDeleteHabit: (String) -> Unit,
    onSaveCalendarNote: (String, String) -> Unit
) {
    var newHabitTitle by remember { mutableStateOf("") }
    val todayIso = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
    val dateOptions = remember {
        val cal = Calendar.getInstance()
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        (-1..3).map { offset ->
            val c = cal.clone() as Calendar
            c.add(Calendar.DAY_OF_YEAR, offset)
            fmt.format(c.time)
        }
    }
    var selectedDateIso by remember { mutableStateOf(todayIso) }
    val existingNote = calendarNotes.firstOrNull { it.dateIso == selectedDateIso }?.noteText ?: ""
    var noteDraft by remember(selectedDateIso, existingNote) { mutableStateOf(existingNote) }

    ObsidianGlassSurface(modifier = Modifier.fillMaxWidth(), appearance = appearance, glassTarget = GlassTargetSurface.PANELS) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Daily Habits (Persisted in Room)", style = MaterialTheme.typography.titleMedium, color = accent)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = newHabitTitle,
                    onValueChange = { newHabitTitle = it },
                    label = { Text("New habit (e.g. Read 20m)") },
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("habit_input_field"),
                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = primaryText, unfocusedTextColor = primaryText, focusedBorderColor = accent)
                )
                IconButton(
                    onClick = {
                        if (newHabitTitle.isNotBlank()) {
                            onAddHabit(newHabitTitle)
                            newHabitTitle = ""
                        }
                    },
                    modifier = Modifier.clip(CircleShape).background(accent).size(44.dp).testTag("habit_add_btn")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Add Habit", tint = Color.Black)
                }
            }

            if (habitEntries.isEmpty()) {
                Text("No habits yet. Add your first daily habit above.", style = MaterialTheme.typography.bodyMedium, color = secondaryText)
            } else {
                habitEntries.forEach { habit ->
                    val doneToday = habit.lastCompletedDateIso == todayIso
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.White.copy(alpha = 0.05f))
                            .clickable { onToggleHabit(habit) }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (doneToday) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                            contentDescription = "Toggle habit",
                            tint = if (doneToday) Color.White else secondaryText,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(habit.title, style = MaterialTheme.typography.bodyLarge, color = primaryText)
                            Text("Streak: ${habit.streakCount} day(s)", style = MaterialTheme.typography.labelSmall, color = accent)
                        }
                        IconButton(onClick = { onDeleteHabit(habit.id) }, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Delete Habit", tint = secondaryText, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }
    }

    ObsidianGlassSurface(modifier = Modifier.fillMaxWidth(), appearance = appearance, glassTarget = GlassTargetSurface.PANELS) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Rounded.EventNote, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                Text("Calendar Day Notes", style = MaterialTheme.typography.titleMedium, color = accent)
            }
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                dateOptions.forEach { dateIso ->
                    ObsidianFilterChip(
                        label = if (dateIso == todayIso) "Today" else dateIso.substring(5),
                        selected = selectedDateIso == dateIso,
                        onClick = { selectedDateIso = dateIso }
                    )
                }
            }
            OutlinedTextField(
                value = noteDraft,
                onValueChange = { noteDraft = it },
                label = { Text("Note for $selectedDateIso") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier.fillMaxWidth().testTag("calendar_note_field"),
                colors = OutlinedTextFieldDefaults.colors(focusedTextColor = primaryText, unfocusedTextColor = primaryText, focusedBorderColor = accent)
            )
            ObsidianActionPill(
                label = "Save Calendar Note",
                filledAccent = true,
                onClick = { onSaveCalendarNote(selectedDateIso, noteDraft) },
                modifier = Modifier.fillMaxWidth().testTag("calendar_note_save_btn")
            )
        }
    }
}

private class MathParser(private val clean: String) {
    private var pos = 0

    private fun peek(): Char? = clean.getOrNull(pos)

    fun parseExpr(): Double {
        var x = parseTerm()
        while (true) {
            when (peek()) {
                '+' -> {
                    pos++
                    x += parseTerm()
                }
                '-' -> {
                    pos++
                    x -= parseTerm()
                }
                else -> return x
            }
        }
    }

    private fun parseTerm(): Double {
        var x = parseFactor()
        while (true) {
            when (peek()) {
                '*' -> {
                    pos++
                    x *= parseFactor()
                }
                '/' -> {
                    pos++
                    val d = parseFactor()
                    if (d == 0.0) throw ArithmeticException("Divide by zero")
                    x /= d
                }
                else -> return x
            }
        }
    }

    private fun parseFactor(): Double {
        if (peek() == '+') {
            pos++
            return parseFactor()
        }
        if (peek() == '-') {
            pos++
            return -parseFactor()
        }
        if (peek() == '(') {
            pos++
            val v = parseExpr()
            if (peek() == ')') pos++
            return v
        }
        val start = pos
        while (peek()?.let { it.isDigit() || it == '.' } == true) pos++
        if (start == pos) throw IllegalArgumentException("Invalid token")
        return clean.substring(start, pos).toDouble()
    }

    fun isFullyConsumed(): Boolean = pos >= clean.length
}

internal fun evaluateMathExpression(raw: String): String {
    val clean = raw.replace(" ", "").replace("×", "*").replace("÷", "/")
    if (clean.isEmpty()) return "0"
    return runCatching {
        val parser = MathParser(clean)
        val value = parser.parseExpr()
        if (!parser.isFullyConsumed()) throw IllegalArgumentException("Trailing chars")
        if (value % 1.0 == 0.0 && value in -1e12..1e12) {
            value.toLong().toString()
        } else {
            String.format(Locale.US, "%.4f", value).trimEnd('0').trimEnd('.')
        }
    }.getOrElse { "Error" }
}
