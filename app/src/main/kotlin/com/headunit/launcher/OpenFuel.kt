package com.headunit.launcher

import com.google.gson.stream.JsonReader
import com.google.gson.stream.JsonToken
import java.io.File
import java.io.InputStream
import java.io.InputStreamReader
import java.io.Writer
import java.util.zip.GZIPInputStream

/**
 * Fuel prices in countries that publish one list of every station, all without a key: Denmark (each fuel company's own list, which the law
 * asks for: BEK 1351/2025, section 16 a), Québec (Régie de l'énergie, CC BY 4.0), Croatia (Ministry of Economy), Moldova (ANRE) and
 * Iceland (Gasvaktin, MIT). Each list is kept on the device as one line a station and looked through there, so no list learns where you are.
 * Croatia's has given the prices of 22 October 2026 ever since, so it's left out until it's kept up again (no list changed for two weeks is used).
 * Prices in hundredths of the country's money a litre, as in [EuFuel].
 */
internal object OpenFuel {
    /** A station: name, place, and unleaded, super, diesel and LPG (NaN: not sold or not known). */
    class Row(val at: LL, val name: String, val sub: String, val e10: Double, val e5: Double, val b7: Double, val lpg: Double) {
        fun price(fuel: String): Double = when (fuel) { "E10" -> e10; "E5" -> if (e5.isNaN()) e10 else e5; "B7" -> b7; "LPG" -> lpg; else -> Double.NaN }
    }

    private const val HOUR = 3600_000L
    private class Feed(name: String, url: String, box: MapBox, age: Long = HOUR, headers: Map<String, String> = emptyMap(), stale: Long = 0L, val read: (InputStream, (Row) -> Unit) -> Unit) {
        private val file = FileFetch("fuel_$name.tsv", url, age, headers, stale) { i, w -> read(unpacked(i)) { r -> if (r.at in box) w.row(r) } }
        private var stamp = 0L; private var kept: List<Row> = emptyList()
        @Synchronized fun get(dir: File): List<Row> {
            val f = file.get(dir) ?: return emptyList()
            if (stamp != f.lastModified()) { kept = f.useLines { l -> l.mapNotNull(::parse).toList() }; stamp = f.lastModified() }
            return kept
        }
    }

    private val DK = MapBox(54.4, 7.9, 57.9, 15.3)
    /** The Danish stations whose list has an address but no position, by the company's list and number (tools/dk_fuel.py). */
    @Volatile var danish: Map<String, LL> = emptyMap()
    private val feeds: Map<String, List<Feed>> = mapOf(
        "DK" to listOf(
            Feed("dk_ok", "https://mobility-prices.ok.dk/api/v1/fuel-prices", DK, read = ::ok),
            Feed("dk_shell", "https://shellpumpepriser.geoapp.me/v1/prices", DK, read = ::shell),
            Feed("dk_ck", "https://api.circlek.com/eu/prices/v1/fuel/countries/DK", DK, headers = mapOf("X-App-Name" to "PRICES")) { i, out -> circleK(i, danish, out) },
            Feed("dk_q8", "https://beta.q8.dk/Station/GetStationPrices?page=1&pageSize=2000", DK) { i, out -> q8(i, danish, out) },
            Feed("dk_oil95", "https://apim-fuel-prices-prod.azure-api.net/Oil-FuelPrices/prices?fuelType=95E10&limit=1000", DK, read = ::oil),
            Feed("dk_oilb7", "https://apim-fuel-prices-prod.azure-api.net/Oil-FuelPrices/prices?fuelType=DieselB7&limit=1000", DK, read = ::oil)),
        "CA" to listOf(Feed("qc", "https://regieessencequebec.ca/stations.geojson.gz", MapBox(44.9, -79.9, 62.7, -57.0), HOUR / 2, read = ::quebec)),
        "HR" to listOf(Feed("hr", "https://mzoe-gor.hr/data.json", MapBox(42.3, 13.4, 46.6, 19.5), 3 * HOUR, stale = 14 * 24 * HOUR, read = ::croatia)),
        "MD" to listOf(Feed("md", "https://api.ecarburanti.anre.md/public/", MapBox(45.4, 26.6, 48.5, 30.2), 3 * HOUR, read = ::moldova)),
        "IS" to listOf(Feed("is", "https://raw.githubusercontent.com/gasvaktin/gasvaktin/master/vaktin/gas.min.json", MapBox(63.2, -24.7, 66.6, -13.4), 3 * HOUR, read = ::iceland)),
    )

