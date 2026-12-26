package com.headunit.launcher

import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

/**
 * What a kWh costs at a charger, in euros: your own price for its network, else the one it publishes for charging without a contract
 * (MobiData BW's open charge point database, all of Germany, no key, NDW's for the Netherlands and the Federal Office of Energy's for Switzerland), else your own usual price. Asked for a few chargers at a time.
 */
internal object ChargePrices {
    /** [perKwh] with tax; [fee]: once for each charge; [own]: from your settings, not published; [minutes]: what each minute costs from which one on, in order. */
    class Price(val perKwh: Double, val fee: Double = 0.0, val own: Boolean = false, val minutes: List<Pair<Int, Double>> = emptyList()) {
        /** What standing there for [min] minutes adds. */
        fun byTime(min: Int): Double = minutes.withIndex().sumOf { (i, m) -> (minOf(min, minutes.getOrNull(i + 1)?.first ?: Int.MAX_VALUE) - m.first).coerceAtLeast(0) * m.second }
        /** The whole charge: [kwh] in [min] minutes. */
        fun total(kwh: Double, min: Int): Double = perKwh * kwh + fee + byTime(min)
    }

    private const val URL = "https://api.mobidata-bw.de/ocpdb/api/public/datex/v3.5/json/static"
    /** The feed covers Germany. */
    private val AREA = MapBox(47.2, 5.8, 55.1, 15.1)
    /** The Netherlands: a small table made once a day from NDW's open data (tools/nl_prices.py). */
    private val DUTCH = MapBox(50.7, 3.3, 53.6, 7.3)
    private val dutchFile = FileFetch("nl_prices.tsv", "https://github.com/${BuildConfig.UPDATE_REPO}/releases/download/app/nl_prices.tsv", 24 * 3600_000L) { input, w -> input.bufferedReader().copyTo(w) }
    /** Switzerland: the same kind of table, in euros at the day's rate (tools/country_data.py). */
    private val SWISS = MapBox(45.8, 5.9, 47.9, 10.6)
    private val swissFile = FileFetch("ch_prices.tsv", "https://github.com/${BuildConfig.UPDATE_REPO}/releases/download/app/ch_prices.tsv", 24 * 3600_000L) { input, w -> input.bufferedReader().copyTo(w) }
    private const val KEEP_MS = 6 * 3600_000L
    private const val RETRY_MS = 5 * 60_000L
    private const val FAST_KW = 50

    private class Kept(val points: List<Point>?, val at: Long)
    /** A charge point with its price. */
    class Point(val kw: Double, val dc: Boolean, val price: Price)
    private val kept = java.util.concurrent.ConcurrentHashMap<String, Kept>()
    // (the service limits how much is asked at once)
    private val gate = Semaphore(3)

    private fun key(p: LL) = String.format(Locale.US, "%.4f,%.4f", p.lat, p.lon)

    /** The published price at [n], where it's already known. */
    private fun published(n: Nearby): Price? = kept[key(n.place.pos)]?.points?.let { pick(it, n.kw) }

    /** What a kWh costs at [n], as far as it's known without asking. */
    fun known(prefs: Prefs, n: Nearby): Price? = byNetwork(prefs.s(PreferenceKeys.EV_PRICE_NETS, ""), n.op.orEmpty() + " " + n.place.name)
        ?: (if (prefs.b(PreferenceKeys.EV_PRICES_ONLINE, true)) published(n) else null) ?: usual(prefs, n.kw)

