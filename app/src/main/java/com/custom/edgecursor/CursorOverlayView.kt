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
    var scrollDirection = 0 // 0: None, 1: Up, 2: Down, 3: Left, 4: Right

    private val trackerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#664FC3F7") }
    private val clickPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FF29B6F6") }
    private val longPressPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FF9575CD") }
    private val scrollPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FFFFCA28") }
    private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; style = Paint.Style.STROKE; strokeWidth = 5f }
    private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#444FC3F7"); strokeWidth = 4f }
    private val arrowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FFFFCA28"); style = Paint.Style.FILL }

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

        if (mode == Mode.SCROLL && scrollDirection in 1..4) {
            val arrowPath = Path()
            when (scrollDirection) {
                1 -> { // Up
                    arrowPath.moveTo(cursorX, cursorY - 56f)
                    arrowPath.lineTo(cursorX - 15f, cursorY - 36f)
                    arrowPath.lineTo(cursorX + 15f, cursorY - 36f)
                }
                2 -> { // Down
                    arrowPath.moveTo(cursorX, cursorY + 56f)
                    arrowPath.lineTo(cursorX - 15f, cursorY + 36f)
                    arrowPath.lineTo(cursorX + 15f, cursorY + 36f)
                }
                3 -> { // Left
                    arrowPath.moveTo(cursorX - 56f, cursorY)
                    arrowPath.lineTo(cursorX - 36f, cursorY - 15f)
                    arrowPath.lineTo(cursorX - 36f, cursorY + 15f)
                }
                4 -> { // Right
                    arrowPath.moveTo(cursorX + 56f, cursorY)
                    arrowPath.lineTo(cursorX + 36f, cursorY - 15f)
                    arrowPath.lineTo(cursorX + 36f, cursorY + 15f)
                }
            }
            arrowPath.close()
            canvas.drawPath(arrowPath, arrowPaint)
        }
    }
}