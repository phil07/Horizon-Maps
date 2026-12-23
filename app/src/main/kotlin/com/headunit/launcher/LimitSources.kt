package com.headunit.launcher

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.io.IOException
import java.util.Locale
import kotlin.math.abs
import org.json.JSONArray
import org.json.JSONObject

/**
 * One online speed limit service's last answer. It's asked again on a new stretch of road (OpenStreetMap splits roads where the limit
 * changes), after [staleMs] or [staleM] metres, at most once per [gapMs].
 */
internal class LimitMemo<T : Any>(private val gapMs: Long, private val staleMs: Long, private val staleM: Double) {
    private var at = 0L
    private var pos: LL? = null
    private var way = -1L
    private var value: T? = null

    /** Whether the last request got an answer (also one without a limit). */
    @Volatile var answered = false; private set

    /** The answer for the road [way] at [p]; null when there's none, or only one for the road before. */
    @Synchronized
    fun get(p: LL, way: Long, now: Long = System.currentTimeMillis(), ask: () -> T?): T? {
        val stale = now - at > staleMs || pos?.let { Geo.dist(it, p) > staleM } != false
        if ((this.way != way || stale) && now - at > gapMs) {
            at = now; pos = p; this.way = way
            value = try { ask().also { answered = true } } catch (e: Exception) { answered = false; null }
        }
        return value.takeIf { this.way == way }
    }
}

/** Shown under a key in Settings: what the last request brought, with the time. */
internal class SourceStatus {
    var text by mutableStateOf(""); private set
    fun note(s: String) { text = java.text.SimpleDateFormat("HH:mm", Locale.getDefault()).format(java.util.Date()) + ": " + s }

    /** Runs [ask]; an error is noted (and thrown on), and otherwise what [say] makes of the answer. */
    fun <T> track(say: (T) -> String, ask: () -> T): T = try { ask().also { note(say(it)) } } catch (e: Exception) { note(Lang.t("Fehler: ", "Error: ") + (e.message ?: e.javaClass.simpleName)); throw e }

    companion object {
        fun refused(code: Int) = IOException("HTTP $code" + when (code) {
            401, 403 -> Lang.t(" (Schlüssel ungültig oder nicht freigeschaltet)", " (key invalid or not enabled)")
            429 -> Lang.t(" (zu viele Abfragen)", " (too many requests)")
            else -> ""
        })
    }
}

/** Speed limits from HERE, with the driver's own key: the last few positions are matched to HERE's roads. */
internal object HereLimits {
    val status = SourceStatus()

    /** The limit (m/s) at the end of [trail] (oldest first): -1 for none at all, null when HERE names none. */
    fun at(key: String, trail: List<LL>): Double? = status.track({ v: Double? ->
        if (v == null) Lang.t("kein Tempolimit für diese Straße angegeben", "no limit given for this road") else if (v < 0) Lang.t("unbegrenzt", "no limit") else "${Math.round(v * 3.6)} km/h"
    }) {
        val url = StringBuilder("https://routematching.hereapi.com/v8/match/routelinks?apikey=").append(enc(key)).append("&routeMatch=1&mode=").append(enc("fastest;car;traffic:disabled"))
            .append("&attributes=").append(enc("SPEED_LIMITS_FCn(*)"))
        trail.forEachIndexed { i, p -> url.append(String.format(Locale.US, "&waypoint%d=%.6f,%.6f", i, p.lat, p.lon)) }
        parse(Http.text(url.toString(), connectMs = 6_000, readMs = 8_000, what = "HERE", errors = { c, _ -> SourceStatus.refused(c) }))
    }

    fun parse(body: String): Double? {
        val root = JSONObject(body)
        val links = root.optJSONArray("RouteLinks") ?: return null
        // the road the last position was matched to (its number is negative when driven against the way it's drawn)
        val last = root.optJSONArray("TracePoints")?.let { it.optJSONObject(it.length() - 1) }?.optLong("linkIdMatched", 0L) ?: 0L
        val all = (0 until links.length()).mapNotNull { links.optJSONObject(it) }
        val link = all.lastOrNull { last != 0L && it.optLong("linkId") == last } ?: all.lastOrNull() ?: return null
        val attrs = link.optJSONObject("attributes") ?: return null
        val limits = attrs.keys().asSequence().firstOrNull { it.uppercase().startsWith("SPEED_LIMITS_FC") }?.let { attrs.optJSONArray(it) }?.optJSONObject(0) ?: return null
        val v = limits.optString(if (link.optLong("linkId", last) >= 0) "FROM_REF_SPEED_LIMIT" else "TO_REF_SPEED_LIMIT").trim().toIntOrNull() ?: return null
        // 0: not known; 998: signs that change; 999: no limit
        return when { v >= 999 -> -1.0; v <= 0 || v == 998 -> null; limits.optString("SPEED_LIMIT_UNIT").equals("M", true) -> v * 0.44704; else -> v / 3.6 }
    }

