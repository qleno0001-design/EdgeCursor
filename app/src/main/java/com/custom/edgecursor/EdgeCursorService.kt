package com.custom.edgecursor

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.annotation.SuppressLint
import android.content.SharedPreferences
import android.content.res.Configuration
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.Toast
import android.view.accessibility.AccessibilityEvent
import kotlin.math.abs
import kotlin.math.hypot

class EdgeCursorService : AccessibilityService() {

    private lateinit var windowManager: WindowManager
    private lateinit var prefs: SharedPreferences
    private var leftTrigger: View? = null
    private var rightTrigger: View? = null
    private var overlayView: CursorOverlayView? = null

    private var startTouchX = 0f
    private var startTouchY = 0f
    private var startCursorX = 0f
    private var startCursorY = 0f

    private var currentMode = CursorOverlayView.Mode.CLICK
    private var isDispatchingScroll = false
    private var lastScrollTime = 0L
    private var lastScrollStepY = 0f

    private val handler = Handler(Looper.getMainLooper())
    private var holdAnchorX = 0f
    private var holdAnchorY = 0f
    private var isHoldTimerActive = false

    private val longPressRunnable = Runnable {
        if (currentMode == CursorOverlayView.Mode.CLICK) {
            currentMode = CursorOverlayView.Mode.LONG_PRESS
            isHoldTimerActive = false
            overlayView?.mode = currentMode
            overlayView?.invalidate()
            overlayView?.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
        }
    }

