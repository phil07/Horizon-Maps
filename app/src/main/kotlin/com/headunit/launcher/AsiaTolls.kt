package com.headunit.launcher

import android.content.Context
import org.json.JSONObject
import java.time.LocalDate
import java.time.ZoneId

/** A stretch of a route on a toll road, [off] to [end] metres along it. [names]: what the road is called, as far as it's known. */
class TollPart(val off: Double, val end: Double, val names: String)

/**
 * What the motorways of Japan, Taiwan and South Korea cost, worked out on the device from the operators' published rates (the "distance" part of
 * assets/tolls.json), as nobody gives the prices away for free. An estimate: without discounts at night, at weekends or on holidays.
 */
internal object AsiaTolls {
    /** [amount] in the country's money. [city]: a city expressway is on the way, which costs more when paid in cash. */
    class Total(val cc: String, val amount: Double, val city: Boolean = false)

    private val JAPAN = MapBox(24.0, 122.9, 46.0, 146.0)
    private val TAIWAN = MapBox(21.8, 119.9, 25.4, 122.1)
    private val KOREA = MapBox(33.9, 124.5, 38.7, 129.65)
    /** Japan's island next to Korea. */
    private val TSUSHIMA = MapBox(33.9, 129.1, 34.75, 129.65)

    fun country(p: LL): String? = when { p in TAIWAN -> "TW"; p in KOREA && p !in TSUSHIMA -> "KR"; p in JAPAN -> "JP"; else -> null }

    /** A toll section cut where the road changes, so each part has its own road's name. */
    fun cut(off: Double, end: Double, steps: List<Step>): List<TollPart> {
        val at = listOf(off) + steps.map { it.off }.filter { it > off && it < end }.distinct().sorted() + end
        return at.zipWithNext { a, b -> TollPart(a, b, steps.lastOrNull { it.off <= a + 1.0 }?.let { it.street + " " + it.ref }.orEmpty().trim()) }
    }

    // ---- Japan ----

    private enum class Net { MOTORWAY, AQUA, TOKYO, OSAKA, NAGOYA, FUKUOKA, KITAKYUSHU }
    private val CITY = listOf(Net.TOKYO to Regex("首都高|Shuto", RegexOption.IGNORE_CASE), Net.OSAKA to Regex("阪神高速|Hanshin Exp", RegexOption.IGNORE_CASE),
        Net.NAGOYA to Regex("名古屋高速|Nagoya Exp", RegexOption.IGNORE_CASE), Net.FUKUOKA to Regex("福岡(都市)?高速|Fukuoka (Urban )?Exp", RegexOption.IGNORE_CASE),
        Net.KITAKYUSHU to Regex("北九州(都市)?高速|Kitakyushu (Urban )?Exp", RegexOption.IGNORE_CASE))
    /** An ordinary road: the way off the motorway is often marked as part of it. */
    private val PLAIN = Regex("(国道|県道|都道|府道|道道|市道)\\s*[0-9０-９]*|National Highway|Prefectural", RegexOption.IGNORE_CASE)
    private val FAST = Regex("高速|自動車道|道路|バイパス|有料|ライン|Exp|Motorway|Bypass|Toll|\\bE\\d", RegexOption.IGNORE_CASE)
    private val SHIMANAMI = Regex("西瀬戸|しまなみ|Nishi-?Seto|Shimanami", RegexOption.IGNORE_CASE)

    /** The Tokyo Bay Aqua-Line, a flat price of its own. */
    private val AQUA = MapBox(35.40, 139.795, 35.515, 139.935)
    /** Where a kilometre costs more: round Tokyo, Osaka and Nagoya. */
    private val DENSE = listOf(MapBox(35.40, 139.33, 36.03, 140.35), MapBox(34.45, 135.18, 35.02, 135.90), MapBox(34.95, 136.72, 35.33, 137.17))
    /** The long bridges to Shikoku, by their names in the price list. */
    private val BRIDGES = listOf("akashi" to LL(34.6166, 135.0215), "naruto" to LL(34.2386, 134.6505), "seto" to LL(34.3967, 133.8104))

    /** What a vehicle pays compared with a car (by its class there). */
    private fun ratio(): Double = when {
        Vehicle.motorbike -> 0.8
        Vehicle.lorry -> if (Vehicle.weightT10 < 80) 1.2 else if (Vehicle.weightT10 <= 250) 1.65 else 2.75
        Vehicle.trailer -> 1.2
        else -> 1.0
    }

    private class Run { var km = 0.0; var dense = 0.0; var shimanami = 0.0; val bridges = HashSet<String>() }

    /** The rate goes down with the distance: 1.0 up to 100 km, then less for what is beyond (the list's "far"). */
    private fun tapered(km: Double, o: JSONObject): Double {
        val far = o.getJSONArray("far"); var sum = 0.0; var from = 0.0; var share = 1.0
        for (i in 0 until far.length()) { val a = far.getJSONArray(i); val to = a.getDouble(0); if (km <= to) break; sum += (to - from) * share; from = to; share = a.getDouble(1) }
        return sum + (km - from) * share
    }

