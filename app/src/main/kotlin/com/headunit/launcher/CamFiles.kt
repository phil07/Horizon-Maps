package com.headunit.launcher

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import java.io.File
import java.nio.ByteBuffer
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream
import kotlin.math.cos

/**
 * The speed camera files you've loaded (Settings › Alerts › Speed camera files, read by [CamFileReader]): each kept small in the app's own folder, on this
 * device only and never sent anywhere. They warn like your own cameras ([MyCams]), and share their switch.
 */
internal object CamFiles {
    class Entry(val id: Long, val name: String, val count: Int, val on: Boolean)
    /** What's in one or more files, from south to north, places in 1/100000 degree. [what]: the kind, plus 8 when it watches both ways. */
    class Cams(val lat: IntArray, val lon: IntArray, val dir: ShortArray, val what: ByteArray, val kmh: ByteArray)

    var entries: List<Entry> by mutableStateOf(emptyList())
        private set
    @Volatile private var all: Cams? = null
    @Volatile private var loaded = false
    /** Goes up with every change, so what was worked out from the list is worked out again. */
    @Volatile var version = 0
        private set
    val any: Boolean get() = (all?.lat?.size ?: 0) > 0

    private fun dir(c: Context) = File(c.filesDir, "camfiles").apply { mkdirs() }
    private fun main(f: () -> Unit) { android.os.Handler(android.os.Looper.getMainLooper()).post { f() } }

    /** Reads what is kept (blocking, as everything that changes it: off the main thread). */
    @Synchronized fun load(c: Context) { if (!loaded) { loaded = true; use(c, index(c)) } }

    private fun index(c: Context): List<Entry> = try {
        val a = JSONArray(File(dir(c), "list.json").readText())
        (0 until a.length()).map { a.getJSONObject(it).let { o -> Entry(o.getLong("id"), o.getString("name"), o.getInt("n"), o.optBoolean("on", true)) } }.filter { File(dir(c), "${it.id}.gz").exists() }
    } catch (e: Exception) { emptyList() }

    private fun keep(c: Context, l: List<Entry>) {
        val a = JSONArray(); for (e in l) a.put(JSONObject().put("id", e.id).put("name", e.name).put("n", e.count).put("on", e.on))
        val part = File(dir(c), "list.part"); part.writeText(a.toString())
        if (!part.renameTo(File(dir(c), "list.json"))) throw java.io.IOException("not saved")
        use(c, l)
    }

    private fun use(c: Context, l: List<Entry>) {
        all = join(l.filter { it.on }.mapNotNull { e -> try { unpack(File(dir(c), "${e.id}.gz").readBytes()) } catch (x: Exception) { null } }); version++
        main { entries = l }
    }

    /** Takes in a file called [name]; one of the same name takes the old one's place. How many cameras are in it. Throws when it can't be read or has none. */
    fun add(c: Context, name: String, data: java.io.InputStream, near: LL?): Int {
        val got = CamFileReader.read(name, data, near)
        if (got.isEmpty()) throw java.io.IOException("empty")
        synchronized(this) {
            load(c)
            val old = index(c); val id = maxOf(System.currentTimeMillis(), (old.maxOfOrNull { it.id } ?: 0L) + 1)
            File(dir(c), "$id.gz").writeBytes(pack(got))
            val gone = old.filter { it.name == name }
            keep(c, old - gone.toSet() + Entry(id, name, got.size, true))
            for (g in gone) File(dir(c), "${g.id}.gz").delete()
        }
        return got.size
    }
    @Synchronized fun remove(c: Context, id: Long) { keep(c, index(c).filter { it.id != id }); File(dir(c), "$id.gz").delete() }
    @Synchronized fun turn(c: Context, id: Long, on: Boolean) = keep(c, index(c).map { if (it.id == id) Entry(it.id, it.name, it.count, on) else it })

    // ---- the small file ----

    internal fun pack(l: List<CamFileReader.Cam>): ByteArray {
        val o = ByteArrayOutputStream()
        DataOutputStream(GZIPOutputStream(o)).use { d ->
            d.writeInt(1); d.writeInt(l.size)
            for (c in l) { d.writeInt(Math.round(c.lat * 1e5).toInt()); d.writeInt(Math.round(c.lon * 1e5).toInt()); d.writeShort(c.dir); d.writeByte(c.kind + (if (c.both) 8 else 0)); d.writeByte(c.kmh) }
        }
        return o.toByteArray()
    }
    internal fun unpack(gz: ByteArray): Cams {
        val h = ByteBuffer.wrap(GZIPInputStream(gz.inputStream()).use { it.readBytes() })
        if (h.int != 1) throw java.io.IOException("not one of ours")
        val n = h.int; if (n < 0 || h.remaining() != n * 12) throw java.io.IOException("cut short")
        val c = Cams(IntArray(n), IntArray(n), ShortArray(n), ByteArray(n), ByteArray(n))
        for (i in 0 until n) { c.lat[i] = h.int; c.lon[i] = h.int; c.dir[i] = h.short; c.what[i] = h.get(); c.kmh[i] = h.get() }
        return c
    }
    internal fun join(l: List<Cams>): Cams? {
        if (l.size < 2) return l.firstOrNull()
        val n = l.sumOf { it.lat.size }; val out = Cams(IntArray(n), IntArray(n), ShortArray(n), ByteArray(n), ByteArray(n)); val at = IntArray(l.size)
        for (k in 0 until n) {
            var b = -1; for (j in l.indices) if (at[j] < l[j].lat.size && (b < 0 || l[j].lat[at[j]] < l[b].lat[at[b]])) b = j
            val c = l[b]; val i = at[b]++
            out.lat[k] = c.lat[i]; out.lon[k] = c.lon[i]; out.dir[k] = c.dir[i]; out.what[k] = c.what[i]; out.kmh[k] = c.kmh[i]
        }
        return out
    }

