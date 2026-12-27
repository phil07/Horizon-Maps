package com.headunit.launcher

import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException

/**
 * TomTom's newer route service (Orbis, version 3), used where the one the app otherwise uses has no roads but this one has: Japan. Its
 * answer, with turns and live traffic, is put into the older service's form, so [TomTomRest] reads both the same way. It has no lanes.
 * When it refuses the key, or answers with a route that can't be used, it is left alone for a while and trips are planned on
 * OpenStreetMap's roads instead.
 */
internal object OrbisRoutes {
    const val URL = "https://api.tomtom.com/maps/orbis/routing/routes/calculate?apiVersion=3"
    /** How far a route may end from the destination (or begin from the start) and still be a real answer. */
    private const val ENDS = 1500.0

    @Volatile private var offUntil = 0L
    @Volatile private var offKey = ""
    /** Why it was last left alone, for the problem report ("" while it works). */
    @Volatile var lastError = ""; private set

    /** Whether to ask it for a trip through [stops]: all in Japan, by an ordinary car (it can't be told a bigger one's size). */
    fun serves(key: String, stops: List<LL>, now: Long = System.currentTimeMillis()): Boolean =
        stops.isNotEmpty() && stops.all { TomTomCover.japan(it) } && !Vehicle.sized && !Vehicle.motorbike && (now >= offUntil || key != offKey)

    /** It gave no route that can be used: left alone for a day when the key was refused, else for a few minutes. */
    fun failed(key: String, e: Exception, now: Long = System.currentTimeMillis()) {
        val m = e.message.orEmpty(); lastError = m.take(160); offKey = key
        offUntil = now + (if (m.startsWith("TomTom didn't accept") || m.startsWith("HTTP 404")) 24 * 3600_000L else if (m.startsWith("This TomTom key")) 3600_000L else 5 * 60_000L)
    }
    fun worked() { lastError = ""; offUntil = 0L }

    private val AVOIDS = setOf("tollRoads", "motorways", "ferries", "unpavedRoads", "carTrains", "tunnels", "borderCrossings", "lowEmissionZones")

    fun body(from: LL, to: LL, via: List<LL>, others: Int, departAt: String, headingDeg: Double, avoid: List<String>, rects: List<Pair<LL, LL>>, type: String): String {
        fun c(p: LL) = JSONArray().put(p.lon).put(p.lat)
        fun point(p: LL) = JSONObject().put("type", "Point").put("coordinates", c(p))
        val places = JSONObject().put("origin", point(from)).put("destination", point(to))
        if (via.isNotEmpty()) places.put("waypoints", JSONObject().put("type", "MultiPoint").put("coordinates", JSONArray().also { a -> via.forEach { a.put(c(it)) } }))
        val o = JSONObject().put("routePlanningLocations", places).put("guidance", "instructions").put("instructionPhonetics", "ipa").put("traffic", "live")
            .put("routeType", when (type) { "eco" -> "efficient"; "shortest" -> "short"; "thrilling" -> "thrilling"; else -> "fast" })
        if (others > 0) o.put("maxPathAlternativeRoutes", others)
        if (departAt.isNotEmpty()) o.put("departureDateTime", departAt)
        if (headingDeg >= 0) o.put("vehicleHeadingInDegrees", headingDeg.toInt() % 360)
        val keepOff = avoid.filter { it in AVOIDS }
        if (keepOff.isNotEmpty()) o.put("avoids", JSONArray(keepOff))
        if (rects.isNotEmpty()) o.put("avoidAreas", JSONObject().put("rectangles", JSONArray().also { a ->
            for ((p, q) in rects.take(10)) a.put(JSONObject().put("type", "Feature").put("geometry", JSONObject.NULL)
                .put("bbox", JSONArray().put(minOf(p.lon, q.lon)).put(minOf(p.lat, q.lat)).put(maxOf(p.lon, q.lon)).put(maxOf(p.lat, q.lat))))
        }))
        return o.toString()
    }

