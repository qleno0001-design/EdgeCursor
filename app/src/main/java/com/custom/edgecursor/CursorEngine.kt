package com.custom.edgecursor

import kotlin.math.abs
import kotlin.math.hypot

class CursorEngine(
    private val swipeThresholdPx: Float
) {
    sealed class GestureAction {
        object None : GestureAction()
        object Back : GestureAction()
        data class Click(val x: Float, val y: Float) : GestureAction()
        data class LongPress(val x: Float, val y: Float) : GestureAction()
        data class ScrollSwipe(val startX: Float, val startY: Float, val endX: Float, val endY: Float, val durationMs: Long) : GestureAction()
    }

    var startTouchX = 0f; private set
    var startTouchY = 0f; private set
    var cursorX = 0f; private set
    var cursorY = 0f; private set
    var scrollDirection = 0; private set // 0: None, 1: Up, 2: Down, 3: Left, 4: Right
    var isScrollMode = false; private set

    fun onDown(rawX: Float, rawY: Float, scrollMode: Boolean) {
        startTouchX = rawX; startTouchY = rawY
        cursorX = rawX; cursorY = rawY
        isScrollMode = scrollMode
        scrollDirection = 0
    }

    fun onMove(rawX: Float, rawY: Float, screenW: Float, screenH: Float): GestureAction {
        val isLandscape = screenW > screenH
        val speedX = if (isLandscape) 1.8f else 2.6f
        val speedY = if (isLandscape) 2.6f else 2.2f

        val dx = rawX - startTouchX
        val dy = rawY - startTouchY
        cursorX = (startTouchX + dx * speedX).coerceIn(0f, screenW)
        cursorY = (startTouchY + dy * speedY).coerceIn(0f, screenH)

        if (isScrollMode && hypot(dx, dy) > swipeThresholdPx) {
            scrollDirection = if (abs(dy) >= abs(dx)) {
                if (dy < 0f) 1 else 2 // 1: Up, 2: Down
            } else {
                if (dx < 0f) 3 else 4 // 3: Left, 4: Right
            }
        }
        return GestureAction.None
    }

    fun onUp(rawX: Float, rawY: Float, screenW: Float, screenH: Float, isLongPress: Boolean, enableBack: Boolean): GestureAction {
        val dx = rawX - startTouchX
        val dy = rawY - startTouchY
        if (hypot(dx, dy) <= swipeThresholdPx) {
            return if (enableBack) GestureAction.Back else GestureAction.None
        }
        if (isScrollMode) {
            return if (abs(dy) >= abs(dx)) {
                val dir = if (dy < 0f) -1f else 1f
                val dist = screenH * 0.35f
                val minSafe = screenH * 0.25f
                val safeStartY = if (dir < 0f) cursorY.coerceAtLeast(minSafe) else cursorY.coerceAtMost(screenH - minSafe)
                val safeEndY = (safeStartY + dir * dist).coerceIn(0f, screenH)
                GestureAction.ScrollSwipe(cursorX, safeStartY, cursorX, safeEndY, 320L)
            } else {
                val dir = if (dx < 0f) -1f else 1f
                val dist = screenW * 0.45f
                val minSafe = screenW * 0.30f
                val safeStartX = if (dir < 0f) cursorX.coerceAtLeast(minSafe) else cursorX.coerceAtMost(screenW - minSafe)
                val safeEndX = (safeStartX + dir * dist).coerceIn(0f, screenW)
                GestureAction.ScrollSwipe(safeStartX, cursorY, safeEndX, cursorY, 280L)
            }
        }
        return if (isLongPress) GestureAction.LongPress(cursorX, cursorY) else GestureAction.Click(cursorX, cursorY)
    }
}