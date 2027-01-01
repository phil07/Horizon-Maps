package com.headunit.launcher

import android.content.Context
import android.util.JsonReader
import android.util.JsonToken
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.io.InputStreamReader
import java.io.Reader
import java.io.Writer
import java.net.HttpURLConnection
import java.net.URL
import java.util.zip.GZIPInputStream

/**
 * A country's charge points from a public file that can't be asked for one area only: downloaded whole (see [FileFetch]), kept as a small
 * table, and read from there. The table is read line by line for the part of the map shown, never held in memory (France has 140,000).
 */
internal abstract class ChargerFile(name: String, url: String, maxAgeMs: Long, private val area: MapBox) {
    private val copy = FileFetch(name, url, maxAgeMs) { input, w -> convert(input) { w.write(it.line()); w.write("\n") } }

    /** One line of the table. [station]: units with the same one belong together. [total] and [free] as the file had them when it was fetched. */
    class Row(val lat: Double, val lon: Double, val kw: Int, val op: String, val total: Int, val free: Int?, val station: String = "", val id: String = "") {
        fun line() = listOf(lat, lon, kw, clean(op), total, free ?: "", clean(station), clean(id)).joinToString("\t")
        private fun clean(s: String) = s.replace(Regex("[\\t\\r\\n]"), " ").trim()

        companion object {
            fun of(line: String): Row? {
                val t = line.split('\t')
                if (t.size < 8) return null
                return Row(t[0].toDoubleOrNull() ?: return null, t[1].toDoubleOrNull() ?: return null, t[2].toIntOrNull() ?: 0, t[3],
                    t[4].toIntOrNull() ?: 0, t[5].toIntOrNull(), t[6], t[7])
            }
        }
    }

    /** Reads the file and hands over its charge points. */
    abstract fun convert(input: InputStream, row: (Row) -> Unit)

    /** The charge points in [box]; the file is fetched first when there's none yet or it's old. Never throws. Blocking. */
    fun inBox(ctx: Context, box: MapBox): List<ChargerSite> {
        if (!area.touches(box)) return emptyList()
        return try {
            val f = copy.get(ctx) ?: return emptyList()
            sites(f.useLines { lines -> lines.mapNotNull(Row::of).filter { LL(it.lat, it.lon) in box }.toList() }, System.currentTimeMillis() - f.lastModified())
        } catch (e: Exception) { softFail(e); emptyList() }
    }

    companion object {
        /** How old a count of free points may be and still be shown. */
        const val LIVE_FOR_MS = 30 * 60_000L

        fun sites(rows: List<Row>, ageMs: Long): List<ChargerSite> =
            rows.groupBy { r -> r.station.ifEmpty { "${r.lat},${r.lon}" } }.values.map { g ->
                val live = ageMs < LIVE_FOR_MS && g.all { it.free != null }
                ChargerSite(LL(g[0].lat, g[0].lon), g.maxOf { it.kw }.takeIf { it > 0 }, g.sumOf { it.total }.takeIf { it > 0 }, if (live) g.sumOf { it.free ?: 0 } else null,
                    g.firstNotNullOfOrNull { r -> r.op.takeIf { it.isNotBlank() } }, g.map { it.id }.filter { it.isNotEmpty() })
            }
    }
}

/** A file from the internet kept on the device as [convert] writes it, and fetched again when it's older than [maxAgeMs]. */
internal class FileFetch(private val name: String, private val url: String, private val maxAgeMs: Long, private val headers: Map<String, String> = emptyMap(), private val staleMs: Long = 0L, private val convert: (InputStream, Writer) -> Unit) {
    private var failedAt = 0L

    /** The stored file (an old one when it can't be fetched just now), or null when there's none. Blocking. */
    fun get(ctx: Context): File? = get(ctx.filesDir)
    @Synchronized
    fun get(dir: File): File? {
        val f = File(dir, name)
        val now = System.currentTimeMillis()
        val old = !f.exists() || now - f.lastModified() !in 0..maxAgeMs
        // (after a failure it waits a while: a big file must not be started again and again on a bad connection)
        if (old && now - failedAt !in 0..RETRY_MS) try { fetch(dir, f); failedAt = 0L } catch (e: Exception) { failedAt = now; softFail(e) }
        return f.takeIf { it.exists() }
    }

