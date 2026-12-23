package com.headunit.launcher

import android.content.Context
import android.content.Intent
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** The trip log as a file to send: a table (CSV) for a spreadsheet, or a PDF with the trips of each month. Trips are private unless marked as business. */
internal object TripExport {
    /** The trips marked as business, by their start time. */
    fun business(p: Prefs): Set<Long> = p.s(PreferenceKeys.TRIP_BUSINESS, "").split(',').mapNotNull { it.toLongOrNull() }.toSet()

    fun toggleBusiness(p: Prefs, start: Long, trips: List<Trip>) {
        val b = business(p)
        // (marks of trips that have dropped out of the log go too)
        p.put(PreferenceKeys.TRIP_BUSINESS, (if (start in b) b - start else b + start).intersect(trips.map { it.start }.toSet()).joinToString(","))
    }

    private val locale: Locale get() = if (Lang.de) Locale.GERMANY else Locale.UK
    private fun day(t: Long) = SimpleDateFormat(if (Lang.de) "dd.MM.yyyy" else "dd/MM/yyyy", locale).format(Date(t))
    private fun time(t: Long) = SimpleDateFormat("HH:mm", locale).format(Date(t))
    private fun dur(ms: Long): String = (ms / 60_000L).let { String.format(Locale.US, "%d:%02d", it / 60, it % 60) }
    private fun dist(m: Double, mi: Boolean) = String.format(locale, "%.1f", m / (if (mi) 1609.344 else 1000.0))
    private fun speed(ms: Double, mi: Boolean) = Math.round(ms * (if (mi) 2.23694 else 3.6)).toString()
    private fun kind(biz: Boolean) = if (biz) Lang.t("Dienstlich", "Business") else Lang.t("Privat", "Private")

    /** Oldest first; in German with semicolons and decimal commas, as spreadsheets there expect. */
    fun csv(trips: List<Trip>, business: Set<Long>, miles: Boolean): String {
        val sep = if (Lang.de) ";" else ","
        fun cell(s: String): String {
            // (a name starting like a formula would be worked out by the spreadsheet)
            val t = if (s.firstOrNull() in listOf('=', '+', '-', '@', '\t', '\r')) "'$s" else s
            return if (t.any { it in "$sep\"\n\r" }) "\"" + t.replace("\"", "\"\"") + "\"" else t
        }
        val u = if (miles) "mph" else "km/h"
        val head = if (Lang.de) listOf("Datum", "Abfahrt", "Ankunft", "Ziel", if (miles) "Meilen" else "Kilometer", "Dauer", "Fahrzeit", "Höchstgeschwindigkeit ($u)", "Art")
            else listOf("Date", "Start", "End", "Destination", if (miles) "Miles" else "Kilometres", "Duration", "Moving", "Top speed ($u)", "Type")
        return (listOf(head) + trips.sortedBy { it.start }.map { t ->
            listOf(day(t.start), time(t.start), time(t.end), cell(t.to), dist(t.dist, miles), dur(t.end - t.start), dur(t.moving * 1000L), speed(t.maxSpeed, miles), kind(t.start in business))
        }).joinToString("") { it.joinToString(sep) + "\r\n" }
    }

    /** A4 pages, each month on pages of its own with its business and private distance. */
    private fun pdf(trips: List<Trip>, business: Set<Long>, mi: Boolean, out: File) {
        val doc = PdfDocument()
        fun ink(size: Float, bold: Boolean = false) = Paint().apply { textSize = size; isFakeBoldText = bold; isAntiAlias = true }
        val title = ink(16f, true); val head = ink(9f, true); val body = ink(9f)
        val u = if (mi) "mi" else "km"
        val cols = floatArrayOf(36f, 96f, 164f, 366f, 412f, 456f, 512f)
        val heads = listOf(Lang.t("Datum", "Date"), Lang.t("Zeit", "Time"), Lang.t("Ziel", "Destination"), u, Lang.t("Dauer", "Duration"), if (mi) "Max mph" else "Max km/h", Lang.t("Art", "Type"))
        var n = 0
        try {
            for ((month, list) in trips.sortedBy { it.start }.groupBy { SimpleDateFormat("MMMM yyyy", locale).format(Date(it.start)) }) {
                val (biz, priv) = list.partition { it.start in business }.let { (b, p) -> b.sumOf { it.dist } to p.sumOf { it.dist } }
                for (chunk in list.chunked(58)) {
                    val page = doc.startPage(PdfDocument.PageInfo.Builder(595, 842, ++n).create())
                    val c = page.canvas
                    fun row(cells: List<String>, y: Float, ink: Paint) = cells.forEachIndexed { i, s ->
                        // (a long name is cut to its column)
                        val room = (cols.getOrNull(i + 1) ?: 565f) - cols[i] - 6f
                        val fits = ink.breakText(s, true, room, null)
                        c.drawText(if (fits >= s.length) s else s.take((fits - 1).coerceAtLeast(0)) + "…", cols[i], y, ink)
                    }
                    c.drawText(Lang.t("Fahrtenbuch", "Trip log") + " · $month", 36f, 50f, title)
                    c.drawText(Lang.t("${list.size} Fahrten · ${dist(biz + priv, mi)} $u · dienstlich ${dist(biz, mi)} $u · privat ${dist(priv, mi)} $u",
                        "${list.size} trips · ${dist(biz + priv, mi)} $u · business ${dist(biz, mi)} $u · private ${dist(priv, mi)} $u"), 36f, 68f, body)
                    row(heads, 90f, head)
                    c.drawLine(36f, 94f, 559f, 94f, body)
                    chunk.forEachIndexed { i, t -> row(listOf(day(t.start), time(t.start) + "–" + time(t.end), t.to, dist(t.dist, mi), dur(t.end - t.start), speed(t.maxSpeed, mi), kind(t.start in business)), 108f + i * 12f, body) }
                    c.drawText("Horizon Nav · " + Lang.t("Seite", "Page") + " $n", 36f, 814f, body)
                    doc.finishPage(page)
                }
            }
            out.outputStream().use { doc.writeTo(it) }
        } finally { doc.close() }
    }

    /** Writes the file (not on the main thread), in place of the last one. */
    fun write(ctx: Context, p: Prefs, trips: List<Trip>, asPdf: Boolean, miles: Boolean): File {
        val dir = File(ctx.cacheDir, "export").apply { deleteRecursively(); mkdirs() }
        val f = File(dir, Lang.t("Fahrtenbuch", "Trips") + "-" + SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) + if (asPdf) ".pdf" else ".csv")
        // (the mark at the start tells spreadsheets that it's UTF-8)
        if (asPdf) pdf(trips, business(p), miles, f) else f.writeText("\uFEFF" + csv(trips, business(p), miles))
        return f
    }

    /** The share sheet for [f]. */
    fun share(ctx: Context, f: File) {
        val uri = androidx.core.content.FileProvider.getUriForFile(ctx, "${ctx.packageName}.files", f)
        val send = Intent(Intent.ACTION_SEND).setType(if (f.extension == "pdf") "application/pdf" else "text/csv").putExtra(Intent.EXTRA_STREAM, uri)
            .putExtra(Intent.EXTRA_SUBJECT, f.nameWithoutExtension).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        // (the chooser hands the right to read on from this)
        send.clipData = android.content.ClipData.newRawUri("", uri)
        ctx.startActivity(Intent.createChooser(send, null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}
