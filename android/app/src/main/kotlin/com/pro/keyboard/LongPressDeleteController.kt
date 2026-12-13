package com.pro.keyboard

import android.os.Handler
import android.os.Looper
import android.view.MotionEvent
import android.view.View

class LongPressDeleteController(
    private val onSingleDelete: () -> Unit,
    private val onFeedback: () -> Unit
) {
    private val handler = Handler(Looper.getMainLooper())
    private var isDeleting = false
    private var currentDelay = 120L

    private val repeatTask = object : Runnable {
        override fun run() {
            if (!isDeleting) return
            onSingleDelete()
            onFeedback()
            currentDelay = (currentDelay - 12L).coerceAtLeast(30L)
            handler.postDelayed(this, currentDelay)
        }
    }

    fun attach(view: View) {
        view.setOnTouchListener { v, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    v.isPressed = true
                    isDeleting = true
                    currentDelay = 130L
                    onSingleDelete()
                    onFeedback()
                    handler.removeCallbacks(repeatTask)
                    handler.postDelayed(repeatTask, 360L)
                    true
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    v.isPressed = false
                    isDeleting = false
                    handler.removeCallbacks(repeatTask)
                    true
                }
                else -> false
            }
        }
    }

    fun release() {
        isDeleting = false
        handler.removeCallbacks(repeatTask)
    }
}
