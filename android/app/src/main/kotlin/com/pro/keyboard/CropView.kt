package com.pro.keyboard

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import android.view.View

// معاينة قص صورة الخلفية: سحب للتحريك وإصبعين للتكبير
class CropView(context: Context, private val image: Bitmap) : View(context) {

    private val matrixImage = Matrix()
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private var scale = 1f
    private var minScale = 1f
    private var offsetX = 0f
    private var offsetY = 0f
    private var lastX = 0f
    private var lastY = 0f
    private var pointer = -1

    private val zoom = ScaleGestureDetector(context,
        object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
            override fun onScale(detector: ScaleGestureDetector): Boolean {
                val next = (scale * detector.scaleFactor).coerceIn(minScale, minScale * 5)
                val change = next / scale
                offsetX = detector.focusX - (detector.focusX - offsetX) * change
                offsetY = detector.focusY - (detector.focusY - offsetY) * change
                scale = next
                clamp()
                return true
            }
        })

    override fun onSizeChanged(w: Int, h: Int, oldW: Int, oldH: Int) {
        minScale = maxOf(w.toFloat() / image.width, h.toFloat() / image.height)
        scale = minScale
        offsetX = (w - image.width * scale) / 2
        offsetY = (h - image.height * scale) / 2
        clamp()
    }

    private fun clamp() {
        offsetX = offsetX.coerceIn(minOf(0f, width - image.width * scale), 0f)
        offsetY = offsetY.coerceIn(minOf(0f, height - image.height * scale), 0f)
        matrixImage.setScale(scale, scale)
        matrixImage.postTranslate(offsetX, offsetY)
        invalidate()
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        parent.requestDisallowInterceptTouchEvent(true)
        zoom.onTouchEvent(event)
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                pointer = event.getPointerId(0)
                lastX = event.x
                lastY = event.y
            }
            MotionEvent.ACTION_MOVE -> {
                val index = event.findPointerIndex(pointer)
                if (index >= 0) {
                    if (!zoom.isInProgress) {
                        offsetX += event.getX(index) - lastX
                        offsetY += event.getY(index) - lastY
                        clamp()
                    }
                    lastX = event.getX(index)
                    lastY = event.getY(index)
                }
            }
            MotionEvent.ACTION_POINTER_UP -> if (event.getPointerId(event.actionIndex) == pointer) {
                val other = if (event.actionIndex == 0) 1 else 0
                pointer = event.getPointerId(other)
                lastX = event.getX(other)
                lastY = event.getY(other)
            }
        }
        return true
    }

    override fun onDraw(canvas: Canvas) {
        canvas.drawBitmap(image, matrixImage, paint)
        // أزرار شفافة حتى يظهر شكل الكيبورد فوق الصورة
        val keys = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(70, 255, 255, 255) }
        val rowHeight = height / 5f
        listOf(10, 10, 10, 6).forEachIndexed { row, count ->
            val keyWidth = width / count.toFloat()
            val top = rowHeight * (row + 1)
            for (i in 0 until count) {
                canvas.drawRoundRect(RectF(i * keyWidth + 4, top + 5, (i + 1) * keyWidth - 4,
                    top + rowHeight - 5), 16f, 16f, keys)
            }
        }
    }

    fun result(): Bitmap {
        val output = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        Canvas(output).drawBitmap(image, matrixImage, paint)
        return output
    }
}
