package com.example.ui.shade

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.unit.Velocity
import com.example.core.model.ObsidianLauncherState
import com.example.ui.components.rememberReducedMotion
import com.example.ui.theme.ObsidianMotion
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch
import kotlin.math.abs

enum class ShadeStage(val targetValue: Float) {
    CLOSED(0f),
    NOTIFICATION_SHADE(1f),
    QUICK_SETTINGS(2f)
}

/**
 * Coordinates continuous 0f -> 1f (Notification Shade) -> 2f (Expanded Quick Settings)
 * progress with finger-following drag, velocity settling, and 60/90/120/144Hz motion curves.
 */
@Stable
class ShadeAnimationController(
    private val scope: CoroutineScope,
    private val reducedMotionProvider: () -> Boolean,
    private val animSpecProvider: () -> AnimationSpec<Float>
) {
    val progress = Animatable(0f)

    val currentStage: ShadeStage
        get() = when {
            progress.value >= 1.5f -> ShadeStage.QUICK_SETTINGS
            progress.value >= 0.45f -> ShadeStage.NOTIFICATION_SHADE
            else -> ShadeStage.CLOSED
        }

    val isVisible: Boolean
        get() = progress.value > 0.005f

    private var dragStartStage: ShadeStage = ShadeStage.CLOSED
    private var dragUpdates = Channel<Float>(Channel.UNLIMITED)
    private var dragUpdateJob: Job? = null

    fun beginDrag() {
        dragStartStage = when {
            progress.value >= 1.7f -> ShadeStage.QUICK_SETTINGS
            progress.value >= 0.65f -> ShadeStage.NOTIFICATION_SHADE
            else -> ShadeStage.CLOSED
        }
        dragUpdates.close()
        dragUpdateJob?.cancel()
        dragUpdates = Channel(Channel.UNLIMITED)
        val updates = dragUpdates
        dragUpdateJob = scope.launch {
            progress.stop()
            for (deltaProgress in updates) {
                progress.snapTo((progress.value + deltaProgress).coerceIn(0f, 2f))
            }
        }
    }

    fun onDragDelta(deltaYPx: Float, stageHeightPx: Float) {
        if (stageHeightPx <= 1f) return
        dragUpdates.trySend(deltaYPx / stageHeightPx)
    }

    fun endDrag(velocityYPx: Float) {
        val updates = dragUpdates
        val updateJob = dragUpdateJob
        updates.close()
        scope.launch {
            updateJob?.join()
            animateToNow(settleTarget(progress.value, velocityYPx))
        }
    }

    private fun settleTarget(progress: Float, velocityYPx: Float): ShadeStage {
        return when (dragStartStage) {
            ShadeStage.CLOSED -> {
                when {
                    velocityYPx > 520f || progress > 0.18f -> ShadeStage.QUICK_SETTINGS
                    progress > 0.08f -> ShadeStage.NOTIFICATION_SHADE
                    else -> ShadeStage.CLOSED
                }
            }
            ShadeStage.NOTIFICATION_SHADE -> {
                when {
                    velocityYPx > 560f || progress > 1.32f -> ShadeStage.QUICK_SETTINGS
                    velocityYPx < -560f || progress < 0.72f -> ShadeStage.CLOSED
                    else -> ShadeStage.NOTIFICATION_SHADE
                }
            }
            ShadeStage.QUICK_SETTINGS -> {
                if (velocityYPx < -520f || progress < 1.65f) ShadeStage.CLOSED else ShadeStage.QUICK_SETTINGS
            }
        }
    }

    fun cancelDrag() {
        val updates = dragUpdates
        val updateJob = dragUpdateJob
        updates.close()
        scope.launch {
            updateJob?.join()
            animateToNow(dragStartStage)
        }
    }

    fun animateTo(stage: ShadeStage) {
        scope.launch { animateToNow(stage) }
    }

    private suspend fun animateToNow(stage: ShadeStage) {
        if (reducedMotionProvider()) {
            progress.snapTo(stage.targetValue)
        } else {
            progress.animateTo(
                targetValue = stage.targetValue,
                animationSpec = animSpecProvider()
            )
        }
    }

    fun openShade() = animateTo(ShadeStage.NOTIFICATION_SHADE)

    fun expandQuickSettings() = animateTo(ShadeStage.QUICK_SETTINGS)

    fun collapseOneStep() {
        when (currentStage) {
            ShadeStage.QUICK_SETTINGS -> animateTo(ShadeStage.NOTIFICATION_SHADE)
            ShadeStage.NOTIFICATION_SHADE -> animateTo(ShadeStage.CLOSED)
            ShadeStage.CLOSED -> Unit
        }
    }

    fun close() = animateTo(ShadeStage.CLOSED)
}

