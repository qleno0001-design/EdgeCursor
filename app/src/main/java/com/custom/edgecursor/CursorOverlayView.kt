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

    private val density = resources.displayMetrics.density
    private fun dp(v: Float): Float = v * density

    private val champagneGold = Color.parseColor("#E2B857")
    private val amethystAccent = Color.parseColor("#B39DDB")
    private val obsidianGlass = Color.parseColor("#CC0F172A")
    private val platinumWhite = Color.parseColor("#F8FAFC")

    // Zero-allocation Paints: khởi tạo 1 lần duy nhất để khóa cứng 120fps
    private val anchorPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#88E2B857"); style = Paint.Style.FILL
    }
    private val tetherPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE; strokeWidth = dp(1.2f); strokeCap = Paint.Cap.ROUND
    }
    private val cursorGlass = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = obsidianGlass; style = Paint.Style.FILL
    }
    private val cursorRim = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE; strokeWidth = dp(1.5f)
    }
    private val cursorCore = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    private val pageBadgeFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#D90F172A"); style = Paint.Style.FILL
    }
    private val pageBadgeRim = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = champagneGold; style = Paint.Style.STROKE; strokeWidth = dp(1.5f)
    }
    private val pageArrowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = platinumWhite; style = Paint.Style.FILL
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (!isCursorActive) return

        if (mode == Mode.PAGE_FLIP) {
            if (pageDirection == 0) return
            val cx = width / 2f; val cy = height / 2f
            val badgeR = dp(26f)
            canvas.drawCircle(cx, cy, badgeR, pageBadgeFill)
            canvas.drawCircle(cx, cy, badgeR, pageBadgeRim)

            val arrow = Path().apply {
                val dir = if (pageDirection == 1) -1f else 1f
                moveTo(cx, cy + dir * dp(10f))
                lineTo(cx - dp(8.5f), cy - dir * dp(5.5f))
                lineTo(cx + dp(8.5f), cy - dir * dp(5.5f))
                close()
            }
            canvas.drawPath(arrow, pageArrowPaint)
            return
        }

        val isLongPress = (mode == Mode.LONG_PRESS)
        val accent = if (isLongPress) amethystAccent else champagneGold
        val reticleRadius = if (isLongPress) dp(16f) else dp(13f)

        // 1. Sợi dây mảnh kết nối từ điểm neo ngón tay tới tâm ngắm
        tetherPaint.color = if (isLongPress) Color.parseColor("#55B39DDB") else Color.parseColor("#55E2B857")
        canvas.drawLine(trackerX, trackerY, cursorX, cursorY, tetherPaint)
        canvas.drawCircle(trackerX, trackerY, dp(2.2f), anchorPaint)

        // 2. Tâm ngắm chuẩn cơ học: Đĩa kính Obsidian + Viền mảnh 1.5dp + Tâm 2.5dp
        cursorRim.color = accent
        cursorCore.color = accent
        canvas.drawCircle(cursorX, cursorY, reticleRadius, cursorGlass)
        canvas.drawCircle(cursorX, cursorY, reticleRadius, cursorRim)
        canvas.drawCircle(cursorX, cursorY, dp(2.5f), cursorCore)
    }
}