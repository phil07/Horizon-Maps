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
    fun covers(cc: String) = cc == "DE" || cc == "AT" || cc == "US" || cc == "CA" || cc == "JP" || cc in FEEDS || cc in BY_CODE

    fun along(ctx: android.content.Context, line: List<LL>, cc: String): List<WeatherWarning> = when (cc) {
        "DE" -> dwd(line)
        "AT" -> geoSphere(line)
        "US" -> unitedStates(line)
        "CA" -> canada(line)
        "JP" -> japan(ctx, line)
        in BY_CODE -> byCode(ctx, cc, line)
        in FROM_YELLOW -> meteoAlarm(FEEDS.getValue(cc), line)
        // (these come in English or their own language only: "WIND")
        else -> FEEDS[cc]?.let { meteoAlarm(it, line) }.orEmpty().filter { it.level >= 3 }.mapNotNull { w -> eventName(w.event)?.let { w.copy(event = it) } }
    }

    /** Six places along the way: enough for warnings that cover whole districts, where there's one question for each. */
    private fun six(line: List<LL>) = if (line.size <= 6) line else (0 until 6).map { line[it * (line.size - 1) / 5] }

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
        return six(line).map { String.format(Locale.US, "lon=%.2f&lat=%.2f", it.lon, it.lat) }.distinct()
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

    // ---- the United States: National Weather Service (public domain), by place ----

    private fun unitedStates(line: List<LL>): List<WeatherWarning> = six(line).map { String.format(Locale.US, "%.2f,%.2f", it.lat, it.lon) }.distinct()
        .flatMap { parseNws(Http.text("https://api.weather.gov/alerts/active?point=$it", what = "NWS")) }

    /** Watches and warnings (severe and extreme); advisories are left out. */
    fun parseNws(body: String): List<WeatherWarning> = objects(JSONObject(body).optJSONArray("features")).mapNotNull { f ->
        val p = f.optJSONObject("properties") ?: return@mapNotNull null
        val level = severity(p.optString("severity"))
        if (level < 3 || p.optString("status") != "Actual" || p.optString("messageType") == "Cancel") return@mapNotNull null
        // ("expires" is when the text is renewed, "ends" when the weather is over)
        val end = if (p.isNull("ends")) p.optString("expires") else p.optString("ends")
        WeatherWarning(p.optString("id"), p.optString("event"), level, p.optString("areaDesc").substringBefore(';'), time(p.optString("onset")), time(end))
    }

    // ---- Canada: Environment and Climate Change Canada, with the areas' outlines ----

    private fun canada(line: List<LL>): List<WeatherWarning> {
        val b = String.format(Locale.US, "%.2f,%.2f,%.2f,%.2f", line.minOf { it.lon } - 0.01, line.minOf { it.lat } - 0.01, line.maxOf { it.lon } + 0.01, line.maxOf { it.lat } + 0.01)
        return parseCanada(Http.text("https://api.weather.gc.ca/collections/weather-alerts/items?f=json&limit=200&bbox=$b", what = "ECCC"), if (L.lang == "fr") "fr" else "en")
            .filter { a -> a.second.any { o -> line.any { inside(it, o) } } }.map { it.first }
    }

    fun parseCanada(body: String, lang: String): List<Pair<WeatherWarning, List<List<LL>>>> = objects(JSONObject(body).optJSONArray("features")).mapNotNull { f ->
        val p = f.optJSONObject("properties") ?: return@mapNotNull null
        if (p.optString("alert_type") != "warning" || p.optString("status_en") in setOf("ended", "cancelled")) return@mapNotNull null
        val g = f.optJSONObject("geometry") ?: return@mapNotNull null
        val polys = g.optJSONArray("coordinates")?.let { if (g.optString("type") == "Polygon") JSONArray().put(it) else it } ?: return@mapNotNull null
        val rings = (0 until polys.length()).mapNotNull { polys.optJSONArray(it)?.optJSONArray(0) }.map { r -> (0 until r.length()).mapNotNull { r.optJSONArray(it) }.map { LL(it.optDouble(1), it.optDouble(0)) } }
        val name = p.optString("feature_name_$lang"); val event = p.optString("alert_name_$lang").replaceFirstChar { it.uppercase() }
        WeatherWarning("ca-" + p.optString("alert_code") + "|" + p.optString("event_end_datetime"), event, if (p.optString("risk_colour_en") == "red") 4 else 3, name,
            time(p.optString("validity_datetime")), time(p.optString("event_end_datetime").ifEmpty { p.optString("expiration_datetime") })) to rings
    }

    // ---- Japan: Japan Meteorological Agency, by region ----

    private const val JMA = "https://www.jma.go.jp/bosai/warning/data/r8/map.json"
    private var jma: List<Coded> = emptyList(); private var jmaAt = 0L

    /** (One file for all of Japan, the same for everyone: read every ten minutes, also after a failure.) */
    @Synchronized
    private fun japan(ctx: android.content.Context, line: List<LL>): List<WeatherWarning> {
        val now = System.currentTimeMillis()
        if (now - jmaAt !in 0..590_000L) { jmaAt = now; jma = emptyList(); jma = parseJma(Http.text(JMA, readMs = 20_000, what = "JMA"), now) }
        if (jma.isEmpty()) return emptyList()
        val here = WarnAreas.areas(ctx, "JP").filter { a -> line.any { it in a } }
        return here.flatMap { a -> jma.filter { "JP" + it.code == a.code }.map { it.w.copy(area = (if (L.lang == "ja") a.also.getOrNull(1) else a.also.firstOrNull()).orEmpty()) } }
    }

    /** The warnings in force, by region code. Not the advisories (out somewhere every day), nor those for waves and tides. */
    fun parseJma(body: String, now: Long): List<Coded> {
        val all = objects(JSONArray(body))
        // (they stopped renewing an older file without a word: one with nothing from the last two days isn't believed)
        if (all.none { now - time(it.optString("reportDatetime")) < 2 * 86_400_000L }) return emptyList()
        return all.flatMap { x ->
            objects(x.optJSONObject("warning")?.optJSONArray("class10Items")).flatMap { a ->
                objects(a.optJSONArray("kinds")).filter { it.optString("status") != "解除" }.mapNotNull { k ->
                    val (event, level) = jmaKind(k.optString("code")) ?: return@mapNotNull null
                    val code = a.optString("areaCode")
                    Coded(code, WeatherWarning("jp-" + k.optString("code") + "|" + code + "|" + x.optString("reportDatetime").take(10), event, level, "", 0L, 0L))
                }
            }
        }
    }

    /** What a code means and how bad it is: a warning (3), or a danger or emergency warning (4). */
    private fun jmaKind(code: String): Pair<String, Int>? = when (code) {
        "03", "43", "33" -> Lang.t("Starkregen", "Heavy rain")
        "09", "49", "39" -> Lang.t("Erdrutschgefahr", "Danger of landslides")
        "05", "35" -> Lang.t("Sturm", "Storm")
        "02", "32" -> Lang.t("Schneesturm", "Snowstorm")
        "06", "36" -> Lang.t("Starker Schneefall", "Heavy snow")
        else -> null
    }?.let { it to if (code[0] == '0') 3 else 4 }

    // ---- Europe: Meteoalarm. These countries only name their areas' codes, see [WarnAreas] ----

    private val BY_CODE = mapOf("BA" to "bosnia-herzegovina", "BE" to "belgium", "BG" to "bulgaria", "CY" to "cyprus", "CZ" to "czechia", "DK" to "denmark", "ES" to "spain",
        "FI" to "finland", "FR" to "france", "GR" to "greece", "HR" to "croatia", "HU" to "hungary", "IE" to "ireland", "IT" to "italy", "LT" to "lithuania", "MD" to "moldova",
        "ME" to "montenegro", "MK" to "republic-of-north-macedonia", "MT" to "malta", "NL" to "netherlands", "PL" to "poland", "PT" to "portugal", "RO" to "romania", "RS" to "serbia", "SK" to "slovakia")
    /** A warning and the code of its area. */
    class Coded(val code: String, val w: WeatherWarning)
    private var codedFor = ""; private var coded: List<Coded> = emptyList(); private var codedAt = 0L

    /** (The short list, a tenth of the size of the full one; a country's is read once every half hour, also after a failure.) */
    @Synchronized
    private fun byCode(ctx: android.content.Context, cc: String, line: List<LL>): List<WeatherWarning> {
        val now = System.currentTimeMillis()
        if (codedFor != cc || now - codedAt !in 0..1_800_000L) {
            codedFor = cc; codedAt = now; coded = emptyList()
            val body = Http.text("https://feeds.meteoalarm.org/feeds/meteoalarm-legacy-atom-" + BY_CODE.getValue(cc), readMs = 30_000, what = "Meteoalarm")
            coded = try { parseAtom(android.util.Xml.newPullParser().apply { setInput(java.io.StringReader(body)) }) } catch (e: org.xmlpull.v1.XmlPullParserException) { throw java.io.IOException(e) }
        }
        if (coded.isEmpty()) return emptyList()
        val here = WarnAreas.along(ctx, cc, line)
        return coded.filter { it.code in here }.map { it.w }
    }

    /** The warnings from orange on: yellow ones are out for half a country on many days. */
    fun parseAtom(p: org.xmlpull.v1.XmlPullParser): List<Coded> {
        val out = ArrayList<Coded>(); var f = HashMap<String, String>(); val codes = ArrayList<String>(); var inEntry = false
        while (true) when (p.next()) {
            org.xmlpull.v1.XmlPullParser.END_DOCUMENT -> return out
            org.xmlpull.v1.XmlPullParser.START_TAG -> when (val name = p.name.substringAfter(':')) {
                "entry" -> { inEntry = true; f = HashMap(); codes.clear() }
                "value" -> if (inEntry) codes += p.nextText().trim()
                "event", "severity", "areaDesc", "onset", "expires", "identifier", "status", "message_type" -> if (inEntry) f[name] = p.nextText().trim()
            }
            org.xmlpull.v1.XmlPullParser.END_TAG -> if (p.name.substringAfter(':') == "entry") {
                inEntry = false
                val level = severity(f["severity"].orEmpty()); val event = eventName(f["event"].orEmpty())
                if (level >= 3 && event != null && f["status"] == "Actual" && f["message_type"] != "Cancel") for (c in codes.distinct())
                    out += Coded(c, WeatherWarning(f["identifier"].orEmpty() + "|" + event, event, level, f["areaDesc"].orEmpty(), time(f["onset"].orEmpty()), time(f["expires"].orEmpty())))
            }
        }
    }

    /** "Orange Wind Warning" as a word in the app's language; null for the coast, which says nothing about the road. */
    fun eventName(raw: String): String? {
        val s = raw.lowercase(Locale.ROOT)
        return when {
            "coast" in s || "marine" in s || "wave" in s && "heat" !in s && "cold" !in s -> null
            "thunder" in s -> Lang.t("Gewitter", "Thunderstorm")
            "avalanche" in s -> Lang.t("Lawinen", "Avalanches")
            "snow" in s || "ice" in s -> Lang.t("Schnee und Eis", "Snow and ice")
            "wind" in s || "storm" in s -> Lang.t("Sturm", "Storm")
            "flood" in s -> Lang.t("Hochwasser", "Flooding")
            "rain" in s -> Lang.t("Starkregen", "Heavy rain")
            "fog" in s -> Lang.t("Nebel", "Fog")
            "fire" in s -> Lang.t("Waldbrandgefahr", "Forest fire danger")
            "high" in s && "temp" in s || "heat" in s -> Lang.t("Hitze", "Heat")
            "low" in s && "temp" in s || "cold" in s || "frost" in s -> Lang.t("Kälte", "Cold")
            else -> raw
        }
    }

    // ---- and these send their areas' outlines ----

    private val FEEDS = mapOf("SI" to "slovenia", "CH" to "switzerland", "EE" to "estonia", "GB" to "united-kingdom", "IL" to "israel", "IS" to "iceland", "LV" to "latvia",
        "NO" to "norway", "SE" to "sweden", "UA" to "ukraine")
    private val FROM_YELLOW = setOf("SI", "CH")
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
                        (if (weather && WeatherSources.covers(cc)) try { WeatherSources.along(n.ctx, line, cc) } catch (e: java.io.IOException) { emptyList() } else emptyList())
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
