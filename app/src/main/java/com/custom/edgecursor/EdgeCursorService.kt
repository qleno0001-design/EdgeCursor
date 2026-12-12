package com.custom.edgecursor

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.annotation.SuppressLint
import android.content.res.Configuration
import android.graphics.Path
import android.graphics.drawable.GradientDrawable
import android.graphics.PixelFormat
import android.graphics.Rect
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import kotlin.math.hypot

class EdgeCursorService : AccessibilityService() {

    private lateinit var windowManager: WindowManager
    private var leftTrigger: View? = null
    private var rightTrigger: View? = null
    private var overlayView: CursorOverlayView? = null

    private var startTouchX = 0f
    private var startTouchY = 0f
    private var startCursorX = 0f
    private var startCursorY = 0f

    private val handler = Handler(Looper.getMainLooper())
    private var isScrollMode = false
    private var scrollStartX = 0f
    private var scrollStartY = 0f
    private val longPressRunnable = Runnable {
        isScrollMode = true
        scrollStartX = overlayView?.cursorX ?: 0f
        scrollStartY = overlayView?.cursorY ?: 0f
        overlayView?.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
    }

    private fun dpToPx(dp: Float): Int = (dp * resources.displayMetrics.density).toInt()

    private fun getScreenBounds(): Rect {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            windowManager.currentWindowMetrics.bounds
        } else {
            val dm = resources.displayMetrics
            Rect(0, 0, dm.widthPixels, dm.heightPixels)
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onServiceConnected() {
        super.onServiceConnected()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager

        val overlay = CursorOverlayView(this)
        val overlayParams = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                    WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        )
        windowManager.addView(overlay, overlayParams)
        overlayView = overlay

        leftTrigger = createEdgeTrigger(Gravity.START)
        rightTrigger = createEdgeTrigger(Gravity.END)
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun createEdgeTrigger(horizontalGravity: Int): View {
        val bounds = getScreenBounds()
        val r = dpToPx(12f).toFloat()
        val isLeft = horizontalGravity == Gravity.START
        val bg = GradientDrawable().apply {
            setColor(0x332196F3)
            setStroke(dpToPx(1f), 0x55FFFFFF)
            cornerRadii = if (isLeft) {
                floatArrayOf(0f, 0f, r, r, r, r, 0f, 0f)
            } else {
                floatArrayOf(r, r, 0f, 0f, 0f, 0f, r, r)
            }
        }
        val view = View(this).apply {
            background = bg
            setOnTouchListener { _, event ->
                handleEdgeSwipe(event)
                true
            }
        }
        val triggerHeight = maxOf((bounds.height() * 0.25f).toInt(), dpToPx(130f))
        val params = WindowManager.LayoutParams(
            dpToPx(14f),
            triggerHeight,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = horizontalGravity or Gravity.BOTTOM
            y = dpToPx(24f)
        }
        windowManager.addView(view, params)
        return view
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        val newHeight = maxOf((getScreenBounds().height() * 0.25f).toInt(), dpToPx(130f))
        listOf(leftTrigger, rightTrigger).forEach { view ->
            if (view != null && view.isAttachedToWindow) {
                val lp = view.layoutParams as WindowManager.LayoutParams
                lp.height = newHeight
                try { windowManager.updateViewLayout(view, lp) } catch (_: Exception) {}
            }
        }
    }

    private fun handleEdgeSwipe(event: MotionEvent) {
        val overlay = overlayView ?: return
        val bounds = getScreenBounds()
        val isLandscape = bounds.width() > bounds.height()
        val speedX = if (isLandscape) 1.8f else 2.6f
        val speedY = if (isLandscape) 2.6f else 2.2f
        val threshold = dpToPx(10f).toFloat()

        when (event.action) {
            MotionEvent.ACTION_DOWN -> {
                startTouchX = event.rawX
                startTouchY = event.rawY
                startCursorX = event.rawX
                startCursorY = event.rawY
                isScrollMode = false
                overlay.isCursorActive = true
                overlay.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                updateOverlay(event.rawX, event.rawY, startCursorX, startCursorY)
            }
            MotionEvent.ACTION_MOVE -> {
                val targetX = (startCursorX + (event.rawX - startTouchX) * speedX).coerceIn(0f, bounds.width().toFloat())
                val targetY = (startCursorY + (event.rawY - startTouchY) * speedY).coerceIn(0f, bounds.height().toFloat())

                if (!isScrollMode) {
                    handler.removeCallbacks(longPressRunnable)
                    if (hypot(event.rawX - startTouchX, event.rawY - startTouchY) > threshold) {
                        handler.postDelayed(longPressRunnable, 450)
                    }
                }
                updateOverlay(event.rawX, event.rawY, targetX, targetY)
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                handler.removeCallbacks(longPressRunnable)
                val targetX = overlay.cursorX
                val targetY = overlay.cursorY
                overlay.isCursorActive = false
                overlay.invalidate()

                if (event.action == MotionEvent.ACTION_CANCEL) return

                val moved = hypot(event.rawX - startTouchX, event.rawY - startTouchY)
                when {
                    isScrollMode -> performSwipe(scrollStartX, scrollStartY, targetX, targetY)
                    moved > threshold -> performClick(targetX, targetY)
                    // Bo qua cham ngan de chong bam nham
                }
            }
        }
    }

    private fun updateOverlay(tx: Float, ty: Float, cx: Float, cy: Float) {
        overlayView?.apply {
            trackerX = tx; trackerY = ty; cursorX = cx; cursorY = cy
            invalidate()
        }
    }

    private fun performClick(x: Float, y: Float) {
        val path = Path().apply { moveTo(x, y) }
        dispatchGesture(GestureDescription.Builder().addStroke(GestureDescription.StrokeDescription(path, 0, 50)).build(), null, null)
    }

    private fun performSwipe(x1: Float, y1: Float, x2: Float, y2: Float) {
        if (hypot(x2 - x1, y2 - y1) < 10f) return
        val path = Path().apply { moveTo(x1, y1); lineTo(x2, y2) }
        dispatchGesture(GestureDescription.Builder().addStroke(GestureDescription.StrokeDescription(path, 0, 250)).build(), null, null)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}
    override fun onInterrupt() {}

    override fun onDestroy() {
        super.onDestroy()
        handler.removeCallbacks(longPressRunnable)
        listOf(leftTrigger, rightTrigger, overlayView).forEach { v ->
            if (v != null && v.isAttachedToWindow) {
                try { windowManager.removeView(v) } catch (_: Exception) {}
            }
        }
    }
}