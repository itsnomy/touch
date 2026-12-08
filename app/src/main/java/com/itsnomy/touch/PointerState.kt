package com.itsnomy.touch

internal class PointerState {
    var x: Float = 0f
        private set
    var y: Float = 0f
        private set
    var width: Float = 0f
        private set
    var height: Float = 0f
        private set

    private var initialized = false

    fun setBounds(width: Float, height: Float) {
        val safeWidth = if (width.isFinite()) width.coerceAtLeast(0f) else 0f
        val safeHeight = if (height.isFinite()) height.coerceAtLeast(0f) else 0f

        if (!initialized) {
            x = safeWidth / 2f
            y = safeHeight / 2f
            initialized = true
        }

        this.width = safeWidth
        this.height = safeHeight
        clamp()
    }

    fun move(dx: Float, dy: Float) {
        if (!dx.isFinite() || !dy.isFinite()) return
        x += dx
        y += dy
        clamp()
    }

    private fun clamp() {
        val maxX = (width - 1f).coerceAtLeast(0f)
        val maxY = (height - 1f).coerceAtLeast(0f)
        x = x.coerceIn(0f, maxX)
        y = y.coerceIn(0f, maxY)
    }
}
