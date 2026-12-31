package com.headunit.launcher

import org.xmlpull.v1.XmlPullParser

/** A country's official live traffic file: everything inside a box (call off the main thread). */
internal interface RoadFeed {
    fun near(ctx: android.content.Context, minLon: Double, minLat: Double, maxLon: Double, maxLat: Double): List<Incident>

    companion object {
        /** The feed for where you are, or null. */
        fun at(country: String, p: LL): RoadFeed? = when {
            country.equals("ES", true) || (country.isBlank() && DgtIncidents.inSpain(p)) -> DgtIncidents
            country.equals("NL", true) -> NdwIncidents
            country.equals("DE", true) && p in BwRoads.AREA -> BwRoads
            country.equals("BE", true) -> FlandersRoads
            country.equals("AU", true) && p in NswRoads.AREA -> NswRoads
            else -> null
        }

        /** Whether an incident comes from one of the official sources, not from TomTom or the route. */
        fun official(i: Incident) = i.id.startsWith("dgt-") || quietSource(i)

        /** Germany's, Belgium's and the Netherlands' official roadworks are many: on the map and as the line on the turn card, without a pop-up or voice. */
        fun quiet(i: Incident) = quietSource(i) && i.cat in WORKS
        private fun quietSource(i: Incident) = SOURCES.any { i.id.startsWith(it) }
        private val SOURCES = listOf("ndw-", "ab-", "bw-", "be-", "nsw-")
        private val WORKS = setOf("roadWorks", "laneClosed")

        /** The official ones that [others] (TomTom's or the route's) don't have already, so nothing is said twice. */
        fun withoutDuplicates(official: List<Incident>, others: List<Incident>): List<Incident> = official.filter { d ->
            // (two services start the same roadworks at different places)
            // (and a motorway's accident is placed by the state's traffic centre somewhere else than by the motorway company)
            val twice = d.id.startsWith("bw-i-") && Autobahn.roadOf(d.road) != null
            val reach = if (quiet(d)) 1500.0 else if (twice) 3000.0 else 100.0
            others.none { o -> o.pts.isNotEmpty() && (reach == 100.0 || o.cat == d.cat) && Geo.dist(o.pts.first(), d.pts.first()) < reach }
        }
    }
}

/**
 * The Netherlands' live traffic incidents from the NDW (Nationaal Dataportaal Wegverkeer), free and without a key: accidents,
 * broken-down vehicles, jams, closures and roadworks, one small DATEX II file.
 */
internal object NdwIncidents : RoadFeed {
    private val live = LiveFile("https://opendata.ndw.nu/actueel_beeld.xml.gz", 5 * 60_000L, gz = true) { p, now -> parse(p, now) }

    override fun near(ctx: android.content.Context, minLon: Double, minLat: Double, maxLon: Double, maxLat: Double) =
        live.get().filter { i -> i.pts.any { it.lat in minLat..maxLat && it.lon in minLon..maxLon } }

    private class Rec(val type: String, val id: String) {
        val pts = ArrayList<LL>(); var lat: Double? = null
        var start = 0L; var end = 0L
        var cause = ""; var lane = ""; var vehicle = ""; var comment = ""
    }

    fun parse(p: XmlPullParser, now: Long): List<Incident> {
        val out = ArrayList<Incident>()
        var rec: Rec? = null
        var inPlace = false; var inComment = false
        while (true) {
            val ev = p.next()
            if (ev == XmlPullParser.END_DOCUMENT) return out
            val name = if (ev == XmlPullParser.START_TAG || ev == XmlPullParser.END_TAG) p.name.substringAfter(':') else continue
            if (ev == XmlPullParser.END_TAG) {
                when (name) {
                    "locationReference" -> inPlace = false
                    "generalPublicComment" -> inComment = false
                    "situationRecord" -> { rec?.let { r -> incident(r, now)?.let { out += it } }; rec = null }
                }
                continue
            }
            if (name == "situationRecord") { rec = Rec(attr(p, "type").substringAfter(':'), attr(p, "id")); continue }
            val r = rec ?: continue
            fun text() = p.nextText().trim()
            when (name) {
                "locationReference" -> inPlace = true
                "generalPublicComment" -> inComment = true
                "latitude" -> if (inPlace && r.pts.isEmpty()) r.lat = text().toDoubleOrNull()
                "longitude" -> if (inPlace && r.pts.isEmpty()) { val la = r.lat; val lo = text().toDoubleOrNull(); if (la != null && lo != null) r.pts += LL(la, lo) }
                // ("lat lon lat lon …": the whole stretch, better than a single point)
                "posList" -> if (inPlace && r.pts.size < 2) {
                    val v = text().split(Regex("\\s+")).mapNotNull { it.toDoubleOrNull() }
                    if (v.size >= 2) { r.pts.clear(); for (i in 0 until v.size / 2) r.pts += LL(v[2 * i], v[2 * i + 1]) }
                }
                "overallStartTime" -> r.start = Datex.time(text())
                "overallEndTime" -> r.end = Datex.time(text())
                "causeType" -> if (r.cause.isEmpty()) r.cause = text()
                "roadOrCarriagewayOrLaneManagementType" -> if (r.lane.isEmpty()) r.lane = text()
                "vehicleObstructionType" -> if (r.vehicle.isEmpty()) r.vehicle = text()
                "value" -> if (inComment && r.comment.isEmpty()) r.comment = text()
            }
        }
    }

    private fun attr(p: XmlPullParser, local: String): String =
        (0 until p.attributeCount).firstOrNull { p.getAttributeName(it).substringAfter(':') == local }?.let { p.getAttributeValue(it) }.orEmpty()

    private fun incident(r: Rec, now: Long): Incident? {
        if (r.pts.isEmpty() || r.start > now || (r.end in 1..now)) return null
        val cat = kind(r.type, r.lane, r.cause, r.vehicle) ?: return null
        // (roadworks: their start is what matters)
        return Incident("ndw-${r.id}", cat, r.comment, 0, if (cat == "roadWorks" || cat == "laneClosed") r.pts.take(3) else r.pts, until = r.end / 1000, long = SignWords.span(r.pts))
    }

    /** The app's kind for a record, or null for what it leaves out (speed limits, diversions, open hard shoulders and the like). */
    fun kind(type: String, lane: String, cause: String, vehicle: String): String? = when {
        lane == "roadClosed" || lane == "carriagewayClosures" -> "roadClosed"
        lane == "laneClosures" -> "laneClosed"
        lane == "lanesDeviated" || lane == "narrowLanes" -> "roadWorks"
        lane.isNotEmpty() -> if (cause == "roadMaintenance" && lane == "other") "roadWorks" else null
        type == "Accident" -> "accident"
        type == "AbnormalTraffic" -> "jam"
        type == "VehicleObstruction" -> if (vehicle == "vehicleStuck" || vehicle == "brokenDownVehicle") "breakdown" else "danger"
        type.endsWith("Obstruction") -> "danger"
        else -> null
    }
}