    private fun round10(yen: Double) = Math.round(yen / 10.0) * 10.0

    fun japan(r: Route, parts: List<TollPart>, o: JSONObject, day: LocalDate): Total? {
        val k = ratio(); val tax = o.getDouble("tax"); val fixed = o.getDouble("fixed")
        val runs = ArrayList<Run>(); val city = HashMap<Net, Double>()
        var aqua = false; var last: Net? = null; var lastEnd = -1e9
        for (p in parts) {
            if (PLAIN.containsMatchIn(p.names) && !FAST.containsMatchIn(p.names)) continue
            if (p.off - lastEnd > 3000.0) last = null
            val named = CITY.firstOrNull { it.second.containsMatchIn(p.names) }?.first ?: if (p.names.isBlank() && last != null && last != Net.AQUA) last!! else Net.MOTORWAY
            var off = p.off
            while (off < p.end) {
                val step = minOf(STEP, p.end - off); val at = r.at(off + step / 2); val km = step / 1000.0
                val net = if (at in AQUA) Net.AQUA else named
                when (net) {
                    Net.AQUA -> aqua = true
                    Net.MOTORWAY -> {
                        if (last != Net.MOTORWAY || runs.isEmpty()) runs += Run()
                        val run = runs.last(); run.km += km
                        if (DENSE.any { at in it }) run.dense += km
                        if (SHIMANAMI.containsMatchIn(p.names)) run.shimanami += km
                        for ((n, b) in BRIDGES) if (Geo.dist(at, b) < 3000.0) run.bridges += n
                    }
                    else -> city[net] = (city[net] ?: 0.0) + km
                }
                last = net; off += step
            }
            lastEnd = p.end
        }
        var sum = 0.0
        val bridge = o.getJSONObject("bridges")
        // (a few hundred metres between two others is a junction, not a motorway to pay for)
        for (x in runs) if (x.km >= 1.0) {
            val dist = tapered(x.km, o); val extra = x.bridges.sumOf { bridge.getDouble(it) } + x.shimanami * bridge.getDouble("shimanami_km")
            val yen = (dist * (o.getDouble("km") + (o.getDouble("km_dense") - o.getDouble("km")) * x.dense / x.km) * k + extra * k + fixed) * tax
            sum += if (yen > 10_000.0) Math.floor(yen / 100.0) * 100.0 else round10(yen)
        }
        if (aqua) sum += round10(o.getDouble("aqualine") * k)
        for ((net, km) in city) sum += when (net) {
            Net.FUKUOKA -> flat(o.getDouble("fukuoka"), k); Net.KITAKYUSHU -> flat(o.getDouble("kitakyushu"), k)
            else -> {
                val c = o.getJSONObject(when (net) { Net.TOKYO -> "tokyo"; Net.OSAKA -> "osaka"; else -> "nagoya" })
                // (the bigger vehicles in Tokyo keep an older rate for a while)
                val rate = if (k > 1.0 && c.has("km_big") && day < LocalDate.parse(c.getString("big_until"))) c.getDouble("km_big") else c.getDouble("km")
                maxOf(round10((minOf(km, c.getDouble("max_km")) * rate * k + fixed) * tax), round10(c.getDouble("min") * k))
            }
        }
        return if (sum <= 0.0) null else Total("JP", sum, city.keys.any { it == Net.TOKYO || it == Net.OSAKA })
    }

    // (these two only know cars and big vehicles, which pay double)
    private fun flat(car: Double, k: Double) = if (k > 1.2) car * 2 else car

    // ---- Taiwan ----

    /** The freeways that cost something: 1, 3, 3A and 5; the others are free, though a route may mark them. */
    private val TW_ROAD = Regex("[國国]道\\s*([0-9]+)\\s*(甲)?|Freeway\\s*(?:No\\.?\\s*)?([0-9]+)", RegexOption.IGNORE_CASE)
    private fun paid(names: String): Boolean? = TW_ROAD.findAll(names).toList().takeIf { it.isNotEmpty() }?.any { (it.groupValues[1] + it.groupValues[3]) in setOf("1", "3", "5") }

    fun taiwan(parts: List<TollPart>, o: JSONObject): Total? {
        if (Vehicle.motorbike) return null   // (not allowed there)
        var km = 0.0; var on = false
        for (p in parts) {
            // (a junction between two freeways has no number: as the road before it, when it's short)
            on = paid(p.names) ?: (on && p.end - p.off < 2000.0)
            if (on) km += (p.end - p.off) / 1000.0
        }
        val rate = o.getDouble(if (!Vehicle.heavy) "car" else if (Vehicle.lorry && Vehicle.weightT10 > 350) "trailer" else "big")
        val far = o.getDouble("far_km")
        val sum = (minOf(km, far) + maxOf(0.0, km - far) * o.getDouble("far_share") - o.getDouble("free_km")) * rate
        return if (km < 1.0) null else Total("TW", Math.round(maxOf(0.0, sum)).toDouble())
    }

    // ---- South Korea ----

