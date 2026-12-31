package com.headunit.launcher

import android.content.Context
import android.util.Xml
import java.util.Locale
import org.xmlpull.v1.XmlPullParser

/** What a record of a German or Belgian file is to the app, or null for what it leaves out. */
internal object RoadKinds {
    private val JAMS = setOf("queuingTraffic", "stationaryTraffic", "slowTraffic", "heavyTraffic", "stopAndGo")
    /** Only a slip road, a rest area or some vehicles are shut out: no reason to find another way for the road itself. */
    private val PART = Regex("einfahrt|ausfahrt|zufahrt|abfahrt|auffahrt|überleitung|parkplatz|rastplatz|tankstelle|für lkw|für fahrzeuge über", RegexOption.IGNORE_CASE)

    fun of(r: Datex.Rec): String? {
        val lane = r.first("roadOrCarriagewayOrLaneManagementType"); val text = r.first("value")
        return when {
            r.first("cancel") == "true" || r.first("validityStatus") == "suspended" -> null
            // (closed at certain hours only: which ones the file says in a way that isn't read here)
            lane == "roadClosed" || lane == "carriagewayClosures" -> if (r["recurringTimePeriodOfDay"].isNotEmpty() || r["startTimeOfPeriod"].isNotEmpty()) "roadWorks" else if (PART.containsMatchIn(text)) "laneClosed" else "roadClosed"
            lane == "laneClosures" -> "laneClosed"
            lane == "newRoadworksLayout" || lane == "lanesDeviated" || lane == "narrowLanes" -> "roadWorks"
            lane.isNotEmpty() -> null
            r.type == "Accident" || r.first("authorityOperationType").startsWith("accident") -> "accident"
            r.type == "AbnormalTraffic" -> if (r.first("abnormalTrafficType") in JAMS) "jam" else null
            r.type == "VehicleObstruction" -> if (r.first("vehicleObstructionType") in setOf("vehicleStuck", "brokenDownVehicle")) "breakdown" else "danger"
            r.type.endsWith("Obstruction") || r.type == "NonWeatherRelatedRoadConditions" -> "danger"
            r.type == "ConstructionWorks" || r.type == "MaintenanceWorks" -> "roadWorks"
            else -> null
        }
    }

    private val ORDER = listOf("roadClosed", "accident", "breakdown", "danger", "jam", "laneClosed", "roadWorks")
    /** One for each place and message: the same event comes as several records. The one that matters most stays. */
    fun once(list: List<Incident>): List<Incident> = list.groupBy { i -> i.text + i.pts.first().let { String.format(Locale.US, "|%.4f,%.4f", it.lat, it.lon) } }.values.map { g -> g.minBy { ORDER.indexOf(it.cat) } }

    /** A long line with fewer points, its ends kept. */
    fun thin(pts: List<LL>, max: Int): List<LL> = if (pts.size <= max) pts else (0 until max).map { pts[(it.toLong() * (pts.size - 1) / (max - 1)).toInt()] }
}

/**
 * Baden-Württemberg, the roads that aren't motorways above all: roadworks and closures (Straßenbauverwaltung, brought up to date daily) and what is
 * happening now (Landesmeldestelle), both from MobiData BW (dl-de/by 2.0, no key).
 */
internal object BwRoads : RoadFeed {
    private const val BASE = "https://api.mobidata-bw.de/datasets/traffic"
    /** The state and what is just outside of it. */
    val AREA = MapBox(47.3, 7.2, 50.0, 10.8)

    // (half a megabyte: cut down to a small table on the device, and asked for a few times a day only)
    private val works = FileFetch("bw_roadworks.tsv", "$BASE/roadworks/roadworks_svzbw.datex2.xml", 8 * 3600_000L) { input, w -> table(Xml.newPullParser().apply { setInput(input, null) }).forEach { w.write(it + "\n") } }
    private val live = LiveFile("$BASE/incidents/incidents_lmsbw.datex2.xml", 5 * 60_000L) { p, now -> incidents(p, now) }
    private var read: List<Triple<Incident, Long, Long>> = emptyList()
    private var readAt = -1L

