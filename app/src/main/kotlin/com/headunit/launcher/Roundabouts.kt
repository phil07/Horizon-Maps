package com.headunit.launcher

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sqrt

/**
 * The roundabouts on a route, from OpenStreetMap: each ring as drawn there (or the single point of a mini roundabout), fetched
 * once when a trip starts and kept on the device, so roads you know work without signal too.
 *
 * The turn card places a roundabout's exit by the arms the route comes in on and leaves by, as angles round its middle (like a
 * clock face: in from 9, out at 12 is three quarters round). The way the road comes in or goes out plays no part, so a slanted entry or
 * a bend just before the ring doesn't move the exit.
 */
object Roundabouts {
    /**
     * A ring: its pieces (one or more OSM ways, joined) and its middle. A mini roundabout: no pieces, [mini] true. [arms]: where
     * the roads off it are, as angles round its middle (the two carriageways of a divided road count as one); null when not known.
     * [inOnly]: those of them that only lead onto the ring, so are no way out; null when kept from before that was looked at.
     */
    class Ring(val id: Long, val centre: LL, val pieces: List<List<LL>>, val mini: Boolean, val arms: List<Double>? = null, val inOnly: List<Double>? = null) {
        val radius: Double = if (pieces.isEmpty()) 0.0 else pieces.flatten().maxOf { Geo.dist(centre, it) }
    }

    // ---- the way out, for the steps of a route ----

    private fun norm(a: Double) = ((a % 360.0) + 360.0) % 360.0
    /** A turn to the nearest eighth, as an exit seen from a way in of 0. */
    private fun exitOf(turn: Double) = norm(Math.round((norm(turn + 180.0) - 180.0) / 45.0) * 45.0)
    private fun isRing(s: Step) = s.maneuver.uppercase().startsWith("ROUNDABOUT")

    /**
     * The route's [steps] with each roundabout's way out measured in the route's own line [pts] (the ring in it), else as the route
     * gives it ([Step.rbOut] with a way in of 0). Without an exit number the direction said is the one that is shown.
     */
    fun measured(steps: List<Step>, pts: List<LL>, cum: DoubleArray, leftTraffic: Boolean): List<Step> = steps.mapIndexed { i, s ->
        if (!isRing(s)) return@mapIndexed s
        val arc = try { ringOnLine(pts, cum, s.off, -1.0, steps.getOrNull(i + 1)?.off?.minus(2.0) ?: Double.MAX_VALUE, leftTraffic) } catch (e: Exception) { null }
        val out = when { arc != null -> exitOf(if (leftTraffic) arc - 180.0 else 180.0 - arc); s.rbOut >= 0 -> exitOf(s.rbOut); else -> return@mapIndexed s }
        val man = if (s.roundExit > 0 || s.maneuver == "ROUNDABOUT_BACK") s.maneuver
            else if (out < 1.0) "ROUNDABOUT_CROSS" else if (out < 170.0) "ROUNDABOUT_RIGHT" else if (out < 190.0) "ROUNDABOUT_BACK" else "ROUNDABOUT_LEFT"
        s.copy(maneuver = man, rbIn = 0.0, rbOut = out)
    }

    private var armsKey: Any? = null
    private var arms: Turn? = null

    /** [s] with the ring's other roads, from the map, and its way out where the route's line didn't show one (a mini roundabout). */
    fun withArms(ctx: Context, r: Route, s: Step, leftTraffic: Boolean): Step {
        if (!isRing(s) || s.rbExits.isNotEmpty()) return s
        // (looked at again once the lookup for this route is done)
        val key = Triple(r, s.off, fetchedFor === r)
        if (key != armsKey) { armsKey = key; arms = try { turnAt(ctx, r, s.off, leftTraffic) } catch (e: Exception) { softFail(e); null } }
        val t = arms ?: return s
        if (s.rbIn < 0) return s.copy(rbIn = 0.0, rbOut = norm(t.turn), rbExits = t.others.map(::norm))
        // (only when its way out agrees with the one shown, so a different ring nearby is never drawn)
        val off = abs(norm(t.turn - (s.rbOut - s.rbIn) + 180.0) - 180.0)
        return if (off < 30.0) s.copy(rbExits = t.others.map { norm(it + s.rbIn) }) else s
    }

