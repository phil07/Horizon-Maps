package com.headunit.launcher

import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot

/**
 * About what the motorway tolls of a route in Portugal cost for a car: each stretch between two exits (or gantry) has its own price, and
 * its own spot on the motorway in the price file ([TollFile]); those the route passes are added up. No Android in here, so it's unit tested.
 */
internal object PortugalTolls {
    /** How near the route passes the spot of a price it pays. */
    private const val NEAR_M = 60.0
    /** The route data's toll stretches may begin or end this far from a spot. */
    private const val SLACK_M = 500.0
    /** Near a spot again within this far along the route is still the same time past it. */
    private const val SAME_PASS_M = 1500.0
    /** Toll road abroad that's too short to matter. */
    private const val ABROAD_M = 500.0

    /** [at]: the spot, or one for each carriageway where they run apart. [heading]: paid in this direction only. */
    class Spot(val eur: Double, val at: List<LL>, val heading: Double? = null)
    class Prices(val updated: String, val spots: List<Spot>)

    /** In the box round mainland Portugal, which holds some of Spain too. */
    fun inPortugal(p: LL) = p.lat in 36.9..42.2 && p.lon in -9.6..-6.1

    /** A country as TomTom writes it (PRT; two letters in case it ever does). */
    fun isPortugal(country: String) = country == "PRT" || country == "PT"

    /** Reads the price file; null when it isn't one this version understands. */
    fun read(text: String): Prices? = try {
        val o = org.json.JSONObject(text)
        val points = o.getJSONArray("points"); val oneway = o.getJSONArray("oneway")
        if (o.getInt("format") != 1) null
        else Prices(o.getString("updated"), (0 until points.length()).map { n ->
            val p = points.getJSONArray(n)
            Spot(p.getDouble(0), (1 until p.length() step 2).map { LL(p.getDouble(it), p.getDouble(it + 1)) })
        } + (0 until oneway.length()).map { n -> oneway.getJSONArray(n).let { Spot(it.getDouble(0), listOf(LL(it.getDouble(1), it.getDouble(2))), it.getDouble(3)) } })
    } catch (e: Exception) { null }

    /**
     * What the [tolls] stretches of the route [pts] cost ([cum]: metres along it); [countries] are its stretches by country. Null when it has
     * no toll in Portugal. Tolls in Spain or France on the way aren't known: the sum is then said to be only a part.
     */
    fun cost(prices: Prices, pts: List<LL>, cum: DoubleArray, tolls: List<ItalyTolls.Span>, countries: List<ItalyTolls.Span>): ItalyTolls.Cost? {
        if (pts.size < 2) return null
        val here = countries.filter { isPortugal(it.name) }
        val stretches = tolls.map { ItalyTolls.Span(it.from.coerceIn(0, pts.lastIndex), it.to.coerceIn(0, pts.lastIndex)) }.filter { it.to > it.from }
        if (stretches.none { s -> here.any { s.from < it.to && s.to > it.from } }) return null
        val cents = prices.spots.sumOf { Math.round(it.eur * 100) * passes(it, pts, cum, stretches) }
        val onToll = BooleanArray(pts.size).also { for (s in stretches) for (i in s.from until s.to) it[i] = true }
        val abroad = (0 until pts.lastIndex).sumOf { i -> if (onToll[i] && here.none { i >= it.from && i < it.to }) cum[i + 1] - cum[i] else 0.0 }
        return ItalyTolls.Cost(cents / 100.0, abroad > ABROAD_M)
    }

    /** How many times the route pays at [s] (there and back is twice). */
    private fun passes(s: Spot, pts: List<LL>, cum: DoubleArray, tolls: List<ItalyTolls.Span>): Int {
        val mLat = 111195.0
        val c = cos(Math.toRadians(s.at[0].lat))
        var times = 0
        var lastAt = Double.NEGATIVE_INFINITY
        for (i in 0 until pts.lastIndex) {
            val a = pts[i]; val b = pts[i + 1]
            val dx = (b.lon - a.lon) * mLat * c; val dy = (b.lat - a.lat) * mLat
            val near = s.at.any { p ->
                val d = NEAR_M / mLat
                if ((a.lat < p.lat - d && b.lat < p.lat - d) || (a.lat > p.lat + d && b.lat > p.lat + d)) return@any false
                val ax = (a.lon - p.lon) * mLat * c; val ay = (a.lat - p.lat) * mLat
                val len2 = dx * dx + dy * dy
                val t = if (len2 > 0.0) (-(ax * dx + ay * dy) / len2).coerceIn(0.0, 1.0) else 0.0
                hypot(ax + t * dx, ay + t * dy) <= NEAR_M
            }
            if (!near) continue
            if (s.heading != null) {
                val h = Math.toDegrees(atan2(dx, dy))
                if (abs(((h - s.heading) % 360 + 540) % 360 - 180) > 60) continue
            }
            if (tolls.none { cum[i + 1] > cum[it.from] - SLACK_M && cum[i] < cum[it.to] + SLACK_M }) continue
            if (cum[i] - lastAt > SAME_PASS_M) times++
            lastAt = cum[i + 1]
        }
        return times
    }
}
