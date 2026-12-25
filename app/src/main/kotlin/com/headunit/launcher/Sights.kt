package com.headunit.launcher

import java.net.URLEncoder
import java.util.Locale
import org.json.JSONObject

/** Places worth seeing, from Wikipedia: the articles round a point that are long enough to be about something known. Only when asked for. */
internal object Sights {
    /** The Wikipedia of the app's language. */
    fun wiki(lang: String): String = when { lang.startsWith("es") -> "es"; lang.startsWith("zh") -> "zh"; lang == "nb" -> "no"; Regex("[a-z]{2,3}").matches(lang) -> lang; else -> "en" }

    /** Towns, districts, stations and the like aren't sights. */
    private val NOT = setOf("country", "satellite", "adm1st", "adm2nd", "adm3rd", "city", "isle", "railwaystation", "airport", "edu", "event", "pass", "camera")

    /** (many of them have no kind given, only a description: "Municipality in Tyrol", "Gemeinde in Deutschland", "Austrian metals manufacturer") */
    private val NOT_ABOUT = Regex("^(human settlement|municipality|town|city|village|hamlet|area|district|borough|market town|gemeinde|stadt|markt|ortsteil|ortschaft|stadtteil|dorf|kreisstadt|große kreisstadt|landkreis|bezirk|weiler|siedlung|commune|ville|comune|municipio|gemeente|plaats)\\b|" +
        "\\b(railway|station|bahnhof|bahnstrecke|company|manufacturer|unternehmen|school|schule|gymnasium|championships?|meteorite|autobahn|motorway|bundesstraße)\\b", RegexOption.IGNORE_CASE)

    /** The best known within 10 km of [c], [most] at most. Blocking. */
    fun near(c: LL, lang: String, most: Int): List<Nearby> {
        val w = wiki(lang)
        val url = "https://$w.wikipedia.org/w/api.php?action=query&format=json&formatversion=2&generator=geosearch&ggsradius=10000&ggslimit=200&ggscoord=" +
            URLEncoder.encode(String.format(Locale.US, "%.4f|%.4f", c.lat, c.lon), "UTF-8") + "&prop=" + URLEncoder.encode("info|coordinates|description", "UTF-8") + "&colimit=max&coprop=type"
        return parse(Http.text(url, what = "Wikipedia"), c, most)
    }

    fun parse(body: String, c: LL, most: Int): List<Nearby> {
        val o = JSONObject(body)
        // (too busy: said so in an ordinary answer)
        o.optJSONObject("error")?.let { throw java.io.IOException("Wikipedia: " + it.optString("code")) }
        val a = o.optJSONObject("query")?.optJSONArray("pages") ?: return emptyList()
        class Page(val near: Nearby, val length: Int)
        return (0 until a.length()).mapNotNull { a.optJSONObject(it) }.mapNotNull { p ->
            val at = p.optJSONArray("coordinates")?.optJSONObject(0) ?: return@mapNotNull null
            if (at.optString("type") in NOT || p.optString("title").isBlank()) return@mapNotNull null
            val pos = LL(at.optDouble("lat"), at.optDouble("lon")); if (pos.lat.isNaN() || pos.lon.isNaN()) return@mapNotNull null
            val about = p.optString("description").trim()
            if (NOT_ABOUT.containsMatchIn(about)) return@mapNotNull null
            Page(Nearby(Place(p.optString("title").replace(Regex(" \\([^)]*\\)$"), ""), about, pos), Geo.dist(c, pos), about.take(90)), p.optInt("length"))
        }.sortedByDescending { it.length }.take(most).map { it.near }
    }

    /** Along the way: asked at up to 4 points of the next [reach] metres, nothing further than 8 km from it. */
    fun along(r: Route, progress: Double, reach: Double, lang: String): List<Nearby> {
        val end = minOf(r.len, progress + reach); val n = ((end - progress) / 18_000.0).toInt().coerceIn(1, 4)
        var failed: Exception? = null
        val got = (0 until n).flatMap { i -> try { near(r.at(progress + (end - progress) * (i + 0.5) / n), lang, 8) } catch (e: Exception) { failed = e; emptyList() } }
        if (got.isEmpty()) failed?.let { throw it }
        return got.distinctBy { it.place.pos }.mapNotNull { s ->
            val (at, off) = RouteExtras.project(r, s.place.pos, 8000.0, progress) ?: return@mapNotNull null
            if (at < progress - 100.0) null else s.copy(dist = at - progress, detourMin = Math.round(off * 2 * 1.4 / 1000.0 / 45.0 * 60.0).toInt(), ahead = true)
        }
    }
}
