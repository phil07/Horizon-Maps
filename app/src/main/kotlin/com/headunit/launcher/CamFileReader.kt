package com.headunit.launcher

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.zip.ZipInputStream
import kotlin.math.abs

/**
 * Reads the speed camera files other navigators use: TomTom (.ov2), iGO (speedcam.txt), Garmin and the like (.csv, .asc), GPX, KML, and any of them in a ZIP
 * (or KMZ). Only the places are taken, never the pictures or sounds. What kind of camera it is and its limit come from the file, or from the names in it
 * and the file's own name ("Radar_fijo_80.csv"). No Android in here, so it's unit tested.
 */
internal object CamFileReader {
    const val FIXED = 1; const val RED = 2; const val SECTION = 3; const val MOBILE = 4
    /** The most cameras taken from one file: a list of the whole world has about 150,000. */
    const val MAX = 400_000
    private const val MAX_BYTES = 40_000_000
    private const val MAX_ALL = 160_000_000L

    /** [dir]: the way the traffic it checks is going, -1 when not known; [both]: the other way too. [kmh]: 0 when not known. */
    class Cam(val lat: Double, val lon: Double, val kind: Int, val kmh: Int, val dir: Int = -1, val both: Boolean = true)

    /** Everything in [data], a file called [name]. [near]: about where you are, to tell which of two numbers is the latitude where the file doesn't say. */
    fun read(name: String, data: InputStream, near: LL? = null): List<Cam> {
        val out = ArrayList<Cam>(); val left = longArrayOf(MAX_ALL)
        file(name, bytes(data, left), near, out, left, 0)
        return tidy(out)
    }

    private fun bytes(s: InputStream, left: LongArray): ByteArray {
        val o = ByteArrayOutputStream(); val b = ByteArray(32_768)
        while (true) { val n = s.read(b); if (n < 0) break; o.write(b, 0, n); left[0] -= n.toLong(); if (o.size() > MAX_BYTES || left[0] < 0) throw java.io.IOException("too big") }
        return o.toByteArray()
    }

    private fun file(path: String, b: ByteArray, near: LL?, out: ArrayList<Cam>, left: LongArray, depth: Int) {
        if (b.size > 3 && b[0] == 'P'.code.toByte() && b[1] == 'K'.code.toByte() && b[2].toInt() == 3) {
            if (depth > 2) return
            ZipInputStream(ByteArrayInputStream(b)).use { z ->
                while (out.size < MAX) {
                    val e = z.nextEntry ?: break
                    val n = e.name.substringAfterLast('/').lowercase()
                    // (pictures, sounds and the rest are passed over)
                    if (!e.isDirectory && !n.startsWith(".") && !n.startsWith("._") && n.substringAfterLast('.', "") in READ) file(e.name, bytes(z, left), near, out, left, depth + 1)
                }
            }
            return
        }
        val base = path.replace('\\', '/')
        val title = base.substringBeforeLast('.').split('/').takeLast(2).joinToString(" ")
        val ext = base.substringAfterLast('.', "").lowercase()
        if (ext == "ov2") { ov2(b, title, out); return }
        val head = String(b, 0, minOf(b.size, 2000), Charsets.ISO_8859_1).lowercase()
        when {
            "<gpx" in head || "<wpt" in head -> gpx(text(b), title, out)
            "<kml" in head || "<placemark" in head -> kml(text(b), title, out)
            // (no name for its kind, as shared by a messenger: a TomTom file starts with a record's length)
            ext !in TEXT && b.any { it.toInt() == 0 } -> ov2(b, title, out)
            else -> table(text(b), title, near, out)
        }
    }
    private val TEXT = setOf("txt", "csv", "asc")
    private val READ = TEXT + setOf("ov2", "gpx", "kml", "kmz", "zip")

    private fun text(b: ByteArray): String { val s = String(b, Charsets.UTF_8); return (if ('\uFFFD' in s) String(b, Charsets.ISO_8859_1) else s).removePrefix("\uFEFF") }
    private fun ok(la: Double, lo: Double) = abs(la) <= 90.0 && abs(lo) <= 180.0 && (la != 0.0 || lo != 0.0)