    fun covers(country: String): Boolean = country in feeds
    fun hasFuel(country: String, fuel: String): Boolean = fuel in when (country) { "HR", "MD" -> setOf("E10", "E5", "B7", "LPG"); else -> setOf("E10", "E5", "B7") }

    fun near(country: String, dir: File, c: LL, km: Int, fuel: String): List<EuFuel.Station> {
        val r = km * 1000.0; val d = r / 111_000.0
        // (the Danish companies' lists all at once: one after another, the first search would wait for six)
        val lists = feeds[country].orEmpty().map { f -> pool.submit(java.util.concurrent.Callable { try { f.get(dir) } catch (e: Exception) { softFail(e); emptyList() } }) }
        return lists.flatMap { it.get() }.filter { Math.abs(it.at.lat - c.lat) <= d && !it.price(fuel).isNaN() && Geo.dist(c, it.at) <= r }
            .map { EuFuel.Station(it.name, it.sub, it.at, it.price(fuel)) }.sortedBy { it.cents }.take(60)
    }
    private val pool by lazy { java.util.concurrent.Executors.newCachedThreadPool { t -> Thread(t, "fuel-lists").apply { isDaemon = true } } }

    // ---- one line a station ----

    private fun clean(s: String) = s.replace(Regex("[\\t\\r\\n]+"), " ").trim()
    private fun Writer.row(r: Row) {
        if (r.e10.isNaN() && r.e5.isNaN() && r.b7.isNaN() && r.lpg.isNaN()) return
        fun f(x: Double) = if (x.isNaN()) "" else String.format(java.util.Locale.US, "%.1f", x)
        write("${r.at.lat}\t${r.at.lon}\t${clean(r.name)}\t${clean(r.sub)}\t${f(r.e10)}\t${f(r.e5)}\t${f(r.b7)}\t${f(r.lpg)}\n")
    }
    private fun parse(line: String): Row? {
        val p = line.split('\t'); if (p.size < 8) return null
        fun d(i: Int) = p[i].toDoubleOrNull() ?: Double.NaN
        return Row(LL(p[0].toDoubleOrNull() ?: return null, p[1].toDoubleOrNull() ?: return null), p[2], p[3], d(4), d(5), d(6), d(7))
    }

    // ---- reading JSON a piece at a time ----

    /** The list itself: some are sent packed whether asked for that way or not, and some are unpacked on the way. */
    fun unpacked(input: InputStream): InputStream {
        val i = java.io.PushbackInputStream(input, 2); val b = ByteArray(2); var n = 0
        while (n < 2) { val k = i.read(b, n, 2 - n); if (k < 0) break; n += k }
        i.unread(b, 0, n)
        return if (n == 2 && b[0] == 0x1f.toByte() && b[1] == 0x8b.toByte()) GZIPInputStream(i) else i
    }
    private fun reader(i: InputStream) = JsonReader(InputStreamReader(i, Charsets.UTF_8))
    private inline fun JsonReader.each(f: () -> Unit) { if (peek() != JsonToken.BEGIN_ARRAY) { skipValue(); return }; beginArray(); while (hasNext()) f(); endArray() }
    private inline fun JsonReader.obj(f: (String) -> Unit) { if (peek() != JsonToken.BEGIN_OBJECT) { skipValue(); return }; beginObject(); while (hasNext()) f(nextName()); endObject() }
    private fun JsonReader.text(): String = when (peek()) { JsonToken.STRING, JsonToken.NUMBER -> nextString().trim(); else -> { skipValue(); "" } }
    private fun JsonReader.num(): Double = text().replace(',', '.').toDoubleOrNull() ?: Double.NaN

    /** A believable price [v] in the country's money, in hundredths; NaN otherwise. */
    private fun money(v: Double, from: Double, to: Double) = if (v in from..to) v * 100.0 else Double.NaN
    /** A station's prices as they're read, the lowest of each kind (the plain fuel, not the dearer one with additives). */
    private class Prices(val from: Double, val to: Double) {
        var e10 = Double.NaN; var e5 = Double.NaN; var b7 = Double.NaN; var lpg = Double.NaN
        private fun low(a: Double, b: Double) = if (a.isNaN()) b else if (b.isNaN()) a else minOf(a, b)
        fun add(kind: String, v: Double) { val m = money(v, from, to); when (kind) { "E10" -> e10 = low(e10, m); "E5" -> e5 = low(e5, m); "B7" -> b7 = low(b7, m); "LPG" -> lpg = low(lpg, m) } }
        fun row(at: LL, name: String, sub: String) = Row(at, name, sub, e10, e5, b7, lpg)
    }

