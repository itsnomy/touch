package com.itsnomy.touch

import android.view.KeyEvent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TouchKeyMapTest {
    @Test
    fun `maps arrow keys`() {
        assertEquals(TouchKeyAction.MOVE_LEFT, TouchKeyMap.actionFor(KeyEvent.KEYCODE_DPAD_LEFT))
        assertEquals(TouchKeyAction.MOVE_RIGHT, TouchKeyMap.actionFor(KeyEvent.KEYCODE_DPAD_RIGHT))
        assertEquals(TouchKeyAction.MOVE_UP, TouchKeyMap.actionFor(KeyEvent.KEYCODE_DPAD_UP))
        assertEquals(TouchKeyAction.MOVE_DOWN, TouchKeyMap.actionFor(KeyEvent.KEYCODE_DPAD_DOWN))
    }

    @Test
    fun `maps enter and space to click`() {
        assertEquals(TouchKeyAction.CLICK, TouchKeyMap.actionFor(KeyEvent.KEYCODE_ENTER))
        assertEquals(TouchKeyAction.CLICK, TouchKeyMap.actionFor(KeyEvent.KEYCODE_SPACE))
    }

    @Test
    fun `maps page keys to vertical scrolling`() {
        assertEquals(TouchKeyAction.SCROLL_UP, TouchKeyMap.actionFor(KeyEvent.KEYCODE_PAGE_UP))
        assertEquals(TouchKeyAction.SCROLL_DOWN, TouchKeyMap.actionFor(KeyEvent.KEYCODE_PAGE_DOWN))
    }

    @Test
    fun `maps volume keys to power menu`() {
        assertEquals(TouchKeyAction.POWER_MENU, TouchKeyMap.actionFor(KeyEvent.KEYCODE_VOLUME_UP))
        assertEquals(TouchKeyAction.POWER_MENU, TouchKeyMap.actionFor(KeyEvent.KEYCODE_VOLUME_DOWN))
    }

    @Test
    fun `unhandled keys return null`() {
        assertNull(TouchKeyMap.actionFor(KeyEvent.KEYCODE_A))
        assertNull(TouchKeyMap.actionFor(KeyEvent.KEYCODE_BACK))
        assertNull(TouchKeyMap.actionFor(KeyEvent.KEYCODE_HOME))
    }

    @Test
    fun `power menu triggers only on first key down`() {
        assertTrue(TouchKeyMap.shouldTriggerPowerMenu(KeyEvent.ACTION_DOWN, 0))
        assertFalse(TouchKeyMap.shouldTriggerPowerMenu(KeyEvent.ACTION_DOWN, 1))
        assertFalse(TouchKeyMap.shouldTriggerPowerMenu(KeyEvent.ACTION_UP, 0))
        assertFalse(TouchKeyMap.shouldTriggerPowerMenu(KeyEvent.ACTION_UP, 1))
    }

    @Test
    fun `pointer keys require overlay`() {
        for (action in TouchKeyAction.values()) {
            if (action == TouchKeyAction.POWER_MENU) {
                assertFalse(TouchKeyMap.requiresOverlay(action))
            } else {
                assertTrue(TouchKeyMap.requiresOverlay(action))
            }
        }
    }

    @Test
    fun `only power menu can run without overlay`() {
        for (action in TouchKeyAction.values()) {
            assertEquals(action == TouchKeyAction.POWER_MENU, TouchKeyMap.consumesWithoutOverlay(action))
        }
    }
}
