package com.headunit.launcher

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder

/**
 * Shops and other places near you, for the search box: a kind of place ("Supermarkt", "Drogerie", "Apotheke") finds the nearest places
 * of that kind rather than places that are merely called that, and a chain's name ("dm", "Edeka", "Aldi") finds its branches nearest you.
 * The general place search ranks by how well the name matches anywhere, so on its own it often missed them.
 */
internal object PoiSearch {

    /** The kind of place a search means, when it is just a kind's name ("Supermarkt", "gym near me", "die nächste Apotheke"), else null. */
    fun kindOf(q: String): PoiKinds.Kind? {
        val w = PoiKinds.asked(q).words
        if (w.isEmpty()) return null
        // (petrol stations, chargers, car parks and toilets in the app's own language too: "gasolinera", "station-service")
        return PoiKinds.named(w) ?: when (L.kindWord(w)) {
            "fuel" -> PoiKinds.named("fuel"); "charging" -> PoiKinds.named("ev charging"); "toilet" -> PoiKinds.named("toilet"); "parking" -> PoiKinds.named("parking"); else -> null
        }
    }

    /** OpenStreetMap's keys for a shop, a service or a sight: a Photon result with one of these is a place you can go to. */
    private val POI_KEYS = setOf("shop", "amenity", "tourism", "leisure", "craft", "office", "healthcare", "club", "historic")

    /**
     * Shops and places whose name or brand matches [q] within [radius] metres of [near], from OpenStreetMap (Photon, free).
     * Photon is asked to weigh nearness strongly, and what it returns further away than [radius] is dropped.
     */
    fun osmByName(q: String, near: LL, radius: Int): List<Place> {
        val enc = URLEncoder.encode(q.trim(), "UTF-8").replace("+", "%20")
        val lang = java.util.Locale.getDefault().language.takeIf { it in setOf("en", "de", "fr", "it") } ?: "en"
        val url = String.format(java.util.Locale.US, "https://photon.komoot.io/api/?q=%s&limit=30&lang=%s&lat=%.5f&lon=%.5f&zoom=14&location_bias_scale=0.1",
            enc, lang, near.lat, near.lon)
        val arr = JSONObject(Http.text(url, connectMs = 8000, readMs = 9000, what = "OpenStreetMap search")).optJSONArray("features") ?: JSONArray()
        val out = ArrayList<Place>()
        for (i in 0 until arr.length()) {
            val f = arr.optJSONObject(i) ?: continue
            val pr = f.optJSONObject("properties") ?: continue
            if (pr.optString("osm_key") !in POI_KEYS) continue
            // a car park or a bus stop named after the shop is not the shop
            if (pr.optString("osm_value") in setOf("parking", "parking_entrance", "bus_stop", "platform")) continue
            val co = f.optJSONObject("geometry")?.optJSONArray("coordinates") ?: continue
            val pos = LL(co.getDouble(1), co.getDouble(0))
            if (Geo.dist(near, pos) > radius) continue
            val name = pr.optString("name")
            if (name.isBlank()) continue
            val street = listOf(pr.optString("street"), pr.optString("housenumber")).filter { it.isNotBlank() }.joinToString(" ")
            val sub = listOf(street, pr.optString("city").ifBlank { pr.optString("district") }).filter { it.isNotBlank() }.joinToString(", ")
            out += Place(name, sub, pos)
        }
        return out
    }

    /** The places of [kind] within [radius] metres of [near], nearest first, from OpenStreetMap (Overpass). */
    fun osmByKind(kind: PoiKinds.Kind, near: LL, radius: Int): List<Place> {
        val f = kind.osm
        val els = Overpass.run(Overpass.nearFirst(listOf(f), near, radius, 10), 5000, 9000, 2)
        val out = ArrayList<Place>()
        for (i in 0 until els.length()) {
            val e = els.optJSONObject(i) ?: continue
            val t = e.optJSONObject("tags") ?: JSONObject()
            val pos = if (e.has("lat")) LL(e.getDouble("lat"), e.getDouble("lon"))
                else e.optJSONObject("center")?.let { LL(it.getDouble("lat"), it.getDouble("lon")) } ?: continue
            val name = t.optString("name").ifBlank { t.optString("brand") }.ifBlank { t.optString("operator") }.ifBlank { kind.label }
            val street = listOf(t.optString("addr:street"), t.optString("addr:housenumber")).filter { it.isNotBlank() }.joinToString(" ")
            val sub = listOf(if (name != kind.label) kind.label else "", street, t.optString("addr:city")).filter { it.isNotBlank() }.joinToString(", ")
            out += Place(name, sub, pos)
        }
        return distinct(out.sortedBy { Geo.dist(near, it.pos) }.take(100))
    }

