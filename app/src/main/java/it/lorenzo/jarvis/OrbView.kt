package it.lorenzo.jarvis

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.util.AttributeSet
import android.view.View
import android.view.animation.LinearInterpolator

class OrbView(c: Context, a: AttributeSet?) : View(c, a) {
    private val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; color = 0xFF36D1FF.toInt() }
    private val core = Paint(Paint.ANTI_ALIAS_FLAG)
    private var rot = 0f
    private val anim = ValueAnimator.ofFloat(0f, 360f).apply {
        duration = 12000
        repeatCount = ValueAnimator.INFINITE
        interpolator = LinearInterpolator()
        addUpdateListener { rot = it.animatedValue as Float; invalidate() }
    }

    override fun onAttachedToWindow() { super.onAttachedToWindow(); anim.start() }
    override fun onDetachedFromWindow() { anim.cancel(); super.onDetachedFromWindow() }

    override fun onDraw(cv: Canvas) {
        val cx = width / 2f
        val cy = height / 2f
        val r = minOf(cx, cy)
        ring.strokeWidth = 2f; ring.alpha = 100
        cv.drawCircle(cx, cy, r - 2f, ring)
        ring.strokeWidth = r * 0.045f; ring.alpha = 230
        val big = RectF(cx - r * 0.78f, cy - r * 0.78f, cx + r * 0.78f, cy + r * 0.78f)
        cv.drawArc(big, rot, 100f, false, ring)
        cv.drawArc(big, rot + 140f, 50f, false, ring)
        cv.drawArc(big, rot + 230f, 90f, false, ring)
        ring.strokeWidth = 3f; ring.alpha = 160
        val small = RectF(cx - r * 0.6f, cy - r * 0.6f, cx + r * 0.6f, cy + r * 0.6f)
        cv.drawArc(small, -rot * 1.5f, 200f, false, ring)
        core.shader = RadialGradient(
            cx - r * 0.1f, cy - r * 0.15f, r * 0.45f,
            intArrayOf(0xFFBDF0FF.toInt(), 0xFF36D1FF.toInt(), 0xFF0A4A66.toInt(), 0xFF05090F.toInt()),
            floatArrayOf(0f, 0.35f, 0.75f, 1f), Shader.TileMode.CLAMP
        )
        cv.drawCircle(cx, cy, r * 0.42f, core)
    }
}
