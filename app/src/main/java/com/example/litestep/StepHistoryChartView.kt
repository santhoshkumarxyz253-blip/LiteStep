package com.example.litestep

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View
import kotlin.math.max

class StepHistoryChartView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null
) : View(context, attrs) {

    data class Entry(val label: String, val steps: Int)

    private var entries: List<Entry> = emptyList()
    private var targetSteps: Int = 8000

    private val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#38BDF8")
        style = Paint.Style.FILL
    }
    private val goalHitPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#34D399")
        style = Paint.Style.FILL
    }
    private val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#0F172A")
        style = Paint.Style.FILL
    }
    private val goalLinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#F59E0B")
        strokeWidth = 2.5f
        style = Paint.Style.STROKE
        pathEffect = DashPathEffect(floatArrayOf(10f, 8f), 0f)
    }
    private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#94A3B8")
        textSize = 26f
        textAlign = Paint.Align.CENTER
    }
    private val emptyTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#94A3B8")
        textSize = 32f
        textAlign = Paint.Align.CENTER
    }
    private val barRect = RectF()

    fun setData(data: List<Entry>, goal: Int) {
        entries = data
        targetSteps = max(goal, 1)
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        if (entries.isEmpty()) {
            canvas.drawText(
                "No step history to graph yet",
                width / 2f,
                height / 2f,
                emptyTextPaint
            )
            return
        }

        val leftPad = 16f
        val rightPad = 16f
        val topPad = 24f
        val bottomPad = 44f
        val chartW = (width - leftPad - rightPad).coerceAtLeast(1f)
        val chartH = (height - topPad - bottomPad).coerceAtLeast(1f)

        val maxVal = max(targetSteps, entries.maxOf { it.steps }).toFloat().coerceAtLeast(1f)

        // Goal line
        val goalRatio = (targetSteps / maxVal).coerceIn(0f, 1f)
        val goalY = topPad + chartH * (1f - goalRatio)
        canvas.drawLine(leftPad, goalY, width - rightPad, goalY, goalLinePaint)

        val count = entries.size
        val slotW = chartW / count
        val barW = (slotW * 0.62f).coerceIn(10f, 68f)

        entries.forEachIndexed { index, entry ->
            val centerX = leftPad + slotW * (index + 0.5f)
            val barLeft = centerX - barW / 2f
            val barRight = centerX + barW / 2f

            // Background track
            barRect.set(barLeft, topPad, barRight, topPad + chartH)
            canvas.drawRoundRect(barRect, 8f, 8f, trackPaint)

            // Value bar
            val ratio = (entry.steps / maxVal).coerceIn(0f, 1f)
            val barTop = topPad + chartH * (1f - ratio)
            barRect.set(barLeft, barTop, barRight, topPad + chartH)
            val paintToUse = if (entry.steps >= targetSteps) goalHitPaint else barPaint
            canvas.drawRoundRect(barRect, 8f, 8f, paintToUse)

            // Short label (MM-DD)
            val shortLabel = if (entry.label.length >= 10) entry.label.substring(5) else entry.label
            canvas.drawText(shortLabel, centerX, height - 10f, labelPaint)
        }
    }
}
