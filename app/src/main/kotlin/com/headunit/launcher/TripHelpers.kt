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