    private val TURNS = mapOf("continueStraight" to "STRAIGHT", "turnSlightRight" to "BEAR_RIGHT", "turnSlightLeft" to "BEAR_LEFT", "turnSharpRight" to "SHARP_RIGHT", "turnSharpLeft" to "SHARP_LEFT",
        "turnRight" to "TURN_RIGHT", "turnLeft" to "TURN_LEFT", "makeUTurn" to "MAKE_UTURN", "keepLeft" to "KEEP_LEFT", "keepRight" to "KEEP_RIGHT", "keepCenter" to "STRAIGHT",
        "exitMotorwayLeft" to "MOTORWAY_EXIT_LEFT", "exitMotorwayRight" to "MOTORWAY_EXIT_RIGHT", "exitMotorwayMiddle" to "STRAIGHT",
        "switchMotorwayLeft" to "KEEP_LEFT", "switchMotorwayRight" to "KEEP_RIGHT", "switchMotorwayMiddle" to "STRAIGHT", "mergeLeftLane" to "KEEP_LEFT", "mergeRightLane" to "KEEP_RIGHT",
        "takeShipFerry" to "TAKE_FERRY", "takeCarTrain" to "TAKE_FERRY", "depart" to "DEPART", "arrive" to "ARRIVE", "arriveAhead" to "ARRIVE", "arriveLeft" to "ARRIVE_LEFT", "arriveRight" to "ARRIVE_RIGHT",
        "waypointReached" to "WAYPOINT_REACHED", "waypointAhead" to "WAYPOINT_REACHED", "waypointLeft" to "WAYPOINT_LEFT", "waypointRight" to "WAYPOINT_RIGHT")

    private fun text(o: JSONObject?): String = o?.optString("text").orEmpty().trim()
    private fun texts(a: JSONArray?, of: (JSONObject) -> String): List<String> = if (a == null) emptyList() else (0 until a.length()).mapNotNull { a.optJSONObject(it) }.map(of).filter { it.isNotBlank() }

    /** One turn in the older form; null for one that isn't said (leaving a roundabout, a toll gate, a border). */
    private fun step(i: JSONObject): JSONObject? {
        val m = i.optString("maneuver"); val round = m.startsWith("roundabout"); val angle = i.optDouble("changeOfAngleInDegrees", Double.NaN)
        val man = if (round) Geo.roundName(if (!angle.isNaN()) angle else when { m.endsWith("Back") -> 180.0; m.endsWith("Right") -> 90.0; m.endsWith("Left") -> -90.0; else -> 0.0 })
            else TURNS[m] ?: return null
        val next = i.optJSONObject("nextRoadInformation")
        val name = text(next?.optJSONObject("streetName")).ifBlank { texts(next?.optJSONArray("roadNames")) { text(it.optJSONObject("identifier")) }.firstOrNull().orEmpty() }
        val nums = texts(next?.optJSONArray("roadNumbers")) { text(it.optJSONObject("identifier")) }.ifEmpty { texts(next?.optJSONArray("roadShields")) { text(it.optJSONObject("roadNumber")) } }.distinct()
        val post = i.optJSONObject("signpost")
        val o = JSONObject().put("routeOffsetInMeters", i.optDouble("routeOffsetInMeters", 0.0)).put("maneuver", man).put("street", name.ifBlank { nums.firstOrNull().orEmpty() }).put("roadNumbers", JSONArray(nums))
            .put("signpostText", listOf(text(post?.optJSONObject("exitName")), text(post?.optJSONObject("towardName"))).filter { it.isNotBlank() }.distinct().joinToString(", "))
        text(post?.optJSONObject("exitNumber")).takeIf { it.isNotBlank() }?.let { o.put("exitNumber", it) }
        if (round) o.put("roundaboutExitNumber", i.optInt("roundaboutExitNumber", 0))
        if (!angle.isNaN()) o.put("turnAngleInDecimalDegrees", angle)
        if (i.has("drivingSide")) o.put("drivingSide", i.optString("drivingSide").uppercase())
        return o
    }