    /** The point [d] metres along a line ([cum]: the distance to each point) and the heading of the piece it is on. */
    fun pointOnLine(pts: List<LL>, cum: DoubleArray, d: Double): Pair<LL, Double> {
        var lo = 0; var hi = cum.size - 1
        while (lo < hi - 1) { val m = (lo + hi) ushr 1; if (cum[m] <= d) lo = m else hi = m }
        val seg = (cum[hi] - cum[lo]).takeIf { it > 0 } ?: 1.0
        val t = ((d - cum[lo]) / seg).coerceIn(0.0, 1.0)
        val a = pts[lo]; val b = pts[hi]
        return Pair(LL(a.lat + (b.lat - a.lat) * t, a.lon + (b.lon - a.lon) * t), Geo.bearing(a, b))
    }

    /**
     * How far round a roundabout the route goes, from the route line alone: a circle is laid through the stretch of the line on
     * the ring (about [e] to [x] metres along it), and the way in and the way out are read 20 m outside that circle (at most
     * 50 m along the line), as angles round its middle. Null when the stretch doesn't make a circle.
     *
     * [e] and [x] need not be exact. The circle starts from the middle of the stretch and grows along the line for as long as
     * the line stays on it: a way in that begins some metres before the ring used to be fitted in with it, which made the
     * circle too big and the exit look further to the right (straight on read as half right).
     */
    fun ringArc(pts: List<LL>, cum: DoubleArray, e: Double, x: Double, leftTraffic: Boolean): Double? {
        val len = cum.last()
        if (x - e < 6.0) return null
        val p0 = pointOnLine(pts, cum, e).first
        val kx = 111320.0 * cos(Geo.rad(p0.lat)); val ky = 110540.0
        fun xy(o: Double): DoubleArray { val p = pointOnLine(pts, cum, o.coerceIn(0.0, len)).first; return doubleArrayOf((p.lon - p0.lon) * kx, (p.lat - p0.lat) * ky) }
        var cx = 0.0; var cy = 0.0; var r = 0.0
        fun dc(q: DoubleArray) = sqrt((q[0] - cx).pow(2) + (q[1] - cy).pow(2))
        fun fit(a: Double, b: Double): Boolean {
            val ps = ArrayList<DoubleArray>()
            var o = a
            while (o <= b) { ps += xy(o); o += 1.0 }
            val n = ps.size
            if (n < 4) return false
            val mx = ps.sumOf { it[0] } / n; val my = ps.sumOf { it[1] } / n
            var suu = 0.0; var svv = 0.0; var suv = 0.0; var suuu = 0.0; var svvv = 0.0; var suvv = 0.0; var svuu = 0.0
            for (q in ps) {
                val u = q[0] - mx; val v = q[1] - my
                suu += u * u; svv += v * v; suv += u * v; suuu += u * u * u; svvv += v * v * v; suvv += u * v * v; svuu += v * u * u
            }
            val det = suu * svv - suv * suv
            if (abs(det) < 1e-6) return false
            val b1 = (suuu + suvv) / 2.0; val b2 = (svvv + svuu) / 2.0
            val uc = (b1 * svv - b2 * suv) / det; val vc = (b2 * suu - b1 * suv) / det
            r = sqrt(uc * uc + vc * vc + (suu + svv) / n)
            cx = mx + uc; cy = my + vc
            return r in 4.0..90.0
        }
        // the middle half of the stretch first (its ends may lie on the way in or out), then as far as the line keeps to the circle
        var a = e + (x - e) * 0.25; var b = x - (x - e) * 0.25
        for (pass in 0 until 4) {
            if (!fit(a, b)) return null
            val mid = (a + b) / 2.0
            var na = mid
            while (na > max(0.0, e - 60.0) && abs(dc(xy(na - 1.0)) - r) < 1.5) na -= 1.0
            var nb = mid
            while (nb < min(len, x + 60.0) && abs(dc(xy(nb + 1.0)) - r) < 1.5) nb += 1.0
            val same = abs(na - a) < 1.0 && abs(nb - b) < 1.0
            a = na; b = nb
            if (b - a < 6.0) return null
            if (same) break
        }
        if (!fit(a, b)) return null
        // (the stretch has to lie on the circle: a line that isn't a ring gives a circle it doesn't follow)
        var sq = 0.0; var cnt = 0
        var o = a
        while (o <= b) { sq += (dc(xy(o)) - r).pow(2); cnt++; o += 1.0 }
        if (cnt < 4 || sqrt(sq / cnt) > 1.5) return null
        fun ang(q: DoubleArray) = Geo.deg(atan2(q[1] - cy, q[0] - cx))
        fun round(from: Double, to: Double) = if (leftTraffic) ((from - to) % 360.0 + 360.0) % 360.0 else ((to - from) % 360.0 + 360.0) % 360.0
        // how far round the circle the line itself runs, in the ring's direction (a bend of the road the other way isn't a ring)
        var on = 0.0
        var pa = ang(xy(a)); o = a + 2.0
        while (o <= b) { val na = ang(xy(o)); val d = round(pa, na); on += if (d > 180.0) d - 360.0 else d; pa = na; o += 2.0 }
        if (on < 20.0) return null
        var oi = a
        while (oi > max(0.0, a - 50.0) && dc(xy(oi)) < r + 20.0) oi -= 2.0
        var oo = b
        while (oo < min(len, b + 50.0) && dc(xy(oo)) < r + 20.0) oo += 2.0
        val raw = round(ang(xy(oi)), ang(xy(oo)))
        if (on > 300.0 || ((raw < 30.0 || raw > 330.0) && on > 180.0)) return 360.0
        // the arms lie a little further round than the line runs on the ring (it joins past its arm and leaves before the next),
        // never less and not by much more: anything else is a bend that happened to fit a circle
        if (raw < 30.0 || raw > 330.0 || raw < on - 15.0 || raw > on + 110.0) return null
        return raw
    }

