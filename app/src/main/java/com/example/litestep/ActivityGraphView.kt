package com.example.litestep

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.util.AttributeSet
import android.view.View

class ActivityGraphView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null
) : View(context, attrs) {

    data class BarItem(val label: String, val steps: Int)

    private var items: List<BarItem> = emptyList()
    private var goalSteps: Int = 8000

    private val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#260F172A")
        style = Paint.Style.FILL
    }

    private val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    private val goalPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#FBBF24")
        strokeWidth = 3.5f
        pathEffect = DashPathEffect(floatArrayOf(10f, 8f), 0f)
    }

    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#E6FFFFFF")
        textSize = 30f
        textAlign = Paint.Align.CENTER
    }

    private val rect = RectF()

    fun setData(data: List<BarItem>, goal: Int) {
        items = data
        goalSteps = goal.coerceAtLeast(1)
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (items.isEmpty()) return

        val w = width.toFloat()
        val h = height.toFloat()
        val topPad = 24f
        val bottomPad = 44f
        val chartHeight = (h - topPad - bottomPad).coerceAtLeast(1f)
        val maxVal = maxOf(goalSteps, items.maxOf { it.steps }).toFloat()

        val goalY = topPad + chartHeight * (1f - (goalSteps / maxVal).coerceIn(0f, 1f))
        canvas.drawLine(0f, goalY, w, goalY, goalPaint)

        val slotW = w / items.size
        val barW = (slotW * 0.34f).coerceIn(28f, 96f)

        items.forEachIndexed { idx, item ->
            val cx = slotW * idx + slotW * 0.5f
            val left = cx - barW * 0.5f
            val right = cx + barW * 0.5f

            rect.set(left, topPad, right, topPad + chartHeight)
            canvas.drawRoundRect(rect, 16f, 16f, trackPaint)

            val ratio = (item.steps / maxVal).coerceIn(0f, 1f)
            val fillTop = topPad + chartHeight * (1f - ratio)
            barPaint.shader = LinearGradient(
                cx, fillTop, cx, topPad + chartHeight,
                Color.parseColor("#7DD3FC"),
                Color.parseColor("#2563EB"),
                Shader.TileMode.CLAMP
            )
            rect.set(left, fillTop, right, topPad + chartHeight)
            canvas.drawRoundRect(rect, 16f, 16f, barPaint)

            canvas.drawText(item.label, cx, h - 8f, textPaint)
        }
    }
}
