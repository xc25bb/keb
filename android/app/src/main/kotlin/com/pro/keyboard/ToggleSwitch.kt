package com.pro.keyboard

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.view.View

// مفتاح تشغيل وإيقاف ناعم بلون ذهبي
class ToggleSwitch(context: Context, checked: Boolean, private val onChange: (Boolean) -> Unit) : View(context) {
    private var on = checked
    private var progress = if (checked) 1f else 0f
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val density = context.resources.displayMetrics.density

    init {
        setOnClickListener {
            on = !on
            ValueAnimator.ofFloat(progress, if (on) 1f else 0f).apply {
                duration = 180
                addUpdateListener { progress = it.animatedValue as Float; invalidate() }
                start()
            }
            onChange(on)
        }
    }

    override fun onMeasure(widthSpec: Int, heightSpec: Int) {
        setMeasuredDimension((48 * density).toInt(), (28 * density).toInt())
    }

    private fun mix(a: Int, b: Int, t: Float): Int = Color.rgb(
        (Color.red(a) + (Color.red(b) - Color.red(a)) * t).toInt(),
        (Color.green(a) + (Color.green(b) - Color.green(a)) * t).toInt(),
        (Color.blue(a) + (Color.blue(b) - Color.blue(a)) * t).toInt())

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        paint.color = mix(Color.parseColor("#CDD3DB"), Color.parseColor("#D4A017"), progress)
        canvas.drawRoundRect(0f, 0f, w, h, h / 2, h / 2, paint)
        val pad = 3 * density
        val d = h - pad * 2
        val x = pad + progress * (w - pad * 2 - d)
        paint.color = Color.argb(40, 0, 0, 0)
        canvas.drawCircle(x + d / 2, h / 2 + density, d / 2, paint)
        paint.color = Color.WHITE
        canvas.drawCircle(x + d / 2, h / 2, d / 2, paint)
    }
}
