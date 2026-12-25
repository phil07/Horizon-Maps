package com.headunit.launcher

import org.json.JSONObject
import java.util.Locale

/**
 * The vehicle routes are planned for (Settings > Routes > Vehicle): a car, a motorcycle, a motorhome with its size and weight, so
 * routes keep off low bridges and weight limits, or a lorry, which keeps off roads closed to lorries too. Read from the settings before every route ([load]).
 *
 * TomTom takes every measurement (lorry mode), the offline router (Valhalla's truck mode) takes every measurement too,
 * Mapbox only height, width and weight. A lorry never falls back to a car route: no lorry route means "No route found".
 */
object Vehicle {
    @Volatile var lorry = false
    /** A motorhome: planned like a car (lorry bans and lorry speeds aren't for it), but with its size and weight. */
    @Volatile var camper = false
    fun isCamper(prefs: Prefs): Boolean = prefs.s(PreferenceKeys.VEHICLE, "car") == "camper"
    /** A car with a trailer or caravan: planned like a car with the size and weight of both together, and its own top speed. */
    @Volatile var trailer = false
    fun isTrailer(prefs: Prefs): Boolean = prefs.s(PreferenceKeys.VEHICLE, "car") == "towing"
    /** On holiday with a bed on board: pitches, waste disposal and LPG are looked for. */
    fun camps(prefs: Prefs): Boolean = isCamper(prefs) || isTrailer(prefs)
    /** Planned like a car, but with a size and weight of its own. */
    val bigCar: Boolean get() = camper || trailer
    /** What it's called in "your …". */
    val word: String get() = if (trailer) Lang.t("Gespann", "car and trailer") else Lang.t("Wohnmobil", "motorhome")
    /** Its size and weight count: a lorry, a motorhome or a car with a trailer. */
    val sized: Boolean get() = lorry || bigCar
    /** The combination's usual measurements, until they are set. */
    const val TRAILER_H = 260; const val TRAILER_W = 230; const val TRAILER_L = 1200; const val TRAILER_T = 35; const val TRAILER_AXLE = 15; const val TRAILER_KMH = 80
    /** Over 3.5 t (every lorry, and a motorhome that weighs more): not a car for vignettes and a country's car speed limits. */
    val heavy: Boolean get() = lorry || (camper && weightT10 > 35)
    /** A motorhome's usual measurements, until they are set: height, width and length in cm, weights in tonnes x 10. */
    const val CAMPER_H = 300; const val CAMPER_W = 230; const val CAMPER_L = 700; const val CAMPER_T = 35; const val CAMPER_AXLE = 25
    /** A motorcycle, and whether its routes go for bends rather than speed (Settings > Routes > Vehicle). */
    @Volatile var motorbike = false
    @Volatile var curvy = false
    fun isMotorbike(prefs: Prefs): Boolean = prefs.s(PreferenceKeys.VEHICLE, "car") == "motorbike"
    @Volatile var heightCm = 400
    @Volatile var widthCm = 255
    @Volatile var lengthCm = 1650
    /** Weights in tonnes x 10 (440 = 44 t). */
    @Volatile var weightT10 = 440
    @Volatile var axleT10 = 115
    @Volatile var hazmat = false
    /** The load's ADR tunnel code: "B" to "E" (closed to that category of tunnel and every stricter one), "" for none (original #677). */
    @Volatile var adrTunnel = ""
    /** Your top speed for arrival times in metres a second, 0 when off (GitHub #134): vans, lorries, towing. */
    @Volatile var topSpeedMs = 0.0
    /** Valhalla's soft preference for higher-class roads; online providers do not currently support this setting. */
    @Volatile var preferMainRoads = false
    /** Keeping off motorways on this trip (set with the route's other choices): offline routes keep off them too (#413). */
    @Volatile var avoidMotorways = false
    fun topMs(): Double = topSpeedMs
    /** The steps offered for it, in mph and in km/h (0 = off). */
    val TOP_MPH = listOf(0, 40, 45, 50, 52, 55, 56, 60, 62, 65, 70)
    val TOP_KMH = listOf(0, 60, 70, 80, 90, 100, 110, 120)

