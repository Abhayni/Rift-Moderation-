package com.example.ui.widgets

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.model.WidgetType
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@Composable
fun RenderMusicWidget(ctx: WidgetRenderContext) {
    val m = ctx.mediaState
    val primary = ctx.primary
    val secondary = ctx.secondary
    val accent = ctx.accent
    val titleText = if (m.hasTrack) m.title else if (m.isAudioActiveOnDevice) "System Audio Active" else "No Media Playing"
    val artistText = if (m.hasTrack) m.artist else if (m.isAudioActiveOnDevice) "Device Audio" else "Obsidian Audio"
    val playing = m.isPlaying || m.isAudioActiveOnDevice

    when (ctx.widget.type) {
        WidgetType.MUSIC_COMPACT, WidgetType.MUSIC_GLASS -> {
            Row(
                modifier = Modifier.fillMaxSize().clickable(onClick = ctx.onOpenMusicPlayer),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MonochromeWaveformBox(playing, m.hasTrack, primary, Modifier.size(52.dp))
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
                    Text(artistText, style = MaterialTheme.typography.labelSmall, color = secondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(titleText, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium, color = primary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Spacer(Modifier.height(2.dp))
                    TransportRow(playing, primary, accent, ctx.onPrevTrack, ctx.onTogglePlayPause, ctx.onNextTrack)
                }
            }
        }

        WidgetType.MUSIC_ALBUM_ART -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable(onClick = ctx.onOpenMusicPlayer)
            ) {
                Image(
                    painter = painterResource(R.drawable.img_wall_moon_peaks),
                    contentDescription = titleText,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.15f), Color.Black.copy(alpha = 0.85f))))
                )
                Column(
                    modifier = Modifier.fillMaxSize().padding(10.dp),
                    verticalArrangement = Arrangement.Bottom
                ) {
                    Text(titleText, style = MaterialTheme.typography.labelLarge, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(artistText, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.72f), maxLines = 1)
                    Spacer(Modifier.height(4.dp))
                    TransportRow(playing, Color.White, accent, ctx.onPrevTrack, ctx.onTogglePlayPause, ctx.onNextTrack)
                }
            }
        }

        WidgetType.MUSIC_MINIMAL -> {
            Row(
                modifier = Modifier.fillMaxSize().clickable(onClick = ctx.onOpenMusicPlayer),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(titleText, style = MaterialTheme.typography.titleMedium, color = primary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (ctx.style.showSubtitle) Text(artistText, style = MaterialTheme.typography.labelSmall, color = secondary, maxLines = 1)
                }
                TransportRow(playing, primary, accent, ctx.onPrevTrack, ctx.onTogglePlayPause, ctx.onNextTrack)
            }
        }

        WidgetType.MUSIC_FULL -> {
            Column(
                modifier = Modifier.fillMaxSize().clickable(onClick = ctx.onOpenMusicPlayer),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Image(
                        painter = painterResource(R.drawable.img_wall_moon_peaks),
                        contentDescription = titleText,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(48.dp).clip(RoundedCornerShape(12.dp))
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("NOW PLAYING", fontSize = 9.sp, letterSpacing = 1.2.sp, color = accent)
                        Text(titleText, style = MaterialTheme.typography.titleMedium, color = primary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(artistText, style = MaterialTheme.typography.labelSmall, color = secondary, maxLines = 1)
                    }
                }
                val prog = if (m.durationMs > 0L) (m.positionMs.toFloat() / m.durationMs.toFloat()).coerceIn(0f, 1f) else 0f
                LinearProgressIndicator(
                    progress = { prog },
                    modifier = Modifier.fillMaxWidth().height(3.dp).clip(RoundedCornerShape(50)),
                    color = accent,
                    trackColor = Color.White.copy(alpha = 0.14f)
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(if (playing) "ACTIVE" else "PAUSED", fontSize = 9.sp, color = secondary)
                    TransportRow(playing, primary, accent, ctx.onPrevTrack, ctx.onTogglePlayPause, ctx.onNextTrack)
                }
            }
        }

        WidgetType.MUSIC_TRANSPARENT -> {
            Row(
                modifier = Modifier.fillMaxSize().clickable(onClick = ctx.onOpenMusicPlayer),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(titleText, style = MaterialTheme.typography.labelLarge, color = primary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(artistText, style = MaterialTheme.typography.labelSmall, color = secondary, maxLines = 1)
                    }
                }
                TransportRow(playing, primary, accent, ctx.onPrevTrack, ctx.onTogglePlayPause, ctx.onNextTrack)
            }
        }

        WidgetType.MUSIC_WAVEFORM -> {
            Column(
                modifier = Modifier.fillMaxSize().clickable(onClick = ctx.onOpenMusicPlayer),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(titleText, style = MaterialTheme.typography.titleMedium, color = primary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(artistText, style = MaterialTheme.typography.labelSmall, color = secondary, maxLines = 1)
                    }
                    TransportRow(playing, primary, accent, ctx.onPrevTrack, ctx.onTogglePlayPause, ctx.onNextTrack)
                }
                Canvas(modifier = Modifier.fillMaxWidth().height(36.dp)) {
                    val bars = 26
                    val step = size.width / bars
                    val midY = size.height / 2f
                    for (i in 0 until bars) {
                        val pattern = 0.25f + ((i * 7 + 3) % 10) / 13f
                        val h = size.height * pattern * (if (playing) 1f else 0.55f)
                        val x = i * step + step / 2f
                        drawLine(
                            color = if (i % 4 == 0) accent else primary.copy(alpha = 0.72f),
                            start = Offset(x, midY - h / 2f),
                            end = Offset(x, midY + h / 2f),
                            strokeWidth = 2.6f,
                            cap = StrokeCap.Round
                        )
                    }
                }
            }
        }

        WidgetType.MUSIC_VISUALIZER -> {
            Column(
                modifier = Modifier.fillMaxSize().clickable(onClick = ctx.onOpenMusicPlayer),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(titleText, style = MaterialTheme.typography.labelLarge, color = primary, maxLines = 1, modifier = Modifier.weight(1f))
                    Text(if (playing) "LIVE SPECTRUM" else "IDLE", fontSize = 9.sp, letterSpacing = 1.sp, color = accent)
                }
                Canvas(modifier = Modifier.fillMaxWidth().height(22.dp)) {
                    val bars = 22
                    val step = size.width / bars
                    for (i in 0 until bars) {
                        val level = 0.2f + ((i * 5 + 2) % 9) / 10f
                        val barH = size.height * level * (if (playing) 1f else 0.4f)
                        drawLine(
                            color = accent.copy(alpha = 0.45f + level * 0.5f),
                            start = Offset(i * step + step / 2f, size.height),
                            end = Offset(i * step + step / 2f, size.height - barH),
                            strokeWidth = 3f,
                            cap = StrokeCap.Round
                        )
                    }
                }
            }
        }

        WidgetType.MUSIC_NOW_PLAYING -> {
            Row(
                modifier = Modifier.fillMaxSize().clickable(onClick = ctx.onOpenMusicPlayer),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("ON AIR", fontSize = 8.5.sp, letterSpacing = 1.2.sp, color = accent)
                    Text(titleText, style = MaterialTheme.typography.labelLarge, color = primary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.18f))
                        .clickable(onClick = ctx.onTogglePlayPause),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = "Play/Pause",
                        tint = accent,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        else -> Unit
    }
}

