package com.example.apppruebacuatro

import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.View

class OverlayView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null
) : View(context, attrs) {

    var rectLeft = 0f
    var rectTop = 0f
    var rectRight = 0f
    var rectBottom = 0f
    var isCircle = false

    private val overlayPaint = Paint().apply {
        color = Color.parseColor("#80000000")
    }

    private val clearPaint = Paint().apply {
        xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR)
    }

    private val borderPaint = Paint().apply {
        color = Color.WHITE
        style = Paint.Style.STROKE
        strokeWidth = 4f
    }

    init {
        setLayerType(LAYER_TYPE_SOFTWARE, null)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), overlayPaint)

        if (isCircle) {
            val ovalRect = RectF(rectLeft, rectTop, rectRight, rectBottom)
            canvas.drawOval(ovalRect, clearPaint)
            canvas.drawOval(ovalRect, borderPaint)
        } else {
            canvas.drawRect(rectLeft, rectTop, rectRight, rectBottom, clearPaint)
            canvas.drawRect(rectLeft, rectTop, rectRight, rectBottom, borderPaint)
        }
    }
}