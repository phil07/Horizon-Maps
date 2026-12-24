package com.headunit.launcher

import org.json.JSONObject
import java.util.Locale

/**
 * The vehicle routes are planned for (Settings > Routes > Vehicle): a car, a motorcycle, or a lorry with its size and weight, so routes
 * keep off low bridges, weight limits and lorry bans. Read from the settings before every route ([load]).
 *
 * TomTom takes every measurement (lorry mode), the offline router (Valhalla's truck mode) takes every measurement too,
 * Mapbox only height, width and weight. A lorry never falls back to a car route: no lorry route means "No route found".
 */
object Vehicle {
    @Volatile var lorry = false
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
        heightCm = prefs.i(PreferenceKeys.LORRY_HEIGHT, 400).coerceIn(150, 600)
        widthCm = prefs.i(PreferenceKeys.LORRY_WIDTH, 255).coerceIn(150, 400)
        lengthCm = prefs.i(PreferenceKeys.LORRY_LENGTH, 1650).coerceIn(400, 3000)
        weightT10 = prefs.i(PreferenceKeys.LORRY_WEIGHT, 440).coerceIn(35, 1000)
        axleT10 = prefs.i(PreferenceKeys.LORRY_AXLE, 115).coerceIn(10, 300)
        hazmat = prefs.b(PreferenceKeys.LORRY_HAZMAT, false)
        adrTunnel = prefs.s(PreferenceKeys.LORRY_ADR, "").takeIf { it in ADR_CODES }.orEmpty()
        preferMainRoads = prefs.b(PreferenceKeys.PREFER_MAIN_ROADS, false)
        val top = prefs.i(PreferenceKeys.TOP_SPEED, 0)
        topSpeedMs = if (top <= 0) 0.0 else if (prefs.s(PreferenceKeys.TOP_SPEED_UNIT, "mph") == "mph") top * 0.44704 else top / 3.6
    }

    /** The top speed as TomTom takes it (km/h), or "" when off. */
    private fun tomtomTop(): String = if (topSpeedMs > 0.0) "&vehicleMaxSpeed=" + Math.round(topSpeedMs * 3.6) else ""

    private fun f(v: Double) = String.format(Locale.US, "%.2f", v)

    /** TomTom's lorry mode (empty for a car). Weights in kilograms, sizes in metres. */
    fun tomtom(): String {
        if (!lorry) return (if (motorbike) "&travelMode=motorcycle" else "") + tomtomTop()
        val sb = StringBuilder("&travelMode=truck&vehicleCommercial=true")
        sb.append("&vehicleHeight=").append(f(heightCm / 100.0))
        sb.append("&vehicleWidth=").append(f(widthCm / 100.0))
        sb.append("&vehicleLength=").append(f(lengthCm / 100.0))
        sb.append("&vehicleWeight=").append(weightT10 * 100)
        sb.append("&vehicleAxleWeight=").append(axleT10 * 100)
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
            .put("hazmat", hazmat || adrTunnel.isNotEmpty()).also { if (topKmh > 0) it.put("top_speed", topKmh) }))
    }

    /** A height in metres, with feet and inches too when [imperial] ("4.20 m · 13′ 9″"). */
    fun heightText(cm: Int, imperial: Boolean): String {
        val m = String.format(Locale.US, "%.2f m", cm / 100.0)
        if (!imperial) return m
        val inches = Math.round(cm / 2.54).toInt()
        return "$m · ${inches / 12}′ ${inches % 12}″"
    }
}
