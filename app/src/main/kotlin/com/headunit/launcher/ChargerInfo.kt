package com.headunit.launcher

import java.io.IOException
import java.net.URLEncoder
import java.util.concurrent.Callable
import org.json.JSONArray
import org.json.JSONObject

/**
 * Charger power and operator from two open registers, for chargers TomTom and OpenStreetMap know but without a power or operator
 * (and as an extra source of chargers along the route):
 *  - Germany's Ladesäulenregister (Bundesnetzagentur, CC BY 4.0, credit "Bundesnetzagentur.de", no key): every public fast charger with its operator and power.
 *  - Open Charge Map (worldwide, mostly CC BY-SA 4.0, each record credits its data provider) with the user's own free key.
 * Both need crediting where their chargers are shown.
 * Blocking: call off the main thread.
 */
object ChargerInfo {
    private const val BNETZA = "https://services-eu1.arcgis.com/TJm8oSvOdJUQvQT5/arcgis/rest/services/Ladesaeulen/FeatureServer/0/query"
    private const val OCM = "https://api.openchargemap.io/v3"
    private const val IN_USE = "Status='In Betrieb'"
    private const val FAST = "Typ='Schnellladeeinrichtung'"
    /** How close a register entry must be to count as the same charger (the register's positions are often a car park's, not the pillar's). */
    private const val SAME_M = 150.0
    /** Points of the route per register request (a longer line is cut into pieces of this many, asked at the same time). */
    private const val PIECE_PTS = 100
    private val pool = java.util.concurrent.Executors.newFixedThreadPool(4) { r -> Thread(r, "charger-register").apply { isDaemon = true } }

