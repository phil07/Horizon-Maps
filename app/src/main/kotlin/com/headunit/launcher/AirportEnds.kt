package com.headunit.launcher

import android.content.Context

/**
 * Where a trip to an airport should end. Its place in the map is its middle, on the runway as often as not, and the nearest road to that
 * can be a track on the far side of the airfield. The route goes to the front of the terminal instead, where the road and the car park are:
 * from a list in the app (assets/airports.txt, made by tools/airports.py), so it needs no signal and no other service.
 */
internal object AirportEnds {
    private val word = Regex("airport|flughafen|aéroport|aeroport|aeropuerto|aeroporto|luchthaven|lufthavn|flygplats|lentoasema|lotnisko|letiště|letisko|repülőtér|havalimanı|havaalanı|аэропорт|аеропорт|αεροδρ|空港|机场|機場|공항",
        RegexOption.IGNORE_CASE)
    // (a hotel or a street called after the airport is where it says)
    private val other = Regex("hotel|parking|parkplatz|parkhaus|straße|strasse|street|road|avenue|station|bahnhof|terminal|ホテル|駐車|駅", RegexOption.IGNORE_CASE)

    fun isAirport(p: Place): Boolean = word.containsMatchIn(p.name) && !other.containsMatchIn(p.name)

    /** An airport's middle and the front of each of its terminals. */
    class Airport(val mid: LL, val fronts: List<LL>)

    /** This near a terminal's front it is that terminal that was picked. */
    private const val NEAR = 300.0
    /** The middle of an airport can be this far from where another map has it. */
    private const val SAME = 3000.0
    /** This near an airport's own middle the place is the airport, whatever it's called. */
    private const val MIDDLE = 150.0

    fun parse(lines: Sequence<String>): List<Airport> = lines.filter { it.isNotBlank() }.map { l ->
        val v = l.trim().split(' ').map { it.toInt() }
        fun at(i: Int) = LL((v[0] + v[i]) / 1e5, (v[1] + v[i + 1]) / 1e5)
        Airport(LL(v[0] / 1e5, v[1] / 1e5), (2 until v.size - 1 step 2).map { at(it) })
    }.toList()

    @Volatile private var known: List<Airport>? = null
    private fun list(ctx: Context): List<Airport> = known ?: synchronized(this) {
        known ?: (try { ctx.assets.open("airports.txt").bufferedReader().useLines { parse(it) } } catch (e: Exception) { softFail(e); emptyList() }).also { known = it }
    }

    /** The front of the terminal to go to for [p], out of [all]; null: stay with the place itself (no airport, or already at a terminal). */
    fun front(p: Place, all: List<Airport>): LL? {
        val near = all.filter { Math.abs(it.mid.lat - p.pos.lat) < 0.05 && Geo.dist(it.mid, p.pos) < SAME }.minByOrNull { Geo.dist(it.mid, p.pos) } ?: return null
        if (!isAirport(p) && (Geo.dist(near.mid, p.pos) > MIDDLE || other.containsMatchIn(p.name))) return null
        return near.fronts.minByOrNull { Geo.dist(it, p.pos) }?.takeIf { Geo.dist(it, p.pos) > NEAR }
    }
    /** (An entrance the search gave is kept, except where TomTom has no proper roads to have found one on.) */
    fun front(ctx: Context, p: Place): LL? = if (p.onStreet && TomTomCover.has(p.pos)) null else front(p, list(ctx))
}