    private fun fetch(dir: File, f: File) {
        Net.check()
        val part = File(dir, "$name.part")
        val c = URL(url).openConnection() as HttpURLConnection
        try {
            c.connectTimeout = 15_000; c.readTimeout = 60_000
            c.setRequestProperty("User-Agent", "HorizonNav/${BuildConfig.VERSION_NAME} (Android navigation app)")
            for ((k, v) in headers) c.setRequestProperty(k, v)
            if (c.responseCode !in 200..299) throw IOException("$name: HTTP ${c.responseCode}")
            // (a list nobody keeps up any more says when it was last changed: what it gave before goes too)
            if (staleMs > 0L && c.lastModified > 0L && System.currentTimeMillis() - c.lastModified > staleMs) { f.delete(); throw IOException("$name: out of date") }
            c.inputStream.use { input -> part.bufferedWriter().use { w -> convert(input, w) } }
            if (part.length() == 0L) throw IOException("$name: nothing in it")
            if (!part.renameTo(f)) { f.delete(); if (!part.renameTo(f)) throw IOException("$name: couldn't be stored") }
        } finally { c.disconnect(); part.delete() }
    }

    private companion object { const val RETRY_MS = 10 * 60_000L }
}

/** The Netherlands: NDW's national register (open data, CC0), renewed every minute, with how many points are free. About 5 MB. */
internal object NdwChargers : ChargerFile("ndw_chargers_v3.tsv", "https://opendata.ndw.nu/charging_point_locations.geojson.gz", 20 * 60_000L, MapBox(50.7, 3.3, 53.6, 7.3)) {
    override fun convert(input: InputStream, row: (Row) -> Unit) {
        // (streamed: too big to hold as one text)
        JsonReader(InputStreamReader(GZIPInputStream(input), Charsets.UTF_8)).fields { name ->
            if (name == "features") items { feature(row) } else skipValue()
        }
    }

    private fun JsonReader.feature(row: (Row) -> Unit) {
        var lat = Double.NaN; var lon = Double.NaN
        var op = ""; var kw = 0; var total = 0; var free: Int? = null
        fields { part ->
            when (part) {
                "geometry" -> fields { if (it == "coordinates") { var i = 0; items { val v = nextDouble(); if (i == 0) lon = v else if (i == 1) lat = v; i++ } } else skipValue() }
                "properties" -> fields { p ->
                    when (p) {
                        "operator_name" -> if (peek() == JsonToken.STRING) op = nextString() else skipValue()
                        // one entry per kind of connector
                        "availabilities" -> items {
                            fields { a ->
                                if (peek() != JsonToken.NUMBER) skipValue()
                                else when (a) {
                                    "power_max" -> kw = maxOf(kw, Math.round(nextDouble() / 1000.0).toInt())
                                    "total" -> total += nextInt()
                                    "available" -> free = (free ?: 0) + nextInt()
                                    else -> skipValue()
                                }
                            }
                        }
                        else -> skipValue()
                    }
                }
                else -> skipValue()
            }
        }
        if (!lat.isNaN() && !lon.isNaN()) row(Row(lat, lon, kw, op, total, free?.coerceAtMost(total)))
    }

    /** Every field of the object that comes next; anything else there is skipped. */
    private inline fun JsonReader.fields(each: JsonReader.(String) -> Unit) {
        if (peek() != JsonToken.BEGIN_OBJECT) { skipValue(); return }
        beginObject(); while (hasNext()) each(nextName()); endObject()
    }

    private inline fun JsonReader.items(each: JsonReader.() -> Unit) {
        if (peek() != JsonToken.BEGIN_ARRAY) { skipValue(); return }
        beginArray(); while (hasNext()) each(); endArray()
    }
}

/**
 * Brussels: Brussels Mobility's open data (CC BY 4.0), without live counts. Only the fast (DC) points: it gives volts instead of
 * kilowatts, so the many slow ones would show without any power.
 */