@Composable
fun RenderProductivityWidget(ctx: WidgetRenderContext) {
    val primary = ctx.primary
    val secondary = ctx.secondary
    val accent = ctx.accent
    val scale = ctx.scale
    val w = ctx.widget

    when (w.type) {
        WidgetType.PROD_HABIT_TRACKER -> {
            val habits = w.habitItems.ifEmpty { listOf("Morning Walk", "Deep Focus 90m", "Hydrate 2.5L") }
            val completedCount = w.completedHabitIndices.count { it in habits.indices }
            val pct = (completedCount.toFloat() / habits.size.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
            Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(w.customTitle.ifBlank { "HABIT STREAKS" }, fontSize = 9.5.sp, letterSpacing = 1.2.sp, color = accent)
                    Text("$completedCount/${habits.size} today", fontSize = 10.sp, color = secondary)
                }
                LinearProgressIndicator(
                    progress = { pct },
                    modifier = Modifier.fillMaxWidth().height(3.dp).clip(RoundedCornerShape(50)),
                    color = accent,
                    trackColor = Color.White.copy(alpha = 0.14f)
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    habits.take(3).forEachIndexed { idx, habit ->
                        val done = idx in w.completedHabitIndices
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (done) accent.copy(alpha = 0.20f) else Color.White.copy(alpha = 0.06f))
                                .border(
                                    0.7.dp,
                                    if (done) accent.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.12f),
                                    RoundedCornerShape(10.dp)
                                )
                                .clickable { ctx.onToggleHabitItem(idx) }
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (done) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                contentDescription = habit,
                                tint = if (done) accent else secondary,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = habit,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (done) primary else secondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        WidgetType.PROD_CALENDAR -> {
            val dayNum = remember(ctx.nowMillis) { SimpleDateFormat("d", Locale.getDefault()).format(ctx.date) }
            val monthName = remember(ctx.nowMillis) { SimpleDateFormat("MMMM", Locale.getDefault()).format(ctx.date) }
            val weekday = remember(ctx.nowMillis) { SimpleDateFormat("EEEE", Locale.getDefault()).format(ctx.date) }
            Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.CalendarToday, contentDescription = null, tint = accent, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(monthName, style = MaterialTheme.typography.labelLarge, color = accent)
                }
                Text(dayNum, fontFamily = ctx.fontFamily, fontSize = (36f * scale).sp, fontWeight = FontWeight.Light, color = primary)
                Text(weekday, style = MaterialTheme.typography.bodyMedium, color = secondary)
            }
        }

        WidgetType.PROD_MONTHLY_CALENDAR -> {
            val cal = remember(ctx.nowMillis) { Calendar.getInstance().apply { time = ctx.date } }
            val today = cal.get(Calendar.DAY_OF_MONTH)
            val monthTitle = remember(ctx.nowMillis) { SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(ctx.date).uppercase() }
            val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
            val firstDayCal = (cal.clone() as Calendar).apply { set(Calendar.DAY_OF_MONTH, 1) }
            val leadingBlanks = (firstDayCal.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY).coerceIn(0, 6)
            val cells = remember(daysInMonth, leadingBlanks) {
                List(leadingBlanks) { null } + (1..daysInMonth).toList()
            }
            Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(monthTitle, fontSize = 10.sp, letterSpacing = 1.2.sp, color = accent)
                    Text("TODAY · $today", fontSize = 10.sp, color = secondary)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    listOf("S", "M", "T", "W", "T", "F", "S").forEach { d ->
                        Text(d, fontSize = 9.sp, color = secondary, modifier = Modifier.weight(1f), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                    }
                }
                cells.chunked(7).take(6).forEach { week ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        for (i in 0 until 7) {
                            val day = week.getOrNull(i)
                            val isToday = day == today
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(18.dp)
                                    .clip(CircleShape)
                                    .background(if (isToday) accent else Color.Transparent),
                                contentAlignment = Alignment.Center
                            ) {
                                if (day != null) {
                                    Text(
                                        text = day.toString(),
                                        fontSize = 10.sp,
                                        fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
                                        color = if (isToday) Color.Black else primary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        WidgetType.PROD_AGENDA -> {
            Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
                Text(w.customTitle.ifBlank { "Today's Agenda" }, style = MaterialTheme.typography.titleMedium, color = primary)
                w.reminderItems.take(3).forEachIndexed { idx, entry ->
                    Text(
                        text = "• $entry",
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (idx == 0) accent else secondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        WidgetType.PROD_TODO -> {
            Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(w.customTitle.ifBlank { "Checklist" }, style = MaterialTheme.typography.labelLarge, color = accent)
                w.todoItems.take(4).forEachIndexed { idx, task ->
                    val done = idx in w.completedTodoIndices
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { ctx.onToggleTodoItem(idx) }
                            .padding(vertical = 2.dp)
                    ) {
                        Icon(
                            imageVector = if (done) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                            contentDescription = null,
                            tint = if (done) accent else secondary,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = task,
                            style = MaterialTheme.typography.bodyMedium,
                            textDecoration = if (done) TextDecoration.LineThrough else TextDecoration.None,
                            color = if (done) secondary else primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        WidgetType.PROD_NOTES -> {
            Column(modifier = Modifier.fillMaxSize()) {
                Text(w.customTitle.ifBlank { "Obsidian Note" }, style = MaterialTheme.typography.labelLarge, color = accent)
                Spacer(Modifier.height(4.dp))
                Text(w.customNote, style = MaterialTheme.typography.bodyMedium, color = primary, maxLines = 4, overflow = TextOverflow.Ellipsis)
            }
        }

        WidgetType.PROD_COUNTDOWN -> {
            Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text(w.countdownLabel, style = MaterialTheme.typography.labelLarge, color = secondary)
                    Text("${w.countdownDays} days left", style = MaterialTheme.typography.titleMedium, color = primary)
                }
                Text("${w.countdownDays}D", fontFamily = ctx.fontFamily, fontSize = 24.sp, fontWeight = FontWeight.SemiBold, color = accent)
            }
        }

        WidgetType.PROD_FOCUS_TIMER -> {
            val mins = ctx.focusTimerSeconds / 60
            val secs = ctx.focusTimerSeconds % 60
            val progress = (ctx.focusTimerSeconds / (25f * 60f)).coerceIn(0f, 1f)
            Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
                Row(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Timer, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(w.customTitle.ifBlank { "Focus Session" }, style = MaterialTheme.typography.labelLarge, color = secondary)
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            String.format(Locale.US, "%02d:%02d", mins, secs),
                            fontFamily = ctx.fontFamily,
                            fontSize = (32f * scale).sp,
                            fontWeight = FontWeight.Light,
                            color = primary
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(accent)
                                .clickable(onClick = ctx.onToggleFocusTimer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (ctx.focusTimerRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = "Toggle Focus Timer",
                                tint = Color.Black
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.08f))
                                .clickable(onClick = ctx.onResetFocusTimer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "Reset Timer", tint = primary, modifier = Modifier.size(18.dp))
                        }
                    }
                }
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(50)),
                    color = accent,
                    trackColor = Color.White.copy(alpha = 0.12f)
                )
            }
        }

        WidgetType.PROD_DIGITAL_PLANNER -> {
            Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(w.customTitle.ifBlank { "DAILY PLANNER" }, fontSize = 9.5.sp, letterSpacing = 1.2.sp, color = accent)
                    Text(ctx.dateStr, fontSize = 9.5.sp, color = secondary)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.White.copy(alpha = 0.05f))
                            .padding(8.dp)
                    ) {
                        Text("AM FOCUS", fontSize = 8.5.sp, color = accent)
                        Text(w.todoItems.firstOrNull() ?: "Morning Block", style = MaterialTheme.typography.labelMedium, color = primary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.White.copy(alpha = 0.05f))
                            .padding(8.dp)
                    ) {
                        Text("PM REVIEW", fontSize = 8.5.sp, color = secondary)
                        Text(w.todoItems.getOrNull(1) ?: "Evening Sync", style = MaterialTheme.typography.labelMedium, color = primary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }

        WidgetType.PROD_DAILY_GOALS -> {
            val total = w.goalItems.size.coerceAtLeast(1)
            val doneCount = w.completedGoalIndices.count { it in w.goalItems.indices }
            val frac = doneCount.toFloat() / total.toFloat()
            Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("GOALS", fontSize = 9.5.sp, letterSpacing = 1.2.sp, color = accent)
                    Box(modifier = Modifier.size(26.dp), contentAlignment = Alignment.Center) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawCircle(color = primary.copy(alpha = 0.14f), style = Stroke(3.dp.toPx()))
                            drawArc(accent, -90f, frac * 360f, false, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round))
                        }
                        Text("$doneCount", fontSize = 9.sp, color = primary)
                    }
                }
                w.goalItems.take(3).forEachIndexed { idx, goal ->
                    val done = idx in w.completedGoalIndices
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth().clickable { ctx.onToggleGoalItem(idx) }
                    ) {
                        Icon(
                            if (done) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                            contentDescription = null,
                            tint = if (done) accent else secondary,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(goal, style = MaterialTheme.typography.labelMedium, color = if (done) secondary else primary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }

        WidgetType.PROD_REMINDERS -> {
            Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
                Text(w.customTitle.ifBlank { "REMINDERS" }, fontSize = 9.sp, letterSpacing = 1.2.sp, color = accent)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    w.reminderItems.take(2).forEach { rem ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color.White.copy(alpha = 0.06f))
                                .border(0.6.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(10.dp))
                                .padding(horizontal = 8.dp, vertical = 5.dp)
                        ) {
                            Text(rem, style = MaterialTheme.typography.labelSmall, color = primary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }

        else -> Unit
    }
}

@Composable
private fun MonochromeWaveformBox(
    playing: Boolean,
    hasTrack: Boolean,
    primary: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFF08090B))
            .border(0.8.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(14.dp))
            .padding(horizontal = 6.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val bars = 14
            val step = size.width / bars
            val midY = size.height / 2f
            val heights = listOf(0.24f, 0.42f, 0.65f, 0.88f, 0.56f, 0.96f, 0.72f, 0.92f, 0.60f, 0.82f, 0.48f, 0.70f, 0.36f, 0.22f)
            for (i in 0 until bars) {
                val h = size.height * heights[i] * (if (playing) 1f else 0.78f)
                val x = i * step + step / 2f
                drawLine(
                    color = primary.copy(alpha = if (playing || hasTrack) 0.90f else 0.58f),
                    start = Offset(x, midY - h / 2f),
                    end = Offset(x, midY + h / 2f),
                    strokeWidth = 2.4f,
                    cap = StrokeCap.Round
                )
            }
        }
    }
}

@Composable
private fun TransportRow(
    playing: Boolean,
    primary: Color,
    accent: Color,
    onPrev: () -> Unit,
    onToggle: () -> Unit,
    onNext: () -> Unit
) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous", tint = primary, modifier = Modifier.size(20.dp).clickable(onClick = onPrev))
        Icon(
            imageVector = if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
            contentDescription = "Play or Pause",
            tint = accent,
            modifier = Modifier.size(22.dp).clickable(onClick = onToggle)
        )
        Icon(Icons.Rounded.SkipNext, contentDescription = "Next", tint = primary, modifier = Modifier.size(20.dp).clickable(onClick = onNext))
    }
}
