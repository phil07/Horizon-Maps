package com.headunit.launcher

import java.time.Instant
import java.time.OffsetDateTime
import java.util.Locale
import kotlin.math.max
import kotlin.math.min
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/** An official weather warning for one area: what, how bad (2 marked, 3 severe, 4 extreme), and when. */
internal data class WeatherWarning(val id: String, val event: String, val level: Int, val area: String, val onset: Long, val expires: Long,
    /** The area's rough box (south, west, north, east), when known. */
    val box: DoubleArray? = null,
    /** Not the weather: a fire, a flood and the like ([CivilWarnings]). */
    val civil: Boolean = false) {

    /** Whether it matters within the next [aheadMs]: it starts before then and hasn't ended. */
    fun current(now: Long, aheadMs: Long) = (onset == 0L || onset <= now + aheadMs) && (expires == 0L || expires > now)

    /** "Unwetterwarnung: Glätte" and "Kreis Kassel, bis 18:00 Uhr". */
    fun text(now: Long): Pair<String, String> {
        val kind = if (level >= 3) Lang.t("Unwetterwarnung", "Severe weather warning") else Lang.t("Wetterwarnung", "Weather warning")
        fun clock(t: Long) = java.text.SimpleDateFormat("HH:mm", Locale.GERMANY).format(java.util.Date(t))
        val time = when {
            onset > now + 10 * 60_000L -> Lang.t(", ab ${clock(onset)} Uhr", ", from ${clock(onset)}")
            // (a time further off than a day would be read as today's)
            expires in now..now + 20 * 3_600_000L -> Lang.t(", bis ${clock(expires)} Uhr", ", until ${clock(expires)}")
            else -> ""
        }
        return if (civil) event to Lang.t("Amtliche Warnung auf der Strecke", "Official warning on the way") + time else "$kind: $event" to "$area$time"
    }
}

/** Official warnings by country. Each source is asked for the areas a line crosses, and throws when it can't be reached. */
internal object WeatherSources {
    fun covers(cc: String) = cc == "DE" || cc == "AT" || cc in FEEDS

    fun along(line: List<LL>, cc: String): List<WeatherWarning> = when (cc) {
        "DE" -> dwd(line)
        "AT" -> geoSphere(line)
        else -> FEEDS[cc]?.let { meteoAlarm(it, line) } ?: emptyList()
    }

    private fun severity(s: String): Int = when (s) { "Moderate" -> 2; "Severe" -> 3; "Extreme" -> 4; else -> 0 }
    private fun time(s: String): Long = try { OffsetDateTime.parse(s).toInstant().toEpochMilli() } catch (e: Exception) { try { Instant.parse(s).toEpochMilli() } catch (e: Exception) { 0L } }

    // ---- Germany: Deutscher Wetterdienst, by district ----

    private const val DWD = "https://maps.dwd.de/geoserver/dwd/ows?service=WFS&version=2.0.0&request=GetFeature&typeName=dwd:Warnungen_Landkreise" +
        "&outputFormat=application/json&propertyName=IDENTIFIER,EVENT,SEVERITY,AREADESC,ONSET,EXPIRES"

    private fun dwd(line: List<LL>): List<WeatherWarning> {
        val pts = line.map { String.format(Locale.US, "%.3f %.3f", it.lat, it.lon) }.distinct()
        val geom = if (pts.size == 1) "POINT(${pts[0]})" else "LINESTRING(" + pts.joinToString(",") + ")"
        val filter = "SEVERITY IN ('Moderate','Severe','Extreme') AND INTERSECTS(THE_GEOM,$geom)"
        return parseDwd(Http.text(DWD + "&CQL_FILTER=" + java.net.URLEncoder.encode(filter, "UTF-8").replace("+", "%20"), what = "DWD"))
    }

    fun parseDwd(body: String): List<WeatherWarning> = objects(JSONObject(body).optJSONArray("features")).mapNotNull { f ->
        val p = f.optJSONObject("properties") ?: return@mapNotNull null
        val level = severity(p.optString("SEVERITY"))
        if (level == 0) return@mapNotNull null
        val b = f.optJSONArray("bbox")?.takeIf { it.length() == 4 }?.let { b -> DoubleArray(4) { b.optDouble(it) } }
        // ("GLÄTTE": the DWD writes the events in capitals)
        val event = p.optString("EVENT").lowercase(Locale.GERMANY).split(' ').joinToString(" ") { w -> w.replaceFirstChar { it.uppercase(Locale.GERMANY) } }
        WeatherWarning(p.optString("IDENTIFIER") + "|" + event, event, level, p.optString("AREADESC"), time(p.optString("ONSET")), time(p.optString("EXPIRES")), b)
    }

