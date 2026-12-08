package com.example.ui.toolbar

import android.app.Service
import android.content.Intent
import android.content.res.Configuration
import android.graphics.PixelFormat
import android.graphics.Point
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.util.Log
import android.view.Gravity
import android.view.MotionEvent
import android.view.WindowManager
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.runtime.R as LifecycleRuntimeR
import com.example.MainActivity
import com.example.core.model.ObsidianLauncherState
import com.example.core.model.SmartFloatingToolbarConfig
import com.example.core.model.SmartToolbarEdgePosition
import com.example.core.model.SmartToolbarShortcut
import com.example.data.LauncherPreferencesRepository
import com.example.ui.components.ObsidianGlassSurface
import com.example.ui.theme.ObsidianLiquidTheme
import com.example.ui.theme.ObsidianMotion
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

private const val PANEL_WIDTH_DP = 320f

internal object SmartToolbarOverlayPolicy {
    fun shouldShow(
        config: SmartFloatingToolbarConfig,
        overlayPermissionGranted: Boolean,
        launcherVisible: Boolean
    ): Boolean = config.enabled && overlayPermissionGranted && !launcherVisible
}

private data class OverlayUiState(
    val config: SmartFloatingToolbarConfig = SmartFloatingToolbarConfig(),
    val expanded: Boolean = false,
    val launcherVisible: Boolean = true
)

class SmartFloatingToolbarOverlayService : Service(), LifecycleOwner {

    private val lifecycleRegistry = LifecycleRegistry(this)
    override val lifecycle: Lifecycle get() = lifecycleRegistry

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val overlayUiState = MutableStateFlow(OverlayUiState())
    private lateinit var preferences: LauncherPreferencesRepository
    private lateinit var windowManager: WindowManager
    private var overlayView: ComposeView? = null
    private var layoutParams: WindowManager.LayoutParams? = null
    private var isAttached = false

