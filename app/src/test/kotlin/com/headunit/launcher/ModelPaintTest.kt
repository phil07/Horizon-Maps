package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ModelPaintTest {
    private val red = 0xFFFF0000.toInt(); private val blue = 0xFF0000FF.toInt()
    /** Left half red, right half blue. */
    private val pic = ModelPaint.Picture(8, 8, IntArray(64) { if (it % 8 < 4) red else blue })

    @Test fun eachPartOfOnePictureKeepsItsOwnColour() {
        val uv = floatArrayOf(0f, 0f, 0.5f, 0f, 0f, 1f, 0.5f, 0f, 1f, 0f, 1f, 1f)
        val c = ModelPaint.corners(intArrayOf(0, 1, 2, 3, 4, 5), uv, 6, pic)
        for (i in 0..2) { assertEquals(1f, c[i * 3], 0.01f); assertEquals(0f, c[i * 3 + 2], 0.01f) }
        for (i in 3..5) { assertEquals(0f, c[i * 3], 0.01f); assertEquals(1f, c[i * 3 + 2], 0.01f) }
    }

    @Test fun placesOutsideThePictureRepeatIt() {
        val c = ModelPaint.corners(intArrayOf(0, 1, 2), floatArrayOf(-1f, 3f, -0.6f, 3f, -1f, 3.4f), 3, pic)
        for (i in 0..2) assertEquals(1f, c[i * 3], 0.01f)
    }

    @Test fun cornersWithoutAColourSaySo() {
        val clear = ModelPaint.Picture(1, 1, intArrayOf(0))
        assertTrue(ModelPaint.corners(intArrayOf(0, 1, 2), FloatArray(6), 3, clear).all { it < 0f })
        assertTrue(ModelPaint.corners(intArrayOf(0, 1, 9), FloatArray(6), 3, pic).all { it < 0f })
    }
}
