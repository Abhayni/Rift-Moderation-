package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.core.model.ObsidianLauncherState
import com.example.core.model.WallpaperConfig
import com.example.core.model.WallpaperSourceType
import com.example.data.WallpaperCatalog
import com.example.data.WallpaperTarget
import com.example.ui.components.ObsidianActionPill
import com.example.ui.components.ObsidianFilterChip
import com.example.ui.components.ObsidianHeaderBar
import com.example.ui.components.ObsidianSliderRow
import com.example.ui.components.ObsidianToggleRow
import com.example.ui.components.ProceduralWallpaperCanvas
import com.example.ui.components.WallpaperBackdrop
import com.example.ui.theme.toComposeColor

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WallpaperStudioScreen(
    state: ObsidianLauncherState,
    onUpdateWallpaper: (Boolean, (WallpaperConfig) -> WallpaperConfig) -> Unit,
    onRestorePreviousWallpaper: () -> Unit,
    onApplySystemWallpaper: (WallpaperTarget) -> Unit,
    onBack: () -> Unit
) {
    val cfg = state.wallpaper
    val a = state.appearance
    val accent = a.accentColorHex.toComposeColor()
    val primaryText = a.primaryTextColorHex.toComposeColor()
    val secondaryText = a.secondaryTextColorHex.toComposeColor()
    val context = LocalContext.current

    val categories = listOf("All", "Nature", "Dark", "Abstract", "Minimal", "Galaxy", "Space", "AMOLED", "Monochrome")
    var searchOpen by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var showAdjusterSheet by remember { mutableStateOf(false) }

    // Zero-permission Android Photo Picker (Google Play policy compliant)
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            onUpdateWallpaper(true) {
                it.copy(
                    sourceType = WallpaperSourceType.GALLERY_URI,
                    galleryUri = uri.toString()
                )
            }
            showAdjusterSheet = true
        }
    }

    val filtered = remember(cfg.activeCategory, searchQuery) {
        WallpaperCatalog.items.filter { item ->
            val catOk = cfg.activeCategory == "All" || item.category.equals(cfg.activeCategory, ignoreCase = true)
            val qOk = searchQuery.isBlank() || item.title.contains(searchQuery, ignoreCase = true) || item.category.contains(searchQuery, ignoreCase = true)
            catOk && qOk
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(a.backgroundColorHex.toComposeColor())
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        ObsidianHeaderBar(
            title = "Wallpaper Studio",
            subtitle = null,
            onBack = onBack,
            trailing = {
                Row {
                    IconButton(onClick = { showAdjusterSheet = true }, modifier = Modifier.testTag("wall_adjust_btn")) {
                        Icon(Icons.Rounded.Tune, contentDescription = "Adjust Crop & Blur", tint = accent)
                    }
                    IconButton(onClick = { searchOpen = !searchOpen }) {
                        Icon(Icons.Rounded.Search, contentDescription = "Search Wallpapers", tint = primaryText)
                    }
                }
            }
        )

        if (searchOpen) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search wallpapers...") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 4.dp),
                colors = OutlinedTextFieldDefaults.colors(focusedTextColor = primaryText, unfocusedTextColor = primaryText, focusedBorderColor = accent)
            )
        }

        // Filter Chips matching reference image #7
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            categories.forEach { cat ->
                ObsidianFilterChip(
                    label = cat,
                    selected = cfg.activeCategory == cat,
                    onClick = { onUpdateWallpaper(false) { it.copy(activeCategory = cat) } }
                )
            }
        }

        // 3-Column 9:16 Portrait Wallpaper Grid matching reference image #7
        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 18.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(filtered, key = { it.id }) { item ->
                val isSelected = cfg.sourceType != WallpaperSourceType.GALLERY_URI && cfg.selectedId == item.id
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(0.54f)
                        .clip(RoundedCornerShape(16.dp))
                        .border(
                            width = if (isSelected) 2.dp else 0.8.dp,
                            color = if (isSelected) accent else Color.White.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(16.dp)
                        )
                        .clickable {
                            onUpdateWallpaper(true) {
                                it.copy(
                                    selectedId = item.id,
                                    sourceType = item.sourceType
                                )
                            }
                        }
                        .testTag("wallpaper_item_${item.id}")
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
                    if (isSelected) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(6.dp)
                                .clip(RoundedCornerShape(50))
                                .background(accent)
                                .padding(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = "Selected",
                                tint = Color.Black,
                                modifier = Modifier.height(12.dp)
                            )
                        }
                    }
                }
            }
        }

        // Bottom Dual Action Pills (Gallery + Apply) matching reference image #7
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ObsidianActionPill(
                label = "Gallery",
                icon = Icons.Rounded.PhotoLibrary,
                onClick = {
                    photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                modifier = Modifier.weight(1f).testTag("wall_gallery_btn")
            )
            ObsidianActionPill(
                label = "Apply",
                icon = Icons.Rounded.Check,
                filledAccent = true,
                onClick = { showAdjusterSheet = true },
                modifier = Modifier.weight(1f).testTag("wall_apply_btn")
            )
        }
    }

    if (showAdjusterSheet) {
        ModalBottomSheet(
            onDismissRequest = { showAdjusterSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = Color(0xFF08090B)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Wallpaper Preview & Adjustments", style = MaterialTheme.typography.titleLarge, color = primaryText)

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(190.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(20.dp))
                ) {
                    WallpaperBackdrop(wallpaper = cfg)
                }

                ObsidianSliderRow("Crop / Scale", cfg.scale, 1.0f..2.0f, { v -> onUpdateWallpaper(false) { it.copy(scale = v) } }, { String.format("%.2fx", it) })
                ObsidianSliderRow("Position X", cfg.offsetX, -1f..1f, { v -> onUpdateWallpaper(false) { it.copy(offsetX = v) } }, { String.format("%.2f", it) })
                ObsidianSliderRow("Position Y", cfg.offsetY, -1f..1f, { v -> onUpdateWallpaper(false) { it.copy(offsetY = v) } }, { String.format("%.2f", it) })
                ObsidianSliderRow("Blur", cfg.blurAmount, 0f..1f, { v -> onUpdateWallpaper(false) { it.copy(blurAmount = v) } })
                ObsidianSliderRow("Darkening", cfg.darkening, 0f..0.8f, { v -> onUpdateWallpaper(false) { it.copy(darkening = v) } })
                ObsidianToggleRow(
                    title = "Adaptive Wallpaper Dimming",
                    subtitle = "Add subtle legibility scrim over bright photos",
                    checked = cfg.dimmingEnabled,
                    onCheckedChange = { d -> onUpdateWallpaper(false) { it.copy(dimmingEnabled = d) } }
                )
                ObsidianSliderRow("Contrast", cfg.contrast, 0.6f..1.6f, { v -> onUpdateWallpaper(false) { it.copy(contrast = v) } }, { String.format("%.2f", it) })
                ObsidianSliderRow("Brightness", cfg.brightness, 0.5f..1.4f, { v -> onUpdateWallpaper(false) { it.copy(brightness = v) } }, { String.format("%.2f", it) })

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    ObsidianActionPill(
                        label = "Home",
                        filledAccent = true,
                        onClick = {
                            onApplySystemWallpaper(WallpaperTarget.HOME)
                            showAdjusterSheet = false
                        },
                        modifier = Modifier.weight(1f)
                    )
                    ObsidianActionPill(
                        label = "Lock",
                        onClick = {
                            onApplySystemWallpaper(WallpaperTarget.LOCK)
                            showAdjusterSheet = false
                        },
                        modifier = Modifier.weight(1f)
                    )
                    ObsidianActionPill(
                        label = "Both",
                        onClick = {
                            onApplySystemWallpaper(WallpaperTarget.BOTH)
                            showAdjusterSheet = false
                        },
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth().padding(bottom = 22.dp)
                ) {
                    if (cfg.previous != null) {
                        ObsidianActionPill(
                            label = "Restore Previous",
                            icon = Icons.Rounded.Refresh,
                            onClick = {
                                onRestorePreviousWallpaper()
                                showAdjusterSheet = false
                            },
                            modifier = Modifier.weight(1f).testTag("wall_restore_prev_btn")
                        )
                    }
                    ObsidianActionPill(
                        label = "Defaults",
                        icon = Icons.Rounded.Refresh,
                        onClick = { onUpdateWallpaper(true) { WallpaperConfig() } },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}
