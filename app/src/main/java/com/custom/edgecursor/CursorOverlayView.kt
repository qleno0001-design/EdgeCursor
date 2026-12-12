package com.custom.edgecursor

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.view.View

class CursorOverlayView(context: Context) : View(context) {
    enum class Mode { CLICK, LONG_PRESS, SCROLL }

    var isCursorActive = false
    var mode = Mode.CLICK
    var trackerX = 0f
    var trackerY = 0f
    var cursorX = 0f
    var cursorY = 0f
    var scrollDirection = 0 // -1: Up, 1: Down, 0: Neutral

    private val trackerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#664FC3F7") }
    private val clickPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FF29B6F6") }     // Xanh dương dịu
    private val longPressPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FF9575CD") } // Tím oải hương dịu
    private val scrollPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FF26A69A") }    // Xanh ngọc dịu
    private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; style = Paint.Style.STROKE; strokeWidth = 5f }
    private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#444FC3F7"); strokeWidth = 4f }
    private val arrowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FF26A69A"); style = Paint.Style.FILL }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (!isCursorActive) return

        canvas.drawLine(trackerX, trackerY, cursorX, cursorY, linePaint)
        canvas.drawCircle(trackerX, trackerY, 52f, trackerPaint)

        val (paint, radius) = when (mode) {
            Mode.CLICK -> clickPaint to 24f
            Mode.LONG_PRESS -> longPressPaint to 30f
            Mode.SCROLL -> scrollPaint to 26f
        }
        canvas.drawCircle(cursorX, cursorY, radius, paint)
        canvas.drawCircle(cursorX, cursorY, radius, borderPaint)

        // Vẽ mũi tên chỉ hướng cuộn trực quan khi ở chế độ Scroll
        if (mode == Mode.SCROLL && scrollDirection != 0) {
            val arrowPath = Path()
            val dir = scrollDirection.toFloat()
            val tipY = cursorY + dir * 56f
            val baseY = cursorY + dir * 36f
            arrowPath.moveTo(cursorX, tipY)
            arrowPath.lineTo(cursorX - 15f, baseY)
            arrowPath.lineTo(cursorX + 15f, baseY)
            arrowPath.close()
            canvas.drawPath(arrowPath, arrowPaint)
        }
    }
}