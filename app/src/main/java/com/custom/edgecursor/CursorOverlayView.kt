package com.custom.edgecursor

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.view.View

class CursorOverlayView(context: Context) : View(context) {
    enum class Mode { CLICK, LONG_PRESS, PAGE_FLIP }

    var isCursorActive = false
    var mode = Mode.CLICK
    var trackerX = 0f; var trackerY = 0f; var cursorX = 0f; var cursorY = 0f
    var pageDirection = 0

    private val trackerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#664FC3F7") }
    private val clickPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FF29B6F6") }
    private val longPressPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FF9575CD") }
    private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; style = Paint.Style.STROKE; strokeWidth = 5f }
    private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#444FC3F7"); strokeWidth = 4f }
    private val pageBadgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#88263238") }
    private val pageArrowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FFFFCA28"); style = Paint.Style.FILL }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (!isCursorActive) return
        if (mode == Mode.PAGE_FLIP) {
            if (pageDirection == 0) return
            val cx = width / 2f; val cy = height / 2f
            canvas.drawCircle(cx, cy, 68f, pageBadgePaint)
            val arrow = Path().apply {
                val dir = if (pageDirection == 1) -1f else 1f
                moveTo(cx, cy + dir * 30f); lineTo(cx - 26f, cy - dir * 16f); lineTo(cx + 26f, cy - dir * 16f); close()
            }
            canvas.drawPath(arrow, pageArrowPaint)
            return
        }
        canvas.drawLine(trackerX, trackerY, cursorX, cursorY, linePaint)
        canvas.drawCircle(trackerX, trackerY, 52f, trackerPaint)
        val (paint, radius) = if (mode == Mode.LONG_PRESS) longPressPaint to 30f else clickPaint to 24f
        canvas.drawCircle(cursorX, cursorY, radius, paint)
        canvas.drawCircle(cursorX, cursorY, radius, borderPaint)
    }
}