    /**
     * [ringArc] for a step of any route, whoever made it: the ring is found in the route's own line. [exitAt] is where the ring
     * is left when the route says so (otherwise below [entry]): without it, it's where the line stops turning round the ring.
     */
    fun ringOnLine(pts: List<LL>, cum: DoubleArray, entry: Double, exitAt: Double, limitAt: Double, leftTraffic: Boolean): Double? {
        if (pts.size < 2 || cum.size != pts.size) return null
        val e = entry.coerceIn(0.0, cum.last())
        val limit = minOf(cum.last(), e + 250.0, limitAt)
        if (limit <= e + 6.0) return null
        if (exitAt > e && exitAt <= limit) return ringArc(pts, cum, e, exitAt, leftTraffic)
        val out = lineLeaves(pts, cum, e, limit, leftTraffic) ?: return null
        return ringArc(pts, cum, e, out, leftTraffic)
    }

    /** Where (metres along the line) the line stops turning round the ring it comes onto at about [e]; null when it doesn't go round one before [limit]. */
    private fun lineLeaves(pts: List<LL>, cum: DoubleArray, e: Double, limit: Double, leftTraffic: Boolean): Double? {
        val step = 4.0
        val hs = ArrayList<Double>()
        var o = e
        while (o <= limit) { hs += pointOnLine(pts, cum, o).second; o += step }
        val sign = if (leftTraffic) 1.0 else -1.0
        fun dlt(a: Double, b: Double) = ((b - a + 540.0) % 360.0) - 180.0
        var turned = 0.0
        for (i in 0 until hs.size - 1) {
            val d = sign * dlt(hs[i], hs[i + 1])
            if (turned >= 15.0) {
                val still = i + 5 <= hs.size - 1 && (i until i + 5).all { j -> sign * dlt(hs[j], hs[j + 1]) <= 1.0 }
                if (d < -2.0 || still) return if (turned >= 30.0) e + i * step else null
            }
            if (d > 0) turned += d
        }
        return null
    }

