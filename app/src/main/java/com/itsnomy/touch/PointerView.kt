package com.itsnomy.touch

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.view.View

internal class PointerView(context: Context) : View(context) {
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        style = Paint.Style.FILL
    }

    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.BLACK
        style = Paint.Style.STROKE
        strokeWidth = 2f
    }

    init {
        isClickable = false
        isFocusable = false
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
    }

    override fun onDraw(canvas: Canvas) {
        val arrow = Path().apply {
            moveTo(4f, 4f)
            lineTo(4f, 26f)
            lineTo(11f, 20f)
            lineTo(16f, 30f)
            lineTo(21f, 28f)
            lineTo(16f, 18f)
            lineTo(25f, 18f)
            close()
        }

        canvas.drawPath(arrow, stroke)
        canvas.drawPath(arrow, fill)
    }
}
