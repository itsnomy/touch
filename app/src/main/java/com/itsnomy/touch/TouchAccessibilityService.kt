package com.itsnomy.touch

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.accessibilityservice.GestureDescription
import android.content.Context
import android.content.res.Configuration
import android.graphics.PixelFormat
import android.graphics.Path
import android.provider.Settings
import android.util.Log
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent

private data class KeyEventKey(val deviceId: Int, val source: Int, val keyCode: Int)

class TouchAccessibilityService : AccessibilityService() {
    private val pointerState = PointerState()
    private val pressedKeys = mutableSetOf<KeyEventKey>()

    private var pointerView: PointerView? = null
    private var pointerParams: WindowManager.LayoutParams? = null

    override fun onServiceConnected() {
        super.onServiceConnected()
        connected = true

        serviceInfo = serviceInfo.apply {
            flags = flags or AccessibilityServiceInfo.FLAG_REQUEST_FILTER_KEY_EVENTS
        }

        syncBounds()
        ensurePointer()
    }

    override fun onKeyEvent(event: KeyEvent): Boolean {
        val keyCode = event.keyCode
        val keyAction = TouchKeyMap.actionFor(keyCode) ?: return false
        val eventKey = KeyEventKey(event.deviceId, event.source, keyCode)

        if (event.action == KeyEvent.ACTION_UP) {
            return pressedKeys.remove(eventKey)
        }
        if (event.action != KeyEvent.ACTION_DOWN) return false

        if (keyAction == TouchKeyAction.POWER_MENU) {
            val alreadyConsumed = pressedKeys.contains(eventKey)
            if (event.repeatCount != 0) return alreadyConsumed
            pressedKeys.add(eventKey)
            requestPowerMenu()
            return true
        }

        val alreadyConsumed = pressedKeys.contains(eventKey)
        if (alreadyConsumed) {
            ensurePointer()
            if (canUsePointer()) handlePointerKeyDown(keyAction, event.repeatCount)
            return true
        }
        if (event.repeatCount != 0) return false

        ensurePointer()
        if (!canUsePointer()) return false

        pressedKeys.add(eventKey)
        handlePointerKeyDown(keyAction, event.repeatCount)
        return true
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit

    override fun onInterrupt() = Unit

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        syncBounds()
        ensurePointer()
    }

    override fun onDestroy() {
        connected = false
        pressedKeys.clear()
        removePointer()
        super.onDestroy()
    }

    private fun handlePointerKeyDown(action: TouchKeyAction, repeatCount: Int) {
        when (action) {
            TouchKeyAction.MOVE_LEFT -> move(-pointerStepPx, 0f)
            TouchKeyAction.MOVE_RIGHT -> move(pointerStepPx, 0f)
            TouchKeyAction.MOVE_UP -> move(0f, -pointerStepPx)
            TouchKeyAction.MOVE_DOWN -> move(0f, pointerStepPx)
            TouchKeyAction.CLICK -> if (repeatCount == 0) clickAtPointer()
            TouchKeyAction.SCROLL_UP -> if (repeatCount == 0) scroll(TouchKeyAction.SCROLL_UP)
            TouchKeyAction.SCROLL_DOWN -> if (repeatCount == 0) scroll(TouchKeyAction.SCROLL_DOWN)
            TouchKeyAction.POWER_MENU -> Unit
        }
    }

    private fun move(dx: Float, dy: Float) {
        syncBounds()
        pointerState.move(dx, dy)
        renderPointer()
    }

    private fun clickAtPointer() {
        syncBounds()
        renderPointer()

        val x = pointerState.x
        val y = pointerState.y
        val path = Path().apply {
            moveTo(x, y)
            lineTo(x, y)
        }

        dispatchPath(path, CLICK_DURATION_MS, "click")
    }

