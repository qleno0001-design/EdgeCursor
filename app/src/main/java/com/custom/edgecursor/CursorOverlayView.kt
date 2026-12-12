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
    private val platinumWhite = Color.parseColor("#F8FAFC")

    // Zero-allocation Paints: khởi tạo 1 lần duy nhất cho độ sắc nét HD và 120fps
    private val anchorPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#77E2B857"); style = Paint.Style.FILL
    }
    private val tetherPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE; strokeWidth = dp(0.9f); strokeCap = Paint.Cap.ROUND
    }
    private val cursorGlass = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#380F172A"); style = Paint.Style.FILL // Kính siêu trong 22%
    }
    private val cursorRim = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE; strokeWidth = dp(1.1f); strokeCap = Paint.Cap.ROUND
    }
    private val cursorCore = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    // Viền phi thuyền rỗng lòng siêu mảnh với đỉnh góc nhọn sắc lẹm chuẩn HD
    private val shipWirePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = dp(1.1f)
        strokeJoin = Paint.Join.MITER
        strokeMiter = 10f
    }

    // Phi thuyền tam giác tối giản kín đáo (nằm gọn từ 5.5dp đến 12.2dp góc dưới phải)
    private val qShipPath = Path().apply {
        moveTo(dp(5.6f), dp(5.6f))     // Mũi phi thuyền hướng tâm
        lineTo(dp(12.2f), dp(8.0f))    // Cánh phải sắc nét
        lineTo(dp(9.6f), dp(9.6f))     // Lõm đuôi động cơ
        lineTo(dp(8.0f), dp(12.2f))    // Cánh trái sắc nét
        close()
    }

    private val pageBadgeFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#730F172A"); style = Paint.Style.FILL
    }
    private val pageBadgeRim = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = champagneGold; style = Paint.Style.STROKE; strokeWidth = dp(1.1f); strokeCap = Paint.Cap.ROUND
    }
    private val pageArrowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = platinumWhite; style = Paint.Style.FILL
    }

    private val diag = 0.7071f

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (!isCursorActive) return

        if (mode == Mode.PAGE_FLIP) {
            if (pageDirection == 0) return
            val cx = width / 2f; val cy = height / 2f
            val badgeR = dp(15.5f)

            canvas.drawCircle(cx, cy, badgeR, pageBadgeFill)
            canvas.drawCircle(cx, cy, badgeR, pageBadgeRim)

            val tailStart = badgeR * 0.65f * diag
            val tailEnd = (badgeR + dp(3.2f)) * diag
            canvas.drawLine(cx + tailStart, cy + tailStart, cx + tailEnd, cy + tailEnd, pageBadgeRim)

            val arrow = Path().apply {
                val dir = if (pageDirection == 1) -1f else 1f
                moveTo(cx, cy + dir * dp(5.5f))
                lineTo(cx - dp(4.8f), cy - dir * dp(3.0f))
                lineTo(cx + dp(4.8f), cy - dir * dp(3.0f))
                close()
            }
            canvas.drawPath(arrow, pageArrowPaint)
            return
        }

        val isLongPress = (mode == Mode.LONG_PRESS)
        val accent = if (isLongPress) amethystAccent else champagneGold
        val reticleRadius = if (isLongPress) dp(14f) else dp(11.5f)

        // 1. Sợi dây tơ siêu mảnh 0.9dp từ điểm neo ngón tay tới tâm ngắm
        tetherPaint.color = if (isLongPress) Color.parseColor("#44B39DDB") else Color.parseColor("#44E2B857")
        canvas.drawLine(trackerX, trackerY, cursorX, cursorY, tetherPaint)
        canvas.drawCircle(trackerX, trackerY, dp(1.6f), anchorPaint)

        // 2. Tâm ngắm vi điểm: Kính trong 22% + Viền 1.1dp + Vi điểm 1.5dp
        cursorRim.color = accent
        cursorCore.color = accent
        shipWirePaint.color = accent

        canvas.drawCircle(cursorX, cursorY, reticleRadius, cursorGlass)
        canvas.drawCircle(cursorX, cursorY, reticleRadius, cursorRim)
        canvas.drawCircle(cursorX, cursorY, dp(1.5f), cursorCore)

        // 3. Phi thuyền tam giác rỗng lòng siêu mảnh ở góc dưới bên phải
        canvas.save()
        canvas.translate(cursorX, cursorY)
        if (isLongPress) canvas.scale(1.12f, 1.12f)
        canvas.drawPath(qShipPath, shipWirePaint)
        canvas.restore()
    }
}