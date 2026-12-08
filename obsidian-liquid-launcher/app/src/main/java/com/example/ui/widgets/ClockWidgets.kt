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
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.model.WidgetType
import com.example.data.WeatherDataState
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

internal data class CircularClockGeometry(
    val center: Offset,
    val radius: Float
) {
    val topLeft: Offset
        get() = Offset(center.x - radius, center.y - radius)

    val diameter: Float
        get() = radius * 2f
}

internal fun circularClockGeometry(
    width: Float,
    height: Float,
    inset: Float = 0f
): CircularClockGeometry = CircularClockGeometry(
    center = Offset(width / 2f, height / 2f),
    radius = (minOf(width, height) / 2f - inset).coerceAtLeast(0f)
)

@Composable
fun RenderClockWidget(ctx: WidgetRenderContext) {
    val style = ctx.style
    val scale = ctx.scale
    val primary = ctx.primary
    val secondary = ctx.secondary
    val accent = ctx.accent
    val timeWithOptSec = if (style.showSeconds) "${ctx.timeStr}:${ctx.secStr}" else ctx.timeStr

    when (ctx.widget.type) {
        WidgetType.CLOCK_MINIMAL -> {
            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = ctx.timeStr,
                        fontFamily = ctx.fontFamily,
                        fontWeight = FontWeight.Light,
                        fontSize = (32f * scale).sp,
                        letterSpacing = ctx.letterSpacingSp.sp,
                        color = primary
                    )
                    if (style.showSeconds) {
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = ctx.secStr,
                            fontFamily = FontFamily.Monospace,
                            fontSize = (13f * scale).sp,
                            color = accent,
                            modifier = Modifier.padding(bottom = 5.dp)
                        )
                    }
                }
                if (style.showSubtitle) {
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = ctx.dateStr,
                            fontFamily = ctx.fontFamily,
                            fontSize = (12f * scale).sp,
                            color = secondary
                        )
                        if (style.showTitle && ctx.widget.customTitle.isNotBlank()) {
                            Text(ctx.widget.customTitle, style = MaterialTheme.typography.labelSmall, color = accent)
                        }
                    }
                }
            }
        }

        WidgetType.CLOCK_EDITORIAL -> {
            val dayFull = remember(ctx.nowMillis) { SimpleDateFormat("EEEE", Locale.getDefault()).format(ctx.date).uppercase() }
            val dateFull = remember(ctx.nowMillis) { SimpleDateFormat("MMM dd · yyyy", Locale.getDefault()).format(ctx.date).uppercase() }
            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(verticalArrangement = Arrangement.Center) {
                    Text(
                        text = ctx.hourStr,
                        fontFamily = ctx.fontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = (46f * scale).sp,
                        lineHeight = (44f * scale).sp,
                        letterSpacing = (-2f).sp,
                        color = primary
                    )
                    Text(
                        text = ctx.minStr,
                        fontFamily = ctx.fontFamily,
                        fontWeight = FontWeight.ExtraLight,
                        fontSize = (46f * scale).sp,
                        lineHeight = (44f * scale).sp,
                        letterSpacing = (-2f).sp,
                        color = accent
                    )
                }
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .fillMaxHeight(0.72f)
                        .background(accent.copy(alpha = 0.45f))
                )
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(ctx.itemSpacingDp.dp)
                ) {
                    if (style.showTitle) {
                        Text(
                            text = ctx.widget.customTitle.ifBlank { dayFull },
                            fontFamily = ctx.fontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = (12f * scale).sp,
                            letterSpacing = 1.6.sp,
                            color = primary
                        )
                    }
                    if (style.showSubtitle) {
                        Text(
                            text = dateFull,
                            fontFamily = FontFamily.Monospace,
                            fontSize = (10.5f * scale).sp,
                            color = secondary
                        )
                    }
                    if (style.showSeconds) {
                        Text(
                            text = "SEC ${ctx.secStr}",
                            fontFamily = FontFamily.Monospace,
                            fontSize = (10.5f * scale).sp,
                            color = accent
                        )
                    }
                }
            }
        }

        WidgetType.CLOCK_DIGITAL -> {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = ctx.alignment
            ) {
                Text(
                    text = "${ctx.hourStr}\n${ctx.minStr}",
                    fontFamily = ctx.fontFamily,
                    fontWeight = ctx.fontWeight,
                    fontSize = (32f * scale).sp,
                    lineHeight = (31f * scale).sp,
                    letterSpacing = ctx.letterSpacingSp.sp,
                    color = primary
                )
                if (style.showSubtitle) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = if (style.showSeconds) "${ctx.dateStr} · ${ctx.secStr}s" else ctx.dateStr,
                        fontFamily = ctx.fontFamily,
                        fontSize = (11f * scale).sp,
                        color = secondary
                    )
                }
            }
        }

        WidgetType.CLOCK_ANALOG -> {
            val cal = remember(ctx.nowMillis) { Calendar.getInstance().apply { time = ctx.date } }
            val hours = cal.get(Calendar.HOUR)
            val minutes = cal.get(Calendar.MINUTE)
            val seconds = cal.get(Calendar.SECOND)
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Canvas(modifier = Modifier.fillMaxSize(0.88f)) {
                    val ringStrokeWidth = 2.2f
                    val geometry = circularClockGeometry(
                        width = size.width,
                        height = size.height,
                        inset = ringStrokeWidth / 2f
                    )
                    val r = geometry.radius
                    val center = geometry.center
                    drawCircle(color = primary.copy(alpha = 0.08f), radius = r)
                    drawCircle(
                        color = primary.copy(alpha = 0.22f),
                        radius = r,
                        center = center,
                        style = Stroke(ringStrokeWidth)
                    )
                    for (i in 0 until 12) {
                        val angle = (i * 30 - 90) * (PI / 180.0)
                        val isCardinal = i % 3 == 0
                        val start = Offset(
                            center.x + (r * (if (isCardinal) 0.74f else 0.84f) * cos(angle)).toFloat(),
                            center.y + (r * (if (isCardinal) 0.74f else 0.84f) * sin(angle)).toFloat()
                        )
                        val end = Offset(center.x + (r * 0.94f * cos(angle)).toFloat(), center.y + (r * 0.94f * sin(angle)).toFloat())
                        drawLine(
                            color = if (isCardinal) accent else primary.copy(alpha = 0.55f),
                            start = start,
                            end = end,
                            strokeWidth = if (isCardinal) 2.6f else 1.5f,
                            cap = StrokeCap.Round
                        )
                    }
                    val hourAngle = ((hours + minutes / 60f) * 30f - 90f) * (PI / 180.0)
                    drawLine(
                        color = primary,
                        start = center,
                        end = Offset(center.x + (r * 0.48f * cos(hourAngle)).toFloat(), center.y + (r * 0.48f * sin(hourAngle)).toFloat()),
                        strokeWidth = 4.5f,
                        cap = StrokeCap.Round
                    )
                    val minAngle = (minutes * 6f - 90f) * (PI / 180.0)
                    drawLine(
                        color = primary.copy(alpha = 0.92f),
                        start = center,
                        end = Offset(center.x + (r * 0.72f * cos(minAngle)).toFloat(), center.y + (r * 0.72f * sin(minAngle)).toFloat()),
                        strokeWidth = 3f,
                        cap = StrokeCap.Round
                    )
                    if (style.showSeconds) {
                        val secAngle = (seconds * 6f - 90f) * (PI / 180.0)
                        drawLine(
                            color = accent,
                            start = center,
                            end = Offset(center.x + (r * 0.82f * cos(secAngle)).toFloat(), center.y + (r * 0.82f * sin(secAngle)).toFloat()),
                            strokeWidth = 1.6f,
                            cap = StrokeCap.Round
                        )
                    }
                    drawCircle(color = accent, radius = 4.5f, center = center)
                }
            }
        }

        WidgetType.CLOCK_FLIP -> {
            val isWide = ctx.widget.colSpan >= 3 || style.layoutVariant == 1
            if (isWide) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FlipTileCard(ctx.hourStr, ctx.fontFamily, (30f * scale), primary, accent, Modifier.weight(1f))
                    Text(":", fontSize = 24.sp, color = accent, fontWeight = FontWeight.Light)
                    FlipTileCard(ctx.minStr, ctx.fontFamily, (30f * scale), primary, accent, Modifier.weight(1f))
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    FlipTileCard(ctx.hourStr, ctx.fontFamily, (23f * scale), primary, accent, Modifier.fillMaxWidth(0.84f))
                    FlipTileCard(ctx.minStr, ctx.fontFamily, (23f * scale), primary, accent, Modifier.fillMaxWidth(0.84f))
                }
            }
        }

        WidgetType.CLOCK_DOT_MATRIX -> {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = ctx.alignment
            ) {
                if (style.showTitle) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(6.dp).clip(CircleShape).background(accent))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            ctx.widget.customTitle.ifBlank { "DOT MATRIX" },
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.sp,
                            letterSpacing = 1.4.sp,
                            color = secondary
                        )
                    }
                }
                val text = if (style.showSeconds) "${ctx.hourStr}:${ctx.minStr}:${ctx.secStr}" else "${ctx.hourStr}:${ctx.minStr}"
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(vertical = 4.dp)
                ) {
                    val glyphCols = 5
                    val glyphRows = 7
                    val totalCols = text.length * glyphCols + (text.length - 1)
                    val dotStep = minOf(size.width / totalCols.coerceAtLeast(1), size.height / glyphRows)
                    val startX = (size.width - totalCols * dotStep) / 2f
                    val startY = (size.height - glyphRows * dotStep) / 2f
                    val radius = (dotStep * 0.34f).coerceAtLeast(1.4f)

                    text.forEachIndexed { charIndex, ch ->
                        val pattern = DOT_MATRIX_FONT[ch] ?: DOT_MATRIX_FONT[' ']!!
                        val colOffset = charIndex * (glyphCols + 1)
                        val dotColor = if (ch == ':') accent else primary
                        for (r in 0 until glyphRows) {
                            val rowStr = pattern[r]
                            for (c in 0 until glyphCols) {
                                val lit = rowStr[c] == '1'
                                val cx = startX + (colOffset + c + 0.5f) * dotStep
                                val cy = startY + (r + 0.5f) * dotStep
                                drawCircle(
                                    color = if (lit) dotColor else primary.copy(alpha = 0.08f),
                                    radius = radius,
                                    center = Offset(cx, cy)
                                )
                            }
                        }
                    }
                }
                if (style.showSubtitle) {
                    Text(ctx.dateStr.uppercase(), fontFamily = FontFamily.Monospace, fontSize = 10.sp, color = secondary)
                }
            }
        }

        WidgetType.CLOCK_LIQUID_GLASS -> {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = ctx.alignment
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(accent.copy(alpha = 0.16f))
                        .border(0.8.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(50))
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = if (ctx.is24h) "24H · OBSIDIAN" else "LOCAL · GLASS",
                        fontSize = 9.sp,
                        letterSpacing = 1.sp,
                        color = accent
                    )
                }
                Text(
                    text = timeWithOptSec,
                    fontFamily = ctx.fontFamily,
                    fontWeight = FontWeight.Light,
                    fontSize = (34f * scale).sp,
                    letterSpacing = (-1f).sp,
                    color = primary
                )
                if (style.showSubtitle) {
                    Text(ctx.dateStr, style = MaterialTheme.typography.labelSmall, color = secondary)
                }
            }
        }

        WidgetType.CLOCK_TRANSPARENT -> {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = ctx.alignment
            ) {
                Text(
                    text = "${ctx.hourStr}\n${ctx.minStr}",
                    fontFamily = ctx.fontFamily,
                    fontWeight = FontWeight.ExtraLight,
                    fontSize = (60f * scale).sp,
                    lineHeight = (56f * scale).sp,
                    letterSpacing = (-1.5).sp,
                    color = primary
                )
                if (style.showSubtitle) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = if (style.showSeconds) "${ctx.dateStr} · ${ctx.secStr}" else ctx.dateStr,
                        fontFamily = ctx.fontFamily,
                        fontSize = (14f * scale).sp,
                        color = primary.copy(alpha = 0.88f)
                    )
                }
            }
        }

        WidgetType.CLOCK_WORLD -> {
            val cities = remember(ctx.widget.worldCity, ctx.widget.worldOffsetHours) {
                listOf(
                    "Local" to null,
                    ctx.widget.worldCity to ctx.widget.worldOffsetHours,
                    "London" to 0,
                    "New York" to -5
                ).distinctBy { it.first }.take(3)
            }
            Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
                if (style.showTitle) {
                    Text(
                        text = ctx.widget.customTitle.ifBlank { "WORLD TIME" },
                        style = MaterialTheme.typography.labelSmall,
                        letterSpacing = 1.2.sp,
                        color = accent
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    cities.forEach { (city, offset) ->
                        val formatted = remember(ctx.nowMillis, offset, ctx.is24h) {
                            SimpleDateFormat(if (ctx.is24h) "HH:mm" else "hh:mm", Locale.getDefault()).apply {
                                if (offset != null) {
                                    val sign = if (offset >= 0) "+" else ""
                                    timeZone = TimeZone.getTimeZone("GMT$sign$offset")
                                }
                            }.format(ctx.date)
                        }
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 3.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color.White.copy(alpha = 0.04f))
                                .border(0.6.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(12.dp))
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                        ) {
                            Text(city, style = MaterialTheme.typography.labelSmall, color = if (offset == null) accent else secondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Spacer(Modifier.height(2.dp))
                            Text(formatted, fontFamily = ctx.fontFamily, fontSize = (18f * scale).sp, fontWeight = FontWeight.Medium, color = primary)
                            Text(if (offset == null) "HOME" else "UTC${if (offset >= 0) "+" else ""}$offset", fontSize = 9.sp, color = secondary)
                        }
                    }
                }
            }
        }

        WidgetType.CLOCK_DUAL -> {
            val worldFmt = remember(ctx.widget.worldOffsetHours, ctx.is24h) {
                SimpleDateFormat(if (ctx.is24h) "HH:mm" else "hh:mm a", Locale.getDefault()).apply {
                    val sign = if (ctx.widget.worldOffsetHours >= 0) "+" else ""
                    timeZone = TimeZone.getTimeZone("GMT$sign${ctx.widget.worldOffsetHours}")
                }
            }
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Local", style = MaterialTheme.typography.labelSmall, color = secondary)
                    Text(timeWithOptSec, fontFamily = ctx.fontFamily, fontSize = (22f * scale).sp, color = primary)
                    if (style.showSubtitle) Text(ctx.dateStr, style = MaterialTheme.typography.labelSmall, color = secondary)
                }
                Box(Modifier.width(1.dp).fillMaxHeight(0.7f).background(Color.White.copy(alpha = 0.14f)))
                Column(horizontalAlignment = Alignment.End) {
                    Text(ctx.widget.worldCity, style = MaterialTheme.typography.labelSmall, color = accent)
                    Text(worldFmt.format(ctx.date), fontFamily = ctx.fontFamily, fontSize = (22f * scale).sp, color = primary)
                    if (style.showSubtitle) {
                        Text("GMT${if (ctx.widget.worldOffsetHours >= 0) "+" else ""}${ctx.widget.worldOffsetHours}", style = MaterialTheme.typography.labelSmall, color = secondary)
                    }
                }
            }
        }

        WidgetType.CLOCK_VERTICAL -> {
            val dayAbbr = remember(ctx.nowMillis) { SimpleDateFormat("EEE", Locale.getDefault()).format(ctx.date).uppercase() }
            val dayNum = remember(ctx.nowMillis) { SimpleDateFormat("dd", Locale.getDefault()).format(ctx.date) }
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(dayAbbr, fontSize = (11f * scale).sp, letterSpacing = 1.6.sp, color = accent)
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(ctx.hourStr, fontFamily = ctx.fontFamily, fontWeight = FontWeight.SemiBold, fontSize = (30f * scale).sp, lineHeight = (29f * scale).sp, color = primary)
                    Text(ctx.minStr, fontFamily = ctx.fontFamily, fontWeight = FontWeight.Light, fontSize = (30f * scale).sp, lineHeight = (29f * scale).sp, color = secondary)
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(accent.copy(alpha = 0.16f))
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text(dayNum, style = MaterialTheme.typography.labelSmall, color = accent)
                }
            }
        }

        WidgetType.CLOCK_SPLIT -> {
            Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .weight(1.2f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.Black.copy(alpha = 0.42f))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Column {
                        Text(ctx.timeStr, fontFamily = ctx.fontFamily, fontWeight = FontWeight.Medium, fontSize = (30f * scale).sp, color = primary)
                        if (style.showSubtitle) Text(ctx.dateStr, style = MaterialTheme.typography.labelSmall, color = secondary)
                    }
                }
                Box(
                    modifier = Modifier
                        .weight(0.8f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(14.dp))
                        .background(accent.copy(alpha = 0.18f))
                        .border(0.8.dp, accent.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        val icon = resolveWidgetIcon(style.iconChoice, Icons.Rounded.Schedule)
                        if (style.showIcon && icon != null) {
                            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.height(4.dp))
                        }
                        Text(
                            text = if (style.showSeconds) "${ctx.secStr}s" else "${ctx.telemetry.batteryPercent}%",
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = (18f * scale).sp,
                            color = accent
                        )
                        Text(if (style.showSeconds) "LIVE" else "PWR", fontSize = 9.sp, letterSpacing = 1.sp, color = primary.copy(alpha = 0.78f))
                    }
                }
            }
        }

        WidgetType.CLOCK_MINIMAL_DATE -> {
            val dayName = remember(ctx.nowMillis) { SimpleDateFormat("EEEE", Locale.getDefault()).format(ctx.date) }
            val monthDay = remember(ctx.nowMillis) { SimpleDateFormat("MMMM d", Locale.getDefault()).format(ctx.date) }
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = ctx.alignment
            ) {
                Text(dayName.uppercase(), fontSize = (10f * scale).sp, letterSpacing = 1.6.sp, color = accent)
                Spacer(Modifier.height(2.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        ctx.timeStr,
                        fontFamily = ctx.fontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = (24f * scale).sp,
                        color = primary,
                        modifier = Modifier.alignByBaseline()
                    )
                    if (style.showSubtitle) {
                        Text(
                            monthDay,
                            style = MaterialTheme.typography.bodyMedium,
                            color = secondary,
                            maxLines = 1,
                            modifier = Modifier.alignByBaseline()
                        )
                    }
                }
            }
        }

        WidgetType.CLOCK_CINEMATIC -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(16.dp))
            ) {
                Image(
                    painter = painterResource(R.drawable.img_wall_foggy_forest),
                    contentDescription = "Cinematic Forest Backdrop",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Black.copy(alpha = 0.28f), Color.Black.copy(alpha = 0.72f))
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = ctx.alignment
                ) {
                    Text(
                        text = ctx.widget.customTitle.ifBlank { "NOCTURNE MIST" },
                        fontSize = 10.sp,
                        letterSpacing = 1.5.sp,
                        color = accent
                    )
                    Column(horizontalAlignment = ctx.alignment) {
                        Text(
                            text = timeWithOptSec,
                            fontFamily = ctx.fontFamily,
                            fontWeight = FontWeight.ExtraLight,
                            fontSize = (38f * scale).sp,
                            color = Color.White
                        )
                        if (style.showSubtitle) {
                            Text(ctx.dateStr, style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.8f))
                        }
                    }
                }
            }
        }

        WidgetType.CLOCK_WEATHER -> {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(onClick = ctx.onConfigureWeather),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(verticalArrangement = Arrangement.Center) {
                    Text(timeWithOptSec, fontFamily = ctx.fontFamily, fontWeight = FontWeight.Light, fontSize = (34f * scale).sp, color = primary)
                    if (style.showSubtitle) Text(ctx.dateStr, style = MaterialTheme.typography.labelSmall, color = secondary)
                }
                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.Center) {
                    when (val w = ctx.weatherState) {
                        is WeatherDataState.Live -> {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.WbSunny, contentDescription = w.condition, tint = accent, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("${w.tempC}°C", style = MaterialTheme.typography.titleLarge, color = primary)
                            }
                            Text("${w.cityName} · ${w.condition}", style = MaterialTheme.typography.labelSmall, color = secondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        is WeatherDataState.Loading -> Text("Syncing...", style = MaterialTheme.typography.labelSmall, color = secondary)
                        is WeatherDataState.Error -> Text("Weather offline", style = MaterialTheme.typography.labelSmall, color = accent)
                        is WeatherDataState.Unconfigured -> Text("Tap for weather", style = MaterialTheme.typography.labelSmall, color = accent)
                    }
                }
            }
        }

        WidgetType.CLOCK_CHRONOGRAPH -> {
            val cal = remember(ctx.nowMillis) { Calendar.getInstance().apply { time = ctx.date } }
            val sec = cal.get(Calendar.SECOND)
            val sweep = (sec / 60f) * 360f
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Canvas(modifier = Modifier.fillMaxSize(0.92f)) {
                    val strokeW = 3.5.dp.toPx()
                    val geometry = circularClockGeometry(
                        width = size.width,
                        height = size.height,
                        inset = strokeW / 2f
                    )
                    drawCircle(
                        color = primary.copy(alpha = 0.12f),
                        radius = geometry.radius,
                        center = geometry.center,
                        style = Stroke(strokeW)
                    )
                    drawArc(
                        color = accent,
                        startAngle = -90f,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = geometry.topLeft,
                        size = Size(geometry.diameter, geometry.diameter),
                        style = Stroke(strokeW, cap = StrokeCap.Round)
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("CHR", fontSize = 9.sp, letterSpacing = 1.4.sp, color = accent)
                    Text(ctx.timeStr, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.SemiBold, fontSize = (18f * scale).sp, color = primary)
                    Text(":${ctx.secStr}", fontFamily = FontFamily.Monospace, fontSize = (12f * scale).sp, color = accent)
                }
            }
        }

        else -> Unit
    }
}

