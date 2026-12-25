package com.headunit.launcher

/** How far ahead the hazard strip looks: about 1 km in town, 2 km on country roads and 3 km on motorways, where a fixed 3 km was too crowded in town (original #718). */
internal object HazardReach {
    /** The step (1, 2 or 3) for [kmh], coming from step [now]: it only changes a little past each limit, so the strip doesn't jump back and forth. */
    fun step(kmh: Double, now: Int): Int {
        val up = if (kmh > 100.0) 3 else if (kmh > 65.0) 2 else 1
        val down = if (kmh > 88.0) 3 else if (kmh > 53.0) 2 else 1
        return if (now !in 1..3) up else now.coerceIn(up, down)
    }

    fun metres(step: Int, imperial: Boolean): Double = if (imperial) (if (step >= 3) 3219.0 else if (step == 2) 1609.0 else 805.0) else step * 1000.0

    fun label(step: Int, imperial: Boolean): String = if (imperial) (if (step >= 3) "2 mi" else if (step == 2) "1 mi" else "0.5 mi") else "$step km"

    /** One item of a kind for each sixteenth of the strip (an icon's width), counted along the route so they stay put as you drive. [items] nearest first. */
    fun <T> thin(items: List<T>, reach: Double, kind: (T) -> String, off: (T) -> Double): List<T> =
        items.distinctBy { kind(it) + Math.floor(off(it) / (reach / 16.0)).toLong() }
}