    /**
     * Where the route has left the roundabout of the step at [entry] (metres along the route), the next step being at [nextAt]: from
     * the route's own line, else (a mini roundabout, or a way round that hardly bends) [UNMEASURED_M] after the step.
     */
    fun leftAt(pts: List<LL>, cum: DoubleArray, entry: Double, nextAt: Double, leftTraffic: Boolean): Double {
        val out = if (pts.size < 2 || cum.size != pts.size) null else lineLeaves(pts, cum, entry.coerceIn(0.0, cum.last()), minOf(cum.last(), entry + 250.0, nextAt), leftTraffic)
        return minOf(nextAt, out ?: (entry + UNMEASURED_M))
    }
    private const val UNMEASURED_M = 60.0

    private val rings = java.util.concurrent.ConcurrentHashMap<Long, Ring>()
    @Volatile private var loaded = false
    private const val FILE = "roundabouts2.json"
    private const val MAX_KEPT = 4000
    /** The way in and out are read where the route is this far outside the ring (past the funnels), at most [ARM_MAX_M] along it. */
    private const val ARM_OUT_M = 15.0
    private const val ARM_MAX_M = 40.0

    /** Rings already looked up for this trip, by route: the same route isn't asked again. */
    @Volatile private var fetchedFor: Any? = null

    private fun load(ctx: Context) {
        if (loaded) return
        synchronized(this) {
            if (loaded) return
            try {
                val f = java.io.File(ctx.filesDir, FILE)
                if (f.exists()) {
                    val a = JSONArray(f.readText())
                    for (i in 0 until a.length()) {
                        val o = a.getJSONObject(i)
                        val ps = o.optJSONArray("p") ?: JSONArray()
                        val pieces = (0 until ps.length()).map { k ->
                            val q = ps.getJSONArray(k)
                            (0 until q.length() / 2).map { j -> LL(q.getDouble(2 * j), q.getDouble(2 * j + 1)) }
                        }
                        val am = o.optJSONArray("a")
                        val arms = am?.let { q -> (0 until q.length()).map { q.getDouble(it) } }
                        val ins = o.optJSONArray("i")?.let { q -> (0 until q.length()).map { q.getDouble(it) } }
                        rings[o.getLong("id")] = Ring(o.getLong("id"), LL(o.getDouble("la"), o.getDouble("lo")), pieces, o.optBoolean("m", false), arms, ins)
                    }
                }
            } catch (e: Exception) { softFail(e) }
            loaded = true
        }
    }

    private fun save(ctx: Context) {
        try {
            val a = JSONArray()
            for (r in rings.values.take(MAX_KEPT)) {
                val o = JSONObject().put("id", r.id).put("la", r.centre.lat).put("lo", r.centre.lon).put("m", r.mini)
                val ps = JSONArray()
                for (pc in r.pieces) { val q = JSONArray(); for (p in pc) { q.put(p.lat); q.put(p.lon) }; ps.put(q) }
                o.put("p", ps)
                r.arms?.let { am -> val q = JSONArray(); for (x in am) q.put(x); o.put("a", q) }
                r.inOnly?.let { am -> val q = JSONArray(); for (x in am) q.put(x); o.put("i", q) }
                a.put(o)
            }
            val f = java.io.File(ctx.filesDir, FILE)
            val tmp = java.io.File(ctx.filesDir, "$FILE.tmp")
            tmp.writeText(a.toString())
            tmp.renameTo(f)
        } catch (e: Exception) { softFail(e) }
    }

