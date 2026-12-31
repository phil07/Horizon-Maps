package com.headunit.launcher

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * A rest at a stop on the way: once a stop is reached and the car has stood there for a while, the directions and rerouting wait until you
 * drive off again (or press Continue). Driving past a stop, or a short wait beside it, changes nothing. One for each [NavEngine].
 */
internal class StopPause {
    /** A stop reached: the [no]th of [of]. */
    class Reached(val place: Place, val no: Int, val of: Int)

    /** The stop you're resting at, or null while driving. */
    var on by mutableStateOf<Reached?>(null)
        private set
    /** Reached, but not standing there (yet). */
    private var near: Reached? = null
    private var stoodSince = 0L
    private var at: LL? = null
    private var moving = 0
    private var done = 0
    private var trip: LL? = null

    /** [place] is reached, with [left] more stops after it, on the trip to [dest]. */
    fun reached(place: Place, left: Int, dest: LL?) {
        if (dest != trip) { reset(); trip = dest }
        done++
        near = Reached(place, done, done + left); stoodSince = 0L
    }

    /** A new position. True when it is this that ends the rest: the trip goes on. ([still]: standing, whatever small speed the GPS makes up.) */
    fun tick(pos: LL, speed: Double, still: Boolean, acc: Double, now: Long, speedKnown: Boolean, dest: LL?): Boolean {
        if (dest != trip) { reset(); trip = dest; return false }
        if (on == null) {
            val n = near ?: return false
            if (Geo.dist(pos, n.place.pos) > LEFT_M) { near = null; return false }
            if (!still && speed >= 1.0) { stoodSince = 0L; return false }
            if (stoodSince == 0L) stoodSince = now
            else if (now - stoodSince >= STAND_MS) { on = n; near = null; at = pos; moving = 0 }
            return false
        }
        // walking off with the phone, or the GPS wandering in a car park, isn't driving
        val away = Geo.dist(at ?: pos, pos)
        moving = if (speed > DRIVE_MPS && acc <= 40.0) moving + 1 else 0
        if (moving >= 2 && away > maxOf(25.0, acc) || !speedKnown && away > 200.0) { go(); return true }
        return false
    }

    /** Carry on (the Continue button). */
    fun go() { on = null; near = null; at = null; moving = 0; stoodSince = 0L }

    fun reset() { go(); done = 0; trip = null }

    companion object {
        const val STAND_MS = 20_000L
        /** Further than this from the stop without having stood there: you drove past it. */
        const val LEFT_M = 500.0
        const val DRIVE_MPS = 2.8
    }
}
