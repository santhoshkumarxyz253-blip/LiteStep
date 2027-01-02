package com.example.litestep

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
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
        val isTired = steps >= target
        val pct = ((steps.toFloat() / target) * 100f).toInt()
        val accentColor = if (isFemale) Color.parseColor("#F472B6") else Color.parseColor("#38BDF8")

        val avatarBitmap = renderNeonAvatarBitmap(isFemale, isTired)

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
            views.setImageViewBitmap(R.id.ivWidgetAvatar, avatarBitmap)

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

    private fun renderNeonAvatarBitmap(isFemale: Boolean, isTired: Boolean): Bitmap {
        val w = 148
        val h = 180
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        val neonColor = if (isFemale) Color.parseColor("#F472B6") else Color.parseColor("#38BDF8")
        val cx = w * 0.5f
        val slouch = if (isTired) 8f else 0f
        val headR = 22f
        val headY = h * 0.24f + slouch
        val shoulderY = headY + headR + 14f
        val hipY = h * 0.63f + slouch * 0.4f
        val shoulderHalfW = 24f

        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(70, Color.red(neonColor), Color.green(neonColor), Color.blue(neonColor))
            style = Paint.Style.STROKE
            strokeWidth = 14f
            strokeCap = Paint.Cap.ROUND
        }
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = neonColor
            style = Paint.Style.STROKE
            strokeWidth = 6f
            strokeCap = Paint.Cap.ROUND
        }
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = neonColor
            style = Paint.Style.FILL
        }
        val headBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            style = Paint.Style.FILL
        }

        if (isFemale) {
            val hairPath = Path().apply {
                moveTo(cx + headR * 0.8f, headY - headR * 0.45f)
                quadTo(cx + headR * 1.95f, headY - headR * 1.15f, cx + headR * 1.65f, headY + headR * 0.65f)
            }
            canvas.drawPath(hairPath, glowPaint)
            canvas.drawPath(hairPath, strokePaint)
        }

        // Spine & shoulders
        canvas.drawLine(cx, headY + headR, cx, hipY, glowPaint)
        canvas.drawLine(cx, headY + headR, cx, hipY, strokePaint)
        canvas.drawLine(cx - shoulderHalfW, shoulderY, cx + shoulderHalfW, shoulderY, glowPaint)
        canvas.drawLine(cx - shoulderHalfW, shoulderY, cx + shoulderHalfW, shoulderY, strokePaint)

        // Arms & legs
        canvas.drawLine(cx - shoulderHalfW, shoulderY, cx - shoulderHalfW - 8f, shoulderY + 36f, strokePaint)
        canvas.drawLine(cx + shoulderHalfW, shoulderY, cx + shoulderHalfW + 8f, shoulderY + 36f, strokePaint)
        canvas.drawLine(cx, hipY, cx - 18f, hipY + 46f, strokePaint)
        canvas.drawLine(cx, hipY, cx + 18f, hipY + 46f, strokePaint)

        // Head
        canvas.drawCircle(cx, headY, headR, headBgPaint)
        canvas.drawCircle(cx, headY, headR, glowPaint)
        canvas.drawCircle(cx, headY, headR, strokePaint)

        val eyeOffX = headR * 0.36f
        val eyeY = headY - headR * 0.12f
        if (isTired) {
            strokePaint.strokeWidth = 4f
            canvas.drawLine(cx - eyeOffX - 4f, eyeY - 4f, cx - eyeOffX + 4f, eyeY + 4f, strokePaint)
            canvas.drawLine(cx - eyeOffX + 4f, eyeY - 4f, cx - eyeOffX - 4f, eyeY + 4f, strokePaint)
            canvas.drawLine(cx + eyeOffX - 4f, eyeY - 4f, cx + eyeOffX + 4f, eyeY + 4f, strokePaint)
            canvas.drawLine(cx + eyeOffX + 4f, eyeY - 4f, cx + eyeOffX - 4f, eyeY + 4f, strokePaint)

            val sweatPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#38BDF8")
                style = Paint.Style.FILL
            }
            canvas.drawCircle(cx + headR * 1.25f, headY - headR * 0.15f, headR * 0.22f, sweatPaint)
        } else {
            canvas.drawCircle(cx - eyeOffX, eyeY, 3.2f, fillPaint)
            canvas.drawCircle(cx + eyeOffX, eyeY, 3.2f, fillPaint)
            val mouthRect = RectF(cx - 8f, headY - 1f, cx + 8f, headY + 11f)
            strokePaint.strokeWidth = 3.5f
            canvas.drawArc(mouthRect, 18f, 144f, false, strokePaint)
        }

        return bmp
    }
}
