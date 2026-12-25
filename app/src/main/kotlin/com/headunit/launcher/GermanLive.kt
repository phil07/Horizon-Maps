package com.headunit.launcher

import android.os.SystemClock
import org.json.JSONObject
import java.time.OffsetDateTime
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.floor

/**
 * How many charge points are free now in Germany, from what the networks publish by law (MobiData BW's open charge point database, no key).
 * Asked for in small squares, a few at a time: the service limits how much it is asked. [LiveChargers.match] finds the charger each belongs to.
 */
internal object GermanLive {
    private const val URL = "https://api.mobidata-bw.de/ocpdb/api/public/ocpi/2.2/locations"
    private val AREA = MapBox(47.2, 5.8, 55.1, 15.1)
    /** A square's height and width in degrees: about 5 km each. */
    private const val LAT = 0.05
    private const val LON = 0.075
    private const val KEEP_MS = 3 * 60_000L
    private const val SHOW_MS = 10 * 60_000L
    /** The most squares asked for at once, and for how long. */
    private const val MOST = 6
    private const val MAX_MS = 9_000L
    private const val PAUSE_MS = 2 * 60_000L
    /** A state nobody has touched for this long says nothing. */
    private const val OLD_DAYS = 30L

    internal class Spot(val pos: LL, val op: String, val free: Int, val known: Int)
    private class Kept(val spots: List<Spot>, val at: Long)
    private val kept = ConcurrentHashMap<Pair<Int, Int>, Kept>()
    private var pauseUntil = 0L

    fun covers(p: LL) = p in AREA
    private fun cell(p: LL) = floor(p.lat / LAT).toInt() to floor(p.lon / LON).toInt()

    /** The networks with their stations around [points], the first of them first. Not for the main thread. Never throws. */
    fun networks(points: List<LL>): List<LiveChargers.Network> {
        val cells = points.filter { covers(it) }.map { cell(it) }.distinct()
        if (cells.isEmpty()) return emptyList()
        fetch(cells)
        val now = SystemClock.elapsedRealtime()
        // (a charger can be just over the edge of its square: what is known beside it counts too)
        val round = cells.flatMapTo(LinkedHashSet()) { (a, b) -> (-1..1).flatMap { i -> (-1..1).map { k -> a + i to b + k } } }
        return networksOf(round.mapNotNull { kept[it] }.filter { now - it.at < SHOW_MS }.flatMap { it.spots })
    }

    @Synchronized private fun fetch(cells: List<Pair<Int, Int>>) {
        val from = SystemClock.elapsedRealtime()
        if (from < pauseUntil) return
        for (c in cells.filter { k -> kept[k].let { it == null || from - it.at > KEEP_MS } }.take(MOST)) {
            if (SystemClock.elapsedRealtime() - from > MAX_MS) break
            try {
                val box = String.format(java.util.Locale.US, "lat_min=%.3f&lat_max=%.3f&lon_min=%.3f&lon_max=%.3f", c.first * LAT, (c.first + 1) * LAT, c.second * LON, (c.second + 1) * LON)
                kept[c] = Kept(parse(Http.text("$URL?$box&limit=500&exclude_source_uid=bnetza_api", connectMs = 6000, readMs = 10_000, what = "MobiData BW"), System.currentTimeMillis()), SystemClock.elapsedRealtime())
            } catch (e: Exception) {
                // (asked too much, or the service is down: it is left alone for a while)
                softFail(e); pauseUntil = SystemClock.elapsedRealtime() + PAUSE_MS; break
            }
        }
        if (kept.size > 80) kept.entries.sortedBy { it.value.at }.take(40).forEach { kept.remove(it.key) }
    }

    /** The stations in the service's answer that say anything about their charge points. */
    fun parse(text: String, now: Long): List<Spot> {
        val items = JSONObject(text).optJSONArray("items") ?: return emptyList()
        val seen = HashSet<String>(); val out = ArrayList<Spot>()
        for (i in 0 until items.length()) {
            val o = items.optJSONObject(i) ?: continue
            val c = o.optJSONObject("coordinates") ?: continue
            val p = LL(c.optDouble("latitude"), c.optDouble("longitude")); if (p.lat.isNaN() || p.lon.isNaN()) continue
            val points = o.optJSONArray("evses") ?: continue
            var free = 0; var known = 0
            for (k in 0 until points.length()) {
                val e = points.optJSONObject(k) ?: continue
                val state = e.optString("status")
                if (state !in STATES || old(e.optString("status_last_updated"), now)) continue
                // (some stations are published by two sources)
                val id = e.optString("evse_id"); if (id.isNotEmpty() && id != "null" && !seen.add(id)) continue
                known++; if (state == "AVAILABLE") free++
            }
            if (known > 0) out += Spot(p, o.optJSONObject("operator")?.optString("name").orEmpty(), free, known)
        }
        return out
    }
    private val STATES = setOf("AVAILABLE", "CHARGING", "BLOCKED", "RESERVED", "INOPERATIVE", "OUTOFORDER")
    private fun old(time: String, now: Long): Boolean = try { now - OffsetDateTime.parse(time).toInstant().toEpochMilli() > OLD_DAYS * 86_400_000L } catch (e: Exception) { false }

    /** By network, as [LiveChargers] matches them. */
    fun networksOf(spots: List<Spot>): List<LiveChargers.Network> = spots.groupBy { brand(it.op) }.map { (name, l) ->
        LiveChargers.Network(name, listOf(name).filter { it.isNotEmpty() }, 0L, DoubleArray(l.size) { l[it].pos.lat }, DoubleArray(l.size) { l[it].pos.lon },
            IntArray(l.size) { l[it].free }, IntArray(l.size) { l[it].known }, IntArray(l.size), Array(l.size) { "" }, Array(l.size) { "" }, Array(l.size) { "" })
    }

    /** What a network goes by in other lists: "Tesla, Inc." is "tesla", "Stadtwerke Stuttgart GmbH" all but its legal form. */
    fun brand(op: String): String {
        val words = op.lowercase().removePrefix("de*").split(Regex("[^\\p{L}\\p{N}.&-]+")).filter { it.isNotEmpty() && it !in LEGAL }
        val first = words.firstOrNull() ?: return ""
        return if (first.length < 3 || first == "mer" || COMMON.any { first.startsWith(it) }) words.take(2).joinToString(" ") else first
    }
    private val LEGAL = setOf("gmbh", "ag", "kg", "co.", "co", "&", "se", "inc.", "inc", "ltd", "b.v.", "mbh", "e.v.", "eg", "und")
    private val COMMON = listOf("stadt", "gemeinde", "energie", "elektr", "neue", "auto", "park", "deutsche", "kreis", "regio", "e-", "laden", "charge", "claus", "johannes", "e.")
}