    /**
     * Looks up the rings at the route's roundabout turns in one query (call off the main thread). Those already kept on the device
     * aren't asked again. Quietly does nothing without signal: the turn card then measures the ring from the route line.
     */
    fun fetchFor(ctx: Context, route: Route) {
        load(ctx)
        if (fetchedFor === route) return
        val at = route.steps.filter { it.maneuver.uppercase().startsWith("ROUNDABOUT") }.map { pointOnLine(route.pts, route.cum, it.off).first }
        if (at.isEmpty()) { fetchedFor = route; return }
        // (kept from before the arms were counted, or which of them only lead in: asked again once)
        val missing = at.filter { p -> ringNear(p).let { it?.arms == null || it.inOnly == null } }
        if (missing.isEmpty()) { fetchedFor = route; return }
        val ringQ = StringBuilder(); val miniQ = StringBuilder()
        for (p in missing.take(60)) {
            val c = String.format(java.util.Locale.US, "%.6f,%.6f", p.lat, p.lon)
            ringQ.append("way(around:90,$c)[\"junction\"~\"^(roundabout|circular)$\"];")
            miniQ.append("node(around:40,$c)[\"highway\"=\"mini_roundabout\"];")
        }
        // the rings, the mini roundabouts, and the roads that meet them (their arms)
        val q = "[out:json][timeout:25];($ringQ)->.r;($miniQ)->.m;node(w.r)->.rn;(way(bn.rn)[\"highway\"];way(bn.m)[\"highway\"];)->.a;(.r;.m;.a;);out geom;"
        val els = try { Overpass.query(q, 10000, 30000) } catch (e: Exception) { lastFetch = "lookup failed (${e.javaClass.simpleName})"; return }
        class W(val id: Long, val pts: List<LL>, val tags: JSONObject)
        val ringWays = ArrayList<W>(); val armWays = ArrayList<W>()
        val minis = ArrayList<Pair<Long, LL>>()
        for (i in 0 until els.length()) {
            val e = els.getJSONObject(i)
            val tags = e.optJSONObject("tags") ?: JSONObject()
            when (e.optString("type")) {
                "node" -> if (e.has("lat") && tags.optString("highway") == "mini_roundabout") minis += e.getLong("id") to LL(e.getDouble("lat"), e.getDouble("lon"))
                "way" -> {
                    val g = e.optJSONArray("geometry") ?: continue
                    val pts = (0 until g.length()).map { k -> val o = g.getJSONObject(k); LL(o.getDouble("lat"), o.getDouble("lon")) }
                    if (pts.size < 2) continue
                    val j = tags.optString("junction")
                    if (j == "roundabout" || j == "circular") ringWays += W(e.getLong("id"), pts, tags)
                    else if (!NOT_ARM.matches(tags.optString("highway"))) armWays += W(e.getLong("id"), pts, tags)
                }
            }
        }
        fun key(p: LL) = Math.round(p.lat * 1e7) * 31 + Math.round(p.lon * 1e7)
        // ways sharing an end are pieces of one ring
        val parent = IntArray(ringWays.size) { it }
        fun find(x: Int): Int { var a = x; while (parent[a] != a) { parent[a] = parent[parent[a]]; a = parent[a] }; return a }
        val byEnd = HashMap<Long, Int>()
        for ((i, w) in ringWays.withIndex()) for (end in listOf(w.pts.first(), w.pts.last())) {
            val k = key(end)
            val j = byEnd[k]
            if (j == null) byEnd[k] = i else parent[find(i)] = find(j)
        }
        for ((_, idx) in ringWays.indices.groupBy { find(it) }) {
            val ps = idx.map { ringWays[it].pts }
            val all = ps.flatten()
            // the middle: the centre of its outline (an even spread of points isn't guaranteed, so not their average)
            val c = LL((all.minOf { it.lat } + all.maxOf { it.lat }) / 2.0, (all.minOf { it.lon } + all.maxOf { it.lon }) / 2.0)
            val onRing = all.map { key(it) }.toHashSet()
            val raw = ArrayList<Arm>()
            for (w in armWays) for ((k, pt) in w.pts.withIndex()) if (key(pt) in onRing) {
                // the road leaves the ring here (a road that only touches the ring at a point along it counts once each way)
                if (k > 0 && key(w.pts[k - 1]) !in onRing) raw += Arm(angleAt(c, pt), w.tags, leadsIn(w.tags, true))
                if (k < w.pts.size - 1 && key(w.pts[k + 1]) !in onRing) raw += Arm(angleAt(c, pt), w.tags, leadsIn(w.tags, false))
            }
            val id = idx.minOf { ringWays[it].id }
            val arms = groupArms(raw)
            rings[id] = Ring(id, c, ps, false, arms.map { it.first }, arms.filter { it.second }.map { it.first })
        }
        for ((nid, pt) in minis) {
            val k0 = key(pt)
            val raw = ArrayList<Arm>()
            // a mini roundabout is one point: each road through it is an arm each way, pointing at its next point
            for (w in armWays) for ((k, q2) in w.pts.withIndex()) if (key(q2) == k0) {
                if (k > 0) raw += Arm(angleAt(pt, w.pts[k - 1]), w.tags, leadsIn(w.tags, true))
                if (k < w.pts.size - 1) raw += Arm(angleAt(pt, w.pts[k + 1]), w.tags, leadsIn(w.tags, false))
            }
            val arms = groupArms(raw)
            rings[-nid] = Ring(-nid, pt, emptyList(), true, arms.map { it.first }, arms.filter { it.second }.map { it.first })
        }
        fetchedFor = route
        lastFetch = "looked up ${missing.size} of ${at.size} on the route: ${ringWays.size} ring ways, ${minis.size} minis, ${armWays.size} roads; ${rings.size} kept"
        save(ctx)
    }