    private fun scroll(action: TouchKeyAction) {
        syncBounds()
        renderPointer()

        val height = pointerState.height
        if (height <= 0f) return

        val startX = pointerState.x
        val startY = pointerState.y
        val distance = scrollDistancePx
        val endY = when (action) {
            TouchKeyAction.SCROLL_DOWN -> startY - distance
            TouchKeyAction.SCROLL_UP -> startY + distance
            else -> startY
        }.coerceIn(0f, height)

        if (endY == startY) return

        val path = Path().apply {
            moveTo(startX, startY)
            lineTo(startX, endY)
        }

        dispatchPath(path, SCROLL_DURATION_MS, "scroll")
    }

    private fun dispatchPath(path: Path, durationMs: Long, label: String) {
        try {
            val gesture = GestureDescription.Builder()
                .addStroke(GestureDescription.StrokeDescription(path, 0, durationMs))
                .build()

            if (!dispatchGesture(gesture, null, null)) {
                Log.w(TAG, "Android did not accept $label gesture")
            }
        } catch (e: RuntimeException) {
            Log.w(TAG, "Android rejected $label gesture", e)
        }
    }

    private fun requestPowerMenu() {
        try {
            if (!performGlobalAction(GLOBAL_ACTION_POWER_DIALOG)) {
                Log.w(TAG, "Android did not accept power-menu action")
            }
        } catch (e: RuntimeException) {
            Log.w(TAG, "Android rejected power-menu action", e)
        }
    }

    private fun ensurePointer() {
        if (!Settings.canDrawOverlays(this)) {
            removePointer()
            return
        }

        syncBounds()
        if (pointerView != null) {
            renderPointer()
            return
        }

        val view = PointerView(this)
        val params = WindowManager.LayoutParams(
            pointerSizePx,
            pointerSizePx,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.LEFT
            x = pointerState.x.toInt()
            y = pointerState.y.toInt()
        }

        try {
            windowManager().addView(view, params)
            pointerView = view
            pointerParams = params
            renderPointer()
        } catch (e: RuntimeException) {
            Log.w(TAG, "Could not add pointer overlay", e)
            removePointer()
        }
    }

    private fun renderPointer() {
        val view: View = pointerView ?: return
        val params = pointerParams ?: return
        if (!Settings.canDrawOverlays(this)) {
            removePointer()
            return
        }

        params.x = pointerState.x.toInt()
        params.y = pointerState.y.toInt()

        try {
            windowManager().updateViewLayout(view, params)
        } catch (e: RuntimeException) {
            Log.w(TAG, "Could not update pointer overlay", e)
            removePointer()
        }
    }

    private fun removePointer() {
        val view = pointerView
        if (view != null) {
            try {
                windowManager().removeView(view)
            } catch (e: RuntimeException) {
                Log.w(TAG, "Could not remove pointer overlay", e)
            }
        }
        pointerView = null
        pointerParams = null
    }

    private fun canUsePointer(): Boolean =
        Settings.canDrawOverlays(this) && pointerView != null

    private fun syncBounds() {
        val metrics = resources.displayMetrics
        pointerState.setBounds(metrics.widthPixels.toFloat(), metrics.heightPixels.toFloat())
    }

    private fun windowManager(): WindowManager =
        getSystemService(Context.WINDOW_SERVICE) as WindowManager

    private val pointerStepPx: Float
        get() = dp(POINTER_STEP_DP)

    private val scrollDistancePx: Float
        get() = dp(SCROLL_DISTANCE_DP)

    private val pointerSizePx: Int
        get() = dp(POINTER_SIZE_DP).toInt().coerceAtLeast(1)

    private fun dp(value: Int): Float = value * resources.displayMetrics.density

    companion object {
        private const val TAG = "TouchAccessibility"
        private const val POINTER_STEP_DP = 24
        private const val SCROLL_DISTANCE_DP = 240
        private const val POINTER_SIZE_DP = 32
        private const val CLICK_DURATION_MS = 50L
        private const val SCROLL_DURATION_MS = 200L

        @Volatile
        private var connected = false

        fun isConnected(): Boolean = connected
    }
}

