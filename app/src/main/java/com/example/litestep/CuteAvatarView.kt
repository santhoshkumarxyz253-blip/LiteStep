package com.example.litestep

import android.content.Context
import android.graphics.*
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
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        val cx = w / 2f

        val speed = when (avatarState) {
            State.STANDING -> 0.05f
            State.WALKING -> 0.22f
            State.TIRED -> 0.04f
        }
        phase += speed
        val bob = when (avatarState) {
            State.STANDING -> sin(phase) * 2f
            State.WALKING -> abs(sin(phase)) * -5f
            State.TIRED -> sin(phase) * 1.5f + 4f
        }
        val swing = if (avatarState == State.WALKING) sin(phase) * 14f else 0f

        canvas.save()
        canvas.translate(0f, bob)

        // Back Hair Ponytail (female style)
        if (isFemale) {
            paint.color = Color.parseColor("#1E1B18")
            canvas.drawRoundRect(cx - 26f, h * 0.22f, cx + 10f, h * 0.68f, 16f, 16f, paint)
        }

        // Legs (Dark Pants)
        paint.color = Color.parseColor("#1E293B")
        canvas.save()
        canvas.rotate(swing, cx - 8f, h * 0.68f)
        canvas.drawRoundRect(cx - 14f, h * 0.68f, cx - 3f, h * 0.90f, 6f, 6f, paint)
        canvas.restore()

        canvas.save()
        canvas.rotate(-swing, cx + 8f, h * 0.68f)
        canvas.drawRoundRect(cx + 3f, h * 0.68f, cx + 14f, h * 0.90f, 6f, 6f, paint)
        canvas.restore()

        // Torso (Blue T-Shirt)
        paint.color = Color.parseColor("#1D4ED8")
        val slouch = if (avatarState == State.TIRED) 3f else 0f
        canvas.drawRoundRect(cx - 18f, h * 0.45f + slouch, cx + 18f, h * 0.70f, 10f, 10f, paint)

        // Cute Head
        paint.color = Color.parseColor("#E0A986")
        canvas.drawCircle(cx, h * 0.28f + slouch, 24f, paint)

        // Hair Top
        paint.color = Color.parseColor("#1E1B18")
        val hairArc = RectF(cx - 25f, h * 0.28f - 25f + slouch, cx + 25f, h * 0.28f + 12f + slouch)
        canvas.drawArc(hairArc, 180f, 180f, true, paint)

        // Cute Big Eyes & Blush
        paint.color = Color.parseColor("#111827")
        if (avatarState == State.TIRED) {
            paint.strokeWidth = 3f
            canvas.drawLine(cx - 12f, h * 0.29f + slouch, cx - 5f, h * 0.30f + slouch, paint)
            canvas.drawLine(cx + 5f, h * 0.30f + slouch, cx + 12f, h * 0.29f + slouch, paint)
            paint.color = Color.parseColor("#38BDF8")
            canvas.drawCircle(cx + 22f, h * 0.24f + slouch, 3.5f, paint)
        } else {
            canvas.drawCircle(cx - 8f, h * 0.29f, 3.2f, paint)
            canvas.drawCircle(cx + 8f, h * 0.29f, 3.2f, paint)
            paint.color = Color.WHITE
            canvas.drawCircle(cx - 9f, h * 0.28f, 1.2f, paint)
            canvas.drawCircle(cx + 7f, h * 0.28f, 1.2f, paint)
        }

        // Small Bindi (female style)
        if (isFemale) {
            paint.color = Color.parseColor("#DC2626")
            canvas.drawCircle(cx, h * 0.24f + slouch, 1.8f, paint)
        }

        // Soft Blush
        paint.color = Color.argb(90, 244, 114, 182)
        canvas.drawCircle(cx - 13f, h * 0.33f + slouch, 3.5f, paint)
        canvas.drawCircle(cx + 13f, h * 0.33f + slouch, 3.5f, paint)

        canvas.restore()
        postInvalidateOnAnimation()
    }
}