    /** Asks for the prices at [list] that aren't known yet, for [maxMs] at most. Never throws. */
    suspend fun fetch(ctx: android.content.Context, prefs: Prefs, list: List<Nearby>, maxMs: Long) {
        if (!prefs.b(PreferenceKeys.EV_PRICES_ONLINE, true)) return
        val now = System.currentTimeMillis()
        val ask = list.map { it.place.pos }.filter { p -> (p in AREA || p in DUTCH || p in SWISS) && kept[key(p)].let { k -> k == null || now - k.at !in 0..(if (k.points == null) RETRY_MS else KEEP_MS) } }.distinctBy { key(it) }
        if (ask.isEmpty()) return
        withTimeoutOrNull(maxMs) {
            for ((land, file) in listOf(DUTCH to dutchFile, SWISS to swissFile)) {
                val there = ask.filter { it in land }
                if (there.isNotEmpty()) withContext(Dispatchers.IO) {
                    val found = try { file.get(ctx)?.useLines { table(it, there) } } catch (e: Exception) { softFail(e); null }.orEmpty()
                    // (near the border the German ones are asked for below)
                    for (p in there) if (p in found || p !in AREA) kept[key(p)] = Kept(found[p].orEmpty(), System.currentTimeMillis())
                }
            }
            coroutineScope { ask.filter { p -> p in AREA && !((p in DUTCH || p in SWISS) && !kept[key(p)]?.points.isNullOrEmpty()) }.map { p -> async(Dispatchers.IO) { gate.withPermit { kept[key(p)] = Kept(one(p), System.currentTimeMillis()) } } }.awaitAll() }
        }
        if (kept.size > 600) kept.entries.sortedBy { it.value.at }.take(300).forEach { kept.remove(it.key) }
    }

    private fun one(p: LL): List<Point>? = try {
        parse(Http.text("$URL?lat=${String.format(Locale.US, "%.5f", p.lat)}&lon=${String.format(Locale.US, "%.5f", p.lon)}&radius=120&limit=20&exclude_source_uid=bnetza_api", what = "MobiData BW"))
    } catch (e: Exception) { softFail(e); null }

    /** A country's table's prices within 120 m of each of [at]: "lat, lon, kW, 1 for DC, € a kWh, € a charge, minute prices as from:€", separated by tabs. */
    fun table(lines: Sequence<String>, at: List<LL>): Map<LL, List<Point>> {
        val out = HashMap<LL, ArrayList<Point>>()
        for (line in lines) {
            val t = line.split('\t'); if (t.size < 6) continue
            val pos = LL(t[0].toDoubleOrNull() ?: continue, t[1].toDoubleOrNull() ?: continue)
            for (p in at) if (Math.abs(p.lat - pos.lat) < 0.002 && Geo.dist(p, pos) < 120.0) {
                val steps = t.getOrNull(6).orEmpty().split(' ').mapNotNull { s -> s.split(':').takeIf { it.size == 2 }?.let { (m, v) -> (m.toIntOrNull() ?: return@mapNotNull null) to (v.toDoubleOrNull() ?: return@mapNotNull null) } }
                out.getOrPut(p) { ArrayList() } += Point(t[2].toDoubleOrNull() ?: 0.0, t[3] == "1", Price(t[4].toDoubleOrNull() ?: continue, t[5].toDoubleOrNull() ?: 0.0, minutes = steps))
            }
        }
        return out
    }

    /** The charge points with a price per kWh in the service's answer. */
    fun parse(text: String): List<Point> {
        val out = ArrayList<Point>()
        fun JSONObject.each(k: String, f: (JSONObject) -> Unit) { optJSONArray(k)?.let { a: JSONArray -> for (i in 0 until a.length()) a.optJSONObject(i)?.let(f) } }
        JSONObject(text).optJSONObject("payload")?.optJSONObject("aegiEnergyInfrastructureTablePublication")?.each("energyInfrastructureTable") { t ->
            t.each("energyInfrastructureSite") { s -> s.each("energyInfrastructureStation") { st -> st.each("refillPoint") { r ->
                val e = r.optJSONObject("aegiElectricChargingPoint") ?: return@each
                val kw = e.optJSONArray("availableChargingPower")?.let { a -> (0 until a.length()).maxOfOrNull { a.optDouble(it, 0.0) } } ?: 0.0
                val dc = e.optJSONObject("currentType")?.optString("value") == "dc"
                e.each("electricEnergy") { en -> en.each("energyRate") { rate -> priceOf(rate)?.let { out += Point(kw / 1000.0, dc, it) } } }
            } } }
        }
        return out
    }

