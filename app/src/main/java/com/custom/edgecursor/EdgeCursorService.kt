package com.custom.edgecursor

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.annotation.SuppressLint
import android.graphics.Path
import android.graphics.PixelFormat
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import kotlin.math.hypot

class EdgeCursorService : AccessibilityService() {

    private lateinit var windowManager: WindowManager
    private lateinit var triggerView: View
    private lateinit var overlayView: CursorOverlayView

    private var startTouchX = 0f
    private var startTouchY = 0f
    private var startCursorX = 0f
    private var startCursorY = 0f
    private val speedMultiplier = 2.6f

    @SuppressLint("ClickableViewAccessibility")
    override fun onServiceConnected() {
        super.onServiceConnected()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager

        overlayView = CursorOverlayView(this)
        val overlayParams = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        )
        windowManager.addView(overlayView, overlayParams)

        triggerView = View(this).apply {
            setBackgroundColor(0x442196F3)
        }
        val triggerParams = WindowManager.LayoutParams(
            45,
            500,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.END or Gravity.BOTTOM
            y = 250
        }

        triggerView.setOnTouchListener { _, event ->
            handleEdgeSwipe(event)
            true
        }
        windowManager.addView(triggerView, triggerParams)
    }

    private fun handleEdgeSwipe(event: MotionEvent) {
        val screenWidth = resources.displayMetrics.widthPixels.toFloat()
        val screenHeight = resources.displayMetrics.heightPixels.toFloat()

        when (event.action) {
            MotionEvent.ACTION_DOWN -> {
                startTouchX = event.rawX
                startTouchY = event.rawY
                startCursorX = event.rawX
                startCursorY = event.rawY
                overlayView.isCursorActive = true
                updateOverlay(event.rawX, event.rawY, startCursorX, startCursorY)
            }
            MotionEvent.ACTION_MOVE -> {
                val dx = (event.rawX - startTouchX) * speedMultiplier
                val dy = (event.rawY - startTouchY) * speedMultiplier
                val targetX = (startCursorX + dx).coerceIn(0f, screenWidth)
                val targetY = (startCursorY + dy).coerceIn(0f, screenHeight)
                updateOverlay(event.rawX, event.rawY, targetX, targetY)
            }
            MotionEvent.ACTION_UP -> {
                val targetX = overlayView.cursorX
                val targetY = overlayView.cursorY
                overlayView.isCursorActive = false
                overlayView.invalidate()

                if (hypot(event.rawX - startTouchX, event.rawY - startTouchY) > 15f) {
                    performVirtualClick(targetX, targetY)
                }
            }
        }
    }

    private fun updateOverlay(tx: Float, ty: Float, cx: Float, cy: Float) {
        overlayView.trackerX = tx
        overlayView.trackerY = ty
        overlayView.cursorX = cx
        overlayView.cursorY = cy
        overlayView.invalidate()
    }

    private fun performVirtualClick(x: Float, y: Float) {
        val path = Path().apply { moveTo(x, y) }
        val stroke = GestureDescription.StrokeDescription(path, 0, 50)
        val gesture = GestureDescription.Builder().addStroke(stroke).build()
        dispatchGesture(gesture, null, null)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}
    override fun onInterrupt() {}

    override fun onDestroy() {
        super.onDestroy()
        if (::windowManager.isInitialized) {
            windowManager.removeView(triggerView)
            windowManager.removeView(overlayView)
        }
    }
}