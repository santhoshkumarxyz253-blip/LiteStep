package com.example.litestep

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View
import kotlin.math.abs
import kotlin.math.sin

class CuteAvatarView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null
) : View(context, attrs) {

    enum class State { STANDING, WALKING, TIRED }

    var avatarState: State = State.STANDING
        set(value) {
            field = value
            invalidate()
        }

    var isFemale: Boolean = false
        set(value) {
            field = value
            invalidate()
        }

    private var phase = 0f

    private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }

    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }

    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    private val bgFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#0F172A")
        style = Paint.Style.FILL
    }

    private val sweatPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#38BDF8")
        style = Paint.Style.FILL
    }

    private val mouthRect = RectF()
    private val hairPath = Path()

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return

        val neonColor = if (isFemale) {
            Color.parseColor("#F472B6") // Pink for Woman
        } else {
            Color.parseColor("#38BDF8") // Blue for Man
        }

        val speed = when (avatarState) {
            State.STANDING -> 0.04f
            State.WALKING -> 0.20f
            State.TIRED -> 0.03f
        }
        phase += speed

        val scale = minOf(w / 90f, h / 115f)
        val cx = w * 0.5f

        val bob = when (avatarState) {
            State.STANDING -> sin(phase) * 1.5f * scale
            State.WALKING -> -abs(sin(phase)) * 5.5f * scale
            State.TIRED -> sin(phase) * 1.2f * scale + 4f * scale
        }
        val swing = if (avatarState == State.WALKING) sin(phase) * 16f else 0f
        val slouch = if (avatarState == State.TIRED) 6f * scale else 0f

        val strokeW = (4.2f * scale).coerceIn(3f, 7f)
        strokePaint.color = neonColor
        strokePaint.strokeWidth = strokeW
        fillPaint.color = neonColor

        glowPaint.color = Color.argb(
            65,
            Color.red(neonColor),
            Color.green(neonColor),
            Color.blue(neonColor)
        )
        glowPaint.strokeWidth = strokeW * 2.4f

        canvas.save()
        canvas.translate(0f, bob)

        val headRadius = 14f * scale
        val headY = h * 0.23f + slouch
        val shoulderY = headY + headRadius + 10f * scale
        val hipY = h * 0.61f + slouch * 0.4f
        val shoulderHalfW = 16f * scale
        val legLen = h * 0.27f

        // Optional feminine ponytail outline
        if (isFemale) {
            hairPath.reset()
            hairPath.moveTo(cx + headRadius * 0.8f, headY - headRadius * 0.45f)
            hairPath.quadTo(
                cx + headRadius * 1.95f,
                headY - headRadius * 1.15f,
                cx + headRadius * 1.65f,
                headY + headRadius * 0.65f
            )
            drawNeonPath(canvas, hairPath)
        }

        // Spine & shoulders
        drawNeonLine(canvas, cx, headY + headRadius, cx, hipY)
        drawNeonLine(canvas, cx - shoulderHalfW, shoulderY, cx + shoulderHalfW, shoulderY)

        // Arms (opposite swing while walking, drooped when tired)
        val armSwing = when (avatarState) {
            State.STANDING -> 5f
            State.WALKING -> -swing * 0.85f
            State.TIRED -> 24f
        }
        val armLen = h * 0.20f
        for (dir in floatArrayOf(-1f, 1f)) {
            canvas.save()
            canvas.rotate(armSwing * dir, cx + dir * shoulderHalfW, shoulderY)
            drawNeonLine(
                canvas,
                cx + dir * shoulderHalfW,
                shoulderY,
                cx + dir * (shoulderHalfW + 4f * scale),
                shoulderY + armLen
            )
            canvas.restore()
        }

        // Legs (stride while walking)
        for (dir in floatArrayOf(-1f, 1f)) {
            canvas.save()
            canvas.rotate(swing * dir, cx, hipY)
            drawNeonLine(
                canvas,
                cx,
                hipY,
                cx + dir * 10f * scale,
                hipY + legLen
            )
            canvas.restore()
        }

        // Skull outline (dark interior so spine doesn't cut through face)
        canvas.drawCircle(cx, headY, headRadius, bgFillPaint)
        drawNeonCircle(canvas, cx, headY, headRadius)

        // Eyes + mouth/tired cues
        val eyeOffsetX = headRadius * 0.36f
        val eyeY = headY - headRadius * 0.12f

        if (avatarState == State.TIRED) {
            val prevW = strokePaint.strokeWidth
            strokePaint.strokeWidth = (strokeW * 0.65f).coerceAtLeast(2f)
            val xR = headRadius * 0.18f
            canvas.drawLine(cx - eyeOffsetX - xR, eyeY - xR, cx - eyeOffsetX + xR, eyeY + xR, strokePaint)
            canvas.drawLine(cx - eyeOffsetX + xR, eyeY - xR, cx - eyeOffsetX - xR, eyeY + xR, strokePaint)
            canvas.drawLine(cx + eyeOffsetX - xR, eyeY - xR, cx + eyeOffsetX + xR, eyeY + xR, strokePaint)
            canvas.drawLine(cx + eyeOffsetX + xR, eyeY - xR, cx + eyeOffsetX - xR, eyeY + xR, strokePaint)
            strokePaint.strokeWidth = prevW

            // Sweat drop for goal-reached / tired state
            val dropOffset = sin(phase * 1.4f) * 2.5f * scale
            canvas.drawCircle(
                cx + headRadius * 1.25f,
                headY - headRadius * 0.15f + dropOffset,
                headRadius * 0.22f,
                sweatPaint
            )
        } else {
            val eyeR = (headRadius * 0.15f).coerceAtLeast(2f)
            canvas.drawCircle(cx - eyeOffsetX, eyeY, eyeR, fillPaint)
            canvas.drawCircle(cx + eyeOffsetX, eyeY, eyeR, fillPaint)

            // Smile: gentle in STANDING, wider/energetic in WALKING
            val prevW = strokePaint.strokeWidth
            strokePaint.strokeWidth = (strokeW * 0.62f).coerceAtLeast(2f)
            val smileHalfW = if (avatarState == State.WALKING) headRadius * 0.44f else headRadius * 0.30f
            val smileDepth = if (avatarState == State.WALKING) headRadius * 0.30f else headRadius * 0.20f
            val smileTop = headY + headRadius * 0.12f
            mouthRect.set(
                cx - smileHalfW,
                smileTop - smileDepth,
                cx + smileHalfW,
                smileTop + smileDepth
            )
            canvas.drawArc(mouthRect, 18f, 144f, false, strokePaint)
            strokePaint.strokeWidth = prevW
        }

        canvas.restore()
        postInvalidateOnAnimation()
    }

    private fun drawNeonLine(canvas: Canvas, x1: Float, y1: Float, x2: Float, y2: Float) {
        canvas.drawLine(x1, y1, x2, y2, glowPaint)
        canvas.drawLine(x1, y1, x2, y2, strokePaint)
    }

    private fun drawNeonCircle(canvas: Canvas, cx: Float, cy: Float, r: Float) {
        canvas.drawCircle(cx, cy, r, glowPaint)
        canvas.drawCircle(cx, cy, r, strokePaint)
    }

    private fun drawNeonPath(canvas: Canvas, path: Path) {
        canvas.drawPath(path, glowPaint)
        canvas.drawPath(path, strokePaint)
    }
}
