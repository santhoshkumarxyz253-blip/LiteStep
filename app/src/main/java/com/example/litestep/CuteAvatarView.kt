package com.example.litestep

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.util.AttributeSet
import android.view.View
import kotlin.math.abs
import kotlin.math.cos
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

    private val bonePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.StrokeCap.ROUND
        strokeJoin = Paint.Join.ROUND
    }

    private val jointPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    private val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    private val headFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#0F172A")
        style = Paint.Style.FILL
    }

    private val sweatPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#38BDF8")
        style = Paint.Style.FILL
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return

        val themeColor = if (isFemale) {
            Color.parseColor("#F472B6") // Pink for Woman
        } else {
            Color.parseColor("#38BDF8") // Blue for Man
        }
        val jointColor = if (isFemale) {
            Color.parseColor("#FBCFE8")
        } else {
            Color.parseColor("#BAE6FD")
        }

        val strokeW = (minOf(w, h) * 0.065f).coerceIn(3.5f, 8f)
        bonePaint.color = themeColor
        bonePaint.strokeWidth = strokeW
        jointPaint.color = jointColor
        accentPaint.color = themeColor

        val speed = when (avatarState) {
            State.STANDING -> 0.04f
            State.WALKING -> 0.18f
            State.TIRED -> 0.03f
        }
        phase += speed

        val cx = w * 0.5f
        val bob = when (avatarState) {
            State.STANDING -> sin(phase) * (h * 0.012f)
            State.WALKING -> -abs(sin(phase)) * (h * 0.045f)
            State.TIRED -> sin(phase) * (h * 0.01f) + (h * 0.035f)
        }

        val hipY = h * 0.58f + bob
        val leanX = when (avatarState) {
            State.STANDING -> 0f
            State.WALKING -> w * 0.035f
            State.TIRED -> w * 0.11f
        }
        val shoulderX = cx + leanX
        val shoulderY = when (avatarState) {
            State.STANDING -> h * 0.33f + bob
            State.WALKING -> h * 0.32f + bob
            State.TIRED -> h * 0.42f + bob
        }

        val headRadius = (minOf(w, h) * 0.13f).coerceIn(10f, 22f)
        val headX = shoulderX + leanX * 0.7f
        val headY = shoulderY - headRadius - (h * 0.03f)

        // Optional feminine skeleton accents (ponytail arc + subtle hip/pelvis flare)
        if (isFemale) {
            val ponytailPath = Path().apply {
                moveTo(headX - headRadius * 0.75f, headY - headRadius * 0.25f)
                quadTo(
                    headX - headRadius * 2.0f,
                    headY + headRadius * 0.4f,
                    headX - headRadius * 1.45f,
                    headY + headRadius * 1.85f
                )
            }
            bonePaint.strokeWidth = strokeW * 0.72f
            canvas.drawPath(ponytailPath, bonePaint)
            bonePaint.strokeWidth = strokeW
        }

        // Spine & ribcage frame
        canvas.drawLine(cx, hipY, shoulderX, shoulderY, bonePaint)
        val ribHalfW = w * 0.15f
        val ribY1 = shoulderY + (hipY - shoulderY) * 0.32f
        val ribY2 = shoulderY + (hipY - shoulderY) * 0.62f
        canvas.drawLine(shoulderX - ribHalfW, ribY1, shoulderX + ribHalfW, ribY1, bonePaint)
        canvas.drawLine(cx - ribHalfW * 0.78f, ribY2, cx + ribHalfW * 0.78f, ribY2, bonePaint)

        // Pelvis / hip bar
        val pelvisHalfW = if (isFemale) w * 0.15f else w * 0.11f
        canvas.drawLine(cx - pelvisHalfW, hipY, cx + pelvisHalfW, hipY, bonePaint)

        // Leg kinematics
        val strideAngle = when (avatarState) {
            State.STANDING -> 0.06f
            State.WALKING -> sin(phase) * 0.62f
            State.TIRED -> 0.16f
        }
        val kneeBendL = when (avatarState) {
            State.STANDING -> 0.08f
            State.WALKING -> maxOf(0f, -cos(phase)) * 0.75f
            State.TIRED -> 0.22f
        }
        val kneeBendR = when (avatarState) {
            State.STANDING -> 0.08f
            State.WALKING -> maxOf(0f, cos(phase)) * 0.75f
            State.TIRED -> 0.26f
        }

        val thighLen = h * 0.18f
        val shinLen = h * 0.18f
        drawLimb(canvas, cx - pelvisHalfW * 0.55f, hipY, strideAngle, kneeBendL, thighLen, shinLen, strokeW * 0.5f)
        drawLimb(canvas, cx + pelvisHalfW * 0.55f, hipY, -strideAngle, kneeBendR, thighLen, shinLen, strokeW * 0.5f)

        // Arm kinematics (opposite swing to legs when walking; drooped when tired)
        val armAngleL = when (avatarState) {
            State.STANDING -> 0.12f
            State.WALKING -> -strideAngle * 0.85f
            State.TIRED -> 0.55f
        }
        val armAngleR = when (avatarState) {
            State.STANDING -> -0.12f
            State.WALKING -> strideAngle * 0.85f
            State.TIRED -> 0.65f
        }
        val elbowBend = when (avatarState) {
            State.STANDING -> 0.15f
            State.WALKING -> 0.45f
            State.TIRED -> 0.35f
        }

        val upperArmLen = h * 0.14f
        val forearmLen = h * 0.13f
        drawLimb(canvas, shoulderX - ribHalfW * 0.85f, shoulderY + 2f, armAngleL, elbowBend, upperArmLen, forearmLen, strokeW * 0.42f)
        drawLimb(canvas, shoulderX + ribHalfW * 0.85f, shoulderY + 2f, -armAngleR, elbowBend, upperArmLen, forearmLen, strokeW * 0.42f)

        // Skull outline + face cues
        canvas.drawCircle(headX, headY, headRadius, headFillPaint)
        canvas.drawCircle(headX, headY, headRadius, bonePaint)

        val eyeOffsetX = headRadius * 0.36f
        val eyeY = headY - headRadius * 0.05f
        if (avatarState == State.TIRED) {
            val prevWidth = bonePaint.strokeWidth
            bonePaint.strokeWidth = (strokeW * 0.45f).coerceAtLeast(2f)
            canvas.drawLine(headX - eyeOffsetX - 3f, eyeY, headX - eyeOffsetX + 3f, eyeY + 2f, bonePaint)
            canvas.drawLine(headX + eyeOffsetX - 3f, eyeY + 2f, headX + eyeOffsetX + 3f, eyeY, bonePaint)
            bonePaint.strokeWidth = prevWidth

            // Sweat drop for goal-reached / tired state
            canvas.drawCircle(headX + headRadius * 1.15f, headY - headRadius * 0.15f, headRadius * 0.22f, sweatPaint)
        } else {
            val eyeR = (headRadius * 0.16f).coerceAtLeast(2f)
            canvas.drawCircle(headX - eyeOffsetX, eyeY, eyeR, accentPaint)
            canvas.drawCircle(headX + eyeOffsetX, eyeY, eyeR, accentPaint)
        }

        // Neck joint
        canvas.drawCircle(shoulderX, shoulderY, strokeW * 0.55f, jointPaint)

        postInvalidateOnAnimation()
    }

    private fun drawLimb(
        canvas: Canvas,
        startX: Float,
        startY: Float,
        angleRad: Float,
        bendRad: Float,
        seg1: Float,
        seg2: Float,
        jointRadius: Float
    ) {
        val midX = startX + sin(angleRad) * seg1
        val midY = startY + cos(angleRad) * seg1

        val totalAngle = angleRad + bendRad
        val endX = midX + sin(totalAngle) * seg2
        val endY = midY + cos(totalAngle) * seg2

        canvas.drawLine(startX, startY, midX, midY, bonePaint)
        canvas.drawLine(midX, midY, endX, endY, bonePaint)

        canvas.drawCircle(startX, startY, jointRadius, jointPaint)
        canvas.drawCircle(midX, midY, jointRadius * 0.9f, jointPaint)
        canvas.drawCircle(endX, endY, jointRadius * 0.75f, jointPaint)
    }
}
