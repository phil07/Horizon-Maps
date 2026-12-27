package com.headunit.launcher

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * Places the map's own data leaves out altogether: car rental, car washes, driving schools, gyms, saunas, many shops (OpenFreeMap's tiles only
 * have certain kinds). OpenStreetMap has them, and so do the small search files ([SearchPieces]): read from the squares round the middle of
 * the map once it's close in, and shown like the map's other places. No key needed; only which squares are fetched can be seen.
 */
internal object ExtraPlaces {
    const val SOURCE = "hz-places"
    /** The map's layers for them, by the zoom they show from. */
    val STEPS = listOf("poi-x17" to 17, "poi-x16" to 16, "poi-x15" to 15)
    private const val KM = 1.6
    private const val MAX = 900

    /** Settings › Places on the map › More places. */
    @Volatile var on = true
    /** What the map is given (GeoJSON), null before the first. */
    @Volatile var data: String? = null; private set

    /** [cls]: what it's drawn as (MapExtras' own kinds of place). */
    class Kind(val cls: String, val from: Int)

    /** By the search files' name for the kind: OpenStreetMap's tag with a capital and spaces. */
    val KINDS: Map<String, Kind> = HashMap<String, Kind>().apply {
        fun k(cls: String, from: Int, vararg cats: String) { for (c in cats) put(c, Kind(cls, from)) }
        k("car_rental", 15, "Car rental", "Motorcycle rental", "Truck rental", "Caravan rental", "Trailer rental")
        k("car_sharing", 16, "Car sharing"); k("car_wash", 16, "Car wash"); k("car_repair", 16, "Vehicle inspection", "Tyres")
        k("car", 17, "Driving school"); k("harbor", 16, "Boat rental")
        k("fitness_centre", 16, "Fitness centre", "Dojo", "Trampoline park", "Bowling alley"); k("sauna", 16, "Sauna", "Public bath", "Spa")
        k("event", 16, "Events venue", "Conference centre", "Exhibition centre"); k("karaoke", 16, "Karaoke", "Karaoke box")
        k("arcade", 16, "Amusement arcade", "Escape game", "Casino"); k("event", 17, "Dance", "Dancing school")
        k("exchange", 16, "Bureau de change")
        k("bakery", 16, "Pastry"); k("grocery", 17, "Health food", "Rice", "Spices", "Food"); k("shop", 16, "Variety store")
        k("shop", 17, "Seafood", "Cheese", "Tea", "Houseware", "Kitchen", "Lighting", "Bathroom furnishing", "Flooring", "Tiles", "Trade", "Appliance", "Electrical", "Radiotechnics",
            "Telecommunication", "Medical supply", "Fashion accessories", "Leather", "Shoe repair", "Repair", "Sewing", "Pottery", "Craft", "Frame", "Collector", "Anime", "Games", "Hobby", "Model",
            "Fishing", "Hunting", "Pawnbroker", "Storage rental", "E-cigarette", "Printing", "Lottery", "Clock", "Internet cafe", "Funeral directors")
        k("pet", 17, "Pet grooming")
        k("clinic", 17, "Physiotherapist", "Podiatrist", "Alternative", "Speech therapist")
        k("school", 17, "Music school", "Language school", "Prep school")
    }

    // (Japan's car hire firms are only in Japanese in the files: their own Latin names, for those who can't read them)
    private val LATIN = listOf("トヨタレンタ" to "Toyota Rent a Car", "日産レンタカー" to "Nissan Rent a Car", "ニッポンレンタカー" to "Nippon Rent-A-Car", "オリックスレンタカー" to "ORIX Rent-A-Car",
        "タイムズカー" to "Times Car", "ニコニコレンタカー" to "Nico Nico Rent a Car", "駅レンタカー" to "Eki Rent-A-Car", "バジェット" to "Budget", "スカイレンタカー" to "Sky Rent a Car",
        "ホンダレンタ" to "Honda Rent a Car", "ガッツレンタカー" to "Guts Rent a Car")
    internal fun shown(name: String, cls: String, japanese: Boolean): String =
        if (japanese || !cls.startsWith("car_")) name else LATIN.firstOrNull { name.startsWith(it.first) }?.second ?: name

    class Row(val cat: String, val name: String, val lat: Double, val lon: Double)

    /** The map's data for [rows]: the kinds above only, nearest to [at] first, each once (near a border two files have the same ones). */
    fun geoJson(rows: List<Row>, at: LL, japanese: Boolean): String {
        val seen = HashSet<String>(); val out = JSONArray()
        for (r in rows.filter { it.cat in KINDS && it.name.isNotBlank() }.sortedBy { Geo.dist(at, LL(it.lat, it.lon)) }) {
            if (out.length() >= MAX) break
            if (!seen.add("${r.name}|${Math.round(r.lat * 5000)}|${Math.round(r.lon * 5000)}")) continue
            val k = KINDS.getValue(r.cat)
            out.put(JSONObject().put("type", "Feature").put("geometry", JSONObject().put("type", "Point").put("coordinates", JSONArray().put(r.lon).put(r.lat)))
                .put("properties", JSONObject().put("name", shown(r.name, k.cls, japanese)).put("class", k.cls).put("from", k.from)))
        }
        return JSONObject().put("type", "FeatureCollection").put("features", out).toString()
    }

    private val exec = java.util.concurrent.Executors.newSingleThreadExecutor { r -> Thread(r, "places").apply { isDaemon = true; priority = Thread.MIN_PRIORITY } }
    @Volatile private var at: LL? = null
    @Volatile private var busy = false
    @Volatile private var retryAt = 0L

    /** The map is over [lat], [lon]: new places are read (and fetched) when it has moved on far enough, then [ready] is told. Cheap otherwise. */
    fun want(ctx: Context, lat: Double, lon: Double, zoom: Double, ready: () -> Unit) {
        if (!on || MapExtras.quiet || zoom < 14.8 || busy) return
        val p = LL(lat, lon)
        if (at?.let { Geo.dist(it, p) < KM * 400 } == true) return
        val now = android.os.SystemClock.elapsedRealtime()
        if (now < retryAt) return
        busy = true
        try {
            exec.execute {
                try {
                    val rows = SearchPieces.places(ctx, p, KM)
                    // (no answer: no signal, say. What's shown stays, and it's tried again in a while)
                    if (rows == null) retryAt = now + 30_000L
                    else { data = geoJson(rows, p, L.lang == "ja"); at = p; ready() }
                } catch (e: Throwable) { retryAt = now + 60_000L } finally { busy = false }
            }
        } catch (e: Throwable) { busy = false }
    }
}
