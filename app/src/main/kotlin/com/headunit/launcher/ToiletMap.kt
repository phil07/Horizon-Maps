package com.headunit.launcher

import com.google.gson.stream.JsonReader
import java.io.File
import java.io.InputStream
import java.io.InputStreamReader
import java.io.Writer

/**
 * Britain's public toilets from the Toilet Map (toiletmap.org.uk, CC BY 4.0, no key), which has many more than OpenStreetMap and says which are
 * free (original #921). The whole list (about 600 kB) is fetched once a week and looked through on the device, so the service never learns where
 * you are. It has no names, so a toilet both know keeps the other's.
 */
internal object ToiletMap {
    class Loo(val at: LL, val bits: Int) {
        private fun has(b: Int) = bits and b != 0
        /** "Free · Accessible · Baby changing", in the app's language. */
        fun words(): String = listOfNotNull(
            if (has(FREE)) Lang.t("Kostenlos", "Free") else null, if (has(ACCESSIBLE)) Lang.t("Barrierefrei", "Accessible") else null,
            if (has(RADAR)) Lang.t("RADAR-Schlüssel nötig", "RADAR key needed") else null, if (has(BABY)) Lang.t("Wickeltisch", "Baby changing") else null).joinToString(" · ")
    }

    private const val FREE = 1; private const val ACCESSIBLE = 8; private const val BABY = 16; private const val RADAR = 32
    private const val WEEK = 7 * 86_400_000L
    /** The same toilet in two sources: this far apart at most (metres). */
    private const val SAME_M = 60.0
    private val BOX = MapBox(49.1, -8.8, 61.0, 2.0)

    // (the country lies in two of the squares the service can be asked for)
    private val files = listOf("g", "u").map { sq ->
        FileFetch("loos_$sq.tsv", "https://www.toiletmap.org.uk/api?query=" + java.net.URLEncoder.encode("{ loosByGeohash(geohash:\"$sq\", active:true) }", "UTF-8"), WEEK, convert = ::convert)
    }
    private var kept: List<Loo> = emptyList(); private var stamp = 0L

    fun covers(p: LL): Boolean = p in BOX

    /** Blocking: call it off the main thread. */
    @Synchronized
    fun all(dir: File): List<Loo> {
        val fs = files.mapNotNull { it.get(dir) }
        val now = fs.sumOf { it.lastModified() }
        if (now != stamp) { kept = fs.flatMap { f -> f.useLines { l -> l.mapNotNull(::parse).toList() } }; stamp = now }
        return kept
    }

    private fun parse(line: String): Loo? = line.split('\t').let { p ->
        if (p.size < 3) null else Loo(LL(p[0].toDoubleOrNull() ?: return null, p[1].toDoubleOrNull() ?: return null), p[2].toIntOrNull() ?: 0)
    }

    /** {"data":{"loosByGeohash":["id|geohash|flags", …]}} as one line a toilet. */
    fun convert(input: InputStream, w: Writer) {
        JsonReader(InputStreamReader(input, Charsets.UTF_8)).apply {
            beginObject()
            while (hasNext()) if (nextName() == "data" && peek() == com.google.gson.stream.JsonToken.BEGIN_OBJECT) {
                beginObject()
                while (hasNext()) if (nextName() == "loosByGeohash" && peek() == com.google.gson.stream.JsonToken.BEGIN_ARRAY) {
                    beginArray()
                    while (hasNext()) nextString().split('|').let { p -> if (p.size >= 3) place(p[1])?.takeIf { it in BOX }?.let { at -> w.write("${at.lat}\t${at.lon}\t${p[2]}\n") } }
                    endArray()
                } else skipValue()
                endObject()
            } else skipValue()
            endObject()
        }
    }

    /** The middle of a geohash's square (nine letters: about 5 m across), or null for anything else. */
    fun place(hash: String): LL? {
        if (hash.length < 6) return null
        var s = -90.0; var n = 90.0; var w = -180.0; var e = 180.0; var even = true
        for (ch in hash) {
            val v = "0123456789bcdefghjkmnpqrstuvwxyz".indexOf(ch); if (v < 0) return null
            for (b in 4 downTo 0) {
                val up = v shr b and 1 == 1
                if (even) { val m = (w + e) / 2; if (up) w = m else e = m } else { val m = (s + n) / 2; if (up) s = m else n = m }
                even = !even
            }
        }
        return LL(Math.round((s + n) / 2 * 1e6) / 1e6, Math.round((w + e) / 2 * 1e6) / 1e6)
    }

    /**
     * [found] with what the Toilet Map knows about each, and the toilets only it has. [near]: a toilet as a row of the list (how far it is or how
     * far ahead), or null when it's too far off.
     */
    fun merge(found: List<Nearby>, loos: List<Loo>, near: (LL) -> Nearby?): List<Nearby> {
        val left = loos.toMutableList()
        val known = found.map { n ->
            val l = left.filter { Geo.dist(it.at, n.place.pos) < SAME_M }.minByOrNull { Geo.dist(it.at, n.place.pos) } ?: return@map n
            left.remove(l)
            n.copy(extra = listOf(n.extra, l.words()).filter { it.isNotBlank() }.distinct().joinToString(" · "))
        }
        return known + left.mapNotNull { l -> near(l.at)?.copy(extra = l.words()) }
    }
}
