package com.custom.edgecursor

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.view.View

class CursorOverlayView(context: Context) : View(context) {
    var isCursorActive = false
    var trackerX = 0f
    var trackerY = 0f
    var cursorX = 0f
    var cursorY = 0f

    private val trackerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#802196F3")
        style = Paint.Style.FILL
    }

    private val cursorPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#FFFF3D00")
        style = Paint.Style.FILL
    }

    private val cursorBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        style = Paint.Style.STROKE
        strokeWidth = 6f
    }

    private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#552196F3")
        strokeWidth = 4f
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (!isCursorActive) return

        canvas.drawLine(trackerX, trackerY, cursorX, cursorY, linePaint)
        canvas.drawCircle(trackerX, trackerY, 55f, trackerPaint)
        canvas.drawCircle(cursorX, cursorY, 24f, cursorPaint)
        canvas.drawCircle(cursorX, cursorY, 24f, cursorBorderPaint)
    }
}