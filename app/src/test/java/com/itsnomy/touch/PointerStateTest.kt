package com.itsnomy.touch

import org.junit.Assert.assertEquals
import org.junit.Test

class PointerStateTest {
    @Test
    fun `starts centered when bounds are first set`() {
        val pointer = PointerState()

        pointer.setBounds(100f, 200f)

        assertEquals(50f, pointer.x)
        assertEquals(100f, pointer.y)
    }

    @Test
    fun `moves in each direction`() {
        val pointer = PointerState()
        pointer.setBounds(100f, 100f)
        pointer.setBounds(100f, 100f)

        pointer.move(-10f, 0f)
        assertEquals(40f, pointer.x)
        pointer.move(10f, 0f)
        assertEquals(50f, pointer.x)
        pointer.move(0f, -10f)
        assertEquals(40f, pointer.y)
        pointer.move(0f, 10f)
        assertEquals(50f, pointer.y)
    }

    @Test
    fun `clamps at all four edges`() {
        val pointer = PointerState()
        pointer.setBounds(100f, 100f)

        pointer.move(-1000f, -1000f)
        assertEquals(0f, pointer.x)
        assertEquals(0f, pointer.y)

        pointer.move(1000f, 0f)
        assertEquals(99f, pointer.x)
        pointer.move(0f, 1000f)
        assertEquals(99f, pointer.y)
    }

    @Test
    fun `reclamps when bounds shrink`() {
        val pointer = PointerState()
        pointer.setBounds(100f, 100f)
        pointer.move(1000f, 1000f)

        pointer.setBounds(50f, 60f)

        assertEquals(49f, pointer.x)
        assertEquals(59f, pointer.y)
    }

    @Test
    fun `reclamps after screen rotation without recentering`() {
        val pointer = PointerState()
        pointer.setBounds(100f, 200f)
        pointer.move(1000f, 1000f)

        pointer.setBounds(200f, 100f)

        assertEquals(99f, pointer.x)
        assertEquals(99f, pointer.y)
    }

    @Test
    fun `retained clamped coordinates can move when bounds reexpand`() {
        val pointer = PointerState()
        pointer.setBounds(100f, 100f)
        pointer.move(1000f, 1000f)
        pointer.setBounds(50f, 50f)

        pointer.setBounds(100f, 100f)

        assertEquals(49f, pointer.x)
        assertEquals(49f, pointer.y)
    }

    @Test
    fun `zero size bounds clamp to origin`() {
        val pointer = PointerState()
        pointer.setBounds(100f, 100f)
        pointer.move(100f, 100f)

        pointer.setBounds(0f, 0f)

        assertEquals(0f, pointer.x)
        assertEquals(0f, pointer.y)
    }

    @Test
    fun `nonfinite bounds are sanitized`() {
        val pointer = PointerState()

        pointer.setBounds(Float.NaN, Float.POSITIVE_INFINITY)

        assertEquals(0f, pointer.width)
        assertEquals(0f, pointer.height)
        assertEquals(0f, pointer.x)
        assertEquals(0f, pointer.y)
    }

    @Test
    fun `nonfinite movement is ignored`() {
        val pointer = PointerState()
        pointer.setBounds(100f, 100f)

        pointer.move(Float.NaN, Float.NEGATIVE_INFINITY)

        assertEquals(50f, pointer.x)
        assertEquals(50f, pointer.y)
    }
}