    // ---- what the words say ----

    private fun plain(s: String) = java.text.Normalizer.normalize(s.lowercase(), java.text.Normalizer.Form.NFD).replace(Regex("\\p{M}+"), "").replace('_', ' ').replace('-', ' ')
    private val RED_W = Regex("semaf|red ?light|redlight|ampel|rotlicht|feu(x)? rouge|foto ?rojo|luz roja|stoplicht|roodlicht|traffic ?light")
    private val SECTION_W = Regex("tramo|section|abschnitt|average|\\bavg|tutor|traject|troncon|odcink|media velocidad|velocidad media")
    private val MOBILE_W = Regex("movil|mobil|camufl|ocult|laser|hidden|flitsen|tragbar|portable|handheld|hand held")
    private val FIXED_W = Regex("fijo|fixed|fixe|\\bfix\\b|fest|starr|fisso|static|stationar|tunel|tunnel|galleria")
    /** The kind of camera [s] speaks of, 0 when it doesn't say. */
    fun kindOf(s: String): Int { val t = plain(s); return if (RED_W.containsMatchIn(t)) RED else if (SECTION_W.containsMatchIn(t)) SECTION else if (MOBILE_W.containsMatchIn(t)) MOBILE else if (FIXED_W.containsMatchIn(t)) FIXED else 0 }

    private val AT = Regex("@\\s*(\\d{2,3})(?!\\d)"); private val UNIT = Regex("(?<!\\d)(\\d{2,3})\\s*(km/?h|kph|kmh|mph)", RegexOption.IGNORE_CASE); private val END = Regex("(?<![\\dA-Za-z])(\\d{2,3})\\s*$")
    /** The limit in km/h in [s], 0 when there is none. [file]: a file's name, where a round number at its end is one too ("Radar fijo 80"); in a camera's own name it may be a road's or a kilometre. */
    fun limitOf(s: String, file: Boolean = false): Int {
        val mph = s.contains("mph", true)
        val t = s.replace('_', ' ').replace('-', ' ')
        val n = (AT.find(s) ?: UNIT.find(t) ?: if (file) END.find(t)?.takeIf { it.groupValues[1].toInt() % 10 == 0 } else null)?.groupValues?.get(1)?.toInt() ?: return 0
        return if (n !in 10..160) 0 else if (mph) Math.round(n * 1.609344).toInt() else n
    }

    /** One camera by its words: its own name counts before the file's. */
    private class Words(val title: String) {
        val kind = kindOf(title); val kmh = limitOf(title, true)
        fun cam(la: Double, lo: Double, words: String) = Cam(la, lo, kindOf(words).takeIf { it != 0 } ?: kind.takeIf { it != 0 } ?: FIXED, limitOf(words).takeIf { it != 0 } ?: kmh)
    }

    // ---- the kinds of file ----

    private fun ov2(b: ByteArray, title: String, out: ArrayList<Cam>) {
        val w = Words(title); val q = ByteBuffer.wrap(b).order(ByteOrder.LITTLE_ENDIAN); var at = 0
        while (at + 13 <= b.size && out.size < MAX) {
            val type = b[at].toInt()
            if (type == 1) { at += 21; continue }
            val len = q.getInt(at + 1)
            if (type !in 0..3 || len < 13 || len > b.size - at) { if (at == 0) throw java.io.IOException("not a TomTom file"); return }
            if (type != 0) {
                val lo = q.getInt(at + 5) / 1e5; val la = q.getInt(at + 9) / 1e5
                if (ok(la, lo)) out += w.cam(la, lo, text(b.copyOfRange(at + 13, at + len)).replace('\u0000', ' ').trim())
            }
            at += len
        }
    }