    override fun near(ctx: Context, minLon: Double, minLat: Double, maxLon: Double, maxLat: Double): List<Incident> {
        val now = System.currentTimeMillis()
        fun inside(i: Incident) = i.pts.any { it.lat in minLat..maxLat && it.lon in minLon..maxLon }
        return live.get().filter { inside(it) } + planned(ctx).filter { (i, from, to) -> now >= from && (to == 0L || now < to) && inside(i) }.map { it.first }
    }

    @Synchronized private fun planned(ctx: Context): List<Triple<Incident, Long, Long>> {
        val f = works.get(ctx) ?: return emptyList()
        if (f.lastModified() != readAt) { readAt = f.lastModified(); read = f.useLines { l -> l.mapNotNull { row(it) }.toList() } }
        return read
    }

    /** The roadworks as rows: id, kind, from, to, road, "lat,lon lat,lon …", length in metres. Those not over yet. */
    fun table(p: XmlPullParser, now: Long = System.currentTimeMillis()): List<String> {
        class Row(val id: String, val cat: String, val text: String)
        val rows = ArrayList<Row>()
        Datex.read(p) { r ->
            val cat = RoadKinds.of(r) ?: return@read
            val line = r.line().map { LL(it.first, it.second) }.filter { it in AREA }
            if (line.isEmpty()) return@read
            // (the periods of one record: the days between them don't count)
            val s = r["startOfPeriod"].map { Datex.time(it) }; val e = r["endOfPeriod"].map { Datex.time(it) }
            val times = if (s.isNotEmpty() && s.size == e.size) s.zip(e) else listOf(Datex.time(r.first("overallStartTime")) to Datex.time(r.first("overallEndTime")))
            val pts = if (cat == "roadClosed") RoadKinds.thin(line, 60) else line.take(3)
            val at = pts.joinToString(" ") { String.format(Locale.US, "%.5f,%.5f", it.lat, it.lon) }
            for ((from, to) in times) if (to == 0L || to > now) rows += Row(r.id, cat, "${r.id}\t$cat\t$from\t$to\t${r.first("roadNumber")}\t$at\t${SignWords.span(line).toInt()}")
        }
        // (a closure comes as the roadworks behind it too, under the same number)
        val shut = rows.filter { it.cat == "roadClosed" }.map { it.id.removeSuffix("-sperrung") }.toSet()
        return rows.filter { it.cat == "roadClosed" || it.id !in shut }.map { it.text }
    }

    fun row(line: String): Triple<Incident, Long, Long>? = try {
        val c = line.split('\t')
        val pts = c[5].split(' ').map { q -> q.split(',').let { LL(it[0].toDouble(), it[1].toDouble()) } }
        Triple(Incident("bw-w-${c[0]}", c[1], "", 0, pts, road = c[4], until = c[3].toLong() / 1000, long = c.getOrNull(6)?.toDoubleOrNull() ?: 0.0), c[2].toLong(), c[3].toLong())
    } catch (e: Exception) { null }

    fun incidents(p: XmlPullParser, now: Long): List<Incident> {
        val out = ArrayList<Incident>()
        Datex.read(p) { r ->
            if (!r.holds(now)) return@read
            val cat = RoadKinds.of(r) ?: return@read
            val from = r.point("from"); val to = r.point("to"); val at = r.point("locationForDisplay")
            val pts = (if (from != null && to != null) listOf(from, to) else listOfNotNull(at, r.point("openlrLastLocationReferencePoint"))).distinct()
            if (pts.isEmpty()) return@read
            val text = r.first("value").lines().joinToString(", ") { it.trim() }
            out += Incident("bw-i-${r.id}", cat, text, 0, pts, road = Regex("\\b[ABLK] ?\\d+[a-z]?\\b").find(text)?.value.orEmpty(), until = r.until(now))
        }
        return RoadKinds.once(out)
    }
}