    override fun onCreate() {
        super.onCreate()
        lifecycleRegistry.currentState = Lifecycle.State.CREATED
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        preferences = LauncherPreferencesRepository(applicationContext)
        serviceScope.launch {
            preferences.stateFlow
                .map { it.smartFloatingToolbar }
                .distinctUntilChanged()
                .collect { config ->
                    val current = overlayUiState.value
                    overlayUiState.value = current.copy(
                        config = config,
                        expanded = current.expanded && config.enabled
                    )
                    updateOverlayWindow()
                }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        lifecycleRegistry.currentState = Lifecycle.State.STARTED
        when (intent?.action) {
            ACTION_SYNC -> setLauncherVisible(
                intent.getBooleanExtra(EXTRA_LAUNCHER_VISIBLE, true)
            )
            ACTION_SET_LAUNCHER_VISIBLE -> setLauncherVisible(
                intent.getBooleanExtra(EXTRA_LAUNCHER_VISIBLE, true)
            )
        }
        return START_NOT_STICKY
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        updateOverlayWindow()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        removeOverlayWindow()
        serviceScope.cancel()
        lifecycleRegistry.currentState = Lifecycle.State.DESTROYED
        super.onDestroy()
    }

    private fun setLauncherVisible(visible: Boolean) {
        val current = overlayUiState.value
        overlayUiState.value = current.copy(
            launcherVisible = visible,
            expanded = if (!visible && current.config.autoHide) false else current.expanded
        )
        updateOverlayWindow()
    }

    private fun updateOverlayWindow() {
        val config = overlayUiState.value.config
        if (!SmartToolbarOverlayPolicy.shouldShow(
                config = config,
                overlayPermissionGranted = Settings.canDrawOverlays(this),
                launcherVisible = overlayUiState.value.launcherVisible
            )
        ) {
            removeOverlayWindow()
            return
        }

        val view = overlayView ?: createOverlayView().also { overlayView = it }
        val params = layoutParams ?: createLayoutParams().also { layoutParams = it }
        val expanded = overlayUiState.value.expanded
        val handleWidth = dp(config.handleSizeDp.coerceIn(32f, 56f) + 8f)
        params.width = if (expanded) dp(PANEL_WIDTH_DP) else handleWidth
        params.height = WindowManager.LayoutParams.WRAP_CONTENT
        params.gravity = Gravity.TOP or if (config.edgePosition == SmartToolbarEdgePosition.LEFT) {
            Gravity.LEFT
        } else {
            Gravity.RIGHT
        }
        params.x = dp(EDGE_SAFE_INSET_DP)
        params.y = positionFor(config.verticalPositionFraction, view.height)

        try {
            if (isAttached) {
                windowManager.updateViewLayout(view, params)
            } else {
                windowManager.addView(view, params)
                isAttached = true
            }
        } catch (error: SecurityException) {
            Log.e(TAG, "Overlay permission was revoked before the toolbar could be attached", error)
            removeOverlayWindow()
            stopSelf()
        } catch (error: WindowManager.BadTokenException) {
            Log.e(TAG, "Android rejected the floating toolbar window", error)
            removeOverlayWindow()
            stopSelf()
        }
    }

    private fun createOverlayView(): ComposeView {
        return ComposeView(this).apply {
            // ComposeView resolves a service-hosted lifecycle through AndroidX's view-tree tag.
            setTag(LifecycleRuntimeR.id.view_tree_lifecycle_owner, this@SmartFloatingToolbarOverlayService)
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
            setOnTouchListener { _, event ->
                if (event.actionMasked == MotionEvent.ACTION_OUTSIDE && overlayUiState.value.expanded) {
                    collapsePanel()
                    true
                } else {
                    false
                }
            }
            setContent {
                val uiState by overlayUiState.collectAsState()
                val launcherState by preferences.stateFlow.collectAsState(initial = ObsidianLauncherState())
                ObsidianLiquidTheme(
                    appearance = launcherState.appearance,
                    themeMode = launcherState.themeMode,
                    glassMaterials = launcherState.glassMaterials,
                    typographyRoles = launcherState.typographyRoles
                ) {
                    val config = uiState.config
                    val motion = ObsidianMotion.withSpeedMultiplier(
                        launcherState.animationStudio,
                        0.6f + config.animationIntensity.coerceIn(0f, 1f) * 1.4f
                    )
                    val duration = ObsidianMotion.effectiveDurationMs(motion, launcherState.refreshRate)
                    val easing = ObsidianMotion.easing(motion)
                    AnimatedContent(
                        targetState = uiState.expanded,
                        transitionSpec = {
                            val fadeEnter = fadeIn(
                                animationSpec = tween(
                                    if (motion.fadeEnabled) duration else 1,
                                    easing = easing
                                )
                            )
                            val fadeExit = fadeOut(
                                animationSpec = tween(
                                    if (motion.fadeEnabled) duration else 1,
                                    easing = easing
                                )
                            )
                            val scaleEnter = scaleIn(
                                initialScale = if (motion.globalAnimationsEnabled) 0.92f else 1f,
                                animationSpec = tween(duration, easing = easing)
                            )
                            val scaleExit = scaleOut(
                                targetScale = if (motion.globalAnimationsEnabled) 0.96f else 1f,
                                animationSpec = tween(duration, easing = easing)
                            )
                            val edgeSign = if (config.edgePosition == SmartToolbarEdgePosition.LEFT) -1 else 1
                            val slideEnter = if (motion.slideEnabled && motion.globalAnimationsEnabled) {
                                slideInHorizontally(tween(duration, easing = easing)) { edgeSign * it / 12 }
                            } else {
                                EnterTransition.None
                            }
                            val slideExit = if (motion.slideEnabled && motion.globalAnimationsEnabled) {
                                slideOutHorizontally(tween(duration, easing = easing)) { -edgeSign * it / 12 }
                            } else {
                                ExitTransition.None
                            }
                            (fadeEnter + scaleEnter + slideEnter) togetherWith
                                (fadeExit + scaleExit + slideExit)
                        },
                        label = "smart_floating_toolbar"
                    ) { expanded ->
                        if (expanded) {
                            QuickActionPanel(
                                config = config,
                                launcherState = launcherState,
                                onDismiss = ::collapsePanel,
                                onAction = ::launchShortcut
                            )
                        } else {
                            EdgeHandle(
                                config = config,
                                appearance = launcherState.appearance,
                                onTap = ::expandPanel,
                                onDragBy = ::moveHandleBy,
                                onDragFinished = ::persistHandlePosition,
                                onSwipeInward = ::expandPanel
                            )
                        }
                    }
                }
            }
        }
    }

    private fun createLayoutParams(): WindowManager.LayoutParams {
        val windowType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }
        return WindowManager.LayoutParams(
            dp(configuredHandleWidth()),
            WindowManager.LayoutParams.WRAP_CONTENT,
            windowType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        )
    }

