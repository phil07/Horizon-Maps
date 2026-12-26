package com.headunit.launcher

import android.content.Context

/**
 * The last stretch of a route that stops well short of the destination: a downloaded area that ends just before it, over a border say (the
 * original's #731, a kilometre from the house), or an online route to a road TomTom doesn't know or takes for closed. The rest is planned on
 * OpenStreetMap's roads, on the device, and put on the end, so the route goes all the way.
 */
internal object RouteTail {
    /** Further than this it isn't the last stretch but a good part of the trip: planned again as a whole instead. */
    const val FAR = 8000.0
    /** A route may end this far (in metres) from the destination: big car parks, stations and farms are that far from a road. */
    const val GAP = 150.0
    /** How far back along the route a better place to leave it is looked for. */
    private const val BACK = 4000.0

    /** How far [r] ends from [to], in metres, when that is too far; else null. */
    fun gap(r: Route, to: LL): Double? = r.pts.lastOrNull()?.let { Geo.dist(it, to) }?.takeIf { it > GAP }

    /** Whether [tail] really gets there, without going a long way round for it. */
    fun good(tail: Route, to: LL, gap: Double): Boolean {
        val end = tail.pts.lastOrNull() ?: return false
        return tail.pts.size >= 2 && Geo.dist(end, to) < minOf(100.0, gap / 2) && tail.len < gap * 6 + 2000.0
    }

    /** Where [tail], begun at the end of [r], first goes back along [r]: metres along [r], or null when it goes on from its end. */
    fun backTo(r: Route, tail: Route): Double? {
        val from = r.cum.indexOfFirst { it >= r.cum.last() - BACK }.coerceAtLeast(0)
        var back: Double? = null; var i = 0; var misses = 0
        while (i < tail.pts.size && misses < 3) {
            val p = tail.pts[i++]
            var best = 15.0; var at = -1.0
            for (k in from until r.pts.size - 1) {
                val d = Geo.segDist(p, r.pts[k], r.pts[k + 1])
                if (d < best) { best = d; at = minOf(r.cum[k + 1], r.cum[k] + Geo.dist(r.pts[k], p)) }
            }
            if (at < 0) misses++ else { misses = 0; if (at < (back ?: (r.cum.last() - 30.0))) back = at }
        }
        return back
    }

    /** [r] as far as its point [idx], then [tail], which begins there. All that is known about the part of [r] kept stays with it. */
    fun attach(r: Route, idx: Int, tail: Route): Route {
        val cut = r.cum[idx]; val whole = r.cum.last()
        val pts = ArrayList<LL>(r.pts.subList(0, idx + 1))
        for (p in tail.pts) if (Geo.dist(pts.last(), p) > 0.5) pts += p
        val cum = DoubleArray(pts.size)
        for (i in 1 until pts.size) cum[i] = if (i <= idx) r.cum[i] else cum[i - 1] + Geo.dist(pts[i - 1], pts[i])
        val shift = cum.last() - tail.cum.last()
        val steps = r.steps.filter { it.off < cut - 1.0 && !it.maneuver.startsWith("ARRIVE") } +
            tail.steps.filter { it.maneuver != "DEPART" }.map { it.copy(off = maxOf(cut, it.off + shift)) }
        val share = if (whole > 0) cut / whole else 0.0
        val all = r.segmentTimes.size == r.pts.size - 1
        val time = (if (all) r.segmentTimes.take(idx).sum() else r.time * share) + tail.time
        val n = Route(pts, cum, steps, cum.last(), time, r.delay * share, r.lanes.filter { it.end <= cut },
            if (r.sev.isEmpty()) r.sev else IntArray(pts.size - 1) { if (it < idx) r.sev.getOrElse(it) { 0 } else 0 })
        fun kept(l: List<Pair<Double, Double>>) = l.filter { it.first < cut }.map { it.first to minOf(it.second, cut) }
        if (all) {
            val m = maxOf(1.0, cum.last() - cut)
            n.segmentTimes = DoubleArray(pts.size - 1) { if (it < idx) r.segmentTimes[it] else tail.time * (cum[it + 1] - cum[it]) / m }
        }
        n.freeFlow = r.freeFlow * share + tail.freeFlow
        n.delays = r.delays.filter { it.end <= cut }; n.limits = r.limits.filter { it.off < cut }.map { LimitSec(it.off, minOf(it.end, cut), it.ms) }
        n.tunnels = kept(r.tunnels); n.closed = kept(r.closed); n.closedInc = kept(r.closedInc); n.vignette = r.vignette?.let { kept(it) }
        n.incidents = r.incidents; n.lorry = r.lorry; n.from = r.from; n.noLive = r.noLive; n.simpler = r.simpler; n.mainRoads = r.mainRoads; n.minorM = r.minorM
        n.toll = r.toll; n.tollIn = r.tollIn; n.tollParts = r.tollParts.filter { it.off < cut }; n.noToll = r.noToll
        n.tail = cum.last() - cut
        return n
    }

