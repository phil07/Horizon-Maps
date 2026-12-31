package com.headunit.launcher

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import org.json.JSONArray
import org.json.JSONObject

/** Roadworks, warnings and closures on Germany's motorways, from the Autobahn GmbH's public traffic service (no key). */
internal object Autobahn {
    private const val BASE = "https://verkehr.autobahn.de/o/autobahn/"

    /** When something applies: [ranges] (null: the text gives no times), but not on the days [except]. [unclear]: times are given, but in a way that isn't understood. */
    class Times(val ranges: List<LongRange>?, val except: List<LongRange> = emptyList(), val unclear: Boolean = false) {
        fun now(t: Long): Boolean = !unclear && (ranges == null || ranges.any { t in it }) && except.none { t in it }
        /** When it is over, counted from [t], in seconds (0: not said). One that goes on without a gap, from one day to the next, is over at the last of them. */
        fun until(t: Long): Long {
            var end = ranges?.filter { t in it }?.maxOfOrNull { it.last } ?: return 0L
            while (true) end = ranges.filter { it.first <= end + 60_000 && it.last > end }.maxOfOrNull { it.last } ?: break
            except.filter { it.first in t..end }.minOfOrNull { it.first }?.let { end = it }
            return if (end == Long.MAX_VALUE) 0L else end / 1000
        }
    }

    /** One entry. [line]: its stretch, in driving direction. [limit]: the posted speed limit (m/s), when the text names one. */
    class Item(val id: String, val cat: String, val text: String, val delaySec: Int, val line: List<LL>, val limit: Double?, val times: Times)

    /** "A3", "A 3", "A 3; E 35", "Kölner Ring (A 3)" -> "A3"; null when it isn't a motorway. */
    fun roadOf(street: String): String? = ROAD.find(street)?.let { "A" + it.groupValues[1] }
    private val ROAD = Regex("(?<![\\p{L}\\d])A\\s?(\\d{1,3})(?![\\p{L}\\d])")

    private class Kept(val at: Long, val items: List<Item>)
    private val kept = java.util.concurrent.ConcurrentHashMap<String, Kept>()

    /** The entries of [service] ("roadworks", "closure" or "warning") on [road], at most [maxAgeMs] old; the last known ones when there's no answer. */
    fun items(road: String, service: String, maxAgeMs: Long): List<Item> {
        val key = "$road/$service"
        val had = kept[key]
        val now = System.currentTimeMillis()
        if (had != null && now - had.at in 0..maxAgeMs) return had.items
        val got = try { parse(Http.text("$BASE$road/services/$service", connectMs = 6_000, readMs = 10_000, what = "Autobahn"), service) }
            // (no answer: tried again in a minute or two)
            catch (e: Exception) { kept[key] = Kept(now - maxAgeMs + minOf(maxAgeMs, 90_000L), had?.items ?: emptyList()); return had?.items ?: emptyList() }
        kept[key] = Kept(now, got)
        return got
    }

    fun parse(body: String, service: String): List<Item> {
        val a = JSONObject(body).optJSONArray(service) ?: return emptyList()
        return (0 until a.length()).mapNotNull { a.optJSONObject(it) }.mapNotNull { item(it, service) }
    }

