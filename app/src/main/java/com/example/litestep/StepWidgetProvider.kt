package com.example.litestep

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.widget.RemoteViews
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class StepWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val prefs = context.getSharedPreferences("StepHistory", Context.MODE_PRIVATE)
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        val steps = prefs.getInt("steps_$today", 0).coerceAtLeast(0)
        val target = prefs.getInt("target_steps", 8000).coerceAtLeast(1)
        val isFemale = (prefs.getString("user_gender", "Man") ?: "Man").equals("Woman", ignoreCase = true)
        val pct = ((steps.toFloat() / target) * 100f).toInt()
        val distanceKm = steps * 0.000762
        val accentColor = if (isFemale) Color.parseColor("#F472B6") else Color.parseColor("#38BDF8")

        for (appWidgetId in appWidgetIds) {
            val views = RemoteViews(context.packageName, R.layout.widget_step)
            views.setTextViewText(
                R.id.tvWidgetSteps,
                String.format(Locale.getDefault(), "%,d", steps)
            )
            views.setTextViewText(
                R.id.tvWidgetGoal,
                "$pct% of ${String.format(Locale.getDefault(), "%,d", target)}"
            )
            views.setTextColor(R.id.tvWidgetGoal, accentColor)
            views.setTextViewText(
                R.id.tvWidgetKm,
                String.format(Locale.getDefault(), "%.2f", distanceKm)
            )
            views.setTextColor(R.id.tvWidgetKm, accentColor)

            val launchIntent = Intent(context, MainActivity::class.java)
            val pendingIntent = PendingIntent.getActivity(
                context,
                0,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widgetRoot, pendingIntent)

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }
}
