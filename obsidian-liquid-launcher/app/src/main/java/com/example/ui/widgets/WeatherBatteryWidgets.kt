package com.example.ui.widgets

import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Grain
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WbTwilight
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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.model.WidgetType
import com.example.data.WeatherDataState
import com.example.data.WeatherRepository
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun RenderWeatherWidget(ctx: WidgetRenderContext) {
    val style = ctx.style
    val primary = ctx.primary
    val secondary = ctx.secondary
    val accent = ctx.accent
    val scale = ctx.scale

    if (ctx.widget.type == WidgetType.WEATHER_MOON_PHASE) {
        val moon = remember(ctx.nowMillis) { WeatherRepository.computeMoonPhase(ctx.nowMillis) }
        Row(
            modifier = Modifier
                .fillMaxSize()
                .clickable(onClick = ctx.onConfigureWeather),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Box(modifier = Modifier.size(64.dp), contentAlignment = Alignment.Center) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val r = size.minDimension / 2.2f
                    val center = Offset(size.width / 2f, size.height / 2f)
                    drawCircle(color = Color(0xFF101113), radius = r, center = center)
                    // Lit portion approximated cleanly by illumination fraction
                    val illumFrac = moon.illuminationPercent / 100f
                    drawArc(
                        color = Color(0xFFE8E8E8),
                        startAngle = if (moon.cycleFraction <= 0.5f) -90f else 90f,
                        sweepAngle = 180f,
                        useCenter = true,
                        topLeft = Offset(center.x - r, center.y - r),
                        size = Size(r * 2, r * 2)
                    )
                    if (illumFrac > 0.5f) {
                        val ovalW = r * 2f * ((illumFrac - 0.5f) * 2f)
                        drawOval(
                            color = Color(0xFFE8E8E8),
                            topLeft = Offset(center.x - ovalW / 2f, center.y - r),
                            size = Size(ovalW, r * 2f)
                        )
                    } else {
                        val shadowW = r * 2f * (1f - illumFrac * 2f)
                        drawOval(
                            color = Color(0xFF101113),
                            topLeft = Offset(center.x - shadowW / 2f, center.y - r),
                            size = Size(shadowW, r * 2f)
                        )
                    }
                    drawCircle(color = accent.copy(alpha = 0.35f), radius = r, center = center, style = Stroke(1.5f))
                }
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("LUNAR PHASE", fontSize = 9.sp, letterSpacing = 1.2.sp, color = accent)
                Text(moon.phaseName, style = MaterialTheme.typography.titleMedium, fontSize = (15f * scale).sp, color = primary, maxLines = 1)
                Text("${moon.illuminationPercent}% illuminated", style = MaterialTheme.typography.labelSmall, color = secondary)
            }
        }
        return
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clickable(onClick = ctx.onConfigureWeather),
        contentAlignment = Alignment.CenterStart
    ) {
        when (val w = ctx.weatherState) {
            is WeatherDataState.Unconfigured -> {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Cloud, contentDescription = "Weather", tint = accent, modifier = Modifier.size(style.iconSizeDp.dp))
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(ctx.widget.type.displayName, style = MaterialTheme.typography.titleMedium, color = primary)
                        Text("Tap to set city or location", style = MaterialTheme.typography.labelSmall, color = secondary)
                    }
                }
            }
            is WeatherDataState.Loading -> {
                Text("Fetching live Open-Meteo telemetry...", style = MaterialTheme.typography.bodyMedium, color = secondary)
            }
            is WeatherDataState.Error -> {
                Column {
                    Text("${ctx.widget.type.displayName} Offline", style = MaterialTheme.typography.titleMedium, color = primary)
                    Text("Tap to retry or pick city", style = MaterialTheme.typography.labelSmall, color = accent)
                }
            }
            is WeatherDataState.Live -> {
                when (ctx.widget.type) {
                    WidgetType.WEATHER_MINIMAL -> {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("${w.tempC}°", fontFamily = ctx.fontFamily, fontWeight = FontWeight.Light, fontSize = (28f * scale).sp, color = primary)
                            Column(horizontalAlignment = Alignment.End) {
                                Text(w.condition, style = MaterialTheme.typography.labelLarge, color = primary, maxLines = 1)
                                if (style.showSubtitle) Text(w.cityName, style = MaterialTheme.typography.labelSmall, color = secondary, maxLines = 1)
                            }
                        }
                    }

                    WidgetType.WEATHER_GLASS -> {
                        Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.WbSunny, contentDescription = w.condition, tint = accent, modifier = Modifier.size(22.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Column {
                                        Text(w.cityName, style = MaterialTheme.typography.titleMedium, color = primary, maxLines = 1)
                                        Text(w.condition, style = MaterialTheme.typography.labelSmall, color = secondary)
                                    }
                                }
                                Text("${w.tempC}°C", fontFamily = ctx.fontFamily, fontWeight = FontWeight.Light, fontSize = (32f * scale).sp, color = primary)
                            }
                            if (w.hourly.isNotEmpty()) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    w.hourly.take(5).forEach { slot ->
                                        Column(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(Color.White.copy(alpha = 0.05f))
                                                .padding(horizontal = 8.dp, vertical = 4.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Text(slot.timeLabel, fontSize = 10.sp, color = secondary)
                                            Text("${slot.tempC}°", style = MaterialTheme.typography.labelLarge, color = primary)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    WidgetType.WEATHER_DASHBOARD -> {
                        Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column {
                                    Text(w.cityName.uppercase(), fontSize = 10.sp, letterSpacing = 1.2.sp, color = accent)
                                    Text("${w.tempC}°C · ${w.condition}", style = MaterialTheme.typography.titleMedium, color = primary)
                                }
                                Text("H:${w.highC}°  L:${w.lowC}°", style = MaterialTheme.typography.labelSmall, color = secondary)
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                InfoPillTile("Sunrise", w.sunrise, accent, Modifier.weight(1f))
                                InfoPillTile("Rain", "${w.hourly.firstOrNull()?.rainChancePct ?: 0}%", primary, Modifier.weight(1f))
                                InfoPillTile("AQI", w.usAqi?.toString() ?: "--", accent, Modifier.weight(1f))
                            }
                        }
                    }

                    WidgetType.WEATHER_CURRENT -> {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.WbSunny, contentDescription = w.condition, tint = accent, modifier = Modifier.size(style.iconSizeDp.dp))
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text("${w.tempC}°C · ${w.cityName}", style = MaterialTheme.typography.titleMedium, color = primary, maxLines = 1)
                                if (style.showSubtitle) {
                                    Text("${w.condition} · H:${w.highC}° L:${w.lowC}°", style = MaterialTheme.typography.bodyMedium, color = secondary, maxLines = 1)
                                }
                            }
                        }
                    }

                    WidgetType.WEATHER_HOURLY -> {
                        val slots = w.hourly.take(5)
                        Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
                            if (slots.size >= 2) {
                                Canvas(modifier = Modifier.fillMaxWidth().height(26.dp)) {
                                    val minT = slots.minOf { it.tempC }.toFloat()
                                    val maxT = slots.maxOf { it.tempC }.toFloat().coerceAtLeast(minT + 1f)
                                    val stepX = size.width / (slots.size - 1).coerceAtLeast(1)
                                    val pts = slots.mapIndexed { idx, s ->
                                        val norm = (s.tempC - minT) / (maxT - minT)
                                        Offset(idx * stepX, size.height - 4f - norm * (size.height - 8f))
                                    }
                                    val path = Path().apply {
                                        pts.forEachIndexed { idx, p ->
                                            if (idx == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y)
                                        }
                                    }
                                    drawPath(path, color = accent, style = Stroke(2.2.dp.toPx(), cap = StrokeCap.Round))
                                    pts.forEach { p -> drawCircle(color = primary, radius = 3.dp.toPx(), center = p) }
                                }
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                slots.forEach { slot ->
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(slot.timeLabel, fontSize = 10.sp, color = secondary)
                                        Text("${slot.tempC}°", style = MaterialTheme.typography.labelLarge, color = primary)
                                    }
                                }
                            }
                        }
                    }

                    WidgetType.WEATHER_WEEKLY -> {
                        val days = w.daily.take(4)
                        val globalMin = (days.minOfOrNull { it.minC } ?: 0).toFloat()
                        val globalMax = (days.maxOfOrNull { it.maxC } ?: 30).toFloat().coerceAtLeast(globalMin + 1f)
                        Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceEvenly) {
                            days.forEach { day ->
                                val startFrac = ((day.minC - globalMin) / (globalMax - globalMin)).coerceIn(0f, 1f)
                                val endFrac = ((day.maxC - globalMin) / (globalMax - globalMin)).coerceIn(startFrac + 0.08f, 1f)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(day.dayLabel, style = MaterialTheme.typography.labelSmall, color = secondary, modifier = Modifier.width(42.dp))
                                    Text("${day.minC}°", style = MaterialTheme.typography.labelSmall, color = secondary, modifier = Modifier.width(28.dp))
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(5.dp)
                                            .clip(RoundedCornerShape(50))
                                            .background(Color.White.copy(alpha = 0.10f))
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(endFrac)
                                                .fillMaxHeight()
                                                .clip(RoundedCornerShape(50))
                                                .background(Brush.horizontalGradient(listOf(secondary.copy(alpha = 0.5f), accent)))
                                        )
                                    }
                                    Text("${day.maxC}°", style = MaterialTheme.typography.labelSmall, color = primary, modifier = Modifier.width(28.dp))
                                }
                            }
                        }
                    }

                    WidgetType.WEATHER_SUNRISE -> {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.WbTwilight, contentDescription = null, tint = accent, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Sunrise", style = MaterialTheme.typography.labelSmall, color = secondary)
                                }
                                Text(w.sunrise, style = MaterialTheme.typography.titleMedium, color = accent)
                            }
                            Canvas(modifier = Modifier.weight(1f).height(34.dp).padding(horizontal = 12.dp)) {
                                val path = Path().apply {
                                    moveTo(0f, size.height * 0.85f)
                                    quadraticTo(size.width / 2f, -size.height * 0.2f, size.width, size.height * 0.85f)
                                }
                                drawLine(
                                    color = primary.copy(alpha = 0.16f),
                                    start = Offset(0f, size.height * 0.85f),
                                    end = Offset(size.width, size.height * 0.85f),
                                    strokeWidth = 1.5f
                                )
                                drawPath(path, color = accent.copy(alpha = 0.7f), style = Stroke(2.dp.toPx()))
                                drawCircle(color = accent, radius = 4.5.dp.toPx(), center = Offset(size.width * 0.5f, size.height * 0.34f))
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("Sunset", style = MaterialTheme.typography.labelSmall, color = secondary)
                                Text(w.sunset, style = MaterialTheme.typography.titleMedium, color = primary)
                            }
                        }
                    }

                    WidgetType.WEATHER_RAIN -> {
                        val slots = w.hourly.take(6)
                        Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.WaterDrop, contentDescription = "Rain", tint = accent, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("PRECIPITATION %", fontSize = 9.sp, letterSpacing = 1.sp, color = secondary)
                                }
                                Text(w.cityName, style = MaterialTheme.typography.labelSmall, color = primary)
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth().weight(1f).padding(top = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.Bottom
                            ) {
                                slots.forEach { slot ->
                                    Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text("${slot.rainChancePct}%", fontSize = 9.sp, color = primary)
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(0.55f)
                                                .height((8f + slot.rainChancePct * 0.2f).coerceIn(6f, 28f).dp)
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(accent.copy(alpha = (0.3f + slot.rainChancePct / 120f).coerceIn(0.25f, 0.95f)))
                                        )
                                        Text(slot.timeLabel.take(2), fontSize = 9.sp, color = secondary)
                                    }
                                }
                            }
                        }
                    }

                    WidgetType.WEATHER_AIR_QUALITY -> {
                        val aqi = w.usAqi
                        val aqiStatus = when {
                            aqi == null -> "Unavailable"
                            aqi <= 50 -> "Good"
                            aqi <= 100 -> "Moderate"
                            aqi <= 150 -> "Sensitive"
                            else -> "Elevated"
                        }
                        Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.Air, contentDescription = "AQI", tint = accent, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("AIR QUALITY", fontSize = 9.sp, letterSpacing = 1.sp, color = secondary)
                                }
                                Text(aqiStatus, style = MaterialTheme.typography.labelSmall, color = accent)
                            }
                            Text(
                                text = aqi?.toString() ?: "--",
                                fontFamily = ctx.fontFamily,
                                fontWeight = FontWeight.Light,
                                fontSize = (32f * scale).sp,
                                color = primary
                            )
                            Text(
                                text = if (w.pm25 != null) String.format(Locale.US, "PM2.5: %.1f µg/m³", w.pm25) else "Open-Meteo Air Quality",
                                style = MaterialTheme.typography.labelSmall,
                                color = secondary,
                                maxLines = 1
                            )
                        }
                    }

                    WidgetType.WEATHER_MAP -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color(0xFF08090B))
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val step = 22.dp.toPx()
                                var x = 0f
                                while (x < size.width) {
                                    drawLine(Color.White.copy(alpha = 0.06f), Offset(x, 0f), Offset(x, size.height), 1f)
                                    x += step
                                }
                                var y = 0f
                                while (y < size.height) {
                                    drawLine(Color.White.copy(alpha = 0.06f), Offset(0f, y), Offset(size.width, y), 1f)
                                    y += step
                                }
                                val cx = size.width * 0.68f
                                val cy = size.height * 0.48f
                                drawCircle(accent.copy(alpha = 0.16f), radius = 32.dp.toPx(), center = Offset(cx, cy))
                                drawCircle(accent.copy(alpha = 0.35f), radius = 18.dp.toPx(), center = Offset(cx, cy), style = Stroke(1.2.dp.toPx()))
                                drawCircle(accent, radius = 4.dp.toPx(), center = Offset(cx, cy))
                            }
                            Column(
                                modifier = Modifier.fillMaxSize().padding(10.dp),
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = accent, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(w.cityName, style = MaterialTheme.typography.labelLarge, color = primary)
                                }
                                Column {
                                    Text("${w.tempC}°C · ${w.condition}", style = MaterialTheme.typography.titleMedium, color = primary)
                                    Text(String.format(Locale.US, "%.2f°, %.2f°", w.latitude, w.longitude), fontFamily = FontFamily.Monospace, fontSize = 10.sp, color = secondary)
                                }
                            }
                        }
                    }

                    else -> Unit
                }
            }
        }
    }
}

