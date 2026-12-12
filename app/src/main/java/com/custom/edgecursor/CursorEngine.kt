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
    var startCursorX = 0f; private set
    var startCursorY = 0f; private set
    var cursorX = 0f; private set
    var cursorY = 0f; private set
    var scrollDirection = 0; private set // 0: None, 1: Up, 2: Down, 3: Left, 4: Right
    var isScrollMode = false; private set

    fun onDown(rawX: Float, rawY: Float, screenW: Float, screenH: Float, scrollMode: Boolean) {
        startTouchX = rawX; startTouchY = rawY
        isScrollMode = scrollMode
        scrollDirection = 0

        if (scrollMode) {
            // Xuất phát ở vùng trung tâm dưới màn hình (X=50%, Y=65%)
            startCursorX = screenW * 0.50f
            startCursorY = screenH * 0.65f
        } else {
            startCursorX = rawX
            startCursorY = rawY
        }
        cursorX = startCursorX
        cursorY = startCursorY
    }

    fun onMove(rawX: Float, rawY: Float, screenW: Float, screenH: Float): GestureAction {
        val isLandscape = screenW > screenH
        val speedX = if (isLandscape) 1.8f else 2.6f
        val speedY = if (isLandscape) 2.6f else 2.2f

        val dx = rawX - startTouchX
        val dy = rawY - startTouchY
        cursorX = (startCursorX + dx * speedX).coerceIn(0f, screenW)
        cursorY = (startCursorY + dy * speedY).coerceIn(0f, screenH)

        if (isScrollMode && hypot(dx, dy) > swipeThresholdPx) {
            scrollDirection = if (abs(dy) >= abs(dx)) {
                if (dy < 0f) 1 else 2
            } else {
                if (dx < 0f) 3 else 4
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
            val topMargin = screenH * 0.18f
            val bottomMargin = screenH * 0.82f
            val leftMargin = screenW * 0.12f
            val rightMargin = screenW * 0.88f

            return if (abs(dy) >= abs(dx)) {
                val dir = if (dy < 0f) -1f else 1f
                val dist = screenH * 0.40f
                val safeX = cursorX.coerceIn(leftMargin, rightMargin)
                val safeStartY = if (dir < 0f) {
                    cursorY.coerceIn(topMargin + dist * 0.6f, bottomMargin)
                } else {
                    cursorY.coerceIn(topMargin, bottomMargin - dist * 0.6f)
                }
                val safeEndY = (safeStartY + dir * dist).coerceIn(topMargin, bottomMargin)
                GestureAction.ScrollSwipe(safeX, safeStartY, safeX, safeEndY, 240L)
            } else {
                val dir = if (dx < 0f) -1f else 1f
                val dist = screenW * 0.45f
                val safeY = cursorY.coerceIn(topMargin, bottomMargin)
                val safeStartX = if (dir < 0f) {
                    cursorX.coerceIn(leftMargin + dist * 0.6f, rightMargin)
                } else {
                    cursorX.coerceIn(leftMargin, rightMargin - dist * 0.6f)
                }
                val safeEndX = (safeStartX + dir * dist).coerceIn(leftMargin, rightMargin)
                GestureAction.ScrollSwipe(safeStartX, safeY, safeEndX, safeY, 220L)
            }
        }
        return if (isLongPress) GestureAction.LongPress(cursorX, cursorY) else GestureAction.Click(cursorX, cursorY)
    }
}