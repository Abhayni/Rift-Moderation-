package com.example.ui.widgets

import android.net.Uri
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
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.core.model.WidgetType
import com.example.ui.screens.AppDrawableIcon
import java.util.Locale

@Composable
fun RenderSystemWidget(ctx: WidgetRenderContext) {
    val t = ctx.telemetry
    val primary = ctx.primary
    val secondary = ctx.secondary
    val accent = ctx.accent

    when (ctx.widget.type) {
        WidgetType.SYS_STORAGE -> {
            val pct = if (t.storageTotalGb > 0f) (t.storageUsedGb / t.storageTotalGb).coerceIn(0f, 1f) else 0f
            Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Rounded.Storage, contentDescription = "Storage", tint = accent, modifier = Modifier.size(18.dp))
                    Text("${t.storageUsedGb.toInt()}/${t.storageTotalGb.toInt()} GB", style = MaterialTheme.typography.labelLarge, color = primary)
                }
                LinearProgressIndicator(
                    progress = { pct },
                    modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(50)),
                    color = accent,
                    trackColor = Color.White.copy(alpha = 0.12f)
                )
            }
        }

        WidgetType.SYS_NETWORK -> {
            Row(modifier = Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Icon(Icons.Rounded.Wifi, contentDescription = "Network", tint = if (t.isNetworkConnected) accent else secondary, modifier = Modifier.size(20.dp))
                Column(horizontalAlignment = Alignment.End) {
                    Text(t.networkLabel, style = MaterialTheme.typography.titleMedium, color = primary)
                    Text(if (t.isNetworkConnected) "Online" else "Disconnected", style = MaterialTheme.typography.labelSmall, color = secondary)
                }
            }
        }

        WidgetType.SYS_WIFI -> {
            Row(modifier = Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(if (t.isWifiConnected) accent.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.06f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Wifi, contentDescription = "Wi-Fi", tint = if (t.isWifiConnected) accent else secondary, modifier = Modifier.size(18.dp))
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(if (t.isWifiConnected) "WI-FI ACTIVE" else "WI-FI", fontSize = 9.sp, letterSpacing = 1.sp, color = accent)
                    Text(t.wifiDetailLabel, style = MaterialTheme.typography.labelLarge, color = primary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }

        WidgetType.SYS_RAM -> {
            val pct = if (t.ramTotalGb > 0f) (t.ramUsedGb / t.ramTotalGb).coerceIn(0f, 1f) else 0f
            Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Rounded.Memory, contentDescription = "RAM", tint = accent, modifier = Modifier.size(18.dp))
                    Text(String.format(Locale.US, "%.1f/%.1f GB", t.ramUsedGb, t.ramTotalGb), style = MaterialTheme.typography.labelLarge, color = primary)
                }
                LinearProgressIndicator(
                    progress = { pct },
                    modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(50)),
                    color = accent,
                    trackColor = Color.White.copy(alpha = 0.12f)
                )
            }
        }

        WidgetType.SYS_DASHBOARD -> {
            Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
                Text(ctx.widget.customTitle.ifBlank { "SYSTEM TELEMETRY" }, fontSize = 9.5.sp, letterSpacing = 1.2.sp, color = accent)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TelemetryMiniTile("BATTERY", "${t.batteryPercent}%", primary, Modifier.weight(1f))
                    TelemetryMiniTile("RAM", String.format(Locale.US, "%.1fG", t.ramUsedGb), accent, Modifier.weight(1f))
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TelemetryMiniTile("STORAGE", "${t.storageUsedGb.toInt()} GB", primary, Modifier.weight(1f))
                    TelemetryMiniTile("LINK", t.networkLabel, if (t.isNetworkConnected) accent else secondary, Modifier.weight(1f))
                }
            }
        }

        WidgetType.SYS_UPTIME -> {
            val totalSecs = (t.uptimeMillis / 1000L).coerceAtLeast(0L)
            val days = totalSecs / 86400L
            val hrs = (totalSecs % 86400L) / 3600L
            val mins = (totalSecs % 3600L) / 60L
            val formatted = if (days > 0) "${days}d ${hrs}h ${mins}m" else "${hrs}h ${mins}m"
            Row(modifier = Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Icon(Icons.Rounded.PowerSettingsNew, contentDescription = "Uptime", tint = accent, modifier = Modifier.size(18.dp))
                Column(horizontalAlignment = Alignment.End) {
                    Text("UPTIME", fontSize = 9.sp, letterSpacing = 1.sp, color = secondary)
                    Text(formatted, fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.titleMedium, color = primary)
                }
            }
        }

        WidgetType.PERSONAL_SEARCH_BAR -> {
            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = "Search",
                        tint = accent,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = ctx.widget.customTitle.ifBlank { "Search apps, contacts & tools…" },
                        style = MaterialTheme.typography.bodyMedium,
                        color = secondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Color.White.copy(alpha = 0.08f))
                        .border(0.6.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(50))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text("GO", fontSize = 9.sp, letterSpacing = 1.sp, color = accent)
                }
            }
        }

        else -> Unit
    }
}