    private fun section(type: String, x: JSONObject): JSONObject {
        val o = JSONObject().put("sectionType", type.replace(Regex("([a-z])([A-Z])"), "$1_$2").uppercase()).put("startPointIndex", x.optInt("startPathIndex", 0)).put("endPointIndex", x.optInt("endPathIndex", 0))
        when (type) {
            "traffic" -> {
                o.put("simpleCategory", if (x.optString("iconCategory") == "roadClosed") "ROAD_CLOSURE" else x.optString("iconCategory").uppercase())
                o.put("magnitudeOfDelay", when (x.optString("delayMagnitude")) { "minor" -> 1; "moderate" -> 2; "major" -> 3; "undefined" -> 4; else -> 0 })
                o.put("delayInSeconds", x.optDouble("delayDurationInSeconds", 0.0))
                if (x.has("effectiveSpeedInKilometersPerHour")) o.put("effectiveSpeedInKmh", x.optDouble("effectiveSpeedInKilometersPerHour"))
            }
            "speedLimit" -> x.optJSONArray("speedRestrictions")?.let { a -> (0 until a.length()).mapNotNull { a.optJSONObject(it) }.firstOrNull { it.optString("type") == "maximum" } }
                ?.let { o.put("maxSpeedLimitInKmh", it.optDouble("inKilometersPerHour", -1.0)) }
            "country" -> o.put("countryCode", try { java.util.Locale("", x.optString("countryCodeIso2")).isO3Country } catch (e: Exception) { "" })
        }
        return o
    }

    /** One of its routes in the older service's form. */
    fun older(r: JSONObject): JSONObject {
        val legs = JSONArray(); val l = r.optJSONArray("legs") ?: JSONArray()
        for (i in 0 until l.length()) {
            val c = l.getJSONObject(i).optJSONObject("path")?.optJSONArray("coordinates") ?: continue
            legs.put(JSONObject().put("points", JSONArray().also { a -> for (n in 0 until c.length()) c.getJSONArray(n).let { p -> a.put(JSONObject().put("latitude", p.getDouble(1)).put("longitude", p.getDouble(0))) } }))
        }
        val steps = JSONArray(); r.optJSONArray("instructions")?.let { a -> for (i in 0 until a.length()) step(a.getJSONObject(i))?.let { steps.put(it) } }
        val secs = JSONArray(); r.optJSONObject("sections")?.let { m -> for (k in m.keys()) m.optJSONArray(k)?.let { a -> for (i in 0 until a.length()) a.optJSONObject(i)?.let { secs.put(section(k, it)) } } }
        val s = r.optJSONObject("summary") ?: JSONObject()
        return JSONObject().put("legs", legs).put("guidance", JSONObject().put("instructions", steps)).put("sections", secs).put("summary", JSONObject()
            .put("lengthInMeters", s.optDouble("lengthInMeters", 0.0)).put("travelTimeInSeconds", s.optDouble("travelDurationInSeconds", 0.0)).put("trafficDelayInSeconds", s.optDouble("trafficDelayDurationInSeconds", 0.0)))
    }

    /** Throws when [r] is no route to drive by: no turns, or it doesn't begin and end where asked (the rough lines the older service gave). */
    fun check(r: Route, from: LL, to: LL) {
        if (r.pts.size < 2 || r.time <= 0.0) throw IOException("empty route")
        if (Geo.dist(r.pts.first(), from) > ENDS || Geo.dist(r.pts.last(), to) > ENDS) throw IOException("route ends elsewhere")
        if (r.steps.none { it.maneuver.startsWith("ARRIVE") }) throw IOException("no turns in the route")
    }
}