/** Flanders' motorways and main roads: roadworks, closed lanes and obstacles from the Verkeerscentrum (free open data licence, no key). */
internal object FlandersRoads : RoadFeed {
    private val AREA = MapBox(49.4, 2.4, 51.7, 6.5)
    private val live = LiveFile("https://www.verkeerscentrum.be/uitwisseling/datex2v3", 5 * 60_000L) { p, now -> incidents(p, now) }

    override fun near(ctx: Context, minLon: Double, minLat: Double, maxLon: Double, maxLat: Double) =
        live.get().filter { i -> i.pts.any { it.lat in minLat..maxLat && it.lon in minLon..maxLon } }

    fun incidents(p: XmlPullParser, now: Long): List<Incident> {
        val out = ArrayList<Incident>()
        Datex.read(p) { r ->
            if (!r.holds(now)) return@read
            val cat = RoadKinds.of(r) ?: return@read
            val line = r.line().map { lambert72(it.first, it.second) }
                // (single points have that grid's numbers too, under the names of latitude and longitude)
                .ifEmpty { listOfNotNull(r.point("pointByCoordinates")?.let { if (it.lat > 90) lambert72(it.lat, it.lon) else it }) }
            if (line.isNotEmpty() && line.all { it in AREA }) out += Incident("be-${r.id}", cat, r.first("value"), 0, if (cat == "roadClosed") RoadKinds.thin(line, 60) else line.take(3), until = r.until(now), long = SignWords.span(line))
        }
        return RoadKinds.once(out)
    }

    /** Belgium's own grid (Lambert 72, EPSG:31370) as latitude and longitude, to about a metre. */
    fun lambert72(x: Double, y: Double): LL {
        val a = 6378388.0; val f = 1 / 297.0; val e2 = 2 * f - f * f; val e = Math.sqrt(e2)
        // the cone: standard parallels 49°50' and 51°10', from 90° north at 4°22'02.952" east
        val n = 0.7716421928; val big = 11565915.809826; val x0 = 150000.013; val y0 = 5400088.438
        val dx = x - x0; val dy = y0 - y
        val rho = Math.sqrt(dx * dx + dy * dy)
        val lon = Math.atan2(dx, dy) / n + Math.toRadians(4.367486666666666)
        val iso = -Math.log(rho / big) / n
        var lat = 2 * Math.atan(Math.exp(iso)) - Math.PI / 2
        repeat(8) { val s = e * Math.sin(lat); lat = 2 * Math.atan(Math.pow((1 + s) / (1 - s), e / 2) * Math.exp(iso)) - Math.PI / 2 }
        // from the old Belgian datum to WGS 84
        val nu = a / Math.sqrt(1 - e2 * Math.sin(lat) * Math.sin(lat))
        val px = nu * Math.cos(lat) * Math.cos(lon); val py = nu * Math.cos(lat) * Math.sin(lon); val pz = nu * (1 - e2) * Math.sin(lat)
        val s = Math.PI / 180 / 3600; val rx = 0.3366 * s; val ry = -0.457 * s; val rz = 1.8422 * s; val k = 1 - 1.2747e-6
        val wx = -106.8686 + k * (px - rz * py + ry * pz); val wy = 52.2978 + k * (rz * px + py - rx * pz); val wz = -103.7239 + k * (-ry * px + rx * py + pz)
        val wa = 6378137.0; val wf = 1 / 298.257223563; val we2 = 2 * wf - wf * wf
        val q = Math.sqrt(wx * wx + wy * wy); var la = Math.atan2(wz, q * (1 - we2))
        repeat(5) { val v = wa / Math.sqrt(1 - we2 * Math.sin(la) * Math.sin(la)); la = Math.atan2(wz + we2 * v * Math.sin(la), q) }
        return LL(Math.toDegrees(la), Math.toDegrees(Math.atan2(wy, wx)))
    }
}
