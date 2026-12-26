package com.headunit.launcher

import java.io.InputStream
import java.io.Writer
import org.xmlpull.v1.XmlPullParser

/**
 * Fuel prices in Western Australia (FuelWatch, www.fuelwatch.wa.gov.au, free with that credit) and Mexico (the energy commission's public
 * lists of every station), both without a key. Prices in cents a litre, as in [EuFuel].
 */
internal object MoreFuel {
    // ---- Western Australia: one list for each fuel, new every morning ----

    /** (South Australia and the Northern Territory begin at 129° east.) */
    val WEST = MapBox(-35.6, 112.5, -13.5, 129.0)
    private val lists = java.util.concurrent.ConcurrentHashMap<Int, LiveFile<EuFuel.Station>>()

    private fun product(fuel: String): Int? = when (fuel) { "E10" -> 1; "E5" -> 2; "B7" -> 4; "LPG" -> 5; "E85" -> 10; else -> null }

    fun westernAustralia(c: LL, km: Int, fuel: String): List<EuFuel.Station> {
        val id = product(fuel) ?: return emptyList()
        val all = lists.getOrPut(id) { LiveFile("https://www.fuelwatch.wa.gov.au/fuelwatch/fuelWatchRSS?Product=$id", 3 * 3600_000L) { p, _ -> fuelWatch(p) } }.get()
        return near(all, c, km)
    }

    fun fuelWatch(p: XmlPullParser): List<EuFuel.Station> {
        val out = ArrayList<EuFuel.Station>(); var f: HashMap<String, String>? = null
        while (true) when (p.next()) {
            XmlPullParser.END_DOCUMENT -> return out
            XmlPullParser.START_TAG -> if (p.name == "item") f = HashMap() else if (p.name in WANTED) f?.let { m -> val name = p.name; m[name] = p.nextText().trim() }
            XmlPullParser.END_TAG -> if (p.name == "item") {
                val m = f; f = null
                val la = m?.get("latitude")?.toDoubleOrNull(); val lo = m?.get("longitude")?.toDoubleOrNull(); val v = m?.get("price")?.toDoubleOrNull()
                if (la != null && lo != null && v != null && v in 30.0..500.0) out += EuFuel.Station(m["trading-name"].orEmpty().ifBlank { "Station" }, m["location"].orEmpty().lowercase().split(' ').joinToString(" ") { w -> w.replaceFirstChar { it.uppercase() } }, LL(la, lo), v)
            }
        }
    }
    private val WANTED = setOf("price", "trading-name", "location", "latitude", "longitude")

    // ---- Mexico: where the stations are, and their prices ----

    private const val MX = "https://publicacionexterna.azurewebsites.net/publicaciones/"
    private val mxPlaces = FileFetch("mx_places.tsv", MX + "places", 7 * 86_400_000L) { i, w -> places(i, w) }
    private val mxPrices = FileFetch("mx_prices.tsv", MX + "prices", 6 * 3600_000L) { i, w -> prices(i, w) }
    private class Mx(val stamp: Long, val list: List<Pair<LL, Array<String>>>)
    private var mx: Mx? = null

    fun mexico(dir: java.io.File, c: LL, km: Int, fuel: String): List<EuFuel.Station> {
        val k = when (fuel) { "E10" -> 1; "E5" -> 2; "B7" -> 3; else -> return emptyList() }
        val l = mexican(dir) ?: return emptyList()
        return near(l.mapNotNull { (at, t) -> t[k].toDoubleOrNull()?.let { EuFuel.Station(t[0], "", at, it * 100.0) } }, c, km)
    }

    @Synchronized
    private fun mexican(dir: java.io.File): List<Pair<LL, Array<String>>>? {
        val a = mxPlaces.get(dir) ?: return null; val b = mxPrices.get(dir) ?: return null
        val stamp = a.lastModified() * 31 + b.lastModified()
        mx?.takeIf { it.stamp == stamp }?.let { return it.list }
        return a.useLines { p -> b.useLines { q -> joined(p, q) } }.also { mx = Mx(stamp, it) }
    }

    /** The stations with a price: where, and name, regular, premium and diesel in pesos. */
    fun joined(places: Sequence<String>, prices: Sequence<String>): List<Pair<LL, Array<String>>> {
        val by = HashMap<String, Array<String>>()
        for (l in prices) { val t = l.split('\t'); if (t.size == 3) { val i = when (t[1]) { "regular" -> 1; "premium" -> 2; "diesel" -> 3; else -> continue }; by.getOrPut(t[0]) { arrayOf("", "", "", "") }[i] = t[2] } }
        return places.mapNotNull { l ->
            val t = l.split('\t'); if (t.size < 4) return@mapNotNull null
            val at = LL(t[1].toDoubleOrNull() ?: return@mapNotNull null, t[2].toDoubleOrNull() ?: return@mapNotNull null)
            by[t[0]]?.let { p -> p[0] = t[3]; at to p }
        }.toList()
    }

    private fun parser(i: InputStream) = android.util.Xml.newPullParser().apply { setInput(i, null) }

    /** Each station as id, latitude, longitude, name. */
    fun places(input: InputStream, w: Writer, p: XmlPullParser = parser(input)) {
        var id = ""; var name = ""; var x = ""; var y = ""
        while (true) when (p.next()) {
            XmlPullParser.END_DOCUMENT -> return
            XmlPullParser.START_TAG -> when (p.name) {
                "place" -> { id = p.getAttributeValue(null, "place_id").orEmpty(); name = ""; x = ""; y = "" }
                "name" -> name = p.nextText(); "x" -> x = p.nextText().trim(); "y" -> y = p.nextText().trim()
            }
            XmlPullParser.END_TAG -> if (p.name == "place" && (y.toDoubleOrNull() ?: 0.0) in 14.0..33.0 && (x.toDoubleOrNull() ?: 0.0) in -118.5..-86.0) w.write("$id\t$y\t$x\t${title(name)}\n")
        }
    }

    /** Each price as station, fuel, pesos a litre. */
    fun prices(input: InputStream, w: Writer, p: XmlPullParser = parser(input)) {
        var id = ""
        while (true) when (p.next()) {
            XmlPullParser.END_DOCUMENT -> return
            XmlPullParser.START_TAG -> when (p.name) {
                "place" -> id = p.getAttributeValue(null, "place_id").orEmpty()
                "gas_price" -> { val kind = p.getAttributeValue(null, "type").orEmpty(); val v = p.nextText().trim(); if ((v.toDoubleOrNull() ?: 0.0) in 10.0..60.0) w.write("$id\t$kind\t$v\n") }
            }
        }
    }

    /** "ESTACION HIPODROMO SA DE CV" as "Estacion Hipodromo": the company's legal form says nothing on a map. */
    fun title(s: String): String = s.replace(Regex("[\\t\\r\\n]+"), " ").replace(Regex(",?\\s+S\\.?\\s*(A\\.?|DE\\s+R\\.?\\s*L\\.?)(\\s+DE\\s+C\\.?\\s*V\\.?)?\\s*$", RegexOption.IGNORE_CASE), "").trim()
        .lowercase().split(' ').joinToString(" ") { w -> w.replaceFirstChar { it.uppercase() } }.ifBlank { "Gasolinera" }

    private fun near(all: List<EuFuel.Station>, c: LL, km: Int): List<EuFuel.Station> {
        val r = km * 1000.0; val d = r / 111_000.0
        return all.filter { Math.abs(it.pos.lat - c.lat) <= d && Geo.dist(c, it.pos) <= r }.sortedBy { it.cents }.take(60)
    }
}