    /** A rate's price per kWh in euros with tax, the dearest one where it changes over the day. Null for another currency or none. */
    private fun priceOf(rate: JSONObject): Price? {
        if (rate.optJSONObject("ratePolicy")?.optString("value") != "adHoc" || rate.optJSONArray("applicableCurrency")?.optString(0).let { !it.isNullOrEmpty() && it != "EUR" }) return null
        val a = rate.optJSONArray("energyPrice") ?: return null
        var kwh = 0.0; var fee = 0.0; val steps = java.util.TreeMap<Int, Double>()
        for (i in 0 until a.length()) {
            val o = a.optJSONObject(i) ?: continue
            // (left open whether tax is in it: taken as the price to pay. Without a rate it's Germany's 19 %)
            val tax = if (o.has("taxIncluded") && !o.isNull("taxIncluded") && !o.optBoolean("taxIncluded")) 1.0 + o.optDouble("taxRate", 19.0).let { if (it.isNaN()) 19.0 else it } / 100.0 else 1.0
            val v = o.optDouble("value", 0.0) * tax
            when (o.optJSONObject("priceType")?.optString("value")) { "pricePerKWh" -> kwh = maxOf(kwh, v); "flatRate" -> fee = maxOf(fee, v)
                "pricePerMinute" -> (o.optJSONObject("timeBasedApplicability")?.optInt("fromMinute", 0) ?: 0).let { from -> steps[from] = maxOf(steps[from] ?: 0.0, v) } }
        }
        return if (kwh in 0.05..3.0) Price(kwh, fee.takeIf { it <= 20.0 } ?: 0.0, minutes = if (steps.values.any { it in 0.001..5.0 }) steps.map { (m, v) -> m to (v.takeIf { it <= 5.0 } ?: 0.0) } else emptyList()) else null
    }

    /** The price at the points a car would use: the fast ones when the charger is known as fast; of several networks at one place the middle one. */
    fun pick(points: List<Point>, kw: Int?): Price? {
        val fast = points.filter { it.kw >= FAST_KW - 1 }; val slow = points - fast.toSet()
        val l = (if (kw == null || kw >= FAST_KW) fast.ifEmpty { slow.takeIf { kw == null } } else slow.ifEmpty { null }).orEmpty()
        return l.map { it.price }.sortedBy { it.perKwh }.let { it.getOrNull(it.size / 2) }
    }

    private fun num(s: String): Double? = s.trim().replace(',', '.').toDoubleOrNull()?.let { if (it > 3.0) it / 100.0 else it }?.takeIf { it > 0.0 }

    /** Your usual price for a charger of [kw]. */
    private fun usual(prefs: Prefs, kw: Int?): Price? = num(prefs.s(if (kw == null || kw >= FAST_KW) PreferenceKeys.EV_PRICE_DC else PreferenceKeys.EV_PRICE_AC, ""))?.let { Price(it, own = true) }

    /** Your price for the network named in [text], from "EnBW 0,59; Ionity 0.39". */
    fun byNetwork(list: String, text: String): Price? = networks(list).firstOrNull { (name, _) -> text.contains(name, ignoreCase = true) }?.let { Price(it.second, own = true) }

    fun networks(list: String): List<Pair<String, Double>> = list.split(';', '\n').mapNotNull { part ->
        val m = Regex("^(.*?)[\\s=:]+(\\d+(?:[.,]\\d+)?)\\s*(?:€|ct|cent|euro)?\\s*$", RegexOption.IGNORE_CASE).find(part.trim()) ?: return@mapNotNull null
        val name = m.groupValues[1].trim(); val v = num(m.groupValues[2])
        if (name.length < 2 || v == null) null else name to v
    }

    fun perKwh(p: Price): String = money(p.perKwh) + "/kWh" + minuteText(p)
    /** " + 0,24 €/Min. ab 30 Min.", for the first minutes that cost anything. */
    private fun minuteText(p: Price): String {
        val (from, v) = p.minutes.firstOrNull { it.second > 0.0 } ?: return ""
        val after = if (from == 0) "" else if (from % 60 == 0) Lang.t(" ab ${from / 60} Std.", " after ${from / 60} h") else Lang.t(" ab $from Min.", " after $from min")
        return " + " + money(v) + Lang.t("/Min.", "/min") + after
    }
    fun money(v: Double): String = String.format(L.locale, "%.2f €", v)
}