    private fun item(o: JSONObject, service: String): Item? {
        // planned for later: not there yet
        if (o.optBoolean("future") || o.optString("future") == "true") return null
        val kind = o.optString("display_type")
        // a closed exit or junction arm: the motorway itself is open
        if (kind == "CLOSURE_ENTRY_EXIT") return null
        val c = o.optJSONObject("coordinate")
        val line = points(o.optJSONObject("geometry")?.optJSONArray("coordinates"))
            .ifEmpty { listOf(LL(c?.optDouble("lat") ?: return null, c.optDouble("long"))) }
        if (line.any { it.lat.isNaN() || it.lon.isNaN() }) return null
        val desc = o.optJSONArray("description")?.let { a -> (0 until a.length()).map { a.optString(it) } }.orEmpty()
        val text = listOf(o.optString("title"), o.optString("subtitle")).map { it.trim() }.filter { it.isNotBlank() }.joinToString(" ")
        val all = (desc + text).joinToString(" ")
        val cat = when {
            kind == "CLOSURE" -> "roadClosed"
            service == "roadworks" -> "roadWorks"
            isWrongWay(all) -> "wrongway"
            all.contains("Unfall", true) -> "accident"
            o.optString("abnormalTrafficType").let { it.isNotBlank() && it != "null" } || JAM.containsMatchIn(all) -> "jam"
            else -> "danger"
        }
        val limit = desc.firstNotNullOfOrNull { MAX.find(it)?.groupValues?.get(1)?.toIntOrNull() }?.takeIf { it in 10..130 }?.let { it / 3.6 }
        return Item(o.optString("identifier").ifBlank { "${line[0].lat},${line[0].lon}" }, cat, text, o.optInt("delayTimeValue", 0).coerceIn(0, 600) * 60, line, limit, times(desc))
    }

    private fun points(a: JSONArray?): List<LL> = if (a == null) emptyList() else (0 until a.length()).mapNotNull { i -> a.optJSONArray(i)?.let { LL(it.optDouble(1), it.optDouble(0)) } }

    private val JAM = Regex("\\bStau\\b|stockend|Stillstand", RegexOption.IGNORE_CASE)
    private val MAX = Regex("Max\\.\\s*(\\d{2,3})\\s*km/h", RegexOption.IGNORE_CASE)
    private val WRONG_WAY = Regex("falschfahrer|geisterfahrer|wrong[- ]?way driver|ghost driver|vehicle on wrong carriageway|driving (on|in) the wrong", RegexOption.IGNORE_CASE)

    /** Whether an incident's text reports a driver going the wrong way. */
    fun isWrongWay(text: String): Boolean = WRONG_WAY.containsMatchIn(text)

    // ---- when it applies ----

    private val BERLIN = ZoneId.of("Europe/Berlin")
    private const val D = "(\\d{2}\\.\\d{2}\\.\\d{2})"
    private const val T = "(\\d{1,2}:\\d{2})"
    private val DATE = Regex(D)
    /** "23.12.26 von 00:00 bis 05:00 Uhr" */
    private val ONE_DAY = Regex("$D von $T bis $T")
    /** "04.01.27 21:00 bis zum 05.01.27 05:00 Uhr." */
    private val SPAN = Regex("$D $T(?: Uhr)? bis zum $D $T")
    /** "Jeden Montag und Dienstag zwischen dem 11.12.26 und dem 02.01.27 von 08:00 bis 16:00 Uhr." */
    private val EVERY = Regex("(.*)zwischen dem $D und dem $D von $T bis $T")
    private val BEGIN = Regex("Beginn: *$D um $T")
    private val END = Regex("Ende: *$D um $T")
    private val DAYS = listOf("Montag", "Dienstag", "Mittwoch", "Donnerstag", "Freitag", "Samstag", "Sonntag")

    private fun day(s: String): LocalDate = s.split('.').map { it.toInt() }.let { (d, m, y) -> LocalDate.of(2000 + y, m, d) }
    /** ("24:00" is the end of that day) */
    private fun at(d: LocalDate, t: String): Long = t.split(':').map { it.toInt() }.let { (h, m) -> d.plusDays(h / 24L).atTime(LocalTime.of(h % 24, m)).atZone(BERLIN).toInstant().toEpochMilli() }
    private fun daily(d: LocalDate, from: String, to: String): LongRange { val a = at(d, from); val b = at(d, to); return a..if (b > a) b else at(d.plusDays(1), to) }

