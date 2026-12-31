package com.example.litestep

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class StepWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val prefs = context.getSharedPreferences("StepHistory", Context.MODE_PRIVATE)
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        val steps = prefs.getInt("steps_$today", 0)
        val km = String.format(Locale.getDefault(), "%.2f km", steps * 0.000762)

        for (id in appWidgetIds) {
            val views = RemoteViews(context.packageName, R.layout.widget_steps)
            views.setTextViewText(R.id.widgetSteps, String.format(Locale.getDefault(), "%,d", steps))
            views.setTextViewText(R.id.widgetKm, km)

            val intent = Intent(context, MainActivity::class.java)
            val pendingIntent = PendingIntent.getActivity(context, 0, intent, PendingIntent.FLAG_IMMUTABLE)
            views.setOnClickPendingIntent(R.id.widgetRoot, pendingIntent)

            appWidgetManager.updateAppWidget(id, views)
        }
    }
}
