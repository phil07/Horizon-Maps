package com.headunit.launcher

import org.json.JSONArray
import org.json.JSONObject

/**
 * Live traffic on the roads round you, running from one colour into the next instead of changing in a step (original #665; the route
 * line has it already). TomTom's tiles give a road as pieces of one level each: where two of them meet, a short line is laid over the
 * joint, coloured along its length. One layer for each pair of colours, as the map can't colour lines along their length one by one.
 */
internal object TrafficBlend {
    const val SOURCE = "traffic-blend"
    /** Stopped or closed, queuing, slow, flowing (as [MapExtras.trafficLayer] draws them). */
    val COLOURS = listOf("#8E1C1C", "#E03A32", "#F39A1E", "#2FB55A")
    val PAIRS = (0..3).flatMap { a -> (a + 1..3).map { b -> a to b } }
    /** How far the colours run into each other on each side of the joint, and the most of a short piece that may take. */
    private const val REACH_M = 70.0
    private const val SHARE = 0.45

    /** One piece of road: its colour (0 to 3), and the side of it the line is drawn on (1 right, -1 left, 0 the middle). */
    class Piece(val pts: List<LL>, val colour: Int, val side: Int)
    /** One joint: a line whose colour runs from [from] to [to] ([from] the lower of the two). */
    class Joint(val pts: List<LL>, val from: Int, val to: Int, val side: Int)

    /** [heavy]: only heavier traffic is shown, with the same steps as [MapExtras.trafficColour]. */
    fun colourOf(level: Double, closed: Boolean, heavy: Boolean = false): Int =
        if (closed || level < (if (heavy) 0.1 else 0.15)) 0 else if (level < (if (heavy) 0.25 else 0.4)) 1 else if (level < (if (heavy) 0.5 else 0.75)) 2 else 3

    private fun key(p: LL) = Math.round(p.lat * 1e5) * 100_000_000L + Math.round(p.lon * 1e5)

    fun joints(pieces: List<Piece>): List<Joint> {
        val starts = HashMap<Long, ArrayList<Piece>>()
        for (p in pieces) if (p.pts.size >= 2) starts.getOrPut(key(p.pts.first())) { ArrayList(2) } += p
        val out = ArrayList<Joint>()
        val seen = HashSet<String>()
        for (a in pieces) {
            if (a.pts.size < 2) continue
            val end = a.pts.last()
            val dir = Geo.bearing(a.pts[a.pts.size - 2], end)
            // the piece that carries straight on (at a junction several may start here)
            val b = starts[key(end)]?.filter { it !== a && it.side == a.side }?.minByOrNull { turn(dir, it) } ?: continue
            if (b.colour == a.colour || turn(dir, b) > 40.0) continue
            val reach = minOf(REACH_M, length(a.pts) * SHARE, length(b.pts) * SHARE)
            if (reach < 4.0) continue
            // (the same road is in two tiles where they overlap)
            if (!seen.add("${key(end)}|${Math.round(dir / 20)}|${a.side}")) continue
            val line = first(a.pts.asReversed(), reach).asReversed() + first(b.pts, reach).drop(1)
            out += if (a.colour < b.colour) Joint(line, a.colour, b.colour, a.side) else Joint(line.asReversed(), b.colour, a.colour, -a.side)
        }
        return out
    }

    private fun turn(dir: Double, p: Piece): Double = Math.abs(((Geo.bearing(p.pts[0], p.pts[1]) - dir + 540.0) % 360.0) - 180.0)
    private fun length(l: List<LL>): Double { var s = 0.0; for (i in 1 until l.size) s += Geo.dist(l[i - 1], l[i]); return s }

    /** The first [m] metres of [l]. */
    private fun first(l: List<LL>, m: Double): List<LL> {
        val out = arrayListOf(l[0]); var left = m
        for (i in 1 until l.size) {
            val d = Geo.dist(l[i - 1], l[i])
            if (d >= left) { val t = left / d; out += LL(l[i - 1].lat + (l[i].lat - l[i - 1].lat) * t, l[i - 1].lon + (l[i].lon - l[i - 1].lon) * t); return out }
            left -= d; out += l[i]
        }
        return out
    }

    fun geoJson(js: List<Joint>): String {
        val fs = JSONArray()
        for (j in js) {
            val co = JSONArray(); for (p in j.pts) co.put(JSONArray().put(p.lon).put(p.lat))
            fs.put(JSONObject().put("type", "Feature").put("geometry", JSONObject().put("type", "LineString").put("coordinates", co))
                .put("properties", JSONObject().put("p", "${j.from}${j.to}").put("s", j.side)))
        }
        return JSONObject().put("type", "FeatureCollection").put("features", fs).toString()
    }

    fun source(): JSONObject = JSONObject().put("type", "geojson").put("lineMetrics", true).put("data", JSONObject("{\"type\":\"FeatureCollection\",\"features\":[]}"))

    fun layerId(p: Pair<Int, Int>) = "traffic-blend-${p.first}${p.second}"

    /** The layers over the traffic: [base]'s width and offset, each with its own two colours along the line. */
    fun layers(base: JSONObject): List<JSONObject> = PAIRS.map { pr ->
        fun a(vararg x: Any) = JSONArray().also { r -> for (v in x) r.put(v) }
        fun off(px: Double) = a("*", a("get", "s"), px)
        JSONObject().put("id", layerId(pr)).put("type", "line").put("source", SOURCE).put("minzoom", 12)
            .put("filter", a("==", a("get", "p"), "${pr.first}${pr.second}"))
            .put("layout", JSONObject().put("line-join", "round").put("line-cap", "butt"))
            .put("paint", JSONObject().put("line-width", JSONArray(base.getJSONObject("paint").getJSONArray("line-width").toString()))
                .put("line-offset", a("interpolate", a("exponential", 1.5), a("zoom"), 9, off(0.8), 13, off(2.0), 16, off(5.0), 19, off(14.0)))
                .put("line-gradient", a("interpolate", a("linear"), a("line-progress"), 0, COLOURS[pr.first], 1, COLOURS[pr.second])))
    }
}