    /** An expressway by its name, or by nothing but its number. */
    private val KR_ROAD = Regex("고속도로|고속국도|인천대교|Expressway|\\bAH1\\b", RegexOption.IGNORE_CASE)
    private val KR_NUMBERS = setOf(1, 10, 12, 14, 15, 16, 17, 20, 25, 27, 29, 30, 32, 35, 37, 40, 45, 50, 52, 55, 60, 65, 100, 102, 104, 105, 110, 120, 130, 151, 153, 171, 251, 253, 300, 301, 400, 451, 500, 551, 600, 700)
    /** The Gyeongbu Expressway inside Seoul's toll gate, which is free. */
    private val KR_FREE = MapBox(37.355, 126.98, 37.56, 127.12)
    private val GYEONGBU = Regex("경부|Gyeongbu|\\bAH1\\b|^1$", RegexOption.IGNORE_CASE)
    /** Round Seoul and down to Daejeon most have six lanes or more, which cost more a kilometre. */
    private val KR_WIDE = MapBox(36.30, 126.4, 37.95, 127.65)
    private val KR_PRIVATE = Regex("논산천안|천안논산|Cheonan", RegexOption.IGNORE_CASE)
    private val KR_AIRPORT = Regex("인천국제공항|Incheon.*Airport", RegexOption.IGNORE_CASE); private val KR_BRIDGE = Regex("인천대교|Incheon.*Bridge", RegexOption.IGNORE_CASE)

    private fun korean(names: String) = KR_ROAD.containsMatchIn(names) || names.split(" / ").all { it.trim().toIntOrNull() in KR_NUMBERS }

    fun korea(r: Route, parts: List<TollPart>, o: JSONObject): Total? {
        if (Vehicle.motorbike) return null   // (not allowed there)
        val w = Vehicle.weightT10
        val rate = o.getDouble(if (!Vehicle.lorry) "km" else if (w <= 55) "km_2" else if (w <= 160) "km_3" else if (w <= 250) "km_4" else "km_5")
        val k = rate / o.getDouble("km")
        var sum = 0.0; var run = 0.0; var on = false; var lastEnd = -1e9; var airport = 0.0; var bridge = false
        fun close() { if (run >= 1.0) sum += o.getDouble("fixed") + run * rate; run = 0.0 }
        for (p in parts) {
            on = if (p.names.isBlank()) on && p.end - p.off < 2000.0 else korean(p.names)
            if (!on) continue
            if (KR_BRIDGE.containsMatchIn(p.names)) { bridge = true; lastEnd = p.end; continue }
            if (KR_AIRPORT.containsMatchIn(p.names)) { airport += (p.end - p.off) / 1000.0; lastEnd = p.end; continue }
            if (p.off - lastEnd > 3000.0) close()
            var off = p.off
            while (off < p.end) {
                val step = minOf(STEP, p.end - off); val at = r.at(off + step / 2); off += step
                if (at in KR_FREE && GYEONGBU.containsMatchIn(p.names)) continue
                run += step / 1000.0 * (if (KR_PRIVATE.containsMatchIn(p.names)) o.getDouble("private") else if (at in KR_WIDE) o.getDouble("wide") else 1.0)
            }
            lastEnd = p.end
        }
        close()
        if (airport > 20.0) sum += o.getDouble("airport") * k else if (airport >= 1.0) sum += o.getDouble("fixed") + airport * rate
        if (bridge) sum += o.getDouble("incheon_bridge") * k
        return if (sum <= 0.0) null else Total("KR", Math.round(sum / 100.0) * 100.0)
    }

    // ---- all ----

    private const val STEP = 200.0

    /** What [r] costs, or null: elsewhere, no toll road, or not known. Blocking, never throws. */
    fun along(ctx: Context, r: Route): Total? {
        val parts = r.tollParts
        if (parts.isEmpty() || r.pts.size < 2) return null
        val cc = country(r.pts.first()) ?: return null
        return try {
            val day = LocalDate.now(ZoneId.of(when (cc) { "JP" -> "Asia/Tokyo"; "KR" -> "Asia/Seoul"; else -> "Asia/Taipei" }))
            val o = TollPrices.distance(ctx, cc, day) ?: return null
            when (cc) { "JP" -> japan(r, parts, o, day); "KR" -> korea(r, parts, o); else -> taiwan(parts, o) }
        } catch (e: Exception) { softFail(e); null }
    }

    fun text(t: Total): String {
        val sum = String.format(L.locale, "%,.0f", t.amount)
        return if (t.cc == "JP") Lang.t("Maut in Japan: ca. $sum Yen mit ETC", "Tolls in Japan: about $sum yen with ETC") +
            (if (t.city) Lang.t(" (bar auf Stadtautobahnen mehr)", " (more in cash on city expressways)") else "")
        else if (t.cc == "KR") Lang.t("Maut in Südkorea: ca. $sum Won", "Tolls in South Korea: about $sum won")
        else if (t.amount <= 0.0) Lang.t("Maut in Taiwan: keine, wenn du heute höchstens 20 km Autobahn fährst", "Tolls in Taiwan: none if you drive 20 km of freeway at most today")
        else Lang.t("Maut in Taiwan: ca. $sum NT$", "Tolls in Taiwan: about NT$$sum")
    }
}
