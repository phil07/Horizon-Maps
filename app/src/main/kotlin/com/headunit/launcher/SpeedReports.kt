package com.headunit.launcher

import org.json.JSONObject
import java.util.UUID
import kotlin.math.abs
import kotlin.math.floor

/** A speed limit a driver reported: [kmh] 0 = no general limit; [heading] -1 when unknown; [t] when (this device's clock). */
internal data class SpeedReport(val pos: LL, val heading: Double, val kmh: Int, val t: Long)

/**
 * Speed limits reported by drivers (a tap on the sign, or Report in the car), shared through this app's own server. A device counts once per
 * spot; the more devices report the same value, the more it counts in the vote ([votes]). Reports are kept for a year and count less as
 * they get older.
 */
internal object SpeedReports {
    /** A square of about 10 km: the server is asked for the whole square, so it never learns where in it you are. */
    private const val CELL = 0.1
    /** (a little more all round, for a report just over the edge) */
    private const val EDGE = 0.01
    private const val KEEP_MS = 10L * 60 * 1000
    private const val DAY_MS = 24L * 3600 * 1000
    private const val YEAR_MS = 365 * DAY_MS
    /** While there are roadworks only what drivers said in these last days counts: before, the signs were others. */
    private const val ROADWORKS_MS = 14 * DAY_MS

    private var items: List<SpeedReport> = emptyList()
    /** Yours that the server hasn't got (no signal): they count here until the app is closed. */
    private var unsent: List<SpeedReport> = emptyList()
    private var cell: Pair<Int, Int>? = null
    private var cellAt = 0L
    private var failedAt = 0L

    /** There's a server, and it isn't switched off in Settings. */
    fun on(prefs: Prefs) = BuildConfig.TRIP_SERVER.isNotBlank() && prefs.b(PreferenceKeys.LIMIT_REPORTS, true)

    fun cellOf(p: LL): Pair<Int, Int> = floor(p.lat / CELL).toInt() to floor(p.lon / CELL).toInt()

    /** The reports around [p], from what's held or fetched now. Background threads. */
    fun around(prefs: Prefs, p: LL): List<SpeedReport> {
        if (!on(prefs)) return emptyList()
        val now = System.currentTimeMillis()
        val c = cellOf(p)
        synchronized(this) { if (now - failedAt < 60_000L || (c == cell && now - cellAt < KEEP_MS)) return (if (c == cell) items else emptyList()) + unsent }
        val got = try { fetch(c) } catch (e: Exception) { softFail(e); null }
        synchronized(this) {
            if (got == null) failedAt = now else { items = got; cell = c; cellAt = now }
            return (if (c == cell) items else emptyList()) + unsent
        }
    }

    private fun fetch(c: Pair<Int, Int>): List<SpeedReport> {
        fun f(v: Double) = String.format(java.util.Locale.US, "%.2f", v)
        val s = c.first * CELL; val w = c.second * CELL
        // (asking needs an ID; a new one each time, so the squares asked for don't add up to a drive)
        return parse(call("?s=${f(s - EDGE)}&w=${f(w - EDGE)}&n=${f(s + CELL + EDGE)}&e=${f(w + CELL + EDGE)}", UUID.randomUUID().toString(), null), System.currentTimeMillis())
    }

    fun parse(body: String, local: Long): List<SpeedReport> {
        val o = JSONObject(body)
        val skew = o.optLong("now", local) - local
        val arr = o.optJSONArray("limits") ?: return emptyList()
        return (0 until arr.length()).mapNotNull { i ->
            val r = arr.optJSONObject(i) ?: return@mapNotNull null
            val lat = r.optDouble("lat"); val lon = r.optDouble("lon")
            if (lat.isNaN() || lon.isNaN()) null else SpeedReport(LL(lat, lon), r.optDouble("h", -1.0), r.optInt("kmh", -1), r.optLong("t", local) - skew)
        }
    }

    private fun call(query: String, device: String, body: String?): String =
        Http.text(BuildConfig.TRIP_SERVER + "/v1/limits" + query, if (body == null) "GET" else "POST", body, if (body == null) null else "application/json", mapOf("X-Device" to device),
            connectMs = 8000, readMs = 8000, what = "Limit reports")

    /** Sends your report ([kmh] 0 = no limit). It counts at once, here even when the server couldn't be reached (then false). */
    fun send(prefs: Prefs, p: LL, heading: Double, kmh: Int): Boolean {
        val mine = SpeedReport(LL(Math.round(p.lat * 1e5) / 1e5, Math.round(p.lon * 1e5) / 1e5), if (heading >= 0) heading else -1.0, kmh, System.currentTimeMillis())
        // (your earlier one at this spot is replaced, as on the server)
        fun same(r: SpeedReport) = Geo.dist(r.pos, p) < 80.0 && (r.heading < 0 || heading < 0 || angle(r.heading, heading) < 60.0)
        val device = prefs.s(PreferenceKeys.LIMIT_DEVICE, "").ifBlank { UUID.randomUUID().toString().also { prefs.put(PreferenceKeys.LIMIT_DEVICE, it) } }
        val sent = try {
            call("", device, JSONObject().put("lat", mine.pos.lat).put("lon", mine.pos.lon).put("heading", Math.round(mine.heading).toInt()).put("kmh", kmh).toString()); true
        } catch (e: Exception) { softFail(e); false }
        synchronized(this) {
            unsent = unsent.filterNot { same(it) }
            // (sent: asked for again, so what others and you said there comes back as the server counts it)
            if (sent) cell = null else unsent = unsent + mine
        }
        return sent
    }

    /**
     * The reports that apply at [p] driving at [heading]: made within 150 m behind you or a little ahead, on your line of travel and in your
     * direction. One vote per value: each device counts 1, three as much as a sign, at most 4. Older ones count less (40% at a year), and
     * one older than a newer report of another value counts half, as the limit may have changed since. [roadworks]: only recent ones.
     */
    fun votes(reports: List<SpeedReport>, p: LL, heading: Double, now: Long, roadworks: Boolean = false): List<SpeedVote.Vote> {
        val h = Math.toRadians(heading)
        val kx = 111_320.0 * Math.cos(Math.toRadians(p.lat))
        val near = reports.filter { r ->
            if (r.kmh < 0 || now - r.t > (if (roadworks) ROADWORKS_MS else YEAR_MS)) return@filter false
            val dx = (r.pos.lon - p.lon) * kx; val dy = (r.pos.lat - p.lat) * 111_320.0
            if (heading < 0) return@filter Math.hypot(dx, dy) < 60.0
            val along = dx * Math.sin(h) + dy * Math.cos(h)
            along in -150.0..60.0 && abs(dx * Math.cos(h) - dy * Math.sin(h)) < 20.0 && (r.heading < 0 || angle(r.heading, heading) < 50.0)
        }
        return near.groupBy { it.kmh }.map { (kmh, rs) ->
            val newerOther = near.filter { it.kmh != kmh }.maxOfOrNull { it.t } ?: 0L
            val w = rs.sumOf { r -> (1.0 - 0.6 * (now - r.t).coerceAtLeast(0L) / YEAR_MS) * (if (r.t < newerOther) 0.5 else 1.0) }
            SpeedVote.Vote(Lang.t("Fahrer", "Drivers") + " (${rs.size})", if (kmh == 0) SpeedVote.NONE else kmh / 3.6, w.coerceAtMost(4.0))
        }
    }

    private fun angle(a: Double, b: Double): Double = abs(((a - b) % 360 + 540) % 360 - 180)
}