    /** What the last lookup and the last measure did, for the problem report. */
    @Volatile var lastFetch = ""
    @Volatile var lastNote = ""

    /** Roads that aren't arms: paths, tracks, access roads (a petrol station's way in isn't counted as an exit). */
    private val NOT_ARM = Regex("^(footway|cycleway|path|steps|pedestrian|track|bridleway|corridor|construction|proposed|service|platform|bus_stop|busway|elevator|escape|raceway|services|rest_area)$")

    /** [leadsIn]: a one-way road onto the ring. */
    internal class Arm(val angle: Double, val tags: JSONObject, val leadsIn: Boolean = false)

    /** Whether a road is one-way onto the ring; [endsHere]: it was drawn towards the ring. */
    internal fun leadsIn(tags: JSONObject, endsHere: Boolean) = when (tags.optString("oneway")) { "yes", "1", "true" -> endsHere; "-1", "reverse" -> !endsHere; else -> false }

    /** Angle of [p] round [c] in degrees (0 east, 90 north), from local metres. */
    private fun angleAt(c: LL, p: LL): Double {
        val kx = 111320.0 * cos(Math.toRadians(c.lat))
        return Math.toDegrees(atan2((p.lat - c.lat) * 110540.0, (p.lon - c.lon) * kx))
    }

    /**
     * The arms round a ring, with the two carriageways of a divided road (one-way, the same name or number, close together)
     * taken as one. Returns their angles in order round the ring, each with whether it only leads in (no way out there, original #636).
     */
    internal fun groupArms(raw: List<Arm>): List<Pair<Double, Boolean>> {
        if (raw.isEmpty()) return emptyList()
        val a = raw.sortedBy { (it.angle + 360.0) % 360.0 }
        fun gap(x: Arm, y: Arm) = (((y.angle - x.angle) % 360.0) + 360.0) % 360.0
        fun pair(x: Arm, y: Arm): Boolean {
            val g = gap(x, y)
            if (g > 60.0) return false
            val nx = x.tags.optString("name"); val ny = y.tags.optString("name")
            val rx = x.tags.optString("ref"); val ry = y.tags.optString("ref")
            val same = (nx.isNotBlank() && nx == ny) || (rx.isNotBlank() && rx == ry)
            val oneWay = x.tags.optString("oneway") == "yes" && y.tags.optString("oneway") == "yes"
            return same || (oneWay && g <= 50.0) || g < 12.0
        }
        // (an arm is at most its two carriageways: three roads in a row aren't run together)
        val groups = ArrayList<MutableList<Arm>>()
        for (arm in a) { val g = groups.lastOrNull(); if (g != null && g.size < 2 && pair(g.last(), arm)) g += arm else groups += mutableListOf(arm) }
        if (groups.size > 1 && groups.last().size < 2 && groups.first().size < 2 && pair(groups.last().last(), groups.first().first())) {
            groups.first().addAll(0, groups.last()); groups.removeAt(groups.size - 1)
        }
        // the arm sits in the middle of its carriageways: the way in meets the ring a little past that, the way out a little before
        return groups.map { g -> g.first().angle + gap(g.first(), g.last()) / 2.0 to g.all { it.leadsIn } }
    }