    private fun enc(s: String) = java.net.URLEncoder.encode(s, "UTF-8")
}

/** A speed limit sign recognised on a street photo: the limit (m/s; -1: the end of one), which way it faces (degrees; -1 unknown), and when it was last seen. */
internal data class PhotoSign(val pos: LL, val ms: Double, val facing: Double, val seenAt: Long)

/** Speed limit signs from Mapillary's street photos, with the driver's own free token, a few square kilometres at a time. */
internal object MapillarySigns {
    val status = SourceStatus()
    private const val HALF = 0.012
    private const val MARGIN = 0.004
    private var signs: List<PhotoSign> = emptyList()
    private var centre: LL? = null
    private var readAt = 0L
    private var failedAt = 0L

    /** The signs round [p]; none when they can't be read. [mph]: the country's signs are in mph. */
    @Synchronized
    fun around(token: String, p: LL, mph: Boolean): List<PhotoSign> {
        val now = System.currentTimeMillis()
        fun within(d: Double) = centre?.let { abs(it.lat - p.lat) < d && abs(it.lon - p.lon) < d } == true
        if (within(HALF - MARGIN) && now - readAt < 6 * 3_600_000L) return signs
        if (now - failedAt > 30_000L) try {
            val url = "https://graph.mapillary.com/map_features?access_token=${enc(token)}&fields=id,object_value,geometry,aligned_direction,last_seen_at&limit=2000" +
                String.format(Locale.US, "&bbox=%.5f,%.5f,%.5f,%.5f", p.lon - HALF, p.lat - HALF, p.lon + HALF, p.lat + HALF) + "&object_values=" + enc("regulatory--*speed-limit*")
            signs = status.track({ s: List<PhotoSign> -> Lang.t("${s.size} Tempo-Schilder in der Umgebung", "${s.size} speed signs around") }) {
                parse(Http.text(url, connectMs = 6_000, readMs = 9_000, what = "Mapillary", errors = { c, _ -> SourceStatus.refused(c) }), mph)
            }
            centre = p; readAt = now
        } catch (e: Exception) { failedAt = now }
        return if (within(HALF)) signs else emptyList()
    }

    fun parse(body: String, mph: Boolean): List<PhotoSign> {
        val a = JSONObject(body).optJSONArray("data") ?: return emptyList()
        return (0 until a.length()).mapNotNull { a.optJSONObject(it) }.mapNotNull { x ->
            val ms = limitOf(x.optString("object_value"), mph) ?: return@mapNotNull null
            val c = x.optJSONObject("geometry")?.optJSONArray("coordinates") ?: return@mapNotNull null
            PhotoSign(LL(c.optDouble(1), c.optDouble(0)), ms, x.optDouble("aligned_direction", -1.0).takeIf { !it.isNaN() } ?: -1.0, time(x.optString("last_seen_at")))
        }
    }

    private val LIMIT = Regex("^regulatory--maximum-speed-limit(?:-zone)?-(\\d+)(?:--|$)")
    private val END = Regex("^regulatory--end-of-(?:maximum-)?speed-limit")

    /** "regulatory--maximum-speed-limit-50--g1" -> 50 km/h in m/s; the end of one -> -1; anything else -> null. */
    fun limitOf(v: String, mph: Boolean): Double? {
        if (END.containsMatchIn(v)) return -1.0
        return LIMIT.find(v)?.groupValues?.get(1)?.toIntOrNull()?.takeIf { it in 5..160 }?.let { if (mph) it * 0.44704 else it / 3.6 }
    }

    private fun time(s: String): Long = s.toLongOrNull() ?: try {
        java.time.OffsetDateTime.parse(s.replace(Regex("([+-]\\d{2})(\\d{2})$"), "$1:$2")).toInstant().toEpochMilli()
    } catch (e: Exception) { 0L }