    // ---- Denmark (kroner) ----

    /** What a Danish product is: "Blyfri 95", "GoEasy Diesel Extra", "miles+ 95"; "" for AdBlue, HVO, charging. */
    fun danishFuel(product: String): String {
        val p = product.lowercase()
        return when {
            "hvo" in p || "adblue" in p || "hpc" in p -> ""
            "diesel" in p || p.endsWith(" di") -> "B7"
            "100" in p || "98" in p || "v-power" in p || "extra" in p || "+" in p || "plus" in p || "upgrade" in p -> "E5"
            "95" in p -> "E10"
            else -> ""
        }
    }
    /** The lines of assets/dkfuel.txt. */
    fun places(lines: List<String>): Map<String, LL> = lines.mapNotNull { l -> val t = l.split('\t'); if (t.size < 3) null else LL(t[1].toDoubleOrNull() ?: return@mapNotNull null, t[2].toDoubleOrNull() ?: return@mapNotNull null).let { t[0] to it } }.toMap()
    private fun kroner() = Prices(5.0, 40.0)

    fun ok(i: InputStream, out: (Row) -> Unit) = inside(reader(i), "items") { r ->
        var street = ""; var no = ""; var city = ""; var la = Double.NaN; var lo = Double.NaN; val p = kroner()
        r.obj { k -> when (k) {
            "street" -> street = r.text(); "house_number" -> no = r.text(); "city" -> city = r.text()
            "coordinates" -> r.obj { if (it == "latitude") la = r.num() else if (it == "longitude") lo = r.num() else r.skipValue() }
            "prices" -> r.each { var n = ""; var v = Double.NaN; r.obj { if (it == "product_name") n = r.text() else if (it == "price") v = r.num() else r.skipValue() }; p.add(danishFuel(n), v) }
            else -> r.skipValue()
        } }
        out(p.row(LL(la, lo), "OK", address("$street $no", city)))
    }

    fun shell(i: InputStream, out: (Row) -> Unit) { val r = reader(i); r.each {
        var brand = ""; var street = ""; var no = ""; var city = ""; var la = Double.NaN; var lo = Double.NaN; val p = kroner()
        r.obj { k -> when (k) {
            "brand" -> brand = r.text(); "street" -> street = r.text(); "houseNumber" -> no = r.text(); "city" -> city = r.text()
            "coordinates" -> r.obj { if (it == "latitude") la = r.num() else if (it == "longitude") lo = r.num() else r.skipValue() }
            "prices" -> r.each { var n = ""; var v = Double.NaN; r.obj { if (it == "productName") n = r.text() else if (it == "price") v = r.num() else r.skipValue() }; p.add(danishFuel(n), v) }
            else -> r.skipValue()
        } }
        out(p.row(LL(la, lo), brand.ifBlank { "Shell" }, address("$street $no", city)))
    } }

    /** Circle K and INGO in one list; where each is comes from [at] ("c" and its number). */
    fun circleK(i: InputStream, at: Map<String, LL>, out: (Row) -> Unit) = inside(reader(i), "sites") { r ->
        var id = ""; var name = ""; var street = ""; var city = ""; val p = kroner()
        r.obj { k -> when (k) {
            "id" -> id = r.text(); "name" -> name = r.text()
            "address" -> r.obj { if (it == "street") street = r.text() else if (it == "city") city = r.text() else r.skipValue() }
            "fuelPrices" -> r.each { var n = ""; var v = Double.NaN; r.obj { if (it == "displayName") n = r.text() else if (it == "price") v = r.num() else r.skipValue() }; p.add(danishFuel(n), v) }
            else -> r.skipValue()
        } }
        at["c$id"]?.let { out(p.row(it, if (name.startsWith("INGO", true)) "INGO" else "Circle K", address(street, city))) }
    }