    /** The kept ring (or mini roundabout) at a roundabout turn at [p], if any. */
    private fun ringNear(p: LL): Ring? {
        var best: Ring? = null; var bestD = Double.MAX_VALUE
        for (r in rings.values) {
            val d = Geo.dist(p, r.centre)
            val reach = if (r.mini) 40.0 else r.radius + 60.0
            if (d < reach && d < bestD) { best = r; bestD = d }
        }
        return best
    }

    /** A roundabout as the turn card draws it: your [turn] (-90 a left, 0 straight on, 90 a right, 180 right round) and the other arms' turns. */
    class Turn(val turn: Double, val others: List<Double>)

    /**
     * The roundabout whose step is at [entry] metres along the route: the arm you come in on and the arm you leave by, as angles
     * round the ring's middle, to the nearest eighth of a turn. Each arm sits in the middle of its carriageways (from the map);
     * how the road leads in or out plays no part. Null when no ring is kept for it or the route doesn't touch it, so the
     * line-based measure is used instead.
     */
    fun turnAt(ctx: Context, route: Route, entry: Double, leftTraffic: Boolean): Turn? {
        load(ctx)
        if (route.pts.size < 2) return null
        val len = route.cum.last()
        val stepPt = pointOnLine(route.pts, route.cum, entry.coerceIn(0.0, len)).first
        val ring = ringNear(stepPt) ?: run { lastNote = "no ring kept near the turn (${rings.size} kept)"; return null }
        val c = ring.centre
        val kx = 111320.0 * cos(Math.toRadians(c.lat)); val ky = 110540.0
        fun xy(p: LL) = doubleArrayOf((p.lon - c.lon) * kx, (p.lat - c.lat) * ky)
        fun ang(p: LL): Double { val v = xy(p); return Math.toDegrees(atan2(v[1], v[0])) }
        val from = max(0.0, entry - 80.0)
        val to = min(len, entry + 300.0)
        if (to <= from + 5.0) return null
        val pIn: LL; val pOut: LL
        var onRing = 0.0
        if (ring.mini) {
            // a mini roundabout: where the route is 15 m before and after its point
            var bestO = -1.0; var bestD = Double.MAX_VALUE
            var o = from
            while (o <= to) { val d = Geo.dist(pointOnLine(route.pts, route.cum, o).first, c); if (d < bestD) { bestD = d; bestO = o }; o += 2.0 }
            if (bestO < 0 || bestD > 25.0) { lastNote = "mini roundabout ${Math.round(bestD)} m off the route"; return null }
            pIn = pointOnLine(route.pts, route.cum, max(0.0, bestO - 15.0)).first
            pOut = pointOnLine(route.pts, route.cum, min(len, bestO + 15.0)).first
        } else {
            // the stretch of the route that runs on the ring: where it first comes within a few metres of it, and where it leaves
            val segs = ring.pieces.flatMap { pc -> pc.zipWithNext().map { (a, b) -> xy(a) to xy(b) } }
            fun distToRing(p: LL): Double {
                val v = xy(p); var m = Double.MAX_VALUE
                for ((a, b) in segs) {
                    val dx = b[0] - a[0]; val dy = b[1] - a[1]
                    val l2 = dx * dx + dy * dy
                    val t = if (l2 <= 0.0) 0.0 else (((v[0] - a[0]) * dx + (v[1] - a[1]) * dy) / l2).coerceIn(0.0, 1.0)
                    val ex = a[0] + t * dx - v[0]; val ey = a[1] + t * dy - v[1]
                    m = min(m, sqrt(ex * ex + ey * ey))
                }
                return m
            }
            var join = -1.0; var leave = -1.0; var nearest = Double.MAX_VALUE
            var o = from
            while (o <= to) {
                val d = distToRing(pointOnLine(route.pts, route.cum, o).first)
                nearest = min(nearest, d)
                if (d < 8.0) { if (join < 0) join = o; leave = o } else if (join >= 0 && o - leave > 12.0) break
                o += 2.0
            }
            if (join < 0 || leave - join < 4.0) { lastNote = "route doesn't run on the ring (nearest ${Math.round(nearest)} m)"; return null }
            onRing = leave - join
            // a little way out along each arm (where the route is 15 m outside the ring, at most 40 m along it), to tell which arm it is
            val outR = ring.radius + ARM_OUT_M
            var oi = join
            while (oi > max(0.0, join - ARM_MAX_M) && Geo.dist(pointOnLine(route.pts, route.cum, oi).first, c) < outR) oi -= 2.0
            var oo = leave
            while (oo < min(len, leave + ARM_MAX_M) && Geo.dist(pointOnLine(route.pts, route.cum, oo).first, c) < outR) oo += 2.0
            pIn = pointOnLine(route.pts, route.cum, max(0.0, oi)).first
            pOut = pointOnLine(route.pts, route.cum, min(len, oo)).first
        }
        val aIn = ang(pIn); val aOut = ang(pOut)
        fun off(a: Double, b: Double) = Math.abs(((a - b + 540.0) % 360.0) - 180.0)
        val arms = ring.arms.orEmpty()
        val armIn = arms.minByOrNull { off(it, aIn) }?.takeIf { off(it, aIn) < 50.0 }
        val armOut = arms.minByOrNull { off(it, aOut) }?.takeIf { off(it, aOut) < 50.0 }
        val byArms = armIn != null && armOut != null
        val a0 = if (byArms) armIn!! else aIn
        val a1 = if (byArms) armOut!! else aOut
        // how far round from the way in, in the ring's direction
        fun round(a: Double) = if (leftTraffic) ((a0 - a) % 360.0 + 360.0) % 360.0 else ((a - a0) % 360.0 + 360.0) % 360.0
        val circ = 2.0 * Math.PI * max(ring.radius, 5.0)
        val raw = round(a1)
        val whole = (byArms && armIn == armOut) || ((raw < 30.0 || raw > 330.0) && (ring.mini || onRing > circ * 0.5))
        fun eighth(a: Double) = (Math.round(a / 45.0) * 45.0)
        val arc = if (whole) 360.0 else eighth(raw).coerceIn(45.0, 315.0)
        fun turnOf(arcDeg: Double) = if (leftTraffic) arcDeg - 180.0 else 180.0 - arcDeg
        val others = if (!byArms) emptyList() else arms.filter { it != armIn && it != armOut && it !in ring.inOnly.orEmpty() }
            .map { eighth(round(it)) }.filter { it in 45.0..315.0 && it != arc }.distinct().map { turnOf(it) }
        lastNote = (if (ring.mini) "mini" else "ring r=${Math.round(ring.radius)} m") + ", ${arms.size} arms at " + arms.joinToString("/") { Math.round((it + 360.0) % 360.0).toString() } +
            "; route in ${Math.round((aIn + 360.0) % 360.0)} out ${Math.round((aOut + 360.0) % 360.0)}; " + (if (byArms) "by arms" else "by route (no arm matched)") +
            "; round ${Math.round(raw)} shown ${Math.round(arc)}"
        return Turn(turnOf(arc), others)
    }
}