    // the stretches worked out lately, by their two ends (null: there is no way): the route is asked for again every few minutes on the way
    private val known = object : LinkedHashMap<String, Pair<Route?, Long>>(16, 0.75f, true) {
        override fun removeEldestEntry(e: MutableMap.MutableEntry<String, Pair<Route?, Long>>?) = size > 40
    }

    private fun plan(ctx: Context, from: LL, to: LL, heading: Double, online: Boolean): Route? {
        val key = listOf(from.lat, from.lon, to.lat, to.lon).joinToString(",") { Math.round(it * 1e5).toString() } + "," + Math.round(heading / 10) + Vehicle.sized
        val now = System.currentTimeMillis()
        synchronized(known) { known[key]?.takeIf { now - it.second < (if (it.first != null) 3600_000L else 300_000L) }?.let { return it.first } }
        val r = try {
            if (OfflineRouter.installed(ctx) && OfflineRouter.areaFor(ctx, from, to) != null) OfflineRouter.routes(ctx, from, to, emptyList(), heading).firstOrNull()
            else RoadPieces.need(ctx, listOf(from, to), net = online)?.let { need ->
                // (a small download at most, and not a long wait for it: the route is wanted now)
                if (need.missing.isNotEmpty() && (!online || need.bytes > RoadPieces.ASK_OVER && !RoadPieces.unmetered(ctx))) null
                else { RoadPieces.fetch(ctx, need, { System.currentTimeMillis() - now < 20_000L }); OfflineRouter.pieceRoutes(ctx, from, to, emptyList(), heading).firstOrNull() }
            }
        } catch (e: Exception) { null }
        synchronized(known) { known[key] = r to now }
        return r
    }

    /** [r], with its missing end added when there is one and OpenStreetMap has a way. Fetches if it must: background threads only. */
    fun complete(ctx: Context, r: Route, to: LL, online: Boolean): Route {
        val gap = gap(r, to)?.takeIf { it < FAR } ?: return r
        // (planning the stretch says whether that one ended short, not this route)
        val short = OfflineRouter.endsShort
        return try { completed(ctx, r, to, gap, online) } finally { OfflineRouter.endsShort = short }
    }

    private fun completed(ctx: Context, r: Route, to: LL, gap: Double, online: Boolean): Route {
        val end = r.pts.last()
        val on = plan(ctx, end, to, -1.0, online)?.takeIf { good(it, to, gap) } ?: return r
        // (the route is left a little before its end, going the right way, so the turn there is announced too; when the way on turns back
        // along the route first, a little before where it leaves it)
        val back = backTo(r, on) ?: r.cum.last()
        val i = r.cum.indexOfLast { it <= back - 100.0 }.coerceAtLeast(0)
        val dir = if (i + 1 < r.pts.size) Geo.bearing(r.pts[i], r.pts[i + 1]) else -1.0
        val early = plan(ctx, r.pts[i], to, dir, online)?.takeIf { it.pts.size >= 2 && Geo.dist(it.pts.last(), to) < 100.0 && Geo.dist(it.pts.first(), r.pts[i]) < 40.0 && it.len <= (r.cum.last() - r.cum[i]) + on.len }
        return if (early != null) attach(r, i, early) else attach(r, r.pts.lastIndex, on)
    }
}