    private fun configuredHandleWidth(): Float =
        overlayUiState.value.config.handleSizeDp.coerceIn(32f, 56f) + 8f

    private fun expandPanel() {
        overlayUiState.value = overlayUiState.value.copy(expanded = true)
        updateOverlayWindow()
    }

    private fun collapsePanel() {
        overlayUiState.value = overlayUiState.value.copy(expanded = false)
        updateOverlayWindow()
    }

    private fun moveHandleBy(deltaY: Float) {
        val view = overlayView ?: return
        val params = layoutParams ?: return
        if (!isAttached || overlayUiState.value.expanded) return
        params.y = (params.y + deltaY.toInt()).coerceIn(0, maxPositionY(view.height))
        windowManager.updateViewLayout(view, params)
    }

    private fun persistHandlePosition() {
        val view = overlayView ?: return
        val fraction = layoutParams?.y?.toFloat()?.div(maxPositionY(view.height).coerceAtLeast(1))
            ?.coerceIn(0f, 1f) ?: return
        serviceScope.launch {
            preferences.updateState { state ->
                state.copy(
                    smartFloatingToolbar = state.smartFloatingToolbar.copy(
                        verticalPositionFraction = fraction
                    )
                )
            }
        }
    }

    private fun positionFor(fraction: Float, viewHeight: Int): Int =
        (maxPositionY(viewHeight) * fraction.coerceIn(0f, 1f)).toInt()

    private fun maxPositionY(viewHeight: Int): Int {
        val minimumWindowHeightDp = if (overlayUiState.value.expanded) {
            (resources.configuration.screenHeightDp * 0.78f).coerceAtLeast(96f)
        } else {
            96f
        }
        return (screenHeightPx() - viewHeight.coerceAtLeast(dp(minimumWindowHeightDp))).coerceAtLeast(0)
    }

    private fun screenHeightPx(): Int {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            return windowManager.currentWindowMetrics.bounds.height()
        }
        val size = Point()
        @Suppress("DEPRECATION")
        windowManager.defaultDisplay.getRealSize(size)
        return size.y
    }

    private fun dp(value: Float): Int = (value * resources.displayMetrics.density).toInt()

    private fun removeOverlayWindow() {
        val view = overlayView
        if (isAttached && view != null) {
            windowManager.removeView(view)
            isAttached = false
        }
        overlayView = null
        layoutParams = null
    }

    private fun launchShortcut(shortcut: SmartToolbarShortcut) {
        overlayUiState.value = overlayUiState.value.copy(expanded = false)
        updateOverlayWindow()
        val routeAction = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            putExtra(MainActivity.EXTRA_SMART_TOOLBAR_ACTION, shortcut.name)
        }
        startActivity(routeAction)
    }

    companion object {
        private const val TAG = "SmartToolbarOverlay"
        private const val ACTION_SYNC = "com.example.action.SMART_TOOLBAR_SYNC"
        private const val ACTION_SET_LAUNCHER_VISIBLE = "com.example.action.SMART_TOOLBAR_LAUNCHER_VISIBLE"
        private const val EXTRA_LAUNCHER_VISIBLE = "com.example.extra.SMART_TOOLBAR_LAUNCHER_VISIBLE"
        private const val EDGE_SAFE_INSET_DP = 24f

        fun serviceIntent(context: android.content.Context, launcherVisible: Boolean): Intent =
            Intent(context, SmartFloatingToolbarOverlayService::class.java)
                .setAction(ACTION_SYNC)
                .putExtra(EXTRA_LAUNCHER_VISIBLE, launcherVisible)

        fun visibilityIntent(context: android.content.Context, launcherVisible: Boolean): Intent =
            Intent(context, SmartFloatingToolbarOverlayService::class.java)
                .setAction(ACTION_SET_LAUNCHER_VISIBLE)
                .putExtra(EXTRA_LAUNCHER_VISIBLE, launcherVisible)
    }
}

