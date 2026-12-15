package com.pro.keyboard

import android.content.Context
import android.view.MotionEvent
import android.view.ViewConfiguration
import android.widget.ScrollView

// ScrollView عمودي يلتقط السحب الأفقي للتنقل بين الأقسام
class SwipeScrollView(context: Context, private val onSwipe: (Int) -> Unit) : ScrollView(context) {
    private val slop = ViewConfiguration.get(context).scaledTouchSlop * 2
    private val distance = context.resources.displayMetrics.density * 70
    private var downX = 0f
    private var downY = 0f
    private var swiping = false

    override fun onInterceptTouchEvent(e: MotionEvent): Boolean {
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> { downX = e.x; downY = e.y; swiping = false }
            MotionEvent.ACTION_MOVE -> {
                val dx = e.x - downX
                val dy = e.y - downY
                if (Math.abs(dx) > slop && Math.abs(dx) > Math.abs(dy) * 1.6f) swiping = true
            }
        }
        return swiping || super.onInterceptTouchEvent(e)
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        if (swiping) {
            if (e.actionMasked == MotionEvent.ACTION_UP) {
                val dx = e.x - downX
                swiping = false
                if (Math.abs(dx) > distance) onSwipe(if (dx < 0) 1 else -1)
            } else if (e.actionMasked == MotionEvent.ACTION_CANCEL) {
                swiping = false
            }
            return true
        }
        return super.onTouchEvent(e)
    }
}
