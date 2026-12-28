package com.headunit.launcher

import kotlin.math.abs

/** How far the following camera turns in one frame. */
internal object CameraTurn {
    /** The most it turns in a second (degrees) when it's to be quick: by the phone's compass, or with the compass button. */
    const val QUICK = 140.0

    /**
     * The turn for a frame of [dt] seconds with [off] degrees to go. [soft]: small differences hardly count, so the wheel's little
     * movements don't swing the map; [quick]: asked for by you rather than by the road; [most]: the most degrees in a second.
     */
    fun step(off: Double, dt: Double, soft: Boolean, quick: Boolean, most: Double): Double {
        var d = off
        if (soft) { val f = (abs(d) / 9.0).coerceIn(0.0, 1.0); d *= f * f * (3 - 2 * f) }
        return (d * (1.0 - Math.exp(-dt / (if (quick) 0.3 else 1.05)))).coerceIn(-most * dt, most * dt)
    }
}