internal object BruChargers : ChargerFile("bxl_chargers_v2.tsv", "https://data.mobility.brussels/geoserver/bm_equipment/wfs?service=wfs&version=1.1.0&request=GetFeature" +
    "&typeName=bm_equipment:evse&outputFormat=json&srsName=EPSG:4326", 7 * 86_400_000L, MapBox(50.76, 4.23, 50.92, 4.49)) {
    override fun convert(input: InputStream, row: (Row) -> Unit) {
        val feats = org.json.JSONObject(input.bufferedReader().readText()).getJSONArray("features")
        for (i in 0 until feats.length()) {
            val f = feats.optJSONObject(i) ?: continue
            val p = f.optJSONObject("properties") ?: continue
            if (!p.optString("connector_type").contains("DC")) continue
            val xy = f.optJSONObject("geometry")?.optJSONArray("coordinates") ?: continue
            row(Row(xy.optDouble(1), xy.optDouble(0), 0, if (p.isNull("operator_name")) "" else p.optString("operator_name"), p.optInt("charging_points", 0), null))
        }
    }
}

/**
 * Switzerland: the Federal Office of Energy's ich-tanke-strom.ch (free to use with its name), as a small table made once a day by
 * tools/country_data.py: the file itself has 20 MB. Without live counts, which a table made once a day can't have.
 */
internal object ChChargers : ChargerFile("ch_chargers.tsv", "https://github.com/${BuildConfig.UPDATE_REPO}/releases/download/app/ch_chargers.tsv", 3 * 86_400_000L, MapBox(45.8, 5.9, 47.9, 10.6)) {
    override fun convert(input: InputStream, row: (Row) -> Unit) = input.bufferedReader().useLines { l -> l.mapNotNull(Row::of).forEach(row) }
}

/** France: the national base (transport.data.gouv.fr, Licence Ouverte 2.0), one line per charge point. About 130 MB, once a month. */
internal object FrChargers : ChargerFile("fr_chargers_v2.tsv", "https://transport.data.gouv.fr/resources/84013/download", 30 * 86_400_000L, MapBox(41.3, -5.2, 51.2, 9.6)) {
    override fun convert(input: InputStream, row: (Row) -> Unit) = Csv.read(input.bufferedReader()) { r ->
        val id = r("id_pdc_itinerance")
        val lat = r("consolidated_latitude").toDoubleOrNull(); val lon = r("consolidated_longitude").toDoubleOrNull()
        if (id.isNotEmpty() && lat != null && lon != null)
            row(Row(lat, lon, r("puissance_nominale").toDoubleOrNull()?.toInt()?.takeIf { it in 1..1500 } ?: 0, r("nom_operateur").ifBlank { r("nom_amenageur") }, 1, null,
                r("id_station_itinerance").ifBlank { id }, id))
    }
}

/** Reads CSV (RFC 4180: quoted fields, "" inside them, line breaks too) one record at a time; the first line names the columns. */
internal object Csv {
    fun read(input: Reader, record: ((String) -> String) -> Unit) {
        var cols: Map<String, Int>? = null
        records(input) { f ->
            val c = cols
            if (c == null) cols = f.withIndex().associate { it.value.trim().removePrefix("\uFEFF") to it.index }
            else record { name -> c[name]?.let { f.getOrNull(it) }.orEmpty().trim() }
        }
    }

    private inline fun records(r: Reader, each: (List<String>) -> Unit) {
        val fields = ArrayList<String>(); val sb = StringBuilder()
        var quoted = false; var quoteSeen = false
        while (true) {
            val c = r.read()
            if (quoteSeen) { quoteSeen = false; if (c == '"'.code) { sb.append('"'); continue }; quoted = false }
            if (c < 0) break
            val ch = c.toChar()
            when {
                quoted -> if (ch == '"') quoteSeen = true else sb.append(ch)
                ch == '"' -> quoted = true
                ch == ',' -> { fields += sb.toString(); sb.setLength(0) }
                ch == '\n' -> { fields += sb.toString(); sb.setLength(0); if (fields.size > 1) each(fields.toList()); fields.clear() }
                ch != '\r' -> sb.append(ch)
            }
        }
        if (sb.isNotEmpty() || fields.isNotEmpty()) { fields += sb.toString(); each(fields) }
    }
}