    // re-planning the same route (a reroute check, a settings change) must not ask the registers again: the last few results are kept
    private val cache = object : LinkedHashMap<Int, List<Nearby>>(8, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<Int, List<Nearby>>?) = size > 4
    }

    /** Open Charge Map's operator names by id (its compact answers give only the id); fetched once per session. */
    @Volatile private var ocmOperators: Map<Int, String>? = null

    /** Chargers near [line] from the German register (when the line passes through Germany) and Open Charge Map (when a key is set). Never throws. */
    fun along(prefs: Prefs, line: List<LL>): List<Nearby> {
        if (line.size < 2) return emptyList()
        val key = prefs.s(PreferenceKeys.OCM_KEY, "").trim()
        // "all chargers" in Settings: the register's normal (AC) chargers too, so theirs get a power as well
        val fastOnly = prefs.i(PreferenceKeys.EV_MIN_KW, EvTrip.MIN_KW) > 0
        val h = (line.hashCode() * 31 + key.hashCode()) * 31 + fastOnly.hashCode()
        synchronized(cache) { cache[h] }?.let { return it }
        // a long line is asked in pieces at the same time, one point shared between neighbours
        val pieces = (0 until line.size - 1 step PIECE_PTS - 1).map { s -> line.subList(s, minOf(line.size, s + PIECE_PTS)) }
        val found = pieces.map { p -> pool.submit(Callable { one(p, key, fastOnly) }) }.map { it.get() }
        // the same site from two pieces counts once; Open Charge Map's are left out where the register has the charger
        val bn = found.flatMap { it.bn }.distinctBy { it.place.pos.lat to it.place.pos.lon }
        val ocmAll = found.flatMap { it.ocm }.distinctBy { it.place.pos.lat to it.place.pos.lon }
            .filter { n -> bn.none { Geo.dist(it.place.pos, n.place.pos) < SAME_M } }
        val out = ArrayList<Nearby>(bn + ocmAll)
        // a failed source is asked again next time (it may only have been a dead spot)
        if (found.none { it.failed }) synchronized(cache) { cache[h] = out }
        return out
    }

    /** What one piece of the line got: the register's and Open Charge Map's chargers, and whether either of them couldn't be reached. */
    private class Found(val bn: List<Nearby>, val ocm: List<Nearby>, val failed: Boolean)

    private fun one(line: List<LL>, key: String, fastOnly: Boolean): Found {
        val bn = if (line.any { it.lat in 47.2..55.1 && it.lon in 5.8..15.1 }) runCatching { bnetza(line, fastOnly) } else null
        val oc = if (key.isNotEmpty()) runCatching { ocm(key, line) } else null
        for (r in listOfNotNull(bn, oc)) r.exceptionOrNull()?.let { softFail(it) }
        return Found(bn?.getOrNull().orEmpty(), oc?.getOrNull().orEmpty(), bn?.isFailure == true || oc?.isFailure == true)
    }

    /**
     * [list] with missing power and operators filled in from the nearest of [extra] within 150 m.
     * Known values are kept: TomTom's and OpenStreetMap's are usually per pillar, the register's per site.
     */
    fun enrich(list: List<Nearby>, extra: List<Nearby>): List<Nearby> {
        if (extra.isEmpty()) return list
        return list.map { n ->
            if (n.kw != null && n.op != null) return@map n
            var best: Nearby? = null; var bd = SAME_M
            for (e in extra) {
                if (e.kw == null && e.op == null) continue
                // quick box test first: most of a long route's register is far away
                if (Math.abs(e.place.pos.lat - n.place.pos.lat) > 0.002 || Math.abs(e.place.pos.lon - n.place.pos.lon) > 0.004) continue
                val d = Geo.dist(e.place.pos, n.place.pos)
                if (d < bd) { bd = d; best = e }
            }
            val b = best ?: return@map n
            n.copy(kw = n.kw ?: b.kw, op = n.op ?: b.op)
        }
    }

    /** True when [p] is within 150 m of one of [list]. */
    fun near(p: LL, list: List<Nearby>): Boolean = list.any {
        Math.abs(it.place.pos.lat - p.lat) < 0.002 && Math.abs(it.place.pos.lon - p.lon) < 0.004 && Geo.dist(it.place.pos, p) < SAME_M
    }

    // ---- Bundesnetzagentur Ladesäulenregister (ArcGIS feature service) ----

    /**
     * The chargers in [box] for the map: Germany's register, and Open Charge Map's where a key is set and the register has none. With
     * [fast] only fast ones. Neither says how many are free. Throws when the register can't be reached. Blocking.
     */
    internal fun inBox(prefs: Prefs, box: MapBox, fast: Boolean): List<ChargerSite> {
        val reg = if (GERMANY.touches(box)) registerInBox(box, fast) else emptyList()
        val key = prefs.s(PreferenceKeys.OCM_KEY, "").trim()
        if (key.isEmpty()) return reg
        val more = try { ocmInBox(key, box) } catch (e: Exception) { softFail(e); return reg }
        val near = reg.map { Nearby(Place("", "", it.pos), 0.0, "") }
        return reg + more.filter { (!fast || (it.kw ?: 0) >= ChargerMap.FAST_KW) && !near(it.pos, near) }
    }

    private val GERMANY = MapBox(47.2, 5.8, 55.1, 15.1)

    private fun registerInBox(box: MapBox, fast: Boolean): List<ChargerSite> {
        val j = JSONObject(postForm(BNETZA, linkedMapOf(
            "f" to "json", "geometry" to "${box.west},${box.south},${box.east},${box.north}", "geometryType" to "esriGeometryEnvelope", "inSR" to "4326", "outSR" to "4326",
            "spatialRel" to "esriSpatialRelIntersects", "where" to IN_USE + if (fast) " AND $FAST" else "",
            "outFields" to "ID,Betreiber,operator_companyName,max_electric_power_station,Anzahl_Ladepunkte,F_response_body", "returnGeometry" to "true", "resultRecordCount" to "2000",
        )))
        j.optJSONObject("error")?.let { throw IOException(it.optString("message").ifBlank { "error" }) }
        val feats = j.optJSONArray("features") ?: return emptyList()
        return (0 until feats.length()).mapNotNull { i ->
            val f = feats.optJSONObject(i) ?: return@mapNotNull null
            val g = f.optJSONObject("geometry") ?: return@mapNotNull null
            val a = f.optJSONObject("attributes") ?: return@mapNotNull null
            val pos = LL(g.optDouble("y"), g.optDouble("x"))
            if (pos.lat.isNaN() || pos.lon.isNaN()) return@mapNotNull null
            ChargerSite(pos, carKw(stationKw(a), str(a, "F_response_body")), str(a, "Anzahl_Ladepunkte")?.toDoubleOrNull()?.toInt()?.takeIf { it > 0 }, null,
                str(a, "Betreiber") ?: str(a, "operator_companyName"), listOfNotNull(str(a, "ID")))
        }
    }

    private fun stationKw(a: JSONObject): Int? =
        str(a, "max_electric_power_station")?.replace(',', '.')?.toDoubleOrNull()?.takeIf { it > 0 && it <= 1500 }?.let { Math.round(it).toInt() }

    private fun ocmInBox(key: String, box: MapBox): List<ChargerSite> {
        val c = LL((box.south + box.north) / 2, (box.west + box.east) / 2)
        val km = (Geo.dist(c, LL(box.south, box.west)) / 1000.0).coerceIn(1.0, 100.0)
        val url = "$OCM/poi?output=json&key=${URLEncoder.encode(key, "UTF-8")}&latitude=${c.lat}&longitude=${c.lon}&distance=${"%.2f".format(java.util.Locale.US, km)}" +
            "&distanceunit=KM&maxresults=500&compact=true&verbose=false"
        val arr = JSONArray(Http.text(url, what = "Open Charge Map"))
        return (0 until arr.length()).mapNotNull { i ->
            val x = arr.optJSONObject(i) ?: return@mapNotNull null
            val o = ocmPoint(x) ?: return@mapNotNull null
            if (o.pos !in box) return@mapNotNull null
            ChargerSite(o.pos, o.kw, x.optInt("NumberOfPoints", 0).takeIf { it > 0 } ?: x.optJSONArray("Connections")?.length()?.takeIf { it > 0 },
                op = if (o.operator > 0) operators(key)[o.operator]?.takeIf { !it.startsWith("(") } else null)
        }
    }

    /** One of Open Charge Map's chargers: where, its strongest connector and its operator's number; null when it isn't in use. */
    private class OcmPoint(val pos: LL, val kw: Int?, val operator: Int, val address: JSONObject)

    private fun ocmPoint(x: JSONObject): OcmPoint? {
        // 100+ = not operational, planned or removed
        if (x.optInt("StatusTypeID", 0) >= 100) return null
        val ad = x.optJSONObject("AddressInfo") ?: return null
        val pos = LL(ad.optDouble("Latitude"), ad.optDouble("Longitude"))
        if (pos.lat.isNaN() || pos.lon.isNaN()) return null
        val cons = x.optJSONArray("Connections") ?: JSONArray()
        val kw = (0 until cons.length()).mapNotNull { cons.optJSONObject(it)?.optDouble("PowerKW", 0.0) }.filter { it > 0 && it <= 1500 }.maxOrNull()
        return OcmPoint(pos, kw?.let { Math.round(it).toInt() }, x.optInt("OperatorID", 0), ad)
    }

    /** The power a car gets here: the strongest single connector, never more than the station's total. Null when unknown. */
    internal fun carKw(stationKw: Int?, body: String?): Int? {
        val best = connectorKws(body).maxOrNull() ?: return stationKw
        return if (stationKw != null) minOf(best, stationKw) else best
    }

    /** The power of each connector in the register's detail record (empty when there is none). */
    private fun connectorKws(body: String?): List<Int> {
        val out = ArrayList<Int>()
        try {
            val evses = JSONObject(body ?: return out).optJSONArray("evses") ?: return out
            for (i in 0 until evses.length()) {
                val cs = evses.optJSONObject(i)?.optJSONArray("connectors") ?: continue
                for (k in 0 until cs.length()) {
                    val kw = cs.optJSONObject(k)?.optDouble("max_electric_power_connector", 0.0) ?: 0.0
                    if (kw > 0) out += Math.round(kw).toInt()
                }
            }
        } catch (e: Exception) { softFail(e) }
        return out
    }

    private fun bnetza(line: List<LL>, fastOnly: Boolean): List<Nearby> {
        val path = JSONArray()
        for (p in line) path.put(JSONArray().put(Math.round(p.lon * 1e5) / 1e5).put(Math.round(p.lat * 1e5) / 1e5))
        val geom = JSONObject().put("paths", JSONArray().put(path)).put("spatialReference", JSONObject().put("wkid", 4326)).toString()
        // the register lists every station of a site separately (same position): one entry per site, with its fastest station
        val sites = LinkedHashMap<Pair<Long, Long>, Nearby>()
        var offset = 0
        for (page in 0 until 4) {
            val form = linkedMapOf(
                "f" to "json", "geometry" to geom, "geometryType" to "esriGeometryPolyline", "inSR" to "4326", "outSR" to "4326",
                "spatialRel" to "esriSpatialRelIntersects", "distance" to "2500", "units" to "esriSRUnit_Meter",
                "where" to IN_USE + if (fastOnly) " AND $FAST" else "",
                "outFields" to "Betreiber,operator_companyName,max_electric_power_station,Straße,Ort,Anzahl_Ladepunkte,F_response_body",
                "returnGeometry" to "true", "resultOffset" to offset.toString(), "resultRecordCount" to "2000",
            )
            val j = JSONObject(postForm(BNETZA, form))
            // ArcGIS answers errors with HTTP 200 and an "error" object
            j.optJSONObject("error")?.let { throw IOException(it.optString("message").ifBlank { "error" }) }
            val feats = j.optJSONArray("features") ?: JSONArray()
            for (i in 0 until feats.length()) {
                val f = feats.optJSONObject(i) ?: continue
                val g = f.optJSONObject("geometry") ?: continue
                val a = f.optJSONObject("attributes") ?: JSONObject()
                val lon = g.optDouble("x"); val lat = g.optDouble("y")
                if (lat.isNaN() || lon.isNaN()) continue
                val pos = LL(lat, lon)
                // the car's power: the strongest connector, at most the station's total (see carKw)
                val kw = carKw(stationKw(a), str(a, "F_response_body"))
                val op = str(a, "Betreiber") ?: str(a, "operator_companyName")
                val street = listOfNotNull(str(a, "Straße"), str(a, "Ort")).joinToString(", ")
                val k = Math.round(lat * 1e5) to Math.round(lon * 1e5)
                val prev = sites[k]
                if (prev == null || (kw ?: 0) > (prev.kw ?: 0)) sites[k] = Nearby(Place(siteName(op ?: prev?.op, str(a, "Ort"), pos), street, pos), 0.0, "", kw = kw ?: prev?.kw, op = op ?: prev?.op)
                // a slower station of the site may be the only one that names the operator
                else if (prev.op == null && op != null) sites[k] = prev.copy(place = prev.place.copy(name = siteName(op, str(a, "Ort"), pos)), op = op)
            }
            if (!j.optBoolean("exceededTransferLimit", false) || feats.length() == 0) break
            offset += feats.length()
        }
        return sites.values.toList()
    }

    // ---- Open Charge Map ----

    private fun ocm(key: String, line: List<LL>): List<Nearby> {
        val k = URLEncoder.encode(key, "UTF-8")
        val poly = URLEncoder.encode(encodePolyline(line), "UTF-8")
        // compact: operators etc. come as ids only (much smaller); the names are looked up once from the reference data
        val url = "$OCM/poi?output=json&key=$k&polyline=$poly&distance=2&distanceunit=KM&maxresults=500&compact=true&verbose=false"
        val arr = JSONArray(Http.text(url, readMs = 20_000, what = "Open Charge Map"))
        val raw = ArrayList<Triple<LL, Int?, Pair<Int, String>>>()
        for (i in 0 until arr.length()) {
            val x = arr.optJSONObject(i) ?: continue
            val o = ocmPoint(x) ?: continue
            val street = listOfNotNull(str(o.address, "AddressLine1"), str(o.address, "Town")).joinToString(", ").ifBlank { str(o.address, "Title").orEmpty() }
            raw += Triple(o.pos, o.kw, o.operator to street)
        }
        val ops = if (raw.any { it.third.first > 0 }) operators(key) else emptyMap()
        return raw.map { (pos, kw, idStreet) ->
            // ids 1 and 44/45 are "(Unknown Operator)", "(Business Owner at Location)", "(Private Residence/Individual)": names in brackets are no operator
            val op = ops[idStreet.first]?.takeIf { !it.startsWith("(") }
            Nearby(Place(siteName(op, idStreet.second.substringAfterLast(", ").takeIf { it.isNotBlank() }, pos), idStreet.second, pos), 0.0, "", kw = kw, op = op)
        }
    }

    /** Checks an Open Charge Map key with one small request (for Settings). Returns a short German/English result. Blocking. */
    fun testOcm(key: String): String {
        val k = key.trim(); if (k.isEmpty()) return Lang.t("Kein Schlüssel eingetragen", "No key entered")
        return try {
            val arr = JSONArray(Http.text("$OCM/poi?output=json&key=${URLEncoder.encode(k, "UTF-8")}&latitude=52.52&longitude=13.405&distance=5&distanceunit=KM&maxresults=3&compact=true&verbose=false", readMs = 20_000, what = "Open Charge Map"))
            Lang.t("Schlüssel funktioniert (${arr.length()} Ladesäulen in Berlin-Mitte gefunden)", "Key works (${arr.length()} chargers found in central Berlin)")
        } catch (e: Exception) {
            val m = e.message ?: e.javaClass.simpleName
            if (m.startsWith("HTTP 401") || m.startsWith("HTTP 403")) Lang.t("Schlüssel abgelehnt – bitte prüfen", "Key refused – please check it")
            else Lang.t("Keine Verbindung zu Open Charge Map: ", "Couldn't reach Open Charge Map: ") + m.take(60)
        }
    }

    private fun operators(key: String): Map<Int, String> {
        ocmOperators?.let { return it }
        return try {
            val j = JSONObject(Http.text("$OCM/referencedata?output=json&key=${URLEncoder.encode(key, "UTF-8")}", readMs = 30_000, what = "Open Charge Map"))
            val arr = j.optJSONArray("Operators") ?: JSONArray()
            val m = HashMap<Int, String>()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val t = str(o, "Title") ?: continue
                m[o.optInt("ID", 0)] = t
            }
            if (m.isNotEmpty()) ocmOperators = m
            m
        } catch (e: Exception) { emptyMap() }
    }

    /** Google's encoded polyline (5 decimals), as Open Charge Map's polyline filter takes it. */
    fun encodePolyline(pts: List<LL>): String {
        val sb = StringBuilder()
        var pLat = 0L; var pLon = 0L
        fun enc(v: Long) {
            var x = if (v < 0) (v shl 1).inv() else v shl 1
            while (x >= 0x20) { sb.append(((0x20 or (x and 0x1f).toInt()) + 63).toChar()); x = x shr 5 }
            sb.append((x + 63).toInt().toChar())
        }
        for (p in pts) {
            val lat = Math.round(p.lat * 1e5); val lon = Math.round(p.lon * 1e5)
            enc(lat - pLat); enc(lon - pLon)
            pLat = lat; pLon = lon
        }
        return sb.toString()
    }

    /**
     * A name like TomTom's ("EnBW Neusäß"): the network's short name (no "mobility+ AG und Co.KG") and the town, as the stop list
     * shows only the name. Its full operator stays in [Nearby.op] for matching preferred operators.
     */
    private fun siteName(op: String?, town: String?, pos: LL): String {
        val brand = if (op == null) null else ChargeOperators.label(Nearby(Place("", "", pos), 0.0, "", op = op))
        val b = brand ?: Lang.t("Ladesäule", "Charger")
        // ("Stadtwerke Ulm" in Ulm: the town once)
        return if (town == null || b.contains(town, ignoreCase = true)) b else "$b $town"
    }

    // ---- HTTP ----

    /** A non-blank string value, or null (org.json on Android turns a JSON null into the text "null"). */
    private fun str(o: JSONObject, k: String): String? = if (o.isNull(k)) null else o.optString(k).trim().takeIf { it.isNotEmpty() && it != "null" }

    /** Form-encoded POST: a whole route's line is too long for a URL. */
    private fun postForm(url: String, form: Map<String, String>): String =
        Http.text(url, "POST", form.entries.joinToString("&") { URLEncoder.encode(it.key, "UTF-8") + "=" + URLEncoder.encode(it.value, "UTF-8") },
            "application/x-www-form-urlencoded", readMs = 25_000, maxBytes = 32 * 1024 * 1024, what = "BNetzA")
}
