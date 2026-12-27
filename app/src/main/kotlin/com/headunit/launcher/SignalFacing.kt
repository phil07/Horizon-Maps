package com.headunit.launcher

/** Which way a traffic light on the map faces: the direction (degrees) in which the traffic it's for comes up to it. */
internal object SignalFacing {
    /** A road round the light, its points as latitude, longitude; a one-way road runs the way it's driven. */
    class Road(val pts: DoubleArray, val oneway: Boolean)

    /**
     * On a route: the way the route comes up to the light [off] metres along it. A light mapped right at the turn faced the road after it
     * (original #749), as the route's nearest piece there can be the one behind the corner.
     */
    fun onRoute(pts: List<LL>, cum: DoubleArray, off: Double): Double? {
        if (pts.size < 2) return null
        val to = at(pts, cum, off - 2.0); val from = at(pts, cum, off - 22.0)
        if (Geo.dist(from, to) > 2.0) return Geo.bearing(from, to)
        return Geo.bearing(pts[0], at(pts, cum, Math.min(8.0, cum[pts.size - 1])))
    }

    private fun at(pts: List<LL>, cum: DoubleArray, off: Double): LL {
        val o = off.coerceIn(0.0, cum[pts.size - 1])
        val i = (1 until pts.size - 1).firstOrNull { cum[it] >= o } ?: (pts.size - 1)
        val l = cum[i] - cum[i - 1]; val t = if (l < 0.01) 1.0 else (o - cum[i - 1]) / l
        return LL(pts[i - 1].lat + (pts[i].lat - pts[i - 1].lat) * t, pts[i - 1].lon + (pts[i].lon - pts[i - 1].lon) * t)
    }

    private class Way(val road: Int, val d: Double, val dir: Double)

    /**
     * Off a route: along the road the light [p] is on. A one-way road says it itself (the other carriageway's lights show you their backs);
     * on a two-way road the light is on this side of the junction it's for; one right in the middle of a junction faces [me].
     * Null when no road is near.
     */
    fun offRoute(p: LL, roads: List<Road>, me: LL?): Double? {
        val kx = Math.cos(Math.toRadians(p.lat)) * 111320.0; val ky = 110574.0
        val ways = ArrayList<Way>()
        for ((n, r) in roads.withIndex()) {
            var best: Way? = null
            for (i in 0 until r.pts.size / 2 - 1) {
                val ax = (r.pts[2 * i + 1] - p.lon) * kx; val ay = (r.pts[2 * i] - p.lat) * ky
                val bx = (r.pts[2 * i + 3] - p.lon) * kx; val by = (r.pts[2 * i + 2] - p.lat) * ky
                if ((ax > REACH && bx > REACH) || (ax < -REACH && bx < -REACH) || (ay > REACH && by > REACH) || (ay < -REACH && by < -REACH)) continue
                val dx = bx - ax; val dy = by - ay; val l2 = dx * dx + dy * dy
                if (l2 < 0.01) continue
                val t = (-(ax * dx + ay * dy) / l2).coerceIn(0.0, 1.0)
                val d = Math.hypot(ax + dx * t, ay + dy * t)
                // (at a corner of the road: the piece before it, which leads up to the light)
                if (d < REACH && (best == null || d < best.d - 0.05)) best = Way(n, d, (Math.toDegrees(Math.atan2(dx, dy)) + 360.0) % 360.0)
            }
            best?.let { ways += it }
        }
        val near = ways.minByOrNull { it.d } ?: return null
        val you = me?.takeIf { Geo.dist(it, p) > 3.0 }?.let { Geo.bearing(it, p) }
        // right in the middle of a junction: of the roads there, the one you'd come up to it on
        val here = ways.filter { it.d < near.d + 1.5 }
        if (here.any { across(it.dir, near.dir) }) {
            val dirs = here.flatMap { if (roads[it.road].oneway) listOf(it.dir) else listOf(it.dir, (it.dir + 180.0) % 360.0) }
            return if (you == null) dirs.first() else dirs.minByOrNull { turn(it, you) }
        }
        if (roads[near.road].oneway) return near.dir
        val back = (near.dir + 180.0) % 360.0
        // the nearest road crossing or joining this one, ahead (above 0) or behind
        val ux = Math.sin(Math.toRadians(near.dir)); val uy = Math.cos(Math.toRadians(near.dir))
        var junction = Double.NaN
        for ((n, r) in roads.withIndex()) if (n != near.road) for (i in 0 until r.pts.size / 2 - 1) {
            val ax = (r.pts[2 * i + 1] - p.lon) * kx; val ay = (r.pts[2 * i] - p.lat) * ky
            val vx = (r.pts[2 * i + 3] - p.lon) * kx - ax; val vy = (r.pts[2 * i + 2] - p.lat) * ky - ay
            val l = Math.hypot(vx, vy)
            if (l < 0.5 || Math.hypot(ax, ay) > JUNCTION + l) continue
            val dir = Math.toDegrees(Math.atan2(vx, vy))
            if (!across(dir, near.dir)) continue
            val den = ux * vy - uy * vx
            val s = (ax * vy - ay * vx) / den                 // metres along our road
            val q = (ax * uy - ay * ux) / den * l              // metres along the other one
            // (a side road can end a little short of the middle of ours)
            if (Math.abs(s) <= JUNCTION && q in -4.0..l + 4.0 && (junction.isNaN() || Math.abs(s) < Math.abs(junction))) junction = s
        }
        if (!junction.isNaN()) return if (junction >= 0) near.dir else back
        // a crossing for people on foot, say: towards you
        return if (you == null || turn(near.dir, you) <= 90.0) near.dir else back
    }

    private const val REACH = 15.0
    private const val JUNCTION = 45.0
    private fun turn(a: Double, b: Double) = Math.abs(((a - b) % 360.0 + 540.0) % 360.0 - 180.0)
    private fun across(a: Double, b: Double) = turn(a, b) in 30.0..150.0
}