    // ---- Austria: GeoSphere Austria, by municipality ----

    private fun geoSphere(line: List<LL>): List<WeatherWarning> {
        // (one question per place: six along the way are enough for warnings that cover whole districts)
        val at = if (line.size <= 6) line else (0 until 6).map { line[it * (line.size - 1) / 5] }
        return at.map { String.format(Locale.US, "lon=%.2f&lat=%.2f", it.lon, it.lat) }.distinct()
            .flatMap { parseGeoSphere(Http.text("https://warnungen.zamg.at/wsapp/api/getWarningsForCoords?$it&lang=de", what = "GeoSphere")) }
    }

    fun parseGeoSphere(body: String): List<WeatherWarning> {
        val p = JSONObject(body).optJSONObject("properties") ?: return emptyList()
        val place = p.optJSONObject("location")?.optJSONObject("properties")?.optString("name").orEmpty()
        return objects(p.optJSONArray("warnings")).mapNotNull { w ->
            val q = w.optJSONObject("properties") ?: return@mapNotNull null
            val raw = q.optJSONObject("rawinfo") ?: return@mapNotNull null
            // (1 yellow, 2 orange, 3 red: from orange on, like the others)
            val level = raw.optInt("wlevel").takeIf { it >= 2 } ?: return@mapNotNull null
            val event = when (raw.optInt("wtype")) {
                1 -> Lang.t("Sturm", "Storm"); 2 -> Lang.t("Starkregen", "Heavy rain"); 3 -> Lang.t("Schneefall", "Snow"); 4 -> Lang.t("Glatteis", "Black ice")
                5 -> Lang.t("Gewitter", "Thunderstorm"); 6 -> Lang.t("Hitze", "Heat"); 7 -> Lang.t("Kälte", "Cold"); else -> return@mapNotNull null
            }
            WeatherWarning("at-" + q.optString("warnid"), event, level, place, raw.optLong("start") * 1000L, raw.optLong("end") * 1000L)
        }
    }

    // ---- elsewhere: Meteoalarm, only where a country sends its areas' outlines (without them there's no telling who is meant) ----

    private val FEEDS = mapOf("FR" to "france", "SI" to "slovenia", "CH" to "switzerland")
    private class Area(val w: WeatherWarning, val outlines: List<List<LL>>)
    private var feed = ""; private var areas: List<Area> = emptyList(); private var readAt = 0L

    /** (Switzerland's file alone has 6 MB, so a country's is read once an hour, also after a failure.) */
    @Synchronized
    private fun meteoAlarm(name: String, line: List<LL>): List<WeatherWarning> {
        val now = System.currentTimeMillis()
        if (feed != name || now - readAt !in 0..3_600_000L) {
            feed = name; readAt = now; areas = emptyList()
            areas = parseMeteoAlarm(Http.text("https://feeds.meteoalarm.org/api/v1/warnings/feeds-$name", readMs = 30_000, what = "Meteoalarm"), Lang.t("de", "en"))
                .map { Area(it.first, it.second) }
        }
        return areas.filter { a -> a.outlines.any { o -> line.any { inside(it, o) } } }.map { it.w }
    }

    /** Each warning's areas with their outlines, in [lang] when it's given in that (every warning comes in several languages). */
    fun parseMeteoAlarm(body: String, lang: String): List<Pair<WeatherWarning, List<List<LL>>>> = objects(JSONObject(body).optJSONArray("warnings")).flatMap { x ->
        val alert = x.optJSONObject("alert") ?: return@flatMap emptyList()
        val infos = objects(alert.optJSONArray("info"))
        val info = infos.firstOrNull { it.optString("language").startsWith(lang) } ?: infos.firstOrNull { it.optString("language").startsWith("en") } ?: infos.firstOrNull() ?: return@flatMap emptyList()
        val level = severity(info.optString("severity"))
        if (level == 0) return@flatMap emptyList()
        objects(info.optJSONArray("area")).mapNotNull { a ->
            val o = outlines(a.opt("polygon")).ifEmpty { return@mapNotNull null }
            val event = info.optString("event"); val name = a.optString("areaDesc")
            WeatherWarning(alert.optString("identifier") + "|" + name, event, level, name, time(info.optString("onset")), time(info.optString("expires"))) to o
        }
    }