    // ---- asking for them ----

    private fun item(c: Cams, i: Int): MyCams.Item {
        val d = c.dir[i].toDouble(); val both = d < 0 || c.what[i].toInt() and 8 != 0
        // (below nought, so none is ever taken for one of your own, whose id is the time it was made)
        return MyCams.Item(-((c.lat[i] + 9_000_000L) * 36_000_001L + c.lon[i] + 18_000_000L) * 16 - (if (d < 0) 8 else (d.toInt() + 22) / 45 % 8), false, listOf(LL(c.lat[i] / 1e5, c.lon[i] / 1e5)), d,
            if (both) MyCams.BOTH else MyCams.MINE, (c.kmh[i].toInt() and 0xFF).toDouble(), kind = c.what[i].toInt() and 7)
    }
    private inline fun each(c: Cams, s: Double, n: Double, f: (Int) -> Unit) {
        val from = Math.floor(s * 1e5).toInt(); val to = Math.ceil(n * 1e5).toInt()
        var a = 0; var b = c.lat.size
        while (a < b) { val m = (a + b) ushr 1; if (c.lat[m] < from) a = m + 1 else b = m }
        while (a < c.lat.size && c.lat[a] <= to) f(a++)
    }

    /** The ones within [radius] metres of [p]. */
    fun near(p: LL, radius: Double): List<MyCams.Item> = all?.let { near(it, p, radius) } ?: emptyList()
    internal fun near(c: Cams, p: LL, radius: Double): List<MyCams.Item> {
        val y = radius / 111_320.0; val x = y / cos(Math.toRadians(p.lat)).coerceAtLeast(0.2); val out = ArrayList<MyCams.Item>()
        each(c, p.lat - y, p.lat + y) { i -> if (Math.abs(c.lon[i] / 1e5 - p.lon) <= x && Geo.dist(p, LL(c.lat[i] / 1e5, c.lon[i] / 1e5)) <= radius) out += item(c, i) }
        return once(out)
    }

    /** The ones close to the route [pts] (within about 1 km; [MyCams.along] then sees which are on it). */
    fun by(pts: List<LL>): List<MyCams.Item> = all?.let { by(it, pts) } ?: emptyList()
    internal fun by(c: Cams, pts: List<LL>): List<MyCams.Item> {
        if (pts.size < 2) return emptyList()
        // (squares of about 1 km the route goes through, and those round them: only the cameras in those are looked at closely)
        val cells = HashSet<Long>()
        fun key(la: Double, lo: Double) = Math.floor(la * 100).toLong() * 100_003L + Math.floor(lo * 100).toLong()
        for (i in 1 until pts.size) {
            val a = pts[i - 1]; val b = pts[i]; val n = (maxOf(Math.abs(b.lat - a.lat), Math.abs(b.lon - a.lon)) * 200).toInt() + 1
            for (k in 0..n) { val la = a.lat + (b.lat - a.lat) * k / n; val lo = a.lon + (b.lon - a.lon) * k / n; for (y in -1..1) for (x in -1..1) cells += key(la + y * 0.01, lo + x * 0.01) }
        }
        val out = ArrayList<MyCams.Item>()
        each(c, pts.minOf { it.lat } - 0.01, pts.maxOf { it.lat } + 0.01) { i -> if (key(c.lat[i] / 1e5, c.lon[i] / 1e5) in cells) out += item(c, i) }
        return once(out)
    }

    /** One of each: the same camera in two files (within 40 m, watching the same traffic) is taken once, the one that says more. */
    private fun once(l: List<MyCams.Item>): List<MyCams.Item> {
        val out = ArrayList<MyCams.Item>(l.size)
        // (they come from south to north, so only the last few can be that close)
        for (i in l) {
            var k = out.size - 1; var twin = -1
            while (k >= 0 && i.pos.lat - out[k].pos.lat < 0.0004) { val o = out[k]; if (Geo.dist(o.pos, i.pos) < 40.0 && same(o, i)) { twin = k; break }; k-- }
            if (twin < 0) out += i else if (out[twin].kmh == 0.0 && i.kmh > 0.0 && (i.dir >= 0.0 || out[twin].dir < 0.0)) out[twin] = i
        }
        return out
    }
    private fun same(a: MyCams.Item, b: MyCams.Item) = a.side == MyCams.BOTH || b.side == MyCams.BOTH || Math.abs(((a.dir - b.dir + 540.0) % 360.0) - 180.0) < 45.0

    // ---- what they're called ----

    /** The name of one of [kind] for the badges and lines. */
    fun title(kind: Int): String = when (kind) { CamFileReader.RED -> L.t("Red-light camera"); CamFileReader.SECTION -> L.t("Average speed check"); CamFileReader.MOBILE -> L.t("Mobile speed camera"); else -> L.t("Speed camera") }
    /** What the pop-up and the voice say. */
    fun ahead(kind: Int): String = when (kind) { CamFileReader.RED -> L.t("Red-light camera ahead"); CamFileReader.SECTION -> L.t("Average speed check ahead")
        CamFileReader.MOBILE -> L.t("Mobile speed camera"); else -> L.t("Speed camera ahead") }
    /** The kind the pop-up's [text] is about, 0 for one of your own. */
    fun kindOf(text: String): Int = (1..4).firstOrNull { ahead(it) == text } ?: 0
}