    /** Q8 and F24 in one list; where each is comes from [at] ("q" and its number). */
    fun q8(i: InputStream, at: Map<String, LL>, out: (Row) -> Unit) { val r = reader(i); r.obj { a -> if (a != "data") r.skipValue() else r.obj { b -> if (b != "stationsPrices") r.skipValue() else r.each {
        var id = ""; var name = ""; var where = ""; val p = kroner()
        r.obj { k -> when (k) {
            "stationId" -> id = r.text(); "stationName" -> name = r.text(); "address" -> where = r.text()
            "products" -> r.each { var n = ""; var v = Double.NaN; r.obj { if (it == "productName") n = r.text() else if (it == "price") v = r.num() else r.skipValue() }; p.add(danishFuel(n), v) }
            else -> r.skipValue()
        } }
        at["q$id"]?.let { out(p.row(it, name.ifBlank { "Q8" }, where.removeSuffix(" Danmark").replace(Regex(" \\d{4}$"), ""))) }
    } } } }

    /** OIL!: one list for each fuel, "55.2739 N, 9.9074 E". */
    fun oil(i: InputStream, out: (Row) -> Unit) { val r = reader(i); r.each {
        var where = ""; var gps = ""; val p = kroner()
        r.obj { k -> when (k) { "address" -> where = r.text(); "gps" -> gps = r.text(); "95E10" -> p.add("E10", r.num()); "DieselB7" -> p.add("B7", r.num()); else -> r.skipValue() } }
        val n = Regex("-?[0-9]+\\.[0-9]+").findAll(gps).map { it.value.toDouble() }.toList()
        if (n.size == 2) out(p.row(LL(n[0], n[1]), "OIL!", where.replace(Regex(", \\d{4} "), ", ")))
    } }

    // ---- Québec (cents a litre: "159.4¢") ----

    fun quebec(i: InputStream, out: (Row) -> Unit) = inside(reader(i), "features") { r ->
        var la = Double.NaN; var lo = Double.NaN; var name = ""; var brand = ""; var where = ""; val p = Prices(0.5, 4.0)
        r.obj { k -> when (k) {
            "geometry" -> r.obj { if (it == "coordinates") { var x = 0; r.each { val v = r.num(); if (x == 0) lo = v else if (x == 1) la = v; x++ } } else r.skipValue() }
            "properties" -> r.obj { q -> when (q) {
                "Name" -> name = r.text(); "brand" -> brand = r.text(); "Address" -> where = r.text()
                "Prices" -> r.each {
                    var kind = ""; var v = ""; r.obj { if (it == "GasType") kind = r.text() else if (it == "Price") v = r.text() else r.skipValue() }
                    p.add(when (kind) { "Régulier" -> "E10"; "Super" -> "E5"; "Diesel" -> "B7"; else -> "" }, (v.removeSuffix("¢").trim().replace(',', '.').toDoubleOrNull() ?: Double.NaN) / 100.0)
                }
                else -> r.skipValue()
            } }
            else -> r.skipValue()
        } }
        out(p.row(LL(la, lo), brand.takeIf { it.isNotBlank() && !it.startsWith("Sans", true) } ?: name.ifBlank { "Station" }, where))
    }

    // ---- Croatia (euros) ----

