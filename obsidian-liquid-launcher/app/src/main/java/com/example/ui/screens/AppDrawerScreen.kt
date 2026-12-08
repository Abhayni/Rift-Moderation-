package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AddToHomeScreen
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.model.AppDrawerConfig
import com.example.core.model.AppSortOrder
import com.example.core.model.DrawerLayoutMode
import com.example.core.model.EcosystemThemeTokens
import com.example.core.model.ObsidianLauncherState
import com.example.core.model.ThemeDomain
import com.example.data.AppCategory
import com.example.data.AppShortcutItem
import com.example.data.IconPackRepository
import com.example.data.InstalledApp
import com.example.data.db.AppIconOverrideEntity
import com.example.data.db.HomeFolderEntity
import com.example.data.db.SearchHistoryEntity
import com.example.ui.components.ObsidianFilterChip
import com.example.ui.components.ObsidianGlassDock
import com.example.ui.components.ObsidianGlassSurface
import com.example.ui.components.ObsidianSliderRow
import com.example.ui.components.ObsidianToggleRow
import com.example.ui.components.WallpaperBackdrop
import com.example.ui.components.toComposeShape
import com.example.ui.theme.LocalTypographyRoles
import com.example.ui.theme.ObsidianMotion
import com.example.ui.theme.toComposeColor
import com.example.ui.theme.toFontFamily
import kotlin.math.roundToInt

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppDrawerScreen(
    state: ObsidianLauncherState,
    installedApps: List<InstalledApp>,
    iconOverrides: Map<String, AppIconOverrideEntity>,
    activeIconPackMap: Map<String, String>,
    iconPackRepo: IconPackRepository,
    homeFolders: List<HomeFolderEntity>,
    recentSearches: List<SearchHistoryEntity>,
    onLaunchApp: (InstalledApp) -> Unit,
    onLaunchShortcut: (AppShortcutItem) -> Unit,
    onRecordSearch: (String) -> Unit,
    onClearSearchHistory: () -> Unit,
    onPlaceAppOnHome: (String) -> Unit,
    onAddAppToFolder: (String, String) -> Unit,
    onSetCustomAppIcon: (String, String?, String?, String?) -> Unit,
    onClearCustomAppIcon: (String) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onToggleHidden: (String) -> Unit,
    onTogglePinHome: (String) -> Unit,
    onOpenAppInfo: (String) -> Unit,
    onUpdateDrawer: ((AppDrawerConfig) -> AppDrawerConfig) -> Unit,
    onSetLayoutMode: (DrawerLayoutMode) -> Unit = {},
    onBack: () -> Unit
) {
    val cfg = state.appDrawer
    val a = remember(state) {
        EcosystemThemeTokens.resolveAppearanceForDomain(state, ThemeDomain.APP_DRAWER)
    }
    val labelFont = LocalTypographyRoles.current.appLabelFont.toFontFamily()
    val accent = a.accentColorHex.toComposeColor()
    val primaryText = a.primaryTextColorHex.toComposeColor()
    val secondaryText = a.secondaryTextColorHex.toComposeColor()
    val context = LocalContext.current

    var query by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(AppCategory.ALL) }
    var showHidden by remember { mutableStateOf(false) }
    var showDrawerSettings by remember { mutableStateOf(false) }
    var appMenuTarget by remember { mutableStateOf<InstalledApp?>(null) }
    var customizeTargetApp by remember { mutableStateOf<InstalledApp?>(null) }
    var customLabelInput by remember { mutableStateOf("") }
    var customIconUriInput by remember { mutableStateOf<String?>(null) }

    val customIconPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            customIconUriInput = uri.toString()
        }
    }

    val displayedApps = remember(installedApps, iconOverrides, query, selectedCategory, cfg, showHidden) {
        installedApps
            .filter { app ->
                val hiddenMatch = if (showHidden) true else app.packageName !in cfg.hiddenPackages
                val effectiveLabel = iconOverrides[app.packageName]?.customLabel ?: app.label
                val queryMatch = query.isBlank() ||
                    effectiveLabel.contains(query, ignoreCase = true) ||
                    app.packageName.contains(query, ignoreCase = true)
                val catMatch = when (selectedCategory) {
                    AppCategory.ALL -> true
                    AppCategory.FAVORITES -> app.packageName in cfg.favoritePackages
                    AppCategory.RECENT -> app.packageName in cfg.recentPackages
                    else -> app.category == selectedCategory
                }
                hiddenMatch && queryMatch && catMatch
            }
            .let { list ->
                when (cfg.sortOrder) {
                    AppSortOrder.ALPHABETICAL -> list.sortedBy { (iconOverrides[it.packageName]?.customLabel ?: it.label).lowercase() }
                    AppSortOrder.RECENT -> list.sortedBy {
                        val idx = cfg.recentPackages.indexOf(it.packageName)
                        if (idx == -1) Int.MAX_VALUE else idx
                    }
                    AppSortOrder.CATEGORY -> list.sortedWith(compareBy({ it.category.name }, { it.label.lowercase() }))
                }
            }
    }

    // Unified shortcut results when searching
    val shortcutMatches = remember(query, displayedApps) {
        if (query.length < 2) emptyList()
        else displayedApps.take(4).flatMap { app ->
            iconPackRepo.loadAppShortcuts(app.packageName)
                .filter { it.shortLabel.contains(query, ignoreCase = true) }
        }.take(4)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        WallpaperBackdrop(
            wallpaper = state.wallpaper,
            extraBlurDp = 24f,
            extraDimAlpha = 0.62f
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 18.dp, vertical = 10.dp)
        ) {
            // Search Bar Pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("drawer_back_btn")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Close Drawer", tint = primaryText)
                }
                ObsidianGlassSurface(
                    modifier = Modifier.weight(1f).testTag("drawer_search_bar"),
                    cornerRadiusOverride = 50f,
                    contentPadding = 12.dp
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Rounded.Search, contentDescription = null, tint = secondaryText, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(10.dp))
                        Box(modifier = Modifier.weight(1f)) {
                            if (query.isEmpty()) {
                                Text("Search apps, shortcuts & pinned...", style = MaterialTheme.typography.bodyMedium, color = secondaryText)
                            }
                            BasicTextField(
                                value = query,
                                onValueChange = { query = it },
                                singleLine = true,
                                textStyle = TextStyle(color = primaryText, fontSize = 15.sp),
                                cursorBrush = SolidColor(accent),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        if (query.isNotEmpty()) {
                            Icon(
                                Icons.Rounded.Close,
                                contentDescription = "Clear Search",
                                tint = secondaryText,
                                modifier = Modifier.size(18.dp).clickable { query = "" }
                            )
                        }
                    }
                }
                IconButton(onClick = { showDrawerSettings = !showDrawerSettings }, modifier = Modifier.testTag("drawer_settings_btn")) {
                    Icon(Icons.Rounded.Tune, contentDescription = "Drawer Settings", tint = accent)
                }
            }

            // Recent Searches Strip when search bar empty & history exists
            if (query.isBlank() && recentSearches.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.History, contentDescription = "Recent searches", tint = secondaryText, modifier = Modifier.size(16.dp))
                    recentSearches.take(5).forEach { entry ->
                        ObsidianFilterChip(
                            label = entry.queryText,
                            selected = false,
                            onClick = { query = entry.queryText }
                        )
                    }
                    TextButton(onClick = onClearSearchHistory) {
                        Text("Clear", style = MaterialTheme.typography.labelSmall, color = secondaryText)
                    }
                }
            }

            // Matching Shortcuts Strip during search
            if (shortcutMatches.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Bolt, contentDescription = "Shortcuts", tint = accent, modifier = Modifier.size(16.dp))
                    shortcutMatches.forEach { sc ->
                        ObsidianFilterChip(
                            label = sc.shortLabel,
                            selected = false,
                            onClick = {
                                onRecordSearch(query)
                                onLaunchShortcut(sc)
                            }
                        )
                    }
                }
            }

            // Category Filter Chips + Layout Mode Toggle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DrawerLayoutMode.entries.forEach { layout ->
                    ObsidianFilterChip(
                        label = layout.displayName,
                        selected = state.appDrawerLayoutMode == layout,
                        onClick = { onSetLayoutMode(layout) },
                        modifier = Modifier.testTag("drawer_layout_${layout.name}")
                    )
                }
                AppCategory.entries.forEach { cat ->
                    ObsidianFilterChip(
                        label = cat.displayName,
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat }
                    )
                }
            }

            AnimatedVisibility(
                visible = showDrawerSettings,
                enter = ObsidianMotion.panelEnter(
                    state.animationStudio,
                    state.refreshRate,
                    enabled = state.animationStudio.panelOpenEnabled
                ),
                exit = ObsidianMotion.panelExit(
                    state.animationStudio,
                    state.refreshRate,
                    enabled = state.animationStudio.panelCloseEnabled
                )
            ) {
                ObsidianGlassSurface(modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp), appearance = a) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("App Drawer Settings", style = MaterialTheme.typography.titleMedium, color = accent)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            DrawerLayoutMode.entries.forEach { layout ->
                                ObsidianFilterChip(
                                    label = layout.displayName,
                                    selected = state.appDrawerLayoutMode == layout,
                                    onClick = { onSetLayoutMode(layout) }
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            AppSortOrder.entries.forEach { order ->
                                ObsidianFilterChip(
                                    label = order.displayName,
                                    selected = cfg.sortOrder == order,
                                    onClick = { onUpdateDrawer { it.copy(sortOrder = order) } }
                                )
                            }
                        }
                        ObsidianSliderRow("Grid Columns", cfg.columns.toFloat(), 3f..6f, { v -> onUpdateDrawer { it.copy(columns = v.roundToInt()) } }, { "${it.roundToInt()} cols" })
                        ObsidianSliderRow("Icon Size", cfg.iconSizeDp, 40f..68f, { v -> onUpdateDrawer { it.copy(iconSizeDp = v) } }, { "${it.toInt()} dp" })
                        ObsidianToggleRow("Show App Labels", checked = cfg.showLabels, onCheckedChange = { c -> onUpdateDrawer { it.copy(showLabels = c) } })
                        ObsidianToggleRow("Show Hidden Apps (${cfg.hiddenPackages.size})", checked = showHidden, onCheckedChange = { showHidden = it })
                    }
                }
            }

            // Installed Applications Grid or iOS App Library Grouped View
            val useAppLibrary = state.appDrawerLayoutMode == DrawerLayoutMode.APP_LIBRARY && query.isBlank() && selectedCategory == AppCategory.ALL
            if (displayedApps.isEmpty()) {
                Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text(
                        text = if (installedApps.isEmpty()) "No launchable apps detected" else "No matching apps in ${selectedCategory.displayName}",
                        style = MaterialTheme.typography.bodyLarge,
                        color = secondaryText
                    )
                }
            } else if (useAppLibrary) {
                val grouped = remember(displayedApps) {
                    displayedApps.groupBy { it.category }.entries.sortedBy { it.key.displayName }
                }
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    modifier = Modifier.weight(1f).testTag("drawer_app_library_grid"),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(grouped, key = { it.key.name }) { (cat, apps) ->
                        ObsidianGlassSurface(
                            modifier = Modifier.fillMaxWidth(),
                            appearance = a,
                            cornerRadiusOverride = 24f,
                            contentPadding = 12.dp,
                            onClick = { selectedCategory = cat }
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(cat.displayName, style = MaterialTheme.typography.labelLarge, color = accent, maxLines = 1)
                                    Text("${apps.size}", style = MaterialTheme.typography.labelSmall, color = secondaryText)
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    apps.take(3).forEach { app ->
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(cfg.iconShape.toComposeShape())
                                                .clickable { onLaunchApp(app) },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            AppDrawableIcon(
                                                app = app,
                                                override = iconOverrides[app.packageName],
                                                selectedIconPack = cfg.selectedIconPackPackage,
                                                activeIconPackMap = activeIconPackMap,
                                                iconPackRepo = iconPackRepo,
                                                monochromeTint = cfg.monochromeTint,
                                                sizeDp = 40f,
                                                shape = cfg.iconShape.toComposeShape()
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(cfg.columns.coerceIn(3, 6)),
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    items(displayedApps, key = { "${it.packageName}/${it.activityName}" }) { app ->
                        val override = iconOverrides[app.packageName]
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .combinedClickable(
                                    onClick = {
                                        if (query.isNotBlank()) onRecordSearch(query)
                                        onLaunchApp(app)
                                    },
                                    onLongClick = { appMenuTarget = app }
                                )
                                .padding(vertical = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            AppDrawableIcon(
                                app = app,
                                override = override,
                                selectedIconPack = cfg.selectedIconPackPackage,
                                activeIconPackMap = activeIconPackMap,
                                iconPackRepo = iconPackRepo,
                                monochromeTint = cfg.monochromeTint,
                                sizeDp = cfg.iconSizeDp,
                                shape = cfg.iconShape.toComposeShape()
                            )
                            if (cfg.showLabels) {
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = override?.customLabel ?: app.label,
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = labelFont),
                                    color = primaryText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }

            // Subtle drawer indicator dots matching reference image #8
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(primaryText))
                Spacer(Modifier.width(6.dp))
                Box(modifier = Modifier.size(5.dp).clip(CircleShape).background(primaryText.copy(alpha = 0.35f)))
            }

            // Persistent Glass Dock at bottom
            val dockApps = remember(installedApps, state.homeScreen.dockPackages, state.homeScreen.dockIconCount) {
                val count = state.homeScreen.dockIconCount.coerceIn(3, 6)
                val resolved = state.homeScreen.dockPackages.mapNotNull { pkg ->
                    installedApps.firstOrNull { it.packageName == pkg }
                }
                if (resolved.isNotEmpty()) resolved.take(count) else installedApps.take(count)
            }
            var dockEntered by remember { mutableStateOf(false) }
            LaunchedEffect(dockApps.isNotEmpty()) {
                if (dockApps.isNotEmpty()) dockEntered = true
            }
            val dockEntrance by animateFloatAsState(
                targetValue = if (dockEntered) 1f else 0f,
                animationSpec = tween(durationMillis = 420),
                label = "appLibraryDockEntrance"
            )
            val dockAppearance = remember(a) {
                a.copy(
                    surfaceColorHex = 0xFF080A0EL,
                    borderColorHex = 0xFFFFFFFFL,
                    borderAlpha = maxOf(a.borderAlpha, 0.16f),
                    reflectionIntensity = maxOf(a.reflectionIntensity, 0.32f)
                )
            }
            if (dockApps.isNotEmpty()) {
                ObsidianGlassDock(
                    modifier = Modifier
                        .padding(top = 8.dp)
                        .height(68.dp)
                        .graphicsLayer {
                            alpha = dockEntrance
                            translationY = (1f - dockEntrance) * 10.dp.toPx()
                        },
                    appearance = dockAppearance,
                    transparency = state.homeScreen.dockTransparency,
                    cornerRadius = state.homeScreen.dockCornerRadiusDp.dp,
                    contentPadding = 8.dp
                ) {
                    dockApps.forEach { app ->
                        val interactionSource = remember(app.packageName) { MutableInteractionSource() }
                        val isPressed by interactionSource.collectIsPressedAsState()
                        val iconScale by animateFloatAsState(
                            targetValue = if (isPressed) 0.94f else 1f,
                            animationSpec = tween(durationMillis = 110),
                            label = "appLibraryDockIconPress"
                        )
                        val iconShape = cfg.iconShape.toComposeShape()
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(iconShape)
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            Color.White.copy(alpha = if (isPressed) 0.15f else 0.08f),
                                            Color.White.copy(alpha = 0.035f)
                                        )
                                    ),
                                    iconShape
                                )
                                .border(
                                    width = 0.75.dp,
                                    color = Color.White.copy(alpha = if (isPressed) 0.28f else 0.12f),
                                    shape = iconShape
                                )
                                .graphicsLayer {
                                    scaleX = iconScale
                                    scaleY = iconScale
                                }
                                .clickable(
                                    interactionSource = interactionSource,
                                    indication = ripple(color = Color.White.copy(alpha = 0.18f)),
                                    onClick = { onLaunchApp(app) }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            AppDrawableIcon(
                                app = app,
                                override = iconOverrides[app.packageName],
                                selectedIconPack = cfg.selectedIconPackPackage,
                                activeIconPackMap = activeIconPackMap,
                                iconPackRepo = iconPackRepo,
                                monochromeTint = cfg.monochromeTint,
                                sizeDp = 44f,
                                shape = cfg.iconShape.toComposeShape()
                            )
                        }
                    }
                }
            }
        }
    }

    // Long-press app actions & shortcuts dialog
    appMenuTarget?.let { app ->
        val isFav = app.packageName in cfg.favoritePackages
        val isHidden = app.packageName in cfg.hiddenPackages
        val shortcuts = remember(app.packageName) { iconPackRepo.loadAppShortcuts(app.packageName) }

        AlertDialog(
            onDismissRequest = { appMenuTarget = null },
            containerColor = Color(0xFF08090B),
            title = { Text(iconOverrides[app.packageName]?.customLabel ?: app.label, color = primaryText) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (shortcuts.isNotEmpty()) {
                        Text("App Shortcuts", style = MaterialTheme.typography.labelSmall, color = accent)
                        shortcuts.forEach { sc ->
                            DrawerMenuAction(Icons.Rounded.Bolt, sc.shortLabel, accent) {
                                onLaunchShortcut(sc)
                                appMenuTarget = null
                            }
                        }
                    }
                    DrawerMenuAction(Icons.Rounded.AddToHomeScreen, "Place on Home Screen", primaryText) {
                        onPlaceAppOnHome(app.packageName)
                        appMenuTarget = null
                    }
                    if (homeFolders.isNotEmpty()) {
                        DrawerMenuAction(Icons.Rounded.CreateNewFolder, "Add to Folder (${homeFolders.first().title})", primaryText) {
                            onAddAppToFolder(homeFolders.first().id, app.packageName)
                            appMenuTarget = null
                        }
                    }
                    DrawerMenuAction(Icons.Rounded.Edit, "Customize Icon & Label", accent) {
                        val existing = iconOverrides[app.packageName]
                        customLabelInput = existing?.customLabel ?: app.label
                        customIconUriInput = existing?.customImageUri
                        customizeTargetApp = app
                        appMenuTarget = null
                    }
                    DrawerMenuAction(Icons.Rounded.Favorite, if (isFav) "Remove from Favorites" else "Add to Favorites", primaryText) {
                        onToggleFavorite(app.packageName)
                        appMenuTarget = null
                    }
                    DrawerMenuAction(Icons.Rounded.PushPin, "Toggle Pinned App", primaryText) {
                        onTogglePinHome(app.packageName)
                        appMenuTarget = null
                    }
                    DrawerMenuAction(Icons.Rounded.VisibilityOff, if (isHidden) "Unhide App" else "Hide App", primaryText) {
                        onToggleHidden(app.packageName)
                        appMenuTarget = null
                    }
                    DrawerMenuAction(Icons.Rounded.Info, "Android App Info", secondaryText) {
                        onOpenAppInfo(app.packageName)
                        appMenuTarget = null
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { appMenuTarget = null }) { Text("Close", color = accent) }
            }
        )
    }

    // Individual App Icon & Custom Image Override Dialog
    customizeTargetApp?.let { app ->
        AlertDialog(
            onDismissRequest = { customizeTargetApp = null },
            containerColor = Color(0xFF08090B),
            title = { Text("Customize ${app.label}", color = primaryText) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = customLabelInput,
                        onValueChange = { customLabelInput = it },
                        label = { Text("Custom Label") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = primaryText, unfocusedTextColor = primaryText, focusedBorderColor = accent)
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.White.copy(alpha = 0.06f))
                            .clickable {
                                customIconPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            }
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, tint = accent)
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = if (customIconUriInput != null) "Custom Image Selected (Tap to change)" else "Pick Custom Image Icon",
                            style = MaterialTheme.typography.bodyMedium,
                            color = primaryText
                        )
                    }
                }
            },
            confirmButton = {
                Row {
                    TextButton(onClick = {
                        onClearCustomAppIcon(app.packageName)
                        customizeTargetApp = null
                    }) { Text("Reset", color = Color(0xFFA0A0A0)) }
                    TextButton(onClick = {
                        onSetCustomAppIcon(app.packageName, customLabelInput, customIconUriInput, null)
                        customizeTargetApp = null
                    }) { Text("Save", color = accent) }
                }
            },
            dismissButton = {
                TextButton(onClick = { customizeTargetApp = null }) { Text("Cancel", color = secondaryText) }
            }
        )
    }
}

@Composable
private fun DrawerMenuAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(12.dp))
        Text(label, color = tint, style = MaterialTheme.typography.bodyMedium)
    }
}
