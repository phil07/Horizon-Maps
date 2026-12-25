package com.headunit.launcher

import android.content.Context
import java.util.Locale
import org.json.JSONArray

/**
 * The water level of the big rivers beside a place, from Pegelonline (the federal waterways authority, no key). The list of gauges is kept on
 * the device, so the authority only hears about a place when a gauge is close to it, and then only which gauge.
 */
internal object WaterLevels {
    private const val BASE = "https://www.pegelonline.wsv.de/webservices/rest-api/v2/stations"
    private const val NEAR_M = 4000.0
    private val AREA = MapBox(47.2, 5.8, 55.1, 15.1)
    class Gauge(val id: String, val name: String, val river: String, val pos: LL)

    private val file = FileFetch("gauges.tsv", "$BASE.json", 30 * 24 * 3600_000L) { input, w ->
        for (g in parseGauges(input.bufferedReader().readText())) w.write("${g.id}\t${g.name}\t${g.river}\t${g.pos.lat}\t${g.pos.lon}\n")
    }

    /** "FRANKFURT OSTHAFEN" -> "Frankfurt Osthafen" */
    private fun word(s: String) = s.trim().lowercase(Locale.GERMANY).split(' ').joinToString(" ") { w -> w.split('-').joinToString("-") { it.replaceFirstChar { c -> c.uppercase(Locale.GERMANY) } } }

    fun parseGauges(body: String): List<Gauge> {
        val a = JSONArray(body)
        return (0 until a.length()).mapNotNull { a.optJSONObject(it) }.mapNotNull { o ->
            if (!o.has("latitude") || !o.has("longitude")) return@mapNotNull null
            Gauge(o.optString("uuid"), word(o.optString("shortname")).replace(Regex("[\\t\\n]"), " "), word(o.optJSONObject("water")?.optString("longname").orEmpty()), LL(o.optDouble("latitude"), o.optDouble("longitude")))
        }
    }

    /** "Rhein bei Köln: 2,37 m, steigt", or null with no gauge near [p] or no answer. Blocking, never throws. */
    fun at(ctx: Context, p: LL): String? {
        if (p !in AREA) return null
        return try {
            val g = file.get(ctx)?.useLines { l -> l.mapNotNull { x -> x.split('\t').takeIf { it.size == 5 }?.let { Gauge(it[0], it[1], it[2], LL(it[3].toDouble(), it[4].toDouble())) } }
                .map { it to Geo.dist(it.pos, p) }.filter { it.second < NEAR_M }.minByOrNull { it.second }?.first } ?: return null
            level(Http.text("$BASE/${g.id}/W/measurements.json?start=PT4H", connectMs = 6_000, readMs = 8_000, what = "Pegelonline"))?.let { (cm, trend) -> text(g, cm, trend) }
        } catch (e: Exception) { null }   // (some gauges only measure the flow)
    }

    /** The latest level in cm and how it changed over the hours before; null without readings or with ones too old to go by. */
    fun level(body: String, now: Long = System.currentTimeMillis()): Pair<Double, Double>? {
        val a = JSONArray(body); if (a.length() == 0) return null
        val last = a.getJSONObject(a.length() - 1)
        if (now - java.time.OffsetDateTime.parse(last.getString("timestamp")).toInstant().toEpochMilli() > 6 * 3600_000L) return null
        return last.getDouble("value") to last.getDouble("value") - a.getJSONObject(0).getDouble("value")
    }

    fun text(g: Gauge, cm: Double, change: Double): String = Lang.t("${g.river} bei ${g.name}: ", "${g.river} at ${g.name}: ") + String.format(L.locale, "%.2f m", cm / 100.0) + ", " +
        (if (change >= 4.0) Lang.t("steigt", "rising") else if (change <= -4.0) Lang.t("fällt", "falling") else Lang.t("gleichbleibend", "steady"))
}
