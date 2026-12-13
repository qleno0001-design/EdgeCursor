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
import android.view.accessibility.AccessibilityEvent
import android.widget.Toast
import kotlin.math.hypot

class EdgeCursorService : AccessibilityService() {

    private lateinit var windowManager: WindowManager
    private lateinit var prefs: SharedPreferences
    private lateinit var engine: CursorEngine
    private var leftTrigger: View? = null
    private var rightTrigger: View? = null
    private var overlayView: CursorOverlayView? = null

    private val handler = Handler(Looper.getMainLooper())
    private var isLongPressTriggered = false
    private var holdAnchorX = 0f
    private var holdAnchorY = 0f
    private var isHoldTimerActive = false

    private val longPressRunnable = Runnable {
        if (!engine.isPageMode) {
            isLongPressTriggered = true
            isHoldTimerActive = false
            overlayView?.mode = CursorOverlayView.Mode.LONG_PRESS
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
        engine = CursorEngine(dpToPx(12f).toFloat())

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
        val screenW = bounds.width().toFloat()
        val screenH = bounds.height().toFloat()
        val threshold = dpToPx(12f).toFloat()

        when (event.action) {
            MotionEvent.ACTION_DOWN -> {
                val pageMode = prefs.getBoolean("enable_scroll", true) && (event.y > trigger.height / 2f)
                engine.onDown(event.rawX, event.rawY, pageMode)
                isLongPressTriggered = false
                isHoldTimerActive = false

                overlay.isCursorActive = true
                overlay.mode = if (pageMode) CursorOverlayView.Mode.PAGE_FLIP else CursorOverlayView.Mode.CLICK
                overlay.pageDirection = 0
                overlay.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                updateOverlay(event.rawX, event.rawY, engine.cursorX, engine.cursorY)
            }
            MotionEvent.ACTION_MOVE -> {
                engine.onMove(event.rawX, event.rawY, screenW, screenH)
                overlay.pageDirection = engine.pageDirection

                val movedFromStart = hypot(event.rawX - engine.startTouchX, event.rawY - engine.startTouchY)
                if (!engine.isPageMode && !isLongPressTriggered && movedFromStart > threshold) {
                    if (!isHoldTimerActive) {
                        holdAnchorX = event.rawX; holdAnchorY = event.rawY; isHoldTimerActive = true
                        handler.postDelayed(longPressRunnable, prefs.getInt("long_press_ms", 1500).toLong())
                    } else if (hypot(event.rawX - holdAnchorX, event.rawY - holdAnchorY) > dpToPx(12f)) {
                        handler.removeCallbacks(longPressRunnable)
                        holdAnchorX = event.rawX; holdAnchorY = event.rawY
                        handler.postDelayed(longPressRunnable, prefs.getInt("long_press_ms", 1500).toLong())
                    }
                }
                updateOverlay(event.rawX, event.rawY, engine.cursorX, engine.cursorY)
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                handler.removeCallbacks(longPressRunnable)
                isHoldTimerActive = false
                overlay.isCursorActive = false
                overlay.pageDirection = 0
                overlay.invalidate()

                if (event.action == MotionEvent.ACTION_CANCEL) return

                val action = engine.onUp(event.rawX, event.rawY, screenW, screenH, isLongPressTriggered, prefs.getBoolean("enable_back", false))
                when (action) {
                    is CursorEngine.GestureAction.Back -> performGlobalAction(GLOBAL_ACTION_BACK)
                    is CursorEngine.GestureAction.Click -> performGesture(action.x, action.y, action.x, action.y, 50L)
                    is CursorEngine.GestureAction.LongPress -> performGesture(action.x, action.y, action.x, action.y, 600L)
                    is CursorEngine.GestureAction.PageFlip -> {
                        handler.postDelayed({
                            performGesture(action.startX, action.startY, action.endX, action.endY, action.durationMs)
                        }, 60L)
                    }
                    is CursorEngine.GestureAction.None -> {}
                }
            }
        }
    }

    private fun updateOverlay(tx: Float, ty: Float, cx: Float, cy: Float) {
        overlayView?.apply { trackerX = tx; trackerY = ty; cursorX = cx; cursorY = cy; invalidate() }
    }

    private fun performGesture(x1: Float, y1: Float, x2: Float, y2: Float, durationMs: Long) {
        val isSwipe = (x1 != x2 || y1 != y2)
        val path = Path().apply {
            moveTo(x1, y1)
            if (isSwipe) {
                // Kéo tới đúng đích (99.9% quãng đường) và giữ ghìm tại đích để vận tốc thả tay = 0 (triệt tiêu quán tính)
                val brakeY = if (y2 > y1) y2 - 1f else y2 + 1f
                lineTo(x2, brakeY)
                lineTo(x2, y2)
            }
        }
        val stroke = GestureDescription.StrokeDescription(path, 0L, durationMs)
        val callback = if (isSwipe) object : GestureResultCallback() {
            override fun onCancelled(gestureDescription: GestureDescription?) {
                Toast.makeText(applicationContext, "Page flip cancelled by system", Toast.LENGTH_SHORT).show()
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