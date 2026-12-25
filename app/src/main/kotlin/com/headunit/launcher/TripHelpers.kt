package com.headunit.launcher

import org.json.JSONArray
import org.json.JSONObject

/** The order of stops with the shortest way through them, and the route with the least jams. */
internal object TripHelpers {
    /** [stops] in the order that makes the way from [from] through all of them to [to] shortest, as the crow flies. Up to 9 of them. */
    fun order(from: LL, stops: List<LL>, to: LL): List<Int> {
        val n = stops.size
        if (n < 2 || n > 9) return stops.indices.toList()
        val d = Array(n) { i -> DoubleArray(n) { k -> Geo.dist(stops[i], stops[k]) } }
        val cost = Array(1 shl n) { DoubleArray(n) { Double.MAX_VALUE } }; val prev = Array(1 shl n) { IntArray(n) { -1 } }
        for (i in 0 until n) cost[1 shl i][i] = Geo.dist(from, stops[i])
        for (set in 1 until (1 shl n)) for (i in 0 until n) {
            val c = cost[set][i]; if (c == Double.MAX_VALUE) continue
            for (k in 0 until n) if (set and (1 shl k) == 0) { val s = set or (1 shl k); val v = c + d[i][k]; if (v < cost[s][k]) { cost[s][k] = v; prev[s][k] = i } }
        }
        var set = (1 shl n) - 1
        var at = (0 until n).minBy { cost[set][it] + Geo.dist(stops[it], to) }
        val out = ArrayList<Int>()
        while (at >= 0) { out += at; val p = prev[set][at]; set = set xor (1 shl at); at = p }
        return out.reversed()
    }

    fun length(from: LL, stops: List<LL>, to: LL): Double = (listOf(from) + stops + to).zipWithNext { a, b -> Geo.dist(a, b) }.sum()

    /** The one of these routes ([times], [delays] in seconds) that stands in jams least: it may take up to 15 minutes or a quarter longer than the quickest, and must save 5 minutes of jam at least. */
    fun leastJam(times: List<Double>, delays: List<Double>): Int {
        if (times.isEmpty()) return 0
        val quick = times.min(); val most = quick + minOf(15 * 60.0, quick * 0.25)
        val i = times.indices.filter { times[it] <= most }.minBy { delays[it] * 1000 + times[it] / 1000 }
        return if (delays[0] - delays[i] >= 300.0) i else 0
    }
}

/** A trip put aside on the phone: the car's screen opens it when it's connected next, within a day. */
internal object KeptTrip {
    class Trip(val dest: Place, val stops: List<Place>, val via: String, val at: Long)
    private const val KEEP_MS = 24 * 3600_000L

    private fun json(p: Place) = JSONObject().put("n", p.name).put("s", p.sub).put("a", p.pos.lat).put("o", p.pos.lon)
    private fun place(o: JSONObject) = Place(o.getString("n"), o.optString("s"), LL(o.getDouble("a"), o.getDouble("o")))
    fun text(t: Trip): String = JSONObject().put("d", json(t.dest)).put("s", JSONArray(t.stops.map { json(it) })).put("v", t.via).put("t", t.at).toString()
    fun parse(s: String, now: Long): Trip? = try {
        val o = JSONObject(s); val a = o.getJSONArray("s")
        Trip(place(o.getJSONObject("d")), (0 until a.length()).map { place(a.getJSONObject(it)) }, o.optString("v"), o.getLong("t")).takeIf { now - it.at in 0..KEEP_MS }
    } catch (e: org.json.JSONException) { null }

    /** The trip that is waiting, once: it's taken off. */
    fun take(p: Prefs): Trip? { val s = p.s(PreferenceKeys.PLANNED_TRIP, ""); if (s.isEmpty()) return null; p.put(PreferenceKeys.PLANNED_TRIP, ""); return parse(s, System.currentTimeMillis()) }
}
