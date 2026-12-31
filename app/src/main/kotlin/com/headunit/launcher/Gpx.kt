package com.headunit.launcher

import android.content.Context
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONArray
import org.json.JSONObject
import org.xmlpull.v1.XmlPullParser
import java.io.File

/** A GPX track you imported (GitHub #153): [len] in metres, [at] when it was imported. */
class GpxTrack(val id: String, val name: String, val len: Double, val at: Long, val pts: List<LL>, val group: String = "", val start: LL? = null,
               /** The file's waypoints: the stops on the way (original #710). */
               val stops: List<Place> = emptyList())

/**
 * GPX tracks (GitHub #153): imported from a .gpx file (Komoot, Strava, Garmin, a track you recorded…), kept in files/gpx, shown on
 * the map and driven with turn-by-turn directions. Kept small for slow head units: points closer than 15 m together are merged and a
 * track is capped at 4000 points (plenty to draw it; the route only needs a couple of dozen of them).
 */
object GpxStore {
    /** The tracks, newest first, without their points (those are read when one is shown or driven). */
    var tracks by mutableStateOf<List<GpxTrack>>(emptyList())
        private set
    private var loaded = false

    private fun dir(c: Context) = File(c.filesDir, "gpx").apply { mkdirs() }

    /** Reads the list (once; on a background thread). */
    fun load(c: Context) {
        if (loaded) return
        loaded = true
        Thread {
            val list = readAll(c)
            android.os.Handler(android.os.Looper.getMainLooper()).post { tracks = list }
        }.start()
    }

    /** Reads the list again (after a backup brought tracks back). */
    fun reload(c: Context) {
        val list = readAll(c)
        loaded = true
        android.os.Handler(android.os.Looper.getMainLooper()).post { tracks = list }
    }

    /** The list, read now if it hasn't been yet (for the search, which runs off the main thread). */
    fun tracksNow(c: Context): List<GpxTrack> {
        if (loaded) return tracks
        loaded = true
        val list = readAll(c)
        android.os.Handler(android.os.Looper.getMainLooper()).post { tracks = list }
        return list
    }

    private fun readAll(c: Context): List<GpxTrack> = try {
        (dir(c).listFiles { f -> f.name.endsWith(".json") } ?: emptyArray()).mapNotNull { f ->
            try {
                val o = JSONObject(f.readText())
                // where it starts (the first point), for the search's distance
                val a = o.optJSONArray("pts")
                val st = if (a != null && a.length() >= 2) LL(a.getDouble(0), a.getDouble(1)) else null
                GpxTrack(f.nameWithoutExtension, o.optString("name"), o.optDouble("len", 0.0), o.optLong("at", 0L), emptyList(), o.optString("group"), st, stopsOf(o))
            } catch (e: Exception) { null }
        }.sortedByDescending { it.at }
    } catch (e: Exception) { emptyList() }

    /** The groups in use, A to Z (GitHub #162). */
    fun groups(): List<String> = tracks.map { it.group }.filter { it.isNotBlank() }.distinct().sortedBy { it.lowercase() }

    /** Files a track in a group ("" for none). */
    fun setGroup(c: Context, id: String, group: String) {
        val g = group.trim().take(MAX_LABEL)
        try {
            val f = File(dir(c), "$id.json")
            val o = JSONObject(f.readText()).put("group", g)
            f.writeText(o.toString())
        } catch (e: Exception) { return }
        tracks = tracks.map { if (it.id == id) GpxTrack(it.id, it.name, it.len, it.at, emptyList(), g, it.start, it.stops) else it }
    }

    /** Renames a group: every track in it moves to the new name. */
    fun renameGroup(c: Context, from: String, to: String) {
        val t = to.trim().take(MAX_LABEL)
        if (t.isBlank() || t == from) return
        for (tr in tracks.filter { it.group == from }) setGroup(c, tr.id, t)
    }

    /** The track with its points, or null if it can't be read. (Call off the main thread.) */
    fun read(c: Context, id: String): GpxTrack? = try {
        val o = JSONObject(File(dir(c), "$id.json").readText())
        val a = o.getJSONArray("pts")
        val pts = ArrayList<LL>(a.length() / 2)
        var i = 0
        while (i + 1 < a.length()) { pts += LL(a.getDouble(i), a.getDouble(i + 1)); i += 2 }
        GpxTrack(id, o.optString("name"), o.optDouble("len", 0.0), o.optLong("at", 0L), pts, o.optString("group"), pts.firstOrNull(), stopsOf(o))
    } catch (e: Exception) { null }

