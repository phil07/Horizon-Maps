package com.headunit.launcher

import android.content.Context
import org.json.JSONObject
import java.time.DayOfWeek
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.Locale

/**
 * Norway's roads from its road authority (Statens vegvesen, NVDB, NLOD, no key): toll stations and speed cameras as small tables made once a
 * day (tools/country_data.py), and the posted limits, asked for where you are.
 */
internal object NorwayRoads {
    private fun table(name: String) = FileFetch(name, "https://github.com/${BuildConfig.UPDATE_REPO}/releases/download/app/$name", 7 * 86_400_000L) { input, w -> input.bufferedReader().copyTo(w) }
    private val ZONE = ZoneId.of("Europe/Oslo")
    private val LAND = MapBox(57.8, 4.4, 71.3, 31.2)

    // ---- tolls ----

    private val tollFile = table("no_tolls.tsv")

    /** What it costs in kroner: [car] and [big] (a lorry over 3.5 t), and in the rush hours [rush]. In a [group] only one passage in [minutes] is paid. */
    class Toll(val pos: LL, val name: String, val car: Double, val carRush: Double, val big: Double, val bigRush: Double, val rush: List<Pair<LocalTime, LocalTime>>, val group: String, val minutes: Int) {
        fun price(lorry: Boolean, at: ZonedDateTime): Double {
            val t = at.toLocalTime()
            val busy = at.dayOfWeek != DayOfWeek.SATURDAY && at.dayOfWeek != DayOfWeek.SUNDAY && rush.any { (a, b) -> t >= a && t < b.plusMinutes(1) }
            return if (lorry) (if (busy) bigRush else big) else if (busy) carRush else car
        }
    }
    class Total(val stations: Int, val kroner: Double)

    fun tolls(lines: Sequence<String>): List<Toll> = lines.mapNotNull { l ->
        val t = l.split('\t'); if (t.size < 10) return@mapNotNull null
        fun n(i: Int) = t[i].toDoubleOrNull()
        val rush = t[7].split(' ').mapNotNull { r -> try { r.split('-').takeIf { it.size == 2 }?.let { (a, b) -> LocalTime.parse(a) to LocalTime.parse(b) } } catch (e: java.time.format.DateTimeParseException) { null } }
        Toll(LL(n(0) ?: return@mapNotNull null, n(1) ?: return@mapNotNull null), t[2], n(3) ?: return@mapNotNull null, n(4) ?: return@mapNotNull null, n(5) ?: return@mapNotNull null, n(6) ?: return@mapNotNull null,
            rush, t[8], t[9].toIntOrNull() ?: 0)
    }.toList()

    /**
     * The stations on [r], starting at [from], and what they cost at most: without the discounts of a tag or for electric cars, and counting
     * a station that only takes money the other way too (which way that is the table can't say).
     */
    fun along(r: Route, all: List<Toll>, lorry: Boolean, from: ZonedDateTime): Total? {
        if (r.pts.size < 2 || r.len <= 0) return null
        val s = r.pts.minOf { it.lat } - 0.001; val n = r.pts.maxOf { it.lat } + 0.001; val w = r.pts.minOf { it.lon } - 0.002; val e = r.pts.maxOf { it.lon } + 0.002
        class Pass(val toll: Toll, val off: Double, val at: ZonedDateTime)
        val met = ArrayList<Pass>()
        for (t in all) {
            val p = t.pos
            if (p.lat !in s..n || p.lon !in w..e) continue
            var best = 25.0; var off = -1.0
            for (i in 1 until r.pts.size) {
                val a = r.pts[i - 1]; val b = r.pts[i]
                if (minOf(a.lat, b.lat) > p.lat + 0.0005 || maxOf(a.lat, b.lat) < p.lat - 0.0005) continue
                val d = Geo.segDist(p, a, b); if (d < best) { best = d; off = r.cum[i - 1] + minOf(Geo.dist(a, p), r.cum[i] - r.cum[i - 1]) }
            }
            if (off >= 0) met += Pass(t, off, from.plusSeconds((r.time * off / r.len).toLong()))
        }
        met.sortBy { it.off }
        // (each carriageway has a station of its own)
        val seen = ArrayList<Pass>()
        for (m in met) if (seen.none { it.toll.name == m.toll.name && m.off - it.off < 500.0 }) seen += m
        if (seen.isEmpty()) return null
        var sum = 0.0; val paid = HashMap<String, Pair<ZonedDateTime, Double>>()
        for (m in seen) {
            val price = m.toll.price(lorry, m.at); val g = m.toll.group
            val before = paid[g]?.takeIf { g.isNotEmpty() && java.time.Duration.between(it.first, m.at).toMinutes() < m.toll.minutes }
            // (the dearest one of the hour, whichever the rule there is: it says "at most")
            if (before == null) { sum += price; paid[g] = m.at to price } else if (price > before.second) { sum += price - before.second; paid[g] = before.first to price }
        }
        return Total(seen.size, sum)
    }