@Composable
private fun EdgeHandle(
    config: SmartFloatingToolbarConfig,
    appearance: com.example.core.model.GlobalAppearanceConfig,
    onTap: () -> Unit,
    onDragBy: (Float) -> Unit,
    onDragFinished: () -> Unit,
    onSwipeInward: () -> Unit
) {
    val size = config.handleSizeDp.coerceIn(32f, 56f)
    val density = LocalDensity.current
    val swipeThreshold = with(density) { 36.dp.toPx() }
    val edgeSign = if (config.edgePosition == SmartToolbarEdgePosition.LEFT) 1 else -1
    Box(
        modifier = Modifier
            .width((size + 8f).dp)
            .height((size * 2f).dp)
            .draggable(
                orientation = Orientation.Vertical,
                state = rememberDraggableState(onDelta = onDragBy),
                onDragStopped = { onDragFinished() }
            )
            .pointerInput(config.swipeToReveal, config.edgePosition) {
                if (config.swipeToReveal) {
                    var travel = 0f
                    var opened = false
                    detectHorizontalDragGestures(
                        onHorizontalDrag = { change, delta ->
                            travel += delta
                            if (!opened && travel * edgeSign > swipeThreshold) {
                                opened = true
                                change.consume()
                                onSwipeInward()
                            }
                        },
                        onDragEnd = { travel = 0f },
                        onDragCancel = { travel = 0f }
                    )
                }
            },
        contentAlignment = Alignment.Center
    ) {
        ObsidianGlassSurface(
            modifier = Modifier.fillMaxSize().padding(4.dp),
            appearance = appearance,
            transparencyOverride = config.handleTransparency.coerceIn(0.35f, 0.92f),
            borderAlphaOverride = 0.22f,
            cornerRadiusOverride = 50f,
            contentPadding = 0.dp,
            onClick = onTap
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                repeat(3) {
                    Box(
                        modifier = Modifier
                            .padding(vertical = 2.dp)
                            .size(4.dp)
                            .background(Color.White.copy(alpha = 0.62f), CircleShape)
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickActionPanel(
    config: SmartFloatingToolbarConfig,
    launcherState: ObsidianLauncherState,
    onDismiss: () -> Unit,
    onAction: (SmartToolbarShortcut) -> Unit
) {
    val screenHeight = LocalConfiguration.current.screenHeightDp
    val actions = config.shortcutOrder.distinct()
    ObsidianGlassSurface(
        modifier = Modifier
            .width(PANEL_WIDTH_DP.dp)
            .heightIn(max = (screenHeight * 0.78f).dp),
        appearance = launcherState.appearance,
        transparencyOverride = 0.9f,
        borderAlphaOverride = 0.24f,
        cornerRadiusOverride = 26f,
        contentPadding = 12.dp
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "Obsidian",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = launcherState.appearance.primaryTextColorHex.let { Color(it) }
                    )
                    Text(
                        "Quick actions",
                        style = MaterialTheme.typography.bodySmall,
                        color = launcherState.appearance.secondaryTextColorHex.let { Color(it) }
                    )
                }
                IconButton(onClick = onDismiss, modifier = Modifier.size(40.dp)) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close quick actions")
                }
            }
            if (actions.isEmpty()) {
                Text(
                    "No shortcuts selected. Add actions in Customization.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 12.dp)
                )
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    modifier = Modifier.heightIn(max = (screenHeight * 0.66f).dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(actions, key = { it.name }) { action ->
                        ObsidianGlassSurface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(76.dp)
                                .testTag("smart_toolbar_action_${action.name.lowercase()}"),
                            appearance = launcherState.appearance,
                            transparencyOverride = 0.68f,
                            borderAlphaOverride = 0.16f,
                            cornerRadiusOverride = 18f,
                            contentPadding = 8.dp,
                            onClick = { onAction(action) }
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = shortcutIcon(action),
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp),
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = action.displayName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun shortcutIcon(shortcut: SmartToolbarShortcut): ImageVector = when (shortcut) {
    SmartToolbarShortcut.NOTIFICATIONS -> Icons.Rounded.Notifications
    SmartToolbarShortcut.QUICK_SETTINGS -> Icons.Rounded.Tune
    SmartToolbarShortcut.LOCK_SCREEN -> Icons.Rounded.Lock
    SmartToolbarShortcut.PHONE -> Icons.Rounded.Call
    SmartToolbarShortcut.TOOLS -> Icons.Rounded.Build
    SmartToolbarShortcut.ADD_WIDGETS -> Icons.Rounded.Add
    SmartToolbarShortcut.WIDGET_STUDIO -> Icons.Rounded.Widgets
    SmartToolbarShortcut.CUSTOMIZE -> Icons.Rounded.Palette
}
