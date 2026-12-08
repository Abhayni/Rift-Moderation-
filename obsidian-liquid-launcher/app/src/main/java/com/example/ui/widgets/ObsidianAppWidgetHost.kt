package com.example.ui.widgets

import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetProviderInfo
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.view.MotionEvent
import android.view.ViewConfiguration
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs

class ObsidianAppWidgetHost(
    context: Context,
    hostId: Int
) : AppWidgetHost(context, hostId) {

    private val longPressHandlers = ConcurrentHashMap<Int, () -> Unit>()

    fun registerLongPressHandler(appWidgetId: Int, handler: () -> Unit) {
        if (appWidgetId >= 0) {
            longPressHandlers[appWidgetId] = handler
        }
    }

    fun unregisterLongPressHandler(appWidgetId: Int) {
        longPressHandlers.remove(appWidgetId)
    }

    override fun onCreateView(
        context: Context,
        appWidgetId: Int,
        appWidget: AppWidgetProviderInfo?
    ): AppWidgetHostView {
        return ObsidianAppWidgetHostView(context) {
            longPressHandlers[appWidgetId]?.invoke()
        }
    }
}

private class ObsidianAppWidgetHostView(
    context: Context,
    private val onLongPressTriggered: () -> Unit
) : AppWidgetHostView(context) {

    private val handler = Handler(Looper.getMainLooper())
    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop
    private var downX = 0f
    private var downY = 0f
    private var hasTriggeredLongPress = false

    private val longPressRunnable = Runnable {
        hasTriggeredLongPress = true
        onLongPressTriggered()
    }

    override fun onInterceptTouchEvent(ev: MotionEvent): Boolean {
        when (ev.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                hasTriggeredLongPress = false
                downX = ev.x
                downY = ev.y
                handler.removeCallbacks(longPressRunnable)
                handler.postDelayed(longPressRunnable, ViewConfiguration.getLongPressTimeout().toLong())
            }
            MotionEvent.ACTION_MOVE -> {
                if (abs(ev.x - downX) > touchSlop || abs(ev.y - downY) > touchSlop) {
                    handler.removeCallbacks(longPressRunnable)
                }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                handler.removeCallbacks(longPressRunnable)
                if (hasTriggeredLongPress) {
                    hasTriggeredLongPress = false
                    return true
                }
            }
        }
        return hasTriggeredLongPress
    }
}
