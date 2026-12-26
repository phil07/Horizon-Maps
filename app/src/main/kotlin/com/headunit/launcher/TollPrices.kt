package com.headunit.launcher

import android.content.Context
import org.json.JSONObject
import java.time.LocalDate
import java.util.Locale

/**
 * What vignettes and section tolls cost: a small list kept with the app's code (assets/tolls.json) and fetched again from there once a day,
 * so a new price needs no new version. It is the same file for everyone. Tolls by distance come from HERE, with your own key ([hereTotal]).
 */
internal object TollPrices {
    private const val NAME = "tolls.json"
    private val file = FileFetch("tolls_online.json", "https://raw.githubusercontent.com/${BuildConfig.UPDATE_REPO}/main/app/src/main/assets/$NAME", 24 * 3600_000L) { input, w ->
        val t = input.bufferedReader().readText(); Prices(t); w.write(t)
    }
    /** One price: [days] it is valid (0: one drive); [old]: from an earlier year, as the list has none for this one yet. */
    class Price(val value: Double, val currency: String, val days: Int, val old: Int? = null)

    class Prices(text: String) {
        private val o = JSONObject(text)
        /** The price of [name] on [day]: of those that have begun, the latest. */
        private fun of(group: String, name: String, day: LocalDate): Price? {
            val a = o.getJSONObject(group).optJSONArray(name) ?: return null
            return (0 until a.length()).map { a.getJSONObject(it) }.filter { LocalDate.parse(it.getString("from")) <= day }.maxByOrNull { it.getString("from") }
                ?.let { Price(it.getDouble("price"), it.optString("cur", "EUR"), it.optInt("days"), LocalDate.parse(it.getString("from")).year.takeIf { y -> y < day.year }) }
        }
        fun vignette(cc: String, day: LocalDate): Price? = of("vignettes", cc, day)
        fun section(name: String, day: LocalDate): Price? = of("sections", name, day)
        /** The rates by distance in [cc] on [day] (see [AsiaTolls]): of those that have begun, the latest. */
        fun distance(cc: String, day: LocalDate): JSONObject? {
            val a = o.optJSONObject("distance")?.optJSONArray(cc) ?: return null
            return (0 until a.length()).map { a.getJSONObject(it) }.filter { LocalDate.parse(it.getString("from")) <= day }.maxByOrNull { it.getString("from") }
        }
    }

    @Volatile private var now: Prices? = null

    /** The list, fetched afresh when it's a day old. Blocking; null only when even the built-in one can't be read. */
    fun load(ctx: Context): Prices? {
        val got = try { file.get(ctx)?.let { Prices(it.readText()) } } catch (e: Exception) { softFail(e); null }
        val p = got ?: now ?: builtIn(ctx)
        now = p
        return p
    }
    private fun builtIn(ctx: Context): Prices? = try { Prices(ctx.assets.open(NAME).bufferedReader().use { it.readText() }) } catch (e: Exception) { softFail(e); null }

    /** The rates by distance in [cc] (a list fetched before there were any: the built-in ones). Blocking. */
    fun distance(ctx: Context, cc: String, day: LocalDate): JSONObject? = load(ctx)?.distance(cc, day) ?: builtIn(ctx)?.distance(cc, day)

    fun money(v: Double, cur: String): String = when (cur) {
        "EUR" -> String.format(L.locale, "%.2f €", v)
        else -> String.format(L.locale, if (v % 1.0 == 0.0) "%.0f %s" else "%.2f %s", v, cur)
    }

    fun text(p: Price): String = (when (p.days) { 0 -> ""; 1 -> Lang.t("1 Tag ", "1 day "); 365 -> Lang.t("1 Jahr ", "1 year "); else -> Lang.t("${p.days} Tage ", "${p.days} days ") }) + money(p.value, p.currency) + (p.old?.let { Lang.t(", Stand $it", ", as of $it") } ?: "")

    // ---- by distance, from HERE ----

    /** A request for HERE's way along the same roads as [r] and its tolls: points of the route it has to pass, about one every 25 km. */
    internal fun hereUrl(key: String, r: Route, points: Int): String {
        fun ll(p: LL) = String.format(Locale.US, "%.5f,%.5f", p.lat, p.lon)
        val via = (1..points).joinToString("") { "&via=" + ll(r.at(r.len * it / (points + 1))) + "!passThrough=true" }
        val size = if (!Vehicle.lorry) "&transportMode=car" else "&transportMode=truck&vehicle%5Bheight%5D=${Vehicle.heightCm}&vehicle%5Bwidth%5D=${Vehicle.widthCm}&vehicle%5Blength%5D=${Vehicle.lengthCm}" +
            "&vehicle%5BgrossWeight%5D=${Vehicle.weightT10 * 100}"
        return "https://router.hereapi.com/v8/routes?origin=" + ll(r.pts.first()) + "&destination=" + ll(r.pts.last()) + via + size +
            "&return=summary,tolls&currency=EUR&apiKey=" + java.net.URLEncoder.encode(key, "UTF-8")
    }

    /** HERE's answer: the way's length in metres and the tolls in euros, the cheapest way to pay each, without vignettes. */
    internal fun parseHere(text: String): Pair<Double, Double>? {
        val s = JSONObject(text).optJSONArray("routes")?.optJSONObject(0)?.optJSONArray("sections") ?: return null
        var len = 0.0; var sum = 0.0
        for (i in 0 until s.length()) {
            val sec = s.getJSONObject(i)
            len += sec.optJSONObject("summary")?.optDouble("length", 0.0) ?: 0.0
            val tolls = sec.optJSONArray("tolls") ?: continue
            for (k in 0 until tolls.length()) {
                val fares = tolls.getJSONObject(k).optJSONArray("fares") ?: continue
                // (a fare with a pass is a vignette or a season ticket: those are in the list above)
                sum += (0 until fares.length()).map { fares.getJSONObject(it) }.filter { !it.has("pass") }.mapNotNull { f ->
                    val p = f.optJSONObject("convertedPrice") ?: f.optJSONObject("price")?.takeIf { it.optString("currency") == "EUR" } ?: return@mapNotNull null
                    p.optDouble("value", Double.NaN).takeIf { !it.isNaN() } ?: p.optDouble("minimum", Double.NaN).takeIf { !it.isNaN() }
                }.minOrNull() ?: 0.0
            }
        }
        return len to sum
    }

    /** The tolls along [r] in euros by HERE, or null when it isn't known (no key, no answer, or HERE went another way). Blocking, never throws. */
    fun hereTotal(prefs: Prefs, r: Route): Double? {
        val key = prefs.s(PreferenceKeys.HERE_KEY, "").trim()
        // (a motorhome over 3.5 t pays other rates than a car, which HERE can't be told)
        if (key.isEmpty() || !prefs.b(PreferenceKeys.HERE_TOLLS, true) || r.pts.size < 2 || r.len < 5000.0 || Vehicle.motorbike || (Vehicle.heavy && !Vehicle.lorry)) return null
        return try {
            val (len, sum) = parseHere(Http.text(hereUrl(key, r, (r.len / 25_000.0).toInt().coerceIn(2, 20)), what = "HERE")) ?: return null
            sum.takeIf { sameWay(len, r.len) }
        } catch (e: Exception) { softFail(e); null }
    }

    internal fun sameWay(a: Double, b: Double) = kotlin.math.abs(a - b) <= b * 0.04 + 1500.0
}