    private val WPT = Regex("<wpt\\b([^>]*?)(/>|>(.*?)</wpt>)", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
    private val LAT = Regex("\\blat\\s*=\\s*[\"']([^\"']+)"); private val LON = Regex("\\blon\\s*=\\s*[\"']([^\"']+)")
    private val WORDS = Regex("<(?:\\w+:)?(name|cmt|desc|description|type|sym)\\b[^>]*>(.*?)</", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
    private fun words(s: String) = WORDS.findAll(s).joinToString(" ") { it.groupValues[2].replace("<![CDATA[", "").replace("]]>", "") }.replace(Regex("<[^>]*>"), " ").trim()

    private fun gpx(s: String, title: String, out: ArrayList<Cam>) {
        val w = Words(title)
        for (m in WPT.findAll(s)) {
            if (out.size >= MAX) return
            val la = LAT.find(m.groupValues[1])?.groupValues?.get(1)?.trim()?.toDoubleOrNull() ?: continue; val lo = LON.find(m.groupValues[1])?.groupValues?.get(1)?.trim()?.toDoubleOrNull() ?: continue
            if (ok(la, lo)) out += w.cam(la, lo, words(m.groupValues[3]))
        }
    }

    private val MARK = Regex("<Folder\\b[^>]*>\\s*<name>(.*?)</name>|<Placemark\\b[^>]*>(.*?)</Placemark>", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
    private val POINT = Regex("<Point\\b[^>]*>.*?<coordinates>\\s*(-?[\\d.]+)\\s*,\\s*(-?[\\d.]+)", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
    private fun kml(s: String, title: String, out: ArrayList<Cam>) {
        var w = Words(title)
        for (m in MARK.findAll(s)) {
            if (out.size >= MAX) return
            if (m.groupValues[2].isEmpty()) { w = Words(title + " " + m.groupValues[1]); continue }
            val c = POINT.find(m.groupValues[2]) ?: continue
            val lo = c.groupValues[1].toDoubleOrNull() ?: continue; val la = c.groupValues[2].toDoubleOrNull() ?: continue
            if (ok(la, lo)) out += w.cam(la, lo, words(m.groupValues[2]))
        }
    }

    private fun cells(l: String, sep: Char): List<String> {
        if ('"' !in l) return l.split(sep).map { it.trim() }
        val out = ArrayList<String>(); val b = StringBuilder(); var q = false
        for (c in l) if (c == '"') q = !q else if (c == sep && !q) { out += b.toString().trim(); b.clear() } else b.append(c)
        out += b.toString().trim(); return out
    }

    /** iGO's kinds; 0 for one that is no camera (a level crossing, a school, a toll booth). Above 31 only the last five bits count, with an order of their own. */
    internal fun igoKind(t: Int): Int = if (t >= 32) when (t % 32) { 0 -> FIXED; 1 -> MOBILE; 2, 4 -> RED; 3 -> SECTION; else -> 0 }
        else when (t) { 0, 1 -> FIXED; 2, 3, 11 -> RED; 4 -> SECTION; 5, 7 -> MOBILE; else -> 0 }

    private fun table(s: String, title: String, near: LL?, out: ArrayList<Cam>) {
        val lines = s.lineSequence().map { it.trim() }.filter { it.isNotEmpty() && !it.startsWith("//") && !it.startsWith("#") && !it.startsWith(";") }.toList()
        val first = lines.firstOrNull() ?: return
        val sep = charArrayOf('\t', ';', '|', ',').firstOrNull { c -> lines.take(5).all { l -> l.count { it == c } >= 1 } } ?: return
        fun num(x: String) = (if (sep == ',') x else x.replace(',', '.')).toDoubleOrNull()
        val h = cells(first, sep).map { plain(it).trim() }
        val headed = h.none { num(it) != null }
        fun col(vararg n: String) = if (headed) h.indexOfFirst { it in n } else -1
        val type = col("type", "tipo"); val x = col("x", "lon", "long", "lng", "longitude", "longitud", "longitudine"); val y = col("y", "lat", "latitude", "latitud", "latitudine")
        val rows = (if (headed) lines.drop(1) else lines).asSequence().map { cells(it, sep) }
        // iGO: X,Y,TYPE,SPEED,DIRTYPE,DIRECTION, with or without that line on top
        val sample = rows.take(20).toList()
        val bare = !headed && sample.isNotEmpty() && sample.all { r -> r.size >= 6 && r.take(6).withIndex().all { (i, v) -> num(v) != null || (i > 2 && v.isEmpty()) } && r[2].toIntOrNull() != null }
        if (bare || (headed && type >= 0 && x >= 0 && y >= 0 && (h.contains("dirtype") || h.contains("speed")))) {
            val o = if (bare) 0 else x; val t = if (bare) 2 else type
            val sp = if (bare) 3 else col("speed", "velocidad"); val dt = if (bare) 4 else col("dirtype"); val di = if (bare) 5 else col("direction")
            // (with a number in front the file may be Navitel's, which gives the way the camera looks instead of the way the car goes: then both ways are watched)
            val sure = !h.contains("idx"); val mph = title.contains("mph", true)
            for (r in rows) {
                if (out.size >= MAX) return
                val lo = r.getOrNull(o)?.let { num(it) } ?: continue; val la = r.getOrNull(if (bare) 1 else y)?.let { num(it) } ?: continue
                val k = igoKind(r.getOrNull(t)?.toIntOrNull() ?: 1); if (k == 0 || !ok(la, lo)) continue
                val v = (r.getOrNull(sp)?.let { num(it) } ?: 0.0).let { if (mph) it * 1.609344 else it }
                val ways = r.getOrNull(dt)?.toIntOrNull() ?: 0; val d = r.getOrNull(di)?.let { num(it) }?.toInt()?.takeIf { it in 0..360 && ways != 0 }?.rem(360) ?: -1
                out += Cam(la, lo, k, if (v in 10.0..160.0) Math.round(v).toInt() else 0, d, d < 0 || ways == 2 || !sure)
            }
            return
        }
        // longitude, latitude, name... (Garmin's order), or as the top line says, or whichever way round fits
        var a = 0; var b = 1
        if (x >= 0 && y >= 0) { a = x; b = y }
        else {
            val two = sample.mapNotNull { r -> val p = num(r.getOrElse(0) { "" }); val q = num(r.getOrElse(1) { "" }); if (p == null || q == null) null else p to q }
            if (two.isEmpty()) return
            if (two.any { abs(it.second) > 90.0 }) { a = 1; b = 0 }
            else if (near != null && two.none { abs(it.first) > 90.0 }) { val (p, q) = two[two.size / 2]; if (Geo.dist(near, LL(p, q)) < 0.6 * Geo.dist(near, LL(q, p))) { a = 1; b = 0 } }
        }
        val w = Words(title); val sp = col("speed", "velocidad", "limit", "maxspeed", "vmax")
        for (r in rows) {
            if (out.size >= MAX) return
            val lo = r.getOrNull(a)?.let { num(it) } ?: continue; val la = r.getOrNull(b)?.let { num(it) } ?: continue
            if (!ok(la, lo)) continue
            val c = w.cam(la, lo, r.filterIndexed { i, _ -> i != a && i != b }.joinToString(" "))
            val v = r.getOrNull(sp)?.let { num(it) }?.toInt() ?: 0
            out += if (v in 10..160) Cam(la, lo, c.kind, v) else c
        }
    }

    /** From south to north, with a camera that's in it twice (the same place, kind and way, from two files of a ZIP) only once: the one whose limit is known. */
    internal fun tidy(l: List<Cam>): List<Cam> {
        val by = LinkedHashMap<Long, Cam>(l.size * 2)
        for (c in l) {
            val k = ((Math.round(c.lat * 1e4) + 900_000L) * 3_600_001L + Math.round(c.lon * 1e4) + 1_800_000L) * 50L + c.kind * 9 + (if (c.dir < 0) 8 else (c.dir + 22) / 45 % 8)
            val o = by[k]; if (o == null || (o.kmh == 0 && c.kmh > 0)) by[k] = c
        }
        return by.values.sortedBy { it.lat }
    }
}
