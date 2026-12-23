package com.headunit.launcher

import android.content.Context

/**
 * The way the car faced when it last stopped, kept on the device. Standing still the GPS has no direction, so a screen that starts
 * then (Android Auto plugged in at the lights, or before setting off) drew the arrow and the map any way round (original #670).
 */
object RestHeading {
    private const val FILE = "rest_heading"
    private const val NEAR_M = 60.0
    private var last: Pair<LL, Double>? = null
    private var loaded = false
    private var unsaved = false

    /** A new position: kept while driving, and written down once as the car slows to a stop. */
    @Synchronized fun note(ctx: Context, pos: LL, heading: Double, speed: Double) {
        if (speed > 2.5) { last = pos to heading; loaded = true; unsaved = true; return }
        val l = last ?: return
        // (the last few metres are rolled at walking pace)
        if (Geo.dist(l.first, pos) < NEAR_M) last = pos to l.second
        if (speed < 1.0 && unsaved) {
            unsaved = false
            val (p, h) = last ?: return
            ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().putString("at", "${p.lat},${p.lon},$h").apply()
        }
    }

    /** The heading to show standing at [pos], when the car last stopped about here. */
    @Synchronized fun at(ctx: Context, pos: LL): Double? {
        if (!loaded) { loaded = true; last = parse(ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE).getString("at", null)) }
        return near(last, pos)
    }

    internal fun parse(s: String?): Pair<LL, Double>? {
        val v = s?.split(',')?.mapNotNull { it.toDoubleOrNull() }?.takeIf { it.size == 3 } ?: return null
        return LL(v[0], v[1]) to v[2]
    }

    internal fun near(kept: Pair<LL, Double>?, pos: LL): Double? = kept?.takeIf { Geo.dist(it.first, pos) < NEAR_M }?.second
}
