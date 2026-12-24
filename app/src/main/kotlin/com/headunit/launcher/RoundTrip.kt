package com.headunit.launcher

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/** What a round trip should be like: so many seconds or metres, setting off towards [dir] (degrees; null: anywhere), over small roads or not. */
class TourWish(val secs: Double?, val metres: Double?, val dir: Int?, val curvy: Boolean)

/** A round trip on offer. */
class Tour(val name: String, val len: Double, val secs: Double, val track: GpxTrack)

/**
 * Round trips that end where they start (Settings aside, from the More menu). A circle that starts and ends at the driver gives a few points
 * to pass; the route through them is as long as the roads make it, so the circle is made larger or smaller until it fits.
 */
internal object RoundTrip {
    /** Roads are about this much longer than the circle through the same points. */
    private const val WINDING = 1.3
    /** The speed a time is turned into a first distance with (m/s): about 55 km/h, or 47 on small roads. */
    private fun guess(curvy: Boolean) = if (curvy) 13.0 else 15.3
    const val MAX_M = 600_000.0

    /** The circle's radius for a trip like [w], for the first try. */
    fun radius(w: TourWish): Double = ((w.metres ?: (w.secs!! * guess(w.curvy))).coerceIn(5_000.0, MAX_M)) / WINDING / (2 * PI)

    /** The radius to try next, from what the route came to; null when it is near enough (12 %). */
    fun next(radius: Double, w: TourWish, len: Double, secs: Double): Double? {
        val ratio = if (w.metres != null) len / w.metres else secs / w.secs!!
        return if (ratio <= 0.0 || abs(ratio - 1.0) <= 0.12) null else radius / ratio.coerceIn(0.4, 2.5)
    }

    fun move(p: LL, deg: Double, m: Double): LL {
        val a = Math.toRadians(deg)
        return LL(p.lat + m * cos(a) / 110_574.0, p.lon + m * sin(a) / (111_320.0 * cos(Math.toRadians(p.lat)).coerceAtLeast(0.1)))
    }

    /** Three points on a circle through [start] whose middle lies towards [dir], in the order they are passed: [right] turning right all the way, or left. */
    fun corners(start: LL, dir: Double, radius: Double, right: Boolean): List<LL> {
        val mid = move(start, dir, radius)
        // (seen from the middle the start lies the other way)
        return listOf(90.0, 180.0, 270.0).map { move(mid, dir + 180.0 + (if (right) it else -it), radius) }
    }

    /** Which ways to try: three round the compass, or three close to the one asked for. */
    fun ways(dir: Int?): List<Pair<Double, Boolean>> =
        if (dir == null) listOf(0.0 to true, 120.0 to true, 240.0 to true) else listOf(dir.toDouble() to true, dir - 30.0 to false, dir + 30.0 to true)

    /** "Norden", "Südwesten"…: the compass point of [deg]. */
    fun compass(deg: Double): String {
        val i = Math.floorMod(Math.round(deg / 45.0).toInt(), 8)
        return if (Lang.de) listOf("Norden", "Nordosten", "Osten", "Südosten", "Süden", "Südwesten", "Westen", "Nordwesten")[i]
        else listOf("north", "north-east", "east", "south-east", "south", "south-west", "west", "north-west")[i]
    }

    /** One round trip towards [way] from [route], which gives the route through some points (null: none found). At most three routes are asked for. */
    fun plan(start: LL, w: TourWish, way: Pair<Double, Boolean>, id: String, route: (List<LL>, Double) -> Route?): Tour? {
        var radius = radius(w); var best: Route? = null; var off = Double.MAX_VALUE
        for (k in 0 until 3) {
            val r = route(corners(start, way.first, radius, way.second), radius) ?: break
            if (r.pts.size < 10) break
            val miss = abs((if (w.metres != null) r.len / w.metres else r.time / w.secs!!) - 1.0)
            if (miss < off) { best = r; off = miss }
            radius = next(radius, w, r.len, r.time) ?: break
        }
        // (over half as long again, or not even half: that isn't what was asked for)
        val r = best?.takeIf { off <= 0.5 } ?: return null
        val name = Lang.t("Rundtour nach ", "Round trip ") + compass(way.first)
        return Tour(name, r.len, r.time, GpxTrack(id, name, r.len, System.currentTimeMillis(), r.pts, "", r.pts.first()))
    }
}