@Composable
private fun FlipTileCard(
    value: String,
    fontFamily: FontFamily,
    fontSizeSp: Float,
    primary: Color,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFF08090B).copy(alpha = 0.85f))
            .border(0.8.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(10.dp))
            .padding(vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = value,
            fontFamily = fontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = fontSizeSp.sp,
            color = primary
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(accent.copy(alpha = 0.25f))
                .align(Alignment.Center)
        )
    }
}

private val DOT_MATRIX_FONT: Map<Char, List<String>> = mapOf(
    '0' to listOf("01110", "10001", "10011", "10101", "11001", "10001", "01110"),
    '1' to listOf("00100", "01100", "00100", "00100", "00100", "00100", "01110"),
    '2' to listOf("01110", "10001", "00001", "00110", "01000", "10000", "11111"),
    '3' to listOf("11110", "00001", "00001", "01110", "00001", "00001", "11110"),
    '4' to listOf("00010", "00110", "01010", "10010", "11111", "00010", "00010"),
    '5' to listOf("11111", "10000", "11110", "00001", "00001", "10001", "01110"),
    '6' to listOf("01110", "10000", "11110", "10001", "10001", "10001", "01110"),
    '7' to listOf("11111", "00001", "00010", "00100", "01000", "01000", "01000"),
    '8' to listOf("01110", "10001", "10001", "01110", "10001", "10001", "01110"),
    '9' to listOf("01110", "10001", "10001", "01111", "00001", "00001", "01110"),
    ':' to listOf("00000", "00100", "00100", "00000", "00100", "00100", "00000"),
    ' ' to listOf("00000", "00000", "00000", "00000", "00000", "00000", "00000")
)