    /** The nearest places of [kind]: TomTom's with a key, OpenStreetMap's when it has fewer than three (or there's no key). */
    fun ofKind(kind: PoiKinds.Kind, tomtomKey: String?, near: LL): List<Place> {
        val out = ArrayList<Place>()
        if (tomtomKey != null && kind.tomtom != null) try { out += TomTomRest.poiNear(tomtomKey, kind.tomtom, true, near, KIND_M) } catch (e: Exception) { softFail(e) }
        if (out.size < 3) try { out += osmByKind(kind, near, KIND_M) } catch (e: Exception) { softFail(e) }
        return nearest(out, near)
    }

    /** The branches and places called [q] round you, from the same two. */
    fun named(q: String, tomtomKey: String?, near: LL): List<Place> {
        val out = ArrayList<Place>()
        if (tomtomKey != null) try { out += TomTomRest.poiNear(tomtomKey, q, false, near, NAME_M) } catch (e: Exception) { softFail(e) }
        if (out.size < 3) try { out += osmByName(q, near, NAME_M) } catch (e: Exception) { softFail(e) }
        return nearest(out, near)
    }

    /** What [NavEngine.osmAlong] is asked for by the words of the round "Find along the route" buttons, or null. */
    fun buttonKind(term: String): String? = when (term) {
        "petrol station" -> "fuel"; "EV charging station" -> "charging"; "coffee" -> "coffee"; "restaurant" -> "food"
        "rest area" -> "services"; "public toilet" -> "toilets"; else -> null
    }

    /**
     * The branches and places called [q] round each of [points] (the route ahead, one about every [ALONG_STEP_M]), from OpenStreetMap.
     * Two at a time, so the free service isn't asked for the whole route at once. A point that gets no answer is left out.
     */
    suspend fun namedAlong(q: String, points: List<LL>, find: (String, LL, Int) -> List<Place> = ::osmByName): List<Place> = kotlinx.coroutines.coroutineScope {
        distinct(points.chunked(2).flatMap { two ->
            two.map { p -> async(Dispatchers.IO) { try { find(q, p, ALONG_ROUND_M) } catch (e: Exception) { softFail(e); emptyList() } } }.awaitAll().flatten()
        })
    }

    /** How far ahead [namedAlong] looks, the distance between its points, and round each: enough for places 6 km off the route halfway between two. */
    const val ALONG_M = 160_000.0
    const val ALONG_STEP_M = 20_000.0
    const val ALONG_ROUND_M = 14_000

    private const val KIND_M = 10_000
    private const val NAME_M = 25_000
    private fun nearest(list: List<Place>, near: LL) = distinct(list.sortedBy { Geo.dist(near, it.pos) }).take(12)

    /** The search's [found] with the [shops] of a kind put first, after your own places ([own]) that are called just what was typed. */
    fun kindFirst(q: String, found: List<Place>, shops: List<Place>, own: (Place) -> Boolean): List<Place> {
        if (shops.isEmpty()) return found
        val mine = found.filter { it.name.equals(q.trim(), true) && own(it) }
        return distinct(mine + shops + found).take(15)
    }

    /** Drops the second of two results for the same place (the same spot, or the same name within a few doors). */
    fun distinct(list: List<Place>): List<Place> {
        val out = ArrayList<Place>()
        for (p in list) if (out.none { Geo.dist(it.pos, p.pos) < 25 || (it.name.equals(p.name, true) && Geo.dist(it.pos, p.pos) < 120) }) out += p
        return out
    }
}