    fun delete(c: Context, id: String) {
        try { File(dir(c), "$id.json").delete() } catch (e: Exception) { }
        tracks = tracks.filter { it.id != id }
    }

    /** Imports the picked file. Null when it worked, or why it didn't. (Call off the main thread.) */
    fun import(c: Context, uri: Uri): String? = add(c, uri).why

    /** An import: the track's [id], or [why] there is none. */
    class Added(val id: String?, val why: String?)

    /** Imports the file [uri]. [once]: a track of the same name and length that's already here is given instead of a second one. (Call off the main thread.) */
    fun add(c: Context, uri: Uri, once: Boolean = false): Added {
        val (name, raw, marks) = try { c.contentResolver.openInputStream(uri)?.use { parse(it) } ?: return Added(null, L.t("Couldn't open that file")) }
            catch (e: Exception) { return Added(null, L.t("That isn't a GPX file")) }
        if (raw.size < 2) return Added(null, L.t("That file has no track in it"))
        // merge points closer than 15 m, then cap the count
        val thin = ArrayList<LL>()
        for (p in raw) { val last = thin.lastOrNull(); if (last == null || Geo.dist(last, p) >= 15.0) thin += p }
        if (raw.last() !== thin.last()) thin += raw.last()
        val pts = if (thin.size <= 4000) thin else { val step = thin.size / 4000.0; (0 until 4000).map { thin[(it * step).toInt()] } + thin.last() }
        var len = 0.0
        for (i in 1 until pts.size) len += Geo.dist(pts[i - 1], pts[i])
        val fileName = try {
            c.contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cur ->
                if (cur.moveToFirst()) cur.getString(0) else null
            }
        } catch (e: Exception) { null }
        val title = name.ifBlank { fileName?.substringBeforeLast('.') ?: "" }.ifBlank { "Track" }.take(60)
        if (once) (readAll(c).firstOrNull { it.name == title && Math.abs(it.len - len) < 1.0 })?.let { return Added(it.id, null) }
        val id = System.currentTimeMillis().toString()
        val arr = JSONArray()
        for (p in pts) { arr.put(Math.round(p.lat * 1e6) / 1e6); arr.put(Math.round(p.lon * 1e6) / 1e6) }
        val o = JSONObject().put("name", title).put("len", len).put("at", System.currentTimeMillis()).put("pts", arr)
        val stops = marks.take(MAX_STOPS)
        if (stops.isNotEmpty()) o.put("wpts", JSONArray().also { a -> for (s in stops) a.put(JSONObject().put("la", s.pos.lat).put("lo", s.pos.lon).put("n", s.name)) })
        return try {
            File(dir(c), "$id.json").writeText(o.toString())
            val t = GpxTrack(id, title, len, System.currentTimeMillis(), emptyList(), "", pts.first(), stops)
            android.os.Handler(android.os.Looper.getMainLooper()).post { tracks = listOf(t) + tracks.filter { it.id != id } }
            Added(id, null)
        } catch (e: Exception) { Added(null, "Couldn't save the track") }
    }

    /**
     * The track's name and points: the track points (trkpt) of every segment, or failing those a route's points (rtept), or
     * failing those its waypoints (wpt) in order. And the waypoints with their names, whatever the points came from.
     */
    private fun parse(input: java.io.InputStream): Triple<String, List<LL>, List<Place>> {
        val p = android.util.Xml.newPullParser()
        p.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
        p.setInput(input, null)
        val trk = ArrayList<LL>(); val rte = ArrayList<LL>(); val wpt = ArrayList<LL>(); val names = HashMap<Int, String>()
        var name = ""
        var inTrkOrRte = 0
        var inWpt = false
        var ev = p.eventType
        var read = 0
        while (ev != XmlPullParser.END_DOCUMENT) {
            if (ev == XmlPullParser.START_TAG) {
                val tag = p.name.substringAfter(':')
                when (tag) {
                    "trk", "rte" -> inTrkOrRte++
                    "trkpt", "rtept", "wpt" -> {
                        if (tag == "wpt") inWpt = true
                        val la = p.getAttributeValue(null, "lat")?.toDoubleOrNull(); val lo = p.getAttributeValue(null, "lon")?.toDoubleOrNull()
                        if (la != null && lo != null && la in -90.0..90.0 && lo in -180.0..180.0) {
                            when (tag) { "trkpt" -> trk += LL(la, lo); "rtept" -> rte += LL(la, lo); else -> wpt += LL(la, lo) }
                            // (a guard against enormous files on a head unit with little memory)
                            if (++read > 400_000) break
                        }
                    }
                    "name" -> if (inWpt) { try { names[wpt.size - 1] = p.nextText().trim().take(60) } catch (e: Exception) { } }
                        else if (name.isBlank() && !inWpt && (inTrkOrRte > 0 || p.depth <= 3)) name = try { p.nextText().trim() } catch (e: Exception) { "" }
                }
            } else if (ev == XmlPullParser.END_TAG) {
                val tag = p.name.substringAfter(':')
                if (tag == "trk" || tag == "rte") inTrkOrRte--
                if (tag == "wpt") inWpt = false
            }
            ev = p.next()
        }
        return Triple(name, if (trk.size >= 2) trk else if (rte.size >= 2) rte else wpt,
            wpt.mapIndexed { i, q -> Place(names[i].orEmpty().ifBlank { Lang.t("Wegpunkt ", "Waypoint ") + (i + 1) }, "", q) })
    }

    private const val MAX_STOPS = 60
    /** The most stops one drive takes (TomTom allows 150 points in all, the track's own among them). */
    const val DRIVE_STOPS = 25

    private fun stopsOf(o: JSONObject): List<Place> {
        val a = o.optJSONArray("wpts") ?: return emptyList()
        return (0 until a.length()).mapNotNull { i -> a.optJSONObject(i)?.let { Place(it.optString("n"), "", LL(it.optDouble("la"), it.optDouble("lo"))) } }
    }

    /** How far along [pts] each place is that lies by it (within 400 m), in order; the ones at its very start and end are left out. */
    fun along(pts: List<LL>, places: List<Place>): List<Pair<Place, Double>> {
        if (pts.size < 2) return emptyList()
        val cum = DoubleArray(pts.size); for (i in 1 until pts.size) cum[i] = cum[i - 1] + Geo.dist(pts[i - 1], pts[i])
        return places.mapNotNull { p ->
            val k = 111_320.0 * Math.cos(Math.toRadians(p.pos.lat)); var bd = Double.MAX_VALUE; var bo = 0.0
            for (i in 0 until pts.size - 1) {
                val ax = (pts[i].lon - p.pos.lon) * k; val ay = (pts[i].lat - p.pos.lat) * 110_540.0
                val dx = (pts[i + 1].lon - pts[i].lon) * k; val dy = (pts[i + 1].lat - pts[i].lat) * 110_540.0
                val l2 = dx * dx + dy * dy
                val t = if (l2 > 0.0) (-(ax * dx + ay * dy) / l2).coerceIn(0.0, 1.0) else 0.0
                val d = Math.hypot(ax + dx * t, ay + dy * t)
                if (d < bd) { bd = d; bo = cum[i] + (cum[i + 1] - cum[i]) * t }
            }
            if (bd <= 400.0 && bo > 100.0 && bo < cum.last() - 100.0) p to bo else null
        }.sortedBy { it.second }
    }

    /** Where [p] comes along [line]: the index of its nearest point, from [from] on. */
    fun along(line: List<LL>, p: LL, from: Int = 0): Int {
        var best = from.coerceIn(0, maxOf(0, line.size - 1)); var bd = Double.MAX_VALUE
        for (i in best until line.size) { val d = Geo.dist(line[i], p); if (d < bd) { bd = d; best = i } }
        return best
    }

    /**
     * The points still to go through on a track being driven, with your own stops among them where each comes along the track
     * [line] (#845: they all used to go first, so a stop halfway along sent you there and then back to the start). The stops keep
     * their order. [from]: how far along the track you are. A stop well off the track and nearer than its start, while you're
     * still on the way to the start, comes before it.
     */
    fun withStops(line: List<LL>, stops: List<LL>, track: List<LL>, here: LL?, from: Int = 0): List<LL> {
        if (stops.isEmpty() || line.isEmpty()) return stops + track
        val out = ArrayList<LL>(stops.size + track.size)
        val toStart = here != null && from == 0 && track.firstOrNull() == line.first()
        var at = from
        var k = 0
        val where = stops.map { s ->
            val i = along(line, s, at)
            if (toStart && Geo.dist(line[i], s) > 1000.0 && Geo.dist(here!!, s) < Geo.dist(here, line.first())) -1 else i.also { at = it }
        }
        var t = from
        for (p in track) {
            t = along(line, p, t)
            while (k < stops.size && where[k] <= t) out += stops[k++]
            out += p
        }
        while (k < stops.size) out += stops[k++]
        return out
    }

    /**
     * Where a planned route leaves the track (#845): points of [line], by index, in the stretches over 200 m long that run more than 60 m
     * from [route]. One for each 2 km of such a stretch, the middle of its share. Going through them too brings the route back onto it.
     */
    fun strays(line: List<LL>, route: List<LL>): List<Int> {
        if (line.size < 3 || route.size < 2) return emptyList()
        val ky = 110_574.0; val kx = maxOf(1000.0, Math.cos(Math.toRadians(line[0].lat)) * 111_320.0)
        val cell = 100.0
        fun key(x: Int, y: Int) = x.toLong() * 4_000_037L + y
        // (the route as points at most 40 m apart, by square of 100 m)
        val grid = HashMap<Long, ArrayList<DoubleArray>>()
        for (i in 1 until route.size) {
            val ax = route[i - 1].lon * kx; val ay = route[i - 1].lat * ky; val bx = route[i].lon * kx; val by = route[i].lat * ky
            val n = Math.ceil(Math.hypot(bx - ax, by - ay) / 40.0).toInt().coerceIn(1, 5000)
            for (k in (if (i == 1) 0 else 1)..n) {
                val x = ax + (bx - ax) * k / n; val y = ay + (by - ay) * k / n
                grid.getOrPut(key(Math.floor(x / cell).toInt(), Math.floor(y / cell).toInt())) { ArrayList(4) } += doubleArrayOf(x, y)
            }
        }
        fun near(p: LL): Boolean {
            val x = p.lon * kx; val y = p.lat * ky; val cx = Math.floor(x / cell).toInt(); val cy = Math.floor(y / cell).toInt()
            for (i in -1..1) for (j in -1..1) grid[key(cx + i, cy + j)]?.let { l -> for (q in l) if (Math.hypot(q[0] - x, q[1] - y) < 60.0) return true }
            return false
        }
        val out = ArrayList<Int>()
        var i = 1
        while (i < line.size - 1) {
            if (near(line[i])) { i++; continue }
            var e = i
            while (e + 1 < line.size - 1 && !near(line[e + 1])) e++
            var len = 0.0
            for (k in i..e + 1) len += Geo.dist(line[k - 1], line[k])
            if (len > 200.0) {
                val n = 1 + (len / 2000.0).toInt()
                var run = 0.0; var part = 0
                for (k in i..e) {
                    run += Geo.dist(line[k - 1], line[k])
                    if (part < n && run >= len * (part + 0.5) / n) { out += k; while (part < n && run >= len * (part + 0.5) / n) part++ }
                }
                if (part == 0) out += e
            }
            i = e + 1
        }
        return out
    }

    /** [vias] (points of [line], in order) with its points [more] (by index) among them, in the order you come to them. */
    fun withMore(line: List<LL>, vias: List<LL>, more: List<Int>): List<LL> {
        val add = more.toHashSet(); val out = ArrayList<LL>(vias.size + more.size)
        var k = 0
        for (i in line.indices) {
            val own = k < vias.size && line[i] == vias[k]
            if (own) k++
            if (own || i in add) out += line[i]
        }
        return out
    }

    /**
     * Points along the track for the route to go through (silently: no "stop reached"), from where it starts: one every so often,
     * at most [max] (Mapbox takes 25 points in all), never closer than 1 km, and not the very start or end.
     */
    fun viaPoints(pts: List<LL>, max: Int = 18): List<LL> {
        if (pts.size < 3) return emptyList()
        var len = 0.0
        for (i in 1 until pts.size) len += Geo.dist(pts[i - 1], pts[i])
        val gap = maxOf(1000.0, len / (max + 1))
        val out = ArrayList<LL>()
        var acc = 0.0
        for (i in 1 until pts.size - 1) {
            acc += Geo.dist(pts[i - 1], pts[i])
            if (acc >= gap && len - (out.size + 1) * gap > gap * 0.5) { out += pts[i]; acc = 0.0; if (out.size >= max) break }
        }
        return out
    }
}
