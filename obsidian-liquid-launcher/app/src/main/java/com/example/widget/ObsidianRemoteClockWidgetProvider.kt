package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Genuine exportable Android Home Screen AppWidgetProvider (RemoteViews)
 * so Obsidian Liquid also exposes an authentic OS-level Obsidian Clock widget
 * usable both inside Android's system widget picker and other launchers.
 */
class ObsidianRemoteClockWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (appWidgetId in appWidgetIds) {
            updateWidget(context, appWidgetManager, appWidgetId)
        }
    }

    companion object {
        fun updateWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int
        ) {
            val now = Date()
            val timeText = SimpleDateFormat("HH:mm", Locale.getDefault()).format(now)
            val dateText = SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(now).uppercase()

            val launchIntent = Intent(context, MainActivity::class.java)
            val pendingIntent = PendingIntent.getActivity(
                context,
                appWidgetId,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val views = RemoteViews(context.packageName, R.layout.widget_obsidian_remote_clock).apply {
                setTextViewText(R.id.remote_clock_time, timeText)
                setTextViewText(R.id.remote_clock_date, "$dateText · OBSIDIAN LIQUID")
                setOnClickPendingIntent(R.id.remote_widget_root, pendingIntent)
            }
            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }
}
