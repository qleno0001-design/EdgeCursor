package com.custom.edgecursor

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class CursorEngineTest {

    private val screenW = 1080f
    private val screenH = 2400f
    private val threshold = 25f

    @Test
    fun test01_onMoveNeverInterruptsWithSystemGesture() {
        val engine = CursorEngine(threshold)
        engine.onDown(1050f, 1800f, screenW, screenH, screenW, screenH, scrollMode = true)
        assertEquals(screenW * 0.50f, engine.cursorX, 0.1f)
        assertEquals(screenH * 0.65f, engine.cursorY, 0.1f)
        assertTrue(engine.onMove(900f, 1500f, screenW, screenH) is CursorEngine.GestureAction.None)
        assertEquals(1, engine.scrollDirection) // Upward
    }

    @Test
    fun test02_verticalScrollUpAndDown() {
        val engine = CursorEngine(threshold)
        // Kéo lên -> vuốt lên
        engine.onDown(1050f, 1500f, screenW, screenH, scrollMode = true)
        engine.onMove(950f, 1200f, screenW, screenH)
        val up = engine.onUp(950f, 1200f, screenW, screenH, false, false) as CursorEngine.GestureAction.ScrollSwipe
        assertTrue(up.endY < up.startY)
        assertEquals(screenH * 0.35f, abs(up.endY - up.startY), 1f)

        // Kéo xuống -> vuốt xuống
        engine.onDown(1050f, 1000f, screenW, screenH, scrollMode = true)
        engine.onMove(950f, 1300f, screenW, screenH)
        val down = engine.onUp(950f, 1300f, screenW, screenH, false, false) as CursorEngine.GestureAction.ScrollSwipe
        assertTrue(down.endY > down.startY)
        assertEquals(screenH * 0.35f, abs(down.endY - down.startY), 1f)
    }

    @Test
    fun test03_horizontalSwipeLeftAndRight() {
        val engine = CursorEngine(threshold)
        engine.onDown(1050f, 1500f, screenW, screenH, scrollMode = true)
        engine.onMove(700f, 1480f, screenW, screenH) // Kéo ngang sang trái nhiều hơn dọc
        assertEquals(3, engine.scrollDirection)

        val swipe = engine.onUp(700f, 1480f, screenW, screenH, false, false) as CursorEngine.GestureAction.ScrollSwipe
        assertTrue(swipe.endX < swipe.startX)
        assertEquals(screenW * 0.45f, abs(swipe.endX - swipe.startX), 1f)
    }

    @Test
    fun test04_topAndBottomBoundaryClampingSafety() {
        val engine = CursorEngine(threshold)
        // Sát mép trên
        engine.onDown(1050f, 500f, screenW, screenH, scrollMode = true)
        engine.onMove(900f, 50f, screenW, screenH)
        val topSwipe = engine.onUp(900f, 50f, screenW, screenH, false, false) as CursorEngine.GestureAction.ScrollSwipe
        assertTrue(abs(topSwipe.endY - topSwipe.startY) >= screenH * 0.25f - 1f)

        // Sát mép dưới
        engine.onDown(1050f, 1900f, screenW, screenH, scrollMode = true)
        engine.onMove(900f, 2350f, screenW, screenH)
        val bottomSwipe = engine.onUp(900f, 2350f, screenW, screenH, false, false) as CursorEngine.GestureAction.ScrollSwipe
        assertTrue(abs(bottomSwipe.endY - bottomSwipe.startY) >= screenH * 0.25f - 1f)
    }

    @Test
    fun test05_clickAndLongPressModes() {
        val engine = CursorEngine(threshold)
        engine.onDown(1050f, 1500f, screenW, screenH, scrollMode = false)
        engine.onMove(850f, 1300f, screenW, screenH)

        val click = engine.onUp(850f, 1300f, screenW, screenH, isLongPress = false, enableBack = false)
        assertTrue(click is CursorEngine.GestureAction.Click)

        val longPress = engine.onUp(850f, 1300f, screenW, screenH, isLongPress = true, enableBack = false)
        assertTrue(longPress is CursorEngine.GestureAction.LongPress)
    }

    @Test
    fun test06_landscapeAspectRatioScaling() {
        val engine = CursorEngine(threshold)
        val landW = 2400f
        val landH = 1080f
        engine.onDown(2350f, 800f, screenW, screenH, scrollMode = false)
        engine.onMove(2250f, 700f, landW, landH) // dx = -100, dy = -100
        assertEquals(2350f - 180f, engine.cursorX, 0.1f) // speedX = 1.8
        assertEquals(800f - 260f, engine.cursorY, 0.1f)  // speedY = 2.6
    }

    @Test
    fun test07_shortTapBackToggle() {
        val engine = CursorEngine(threshold)
        engine.onDown(1050f, 1500f, screenW, screenH, scrollMode = true)
        assertTrue(engine.onUp(1045f, 1495f, screenW, screenH, false, enableBack = false) is CursorEngine.GestureAction.None)
        assertTrue(engine.onUp(1045f, 1495f, screenW, screenH, false, enableBack = true) is CursorEngine.GestureAction.Back)
    }
}