package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

/**
 * Shared monochrome selection frame and visible edge/corner drag resize handles
 * for both Home Screen edit mode and Widget Studio interactive preview.
 */
@Composable
fun BoxScope.WidgetSelectionHandlesOverlay(
    widgetId: String,
    cornerRadiusDp: Float,
    accent: Color,
    isBlocked: Boolean = false,
    badgeLabel: String? = null,
    onResizeDragStart: () -> Unit,
    onResizeDragDelta: (dx: Float, dy: Float, horizontal: Boolean, vertical: Boolean) -> Unit,
    onResizeDragEnd: () -> Unit,
    onResizeDragCancel: () -> Unit
) {
    val frameShape = RoundedCornerShape(cornerRadiusDp.dp)
    val frameColor = if (isBlocked) Color(0xFF787878) else accent

    Box(
        modifier = Modifier
            .fillMaxSize()
            .border(
                width = 1.6.dp,
                color = frameColor,
                shape = frameShape
            )
    )

    if (!badgeLabel.isNullOrBlank()) {
        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(6.dp)
                .clip(RoundedCornerShape(50))
                .background(Color.Black.copy(alpha = 0.80f))
                .border(0.8.dp, frameColor.copy(alpha = 0.6f), RoundedCornerShape(50))
                .padding(horizontal = 8.dp, vertical = 2.dp)
        ) {
            Text(
                text = badgeLabel,
                style = MaterialTheme.typography.labelSmall,
                fontSize = 10.sp,
                color = if (isBlocked) Color(0xFFD0D0D0) else Color.White
            )
        }
    }

    // Right edge horizontal resize handle
    Box(
        modifier = Modifier
            .align(Alignment.CenterEnd)
            .offset { IntOffset(10, 0) }
            .size(width = 24.dp, height = 44.dp)
            .pointerInput(widgetId) {
                detectDragGestures(
                    onDragStart = { onResizeDragStart() },
                    onDragEnd = { onResizeDragEnd() },
                    onDragCancel = { onResizeDragCancel() },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        onResizeDragDelta(dragAmount.x, 0f, true, false)
                    }
                )
            }
            .testTag("widget_resize_right_$widgetId"),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .width(6.dp)
                .height(26.dp)
                .clip(CircleShape)
                .background(Color.White)
                .border(1.dp, Color.Black.copy(alpha = 0.65f), CircleShape)
        )
    }

    // Bottom edge vertical resize handle
    Box(
        modifier = Modifier
            .align(Alignment.BottomCenter)
            .offset { IntOffset(0, 10) }
            .size(width = 44.dp, height = 24.dp)
            .pointerInput(widgetId) {
                detectDragGestures(
                    onDragStart = { onResizeDragStart() },
                    onDragEnd = { onResizeDragEnd() },
                    onDragCancel = { onResizeDragCancel() },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        onResizeDragDelta(0f, dragAmount.y, false, true)
                    }
                )
            }
            .testTag("widget_resize_bottom_$widgetId"),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .width(26.dp)
                .height(6.dp)
                .clip(CircleShape)
                .background(Color.White)
                .border(1.dp, Color.Black.copy(alpha = 0.65f), CircleShape)
        )
    }

    // Bottom-right 2D corner resize handle
    Box(
        modifier = Modifier
            .align(Alignment.BottomEnd)
            .offset { IntOffset(8, 8) }
            .size(28.dp)
            .pointerInput(widgetId) {
                detectDragGestures(
                    onDragStart = { onResizeDragStart() },
                    onDragEnd = { onResizeDragEnd() },
                    onDragCancel = { onResizeDragCancel() },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        onResizeDragDelta(dragAmount.x, dragAmount.y, true, true)
                    }
                )
            }
            .testTag("widget_resize_corner_$widgetId"),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(14.dp)
                .clip(CircleShape)
                .background(Color.White)
                .border(1.5.dp, Color.Black.copy(alpha = 0.78f), CircleShape)
        )
    }
}

fun computeDraggedSpan(
    currentSpan: Int,
    dragPx: Float,
    cellSizePx: Float,
    maxAllowedSpan: Int
): Int {
    val safeCell = cellSizePx.coerceAtLeast(1f)
    val deltaCells = (dragPx / safeCell).roundToInt()
    return (currentSpan + deltaCells).coerceIn(1, maxAllowedSpan.coerceAtLeast(1))
}