@Composable
fun rememberShadeAnimationController(state: ObsidianLauncherState): ShadeAnimationController {
    val scope = rememberCoroutineScope()
    val reducedMotion = rememberReducedMotion(state)
    return remember(scope) {
        ShadeAnimationController(
            scope = scope,
            reducedMotionProvider = { reducedMotion },
            animSpecProvider = {
                val cfg = state.animationStudio
                if (!cfg.globalAnimationsEnabled || reducedMotion) {
                    tween(1)
                } else {
                    // Clean, non-bouncy flagship One UI spring scaled by refresh profile
                    val base = ObsidianMotion.floatSpec(cfg, state.refreshRate)
                    if (base is androidx.compose.animation.core.SpringSpec) {
                        spring(
                            dampingRatio = 0.9f,
                            stiffness = cfg.springStiffness.coerceIn(320f, 700f)
                        )
                    } else base
                }
            }
        )
    }
}

/**
 * Reliable Home Screen vertical gesture detector:
 * - Enforces touchSlop and vertical angle ratio (dy > dx * 1.4) so horizontal paging never stalls
 * - Skips when dragging widgets/apps/folders
 * - Leaves the very top ~14dp edge untouched so native OxygenOS status bar gesture remains accessible
 * - Drives the combined Notification Center and Quick Settings panel on a downward swipe, and
 *   delegates upward swipes to [onSwipeUpAction] cleanly.
 */
fun Modifier.homeShadeGestureDetector(
    enabled: Boolean,
    stageHeightPx: Float,
    shadeController: ShadeAnimationController,
    onSwipeDownCustomAction: (() -> Unit)? = null,
    onSwipeUpAction: () -> Unit
): Modifier = pointerInput(enabled, stageHeightPx, onSwipeDownCustomAction) {
    if (!enabled) return@pointerInput
    val touchSlop = viewConfiguration.touchSlop
    val systemEdgeAvoidPx = 14f * density

    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        // Respect system status bar edge and multi-touch gestures
        if (down.position.y < systemEdgeAvoidPx) return@awaitEachGesture

        var trackingVertical = false
        var draggingShade = false
        var totalDx = 0f
        var totalDy = 0f
        var swipeUpTriggered = false
        val velocityTracker = VelocityTracker()
        velocityTracker.addPosition(down.uptimeMillis, down.position)

        while (true) {
            val event = awaitPointerEvent()
            if (event.changes.count { it.pressed } > 1) {
                if (draggingShade) shadeController.cancelDrag()
                break
            }
            val change = event.changes.firstOrNull { it.id == down.id } ?: event.changes.firstOrNull() ?: break
            if (!change.pressed) {
                if (draggingShade) {
                    val vY = velocityTracker.calculateVelocity().y
                    shadeController.endDrag(vY)
                }
                break
            }
            val delta = change.positionChange()
            totalDx += delta.x
            totalDy += delta.y
            velocityTracker.addPosition(change.uptimeMillis, change.position)

            if (!trackingVertical) {
                val absX = abs(totalDx)
                val absY = abs(totalDy)
                if (absX > touchSlop && absX >= absY * 0.85f) {
                    // Horizontal scroll wins cleanly (e.g., HorizontalPager)
                    break
                }
                if (absY > touchSlop && absY > absX * 1.4f) {
                    trackingVertical = true
                    if (totalDy > 0f && onSwipeDownCustomAction == null) {
                        draggingShade = true
                        shadeController.beginDrag()
                    }
                }
            }

            if (trackingVertical) {
                if (draggingShade) {
                    change.consume()
                    shadeController.onDragDelta(delta.y, stageHeightPx)
                } else if (totalDy > touchSlop * 2.2f && onSwipeDownCustomAction != null) {
                    change.consume()
                    onSwipeDownCustomAction()
                    break
                } else if (totalDy < -touchSlop * 2.4f && !swipeUpTriggered) {
                    change.consume()
                    swipeUpTriggered = true
                    onSwipeUpAction()
                    break
                }
            }
        }
    }
}

/**
 * Nested scroll bridge inside the open shade:
 * - Deliberate overscroll expands/collapses the panel only at scroll boundaries
 * - Pulling up from expanded Quick Settings closes the panel
 */
class ShadeNestedScrollConnection(
    private val shadeController: ShadeAnimationController,
    private val stageHeightPx: Float
) : NestedScrollConnection {

    private var activePull = false

    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
        if (source != NestedScrollSource.UserInput || stageHeightPx <= 1f) return Offset.Zero
        val cur = shadeController.progress.value
        // If mid-transition between stages, keep capturing vertical scroll until settled
        if (cur in 0.02f..0.98f || cur in 1.02f..1.98f) {
            if (!activePull) {
                activePull = true
                shadeController.beginDrag()
            }
            shadeController.onDragDelta(available.y, stageHeightPx)
            return Offset(0f, available.y)
        }
        return Offset.Zero
    }

    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
        if (source != NestedScrollSource.UserInput || stageHeightPx <= 1f) return Offset.Zero
        val dy = available.y
        if (abs(dy) > 0.5f) {
            if (!activePull) {
                activePull = true
                shadeController.beginDrag()
            }
            shadeController.onDragDelta(dy, stageHeightPx)
            return Offset(0f, dy)
        }
        return Offset.Zero
    }

    override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
        if (activePull) {
            activePull = false
            shadeController.endDrag(available.y)
            return available
        }
        return Velocity.Zero
    }
}
