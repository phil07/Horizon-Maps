package com.headunit.launcher

import android.graphics.BitmapFactory
import java.io.File
import java.io.IOException
import java.util.concurrent.Callable
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.min
import kotlin.math.tan

/**
 * Heights from the free elevation tiles the hill shading uses too (the height is in the colour). Every tile fetched is kept, so a road
 * driven once has its hills offline as well. After the original's proposal #715, by its author there.
 */
internal object ElevationTiles {
    /** Where fetched tiles are kept (null in tests: nothing is kept). */
    @Volatile var dir: File? = null
    /** About 50 m a pixel in Germany, a tile about 12 km wide. */
    const val ZOOM = 11
    private const val SIZE = 256
    /** More than this (about 700 km) isn't worth the data: about 100 kB each. */
    private const val MAX_TILES = 80
    private const val KEEP_BYTES = 100L * 1024 * 1024
    private const val WAIT_MS = 9_000L

    fun metres(argb: Int): Float = ((argb shr 16 and 255) * 256 + (argb shr 8 and 255) + (argb and 255) / 256f) - 32768f

    fun tileX(lon: Double, z: Int): Double = (lon + 180.0) / 360.0 * (1 shl z)
    fun tileY(lat: Double, z: Int): Double {
        val r = Math.toRadians(lat.coerceIn(-85.05, 85.05))
        return (1.0 - ln(tan(r) + 1.0 / cos(r)) / PI) / 2.0 * (1 shl z)
    }
    private fun tileOf(p: LL, z: Int): Pair<Int, Int> {
        val n = 1 shl z
        return floor(tileX(p.lon, z)).toInt().coerceIn(0, n - 1) to floor(tileY(p.lat, z)).toInt().coerceIn(0, n - 1)
    }

    /** Heights at [pts], between the four nearest pixels; null when a tile is missing. [tile] is asked once for each run of points in it. */
    fun sample(pts: List<LL>, z: Int, tile: (Int, Int) -> FloatArray?): DoubleArray? {
        val held = object : LinkedHashMap<Pair<Int, Int>, FloatArray>(16, 0.75f, true) { override fun removeEldestEntry(e: MutableMap.MutableEntry<Pair<Int, Int>, FloatArray>) = size > 6 }
        return DoubleArray(pts.size) { i ->
            val key = tileOf(pts[i], z)
            val t = held[key] ?: (tile(key.first, key.second) ?: return null).also { held[key] = it }
            val px = ((tileX(pts[i].lon, z) - key.first) * SIZE - 0.5).coerceIn(0.0, SIZE - 1.0); val py = ((tileY(pts[i].lat, z) - key.second) * SIZE - 0.5).coerceIn(0.0, SIZE - 1.0)
            val x0 = px.toInt(); val y0 = py.toInt(); val x1 = min(x0 + 1, SIZE - 1); val y1 = min(y0 + 1, SIZE - 1)
            val wx = px - x0; val wy = py - y0
            (t[y0 * SIZE + x0] * (1 - wx) + t[y0 * SIZE + x1] * wx) * (1 - wy) + (t[y1 * SIZE + x0] * (1 - wx) + t[y1 * SIZE + x1] * wx) * wy
        }
    }

    /** Heights at [pts], or null when a tile can't be had or there are too many. With [fetch] false only from the tiles kept. Off the main thread. */
    fun heights(pts: List<LL>, fetch: Boolean): DoubleArray? {
        val need = pts.map { tileOf(it, ZOOM) }.distinct()
        if (pts.size < 2 || need.size > MAX_TILES) return null
        val fresh: MutableMap<Pair<Int, Int>, ByteArray> = java.util.concurrent.ConcurrentHashMap()
        val missing = need.filter { kept(it)?.isFile != true }
        if (missing.isNotEmpty()) {
            if (!fetch) return null
            val pool = Executors.newFixedThreadPool(6)
            try {
                val jobs = missing.map { k -> Callable { val b = Http.bytes(MapLibreEngine.HILLS_URL.replace("{z}", "$ZOOM").replace("{x}", "${k.first}").replace("{y}", "${k.second}"), 600_000, "elevation tiles"); fresh[k] = b; keep(k, b) } }
                pool.invokeAll(jobs, WAIT_MS, TimeUnit.MILLISECONDS)
            } finally { pool.shutdownNow() }
            if (missing.any { it !in fresh }) return null   // (those that came are kept for the next try)
        }
        return sample(pts, ZOOM) { x, y -> (x to y).let { k -> decode(fresh[k] ?: kept(k)?.takeIf { it.isFile }?.let { it.setLastModified(System.currentTimeMillis()); it.readBytes() }, k) } }
            ?.takeIf { h -> h.all { it > -500.0 && it < 9000.0 } }
    }

    private fun kept(k: Pair<Int, Int>): File? = dir?.let { File(it, "$ZOOM-${k.first}-${k.second}.png") }

    private fun keep(k: Pair<Int, Int>, b: ByteArray) {
        val f = kept(k) ?: return
        try {
            f.parentFile?.mkdirs()
            val t = File(f.path + ".part"); t.writeBytes(b)
            if (!t.renameTo(f)) t.delete()
            trim()
        } catch (e: IOException) { softFail(e) }
    }

    private fun decode(b: ByteArray?, k: Pair<Int, Int>): FloatArray? {
        val bmp = b?.let { BitmapFactory.decodeByteArray(it, 0, it.size) }
        if (bmp == null || bmp.width != SIZE || bmp.height != SIZE) { bmp?.recycle(); kept(k)?.delete(); return null }   // (a bad one is fetched again)
        val px = IntArray(SIZE * SIZE)
        bmp.getPixels(px, 0, SIZE, 0, 0, SIZE, SIZE); bmp.recycle()
        return FloatArray(px.size) { metres(px[it]) }
    }

    /** Keeps the tiles under [KEEP_BYTES]: the ones unused longest go first. */
    @Synchronized private fun trim() {
        val fs = dir?.listFiles()?.filter { it.name.endsWith(".png") } ?: return
        var total = fs.sumOf { it.length() }
        if (total <= KEEP_BYTES) return
        for (f in fs.sortedBy { it.lastModified() }) { if (total <= KEEP_BYTES) break; total -= f.length(); f.delete() }
    }
}