    private val prefListener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        if (key == "triggers_visible") updateTriggerVisibility()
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
        prefs = getSharedPreferences("edge_prefs", MODE_PRIVATE)
        prefs.registerOnSharedPreferenceChangeListener(prefListener)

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
        updateTriggerVisibility()
    }

    private fun updateTriggerVisibility() {
        val visible = if (prefs.getBoolean("triggers_visible", true)) View.VISIBLE else View.GONE
        leftTrigger?.visibility = visible
        rightTrigger?.visibility = visible
    }
    @SuppressLint("ClickableViewAccessibility")
    private fun createEdgeTrigger(horizontalGravity: Int): View {
        val bounds = getScreenBounds()
        val r = dpToPx(12f).toFloat()
        val isLeft = horizontalGravity == Gravity.START
        val bg = GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            intArrayOf(0x1629B6F6, 0x18FFCA28)
        ).apply {
            setStroke(dpToPx(1f), 0x24FFFFFF)
            cornerRadii = if (isLeft) floatArrayOf(0f, 0f, r, r, r, r, 0f, 0f) else floatArrayOf(r, r, 0f, 0f, 0f, 0f, r, r)
        }
        val view = View(this).apply {
            background = bg
            setOnTouchListener { v, event ->
                handleEdgeSwipe(v, event)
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
            y = dpToPx(24f) + (bounds.height() * 0.05f).toInt()
        }
        windowManager.addView(view, params)
        return view
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        val screenH = getScreenBounds().height()
        val newHeight = maxOf((screenH * 0.25f).toInt(), dpToPx(130f))
        val newY = dpToPx(24f) + (screenH * 0.05f).toInt()
        listOf(leftTrigger, rightTrigger).forEach { view ->
            if (view != null && view.isAttachedToWindow) {
                val lp = view.layoutParams as WindowManager.LayoutParams
                lp.height = newHeight
                lp.y = newY
                try { windowManager.updateViewLayout(view, lp) } catch (_: Exception) {}
            }
        }
    }

    private fun handleEdgeSwipe(trigger: View, event: MotionEvent) {
        val overlay = overlayView ?: return
        val bounds = getScreenBounds()
        val isLandscape = bounds.width() > bounds.height()
        val speedX = if (isLandscape) 1.8f else 2.6f
        val speedY = if (isLandscape) 2.6f else 2.2f
        val threshold = dpToPx(10f).toFloat()

        when (event.action) {
            MotionEvent.ACTION_DOWN -> {
                startTouchX = event.rawX; startTouchY = event.rawY
                startCursorX = event.rawX; startCursorY = event.rawY
                lastScrollStepY = event.rawY
                isHoldTimerActive = false

                val isScrollAllowed = prefs.getBoolean("enable_scroll", true)
                currentMode = if (isScrollAllowed && event.y > trigger.height / 2f) {
                    CursorOverlayView.Mode.SCROLL
                } else {
                    CursorOverlayView.Mode.CLICK
                }

                overlay.isCursorActive = true
                overlay.mode = currentMode
                overlay.scrollDirection = 0
                overlay.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                updateOverlay(event.rawX, event.rawY, startCursorX, startCursorY)
            }
            MotionEvent.ACTION_MOVE -> {
                val targetX = (startCursorX + (event.rawX - startTouchX) * speedX).coerceIn(0f, bounds.width().toFloat())
                val targetY = (startCursorY + (event.rawY - startTouchY) * speedY).coerceIn(0f, bounds.height().toFloat())
                val movedFromStart = hypot(event.rawX - startTouchX, event.rawY - startTouchY)

                if (currentMode == CursorOverlayView.Mode.CLICK && movedFromStart > threshold) {
                    if (!isHoldTimerActive) {
                        holdAnchorX = event.rawX; holdAnchorY = event.rawY; isHoldTimerActive = true
                        handler.postDelayed(longPressRunnable, 500)
                    } else if (hypot(event.rawX - holdAnchorX, event.rawY - holdAnchorY) > dpToPx(12f)) {
                        handler.removeCallbacks(longPressRunnable)
                        holdAnchorX = event.rawX; holdAnchorY = event.rawY
                        handler.postDelayed(longPressRunnable, 500)
                    }
                }

                if (currentMode == CursorOverlayView.Mode.SCROLL && movedFromStart > threshold) {
                    val stepDy = event.rawY - lastScrollStepY
                    overlay.scrollDirection = when {
                        stepDy < -4f -> -1
                        stepDy > 4f -> 1
                        else -> overlay.scrollDirection
                    }
                    val now = System.currentTimeMillis()
                    if (abs(stepDy) > dpToPx(14f) && (now - lastScrollTime) > 160L) {
                        val swipeEndY = (targetY + stepDy * 2.2f).coerceIn(0f, bounds.height().toFloat())
                        isDispatchingScroll = true; performGesture(targetX, targetY, targetX, swipeEndY, 110L)
                        lastScrollStepY = event.rawY
                        lastScrollTime = now
                    }
                }
                updateOverlay(event.rawX, event.rawY, targetX, targetY)
            }
            MotionEvent.ACTION_CANCEL -> {
                if (isDispatchingScroll) return
                handler.removeCallbacks(longPressRunnable)
                overlay.isCursorActive = false
                overlay.invalidate()
            }
            MotionEvent.ACTION_UP -> {
                handler.removeCallbacks(longPressRunnable)
                isHoldTimerActive = false
                isDispatchingScroll = false
                val targetX = overlay.cursorX; val targetY = overlay.cursorY
                overlay.isCursorActive = false
                overlay.scrollDirection = 0
                overlay.invalidate()

                val moved = hypot(event.rawX - startTouchX, event.rawY - startTouchY)
                when {
                    moved <= threshold -> {
                        if (prefs.getBoolean("enable_back", false)) performGlobalAction(GLOBAL_ACTION_BACK)
                    }
                    currentMode == CursorOverlayView.Mode.CLICK -> performGesture(targetX, targetY, targetX, targetY, 50L)
                    currentMode == CursorOverlayView.Mode.LONG_PRESS -> performGesture(targetX, targetY, targetX, targetY, 600L)
                }
            }
        }
    }

    private fun updateOverlay(tx: Float, ty: Float, cx: Float, cy: Float) {
        overlayView?.apply { trackerX = tx; trackerY = ty; cursorX = cx; cursorY = cy; invalidate() }
    }

    private fun performGesture(x1: Float, y1: Float, x2: Float, y2: Float, durationMs: Long) {
        val isSwipe = (x1 != x2 || y1 != y2)
        val path = Path().apply { moveTo(x1, y1); if (isSwipe) lineTo(x2, y2) }
        val delayMs = if (isSwipe) 30L else 0L
        val stroke = GestureDescription.StrokeDescription(path, delayMs, durationMs)
        val callback = if (isSwipe) object : GestureResultCallback() {
            override fun onCancelled(gestureDescription: GestureDescription?) {
                Toast.makeText(applicationContext, "Scroll blocked by system/app", Toast.LENGTH_SHORT).show()
            }
        } else null
        dispatchGesture(GestureDescription.Builder().addStroke(stroke).build(), callback, null)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}
    override fun onInterrupt() {}

    override fun onDestroy() {
        super.onDestroy()
        handler.removeCallbacks(longPressRunnable)
        if (::prefs.isInitialized) prefs.unregisterOnSharedPreferenceChangeListener(prefListener)
        listOf(leftTrigger, rightTrigger, overlayView).forEach { v ->
            if (v != null && v.isAttachedToWindow) {
                try { windowManager.removeView(v) } catch (_: Exception) {}
            }
        }
    }
}