package com.example.litestep

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.util.AttributeSet
import android.view.View
import java.util.Locale

class StepTrendView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null
) : View(context, attrs) {

    data class Point(val label: String, val steps: Int)

    private var points: List<Point> = emptyList()

    private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 6f
        strokeCap = Paint.Cap.ROUND
    }

    private val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        style = Paint.Style.FILL
    }

    private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#E6FFFFFF")
        textSize = 32f
        textAlign = Paint.Align.CENTER
    }

    private val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = 36f
        isFakeBoldText = true
        textAlign = Paint.Align.CENTER
    }

    fun setData(data: List<Point>) {
        points = data
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (points.isEmpty()) return

        val w = width.toFloat()
        val h = height.toFloat()
        val padX = 56f
        val lineY = h * 0.56f

        linePaint.shader = LinearGradient(
            padX, lineY, w - padX, lineY,
            Color.parseColor("#FDE047"),
            Color.parseColor("#38BDF8"),
            Shader.TileMode.CLAMP
        )

        if (points.size == 1) {
            val p = points[0]
            canvas.drawText(p.label, w * 0.5f, 34f, labelPaint)
            canvas.drawCircle(w * 0.5f, lineY, 10f, dotPaint)
            canvas.drawText(String.format(Locale.getDefault(), "%,d", p.steps), w * 0.5f, h - 10f, valuePaint)
            return
        }

        val stepX = (w - padX * 2f) / (points.size - 1)
        val coords = points.mapIndexed { i, p ->
            val x = padX + i * stepX
            canvas.drawText(p.label, x, 34f, labelPaint)
            canvas.drawText(String.format(Locale.getDefault(), "%,d", p.steps), x, h - 10f, valuePaint)
            Pair(x, lineY)
        }

        for (i in 0 until coords.size - 1) {
            val (x1, y1) = coords[i]
            val (x2, y2) = coords[i + 1]
            canvas.drawLine(x1, y1, x2, y2, linePaint)
        }
        coords.forEach { (x, y) -> canvas.drawCircle(x, y, 10f, dotPaint) }
    }
}