    val ADR_CODES = listOf("B", "C", "D", "E")

    fun load(prefs: Prefs) {
        lorry = prefs.s(PreferenceKeys.VEHICLE, "car") == "lorry"
        motorbike = isMotorbike(prefs)
        curvy = motorbike && prefs.b(PreferenceKeys.CURVY, false)
        camper = isCamper(prefs); trailer = isTrailer(prefs)
        if (camper) {
            heightCm = prefs.i(PreferenceKeys.CAMPER_HEIGHT, CAMPER_H).coerceIn(150, 600)
            widthCm = prefs.i(PreferenceKeys.CAMPER_WIDTH, CAMPER_W).coerceIn(150, 400)
            lengthCm = prefs.i(PreferenceKeys.CAMPER_LENGTH, CAMPER_L).coerceIn(300, 3000)
            weightT10 = prefs.i(PreferenceKeys.CAMPER_WEIGHT, CAMPER_T).coerceIn(10, 1000)
            axleT10 = prefs.i(PreferenceKeys.CAMPER_AXLE, CAMPER_AXLE).coerceIn(5, 300)
        } else if (trailer) {
            heightCm = prefs.i(PreferenceKeys.TRAILER_HEIGHT, TRAILER_H).coerceIn(150, 600)
            widthCm = prefs.i(PreferenceKeys.TRAILER_WIDTH, TRAILER_W).coerceIn(150, 400)
            lengthCm = prefs.i(PreferenceKeys.TRAILER_LENGTH, TRAILER_L).coerceIn(300, 3000)
            weightT10 = prefs.i(PreferenceKeys.TRAILER_WEIGHT, TRAILER_T).coerceIn(10, 1000)
            axleT10 = prefs.i(PreferenceKeys.TRAILER_AXLE, TRAILER_AXLE).coerceIn(5, 300)
        } else {
            heightCm = prefs.i(PreferenceKeys.LORRY_HEIGHT, 400).coerceIn(150, 600)
            widthCm = prefs.i(PreferenceKeys.LORRY_WIDTH, 255).coerceIn(150, 400)
            lengthCm = prefs.i(PreferenceKeys.LORRY_LENGTH, 1650).coerceIn(400, 3000)
            weightT10 = prefs.i(PreferenceKeys.LORRY_WEIGHT, 440).coerceIn(35, 1000)
            axleT10 = prefs.i(PreferenceKeys.LORRY_AXLE, 115).coerceIn(10, 300)
        }
        hazmat = prefs.b(PreferenceKeys.LORRY_HAZMAT, false)
        adrTunnel = prefs.s(PreferenceKeys.LORRY_ADR, "").takeIf { it in ADR_CODES }.orEmpty()
        preferMainRoads = prefs.b(PreferenceKeys.PREFER_MAIN_ROADS, false)
        val top = prefs.i(PreferenceKeys.TOP_SPEED, 0)
        topSpeedMs = if (trailer) prefs.i(PreferenceKeys.TRAILER_KMH, TRAILER_KMH).coerceIn(60, 130) / 3.6 else if (top <= 0) 0.0 else if (prefs.s(PreferenceKeys.TOP_SPEED_UNIT, "mph") == "mph") top * 0.44704 else top / 3.6
    }

    /** The top speed as TomTom takes it (km/h), or "" when off. */
    private fun tomtomTop(): String = if (topSpeedMs > 0.0) "&vehicleMaxSpeed=" + Math.round(topSpeedMs * 3.6) else ""

    private fun f(v: Double) = String.format(Locale.US, "%.2f", v)

    /** The measurements as TomTom takes them, for any way of travelling. */
    private fun tomtomSize() = "&vehicleHeight=" + f(heightCm / 100.0) + "&vehicleWidth=" + f(widthCm / 100.0) + "&vehicleLength=" + f(lengthCm / 100.0) +
        "&vehicleWeight=" + weightT10 * 100 + "&vehicleAxleWeight=" + axleT10 * 100

