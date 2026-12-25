package com.headunit.launcher

import org.json.JSONArray
import org.json.JSONObject
import java.time.Instant
import java.util.Locale

/**
 * Park and ride: car parks outside the town on your way in, and the buses and trains from there to where you're going. The car parks are
 * OpenStreetMap's, the connections Transitous' (transitous.org, run by volunteers for free, open apps): asked for only when you ask.
 */
internal object ParkRide {
    class Spot(val pos: LL, val name: String, val spaces: Int, val fee: Boolean)
    /** [start], [end]: when you set off from the car park and get there; [lines]: "U6", "S1"...; [walkSecs]: on foot in all. */
    class Ride(val start: Long, val end: Long, val lines: List<String>, val walkSecs: Long)
    class Option(val spot: Spot, val driveSecs: Double, val ride: Ride)

    private const val NEAREST = 1_200.0
    private const val FARTHEST = 20_000.0

    /** Blocking, throws. */
    fun spots(dest: LL): List<Spot> = read(Overpass.query(String.format(Locale.US,
        "[out:json][timeout:20];nwr(around:%.0f,%.6f,%.6f)[\"amenity\"=\"parking\"][\"park_ride\"][\"park_ride\"!=\"no\"];out tags center 200;", FARTHEST, dest.lat, dest.lon), 8_000, 22_000, 3))

    fun read(els: JSONArray): List<Spot> = (0 until els.length()).mapNotNull { els.optJSONObject(it) }.mapNotNull { e ->
        val t = e.optJSONObject("tags") ?: return@mapNotNull null
        val c = e.optJSONObject("center") ?: e
        if (!c.has("lat") || Regex("private|no|permit|residents|employees").matches(t.optString("access")) || t.optString("park_ride") == "hov") return@mapNotNull null
        Spot(LL(c.getDouble("lat"), c.getDouble("lon")), t.optString("name").ifBlank { "Park+Ride" }, t.optString("capacity").toIntOrNull() ?: 0, t.optString("fee").let { it.isNotBlank() && it != "no" })
    }

    /** Three to look at more closely: on the way in, at different distances from [dest]. */
    fun pick(all: List<Spot>, from: LL, dest: LL): List<Spot> {
        val direct = Geo.dist(from, dest)
        fun detour(s: Spot) = Geo.dist(from, s.pos) + Geo.dist(s.pos, dest) - direct
        // (bigger ones first where two are as good: a small one is full early)
        val ok = all.filter { val d = Geo.dist(it.pos, dest); d in NEAREST..FARTHEST && d < direct * 0.9 && detour(it) < 8_000.0 }.sortedBy { detour(it) - minOf(it.spaces, 1000) }
        val out = ArrayList<Spot>()
        fun add(s: Spot?) { if (s != null && out.size < 3 && out.none { Geo.dist(it.pos, s.pos) < 1_000.0 }) out += s }
        for (band in listOf(NEAREST..6_000.0, 6_000.0..12_000.0, 12_000.0..FARTHEST)) add(ok.firstOrNull { Geo.dist(it.pos, dest) in band })
        for (s in ok) add(s)
        return out
    }

    /** The connection that gets there first when you can set off from [p] at [at]. Blocking, throws. */
    fun ride(p: LL, dest: LL, at: Long): Ride? = first(Http.text(String.format(Locale.US,
        "https://api.transitous.org/api/v5/plan?fromPlace=%.6f,%.6f&toPlace=%.6f,%.6f&time=%s&numItineraries=3&detailedTransfers=false", p.lat, p.lon, dest.lat, dest.lon,
        Instant.ofEpochSecond(at / 1000)), headers = Http.CONTACT, connectMs = 8_000, readMs = 15_000, what = "Transitous"))

    fun first(body: String): Ride? {
        val a = JSONObject(body).optJSONArray("itineraries") ?: return null
        return (0 until a.length()).mapNotNull { a.optJSONObject(it) }.mapNotNull { i ->
            val l = i.optJSONArray("legs") ?: return@mapNotNull null
            val legs = (0 until l.length()).mapNotNull { l.optJSONObject(it) }
            val rides = legs.filter { it.optString("mode") !in setOf("WALK", "BIKE", "CAR", "RENTAL") }
            if (rides.isEmpty() || rides.any { it.optBoolean("cancelled") }) return@mapNotNull null
            fun t(o: JSONObject, k: String) = Instant.parse(o.getString(k)).toEpochMilli()
            Ride(t(i, "startTime"), t(i, "endTime"), rides.map { r -> r.optString("displayName").ifBlank { r.optString("routeShortName") }.ifBlank { r.optString("mode") } },
                legs.filter { it.optString("mode") == "WALK" }.sumOf { it.optLong("duration") })
        }.minByOrNull { it.end }
    }

    /** Up to three ways to do it, the earliest to arrive first. [drive]: seconds by car to a place, below 0 when it can't be worked out. */
    fun options(from: LL, dest: LL, drive: (LL) -> Double, now: Long = System.currentTimeMillis()): List<Option> = pick(spots(dest), from, dest).mapNotNull { s ->
        val secs = drive(s.pos).takeIf { it > 0 } ?: return@mapNotNull null
        // (five minutes to park and find the platform)
        val r = try { ride(s.pos, dest, now + (secs * 1000).toLong() + 5 * 60_000L) } catch (e: java.io.IOException) { softFail(e); null } ?: return@mapNotNull null
        Option(s, secs, r)
    }.sortedBy { it.ride.end }
}
