package com.tva.assistant.core.overlay

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.view.View
import android.view.animation.AccelerateDecelerateInterpolator

class GlowingBordersOverlay(context: Context) : View(context) {

    private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 14f
    }

    private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 28f
    }

    private val rectF = RectF()
    private var currentColor = Color.parseColor("#3B82F6")
    private var pulseAnimator: ValueAnimator? = null
    private var currentAlpha = 255

    init {
        setLayerType(LAYER_TYPE_HARDWARE, null)
    }

    fun setBorderColor(colorName: String) {
        pulseAnimator?.cancel()
        currentAlpha = 255

        when (colorName.uppercase()) {
            "BLUE" -> {
                currentColor = Color.parseColor("#3B82F6")
            }
            "PULSING_BLUE" -> {
                currentColor = Color.parseColor("#3B82F6")
                startPulsingAnimation()
            }
            "AMBER" -> {
                currentColor = Color.parseColor("#F59E0B")
            }
            "ORANGE" -> {
                currentColor = Color.parseColor("#F97316")
            }
            "GREEN" -> {
                currentColor = Color.parseColor("#22C55E")
            }
            "RED" -> {
                currentColor = Color.parseColor("#EF4444")
            }
            else -> {
                currentColor = Color.parseColor("#3B82F6")
            }
        }
        invalidate()
    }

    private fun startPulsingAnimation() {
        pulseAnimator = ValueAnimator.ofInt(80, 255).apply {
            duration = 800
            repeatMode = ValueAnimator.REVERSE
            repeatCount = ValueAnimator.INFINITE
            interpolator = AccelerateDecelerateInterpolator()
            addUpdateListener { anim ->
                currentAlpha = anim.animatedValue as Int
                invalidate()
            }
            start()
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        val padding = 14f
        rectF.set(padding, padding, width - padding, height - padding)
        val cornerRadius = 40f

        // Draw outer diffused glow
        glowPaint.color = currentColor
        glowPaint.alpha = (currentAlpha * 0.35f).toInt()
        canvas.drawRoundRect(rectF, cornerRadius, cornerRadius, glowPaint)

        // Draw crisp inner border
        borderPaint.color = currentColor
        borderPaint.alpha = currentAlpha
        canvas.drawRoundRect(rectF, cornerRadius, cornerRadius, borderPaint)
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        pulseAnimator?.cancel()
    }
}