    /** TomTom's lorry mode (empty for a car). Weights in kilograms, sizes in metres. */
    fun tomtom(): String {
        if (!lorry) return (if (motorbike) "&travelMode=motorcycle" else if (bigCar) tomtomSize() else "") + tomtomTop()
        val sb = StringBuilder("&travelMode=truck&vehicleCommercial=true")
        sb.append(tomtomSize())
        if (hazmat) sb.append("&vehicleLoadType=otherHazmatGeneral")
        if (adrTunnel.isNotEmpty()) sb.append("&vehicleAdrTunnelRestrictionCode=").append(adrTunnel)
        return sb.toString() + tomtomTop()
    }

    /** The offline router's way of travelling: "truck" with the lorry's measurements, or "auto" for a car. */
    fun valhalla(req: JSONObject) {
        val topKmh = if (topSpeedMs > 0.0) Math.round(topSpeedMs * 3.6).toInt().coerceIn(10, 252) else 0
        if (!lorry) {
            val mode = if (motorbike) "motorcycle" else "auto"
            req.put("costing", mode)
            val options = JSONObject()
            if (topKmh > 0) options.put("top_speed", topKmh)
            // (avoiding motorways: Valhalla's strongest "keep off highways"; it still takes one where there's no other way)
            if (avoidMotorways || curvy) options.put("use_highways", 0.0)
            else OfflineRoadPreference.useHighways(preferMainRoads)?.let { options.put("use_highways", it) }
            if (bigCar) options.put("height", heightCm / 100.0).put("width", widthCm / 100.0).put("length", lengthCm / 100.0).put("weight", weightT10 / 10.0)
            avoiding(options)
            if (options.length() > 0) req.put("costing_options", JSONObject().put(mode, options))
            return
        }
        req.put("costing", "truck")
        req.put("costing_options", JSONObject().put("truck", JSONObject()
            .put("height", heightCm / 100.0)
            .put("width", widthCm / 100.0)
            .put("length", lengthCm / 100.0)
            .put("weight", weightT10 / 10.0)
            .put("axle_load", axleT10 / 10.0)
            // (it knows no tunnel codes: with one, it keeps off every road closed to hazardous goods)
            .put("hazmat", hazmat || adrTunnel.isNotEmpty()).also { if (topKmh > 0) it.put("top_speed", topKmh); avoiding(it) }))
    }

    /** What to keep off (Settings › Routes › Avoid), in TomTom's words: tollRoads, ferries, carTrains, unpavedRoads. */
    @Volatile var avoid: List<String> = emptyList()
    /** The ones that rule a road out completely: Valhalla's milder "use_…" still takes a toll bridge when it's shorter. */
    private val STRICT = listOf("exclude_tolls", "exclude_ferries", "exclude_unpaved")

    private fun avoiding(o: JSONObject) {
        val a = avoid
        if ("tollRoads" in a) o.put("use_tolls", 0.0).put("exclude_tolls", true)
        if ("ferries" in a) o.put("use_ferry", 0.0).put("exclude_ferries", true)
        if ("carTrains" in a) o.put("use_rail_ferry", 0.0)
        // (a trip may still start and end on one)
        if ("unpavedRoads" in a) o.put("exclude_unpaved", true)
    }

    /** Whether keeping to paved roads ([paved] seconds) costs so much over the way with some gravel in it ([other]) that nobody would. */
    fun worthGravel(paved: Double, other: Double) = other > 0 && paved > other * 1.25 + 240

    /** Takes the strict ones ([which]) back out of [req], for a place there's no other way to (an island, say). False when there were none. */
    fun loosen(req: JSONObject, which: List<String> = STRICT): Boolean {
        val all = req.optJSONObject("costing_options") ?: return false
        var any = false
        for (k in all.keys()) { val o = all.optJSONObject(k) ?: continue; for (s in which) if (o.remove(s) != null) any = true }
        return any
    }

    /** A height in metres, with feet and inches too when [imperial] ("4.20 m · 13′ 9″"). */
    fun heightText(cm: Int, imperial: Boolean): String {
        val m = String.format(Locale.US, "%.2f m", cm / 100.0)
        if (!imperial) return m
        val inches = Math.round(cm / 2.54).toInt()
        return "$m · ${inches / 12}′ ${inches % 12}″"
    }
}
