package com.itsnomy.touch

import android.view.KeyEvent

internal enum class TouchKeyAction {
    MOVE_LEFT,
    MOVE_RIGHT,
    MOVE_UP,
    MOVE_DOWN,
    CLICK,
    SCROLL_UP,
    SCROLL_DOWN,
    POWER_MENU,
}

internal object TouchKeyMap {
    fun actionFor(keyCode: Int): TouchKeyAction? = when (keyCode) {
        KeyEvent.KEYCODE_DPAD_LEFT -> TouchKeyAction.MOVE_LEFT
        KeyEvent.KEYCODE_DPAD_RIGHT -> TouchKeyAction.MOVE_RIGHT
        KeyEvent.KEYCODE_DPAD_UP -> TouchKeyAction.MOVE_UP
        KeyEvent.KEYCODE_DPAD_DOWN -> TouchKeyAction.MOVE_DOWN
        KeyEvent.KEYCODE_ENTER -> TouchKeyAction.CLICK
        KeyEvent.KEYCODE_SPACE -> TouchKeyAction.CLICK
        KeyEvent.KEYCODE_PAGE_UP -> TouchKeyAction.SCROLL_UP
        KeyEvent.KEYCODE_PAGE_DOWN -> TouchKeyAction.SCROLL_DOWN
        KeyEvent.KEYCODE_VOLUME_UP -> TouchKeyAction.POWER_MENU
        KeyEvent.KEYCODE_VOLUME_DOWN -> TouchKeyAction.POWER_MENU
        else -> null
    }

    fun shouldTriggerPowerMenu(action: Int, repeatCount: Int): Boolean =
        action == KeyEvent.ACTION_DOWN && repeatCount == 0

    fun requiresOverlay(action: TouchKeyAction): Boolean =
        action != TouchKeyAction.POWER_MENU

    fun consumesWithoutOverlay(action: TouchKeyAction): Boolean =
        action == TouchKeyAction.POWER_MENU
}
