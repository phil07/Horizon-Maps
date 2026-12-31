package com.headunit.launcher

import android.util.Xml
import java.util.zip.GZIPInputStream
import org.xmlpull.v1.XmlPullParser

/** Reads the road authorities' DATEX II files (versions 2 and 3), one situation record at a time, however big the file is. */
internal object Datex {
    /** One record: every text in it by the name of its element; coordinates by the place they belong to ("from.latitude"). */
    class Rec(val type: String, val id: String) {
        private val texts = HashMap<String, ArrayList<String>>()
        fun add(k: String, v: String) { texts.getOrPut(k) { ArrayList() } += v }
        operator fun get(k: String): List<String> = texts[k].orEmpty()
        fun first(k: String): String = texts[k]?.firstOrNull().orEmpty()
        fun point(place: String): LL? {
            val la = first("$place.latitude").toDoubleOrNull() ?: return null; val lo = first("$place.longitude").toDoubleOrNull() ?: return null
            return LL(la, lo)
        }
        /** The numbers of its line, two for each point. */
        fun line(): List<Pair<Double, Double>> = first("posList").split(' ', '\n', '\t').mapNotNull { it.toDoubleOrNull() }.let { v -> (0 until v.size / 2).map { v[2 * it] to v[2 * it + 1] } }

        /** When it is over, in seconds (0: not said): the period it is in now, where it names some, else all of it. */
        fun until(now: Long): Long {
            val starts = get("startOfPeriod"); val ends = get("endOfPeriod")
            val here = if (starts.size == ends.size) starts.indices.firstOrNull { time(starts[it]) <= now && now < time(ends[it]) } else null
            return time(if (here != null) ends[here] else first("overallEndTime")) / 1000
        }

        /** Whether it holds at [now]: begun, not over, and inside one of its periods where it names some. */
        fun holds(now: Long): Boolean {
            val from = time(first("overallStartTime")); val to = time(first("overallEndTime"))
            if (from > now || to in 1..now) return false
            val starts = get("startOfPeriod"); val ends = get("endOfPeriod")
            return starts.isEmpty() || starts.size != ends.size || starts.indices.any { time(starts[it]) <= now && now < time(ends[it]).let { e -> if (e == 0L) Long.MAX_VALUE else e } }
        }
    }

    private val PLACES = setOf("from", "to", "locationForDisplay", "openlrLastLocationReferencePoint", "pointByCoordinates")

    fun time(s: String): Long = try { java.time.OffsetDateTime.parse(s).toInstant().toEpochMilli() } catch (e: Exception) { 0L }

    fun read(p: XmlPullParser, each: (Rec) -> Unit) {
        var rec: Rec? = null
        val path = ArrayList<String>(); val text = StringBuilder()
        while (true) when (p.next()) {
            XmlPullParser.END_DOCUMENT -> return
            XmlPullParser.START_TAG -> {
                val name = p.name.substringAfter(':')
                if (name == "situationRecord") { rec = Rec(attr(p, "type").substringAfter(':'), attr(p, "id")); path.clear() } else if (rec != null) path += name
                text.setLength(0)
            }
            XmlPullParser.TEXT -> if (rec != null) text.append(p.text)
            XmlPullParser.END_TAG -> {
                val r = rec
                if (r != null) {
                    if (p.name.substringAfter(':') == "situationRecord") { each(r); rec = null }
                    else {
                        val v = text.trim().toString(); val name = path.lastOrNull()
                        if (v.isNotEmpty() && name != null) r.add(if (name == "latitude" || name == "longitude") (path.lastOrNull { it in PLACES } ?: "") + "." + name else name, v)
                        if (path.isNotEmpty()) path.removeAt(path.lastIndex)
                    }
                }
                text.setLength(0)
            }
        }
    }

    private fun attr(p: XmlPullParser, local: String): String =
        (0 until p.attributeCount).firstOrNull { p.getAttributeName(it).substringAfter(':') == local }?.let { p.getAttributeValue(it) }.orEmpty()
}

/** A small live file read into memory, asked for again after [keepMs]; what there was stays when that fails. [get] blocks and never throws. */
internal class LiveFile<T>(private val url: String, private val keepMs: Long, private val gz: Boolean = false, private val parse: (XmlPullParser, Long) -> List<T>) {
    private var kept: List<T> = emptyList()
    private var at = 0L

    @Synchronized fun get(): List<T> {
        val now = System.currentTimeMillis()
        if (now - at !in 0..keepMs) { at = now; try { kept = fetch(now) } catch (e: Exception) { softFail(e) } }
        return kept
    }

    private fun fetch(now: Long): List<T> {
        Net.check()
        val c = java.net.URL(url).openConnection() as java.net.HttpURLConnection
        try {
            c.connectTimeout = 15_000; c.readTimeout = 30_000
            c.setRequestProperty("User-Agent", "HorizonNav/${BuildConfig.VERSION_NAME}")
            if (c.responseCode != 200) throw java.io.IOException("HTTP ${c.responseCode}")
            return (if (gz) GZIPInputStream(c.inputStream) else c.inputStream).use { s -> parse(Xml.newPullParser().apply { setInput(s, null) }, now) }
        } finally { c.disconnect() }
    }
}
