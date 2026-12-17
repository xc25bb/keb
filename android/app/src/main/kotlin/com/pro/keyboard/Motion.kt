package com.pro.keyboard

import android.animation.ObjectAnimator
import android.animation.PropertyValuesHolder
import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Outline
import android.graphics.drawable.GradientDrawable
import android.view.MotionEvent
import android.view.View
import android.view.ViewOutlineProvider
import android.view.animation.LinearInterpolator
import android.view.animation.OvershootInterpolator
import android.widget.FrameLayout

// حركات خفيفة وتفاعلية؛ تتوقف تلقائياً عند إخفاء الكيبورد أو إيقافها من الإعدادات
object Motion {
    fun enabled(context: Context) = KeyboardPrefs.flag(context, "anim")

    private fun loop(view: View, animator: ValueAnimator, reset: () -> Unit) {
        view.addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
            override fun onViewAttachedToWindow(v: View) { if (!animator.isStarted) animator.start() }
            override fun onViewDetachedFromWindow(v: View) { animator.cancel(); reset() }
        })
        if (view.isAttachedToWindow) animator.start()
    }

    fun breathe(view: View?) {
        if (view == null || !enabled(view.context)) return
        val animator = ObjectAnimator.ofFloat(view, View.ALPHA, 0.45f, 1f)
        animator.duration = 1000
        animator.repeatCount = ValueAnimator.INFINITE
        animator.repeatMode = ValueAnimator.REVERSE
        loop(view, animator) { view.alpha = 1f }
    }

    fun pulse(view: View?, to: Float = 1.06f) {
        if (view == null || !enabled(view.context)) return
        val animator = ObjectAnimator.ofPropertyValuesHolder(view,
            PropertyValuesHolder.ofFloat(View.SCALE_X, 1f, to), PropertyValuesHolder.ofFloat(View.SCALE_Y, 1f, to))
        animator.duration = 700
        animator.repeatCount = ValueAnimator.INFINITE
        animator.repeatMode = ValueAnimator.REVERSE
        loop(view, animator) { view.scaleX = 1f; view.scaleY = 1f }
    }

    // وميض يمر على الزر كل بضع ثوان
    fun shimmer(frame: FrameLayout, radius: Float) {
        val context = frame.context
        if (!enabled(context)) return
        val density = context.resources.displayMetrics.density
        val width = 44 * density
        val sweep = View(context)
        sweep.background = GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
            intArrayOf(0x00FFFFFF, 0x77FFFFFF, 0x00FFFFFF))
        sweep.translationX = -10000f
        frame.addView(sweep, FrameLayout.LayoutParams(width.toInt(), FrameLayout.LayoutParams.MATCH_PARENT))
        frame.clipToOutline = true
        frame.outlineProvider = object : ViewOutlineProvider() {
            override fun getOutline(view: View, outline: Outline) {
                outline.setRoundRect(0, 0, view.width, view.height, radius)
            }
        }
        val animator = ValueAnimator.ofFloat(0f, 1f)
        animator.duration = 3000
        animator.repeatCount = ValueAnimator.INFINITE
        animator.interpolator = LinearInterpolator()
        animator.addUpdateListener {
            val f = it.animatedFraction
            sweep.translationX = if (f < 0.35f) -width + (f / 0.35f) * (frame.width + width) else -10000f
        }
        loop(frame, animator) { sweep.translationX = -10000f }
    }

    fun spring(view: View, down: Boolean) {
        if (!enabled(view.context)) return
        if (down) {
            view.animate().scaleX(0.92f).scaleY(0.92f).setDuration(70).setInterpolator(null).start()
        } else {
            view.animate().scaleX(1f).scaleY(1f).setDuration(280).setInterpolator(OvershootInterpolator(3.5f)).start()
        }
    }

    fun touchScale(view: View) {
        view.setOnTouchListener { v, e ->
            when (e.actionMasked) {
                MotionEvent.ACTION_DOWN -> spring(v, true)
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> spring(v, false)
            }
            false
        }
    }

    fun pop(view: View) {
        if (!enabled(view.context)) return
        view.scaleX = 0.6f
        view.scaleY = 0.6f
        view.post { view.animate().scaleX(1f).scaleY(1f).setDuration(380).setInterpolator(OvershootInterpolator(3f)).start() }
    }

    fun appear(views: List<View>) {
        if (views.isEmpty() || !enabled(views[0].context)) return
        val shift = 28 * views[0].context.resources.displayMetrics.density
        views.forEachIndexed { i, v ->
            v.alpha = 0f
            v.translationY = shift
            v.animate().alpha(1f).translationY(0f).setStartDelay(i * 80L).setDuration(380).start()
        }
    }
}