    /** "lat,lon lat,lon …", one outline or a list of them. */
    private fun outlines(raw: Any?): List<List<LL>> = when (raw) { is JSONArray -> (0 until raw.length()).map { raw.optString(it) }; is String -> listOf(raw); else -> emptyList() }
        .map { s -> s.trim().split(' ').mapNotNull { q -> q.split(',').takeIf { it.size == 2 }?.let { (a, b) -> LL(a.toDoubleOrNull() ?: return@mapNotNull null, b.toDoubleOrNull() ?: return@mapNotNull null) } } }
        .filter { it.size >= 3 }

    fun inside(p: LL, outline: List<LL>): Boolean {
        var c = false; var j = outline.size - 1
        for (i in outline.indices) {
            val a = outline[i]; val b = outline[j]
            if ((a.lat > p.lat) != (b.lat > p.lat) && p.lon < (b.lon - a.lon) * (p.lat - a.lat) / (b.lat - a.lat) + a.lon) c = !c
            j = i
        }
        return c
    }

    private fun objects(a: JSONArray?): List<JSONObject> = if (a == null) emptyList() else (0 until a.length()).mapNotNull { a.optJSONObject(it) }
}

/** Looks for warnings on the way of the next hour (or where you are, without a route) every 10 minutes and for a new route, and says each once. */
internal class WeatherWatch(private val n: NavEngine) {
    private var askedAt = 0L
    private var askedFor: Route? = null
    private var busy = false
    private val said = HashSet<String>()

    fun check(p: Fix) {
        val weather = n.prefs.b(PreferenceKeys.WEATHER_WARN, true); val civil = n.prefs.b(PreferenceKeys.CIVIL_WARN, true)
        if (busy || (!weather && !civil) || !n.online() || n.simMode != 0) return
        val cc = n.detectedCountry.uppercase()
        if (!(weather && WeatherSources.covers(cc)) && !(civil && cc == "DE")) return
        val now = System.currentTimeMillis()
        val r = if (n.previewing) null else n.route
        if (now - askedAt < 600_000L && r === askedFor) return
        askedAt = now; askedFor = r; busy = true
        val line = r?.let { nextHour(it) }.orEmpty().ifEmpty { listOf(p.pos) }
        n.scope.launch {
            try {
                val found = withContext(Dispatchers.IO) {
                    // (one service out of reach doesn't keep the other's warnings back)
                    (if (civil && cc == "DE") try { CivilWarnings.along(line) } catch (e: java.io.IOException) { emptyList() } catch (e: org.json.JSONException) { softFail(e); emptyList() } else emptyList()) +
                        (if (weather && WeatherSources.covers(cc)) try { WeatherSources.along(line, cc) } catch (e: java.io.IOException) { emptyList() } else emptyList())
                }
                val t = System.currentTimeMillis()
                // one warning covers many districts: the first along the way is named
                fun place(w: WeatherWarning) = w.box?.let { b -> line.indexOfFirst { it.lat in b[0]..b[2] && it.lon in b[1]..b[3] } }?.takeIf { it >= 0 } ?: line.size
                val fresh = found.filter { it.current(t, if (Vehicle.motorbike) 7_200_000L else 3_600_000L) && it.id !in said }.groupBy { it.id }.map { (_, ws) -> ws.minByOrNull(::place)!! }
                    .sortedWith(compareByDescending<WeatherWarning> { it.level }.thenBy(::place))
                for (w in fresh.take(2)) {
                    said += w.id
                    val (what, where) = w.text(t)
                    n.raiseAlert(if (w.civil) "civil" else "rain", what, 12_000, force = true, sub = where)
                    n.speak(L.spoken { w.text(t).let { (a, b) -> "$a, $b" } }, true)
                }
            } catch (e: java.io.IOException) { }   // (asked again in 10 minutes)
            catch (e: org.json.JSONException) { softFail(e) }
            finally { busy = false }
        }
    }

    /** The route's way of the next hour (two on a motorcycle; at its own average speed, 150 km at most), a point every few kilometres. */
    private fun nextHour(r: Route): List<LL> {
        if (r.len <= 0 || r.time <= 0) return emptyList()
        val from = n.curProgress
        val ahead = min(r.len - from, min(r.len / r.time * (if (Vehicle.motorbike) 7200.0 else 3600.0), 150_000.0))
        val step = max(2000.0, ahead / 45)
        val out = ArrayList<LL>(); var i = 0; var d = from
        while (d <= from + ahead && out.size < 50) {
            while (i < r.cum.size - 1 && r.cum[i + 1] < d) i++
            out += r.pts[i]; d += step
        }
        return out
    }
}