    /** The last sign passed at [p] heading [heading]: up to 350 m behind, by the side of the way you came, and facing you. */
    fun passed(signs: List<PhotoSign>, p: LL, heading: Double): PhotoSign? {
        if (heading < 0) return null
        val h = Math.toRadians(heading); val ux = Math.sin(h); val uy = Math.cos(h)
        val kx = 111_320.0 * Math.cos(Math.toRadians(p.lat))
        fun along(s: PhotoSign) = (p.lon - s.pos.lon) * kx * ux + (p.lat - s.pos.lat) * 111_320.0 * uy
        return signs.filter { s ->
            val back = along(s)
            val aside = abs((p.lon - s.pos.lon) * kx * uy - (p.lat - s.pos.lat) * 111_320.0 * ux)
            // (a little further from the line allowed further back, for bends)
            back in 0.0..350.0 && aside <= 18.0 + back * 0.06 && (s.facing < 0 || abs(((s.facing - heading - 180.0) % 360 + 540) % 360 - 180) <= 60.0)
        }.minByOrNull(::along)
    }

    private fun enc(s: String) = java.net.URLEncoder.encode(s, "UTF-8")
}

/** The posted limits on the Netherlands' national roads, from Rijkswaterstaat (PDOK, CC0, no key). */
internal object RwsLimits {
    /** [hours]: a limit for part of the day only (from and to, in hours), null for all day. */
    class Part(val pts: List<LL>, val ms: Double, val hours: Pair<Int, Int>?)

    fun around(p: LL): List<Part> {
        val b = String.format(Locale.US, "%.5f,%.5f,%.5f,%.5f", p.lon - 0.0022, p.lat - 0.0015, p.lon + 0.0022, p.lat + 0.0015)
        return parse(Http.text("https://api.pdok.nl/rws/weggegevens/ogc/v1/collections/wegvak_max_snelheden/items?f=json&limit=100&bbox=$b", connectMs = 6_000, readMs = 8_000, what = "PDOK"))
    }

    fun parse(body: String): List<Part> {
        val a = JSONObject(body).optJSONArray("features") ?: return emptyList()
        return (0 until a.length()).mapNotNull { a.optJSONObject(it) }.flatMap { f ->
            val q = f.optJSONObject("properties") ?: return@flatMap emptyList()
            val kmh = q.optInt("omschr", 0).takeIf { it in 10..130 } ?: return@flatMap emptyList()
            val from = hour(q, "begintijd"); val to = hour(q, "eindtijd")
            val g = f.optJSONObject("geometry") ?: return@flatMap emptyList()
            val lines = g.optJSONArray("coordinates")?.let { if (g.optString("type") == "LineString") JSONArray().put(it) else it } ?: return@flatMap emptyList()
            (0 until lines.length()).mapNotNull { lines.optJSONArray(it) }.map { l ->
                Part((0 until l.length()).mapNotNull { l.optJSONArray(it) }.map { LL(it.optDouble(1), it.optDouble(0)) }, kmh / 3.6, if (from != null && to != null) from to to else null)
            }
        }
    }

    private fun hour(q: JSONObject, k: String): Int? = if (q.isNull(k)) null else q.optString(k).takeWhile { it.isDigit() }.toIntOrNull()?.takeIf { it in 0..24 }

    /** The limit of the closest stretch that runs along [heading] within 20 m, at [hour] o'clock. */
    fun at(parts: List<Part>, p: LL, heading: Double, hour: Int): Double? {
        if (heading < 0) return null
        var best: Part? = null; var bd = 20.0
        for (s in parts) {
            val h = s.hours
            if (h != null && !(if (h.first <= h.second) hour in h.first until h.second else hour >= h.first || hour < h.second)) continue
            for (i in 1 until s.pts.size) {
                val d = Geo.segDist(p, s.pts[i - 1], s.pts[i])
                // (a limit for these hours comes before one for all day at the same place)
                if (d > bd || (d == bd && h == null)) continue
                // (the lines aren't always drawn the way the traffic goes; the other carriageway is further off)
                val off = abs(((Geo.bearing(s.pts[i - 1], s.pts[i]) - heading) % 180 + 270) % 180 - 90)
                if (off <= 35.0) { bd = d; best = s }
            }
        }
        return best?.ms
    }
}