@Composable
fun RenderPersonalWidget(ctx: WidgetRenderContext) {
    val w = ctx.widget
    val primary = ctx.primary
    val secondary = ctx.secondary
    val accent = ctx.accent
    val scale = ctx.scale

    when (w.type) {
        WidgetType.PERSONAL_PHOTO_FRAME -> {
            val uriStr = w.photoUris.getOrNull(w.activePhotoIndex.coerceAtLeast(0)) ?: w.photoUris.firstOrNull()
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(onClick = ctx.onCyclePhoto)
            ) {
                if (!uriStr.isNullOrBlank()) {
                    AsyncImage(
                        model = Uri.parse(uriStr),
                        contentDescription = w.customTitle.ifBlank { "Photo Frame" },
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Image(
                        painter = painterResource(R.drawable.img_wall_ridge_silhouette),
                        contentDescription = "Default Scenic Frame",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.65f))))
                )
                Row(
                    modifier = Modifier.align(Alignment.BottomStart).padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, tint = accent, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = w.customTitle.ifBlank { if (uriStr == null) "Edit widget to pick photo" else "Photo Frame" },
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        WidgetType.PERSONAL_GALLERY -> {
            val uris = w.photoUris
            Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                val slots = listOf(0, 1, 2)
                val fallbacks = listOf(R.drawable.img_wall_foggy_forest, R.drawable.img_wall_moon_peaks, R.drawable.img_wall_obsidian_waves)
                slots.forEach { idx ->
                    val uri = uris.getOrNull(idx)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(12.dp))
                            .border(0.6.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(12.dp))
                    ) {
                        if (!uri.isNullOrBlank()) {
                            AsyncImage(
                                model = Uri.parse(uri),
                                contentDescription = "Gallery Image ${idx + 1}",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Image(
                                painter = painterResource(fallbacks[idx]),
                                contentDescription = "Sample Gallery ${idx + 1}",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                }
            }
        }

        WidgetType.PERSONAL_FAV_PHOTOS -> {
            val activeIdx = if (w.photoUris.isNotEmpty()) w.activePhotoIndex % w.photoUris.size else 0
            val uri = w.photoUris.getOrNull(activeIdx)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(onClick = ctx.onCyclePhoto)
            ) {
                if (!uri.isNullOrBlank()) {
                    AsyncImage(
                        model = Uri.parse(uri),
                        contentDescription = "Favorite Photo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Image(
                        painter = painterResource(R.drawable.img_wall_moon_peaks),
                        contentDescription = "Favorite Frame",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color.Black.copy(alpha = 0.55f))
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = if (w.photoUris.isEmpty()) "FAV" else "${activeIdx + 1}/${w.photoUris.size}",
                        fontSize = 9.sp,
                        color = accent
                    )
                }
            }
        }

        WidgetType.PERSONAL_CUSTOM_TEXT -> {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = ctx.alignment
            ) {
                if (ctx.style.showTitle) {
                    Text(w.customTitle.ifBlank { "OBSIDIAN NOTE" }, fontSize = 9.5.sp, letterSpacing = 1.4.sp, color = accent)
                    Spacer(Modifier.height(2.dp))
                }
                Text(
                    text = w.customNote,
                    fontFamily = ctx.fontFamily,
                    fontWeight = ctx.fontWeight,
                    fontSize = (18f * scale).sp,
                    letterSpacing = ctx.letterSpacingSp.sp,
                    color = primary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        WidgetType.PERSONAL_QUOTES -> {
            val quote = CURATED_MINIMAL_QUOTES[w.quoteIndex.mod(CURATED_MINIMAL_QUOTES.size)]
            Column(
                modifier = Modifier.fillMaxSize().clickable(onClick = ctx.onCycleQuote),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Icon(Icons.Rounded.FormatQuote, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                Text(
                    text = "\"${quote.first}\"",
                    fontFamily = ctx.fontFamily,
                    fontStyle = FontStyle.Italic,
                    fontSize = (13.5f * scale).sp,
                    color = primary,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("— ${quote.second}", style = MaterialTheme.typography.labelSmall, color = secondary)
                    Text("Tap next", fontSize = 9.sp, color = accent)
                }
            }
        }

        WidgetType.PERSONAL_SHORTCUTS -> {
            val targetApps = if (w.shortcutPackages.isNotEmpty()) {
                w.shortcutPackages.mapNotNull { pkg -> ctx.installedApps.firstOrNull { it.packageName == pkg } }.take(4)
            } else {
                ctx.installedApps.take(4)
            }
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (targetApps.isEmpty()) {
                    Icon(Icons.Rounded.Apps, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
                    Text("App Shortcuts Ready", style = MaterialTheme.typography.labelMedium, color = secondary)
                } else {
                    targetApps.forEach { app ->
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { ctx.onLaunchPackage(app.packageName) }
                                .padding(horizontal = 4.dp, vertical = 2.dp)
                        ) {
                            AppDrawableIcon(
                                app = app,
                                override = ctx.iconOverrides[app.packageName],
                                activeIconPackMap = ctx.activeIconPackMap,
                                iconPackRepo = ctx.iconPackRepo,
                                monochromeTint = ctx.monochromeTint,
                                sizeDp = 30f,
                                shape = CircleShape
                            )
                            Text(app.label, fontSize = 9.sp, color = secondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }

        WidgetType.PERSONAL_APP_LAUNCHER -> {
            val targetApps = if (w.shortcutPackages.isNotEmpty()) {
                w.shortcutPackages.mapNotNull { pkg -> ctx.installedApps.firstOrNull { it.packageName == pkg } }.take(4)
            } else {
                ctx.installedApps.take(4)
            }
            Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
                Text(w.customTitle.ifBlank { "QUICK LAUNCH" }, fontSize = 9.sp, letterSpacing = 1.2.sp, color = accent)
                if (targetApps.isEmpty()) {
                    Text("No apps indexed", style = MaterialTheme.typography.labelSmall, color = secondary)
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        targetApps.chunked(2).forEach { rowApps ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                rowApps.forEach { app ->
                                    Row(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(Color.White.copy(alpha = 0.05f))
                                            .clickable { ctx.onLaunchPackage(app.packageName) }
                                            .padding(horizontal = 6.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        AppDrawableIcon(app = app, sizeDp = 22f, shape = CircleShape)
                                        Spacer(Modifier.width(6.dp))
                                        Text(app.label, fontSize = 10.sp, color = primary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        else -> Unit
    }
}

@Composable
private fun TelemetryMiniTile(label: String, value: String, valueColor: Color, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Color.White.copy(alpha = 0.05f))
            .border(0.6.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(10.dp))
            .padding(horizontal = 8.dp, vertical = 5.dp)
    ) {
        Text(label, fontSize = 8.5.sp, color = Color(0xFFA0A0A0))
        Text(value, style = MaterialTheme.typography.labelLarge, color = valueColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