    fun times(desc: List<String>): Times = try {
        val out = ArrayList<LongRange>(); val except = ArrayList<LongRange>()
        var begin: Long? = null; var end: Long? = null
        var dates = false; var notOn = false
        for (raw in desc) {
            val l = raw.trim()
            if (l.contains("gilt nicht an folgenden Tagen")) { notOn = true; continue }
            if (notOn && DATE.containsMatchIn(l) && !l.contains("Ende")) { DATE.findAll(l).forEach { m -> day(m.value).let { except += at(it, "00:00") until at(it, "24:00") } }; continue }
            notOn = false
            val every = EVERY.find(l)
            when {
                every != null -> {
                    val (who, a, b, from, to) = every.destructured
                    val on = DAYS.indices.filter { who.contains(DAYS[it]) }.map { DayOfWeek.of(it + 1) }.ifEmpty { DayOfWeek.values().toList() }
                    var d = day(a); val last = day(b)
                    while (d <= last && out.size < 1500) { if (d.dayOfWeek in on) out += daily(d, from, to); d = d.plusDays(1) }
                }
                ONE_DAY.containsMatchIn(l) -> ONE_DAY.findAll(l).forEach { m -> val (d, a, b) = m.destructured; out += daily(day(d), a, b) }
                SPAN.containsMatchIn(l) -> SPAN.findAll(l).forEach { m -> val (d1, a, d2, b) = m.destructured; out += at(day(d1), a)..at(day(d2), b) }
                BEGIN.containsMatchIn(l) -> BEGIN.find(l)!!.destructured.let { (d, t) -> begin = at(day(d), t) }
                END.containsMatchIn(l) -> END.find(l)!!.destructured.let { (d, t) -> end = at(day(d), t) }
                // (a date with a time in some other wording)
                Regex("^$D\\b.*\\d:\\d\\d").containsMatchIn(l) -> dates = true
            }
        }
        val whole = if (begin != null || end != null) listOf((begin ?: 0L)..(end ?: Long.MAX_VALUE)) else null
        Times(out.ifEmpty { null } ?: whole, except, unclear = out.isEmpty() && whole == null && dates)
    } catch (e: Exception) { Times(null, unclear = true) }

    // ---- for the route and the speed limit ----

    /** What's on [road] now, as incidents of the route's own kind. */
    fun incidents(road: String): List<Incident> {
        val now = System.currentTimeMillis()
        return SERVICES.flatMap { (s, age) -> items(road, s, age) }.filter { it.times.now(now) && it.cat != "wrongway" }.map { i ->
            // (roadworks: their start is what matters; a jam's or closure's whole length is compared with the route)
            Incident("ab-" + i.id, i.cat, i.text, i.delaySec, if (i.cat == "roadWorks") i.line.take(3) else i.line, until = i.times.until(now), long = SignWords.span(i.line))
        }
    }
    val SERVICES = listOf("roadworks" to 15 * 60_000L, "closure" to 10 * 60_000L, "warning" to 2 * 60_000L)

    /**
     * The limit at roadworks on [road] for a car at [p] heading [heading]: the posted one (true), or where none is named the usual 80 km/h
     * in them and 100 km/h in the last 1500 m before them (false). Null away from roadworks.
     */
    fun limitAt(road: String, p: LL, heading: Double): Pair<Double, Boolean>? =
        limitAt(items(road, "roadworks", SERVICES[0].second), p, heading, System.currentTimeMillis())

    fun limitAt(works: List<Item>, p: LL, heading: Double, now: Long): Pair<Double, Boolean>? {
        if (heading < 0) return null
        val active = works.filter { it.cat == "roadWorks" && it.line.size >= 2 && it.times.now(now) }
        val here = active.filter { w -> (1 until w.line.size).any { Geo.segDist(p, w.line[it - 1], w.line[it]) <= 25.0 && turn(Geo.bearing(w.line[it - 1], w.line[it]), heading) <= 45.0 } }
        here.mapNotNull { it.limit }.minOrNull()?.let { return it to true }
        if (here.isNotEmpty()) return 80 / 3.6 to false
        val soon = active.any { w -> val s = w.line[0]; Geo.dist(p, s) in 30.0..1500.0 && turn(Geo.bearing(p, s), heading) < 30.0 && turn(Geo.bearing(s, w.line[1]), heading) < 45.0 }
        return if (soon) 100 / 3.6 to false else null
    }

    private fun turn(a: Double, b: Double) = Math.abs(((a - b) % 360 + 540) % 360 - 180)
}
