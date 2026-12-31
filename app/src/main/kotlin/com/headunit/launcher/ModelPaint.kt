package com.headunit.launcher

/**
 * The colours of your own 3D model on the map: the map's drawing takes one colour for each corner and no pictures, so every corner takes
 * its colour from the picture where it lies. (Each part took the average of its whole picture, and a model with all its colours in one
 * picture came out grey, the original's #870.)
 */
internal object ModelPaint {
    /** A picture's pixels (ARGB), row by row. */
    class Picture(val w: Int, val h: Int, val px: IntArray)

    private fun wrap(t: Float, n: Int): Int = if (t.isNaN() || t.isInfinite()) 0 else ((t - Math.floor(t.toDouble()).toFloat()) * n).toInt().coerceIn(0, n - 1)
    private val linear = FloatArray(256) { Math.pow(it / 255.0, 2.2).toFloat() }

    /**
     * The colour of each corner, red green blue (linear, as the files' colours are): [tri] three corners to a triangle, [uv] where each of
     * the [n] corners lies in [pic]. Read a little inside each triangle, not on its rim: pictures leave dark gaps between the pieces. A corner
     * that no triangle uses, or only see-through ones, is null-coloured (negative).
     */
    fun corners(tri: IntArray, uv: FloatArray, n: Int, pic: Picture): FloatArray {
        val sum = FloatArray(n * 3); val hits = IntArray(n)
        var t = 0
        while (t + 2 < tri.size) {
            val c = t; t += 3
            if ((0..2).any { tri[c + it] !in 0 until n }) continue
            val mu = (uv[tri[c] * 2] + uv[tri[c + 1] * 2] + uv[tri[c + 2] * 2]) / 3f
            val mv = (uv[tri[c] * 2 + 1] + uv[tri[c + 1] * 2 + 1] + uv[tri[c + 2] * 2 + 1]) / 3f
            for (k in 0..2) {
                val i = tri[c + k]
                for (s in IN) {
                    val p = pic.px[wrap(uv[i * 2 + 1] + (mv - uv[i * 2 + 1]) * s, pic.h) * pic.w + wrap(uv[i * 2] + (mu - uv[i * 2]) * s, pic.w)]
                    if ((p ushr 24) < 32) continue
                    sum[i * 3] += linear[(p shr 16) and 255]; sum[i * 3 + 1] += linear[(p shr 8) and 255]; sum[i * 3 + 2] += linear[p and 255]; hits[i]++
                }
            }
        }
        for (i in 0 until n) for (k in 0..2) sum[i * 3 + k] = if (hits[i] == 0) -1f else sum[i * 3 + k] / hits[i]
        return sum
    }
    /** How far from the corner towards the triangle's middle the picture is read. */
    private val IN = floatArrayOf(0.15f, 0.4f, 0.7f)
}
