package com.custom.edgecursor

import kotlin.math.hypot

class CursorEngine(private val swipeThresholdPx: Float) {
    sealed class GestureAction {
        object None : GestureAction()
        object Back : GestureAction()
        data class Click(val x: Float, val y: Float) : GestureAction()
        data class LongPress(val x: Float, val y: Float) : GestureAction()
        data class PageFlip(val startX: Float, val startY: Float, val endX: Float, val endY: Float, val durationMs: Long) : GestureAction()
    }

    var startTouchX = 0f; private set
    var startTouchY = 0f; private set
    var cursorX = 0f; private set
    var cursorY = 0f; private set
    var pageDirection = 0; private set // 0: None, 1: Upward arrow (Next page), 2: Downward arrow (Prev page)
    var isPageMode = false; private set

    fun onDown(rawX: Float, rawY: Float, pageMode: Boolean) {
        startTouchX = rawX; startTouchY = rawY
        cursorX = rawX; cursorY = rawY
        isPageMode = pageMode
        pageDirection = 0
    }

    fun onMove(rawX: Float, rawY: Float, screenW: Float, screenH: Float): GestureAction {
        val dx = rawX - startTouchX
        val dy = rawY - startTouchY
        if (isPageMode) {
            pageDirection = if (hypot(dx, dy) > swipeThresholdPx) (if (dy < 0f) 1 else 2) else 0
            return GestureAction.None
        }
        val isLandscape = screenW > screenH
        val speedX = if (isLandscape) 1.8f else 2.6f
        val speedY = if (isLandscape) 2.6f else 2.2f
        cursorX = (startTouchX + dx * speedX).coerceIn(0f, screenW)
        cursorY = (startTouchY + dy * speedY).coerceIn(0f, screenH)
        return GestureAction.None
    }

    fun onUp(rawX: Float, rawY: Float, screenW: Float, screenH: Float, isLongPress: Boolean, enableBack: Boolean): GestureAction {
        val dx = rawX - startTouchX
        val dy = rawY - startTouchY
        if (hypot(dx, dy) <= swipeThresholdPx) {
            return if (enableBack) GestureAction.Back else GestureAction.None
        }
        if (isPageMode) {
            val cx = screenW * 0.50f
            val topY = screenH * 0.15f
            val botY = screenH * 0.85f
            return if (dy < 0f) GestureAction.PageFlip(cx, botY, cx, topY, 500L) else GestureAction.PageFlip(cx, topY, cx, botY, 500L)
        }
        return if (isLongPress) GestureAction.LongPress(cursorX, cursorY) else GestureAction.Click(cursorX, cursorY)
    }
}