    /** The tolls on [r], or null: not in Norway, none, or not known. Motorcycles don't pay. Blocking, never throws. */
    fun along(ctx: Context, r: Route): Total? {
        if (Vehicle.motorbike || r.pts.none { it in LAND }) return null
        return try { tollFile.get(ctx)?.useLines { tolls(it) }?.let { along(r, it, Vehicle.lorry, ZonedDateTime.now(ZONE)) } } catch (e: Exception) { softFail(e); null }
    }

    fun text(t: Total): String {
        val sum = String.format(L.locale, "%.0f NOK", t.kroner)
        return (if (t.stations == 1) Lang.t("1 Mautstelle in Norwegen: höchstens $sum", "1 toll station in Norway: $sum at most")
            else Lang.t("${t.stations} Mautstellen in Norwegen: höchstens $sum", "${t.stations} toll stations in Norway: $sum at most")) +
            (if (Vehicle.lorry) "" else Lang.t(" (Elektroautos weniger)", " (less for electric cars)"))
    }

    // ---- speed cameras ----

    private val cameraFile = table("no_cameras.tsv")

    /** The authority's cameras. Blocking, never throws. */
    fun cameras(ctx: Context): List<LL> = try {
        cameraFile.get(ctx)?.useLines { l -> l.mapNotNull { x -> x.split('\t').let { t -> LL(t[0].toDoubleOrNull() ?: return@let null, t.getOrNull(1)?.toDoubleOrNull() ?: return@let null) } }.toList() } ?: emptyList()
    } catch (e: Exception) { softFail(e); emptyList() }

    /** Those of [official] that [known] doesn't have within 150 m. */
    fun missing(official: List<LL>, known: List<LL>): List<LL> = official.filter { o -> known.none { Math.abs(it.lat - o.lat) < 0.002 && Geo.dist(it, o) < 150.0 } }

    // ---- posted limits ----

    fun limits(p: LL): List<RwsLimits.Part> {
        val b = String.format(Locale.US, "%.5f,%.5f,%.5f,%.5f", p.lon - 0.004, p.lat - 0.002, p.lon + 0.004, p.lat + 0.002)
        return parseLimits(Http.text("https://nvdbapiles.atlas.vegvesen.no/vegobjekter/105?antall=200&inkluder=egenskaper,geometri&srid=4326&kartutsnitt=$b", headers = mapOf("X-Client" to "HorizonNav"),
            connectMs = 6_000, readMs = 8_000, what = "NVDB"))
    }

    fun parseLimits(body: String): List<RwsLimits.Part> {
        val a = JSONObject(body).optJSONArray("objekter") ?: return emptyList()
        return (0 until a.length()).mapNotNull { a.optJSONObject(it) }.flatMap { o ->
            val e = o.optJSONArray("egenskaper") ?: return@flatMap emptyList()
            val kmh = (0 until e.length()).mapNotNull { e.optJSONObject(it) }.firstOrNull { it.optInt("id") == 2021 }?.optInt("verdi")?.takeIf { it in 20..120 } ?: return@flatMap emptyList()
            // ("LINESTRING Z (59.9 10.7 1.8, …)", or several lines, each in brackets)
            Regex("\\(([^()]+)\\)").findAll(o.optJSONObject("geometri")?.optString("wkt").orEmpty()).map { m ->
                RwsLimits.Part(m.groupValues[1].split(',').mapNotNull { q -> q.trim().split(' ').let { LL(it[0].toDoubleOrNull() ?: return@mapNotNull null, it.getOrNull(1)?.toDoubleOrNull() ?: return@mapNotNull null) } }, kmh / 3.6, null)
            }.filter { it.pts.size >= 2 }.toList()
        }
    }
}