    /** The stations come before the fuels they name, so the prices are sorted out at the end. */
    fun croatia(i: InputStream, out: (Row) -> Unit) {
        class St(val name: String, val where: String, val at: LL, val prices: List<Pair<String, Double>>)
        val all = ArrayList<St>(1000); val kindOf = HashMap<String, String>(); val fuelKind = HashMap<String, String>()
        val r = reader(i)
        r.obj { top -> when (top) {
            "postajas" -> r.each {
                var name = ""; var street = ""; var city = ""; var x = ""; var y = ""; val pr = ArrayList<Pair<String, Double>>()
                r.obj { k -> when (k) {
                    "naziv" -> name = r.text(); "adresa" -> street = r.text(); "mjesto" -> city = r.text(); "long" -> x = r.text(); "lat" -> y = r.text()
                    "cjenici" -> r.each { var g = ""; var v = Double.NaN; r.obj { if (it == "gorivo_id") g = r.text() else if (it == "cijena") v = r.num() else r.skipValue() }; pr += g to v }
                    else -> r.skipValue()
                } }
                croatianPlace(x, y)?.let { all += St(name, address(street, city), it, pr) }
            }
            "gorivos" -> r.each { var id = ""; var kind = ""; r.obj { if (it == "id") id = r.text() else if (it == "vrsta_goriva_id") kind = r.text() else r.skipValue() }; fuelKind[id] = kind }
            "vrsta_gorivas" -> r.each { var id = ""; var kind = ""; r.obj { if (it == "id") id = r.text() else if (it == "vrsta_goriva") kind = r.text() else r.skipValue() }; kindOf[id] = croatianFuel(kind) }
            else -> r.skipValue()
        } }
        fun kind(g: String) = kindOf[fuelKind[g]].orEmpty()
        // (a few stations haven't told a new price for months: one far under the usual is left out, or it would be "the cheapest")
        val usual = all.flatMap { it.prices }.filter { it.second > 0 }.groupBy({ kind(it.first) }, { it.second }).mapValues { (_, v) -> v.sorted()[v.size / 2] }
        for (s in all) { val p = Prices(0.3, 4.0); for ((g, v) in s.prices) if (v > (usual[kind(g)] ?: 0.0) * 0.88) p.add(kind(g), v); out(p.row(s.at, s.name.ifBlank { "Benzinska postaja" }, s.where)) }
    }
    private fun croatianFuel(k: String): String = when { k.startsWith("Eurosuper 95") -> "E10"; k.startsWith("Eurosuper 100") -> "E5"; k.startsWith("Eurodizel") -> "B7"; k.startsWith("UNP") -> "LPG"; else -> "" }
    /** The list's two figures, which it has the wrong way round for nearly every station: 42 to 47 is the latitude, 13 to 20 the longitude. */
    fun croatianPlace(a: String, b: String): LL? {
        val v = listOf(a, b).map { it.replace(',', '.').toDoubleOrNull() ?: return null }
        return if (v[0] in 42.0..47.0 && v[1] in 13.0..20.0) LL(v[0], v[1]) else if (v[1] in 42.0..47.0 && v[0] in 13.0..20.0) LL(v[1], v[0]) else null
    }

    // ---- Moldova (lei), its places in Web Mercator metres ----

    fun moldova(i: InputStream, out: (Row) -> Unit) { val r = reader(i); r.each {
        var x = Double.NaN; var y = Double.NaN; var name = ""; var street = ""; var no = ""; var town = ""; val p = Prices(5.0, 80.0)
        r.obj { k -> when (k) {
            "x" -> x = r.num(); "y" -> y = r.num(); "station_name" -> name = r.text(); "fullstreet" -> street = r.text(); "addrnum" -> no = r.text(); "lev1" -> town = r.text()
            "gasoline" -> p.add("E10", r.num()); "diesel" -> p.add("B7", r.num()); "gpl" -> p.add("LPG", r.num()); else -> r.skipValue()
        } }
        if (!x.isNaN() && !y.isNaN()) out(p.row(fromMercator(x, y), name.ifBlank { "Stație PECO" }, address("$street $no", town)))
    } }
    fun fromMercator(x: Double, y: Double): LL { val r = 6378137.0; return LL(Math.toDegrees(2 * Math.atan(Math.exp(y / r)) - Math.PI / 2), Math.toDegrees(x / r)) }

    // ---- Iceland (krónur) ----

    fun iceland(i: InputStream, out: (Row) -> Unit) = inside(reader(i), "stations") { r ->
        var la = Double.NaN; var lo = Double.NaN; var name = ""; var company = ""; val p = Prices(100.0, 800.0)
        r.obj { k -> when (k) {
            "geo" -> r.obj { if (it == "lat") la = r.num() else if (it == "lon") lo = r.num() else r.skipValue() }
            "name" -> name = r.text(); "company" -> company = r.text(); "bensin95" -> p.add("E10", r.num()); "diesel" -> p.add("B7", r.num()); else -> r.skipValue()
        } }
        out(p.row(LL(la, lo), company.removeSuffix(" Iceland").ifBlank { name }, name))
    }

    private fun address(street: String, city: String) = listOf(tidy(street), tidy(city)).filter { it.isNotBlank() }.joinToString(", ")
    /** "ØSTERGADE 1" as "Østergade 1". */
    private fun tidy(s: String): String = clean(s).let { t -> if (t.length > 3 && t == t.uppercase()) t.lowercase().split(' ').joinToString(" ") { w -> w.replaceFirstChar { it.uppercase() } } else t }
    /** Each entry of the list called [list] in the object [r] is at. */
    private inline fun inside(r: JsonReader, list: String, f: (JsonReader) -> Unit) { r.obj { if (it == list) r.each { f(r) } else r.skipValue() } }
}