@Composable
fun RenderBatteryWidget(ctx: WidgetRenderContext) {
    val t = ctx.telemetry
    val primary = ctx.primary
    val secondary = ctx.secondary
    val accent = ctx.accent
    val scale = ctx.scale
    val pct = t.batteryPercent.coerceIn(0, 100)
    val frac = pct / 100f

    when (ctx.widget.type) {
        WidgetType.BATT_CIRCULAR -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Canvas(modifier = Modifier.fillMaxSize(0.84f)) {
                    val strokeW = 7.dp.toPx()
                    drawCircle(color = primary.copy(alpha = 0.12f), style = Stroke(strokeW))
                    drawArc(
                        color = accent,
                        startAngle = -90f,
                        sweepAngle = frac * 360f,
                        useCenter = false,
                        style = Stroke(strokeW, cap = StrokeCap.Round)
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    if (t.isCharging) {
                        Icon(Icons.Rounded.Bolt, contentDescription = "Charging", tint = accent, modifier = Modifier.size(14.dp))
                    }
                    Text("$pct%", fontFamily = ctx.fontFamily, fontWeight = FontWeight.SemiBold, fontSize = (20f * scale).sp, color = primary)
                    if (ctx.style.showSubtitle) Text(t.chargingSourceLabel, fontSize = 9.sp, color = secondary)
                }
            }
        }

        WidgetType.BATT_RING -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Canvas(modifier = Modifier.fillMaxSize(0.88f)) {
                    val outerStroke = 5.dp.toPx()
                    val innerInset = 11.dp.toPx()
                    drawCircle(color = primary.copy(alpha = 0.12f), style = Stroke(outerStroke))
                    drawArc(
                        color = primary,
                        startAngle = -90f,
                        sweepAngle = frac * 360f,
                        useCenter = false,
                        style = Stroke(outerStroke, cap = StrokeCap.Round)
                    )
                    drawArc(
                        color = accent.copy(alpha = 0.55f),
                        startAngle = -90f,
                        sweepAngle = frac * 360f,
                        useCenter = false,
                        topLeft = Offset(innerInset, innerInset),
                        size = Size(size.width - innerInset * 2f, size.height - innerInset * 2f),
                        style = Stroke(2.2.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("$pct", fontFamily = ctx.fontFamily, fontWeight = FontWeight.Light, fontSize = (24f * scale).sp, color = primary)
                    Text("PERCENT", fontSize = 8.sp, letterSpacing = 1.2.sp, color = accent)
                }
            }
        }

        WidgetType.SYS_BATTERY -> {
            Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Icon(
                        imageVector = if (t.isCharging) Icons.Rounded.BatteryChargingFull else Icons.Rounded.BatteryStd,
                        contentDescription = "Battery",
                        tint = accent,
                        modifier = Modifier.size(18.dp)
                    )
                    Text("$pct%", style = MaterialTheme.typography.titleMedium, color = primary)
                }
                LinearProgressIndicator(
                    progress = { frac },
                    modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(50)),
                    color = accent,
                    trackColor = Color.White.copy(alpha = 0.12f)
                )
            }
        }

        WidgetType.BATT_MINIMAL -> {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("$pct%", fontFamily = ctx.fontFamily, fontWeight = FontWeight.Light, fontSize = (26f * scale).sp, color = primary)
                if (ctx.style.showSubtitle) Text(if (t.isCharging) "CHG" else "BAT", fontSize = 9.sp, letterSpacing = 1.4.sp, color = accent)
            }
        }

        WidgetType.BATT_SEGMENTED -> {
            val segments = 10
            val litCount = ((pct / 10f)).toInt().coerceIn(0, segments)
            Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("POWER CELLS", fontSize = 9.sp, letterSpacing = 1.2.sp, color = secondary)
                    Text("$pct% · ${t.chargingSourceLabel}", style = MaterialTheme.typography.labelSmall, color = accent)
                }
                Row(modifier = Modifier.fillMaxWidth().height(16.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    for (i in 0 until segments) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(4.dp))
                                .background(if (i < litCount) accent else Color.White.copy(alpha = 0.10f))
                        )
                    }
                }
            }
        }

        WidgetType.BATT_CHARGING -> {
            Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(accent.copy(alpha = if (t.isCharging) 0.25f else 0.10f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Bolt, contentDescription = "Charge", tint = accent, modifier = Modifier.size(18.dp))
                    }
                    Text(if (t.isCharging) "ACTIVE" else "STANDBY", fontSize = 9.sp, letterSpacing = 1.2.sp, color = accent)
                }
                Column {
                    Text("$pct%", fontFamily = ctx.fontFamily, fontWeight = FontWeight.Medium, fontSize = (28f * scale).sp, color = primary)
                    Text(
                        text = if (t.isCharging) "${t.chargingSourceLabel} · ${t.batteryVoltageMv} mV" else "On Battery · ${String.format(Locale.US, "%.1f°C", t.batteryTempC)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = secondary,
                        maxLines = 1
                    )
                }
            }
        }

        WidgetType.BATT_HEALTH -> {
            Row(modifier = Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Column {
                    Text("BATTERY HEALTH", fontSize = 9.sp, letterSpacing = 1.2.sp, color = accent)
                    Text("${t.batteryHealthLabel} · $pct%", style = MaterialTheme.typography.titleMedium, color = primary)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(horizontalAlignment = Alignment.End) {
                        Text("TEMP", fontSize = 9.sp, color = secondary)
                        Text(String.format(Locale.US, "%.1f°C", t.batteryTempC), style = MaterialTheme.typography.labelLarge, color = primary)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("SOURCE", fontSize = 9.sp, color = secondary)
                        Text(t.chargingSourceLabel, style = MaterialTheme.typography.labelLarge, color = accent)
                    }
                }
            }
        }

        else -> Unit
    }
}

@Composable
private fun InfoPillTile(label: String, value: String, valueColor: Color, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Color.White.copy(alpha = 0.05f))
            .border(0.6.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(10.dp))
            .padding(horizontal = 8.dp, vertical = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(label.uppercase(), fontSize = 8.5.sp, color = Color(0xFFA0A0A0))
        Text(value, style = MaterialTheme.typography.labelLarge, color = valueColor, maxLines = 1)
    }
}
