package com.custom.edgecursor

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CursorEngineTest {

    private val screenW = 1080f
    private val screenH = 2400f
    private val threshold = 30f

    @Test
    fun pageMode_flickUp_triggersPageDownSwipeAtCenter() {
        val engine = CursorEngine(threshold)
        engine.onDown(1050f, 1800f, pageMode = true)
        assertTrue(engine.onMove(1040f, 1700f, screenW, screenH) is CursorEngine.GestureAction.None)
        assertEquals(1, engine.pageDirection)

        val action = engine.onUp(1040f, 1700f, screenW, screenH, isLongPress = false, enableBack = false)
        assertTrue(action is CursorEngine.GestureAction.PageFlip)
        val flip = action as CursorEngine.GestureAction.PageFlip
        assertEquals(screenW * 0.50f, flip.startX, 0.1f)
        assertEquals(screenH * 0.78f, flip.startY, 0.1f)
        assertEquals(screenH * 0.22f, flip.endY, 0.1f)
    }

    @Test
    fun pageMode_flickDown_triggersPageUpSwipeAtCenter() {
        val engine = CursorEngine(threshold)
        engine.onDown(1050f, 1800f, pageMode = true)
        engine.onMove(1040f, 1900f, screenW, screenH)
        assertEquals(2, engine.pageDirection)

        val action = engine.onUp(1040f, 1900f, screenW, screenH, isLongPress = false, enableBack = false)
        val flip = action as CursorEngine.GestureAction.PageFlip
        assertEquals(screenH * 0.22f, flip.startY, 0.1f)
        assertEquals(screenH * 0.78f, flip.endY, 0.1f)
    }

    @Test
    fun clickAndLongPressModes_remainIntact() {
        val engine = CursorEngine(threshold)
        engine.onDown(1050f, 1500f, pageMode = false)
        engine.onMove(850f, 1300f, screenW, screenH)

        assertTrue(engine.onUp(850f, 1300f, screenW, screenH, isLongPress = false, enableBack = false) is CursorEngine.GestureAction.Click)
        assertTrue(engine.onUp(850f, 1300f, screenW, screenH, isLongPress = true, enableBack = false) is CursorEngine.GestureAction.LongPress)
    }

    @Test
    fun shortTap_respectsEnableBackToggle() {
        val engine = CursorEngine(threshold)
        engine.onDown(1050f, 1800f, pageMode = true)
        assertTrue(engine.onUp(1045f, 1795f, screenW, screenH, false, enableBack = false) is CursorEngine.GestureAction.None)
        assertTrue(engine.onUp(1045f, 1795f, screenW, screenH, false, enableBack = true) is CursorEngine.GestureAction.Back)
    }
}